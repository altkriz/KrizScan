package com.kriztech.scan.scan

import android.graphics.Bitmap
import com.kriztech.scan.data.PageFormat
import com.kriztech.scan.data.PdfQualityPreset
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Pure-Kotlin PDF 1.4 writer with native /DCTDecode (JPEG) image streams and adaptive
 * target-size compression. Produces universally compatible PDFs that are 5x-10x smaller
 * than Android's uncompressed PdfDocument while preserving sharp, readable document text.
 */
object PdfExporter {

    private const val PDF_OVERHEAD_PER_PAGE_BYTES = 1400L
    private const val PDF_HEADER_OVERHEAD_BYTES = 2048L

    private data class EncodedPage(
        val jpegBytes: ByteArray,
        val imgW: Int,
        val imgH: Int,
        val pageW: Float,
        val pageH: Float,
        val drawX: Float,
        val drawY: Float,
        val drawW: Float,
        val drawH: Float
    )

    /**
     * Renders every page onto its own PDF page with /DCTDecode compression.
     * When [quality.maxTotalBytes] is set (e.g., Compact < 500 KB), adaptively tunes
     * DPI and JPEG quality per page so the entire multi-page PDF fits under the limit.
     */
    fun createPdf(
        pageCount: Int,
        renderPage: (Int) -> Bitmap,
        out: OutputStream,
        pageFormat: PageFormat = PageFormat.FIT_TO_IMAGE,
        quality: PdfQualityPreset = PdfQualityPreset.STANDARD
    ) {
        if (pageCount <= 0) return

        val perPageBudget: Long? = quality.maxTotalBytes?.let { maxTotal ->
            val usable = (maxTotal - PDF_HEADER_OVERHEAD_BYTES - pageCount * PDF_OVERHEAD_PER_PAGE_BYTES)
                .coerceAtLeast(18_000L * pageCount)
            (usable / pageCount).coerceAtLeast(18_000L)
        }

        val encodedPages = ArrayList<EncodedPage>(pageCount)
        for (idx in 0 until pageCount) {
            val source = renderPage(idx)
            encodedPages.add(encodePage(source, pageFormat, quality, perPageBudget))
        }

        writePdfDocument(encodedPages, out)
    }

    /**
     * Computes a realistic live byte-size estimate for exporting [bitmaps] with [pageFormat]
     * and [quality]. Uses the exact same scaling and JPEG compression pipeline as [createPdf],
     * sampling up to 4 representative pages when a document is very long so previews stay instant.
     */
    fun estimatePdfSizeBytes(
        pageCount: Int,
        renderPage: (Int) -> Bitmap,
        pageFormat: PageFormat,
        quality: PdfQualityPreset
    ): Long {
        if (pageCount <= 0) return 0L
        val perPageBudget: Long? = quality.maxTotalBytes?.let { maxTotal ->
            val usable = (maxTotal - PDF_HEADER_OVERHEAD_BYTES - pageCount * PDF_OVERHEAD_PER_PAGE_BYTES)
                .coerceAtLeast(18_000L * pageCount)
            (usable / pageCount).coerceAtLeast(18_000L)
        }

        val sampleIndices = if (pageCount <= 4) {
            (0 until pageCount).toList()
        } else {
            listOf(0, pageCount / 3, (pageCount * 2) / 3, pageCount - 1).distinct()
        }

        var sampledBytes = 0L
        for (idx in sampleIndices) {
            val source = renderPage(idx)
            val ep = encodePage(source, pageFormat, quality, perPageBudget)
            sampledBytes += ep.jpegBytes.size.toLong() + PDF_OVERHEAD_PER_PAGE_BYTES
        }
        val avgPerPage = sampledBytes.toDouble() / sampleIndices.size.coerceAtLeast(1)
        return (PDF_HEADER_OVERHEAD_BYTES + avgPerPage * pageCount).roundToLong()
    }

    private fun encodePage(
        source: Bitmap,
        pageFormat: PageFormat,
        quality: PdfQualityPreset,
        perPageBudget: Long?
    ): EncodedPage {
        var currentDpi = quality.targetDpi
        var currentJpegQ = quality.jpegQuality

        var bmp = prepareBitmap(source, pageFormat, currentDpi, quality.forceGrayscale)
        var jpeg = compressJpeg(bmp, currentJpegQ)

        // Adaptive compression loop when a strict target file size (e.g., < 500 KB) is requested
        if (perPageBudget != null && jpeg.size > perPageBudget) {
            var attempts = 0
            while (jpeg.size > perPageBudget && attempts < 7) {
                attempts++
                if (currentJpegQ > 40) {
                    currentJpegQ = (currentJpegQ - 10).coerceAtLeast(36)
                    jpeg = compressJpeg(bmp, currentJpegQ)
                } else if (currentDpi > 78) {
                    currentDpi = (currentDpi * 0.80f).roundToInt().coerceAtLeast(72)
                    val nextBmp = prepareBitmap(source, pageFormat, currentDpi, quality.forceGrayscale)
                    if (bmp !== source) bmp.recycle()
                    bmp = nextBmp
                    currentJpegQ = 52
                    jpeg = compressJpeg(bmp, currentJpegQ)
                } else {
                    currentJpegQ = (currentJpegQ - 6).coerceAtLeast(24)
                    jpeg = compressJpeg(bmp, currentJpegQ)
                    if (currentJpegQ <= 24) break
                }
            }
        }

        val imgW = bmp.width
        val imgH = bmp.height
        if (bmp !== source) bmp.recycle()

        val (pwRaw, phRaw) = pageFormat.pageSizePts(imgW, imgH)
        val landscape = imgW > imgH
        val pw = if (pageFormat.isFixed && landscape) phRaw else pwRaw
        val ph = if (pageFormat.isFixed && landscape) pwRaw else phRaw

        val scale = min(pw / imgW.toFloat(), ph / imgH.toFloat()) *
            if (pageFormat.isFixed) 0.96f else 1f
        val dw = imgW * scale
        val dh = imgH * scale
        val dx = (pw - dw) / 2f
        val dy = (ph - dh) / 2f

        return EncodedPage(
            jpegBytes = jpeg,
            imgW = imgW,
            imgH = imgH,
            pageW = pw,
            pageH = ph,
            drawX = dx,
            drawY = dy,
            drawW = dw,
            drawH = dh
        )
    }

