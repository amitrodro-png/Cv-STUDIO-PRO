package com.example.media

import android.graphics.Bitmap
import android.graphics.Color
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Extracts a cohesive primary + accent color pair from any user photo
 * for the HTML's "Photo -> Theme" feature.
 */
object ThemeColorExtractor {
    data class ExtractedColors(val primaryHex: Long, val accentHex: Long)

    suspend fun extractFromBitmap(source: Bitmap): ExtractedColors = withContext(Dispatchers.Default) {
        val scaled = Bitmap.createScaledBitmap(source, 24, 24, true)
        var rSum = 0L
        var gSum = 0L
        var bSum = 0L
        var count = 0
        var bestSat = -1f
        var accentColor = Color.parseColor("#1D4ED8")

        val hsv = FloatArray(3)
        for (y in 0 until scaled.height) {
            for (x in 0 until scaled.width) {
                val c = scaled.getPixel(x, y)
                if (Color.alpha(c) < 128) continue
                val r = Color.red(c)
                val g = Color.green(c)
                val b = Color.blue(c)
                rSum += r
                gSum += g
                bSum += b
                count++

                Color.colorToHSV(c, hsv)
                val sat = hsv[1]
                val v = hsv[2]
                if (v in 0.28f..0.90f && sat > bestSat) {
                    bestSat = sat
                    accentColor = c
                }
            }
        }
        if (scaled !== source) scaled.recycle()

        if (count == 0) {
            return@withContext ExtractedColors(0xFF0B1F3A, 0xFF1D4ED8)
        }

        val avgColor = Color.rgb((rSum / count).toInt(), (gSum / count).toInt(), (bSum / count).toInt())
        val pHsv = FloatArray(3)
        Color.colorToHSV(avgColor, pHsv)
        // Darken average slightly so white sidebar text stays crisp and legible
        pHsv[1] = (pHsv[1] * 1.15f).coerceIn(0.25f, 0.85f)
        pHsv[2] = pHsv[2].coerceIn(0.18f, 0.36f)
        val primaryArgb = Color.HSVToColor(pHsv)

        ExtractedColors(
            primaryHex = primaryArgb.toLong() and 0xFFFFFFFFL,
            accentHex = accentColor.toLong() and 0xFFFFFFFFL
        )
    }
}
