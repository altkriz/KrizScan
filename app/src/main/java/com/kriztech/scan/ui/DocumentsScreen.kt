package com.kriztech.scan.ui

import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kriztech.scan.DocViewModel
import com.kriztech.scan.R
import com.kriztech.scan.data.DocRecord
import com.kriztech.scan.util.ShareUtil
import kotlinx.coroutines.launch

@Composable
fun DocumentsScreen(vm: DocViewModel, snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { vm.refreshDocs() }

    var viewing by remember { mutableStateOf<DocRecord?>(null) }
    var query by remember { mutableStateOf("") }
    var selectedFolder by remember { mutableStateOf("ALL") }

    val docs = remember(vm.docs, query, selectedFolder) {
        val byFolder = if (selectedFolder == "ALL") vm.docs
        else vm.docs.filter { it.folder.equals(selectedFolder, ignoreCase = true) }
        if (query.isBlank()) byFolder else {
            val q = query.trim()
            byFolder.filter {
                it.title.contains(q, ignoreCase = true) ||
                    it.folder.contains(q, ignoreCase = true) ||
                    it.searchText.contains(q, ignoreCase = true)
            }
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Files",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "${vm.docs.size} local document${if (vm.docs.size == 1) "" else "s"} • Stored on-device",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Image(
                painter = painterResource(R.drawable.kriz_scan_logo),
                contentDescription = "KrizScan",
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
        }
        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            placeholder = { Text("Search filenames, folders, or OCR text…") }
        )
        Spacer(Modifier.height(10.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FolderPill("All (${vm.docs.size})", selectedFolder == "ALL") { selectedFolder = "ALL" }
            }
            items(vm.folders) { folder ->
                val count = vm.docs.count { it.folder.equals(folder, ignoreCase = true) }
                FolderPill("$folder ($count)", selectedFolder.equals(folder, ignoreCase = true)) {
                    selectedFolder = folder
                }
            }
        }
        Spacer(Modifier.height(12.dp))

        if (docs.isEmpty()) {
            EmptyState(
                Icons.Default.DateRange,
                if (query.isNotBlank()) "No matching files" else "No files in this folder",
                "Scan or import documents from Home or Tools.",
                Modifier.fillMaxSize()
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(docs, key = { it.id }) { doc ->
                    RecentDocumentRowCard(
                        doc = doc,
                        onClick = { viewing = doc },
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

    viewing?.let { doc ->
        DocumentPreviewDialog(
            doc = doc,
            folders = vm.folders,
            onDismiss = { viewing = null },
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
                viewing = null
                vm.reopenDocInEditor(context, doc)
            },
            onMoveFolder = { newFolder ->
                vm.moveDocToFolder(doc.id, newFolder)
                viewing = doc.copy(folder = newFolder)
                scope.launch { snackbar.showSnackbar("Moved to $newFolder") }
            },
            onDelete = {
                viewing = null
                vm.deleteDoc(doc.id)
                scope.launch { snackbar.showSnackbar("Document deleted") }
            }
        )
    }
}

@Composable
fun DocumentPreviewDialog(
    doc: DocRecord,
    folders: List<String>,
    onDismiss: () -> Unit,
    onOpenPdf: () -> Unit,
    onShare: () -> Unit,
    onEdit: () -> Unit,
    onMoveFolder: (String) -> Unit,
    onDelete: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Text(
                    doc.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    buildMetadataLine(doc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(10.dp))

                // Folder switcher
                Text("Folder", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(folders) { folder ->
                        FilterChip(
                            selected = doc.folder.equals(folder, ignoreCase = true),
                            onClick = { onMoveFolder(folder) },
                            label = { Text(folder) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))

                if (doc.jpgUris.isNotEmpty()) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        doc.jpgUris.forEach { uri ->
                            RemoteBitmap(
                                uri,
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                maxDim = 1200
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Exported as PDF. Tap Open PDF or Edit to view pages.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                if (doc.searchText.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "OCR Preview: ${doc.searchText.take(120)}${if (doc.searchText.length > 120) "…" else ""}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onEdit,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Edit")
                    }
                    if (doc.pdfUri != null) {
                        OutlinedButton(
                            onClick = onOpenPdf,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Open PDF")
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onShare) { Text("Share") }
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) { Text("Delete") }
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            }
        }
    }
}
