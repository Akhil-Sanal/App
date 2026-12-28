package com.example.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import com.example.data.model.FrameTelemetry
import kotlin.math.max
import kotlin.math.roundToInt

object FrameProcessor {
    private const val MAX_ANALYSIS_EDGE = 960
    private const val MAX_THUMB_EDGE = 260

    fun scaleDown(source: Bitmap, maxEdge: Int = MAX_ANALYSIS_EDGE): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxEdge) return source
        val factor = maxEdge.toFloat() / largest.toFloat()
        val targetW = (source.width * factor).roundToInt().coerceAtLeast(1)
        val targetH = (source.height * factor).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    fun makeThumbnail(source: Bitmap): Bitmap = scaleDown(source, MAX_THUMB_EDGE)

    fun decodeFromUri(context: Context, uri: Uri): Bitmap? {
        return runCatching {
            val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val largest = max(info.size.width, info.size.height)
                    if (largest > MAX_ANALYSIS_EDGE) {
                        val sample = (largest.toFloat() / MAX_ANALYSIS_EDGE.toFloat()).roundToInt()
                        decoder.setTargetSampleSize(sample.coerceAtLeast(1))
                    }
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
            raw?.let { scaleDown(it, MAX_ANALYSIS_EDGE) }
        }.getOrNull()
    }

    fun computeTelemetry(bitmap: Bitmap): FrameTelemetry {
        val stepX = (bitmap.width / 24).coerceAtLeast(1)
        val stepY = (bitmap.height / 24).coerceAtLeast(1)

        var lumSum = 0.0
        var rSum = 0.0
        var gSum = 0.0
        var bSum = 0.0
        var samples = 0

        var y = 0
        while (y < bitmap.height) {
            var x = 0
            while (x < bitmap.width) {
                val px = bitmap.getPixel(x, y)
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                rSum += r
                gSum += g
                bSum += b
                lumSum += (0.2126 * r + 0.7152 * g + 0.0722 * b)
                samples++
                x += stepX
            }
            y += stepY
        }

        val count = samples.coerceAtLeast(1)
        val avgLum = lumSum / count
        val brightnessPct = ((avgLum / 255.0) * 100.0).roundToInt().coerceIn(0, 100)
        val avgR = rSum / count
        val avgG = gSum / count
        val avgB = bSum / count

        val tone = when {
            brightnessPct < 18 -> "dark"
            avgR > avgB + 18 && avgR >= avgG -> "warm"
            avgB > avgR + 18 && avgB >= avgG -> "cool"
            avgG > avgR + 14 && avgG > avgB + 14 -> "green-tinted"
            else -> "neutral"
        }

        return FrameTelemetry(
            width = bitmap.width,
            height = bitmap.height,
            brightnessPercent = brightnessPct,
            toneDescription = tone,
            isLowLight = brightnessPct < 30,
        )
    }
}
