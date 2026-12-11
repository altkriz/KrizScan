package com.kriztech.scan

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kriztech.scan.data.AppSettings
import com.kriztech.scan.data.DocRecord
import com.kriztech.scan.data.HistoryStore
import com.kriztech.scan.scan.BitmapUtil
import com.kriztech.scan.scan.PageOverlay
import com.kriztech.scan.scan.PdfImport
import com.kriztech.scan.scan.Watermark
import com.kriztech.scan.update.UpdateInfo
import com.kriztech.scan.util.FirebaseBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

sealed class Screen {
    object Tabs : Screen()
    object Camera : Screen()
    object Editor : Screen()
}

enum class Tab { Home, Files, Tools, Me }

enum class CameraMode(val label: String) {
    ID_CARD("ID Card"),
    SINGLE("Single"),
    DOCS("Docs"),
    BATCH("Batch"),
    BOOK("Book"),
    QR_OCR("QR & OCR")
}

enum class PendingEditorTool {
    NONE, CROP, WATERMARK, SIGN_STAMP, OCR
}

data class ScannedPage(
    val id: Long,
    val bitmap: Bitmap,
    val filterId: String = "magic",
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val watermark: Watermark? = null,
    val overlays: List<PageOverlay> = emptyList()
)

class DocViewModel(app: Application) : AndroidViewModel(app) {

    private val context get() = getApplication<Application>()
    private val store = HistoryStore(context)
    private val idCounter = AtomicLong(System.currentTimeMillis())

    companion object {
        const val MAX_IMPORT_DIM = 4096
        private const val MAX_HISTORY_STEPS = 20
    }

    var tab by mutableStateOf(Tab.Home)
        private set
    var screen by mutableStateOf<Screen>(Screen.Tabs)
        private set

    val pages = mutableStateListOf<ScannedPage>()
    var selectedPage by mutableIntStateOf(0)
        private set

    var docTitle by mutableStateOf(defaultDocTitle())
    var docFolder by mutableStateOf("Work")
    var docOcrText by mutableStateOf("")

    var cameraMode by mutableStateOf(CameraMode.DOCS)
    var pendingEditorTool by mutableStateOf(PendingEditorTool.NONE)
        private set
    var simpleEditMode by mutableStateOf(false)
        private set
    var importingMessage by mutableStateOf<String?>(null)
        private set
    var shareStatusNotice by mutableStateOf<String?>(null)
        private set

    // Undo / Redo snapshot stacks for the current editing session
    private val undoStack = ArrayDeque<Pair<List<ScannedPage>, Int>>()
    private val redoStack = ArrayDeque<Pair<List<ScannedPage>, Int>>()
    var historyRevision by mutableIntStateOf(0)
        private set

    val canUndo: Boolean get() {
        historyRevision // observe state
        return undoStack.isNotEmpty()
    }
    val canRedo: Boolean get() {
        historyRevision // observe state
        return redoStack.isNotEmpty()
    }

    var settings by mutableStateOf(AppSettings.load(context))
        private set

    var docs by mutableStateOf<List<DocRecord>>(emptyList())
        private set

    var folders by mutableStateOf<List<String>>(HistoryStore.DEFAULT_FOLDERS)
        private set

    var returnToEditor by mutableStateOf(false)
        private set
    var cameraPreferredForSession by mutableStateOf(false)
        private set
    var autoCropNextPage by mutableStateOf(false)
        private set

    var latestUpdate by mutableStateOf<UpdateInfo?>(null)
        private set
    var updateChecking by mutableStateOf(false)
        private set
    var updateChecked by mutableStateOf(false)
        private set
    var showUpdateDialog by mutableStateOf(false)
        private set
    var noUpdateFound by mutableStateOf(false)
        private set

    init {
        docs = store.load()
        folders = store.loadFolders()
    }

    private fun defaultDocTitle(): String {
        val ts = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "KrizScan_$ts"
    }

    private fun pushUndoSnapshot() {
        if (pages.isEmpty()) return
        if (undoStack.size >= MAX_HISTORY_STEPS) undoStack.removeFirst()
        undoStack.addLast(pages.toList() to selectedPage)
        redoStack.clear()
        historyRevision++
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(pages.toList() to selectedPage)
        val (prevPages, prevIndex) = undoStack.removeLast()
        pages.clear()
        pages.addAll(prevPages)
        selectedPage = prevIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        historyRevision++
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(pages.toList() to selectedPage)
        val (nextPages, nextIndex) = redoStack.removeLast()
        pages.clear()
        pages.addAll(nextPages)
        selectedPage = nextIndex.coerceIn(0, (pages.size - 1).coerceAtLeast(0))
        historyRevision++
    }

    fun selectTab(t: Tab) {
        tab = t
        screen = Screen.Tabs
    }

