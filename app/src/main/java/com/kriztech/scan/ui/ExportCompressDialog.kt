package com.kriztech.scan.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriztech.scan.DocViewModel
import com.kriztech.scan.data.PageFormat
import com.kriztech.scan.data.PdfQualityPreset
import com.kriztech.scan.scan.Exporter
import com.kriztech.scan.scan.PdfExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ExportCompressDialog(
    vm: DocViewModel,
    onExport: (format: String, pageFormat: PageFormat, quality: PdfQualityPreset) -> Unit,
    onSharePdf: (pageFormat: PageFormat, quality: PdfQualityPreset) -> Unit,
    onDismiss: () -> Unit
) {
    val initialQuality = remember {
        val saved = PdfQualityPreset.fromName(vm.settings.pdfQuality, PdfQualityPreset.STANDARD)
        if (saved == PdfQualityPreset.SMALL) PdfQualityPreset.VERY_SMALL else saved
    }
    var selectedQuality by remember { mutableStateOf(initialQuality) }
    var selectedPageFormat by remember {
        mutableStateOf(PageFormat.fromName(vm.settings.pageFormat, PageFormat.FIT_TO_IMAGE))
    }

    // Live estimated file sizes per preset for the selected page format
    val estimatedSizes = remember(selectedPageFormat) { mutableStateMapOf<PdfQualityPreset, Long>() }
    var calculating by remember(selectedPageFormat) { mutableStateOf(true) }

    LaunchedEffect(selectedPageFormat, vm.pages.size) {
        calculating = true
        val autoEnhance = vm.settings.autoEnhance
        val pageCount = vm.pages.size
        withContext(Dispatchers.Default) {
            // Render sample pages once so switching/computing all 3 presets is blazing fast
            val sampleIndices = if (pageCount <= 4) {
                (0 until pageCount).toList()
            } else {
                listOf(0, pageCount / 3, (pageCount * 2) / 3, pageCount - 1).distinct()
            }
            val renderedCache = HashMap<Int, android.graphics.Bitmap>(sampleIndices.size)
            for (idx in sampleIndices) {
                renderedCache[idx] = Exporter.renderPage(vm, idx, autoEnhance)
            }
            for (preset in PdfQualityPreset.QUICK_PRESETS) {
                val est = PdfExporter.estimatePdfSizeBytes(
                    pageCount = pageCount,
                    renderPage = { i -> renderedCache[i] ?: Exporter.renderPage(vm, i, autoEnhance) },
                    pageFormat = selectedPageFormat,
                    quality = preset
                )
                withContext(Dispatchers.Main) {
                    estimatedSizes[preset] = est
                }
            }
        }
        calculating = false
    }

    val activeEstimate = estimatedSizes[selectedQuality]
    val printEstimate = estimatedSizes[PdfQualityPreset.HIGH]
    val savingsPct = if (activeEstimate != null && printEstimate != null && printEstimate > activeEstimate && selectedQuality != PdfQualityPreset.HIGH) {
        (((printEstimate - activeEstimate) * 100L) / printEstimate).toInt().coerceIn(1, 95)
    } else 0
    val underPortalLimit = activeEstimate != null && activeEstimate <= 500_000L

    val teal = MaterialTheme.colorScheme.primary

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    "Export & Compress PDF",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${vm.docTitle.removeSuffix(".pdf")}.pdf • ${vm.pages.size} page${if (vm.pages.size > 1) "s" else ""}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live Size Preview Banner
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_size_preview_banner"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, teal.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Estimated PDF Size",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (activeEstimate != null) {
                                    Text(
                                        text = "~${formatFileSize(activeEstimate)}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = teal
                                    )
                                    if (savingsPct > 0) {
                                        Spacer(Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = teal.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = "$savingsPct% smaller",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = teal,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                } else {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = teal
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Calculating size…",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                        if (underPortalLimit) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = teal
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = "Portal Ready",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                // One-Tap Compression Presets
                Text(
                    "Compression Preset",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    PdfQualityPreset.QUICK_PRESETS.forEach { preset ->
                        val selected = selectedQuality == preset
                        val est = estimatedSizes[preset]
                        Surface(
                            onClick = { selectedQuality = preset },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("pdf_preset_${preset.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) teal else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = preset.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) teal else MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = preset.subtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                if (est != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (selected) teal else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = formatFileSize(est),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                        )
                                    }
                                } else if (calculating) {
                                    Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(strokeWidth = 1.8.dp, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Page Format chips
                Text(
                    "Page Size",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(PageFormat.entries) { fmt ->
                        FilterChip(
                            selected = selectedPageFormat == fmt,
                            onClick = { selectedPageFormat = fmt },
                            label = { Text(fmt.shortLabel, fontSize = 12.sp) }
                        )
                    }
                }

                // Destination folder chips
                Text(
                    "Save to Folder",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(vm.folders) { folder ->
                        FilterChip(
                            selected = vm.docFolder.equals(folder, ignoreCase = true),
                            onClick = { vm.docFolder = folder },
                            label = { Text(folder, fontSize = 12.sp) }
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))

                // Primary Save PDF CTA showing live size
                Button(
                    onClick = { onExport("pdf", selectedPageFormat, selectedQuality) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("export_save_pdf_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    val sizeSuffix = activeEstimate?.let { " (~${formatFileSize(it)})" } ?: ""
                    Text("Save PDF$sizeSuffix", fontWeight = FontWeight.Bold)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { onSharePdf(selectedPageFormat, selectedQuality) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_share_pdf_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Share PDF", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onExport("both", selectedPageFormat, selectedQuality) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("PDF + JPG", maxLines = 1)
                    }
                }

                TextButton(
                    onClick = { onExport("jpg", selectedPageFormat, selectedQuality) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save as JPG Images Only")
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
