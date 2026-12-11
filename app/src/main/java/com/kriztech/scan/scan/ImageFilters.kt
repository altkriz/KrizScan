package com.kriztech.scan.scan

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint

data class FilterOption(
    val id: String,
    val label: String,
    val badge: String = "",
    val hasSparkle: Boolean = false
)

val FILTERS = listOf(
    FilterOption("original", "Original", "Original"),
    FilterOption("magic", "Magic Color", "High Contrast", hasSparkle = true),
    FilterOption("natural", "Lighten", "Uniform White"),
    FilterOption("cleantext", "Clean Text", "Crisp Ink"),
    FilterOption("bw", "Office B&W", "Photocopy B&W"),
    FilterOption("gray", "Grayscale", "Clean Gray"),
    FilterOption("enhanced", "Enhanced", "Scanner Boost"),
    FilterOption("sharpen", "Sharpen", "Edge Detail"),
    FilterOption("crisp", "Crisp", "High Clarity"),
    FilterOption("warm", "Warm", "Warm Tone"),
    FilterOption("cool", "Cool", "Cool Tone"),
    FilterOption("sepia", "Sepia", "Archive"),
    FilterOption("vivid", "Vivid", "Rich Color"),
    FilterOption("soft", "Soft", "Low Glare"),
    FilterOption("invert", "Invert", "Negative")
)

fun filterLabelFor(id: String): String =
    FILTERS.firstOrNull { it.id == id }?.label ?: "Original"

fun filterSummaryFor(id: String): String =
    FILTERS.firstOrNull { it.id == id }?.badge ?: "Standard"

private fun contrastMatrix(k: Float): ColorMatrix {
    val off = 127.5f * (1 - k)
    return ColorMatrix(
        floatArrayOf(
            k, 0f, 0f, 0f, off,
            0f, k, 0f, 0f, off,
            0f, 0f, k, 0f, off,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

private fun translateMatrix(t: Float): ColorMatrix {
    return ColorMatrix(
        floatArrayOf(
            1f, 0f, 0f, 0f, t,
            0f, 1f, 0f, 0f, t,
            0f, 0f, 1f, 0f, t,
            0f, 0f, 0f, 1f, 0f
        )
    )
}

private fun baseMatrix(id: String): ColorMatrix? = when (id) {
    "gray" -> ColorMatrix().apply {
        setSaturation(0f)
        postConcat(contrastMatrix(1.12f))
        postConcat(translateMatrix(8f))
    }
    "sepia" -> ColorMatrix(
        floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    "soft" -> ColorMatrix().apply {
        setSaturation(1.04f)
        postConcat(contrastMatrix(0.86f))
        postConcat(translateMatrix(12f))
    }
    "warm" -> ColorMatrix(
        floatArrayOf(
            1.14f, 0f, 0f, 0f, 8f,
            0f, 1.04f, 0f, 0f, 0f,
            0f, 0f, 0.88f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    "cool" -> ColorMatrix(
        floatArrayOf(
            0.88f, 0f, 0f, 0f, 0f,
            0f, 1.0f, 0f, 0f, 0f,
            0f, 0f, 1.14f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    "invert" -> ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f
        )
    )
    "vivid" -> ColorMatrix().apply { setSaturation(1.5f) }
    "crisp" -> ColorMatrix().apply {
        setSaturation(1.12f)
        postConcat(contrastMatrix(1.26f))
    }
    else -> null
}

fun applyFilter(src: Bitmap, filterId: String, brightness: Float, contrast: Float): Bitmap {
    val filtered = when (filterId) {
        "magic" -> Cleanup.apply(src, "enhanced")
        "natural", "enhanced", "cleantext", "bw" -> Cleanup.apply(src, filterId)
        "sharpen" -> sharpen(src)
        else -> applyMatrixToBitmap(src, baseMatrix(filterId), 0f, 1f)
    }
    return if (brightness != 0f || contrast != 1f) {
        val adjusted = applyMatrixToBitmap(filtered, null, brightness, contrast)
        if (adjusted !== filtered && filtered !== src) filtered.recycle()
        adjusted
    } else {
        filtered
    }
}

private fun applyMatrixToBitmap(src: Bitmap, base: ColorMatrix?, brightness: Float, contrast: Float): Bitmap {
    val needsWork = base != null || contrast != 1f || brightness != 0f
    if (!needsWork) return src
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val c = Canvas(out)
    val combined = ColorMatrix()
    if (base != null) combined.set(base)
    if (contrast != 1f) combined.postConcat(contrastMatrix(contrast))
    if (brightness != 0f) combined.postConcat(translateMatrix(brightness * 25f))
    val paint = Paint().apply { colorFilter = ColorMatrixColorFilter(combined) }
    c.drawBitmap(src, 0f, 0f, paint)
    return out
}

/** Spatial sharpen: classic 3x3 kernel (0,-1,0 / -1,9,-1 / 0,-1,0). */
private fun sharpen(src: Bitmap): Bitmap {
    val w = src.width
    val h = src.height
    val px = IntArray(w * h)
    src.getPixels(px, 0, w, 0, 0, w, h)
    val out = px.copyOf()
    val kernel = intArrayOf(0, -1, 0, -1, 9, -1, 0, -1, 0)
    for (y in 1 until h - 1) {
        var i = y * w
        for (x in 1 until w - 1) {
            i++
            var rr = 0
            var gg = 0
            var bb = 0
            var ki = 0
            for (ky in -1..1) {
                var kx = -1
                while (kx <= 1) {
                    val k = kernel[ki++]
                    val c = px[(y + ky) * w + x + kx]
                    rr += ((c shr 16) and 255) * k
                    gg += ((c shr 8) and 255) * k
                    bb += (c and 255) * k
                    kx++
                }
            }
            out[i] = (0xFF000000.toInt()
                or ((rr.coerceIn(0, 255)) shl 16)
                or ((gg.coerceIn(0, 255)) shl 8)
                or (bb.coerceIn(0, 255)))
        }
    }
    val res = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    res.setPixels(out, 0, w, 0, 0, w, h)
    return res
}