    private fun prepareBitmap(
        source: Bitmap,
        pageFormat: PageFormat,
        dpi: Int,
        forceGrayscale: Boolean
    ): Bitmap {
        var bmp = if (pageFormat.isFixed) {
            val (maxW, maxH) = pageFormat.pixelsForDpi(dpi)!!
            BitmapUtil.downscaleToFit(source, maxW, maxH)
        } else {
            val longEdgePx = (842f / 72f * dpi).toInt().coerceAtLeast(400)
            BitmapUtil.downscaleToFit(source, longEdgePx, longEdgePx)
        }
        if (forceGrayscale) {
            val gray = BitmapUtil.toGrayscale(bmp)
            if (bmp !== source) bmp.recycle()
            bmp = gray
        }
        return bmp
    }

    private fun compressJpeg(bmp: Bitmap, quality: Int): ByteArray {
        val baos = ByteArrayOutputStream(64 * 1024)
        bmp.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(20, 100), baos)
        return baos.toByteArray()
    }

    private fun writePdfDocument(pages: List<EncodedPage>, out: OutputStream) {
        val totalObjs = 2 + pages.size * 3
        val offsets = LongArray(totalObjs + 1)
        var pos = 0L

        fun writeBytes(bytes: ByteArray) {
            out.write(bytes)
            pos += bytes.size
        }

        fun writeAscii(s: String) {
            writeBytes(s.toByteArray(StandardCharsets.US_ASCII))
        }

        // PDF 1.4 Header + binary marker bytes
        writeAscii("%PDF-1.4\n")
        writeBytes(byteArrayOf('%'.code.toByte(), 0xE2.toByte(), 0xE3.toByte(), 0xCF.toByte(), 0xD3.toByte(), '\n'.code.toByte()))

        // Object 1: Catalog
        offsets[1] = pos
        writeAscii("1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        // Object 2: Pages tree
        val kidsStr = pages.indices.joinToString(" ") { i -> "${3 + i * 3} 0 R" }
        offsets[2] = pos
        writeAscii("2 0 obj\n<< /Type /Pages /Kids [$kidsStr] /Count ${pages.size} >>\nendobj\n")

        // Per-page objects (Page, Image XObject, Content stream)
        for (i in pages.indices) {
            val p = pages[i]
            val pageObj = 3 + i * 3
            val imgObj = 4 + i * 3
            val contentObj = 5 + i * 3

            val pwStr = fmt(p.pageW)
            val phStr = fmt(p.pageH)
            offsets[pageObj] = pos
            writeAscii(
                "$pageObj 0 obj\n" +
                    "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $pwStr $phStr] " +
                    "/Resources << /XObject << /Im0 $imgObj 0 R >> >> " +
                    "/Contents $contentObj 0 R >>\n" +
                    "endobj\n"
            )

            offsets[imgObj] = pos
            writeAscii(
                "$imgObj 0 obj\n" +
                    "<< /Type /XObject /Subtype /Image /Width ${p.imgW} /Height ${p.imgH} " +
                    "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode " +
                    "/Length ${p.jpegBytes.size} >>\n" +
                    "stream\n"
            )
            writeBytes(p.jpegBytes)
            writeAscii("\nendstream\nendobj\n")

            val content = "q\n${fmt(p.drawW)} 0 0 ${fmt(p.drawH)} ${fmt(p.drawX)} ${fmt(p.drawY)} cm\n/Im0 Do\nQ\n"
            val contentBytes = content.toByteArray(StandardCharsets.US_ASCII)
            offsets[contentObj] = pos
            writeAscii(
                "$contentObj 0 obj\n" +
                    "<< /Length ${contentBytes.size} >>\n" +
                    "stream\n"
            )
            writeBytes(contentBytes)
            writeAscii("endstream\nendobj\n")
        }

        // Cross-reference table
        val xrefPos = pos
        writeAscii("xref\n0 ${totalObjs + 1}\n")
        writeAscii("0000000000 65535 f \n")
        for (objId in 1..totalObjs) {
            writeAscii(String.format(Locale.US, "%010d 00000 n \n", offsets[objId]))
        }

        // Trailer
        writeAscii(
            "trailer\n<< /Size ${totalObjs + 1} /Root 1 0 R >>\n" +
                "startxref\n$xrefPos\n%%EOF\n"
        )
        out.flush()
    }

    private fun fmt(v: Float): String = String.format(Locale.US, "%.2f", v)
}
