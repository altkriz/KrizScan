package com.kriztech.scan.scan

import android.graphics.Bitmap
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 100% on-device OCR & QR/Barcode engine powered by ML Kit.
 * Zero network traffic — all recognition runs locally on the device.
 */
object OcrEngine {

    data class QrResult(
        val rawValue: String,
        val displayValue: String,
        val formatLabel: String,
        val isUrl: Boolean
    )

    private val textRecognizer by lazy {
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    }

    private val barcodeScanner by lazy {
        BarcodeScanning.getClient()
    }

    suspend fun extractText(bitmap: Bitmap): String = withContext(Dispatchers.Default) {
        runCatching {
            val image = InputImage.fromBitmap(bitmap, 0)
            val result = textRecognizer.process(image).awaitResult()
            result.text.trim()
        }.getOrElse { "" }
    }

    suspend fun extractTextAll(bitmaps: List<Bitmap>): String = withContext(Dispatchers.Default) {
        val sb = StringBuilder()
        bitmaps.forEachIndexed { idx, bmp ->
            val pageText = extractText(bmp)
            if (pageText.isNotBlank()) {
                if (bitmaps.size > 1) {
                    if (sb.isNotEmpty()) sb.append("\n\n")
                    sb.append("--- Page ${idx + 1} ---\n")
                }
                sb.append(pageText)
            }
        }
        sb.toString().trim()
    }

    suspend fun scanBarcodes(bitmap: Bitmap): List<QrResult> = withContext(Dispatchers.Default) {
        runCatching {
            val image = InputImage.fromBitmap(bitmap, 0)
            val list = barcodeScanner.process(image).awaitResult()
            list.mapNotNull { bc ->
                val raw = bc.rawValue ?: return@mapNotNull null
                val label = when (bc.format) {
                    Barcode.FORMAT_QR_CODE -> "QR Code"
                    Barcode.FORMAT_EAN_13, Barcode.FORMAT_EAN_8 -> "EAN Barcode"
                    Barcode.FORMAT_UPC_A, Barcode.FORMAT_UPC_E -> "UPC Barcode"
                    Barcode.FORMAT_CODE_128, Barcode.FORMAT_CODE_39 -> "Code Barcode"
                    Barcode.FORMAT_PDF417 -> "PDF417"
                    Barcode.FORMAT_DATA_MATRIX -> "Data Matrix"
                    else -> "Barcode"
                }
                QrResult(
                    rawValue = raw,
                    displayValue = bc.displayValue ?: raw,
                    formatLabel = label,
                    isUrl = bc.valueType == Barcode.TYPE_URL ||
                        raw.startsWith("http://", ignoreCase = true) ||
                        raw.startsWith("https://", ignoreCase = true)
                )
            }
        }.getOrElse { emptyList() }
    }

    private suspend fun <T> Task<T>.awaitResult(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { e ->
            if (cont.isActive) cont.resumeWithException(e)
        }
        addOnCanceledListener {
            cont.cancel()
        }
    }
}
