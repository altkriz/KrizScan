package com.kriztech.scan.scan

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

/**
 * Multi-mode document composers:
 *  - ID Card mode: neatly places Front & Back sides on a single clean A4 page.
 *  - Book mode: splits a 2-page spread along the center spine into Left & Right pages.
 */
object DocumentComposer {

    fun composeIdCard(front: Bitmap, back: Bitmap): Bitmap {
        // Standard A4 portrait proportion at ~200 DPI (1654 x 2339)
        val outW = 1654
        val outH = 2339
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.WHITE)

        val marginX = outW * 0.14f
        val targetW = outW - marginX * 2f
        val cardAspect = 1.586f // ISO/IEC 7810 ID-1 standard aspect ratio
        val slotH = (targetW / cardAspect).coerceAtMost(outH * 0.36f)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        fun drawCard(src: Bitmap, topY: Float) {
            val scale = minOf(targetW / src.width, slotH / src.height)
            val dw = src.width * scale
            val dh = src.height * scale
            val left = (outW - dw) / 2f
            val top = topY + (slotH - dh) / 2f
            val dst = RectF(left, top, left + dw, top + dh)
            canvas.drawBitmap(src, null, dst, bitmapPaint)
            canvas.drawRect(dst, borderPaint)
        }

        val gap = outH * 0.08f
        val totalH = slotH * 2f + gap
        val startY = (outH - totalH) / 2f
        drawCard(front, startY)
        drawCard(back, startY + slotH + gap)
        return out
    }

    fun splitBookSpread(spread: Bitmap): Pair<Bitmap, Bitmap> {
        val w = spread.width
        val h = spread.height
        val halfW = (w / 2).coerceAtLeast(1)
        val left = Bitmap.createBitmap(spread, 0, 0, halfW, h)
        val right = Bitmap.createBitmap(spread, halfW, 0, (w - halfW).coerceAtLeast(1), h)
        return left to right
    }
}
