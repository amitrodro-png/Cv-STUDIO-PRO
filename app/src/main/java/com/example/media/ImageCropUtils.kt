package com.example.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

object ImageCropUtils {

    fun transformBitmap(
        source: Bitmap,
        rotationDeg: Float,
        flipH: Boolean,
        flipV: Boolean
    ): Bitmap {
        if (rotationDeg == 0f && !flipH && !flipV) return source
        val rad = Math.toRadians(rotationDeg.toDouble())
        val cosA = abs(cos(rad))
        val sinA = abs(sin(rad))
        val newW = maxOf(1, ceil(source.width * cosA + source.height * sinA).toInt())
        val newH = maxOf(1, ceil(source.width * sinA + source.height * cosA).toInt())

        val out = Bitmap.createBitmap(newW, newH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val matrix = Matrix().apply {
            postTranslate(-source.width / 2f, -source.height / 2f)
            postScale(if (flipH) -1f else 1f, if (flipV) -1f else 1f)
            postRotate(rotationDeg)
            postTranslate(newW / 2f, newH / 2f)
        }
        canvas.drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        return out
    }

    /**
     * Crops normalized rect (0f..1f) from the transformed bitmap, optionally masking as a circle
     * and adding a crisp border.
     */
    fun cropNormalized(
        source: Bitmap,
        normRect: RectF,
        isCircle: Boolean,
        addWhiteBorder: Boolean
    ): Bitmap {
        val left = (normRect.left.coerceIn(0f, 0.99f) * source.width).toInt()
        val top = (normRect.top.coerceIn(0f, 0.99f) * source.height).toInt()
        val right = (normRect.right.coerceIn(normRect.left + 0.02f, 1f) * source.width).toInt()
        val bottom = (normRect.bottom.coerceIn(normRect.top + 0.02f, 1f) * source.height).toInt()

        val cropW = (right - left).coerceAtLeast(16)
        val cropH = (bottom - top).coerceAtLeast(16)

        val out = Bitmap.createBitmap(cropW, cropH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        if (isCircle) {
            val clipPath = Path().apply {
                addOval(RectF(0f, 0f, cropW.toFloat(), cropH.toFloat()), Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(source, Rect(left, top, right, bottom), Rect(0, 0, cropW, cropH), paint)
            canvas.restore()
        } else {
            canvas.drawBitmap(source, Rect(left, top, right, bottom), Rect(0, 0, cropW, cropH), paint)
        }

        if (addWhiteBorder) {
            val stroke = maxOf(3f, minOf(cropW, cropH) * 0.02f)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = stroke
            }
            if (isCircle) {
                canvas.drawOval(
                    RectF(stroke / 2f, stroke / 2f, cropW - stroke / 2f, cropH - stroke / 2f),
                    borderPaint
                )
            } else {
                canvas.drawRect(stroke / 2f, stroke / 2f, cropW - stroke / 2f, cropH - stroke / 2f, borderPaint)
            }
        }

        return out
    }
}
