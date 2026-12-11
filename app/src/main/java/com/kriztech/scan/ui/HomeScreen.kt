package com.kriztech.scan.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kriztech.scan.CameraMode
import com.kriztech.scan.DocViewModel
import com.kriztech.scan.PendingEditorTool
import com.kriztech.scan.R
import com.kriztech.scan.Tab
import com.kriztech.scan.data.DocRecord
import com.kriztech.scan.scan.BitmapUtil
import com.kriztech.scan.scan.PdfImport
import com.kriztech.scan.util.ShareUtil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class SortOption(val label: String) {
    NEWEST("Newest first"),
    NAME_ASC("Name (A–Z)"),
    SIZE_DESC("Largest first")
}

@Composable
fun HomeScreen(vm: DocViewModel, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("ALL") }
    var sortOption by remember { mutableStateOf(SortOption.NEWEST) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var showPdfToolsDialog by remember { mutableStateOf(false) }
    var pendingPickTool by remember { mutableStateOf(PendingEditorTool.NONE) }
    var viewingDoc by remember { mutableStateOf<DocRecord?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        val tool = pendingPickTool
        pendingPickTool = PendingEditorTool.NONE
        if (uris.isNotEmpty()) {
            scope.launch {
                val bitmaps = withContext(Dispatchers.IO) {
                    uris.mapNotNull { BitmapUtil.loadFromUri(context, it, DocViewModel.MAX_IMPORT_DIM) }
                }
                if (bitmaps.isNotEmpty()) {
                    vm.addBitmaps(bitmaps, openEditor = true, pendingTool = tool)
                } else {
                    snackbar.showSnackbar("Couldn't load those images")
                }
            }
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val allPages = withContext(Dispatchers.IO) {
                    uris.flatMap { uri -> PdfImport.renderAll(context, uri).orEmpty() }
                }
                if (allPages.isNotEmpty()) {
                    snackbar.showSnackbar("Imported ${allPages.size} page${if (allPages.size > 1) "s" else ""}")
                    vm.addPdfPages(allPages)
                } else {
                    snackbar.showSnackbar("Couldn't read that PDF")
                }
            }
        }
    }

    val voiceSearchLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) searchQuery = spoken
        }
    }

    LaunchedEffect(Unit) { vm.refreshDocs() }

    val filteredDocs = remember(vm.docs, searchQuery, selectedFolder, sortOption) {
        val byFolder = if (selectedFolder == "ALL") vm.docs
        else vm.docs.filter { it.folder.equals(selectedFolder, ignoreCase = true) }

        val byQuery = if (searchQuery.isBlank()) byFolder else {
            val q = searchQuery.trim()
            byFolder.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.folder.contains(q, ignoreCase = true) ||
                    it.searchText.contains(q, ignoreCase = true)
            }
        }
        when (sortOption) {
            SortOption.NEWEST -> byQuery.sortedByDescending { it.timestamp }
            SortOption.NAME_ASC -> byQuery.sortedBy { it.title.lowercase(Locale.US) }
            SortOption.SIZE_DESC -> byQuery.sortedByDescending { it.sizeBytes }
        }
    }

    fun launchToolForImageOrActive(tool: PendingEditorTool) {
        if (vm.pages.isNotEmpty()) {
            vm.openEditorWithTool(tool)
        } else {
            pendingPickTool = tool
            galleryLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // ===== 1. Brand Header =====
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(R.drawable.kriz_scan_logo),
                                contentDescription = "KrizScan icon",
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "KrizScan",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AppIcons.ShieldCheck,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Local & Private • Offline Encryption",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    Surface(
                        onClick = { vm.selectTab(Tab.Me) },
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("home_profile_button"),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(R.drawable.kriz_scan_logo),
                                contentDescription = "KrizScan Settings",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
            }

            // ===== 2. Search Bar =====
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Search docs, tags, OCR text...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("home_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(
                                            RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                            RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                                        )
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "Search KrizScan documents")
                                    }
                                    runCatching { voiceSearchLauncher.launch(intent) }
                                        .onFailure {
                                            scope.launch { snackbar.showSnackbar("Voice search not available on this device") }
                                        }
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    AppIcons.Mic,
                                    contentDescription = "Voice search",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { showSortMenu = true },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("home_sort_button")
                            ) {
                                Icon(
                                    AppIcons.Tune,
                                    contentDescription = "Sort & Filter",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showSortMenu,
                                onDismissRequest = { showSortMenu = false }
                            ) {
                                SortOption.entries.forEach { opt ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                opt.label,
                                                fontWeight = if (sortOption == opt) FontWeight.Bold else FontWeight.Normal,
                                                color = if (sortOption == opt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            sortOption = opt
                                            showSortMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ===== 3. Quick Tools (4x2 Exact Grid) =====
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quick Tools",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "8 Tools",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { vm.selectTab(Tab.Tools) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        QuickToolTile(
                            label = "Smart Scan",
                            icon = AppIcons.SmartScan,
                            highlighted = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tool_smart_scan"),
                            onClick = { vm.openCamera(fromEditor = false, mode = CameraMode.DOCS) }
                        )
                        QuickToolTile(
                            label = "ID Card",
                            icon = AppIcons.IdCard,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tool_id_card"),
                            onClick = { vm.openCamera(fromEditor = false, mode = CameraMode.ID_CARD) }
                        )
                        QuickToolTile(
                            label = "Batch Scan",
                            icon = AppIcons.BatchScan,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tool_batch_scan"),
                            onClick = { vm.openCamera(fromEditor = false, mode = CameraMode.BATCH) }
                        )
                        QuickToolTile(
                            label = "PDF Tools",
                            icon = AppIcons.PdfDoc,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tool_pdf_tools"),
                            onClick = { showPdfToolsDialog = true }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        QuickToolTile(
                            label = "Import Images",
                            icon = AppIcons.Gallery,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tool_import_images"),
                            onClick = {
                                pendingPickTool = PendingEditorTool.NONE
                                galleryLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        QuickToolTile(
                            label = "Watermark",
                            icon = AppIcons.Watermark,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tool_watermark"),
                            onClick = { launchToolForImageOrActive(PendingEditorTool.WATERMARK) }
                        )
                        QuickToolTile(
                            label = "Sign & Stamp",
                            icon = AppIcons.SignStamp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tool_sign_stamp"),
                            onClick = { launchToolForImageOrActive(PendingEditorTool.SIGN_STAMP) }
                        )
                        QuickToolTile(
                            label = "OCR Text",
                            icon = AppIcons.Ocr,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("tool_ocr_text"),
                            onClick = { launchToolForImageOrActive(PendingEditorTool.OCR) }
                        )
                    }
                }
            }

            // ===== 4. Folder Filter Pills =====
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    item {
                        FolderPill(
                            label = "All Docs (${vm.docs.size})",
                            selected = selectedFolder == "ALL",
                            onClick = { selectedFolder = "ALL" }
                        )
                    }
                    items(vm.folders) { folder ->
                        FolderPill(
                            label = folder,
                            selected = selectedFolder.equals(folder, ignoreCase = true),
                            onClick = { selectedFolder = folder }
                        )
                    }
                    item {
                        Surface(
                            onClick = { showNewFolderDialog = true },
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(
                                text = "+ Folder",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // ===== 5. Recent Documents Section =====
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Documents",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (vm.docs.isNotEmpty()) {
                        Text(
                            text = "View all",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { vm.selectTab(Tab.Files) }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (filteredDocs.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(R.drawable.kriz_scan_logo),
                                contentDescription = "KrizScan",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) "No matching documents" else "Ready to scan",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = if (searchQuery.isNotBlank()) {
                                    "Try a different filename, folder tag, or OCR keyword."
                                } else {
                                    "Tap + Scan to capture crisp 300 DPI documents, ID cards, or multi-page PDFs — 100% offline."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(filteredDocs.take(12), key = { it.id }) { doc ->
                    RecentDocumentRowCard(
                        doc = doc,
                        onClick = { viewingDoc = doc },
                        onShare = {
                            when {
                                doc.pdfUri != null -> ShareUtil.shareUri(context, Uri.parse(doc.pdfUri), "application/pdf")
                                doc.jpgUris.isNotEmpty() -> ShareUtil.shareUri(context, Uri.parse(doc.jpgUris[0]), "image/jpeg")
                            }
                        },
                        onEdit = { vm.reopenDocInEditor(context, doc) },
                        onDelete = {
                            vm.deleteDoc(doc.id)
                            scope.launch { snackbar.showSnackbar("Document deleted") }
                        }
                    )
                }
            }
        }
    }

    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("Create Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    singleLine = true,
                    label = { Text("Folder name") },
                    placeholder = { Text("e.g. Invoices, Travel") }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val trimmed = newFolderName.trim()
                    if (trimmed.isNotEmpty()) {
                        vm.addFolder(trimmed)
                        selectedFolder = trimmed
                    }
                    newFolderName = ""
                    showNewFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPdfToolsDialog) {
        AlertDialog(
            onDismissRequest = { showPdfToolsDialog = false },
            title = { Text("PDF Tools") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PdfToolOptionRow(
                        title = "Import & Edit PDF",
                        subtitle = "Open a PDF to crop, filter, sign, or watermark pages",
                        onClick = {
                            showPdfToolsDialog = false
                            pdfLauncher.launch(arrayOf("application/pdf"))
                        }
                    )
                    PdfToolOptionRow(
                        title = "Merge Multiple PDFs",
                        subtitle = "Select 2 or more PDF files and combine into one PDF",
                        onClick = {
                            showPdfToolsDialog = false
                            pdfLauncher.launch(arrayOf("application/pdf"))
                        }
                    )
                    PdfToolOptionRow(
                        title = "Images to PDF",
                        subtitle = "Pick multiple gallery photos and export as a crisp PDF",
                        onClick = {
                            showPdfToolsDialog = false
                            pendingPickTool = PendingEditorTool.NONE
                            galleryLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showPdfToolsDialog = false }) { Text("Close") }
            }
        )
    }

    viewingDoc?.let { doc ->
        DocumentPreviewDialog(
            doc = doc,
            folders = vm.folders,
            onDismiss = { viewingDoc = null },
            onOpenPdf = {
                doc.pdfUri?.let { ShareUtil.openUri(context, Uri.parse(it), "application/pdf") }
            },
            onShare = {
                when {
                    doc.pdfUri != null -> ShareUtil.shareUri(context, Uri.parse(doc.pdfUri), "application/pdf")
                    doc.jpgUris.isNotEmpty() -> ShareUtil.shareUri(context, Uri.parse(doc.jpgUris[0]), "image/jpeg")
                }
            },
            onEdit = {
                viewingDoc = null
                vm.reopenDocInEditor(context, doc)
            },
            onMoveFolder = { newFolder ->
                vm.moveDocToFolder(doc.id, newFolder)
                viewingDoc = doc.copy(folder = newFolder)
                scope.launch { snackbar.showSnackbar("Moved to $newFolder") }
            },
            onDelete = {
                viewingDoc = null
                vm.deleteDoc(doc.id)
                scope.launch { snackbar.showSnackbar("Document deleted") }
            }
        )
    }
}

@Composable
private fun QuickToolTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    onClick: () -> Unit
) {
    val bgColor = if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f)
    }
    val border = if (highlighted) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f))
    }

    Surface(
        onClick = onClick,
        modifier = modifier.height(78.dp),
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = border
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                color = if (highlighted) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun FolderPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun RecentDocumentRowCard(
    doc: DocRecord,
    onClick: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Crisp framed paper thumbnail
            Box(
                modifier = Modifier
                    .size(width = 52.dp, height = 66.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (doc.jpgUris.isNotEmpty()) {
                    RemoteBitmap(doc.jpgUris.first(), Modifier.fillMaxSize(), maxDim = 320)
                } else {
                    Icon(
                        AppIcons.PdfDoc,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = doc.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = doc.folder,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    if (doc.searchText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "OCR",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = buildMetadataLine(doc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Box {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        Icons.Default.MoreVert,
                        contentDescription = "Document actions",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("Edit in Pro Editor") }, onClick = { menuOpen = false; onEdit() })
                    DropdownMenuItem(text = { Text("Share") }, onClick = { menuOpen = false; onShare() })
                    DropdownMenuItem(text = { Text("Delete", color = MaterialTheme.colorScheme.error) }, onClick = { menuOpen = false; onDelete() })
                }
            }
        }
    }
}

@Composable
private fun PdfToolOptionRow(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

fun buildMetadataLine(doc: DocRecord): String {
    val pages = "${doc.pageCount} ${if (doc.pageCount == 1) "Page" else "Pages"}"
    val dateStr = formatRelativeDate(doc.timestamp)
    val sizeStr = formatFileSize(doc.sizeBytes)
    val parts = mutableListOf(pages, dateStr)
    if (sizeStr.isNotEmpty()) parts.add(sizeStr)
    parts.add("${doc.dpi} DPI")
    return parts.joinToString(" • ")
}

fun formatRelativeDate(timestamp: Long): String {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestamp }
    val timeFmt = SimpleDateFormat("h:mm a", Locale.US)
    val sameYear = now.get(Calendar.YEAR) == target.get(Calendar.YEAR)
    val dayDiff = now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "Today, ${timeFmt.format(Date(timestamp))}"
        sameYear && dayDiff == 1 -> "Yesterday, ${timeFmt.format(Date(timestamp))}"
        else -> SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(timestamp))
    }
}

fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return ""
    return when {
        bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
        bytes >= 1024L -> "${(bytes / 1024L).coerceAtLeast(1)} KB"
        else -> "$bytes B"
    }
}
