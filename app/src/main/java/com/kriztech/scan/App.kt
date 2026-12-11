package com.kriztech.scan

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kriztech.scan.ui.AppIcons
import com.kriztech.scan.ui.CameraScreen
import com.kriztech.scan.ui.DocumentsScreen
import com.kriztech.scan.ui.EditorScreen
import com.kriztech.scan.ui.HomeScreen
import com.kriztech.scan.ui.LoadingOverlay
import com.kriztech.scan.ui.SettingsScreen
import com.kriztech.scan.ui.ToolsScreen
import com.kriztech.scan.ui.UpdateDialog
import com.kriztech.scan.ui.theme.KrizScanTheme
import com.kriztech.scan.update.UpdateChecker
import com.kriztech.scan.util.FirebaseBridge

@Composable
fun App(vm: DocViewModel = viewModel()) {
    val dark = when (vm.settings.theme) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }

    // Keep system status bar & navigation bar icons crisp in both Light and Dark mode
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !dark
            insetsController.isAppearanceLightNavigationBars = !dark
        }
    }

    KrizScanTheme(darkTheme = dark) {
        val snackbarHostState = remember { SnackbarHostState() }

        LaunchedEffect(Unit) {
            if (!vm.updateChecked && !vm.updateChecking) {
                vm.beginUpdateCheck(manual = false)
                vm.finishUpdateCheck(
                    runCatching { UpdateChecker.check() }.getOrNull(),
                    manual = false
                )
            }
        }

        LaunchedEffect(vm.screen, vm.tab) {
            val route = when (vm.screen) {
                Screen.Camera -> "camera"
                Screen.Editor -> "editor"
                Screen.Tabs -> vm.tab.name.lowercase()
            }
            FirebaseBridge.logScreen(route)
        }

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (vm.screen == Screen.Tabs) {
                    KrizBottomBar(vm = vm, dark = dark)
                }
            },
            snackbarHost = { SnackbarHost(snackbarHostState) }
        ) { padding ->
            Box(
                Modifier
                    .fillMaxSize()
                    .then(
                        if (vm.screen == Screen.Tabs) Modifier.padding(padding)
                        else Modifier
                    )
            ) {
                when (vm.screen) {
                    Screen.Camera -> CameraScreen(vm, snackbarHostState)
                    Screen.Editor -> EditorScreen(vm, snackbarHostState)
                    Screen.Tabs -> {
                        when (vm.tab) {
                            Tab.Home -> HomeScreen(vm, snackbarHostState)
                            Tab.Files -> DocumentsScreen(vm, snackbarHostState)
                            Tab.Tools -> ToolsScreen(vm, snackbarHostState)
                            Tab.Me -> SettingsScreen(vm, snackbarHostState)
                        }
                    }
                }
            }
        }

        BackHandler(enabled = vm.screen != Screen.Tabs) {
            when (vm.screen) {
                Screen.Camera -> vm.closeCamera()
                Screen.Editor -> vm.selectTab(Tab.Home)
                else -> Unit
            }
        }

        LaunchedEffect(vm.shareStatusNotice) {
            val msg = vm.consumeShareStatusNotice()
            if (!msg.isNullOrBlank()) {
                snackbarHostState.showSnackbar(msg)
            }
        }

        vm.importingMessage?.let { msg ->
            LoadingOverlay(msg)
        }

        if (vm.showUpdateDialog) {
            vm.latestUpdate?.let { info ->
                UpdateDialog(info = info, onDismiss = { vm.dismissUpdateDialog() })
            }
        }
    }
}