    fun openCamera(
        fromEditor: Boolean,
        mode: CameraMode = CameraMode.DOCS,
        autoCrop: Boolean = false
    ) {
        returnToEditor = fromEditor
        cameraMode = mode
        autoCropNextPage = autoCrop
        if (!fromEditor && pages.isEmpty()) {
            docTitle = when (mode) {
                CameraMode.ID_CARD -> "ID_Card_${SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())}"
                else -> defaultDocTitle()
            }
            docFolder = if (mode == CameraMode.ID_CARD) "ID Cards" else "Work"
        }
        screen = Screen.Camera
    }

    fun openEditorWithTool(tool: PendingEditorTool = PendingEditorTool.NONE) {
        pendingEditorTool = tool
        if (pages.isNotEmpty()) {
            screen = Screen.Editor
        }
    }

    fun consumePendingEditorTool(): PendingEditorTool {
        val t = pendingEditorTool
        pendingEditorTool = PendingEditorTool.NONE
        return t
    }

    fun updateCameraPreferredForSession(enabled: Boolean) {
        cameraPreferredForSession = enabled
    }

    fun consumeAutoCropNextPage() {
        autoCropNextPage = false
    }

    fun closeCamera() {
        screen = if (returnToEditor && pages.isNotEmpty()) Screen.Editor else Screen.Tabs
    }

    fun addBitmap(raw: Bitmap, openEditor: Boolean = true, pendingTool: PendingEditorTool = PendingEditorTool.NONE) =
        addBitmaps(listOf(raw), openEditor = openEditor, pendingTool = pendingTool)

    fun updateSimpleEditMode(enabled: Boolean) {
        simpleEditMode = enabled
    }

    fun consumeShareStatusNotice(): String? {
        val msg = shareStatusNotice
        shareStatusNotice = null
        return msg
    }

    fun addBitmaps(
        bitmaps: List<Bitmap>,
        openEditor: Boolean = true,
        pendingTool: PendingEditorTool = PendingEditorTool.NONE,
        titleHint: String? = null,
        filterOverride: String? = null,
        selectFirstAdded: Boolean = false,
        enterSimpleEdit: Boolean = false
    ) {
        if (bitmaps.isEmpty()) return
        val firstNewIndex = pages.size
        if (pages.isEmpty()) {
            docTitle = titleHint?.takeIf { it.isNotBlank() } ?: defaultDocTitle()
            undoStack.clear()
            redoStack.clear()
            historyRevision++
        } else {
            pushUndoSnapshot()
        }
        val initialFilter = filterOverride ?: settings.defaultFilter
        for (raw in bitmaps) {
            val b = BitmapUtil.fitMax(raw, MAX_IMPORT_DIM)
            if (b !== raw) raw.recycle()
            pages.add(ScannedPage(idCounter.incrementAndGet(), b, initialFilter))
        }
        selectedPage = if (selectFirstAdded) {
            firstNewIndex.coerceIn(0, pages.size - 1)
        } else {
            pages.size - 1
        }
        if (enterSimpleEdit) {
            simpleEditMode = true
        }
        if (pendingTool != PendingEditorTool.NONE) {
            pendingEditorTool = pendingTool
        }
        if (openEditor) {
            screen = Screen.Editor
        }
    }

    fun addPdfPages(bitmaps: List<Bitmap>, titleHint: String? = null) {
        addBitmaps(bitmaps, openEditor = true, titleHint = titleHint)
    }

    fun replaceSelected(bmp: Bitmap) {
        val i = selectedPage
        if (i in pages.indices) {
            pushUndoSnapshot()
            val old = pages[i]
            pages[i] = old.copy(bitmap = bmp)
        }
    }

    fun selectPage(i: Int) {
        if (i in pages.indices) selectedPage = i
    }

    fun removePage(i: Int) {
        if (i !in pages.indices) return
        pushUndoSnapshot()
        pages.removeAt(i)
        selectedPage = selectedPage.coerceAtMost(pages.size - 1).coerceAtLeast(0)
    }

    fun movePage(i: Int, dir: Int) {
        val j = i + dir
        if (i in pages.indices && j in pages.indices) {
            pushUndoSnapshot()
            val tmp = pages[i]
            pages[i] = pages[j]
            pages[j] = tmp
            selectedPage = j
        }
    }

    fun rotateSelected() {
        val i = selectedPage
        if (i in pages.indices) {
            pushUndoSnapshot()
            val p = pages[i]
            pages[i] = p.copy(bitmap = BitmapUtil.rotate90(p.bitmap))
        }
    }

    fun rotatePage(index: Int) {
        if (index in pages.indices) {
            pushUndoSnapshot()
            val p = pages[index]
            pages[index] = p.copy(bitmap = BitmapUtil.rotate90(p.bitmap))
        }
    }

