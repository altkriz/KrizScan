package com.kriztech.scan.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kriztech.scan.CameraMode
import com.kriztech.scan.DocViewModel
import com.kriztech.scan.PendingEditorTool
import com.kriztech.scan.R
import com.kriztech.scan.scan.BitmapUtil
import com.kriztech.scan.scan.PdfImport
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ToolsScreen(vm: DocViewModel, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingTool by remember { mutableStateOf(PendingEditorTool.NONE) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        val tool = pendingTool
        pendingTool = PendingEditorTool.NONE
        if (uris.isNotEmpty()) {
            scope.launch {
                val bitmaps = withContext(Dispatchers.IO) {
                    uris.mapNotNull { BitmapUtil.loadFromUri(context, it, DocViewModel.MAX_IMPORT_DIM) }
                }
                if (bitmaps.isNotEmpty()) {
                    vm.addBitmaps(bitmaps, openEditor = true, pendingTool = tool)
                } else {
                    snackbar.showSnackbar("Couldn't load selected images")
                }
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val pages = withContext(Dispatchers.IO) {
                    uris.flatMap { uri -> PdfImport.renderAll(context, uri).orEmpty() }
                }
                if (pages.isNotEmpty()) {
                    snackbar.showSnackbar("Loaded ${pages.size} page${if (pages.size > 1) "s" else ""} from PDF")
                    vm.addPdfPages(pages)
                } else {
                    snackbar.showSnackbar("Couldn't read selected PDF")
                }
            }
        }
    }

    fun pickImageForTool(tool: PendingEditorTool) {
        if (vm.pages.isNotEmpty()) {
            vm.openEditorWithTool(tool)
        } else {
            pendingTool = tool
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Tools",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "All document, PDF, OCR, and signing tools run 100% offline",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Image(
                    painter = painterResource(R.drawable.kriz_scan_logo),
                    contentDescription = "KrizScan",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }
        }

        item {
            ToolCategoryHeader("Capture & Scan")
        }
        item {
            ToolRowPair(
                left = ToolCardData("Smart Scan", "Auto-detect & warp", AppIcons.SmartScan) {
                    vm.openCamera(fromEditor = false, mode = CameraMode.DOCS)
                },
                right = ToolCardData("ID Card", "Front & back on A4", AppIcons.IdCard) {
                    vm.openCamera(fromEditor = false, mode = CameraMode.ID_CARD)
                }
            )
        }
        item {
            ToolRowPair(
                left = ToolCardData("Batch Scan", "Multi-page capture", AppIcons.BatchScan) {
                    vm.openCamera(fromEditor = false, mode = CameraMode.BATCH)
                },
                right = ToolCardData("Book Mode", "Split 2-page spread", AppIcons.Book) {
                    vm.openCamera(fromEditor = false, mode = CameraMode.BOOK)
                }
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            ToolCategoryHeader("PDF & Conversion")
        }
        item {
            ToolRowPair(
                left = ToolCardData("Import Images", "Photos to PDF", AppIcons.Gallery) {
                    pendingTool = PendingEditorTool.NONE
                    galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                right = ToolCardData("PDF Merge / Edit", "Combine & edit PDFs", AppIcons.PdfDoc) {
                    pdfLauncher.launch(arrayOf("application/pdf"))
                }
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            ToolCategoryHeader("Protect, Sign & Extract")
        }
        item {
            ToolRowPair(
                left = ToolCardData("Watermark", "Custom text overlay", AppIcons.Watermark) {
                    pickImageForTool(PendingEditorTool.WATERMARK)
                },
                right = ToolCardData("Sign & Stamp", "Handwritten & seals", AppIcons.SignStamp) {
                    pickImageForTool(PendingEditorTool.SIGN_STAMP)
                }
            )
        }
        item {
            ToolRowPair(
                left = ToolCardData("OCR Text", "On-device recognition", AppIcons.Ocr) {
                    pickImageForTool(PendingEditorTool.OCR)
                },
                right = ToolCardData("QR & Barcode", "Instant code reader", AppIcons.QrCode) {
                    vm.openCamera(fromEditor = false, mode = CameraMode.QR_OCR)
                }
            )
        }
        item { Spacer(Modifier.height(16.dp)) }
    }
}

private data class ToolCardData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
private fun ToolCategoryHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun ToolRowPair(left: ToolCardData, right: ToolCardData) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ProToolCard(left, Modifier.weight(1f))
        ProToolCard(right, Modifier.weight(1f))
    }
}

@Composable
private fun ProToolCard(data: ToolCardData, modifier: Modifier = Modifier) {
    Surface(
        onClick = data.onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = data.icon,
                        contentDescription = data.title,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = data.title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = data.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