@Composable
private fun KrizBottomBar(vm: DocViewModel, dark: Boolean) {
    val view = LocalView.current
    val scanInteraction = remember { MutableInteractionSource() }
    val scanPressed by scanInteraction.collectIsPressedAsState()
    val scanScale by animateFloatAsState(
        targetValue = if (scanPressed) 0.92f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "scan_fab_scale"
    )

    val dockBg = if (dark) Color(0xFF151E2D) else Color.White
    val dockBorder = if (dark) Color(0xFF263449) else Color(0xFFE3EAF1)
    val shadowTint = if (dark) Color.Black.copy(alpha = 0.55f) else Color(0xFF0F172A).copy(alpha = 0.14f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Transparent)
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Floating pill capsule
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = RoundedCornerShape(33.dp),
                    ambientColor = shadowTint,
                    spotColor = shadowTint
                ),
            shape = RoundedCornerShape(33.dp),
            color = dockBg,
            border = BorderStroke(1.dp, dockBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                KrizNavTabItem(
                    label = "Home",
                    selectedIcon = Icons.Filled.Home,
                    unselectedIcon = Icons.Outlined.Home,
                    selected = vm.tab == Tab.Home,
                    badgeCount = 0,
                    testTag = "nav_tab_home",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        A11y.buzz(view)
                        vm.selectTab(Tab.Home)
                    }
                )
                KrizNavTabItem(
                    label = "Files",
                    selectedIcon = AppIcons.Folder,
                    unselectedIcon = AppIcons.FolderOutlined,
                    selected = vm.tab == Tab.Files,
                    badgeCount = vm.docs.size,
                    testTag = "nav_tab_files",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        A11y.buzz(view)
                        vm.selectTab(Tab.Files)
                    }
                )

                // Center slot reserved for the elevated Smart Scan crest
                Spacer(Modifier.width(72.dp))

                KrizNavTabItem(
                    label = "Tools",
                    selectedIcon = AppIcons.GridTools,
                    unselectedIcon = AppIcons.GridToolsOutlined,
                    selected = vm.tab == Tab.Tools,
                    badgeCount = 0,
                    testTag = "nav_tab_tools",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        A11y.buzz(view)
                        vm.selectTab(Tab.Tools)
                    }
                )
                KrizNavTabItem(
                    label = "Me",
                    selectedIcon = Icons.Filled.Person,
                    unselectedIcon = Icons.Outlined.Person,
                    selected = vm.tab == Tab.Me,
                    badgeCount = 0,
                    testTag = "nav_tab_me",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        A11y.buzz(view)
                        vm.selectTab(Tab.Me)
                    }
                )
            }
        }

        // Elevated center Smart Scan button with architectural halo ring
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .offset(y = (-16).dp)
                .size(66.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .scale(scanScale)
                    .shadow(
                        elevation = 12.dp,
                        shape = CircleShape,
                        ambientColor = MaterialTheme.colorScheme.primary,
                        spotColor = MaterialTheme.colorScheme.primary
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF00C8B3),
                                Color(0xFF00A896),
                                Color(0xFF008476)
                            )
                        )
                    )
                    .clickable(
                        interactionSource = scanInteraction,
                        indication = ripple(bounded = true, color = Color.White),
                        onClick = {
                            A11y.buzz(view)
                            FirebaseBridge.logEvent("quick_scan_dock_tap")
                            vm.openCamera(fromEditor = false, mode = CameraMode.DOCS)
                        }
                    )
                    .testTag("nav_center_scan_button"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.SmartScan,
                    contentDescription = "Scan document",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
        }
    }
}

@Composable
private fun KrizNavTabItem(
    label: String,
    selectedIcon: ImageVector,
    unselectedIcon: ImageVector,
    selected: Boolean,
    badgeCount: Int,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val activeColor = MaterialTheme.colorScheme.primary
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant
    val pillBg by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f) else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_pill_bg"
    )
    val contentTint by animateColorAsState(
        targetValue = if (selected) activeColor else inactiveColor,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "nav_tint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "nav_icon_scale"
    )

    Box(
        modifier = modifier
            .height(52.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(24.dp))
            .background(pillBg)
            .clickable(onClick = onClick)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Box(contentAlignment = Alignment.TopEnd) {
                Icon(
                    imageVector = if (selected) selectedIcon else unselectedIcon,
                    contentDescription = label,
                    tint = contentTint,
                    modifier = Modifier
                        .size(22.dp)
                        .scale(iconScale)
                )
                if (badgeCount > 0 && !selected) {
                    Box(
                        modifier = Modifier
                            .offset(x = 6.dp, y = (-3).dp)
                            .clip(CircleShape)
                            .background(activeColor)
                            .padding(horizontal = 4.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                            color = Color.White,
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            lineHeight = 9.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 11.sp,
                lineHeight = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = contentTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
