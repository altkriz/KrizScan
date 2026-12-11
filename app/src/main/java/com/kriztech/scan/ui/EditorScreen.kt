package com.kriztech.scan.ui

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriztech.scan.CameraMode
import com.kriztech.scan.DocViewModel
import com.kriztech.scan.PendingEditorTool
import com.kriztech.scan.Screen
import com.kriztech.scan.Tab
import com.kriztech.scan.data.PageFormat
import com.kriztech.scan.data.PdfQualityPreset
import com.kriztech.scan.scan.AutoEnhance
import com.kriztech.scan.scan.BitmapUtil
import com.kriztech.scan.scan.Exporter
import com.kriztech.scan.scan.FILTERS
import com.kriztech.scan.scan.FilterOption
import com.kriztech.scan.scan.OverlayRenderer
import com.kriztech.scan.scan.WatermarkUtil
import com.kriztech.scan.scan.applyFilter
import com.kriztech.scan.scan.filterLabelFor
import com.kriztech.scan.scan.filterSummaryFor
import com.kriztech.scan.ui.theme.KrizCanvasLight
import com.kriztech.scan.util.ShareUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EditorScreen(vm: DocViewModel, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val page = vm.pages.getOrNull(vm.selectedPage)

    var cropMode by remember { mutableStateOf(false) }
    var showAdjustPanel by remember { mutableStateOf(false) }
    var watermarkDialog by remember { mutableStateOf(false) }
    var signStampDialog by remember { mutableStateOf(false) }
    var ocrDialog by remember { mutableStateOf(false) }
    var reorderDialog by remember { mutableStateOf(false) }
    var renameDialog by remember { mutableStateOf(false) }
    var exportDialog by remember { mutableStateOf(false) }
    var addDialog by remember { mutableStateOf(false) }
    var discardDialog by remember { mutableStateOf(false) }
    var exporting by remember { mutableStateOf(false) }
    var applyToAll by remember { mutableStateOf(false) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val bitmaps = withContext(Dispatchers.IO) {
                    uris.mapNotNull { BitmapUtil.loadFromUri(context, it, DocViewModel.MAX_IMPORT_DIM) }
                }
                if (bitmaps.isNotEmpty()) vm.addBitmaps(bitmaps)
                else snackbar.showSnackbar("Couldn't load those images")
            }
        }
    }

    // Consume pending tool requests launched from Home / Tools quick tiles
    LaunchedEffect(vm.screen, vm.pendingEditorTool, vm.autoCropNextPage, page?.id) {
        if (vm.screen == Screen.Editor && page != null) {
            if (vm.autoCropNextPage) {
                cropMode = true
                vm.consumeAutoCropNextPage()
            }
            when (vm.consumePendingEditorTool()) {
                PendingEditorTool.CROP -> cropMode = true
                PendingEditorTool.WATERMARK -> watermarkDialog = true
                PendingEditorTool.SIGN_STAMP -> signStampDialog = true
                PendingEditorTool.OCR -> ocrDialog = true
                PendingEditorTool.NONE -> Unit
            }
        }
    }

    if (page == null) {
        LaunchedEffect(Unit) { vm.selectTab(Tab.Home) }
        return
    }

    // Full rendered preview for active page
    val srcBitmap = page.bitmap
    val autoEnhance = vm.settings.autoEnhance
    val watermark = page.watermark
    val overlays = page.overlays
    var rendered by remember(srcBitmap, page.filterId, page.brightness, page.contrast, autoEnhance, watermark, overlays) {
        mutableStateOf<Bitmap?>(null)
    }
    LaunchedEffect(srcBitmap, page.filterId, page.brightness, page.contrast, autoEnhance, watermark, overlays) {
        rendered = withContext(Dispatchers.Default) {
            val base = applyFilter(srcBitmap, page.filterId, page.brightness, page.contrast)
            val enhanced = if (autoEnhance) AutoEnhance.apply(base) else base
            val wm = if (watermark != null) WatermarkUtil.apply(enhanced, watermark) else enhanced
            if (overlays.isNotEmpty()) OverlayRenderer.applyAll(wm, overlays) else wm
        }
    }

    // Live miniature filter preview thumbnails
    val filterThumbs = remember(srcBitmap) { mutableStateMapOf<String, Bitmap>() }
    LaunchedEffect(srcBitmap) {
        withContext(Dispatchers.Default) {
            val mini = BitmapUtil.fitMax(srcBitmap, 140)
            filterThumbs["original"] = mini
            for (opt in FILTERS) {
                if (opt.id == "original") continue
                val preview = runCatching { applyFilter(mini, opt.id, 0f, 1f) }.getOrDefault(mini)
                filterThumbs[opt.id] = preview
            }
        }
    }

    fun doExport(format: String, pageFormat: PageFormat, quality: PdfQualityPreset) {
        exportDialog = false
        exporting = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                Exporter.run(
                    context = context,
                    vm = vm,
                    format = format,
                    folder = vm.docFolder,
                    customTitle = vm.docTitle,
                    pageFormatOverride = pageFormat,
                    qualityOverride = quality
                )
            }
            exporting = false
            val sizeLabel = formatFileSize(result.totalBytes).takeIf { it.isNotEmpty() }?.let { " ($it)" } ?: ""
            val label = when (format) {
                "jpg" -> "JPGs$sizeLabel to Pictures/KrizScan"
                "both" -> "PDF + JPGs$sizeLabel to Download/KrizScan"
                else -> "PDF$sizeLabel to Download/KrizScan"
            }
            snackbar.showSnackbar("Exported $label")
            vm.newDoc()
            vm.selectTab(Tab.Home)
        }
    }

    fun sharePdfDirect(pageFormat: PageFormat, quality: PdfQualityPreset) {
        exportDialog = false
        exporting = true
        scope.launch {
            val f = withContext(Dispatchers.IO) {
                Exporter.makePdf(context, vm, pageFormatOverride = pageFormat, qualityOverride = quality)
            }
            exporting = false
            if (f != null) ShareUtil.shareFile(context, f, "application/pdf")
            else snackbar.showSnackbar("Couldn't generate PDF")
        }
    }

    BackHandler(enabled = cropMode) { cropMode = false }

    if (cropMode) {
        CropOverlay(
            bitmap = page.bitmap,
            onApply = { bmp ->
                vm.replaceSelected(bmp)
                cropMode = false
            },
            onCancel = { cropMode = false }
        )
        return
    }

    val teal = MaterialTheme.colorScheme.primary
    val isLight = MaterialTheme.colorScheme.background.red > 0.5f
    val canvasBg = if (isLight) KrizCanvasLight else MaterialTheme.colorScheme.background

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surface)
    ) {
        // ===== 1. Clean Top Bar (Exact Match to Screen 03) =====
        Surface(
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                // Top Row: Back + Editable Title + Pencil
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { discardDialog = true },
                        modifier = Modifier.testTag("editor_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { renameDialog = true }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = if (vm.docTitle.endsWith(".pdf", true)) vm.docTitle else "${vm.docTitle}.pdf",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Rename document",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Surface(
                        onClick = { vm.updateSimpleEditMode(!vm.simpleEditMode) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (vm.simpleEditMode) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (vm.simpleEditMode) teal.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .testTag("editor_mode_toggle")
                    ) {
                        Text(
                            text = if (vm.simpleEditMode) "Simple" else "Pro",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (vm.simpleEditMode) teal else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                // Second Row: Undo / Redo + Page X of Y + Export PDF Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { vm.undo() },
                            enabled = vm.canUndo,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("editor_undo_button")
                        ) {
                            Icon(
                                AppIcons.Undo,
                                contentDescription = "Undo",
                                tint = if (vm.canUndo) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = { vm.redo() },
                            enabled = vm.canRedo,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("editor_redo_button")
                        ) {
                            Icon(
                                AppIcons.Redo,
                                contentDescription = "Redo",
                                tint = if (vm.canRedo) MaterialTheme.colorScheme.onSurface
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (vm.pages.size > 1) {
                            IconButton(
                                onClick = { if (vm.selectedPage > 0) vm.selectPage(vm.selectedPage - 1) },
                                enabled = vm.selectedPage > 0,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.KeyboardArrowLeft, contentDescription = "Previous page", modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = "Page ${vm.selectedPage + 1} of ${vm.pages.size}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { reorderDialog = true }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                        if (vm.pages.size > 1) {
                            IconButton(
                                onClick = { if (vm.selectedPage < vm.pages.lastIndex) vm.selectPage(vm.selectedPage + 1) },
                                enabled = vm.selectedPage < vm.pages.lastIndex,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(Icons.Default.KeyboardArrowRight, contentDescription = "Next page", modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    Button(
                        onClick = { exportDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = teal,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(36.dp)
                            .testTag("editor_export_pdf_button")
                    ) {
                        Text("Export PDF", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        // ===== 2. Document Preview Canvas =====
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(canvasBg)
                .padding(horizontal = 18.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            val bmp = rendered ?: srcBitmap
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.White,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxSize()
            ) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Document page ${vm.selectedPage + 1}",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White)
                )
            }
            if (rendered == null) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth(0.5f)
                        .align(Alignment.TopCenter),
                    color = teal
                )
            }
        }

        // ===== 3. Bottom Pro Deck (Exact Match to Screen 03) =====
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                // Optional Brightness/Contrast + Auto-Enhance + Apply All drawer
                if (showAdjustPanel) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Brightness & Contrast", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Auto-Enhance", style = MaterialTheme.typography.labelSmall)
                                Spacer(Modifier.width(6.dp))
                                Switch(
                                    checked = vm.settings.autoEnhance,
                                    onCheckedChange = { vm.updateSettings(vm.settings.copy(autoEnhance = it)) }
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Bright", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(48.dp))
                            Slider(
                                value = page.brightness,
                                onValueChange = { vm.setBrightness(it, applyToAll) },
                                valueRange = -3f..3f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Contr.", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(48.dp))
                            Slider(
                                value = page.contrast,
                                onValueChange = { vm.setContrast(it, applyToAll) },
                                valueRange = 0.5f..2.0f,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (vm.pages.size > 1) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Apply to all ${vm.pages.size} pages", style = MaterialTheme.typography.labelSmall)
                                    Spacer(Modifier.width(6.dp))
                                    Switch(checked = applyToAll, onCheckedChange = { applyToAll = it })
                                }
                            } else {
                                Spacer(Modifier.width(1.dp))
                            }
                            TextButton(onClick = { vm.resetAdjustments(applyToAll) }) {
                                Text("Reset", fontSize = 12.sp)
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                // Filter Preview Thumbnail Strip
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(FILTERS, key = { it.id }) { opt ->
                        FilterThumbnailItem(
                            option = opt,
                            thumbnail = filterThumbs[opt.id] ?: filterThumbs["original"],
                            selected = page.filterId == opt.id,
                            onClick = { vm.setFilter(opt.id, applyToAll) }
                        )
                    }
                }

                // Mint Active Filter Status Strip (Exact Match to Screen 03!)
                Surface(
                    onClick = { showAdjustPanel = !showAdjustPanel },
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = teal,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${filterLabelFor(page.filterId)} Applied • ${filterSummaryFor(page.filterId)} ${vm.settings.captureDpi} DPI",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                // Quick multi-page thumbnail bar when editing multiple shared/imported images in Simple Edit
                if (vm.simpleEditMode && vm.pages.size > 1) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                            .padding(vertical = 6.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(vm.pages.size) { idx ->
                            val isSel = idx == vm.selectedPage
                            Surface(
                                onClick = { vm.selectPage(idx) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSel) teal else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, if (isSel) teal else MaterialTheme.colorScheme.outline)
                            ) {
                                Text(
                                    text = "Page ${idx + 1}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                        item {
                            Surface(
                                onClick = { addDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = "+ Add",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = teal,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                // Bottom Action Bar — streamlined Simple Edit bar vs full 6-tool Pro bar
                if (vm.simpleEditMode) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EditorDockAction(
                            label = "Crop",
                            icon = AppIcons.Crop,
                            active = false,
                            modifier = Modifier.testTag("editor_crop_button"),
                            onClick = { cropMode = true }
                        )
                        EditorDockAction(
                            label = "Rotate",
                            icon = AppIcons.Rotate,
                            active = false,
                            modifier = Modifier.testTag("editor_rotate_button"),
                            onClick = { vm.rotateSelected() }
                        )
                        EditorDockAction(
                            label = "Filters",
                            icon = AppIcons.FilterSpark,
                            active = showAdjustPanel || page.filterId != "original",
                            modifier = Modifier.testTag("editor_filters_button"),
                            onClick = { showAdjustPanel = !showAdjustPanel }
                        )
                        EditorDockAction(
                            label = "Pages (${vm.pages.size})",
                            icon = AppIcons.Reorder,
                            active = false,
                            modifier = Modifier.testTag("editor_reorder_button"),
                            onClick = { reorderDialog = true }
                        )
                        EditorDockAction(
                            label = "Pro Tools",
                            icon = AppIcons.Tune,
                            active = false,
                            modifier = Modifier.testTag("editor_switch_pro_button"),
                            onClick = { vm.updateSimpleEditMode(false) }
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        EditorDockAction(
                            label = "Crop & Rotate",
                            icon = AppIcons.Crop,
                            active = false,
                            modifier = Modifier.testTag("editor_crop_button"),
                            onClick = { cropMode = true }
                        )
                        EditorDockAction(
                            label = "Filters",
                            icon = AppIcons.FilterSpark,
                            active = showAdjustPanel || page.filterId != "original",
                            modifier = Modifier.testTag("editor_filters_button"),
                            onClick = { showAdjustPanel = !showAdjustPanel }
                        )
                        EditorDockAction(
                            label = "Sign & Stamp",
                            icon = AppIcons.SignStamp,
                            active = page.overlays.isNotEmpty(),
                            modifier = Modifier.testTag("editor_sign_button"),
                            onClick = { signStampDialog = true }
                        )
                        EditorDockAction(
                            label = "Watermark",
                            icon = AppIcons.Watermark,
                            active = page.watermark != null,
                            modifier = Modifier.testTag("editor_watermark_button"),
                            onClick = { watermarkDialog = true }
                        )
                        EditorDockAction(
                            label = "OCR Text",
                            icon = AppIcons.Ocr,
                            active = vm.docOcrText.isNotBlank(),
                            modifier = Modifier.testTag("editor_ocr_button"),
                            onClick = { ocrDialog = true }
                        )
                        EditorDockAction(
                            label = "Reorder",
                            icon = AppIcons.Reorder,
                            active = false,
                            modifier = Modifier.testTag("editor_reorder_button"),
                            onClick = { reorderDialog = true }
                        )
                    }
                }
            }
        }
    }

    // ===== Modals & Dialogs =====
    if (exporting) {
        LoadingOverlay("Exporting 300 DPI document…")
    }

    if (watermarkDialog) {
        WatermarkDialog(
            initial = page.watermark,
            pageCount = vm.pages.size,
            onApply = { wm, all ->
                vm.setWatermark(wm, all)
                watermarkDialog = false
                scope.launch {
                    snackbar.showSnackbar(if (wm != null) "Watermark applied" else "Watermark removed")
                }
            },
            onDismiss = { watermarkDialog = false }
        )
    }

    if (signStampDialog) {
        SignStampDialog(
            hasExistingOverlays = page.overlays.isNotEmpty(),
            pageCount = vm.pages.size,
            onApply = { overlay, all ->
                vm.addOverlay(overlay, all)
                signStampDialog = false
                scope.launch { snackbar.showSnackbar("Signature / Stamp placed") }
            },
            onClearAll = { all ->
                vm.clearOverlays(all)
                signStampDialog = false
                scope.launch { snackbar.showSnackbar("Overlays cleared") }
            },
            onDismiss = { signStampDialog = false }
        )
    }

    if (ocrDialog) {
        OcrSheetDialog(
            vm = vm,
            onMessage = { msg -> scope.launch { snackbar.showSnackbar(msg) } },
            onDismiss = { ocrDialog = false }
        )
    }

    if (reorderDialog) {
        ReorderDialog(
            vm = vm,
            onAddPage = { addDialog = true },
            onDismiss = { reorderDialog = false }
        )
    }

    if (renameDialog) {
        var tempTitle by remember(vm.docTitle) { mutableStateOf(vm.docTitle.removeSuffix(".pdf")) }
        AlertDialog(
            onDismissRequest = { renameDialog = false },
            title = { Text("Document Name & Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = tempTitle,
                        onValueChange = { tempTitle = it },
                        singleLine = true,
                        label = { Text("File name") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Folder", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(vm.folders) { folder ->
                            FilterChip(
                                selected = vm.docFolder.equals(folder, ignoreCase = true),
                                onClick = { vm.docFolder = folder },
                                label = { Text(folder) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (tempTitle.isNotBlank()) vm.docTitle = tempTitle.trim()
                    renameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (exportDialog) {
        ExportCompressDialog(
            vm = vm,
            onExport = { fmt, pageFmt, quality -> doExport(fmt, pageFmt, quality) },
            onSharePdf = { pageFmt, quality -> sharePdfDirect(pageFmt, quality) },
            onDismiss = { exportDialog = false }
        )
    }

    if (addDialog) {
        AlertDialog(
            onDismissRequest = { addDialog = false },
            title = { Text("Add Page") },
            text = { Text("Scan another page with Smart Camera or pick images from your gallery.") },
            confirmButton = {
                Row {
                    TextButton(onClick = {
                        addDialog = false
                        vm.openCamera(fromEditor = true, mode = CameraMode.DOCS)
                    }) { Text("Camera") }
                    TextButton(onClick = {
                        addDialog = false
                        galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text("Gallery") }
                }
            },
            dismissButton = {
                TextButton(onClick = { addDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (discardDialog) {
        AlertDialog(
            onDismissRequest = { discardDialog = false },
            title = { Text("Leave Editor?") },
            text = { Text("Unsaved edits to this scan will be discarded unless you export first.") },
            confirmButton = {
                TextButton(onClick = {
                    discardDialog = false
                    vm.newDoc()
                    vm.selectTab(Tab.Home)
                }) { Text("Discard", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { discardDialog = false }) { Text("Keep Editing") }
                    TextButton(onClick = {
                        discardDialog = false
                        exportDialog = true
                    }) { Text("Export") }
                }
            }
        )
    }
}

@Composable
private fun FilterThumbnailItem(
    option: FilterOption,
    thumbnail: Bitmap?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val teal = MaterialTheme.colorScheme.primary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(width = 56.dp, height = 66.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) teal else MaterialTheme.colorScheme.outline,
                    shape = RoundedCornerShape(8.dp)
                )
        ) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail.asImageBitmap(),
                    contentDescription = option.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (option.hasSparkle) {
                Surface(
                    shape = RoundedCornerShape(bottomStart = 6.dp),
                    color = teal,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Icon(
                        AppIcons.Sparkle,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .padding(2.dp)
                            .size(10.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = option.label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) teal else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EditorDockAction(
    label: String,
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val teal = MaterialTheme.colorScheme.primary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(if (active) MaterialTheme.colorScheme.primaryContainer else Color.Transparent),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) teal else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) teal else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
    }
}
