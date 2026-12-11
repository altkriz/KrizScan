package com.kriztech.scan.scan

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class OverlayPlacement(val label: String, val xFrac: Float, val yFrac: Float) {
    BOTTOM_RIGHT("Bottom Right", 0.72f, 0.84f),
    BOTTOM_LEFT("Bottom Left", 0.28f, 0.84f),
    BOTTOM_CENTER("Bottom Center", 0.50f, 0.86f),
    CENTER("Center", 0.50f, 0.50f),
    TOP_RIGHT("Top Right", 0.76f, 0.14f)
}

sealed class PageOverlay {
    abstract val placement: OverlayPlacement
    abstract val scale: Float

    data class Signature(
        val strokes: List<List<Pair<Float, Float>>>, // normalized 0..1 inside signature box
        val colorInt: Int = Color.parseColor("#0F172A"),
        val strokeWidthDp: Float = 4f,
        override val placement: OverlayPlacement = OverlayPlacement.BOTTOM_RIGHT,
        override val scale: Float = 0.28f
    ) : PageOverlay()

    data class Stamp(
        val label: String,
        val sublabel: String = "",
        val colorInt: Int = Color.parseColor("#00A896"),
        val tiltDegrees: Float = -12f,
        override val placement: OverlayPlacement = OverlayPlacement.BOTTOM_RIGHT,
        override val scale: Float = 0.30f
    ) : PageOverlay()
}

object OverlayRenderer {

    fun applyAll(src: Bitmap, overlays: List<PageOverlay>): Bitmap {
        if (overlays.isEmpty()) return src
        val out = src.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()

        for (item in overlays) {
            when (item) {
                is PageOverlay.Signature -> drawSignature(canvas, w, h, item)
                is PageOverlay.Stamp -> drawStamp(canvas, w, h, item)
            }
        }
        return out
    }

    private fun drawSignature(canvas: Canvas, w: Float, h: Float, sig: PageOverlay.Signature) {
        if (sig.strokes.isEmpty()) return
        val boxW = w * sig.scale.coerceIn(0.14f, 0.65f)
        val boxH = boxW * 0.45f
        val cx = w * sig.placement.xFrac
        val cy = h * sig.placement.yFrac
        val left = (cx - boxW / 2f).coerceIn(w * 0.04f, w - boxW - w * 0.04f)
        val top = (cy - boxH / 2f).coerceIn(h * 0.04f, h - boxH - h * 0.04f)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = sig.colorInt
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = (w * 0.0042f).coerceAtLeast(3f) * (sig.strokeWidthDp / 4f)
        }

        for (stroke in sig.strokes) {
            if (stroke.size < 2) continue
            val path = Path()
            path.moveTo(left + stroke[0].first * boxW, top + stroke[0].second * boxH)
            for (i in 1 until stroke.size) {
                val prev = stroke[i - 1]
                val curr = stroke[i]
                val mx = left + ((prev.first + curr.first) / 2f) * boxW
                val my = top + ((prev.second + curr.second) / 2f) * boxH
                path.quadTo(left + prev.first * boxW, top + prev.second * boxH, mx, my)
            }
            val last = stroke.last()
            path.lineTo(left + last.first * boxW, top + last.second * boxH)
            canvas.drawPath(path, paint)
        }
    }

    private fun drawStamp(canvas: Canvas, w: Float, h: Float, stamp: PageOverlay.Stamp) {
        val text = stamp.label.trim().uppercase(Locale.US)
        if (text.isEmpty()) return

        val boxW = w * stamp.scale.coerceIn(0.18f, 0.55f)
        val cx = w * stamp.placement.xFrac
        val cy = h * stamp.placement.yFrac

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stamp.colorInt
            alpha = 215
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = boxW * 0.22f
            letterSpacing = 0.08f
        }
        val measured = textPaint.measureText(text)
        if (measured > boxW * 0.84f) {
            textPaint.textSize *= (boxW * 0.84f) / measured
        }

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stamp.colorInt
            alpha = 190
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
            textSize = textPaint.textSize * 0.45f
        }

        val hasSub = stamp.sublabel.isNotBlank()
        val padX = textPaint.textSize * 0.55f
        val padY = textPaint.textSize * 0.40f
        val rectW = maxOf(textPaint.measureText(text), if (hasSub) subPaint.measureText(stamp.sublabel) else 0f) + padX * 2f
        val rectH = textPaint.textSize + padY * 2f + (if (hasSub) subPaint.textSize * 1.4f else 0f)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stamp.colorInt
            alpha = 215
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.0045f).coerceAtLeast(3f)
        }
        val innerBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stamp.colorInt
            alpha = 140
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.002f).coerceAtLeast(1.5f)
        }

        canvas.save()
        canvas.translate(cx, cy)
        canvas.rotate(stamp.tiltDegrees)

        val outer = RectF(-rectW / 2f, -rectH / 2f, rectW / 2f, rectH / 2f)
        val radius = textPaint.textSize * 0.28f
        canvas.drawRoundRect(outer, radius, radius, borderPaint)
        val inset = borderPaint.strokeWidth * 1.7f
        val inner = RectF(outer.left + inset, outer.top + inset, outer.right - inset, outer.bottom - inset)
        canvas.drawRoundRect(inner, radius * 0.7f, radius * 0.7f, innerBorderPaint)

        val fm = textPaint.fontMetrics
        val mainY = if (hasSub) {
            -subPaint.textSize * 0.5f - (fm.ascent + fm.descent) / 2f
        } else {
            -(fm.ascent + fm.descent) / 2f
        }
        canvas.drawText(text, 0f, mainY, textPaint)

        if (hasSub) {
            val sfm = subPaint.fontMetrics
            val subY = textPaint.textSize * 0.55f - (sfm.ascent + sfm.descent) / 2f
            canvas.drawText(stamp.sublabel, 0f, subY, subPaint)
        }
        canvas.restore()
    }

    fun todayStampDate(): String = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
}

/** Local on-device storage for reusable user signature preview thumbnails. */
object SignatureStore {
    private const val FILE_NAME = "saved_signature.json"

    fun save(context: Context, strokes: List<List<Pair<Float, Float>>>) {
        runCatching {
            val serialized = strokes.joinToString("|") { s ->
                s.joinToString(";") { "${it.first},${it.second}" }
            }
            File(context.filesDir, FILE_NAME).writeText(serialized)
        }
    }

    fun load(context: Context): List<List<Pair<Float, Float>>> {
        return runCatching {
            val f = File(context.filesDir, FILE_NAME)
            if (!f.exists()) return emptyList()
            val text = f.readText().trim()
            if (text.isEmpty()) return emptyList()
            text.split("|").mapNotNull { strokeStr ->
                val pts = strokeStr.split(";").mapNotNull { pt ->
                    val parts = pt.split(",")
                    if (parts.size == 2) {
                        val x = parts[0].toFloatOrNull()
                        val y = parts[1].toFloatOrNull()
                        if (x != null && y != null) x to y else null
                    } else null
                }
                if (pts.size >= 2) pts else null
            }
        }.getOrElse { emptyList() }
    }
}