    fun setFilter(f: String, all: Boolean = false) {
        pushUndoSnapshot()
        if (all) {
            for (i in pages.indices) pages[i] = pages[i].copy(filterId = f)
        } else {
            val i = selectedPage
            if (i in pages.indices) pages[i] = pages[i].copy(filterId = f)
        }
    }

    fun setBrightness(v: Float, all: Boolean = false) {
        if (all) {
            for (i in pages.indices) pages[i] = pages[i].copy(brightness = v)
        } else {
            val i = selectedPage
            if (i in pages.indices) pages[i] = pages[i].copy(brightness = v)
        }
    }

    fun setContrast(v: Float, all: Boolean = false) {
        if (all) {
            for (i in pages.indices) pages[i] = pages[i].copy(contrast = v)
        } else {
            val i = selectedPage
            if (i in pages.indices) pages[i] = pages[i].copy(contrast = v)
        }
    }

    fun resetAdjustments(all: Boolean = false) {
        pushUndoSnapshot()
        if (all) {
            for (i in pages.indices) pages[i] = pages[i].copy(brightness = 0f, contrast = 1f)
        } else {
            val i = selectedPage
            if (i in pages.indices) pages[i] = pages[i].copy(brightness = 0f, contrast = 1f)
        }
    }

    fun setWatermark(w: Watermark?, all: Boolean = false) {
        pushUndoSnapshot()
        if (all) {
            for (i in pages.indices) pages[i] = pages[i].copy(watermark = w)
        } else {
            val i = selectedPage
            if (i in pages.indices) pages[i] = pages[i].copy(watermark = w)
        }
    }

    fun addOverlay(overlay: PageOverlay, all: Boolean = false) {
        pushUndoSnapshot()
        if (all) {
            for (i in pages.indices) {
                pages[i] = pages[i].copy(overlays = pages[i].overlays + overlay)
            }
        } else {
            val i = selectedPage
            if (i in pages.indices) {
                pages[i] = pages[i].copy(overlays = pages[i].overlays + overlay)
            }
        }
    }

    fun clearOverlays(all: Boolean = false) {
        pushUndoSnapshot()
        if (all) {
            for (i in pages.indices) pages[i] = pages[i].copy(overlays = emptyList())
        } else {
            val i = selectedPage
            if (i in pages.indices) pages[i] = pages[i].copy(overlays = emptyList())
        }
    }

    /**
     * Imports 1 or many images/PDFs shared to KrizScan from external apps (Gallery, WhatsApp,
     * Files, Downloads, Google Photos, Chrome, etc.) and opens them immediately in Simple Edit mode.
     */
    fun importSharedUris(
        context: Context,
        uris: List<Uri>,
        mimeHint: String? = null
    ) {
        if (uris.isEmpty()) return
        val appCtx = context.applicationContext
        val count = uris.size
        importingMessage = if (count == 1) "Importing shared file…" else "Importing $count shared images…"

        viewModelScope.launch {
            val loaded = mutableListOf<Bitmap>()
            var skipped = 0

            withContext(Dispatchers.IO) {
                for (uri in uris) {
                    try {
                        val resolvedMime = runCatching { appCtx.contentResolver.getType(uri) }.getOrNull()
                        val uriText = uri.toString().lowercase(Locale.US)
                        val isPdf = resolvedMime.equals("application/pdf", ignoreCase = true) ||
                            (resolvedMime == null && mimeHint.equals("application/pdf", ignoreCase = true)) ||
                            uriText.endsWith(".pdf")

                        if (isPdf) {
                            val rendered = PdfImport.renderAll(appCtx, uri)
                            if (!rendered.isNullOrEmpty()) loaded.addAll(rendered)
                            else skipped++
                        } else {
                            val bmp = BitmapUtil.loadFromUri(appCtx, uri, MAX_IMPORT_DIM)
                            if (bmp != null) loaded.add(bmp)
                            else skipped++
                        }
                    } catch (e: Throwable) {
                        skipped++
                        FirebaseBridge.recordNonFatal("share_import_uri", e)
                    }
                }
            }

            importingMessage = null

            if (loaded.isNotEmpty()) {
                val ts = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                val title = if (loaded.size == 1) "Shared_Image_$ts" else "Shared_${loaded.size}Pages_$ts"
                addBitmaps(
                    bitmaps = loaded,
                    openEditor = true,
                    titleHint = title,
                    filterOverride = "original",
                    selectFirstAdded = true,
                    enterSimpleEdit = true
                )
                shareStatusNotice = buildString {
                    append("Opened ${loaded.size} shared ${if (loaded.size == 1) "image" else "images"} in Simple Edit")
                    if (skipped > 0) append(" ($skipped unsupported skipped)")
                }
            } else {
                shareStatusNotice = "Couldn't read the shared file(s)"
            }
        }
    }

