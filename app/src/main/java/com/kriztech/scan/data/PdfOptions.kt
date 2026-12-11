package com.kriztech.scan.data

/**
 * Page formats for PDF export.
 *
 * FIT_TO_IMAGE sizes the PDF page to the image's own aspect ratio (no
 * letterboxing, no data loss); the fixed formats scale the image to fit the
 * chosen paper size.
 */
enum class PageFormat(val label: String, val shortLabel: String) {
    FIT_TO_IMAGE("Fit to image", "Fit"),
    A4("A4", "A4"),
    US_LETTER("US Letter", "Letter"),
    LEGAL("Legal", "Legal");

    val isFixed: Boolean get() = this != FIT_TO_IMAGE

    /** Page size in PDF points (1/72 in). Returns long-edge-oriented W/H. */
    fun pageSizePts(imageW: Int, imageH: Int): Pair<Float, Float> {
        return when (this) {
            US_LETTER -> 612f to 792f
            LEGAL -> 612f to 1008f
            A4 -> 595f to 842f
            FIT_TO_IMAGE -> {
                val maxDim = 842f
                val aspect = imageW.toFloat() / imageH.coerceAtLeast(1)
                if (aspect >= 1f) maxDim to (maxDim / aspect)
                else (maxDim * aspect) to maxDim
            }
        }
    }

    /** Maximum pixel dimensions at a target DPI; null for FIT_TO_IMAGE. */
    fun pixelsForDpi(dpi: Int): Pair<Int, Int>? {
        if (!isFixed) return null
        val (wIn, hIn) = when (this) {
            US_LETTER -> 8.5f to 11.0f
            LEGAL -> 8.5f to 14.0f
            else -> 8.27f to 11.69f
        }
        return (wIn * dpi).toInt().coerceAtLeast(1) to (hIn * dpi).toInt().coerceAtLeast(1)
    }

    companion object {
        fun fromName(name: String?, def: PageFormat): PageFormat =
            name?.let { n -> entries.firstOrNull { it.name == n } } ?: def
    }
}

/**
 * Predefined PDF compression & quality presets.
 * Supports adaptive target-size compression (e.g., < 500 KB for web portals),
 * Balanced everyday sharing, and crisp 300 DPI Print output.
 */
enum class PdfQualityPreset(
    val label: String,
    val title: String,
    val subtitle: String,
    val targetDpi: Int,
    val jpegQuality: Int,
    val forceGrayscale: Boolean,
    val maxTotalBytes: Long? = null
) {
    VERY_SMALL(
        label = "Compact (< 500 KB)",
        title = "Compact (< 500 KB)",
        subtitle = "Web portals & strict upload limits",
        targetDpi = 140,
        jpegQuality = 68,
        forceGrayscale = false,
        maxTotalBytes = 485_000L
    ),
    SMALL(
        label = "Small (150 dpi)",
        title = "Small (150 DPI)",
        subtitle = "Lightweight email attachment",
        targetDpi = 150,
        jpegQuality = 72,
        forceGrayscale = false,
        maxTotalBytes = null
    ),
    STANDARD(
        label = "Balanced (200 dpi)",
        title = "Balanced",
        subtitle = "200 DPI • Sharp text & smaller size",
        targetDpi = 200,
        jpegQuality = 82,
        forceGrayscale = false,
        maxTotalBytes = null
    ),
    HIGH(
        label = "300 DPI Print",
        title = "300 DPI Print",
        subtitle = "Archival & print-shop clarity",
        targetDpi = 300,
        jpegQuality = 92,
        forceGrayscale = false,
        maxTotalBytes = null
    );

    companion object {
        val QUICK_PRESETS = listOf(VERY_SMALL, STANDARD, HIGH)

        fun fromName(name: String?, def: PdfQualityPreset): PdfQualityPreset =
            name?.let { n -> entries.firstOrNull { it.name == n } } ?: def
    }
}
