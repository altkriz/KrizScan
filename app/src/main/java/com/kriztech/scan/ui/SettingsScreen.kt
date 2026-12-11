package com.kriztech.scan.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kriztech.scan.BuildConfig
import com.kriztech.scan.DocViewModel
import com.kriztech.scan.R
import com.kriztech.scan.data.PageFormat
import com.kriztech.scan.data.PdfQualityPreset
import com.kriztech.scan.scan.FILTERS
import com.kriztech.scan.update.UpdateChecker
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(vm: DocViewModel, snackbar: SnackbarHostState) {
    val s = vm.settings
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val inboxLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            vm.updateSettings(vm.settings.copy(inboxUri = uri.toString(), inboxEnabled = true))
            scope.launch { snackbar.showSnackbar("Inbox folder set") }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            "Me & Settings",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(12.dp))

        // Branded Local & Private Identity Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.kriz_scan_logo),
                    contentDescription = "KrizScan Logo",
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "KrizScan Workspace",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "${vm.docs.size} saved docs • ${vm.folders.size} folders • v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            AppIcons.ShieldCheck,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "100% Local & Private • No Cloud Uploads",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(18.dp))

        // ===== 1. Appearance / Theme Switcher (Default Light Mode) =====
        SectionTitle("Appearance & Theme")
        Text(
            "Defaults to clean Light mode. Switch anytime between Light, Dark, or System.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("light" to "Light", "dark" to "Dark", "system" to "System").forEach { (id, label) ->
                val selected = s.theme == id
                Surface(
                    onClick = { vm.updateSettings(s.copy(theme = id)) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("theme_option_$id"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                ) {
                    Box(
                        modifier = Modifier.padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 16.dp))

        // ===== 2. Smart Scan & Filter Defaults =====
        SectionTitle("Smart Scan & Filters")
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Auto-Capture Documents", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                    "Automatically capture when 4 document corners lock steady",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = s.autoCapture,
                onCheckedChange = { vm.updateSettings(s.copy(autoCapture = it)) }
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text("Auto-Enhance Pages", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                Text(
                    "Automatically brighten white backgrounds and sharpen text",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = s.autoEnhance,
                onCheckedChange = { vm.updateSettings(s.copy(autoEnhance = it)) }
            )
        }
        Spacer(Modifier.height(10.dp))
        Text("Default filter for new scans", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(FILTERS.take(8)) { f ->
                FilterChip(
                    selected = s.defaultFilter == f.id,
                    onClick = { vm.updateSettings(s.copy(defaultFilter = f.id)) },
                    label = { Text(f.label) }
                )
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 16.dp))

        // ===== 3. PDF & Export Quality =====
        SectionTitle("PDF & Export Quality")
        Text("Page format", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PageFormat.entries) { f ->
                FilterChip(
                    selected = s.pageFormat == f.name,
                    onClick = { vm.updateSettings(s.copy(pageFormat = f.name)) },
                    label = { Text(f.label) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        PdfQualityPreset.entries.forEach { q ->
            RadioRow(
                label = q.label,
                hint = "${q.targetDpi} dpi output resolution",
                selected = s.pdfQuality == q.name,
                onClick = { vm.updateSettings(s.copy(pdfQuality = q.name, captureDpi = q.targetDpi)) }
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(
            "JPEG Export Quality: ${s.jpegQuality}%",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Slider(
            value = s.jpegQuality.toFloat(),
            onValueChange = { vm.updateSettings(s.copy(jpegQuality = it.toInt())) },
            valueRange = 90f..100f
        )

        HorizontalDivider(Modifier.padding(vertical = 16.dp))

        // ===== 4. Local Inbox Folder (SAF) =====
        SectionTitle("Local Inbox Folder")
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    "Mirror every exported file to a local folder on your device",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (s.inboxEnabled && s.inboxUri.isNotBlank()) {
                    Text(
                        "Folder active",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            Switch(
                checked = s.inboxEnabled,
                onCheckedChange = { on ->
                    if (on && s.inboxUri.isBlank()) inboxLauncher.launch(null)
                    else vm.updateSettings(s.copy(inboxEnabled = on))
                }
            )
        }
        if (s.inboxEnabled && s.inboxUri.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            OutlinedButton(onClick = { inboxLauncher.launch(null) }, shape = RoundedCornerShape(12.dp)) {
                Text("Change local folder")
            }
        }

        HorizontalDivider(Modifier.padding(vertical = 16.dp))

        // ===== 5. Accessibility Mode =====
        SectionTitle("Accessibility Mode")
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "Spoken camera feedback, haptic buzz, and hardware volume-key shutter",
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Switch(
                checked = s.accessibilityEnabled,
                onCheckedChange = { vm.updateSettings(s.copy(accessibilityEnabled = it)) }
            )
        }

        HorizontalDivider(Modifier.padding(vertical = 16.dp))

        // ===== 6. App Updates & About KrizScan =====
        SectionTitle("Updates & About KrizScan")
        val updateHint = when {
            vm.updateChecking -> "Checking GitHub Releases…"
            vm.latestUpdate != null -> "Version ${vm.latestUpdate!!.versionName} available"
            vm.noUpdateFound -> "You're on the latest build (${BuildConfig.VERSION_NAME})"
            else -> "Installed version ${BuildConfig.VERSION_NAME}"
        }
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                updateHint,
                Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (vm.latestUpdate != null && !vm.updateChecking) {
                Button(onClick = { vm.openUpdateDialog() }, shape = RoundedCornerShape(10.dp)) {
                    Text("Install")
                }
            } else {
                OutlinedButton(
                    enabled = !vm.updateChecking,
                    shape = RoundedCornerShape(10.dp),
                    onClick = {
                        scope.launch {
                            vm.beginUpdateCheck(manual = true)
                            vm.finishUpdateCheck(
                                runCatching { UpdateChecker.check() }.getOrNull(),
                                manual = true
                            )
                        }
                    }
                ) {
                    Text(if (vm.updateChecking) "Checking…" else "Check")
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    "KrizScan • Local-First Pro Scanner",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "OpenCV 4.13 perspective & filter engine • On-device ML Kit OCR & QR • Adaptive <500 KB PDF compressor • Signatures, stamps & multi-image Share-to-Edit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Package: ${BuildConfig.APPLICATION_ID} • v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clickable {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/altkriz/KrizScan")))
                    }
                }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("GitHub Repository", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text("altkriz/KrizScan", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        Row(
            Modifier
                .fillMaxWidth()
                .clickable {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/altkriz")))
                    }
                }
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Developer", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text("@altkriz", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun RadioRow(label: String, hint: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(Modifier.padding(start = 8.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
