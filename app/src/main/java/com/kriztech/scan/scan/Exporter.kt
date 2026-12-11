package com.kriztech.scan.scan

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.kriztech.scan.DocViewModel
import com.kriztech.scan.data.PageFormat
import com.kriztech.scan.data.PdfQualityPreset
import com.kriztech.scan.util.FirebaseBridge
import java.io.ByteArrayInputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Exporter {

    data class Result(
        val pdfUri: Uri?,
        val jpgUris: List<Uri>,
        val shareFile: File?,
        val totalBytes: Long
    )

    /**
     * Renders a page with its filter, adjustments, optional auto-enhance, watermark,
     * and placed signatures/stamps so exports match the live editor preview identically.
     */
    fun renderPage(vm: DocViewModel, index: Int, autoEnhance: Boolean): Bitmap {
        val page = vm.pages[index]
        val base = applyFilter(page.bitmap, page.filterId, page.brightness, page.contrast)
        val enhanced = if (autoEnhance) AutoEnhance.apply(base) else base
        val watermarked = if (page.watermark != null) WatermarkUtil.apply(enhanced, page.watermark) else enhanced
        return if (page.overlays.isNotEmpty()) OverlayRenderer.applyAll(watermarked, page.overlays) else watermarked
    }

    fun run(
        context: Context,
        vm: DocViewModel,
        format: String,
        folder: String = vm.docFolder,
        customTitle: String = vm.docTitle,
        pageFormatOverride: PageFormat? = null,
        qualityOverride: PdfQualityPreset? = null
    ): Result {
        val settings = vm.settings
        val autoEnhance = settings.autoEnhance
        val pageCount = vm.pages.size
        val pageFormat = pageFormatOverride ?: PageFormat.fromName(settings.pageFormat, PageFormat.FIT_TO_IMAGE)
        val quality = qualityOverride ?: PdfQualityPreset.fromName(settings.pdfQuality, PdfQualityPreset.HIGH)
        val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val sanitizedTitle = customTitle
            .trim()
            .removeSuffix(".pdf")
            .removeSuffix(".jpg")
            .replace(Regex("[^A-Za-z0-9._\\- ]"), "_")
            .ifBlank { "KrizScan_$ts" }

        var pdfUri: Uri? = null
        var shareFile: File? = null
        val jpgUris = mutableListOf<Uri>()
        var totalBytes = 0L

        if ((format == "both" || format == "pdf") && pageCount > 0) {
            val f = File(context.cacheDir, "$sanitizedTitle.pdf")
            f.outputStream().use { out ->
                PdfExporter.createPdf(pageCount, { i -> renderPage(vm, i, autoEnhance) }, out, pageFormat, quality)
            }
            totalBytes += f.length()
            shareFile = f
            pdfUri = MediaSaver.savePdf(context, f, "$sanitizedTitle.pdf")
        }
        if ((format == "both" || format == "jpg") && pageCount > 0) {
            for (i in 0 until pageCount) {
                var bmp = renderPage(vm, i, autoEnhance)
                if (!settings.jpegColor) {
                    val bw = applyFilter(bmp, "bw", 0f, 1f)
                    if (bw !== bmp) bmp = bw
                }
                val name = if (pageCount == 1) "$sanitizedTitle.jpg" else "${sanitizedTitle}_p${i + 1}.jpg"
                MediaSaver.saveJpg(context, bmp, name, settings.jpegQuality)?.let { uri ->
                    jpgUris.add(uri)
                    runCatching {
                        context.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                            if (afd.length > 0) totalBytes += afd.length
                        }
                    }
                }
            }
        } else if (format == "pdf" && pageCount > 0) {
            // Save a lightweight first-page thumbnail JPG in app filesDir for crisp document list thumbnails
            runCatching {
                val thumbBmp = BitmapUtil.fitMax(renderPage(vm, 0, autoEnhance), 640)
                val thumbDir = File(context.filesDir, "thumbs").apply { mkdirs() }
                val thumbFile = File(thumbDir, "thumb_${System.currentTimeMillis()}.jpg")
                thumbFile.outputStream().use { out ->
                    thumbBmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
                jpgUris.add(Uri.fromFile(thumbFile))
            }.onFailure { FirebaseBridge.recordNonFatal("thumb_save", it) }
        }

        // Inbox Mode: mirror the export into the user's chosen folder.
        if (settings.inboxEnabled && settings.inboxUri.isNotBlank()) {
            val tree = Uri.parse(settings.inboxUri)
            pdfUri?.let { pdf ->
                val uriOfFile = MediaSaver.saveToInbox(context, tree, "$sanitizedTitle.pdf") {
                    context.contentResolver.openInputStream(pdf)
                }
                if (uriOfFile != null) pdfUri = uriOfFile
            }
            if (format != "pdf") {
                jpgUris.toList().forEach { jpg ->
                    runCatching {
                        val bytes = context.contentResolver.openInputStream(jpg)?.readBytes() ?: return@forEach
                        MediaSaver.saveToInbox(context, tree, File(jpg.lastPathSegment ?: "$sanitizedTitle.jpg").name) {
                            ByteArrayInputStream(bytes)
                        }
                    }.onFailure { FirebaseBridge.recordNonFatal("inbox_jpg_mirror", it) }
                }
            }
        }

        val displayTitle = when (format) {
            "jpg" -> "$sanitizedTitle.jpg"
            else -> "$sanitizedTitle.pdf"
        }

        vm.addHistory(
            title = displayTitle,
            pageCount = pageCount,
            format = format,
            pdfUri = pdfUri,
            jpgUris = jpgUris,
            searchText = vm.docOcrText,
            folder = folder,
            sizeBytes = totalBytes,
            dpi = quality.targetDpi
        )
        FirebaseBridge.logEvent(
            "document_exported",
            mapOf("format" to format, "preset" to quality.name, "pages" to pageCount.toString())
        )
        return Result(pdfUri, jpgUris, shareFile, totalBytes)
    }

    /** Creates a shareable PDF for the current pages (cache dir), null on failure. */
    fun makePdf(
        context: Context,
        vm: DocViewModel,
        pageFormatOverride: PageFormat? = null,
        qualityOverride: PdfQualityPreset? = null
    ): File? {
        return try {
            val settings = vm.settings
            val autoEnhance = settings.autoEnhance
            val safeName = vm.docTitle
                .trim()
                .removeSuffix(".pdf")
                .replace(Regex("[^A-Za-z0-9._\\-]"), "_")
                .ifBlank { "KrizScan_${System.currentTimeMillis()}" }
            val f = File(context.cacheDir, "$safeName.pdf")
            f.outputStream().use { out ->
                PdfExporter.createPdf(
                    vm.pages.size,
                    { i -> renderPage(vm, i, autoEnhance) },
                    out,
                    pageFormatOverride ?: PageFormat.fromName(settings.pageFormat, PageFormat.FIT_TO_IMAGE),
                    qualityOverride ?: PdfQualityPreset.fromName(settings.pdfQuality, PdfQualityPreset.HIGH)
                )
            }
            f
        } catch (e: Exception) {
            FirebaseBridge.recordNonFatal("make_pdf", e)
            null
        }
    }
}