    fun importFromUris(
        context: Context,
        uris: List<Uri>,
        isPdf: Boolean = false,
        pendingTool: PendingEditorTool = PendingEditorTool.NONE
    ) {
        viewModelScope.launch {
            if (isPdf) {
                val allPdfPages = mutableListOf<Bitmap>()
                withContext(Dispatchers.IO) {
                    for (pdfUri in uris) {
                        PdfImport.renderAll(context, pdfUri)?.let { allPdfPages.addAll(it) }
                    }
                }
                if (allPdfPages.isNotEmpty()) {
                    addBitmaps(allPdfPages, openEditor = true, pendingTool = pendingTool)
                }
            } else {
                val bitmaps = withContext(Dispatchers.IO) {
                    uris.mapNotNull { BitmapUtil.loadFromUri(context, it, MAX_IMPORT_DIM) }
                }
                if (bitmaps.isNotEmpty()) {
                    addBitmaps(bitmaps, openEditor = true, pendingTool = pendingTool)
                }
            }
        }
    }

    fun reopenDocInEditor(context: Context, doc: DocRecord, pendingTool: PendingEditorTool = PendingEditorTool.NONE) {
        viewModelScope.launch {
            val bitmaps = withContext(Dispatchers.IO) {
                val fromJpgs = doc.jpgUris.mapNotNull { uriStr ->
                    runCatching { BitmapUtil.loadFromUri(context, Uri.parse(uriStr), MAX_IMPORT_DIM) }.getOrNull()
                }
                if (fromJpgs.isNotEmpty()) fromJpgs
                else if (doc.pdfUri != null) {
                    runCatching { PdfImport.renderAll(context, Uri.parse(doc.pdfUri)) }.getOrNull().orEmpty()
                } else emptyList()
            }
            if (bitmaps.isNotEmpty()) {
                newDoc()
                docTitle = doc.title.removeSuffix(".pdf").removeSuffix(".jpg")
                docFolder = doc.folder
                docOcrText = doc.searchText
                addBitmaps(bitmaps, openEditor = true, pendingTool = pendingTool, titleHint = docTitle)
            }
        }
    }

    fun updateSettings(s: AppSettings) {
        settings = s
        s.save(context)
    }

    fun addFolder(name: String) {
        folders = store.addFolder(name)
    }

    fun moveDocToFolder(id: Long, folder: String) {
        store.updateFolder(id, folder)
        docs = store.load()
    }

    fun renameDoc(id: Long, newTitle: String) {
        if (newTitle.isBlank()) return
        store.rename(id, newTitle.trim())
        docs = store.load()
    }

    fun addHistory(
        title: String,
        pageCount: Int,
        format: String,
        pdfUri: Uri?,
        jpgUris: List<Uri>,
        searchText: String = "",
        folder: String = docFolder,
        sizeBytes: Long = 0L,
        dpi: Int = settings.captureDpi
    ) {
        val rec = DocRecord(
            id = idCounter.incrementAndGet(),
            title = title,
            timestamp = System.currentTimeMillis(),
            pageCount = pageCount,
            format = format,
            pdfUri = pdfUri?.toString(),
            jpgUris = jpgUris.map { it.toString() },
            searchText = searchText,
            folder = folder,
            sizeBytes = sizeBytes,
            dpi = dpi
        )
        store.add(rec)
        docs = store.load()
    }

    fun deleteDoc(id: Long) {
        val rec = docs.firstOrNull { it.id == id }
        store.delete(id)
        docs = store.load()
        if (rec != null) {
            val resolver = context.contentResolver
            rec.pdfUri?.let { runCatching { resolver.delete(Uri.parse(it), null, null) } }
            rec.jpgUris.forEach { runCatching { resolver.delete(Uri.parse(it), null, null) } }
        }
    }

    fun refreshDocs() {
        docs = store.load()
        folders = store.loadFolders()
    }

    fun newDoc() {
        pages.clear()
        selectedPage = 0
        docTitle = defaultDocTitle()
        docOcrText = ""
        simpleEditMode = false
        undoStack.clear()
        redoStack.clear()
        historyRevision++
    }

    fun beginUpdateCheck(manual: Boolean) {
        updateChecking = true
        if (manual) noUpdateFound = false
    }

    fun finishUpdateCheck(info: UpdateInfo?, manual: Boolean) {
        updateChecking = false
        updateChecked = true
        latestUpdate = info
        if (info != null) {
            showUpdateDialog = true
        } else if (manual) {
            noUpdateFound = true
        }
    }

    fun openUpdateDialog() {
        if (latestUpdate != null) showUpdateDialog = true
    }

    fun dismissUpdateDialog() {
        showUpdateDialog = false
    }
}
