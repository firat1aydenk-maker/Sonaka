package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class EnhancedImageResult(
    val originalBitmap: Bitmap,
    val enhancedBitmap: Bitmap,
    val enhancedBase64: String,
    val autoSummary: String,
    val sizeKb: Int
)

object ImageAutoEnhancer {
    private const val MAX_PREVIEW_PX = 960
    private const val MAX_DELIVERY_PX = 640
    private const val MAX_BASE64_CHARS = 185_000

    suspend fun loadAndEnhance(
        context: Context,
        uri: Uri,
        autoEnhance: Boolean,
        strengthPercent: Int
    ): Result<EnhancedImageResult> = withContext(Dispatchers.IO) {
        runCatching {
            val original = decodeSampledBitmap(context, uri, MAX_PREVIEW_PX)
                ?: error("Görsel açılamadı. Farklı bir fotoğraf seçin.")
            val result = processBitmap(original, autoEnhance, strengthPercent)
            result
        }
    }

    suspend fun reprocess(
        original: Bitmap,
        autoEnhance: Boolean,
        strengthPercent: Int
    ): EnhancedImageResult = withContext(Dispatchers.Default) {
        processBitmap(original, autoEnhance, strengthPercent)
    }

    private fun processBitmap(
        original: Bitmap,
        autoEnhance: Boolean,
        strengthPercent: Int
    ): EnhancedImageResult {
        val strength = (strengthPercent.coerceIn(0, 100) / 100f)
        val processed: Bitmap
        val summary: String

        if (!autoEnhance || strength <= 0.01f) {
            processed = original.copy(Bitmap.Config.ARGB_8888, false)
            summary = "Orijinal görünüm"
        } else {
            val avgLuma = estimateAverageLuminance(original)
            // Smart adaptive brightness lift for dim photos, gentle polish for bright ones
            val brightnessLift = when {
                avgLuma < 85f -> 20f * strength
                avgLuma < 130f -> 10f * strength
                avgLuma > 205f -> -6f * strength
                else -> 4f * strength
            }
            val contrast = 1f + (0.20f * strength)
            val saturation = 1f + (0.24f * strength)
            val warmth = 5f * strength

            processed = applyStudioColorGrade(
                source = original,
                contrast = contrast,
                brightness = brightnessLift,
                saturation = saturation,
                warmth = warmth
            )
            val toneDesc = when {
                avgLuma < 85f -> "Düşük ışık aydınlatıldı"
                avgLuma > 205f -> "Parlaklık dengelendi"
                else -> "Kontrast & canlılık güçlendirildi"
            }
            summary = "$toneDesc (%${strengthPercent.coerceIn(0, 100)})"
        }

        val encoded = encodeBoundedDataUri(processed)
        return EnhancedImageResult(
            originalBitmap = original,
            enhancedBitmap = processed,
            enhancedBase64 = encoded,
            autoSummary = summary,
            sizeKb = (encoded.length * 3 / 4) / 1024
        )
    }

    private fun applyStudioColorGrade(
        source: Bitmap,
        contrast: Float,
        brightness: Float,
        saturation: Float,
        warmth: Float
    ): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

        val satMatrix = ColorMatrix().apply { setSaturation(saturation) }
        val shift = brightness + (1f - contrast) * 128f
        val toneMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, shift + warmth,
                0f, contrast, 0f, 0f, shift + warmth * 0.35f,
                0f, 0f, contrast, 0f, shift - warmth * 0.45f,
                0f, 0f, 0f, 1f, 0f
            )
        )
        satMatrix.postConcat(toneMatrix)
        paint.colorFilter = ColorMatrixColorFilter(satMatrix)
        canvas.drawBitmap(source, Matrix(), paint)
        return out
    }

    private fun estimateAverageLuminance(bitmap: Bitmap): Float {
        val sampleW = 24
        val sampleH = 24
        val scaled = Bitmap.createScaledBitmap(bitmap, sampleW, sampleH, true)
        var sum = 0.0
        var count = 0
        for (y in 0 until scaled.height) {
            for (x in 0 until scaled.width) {
                val p = scaled.getPixel(x, y)
                val r = Color.red(p)
                val g = Color.green(p)
                val b = Color.blue(p)
                sum += 0.299 * r + 0.587 * g + 0.114 * b
                count++
            }
        }
        if (scaled !== bitmap) scaled.recycle()
        return if (count == 0) 128f else (sum / count).toFloat()
    }

    private fun encodeBoundedDataUri(bitmap: Bitmap): String {
        val scaled = scaleDownIfNeeded(bitmap, MAX_DELIVERY_PX)
        val qualities = listOf(72, 60, 48, 38, 28)
        var base64 = ""
        for (q in qualities) {
            val stream = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, q, stream)
            val bytes = stream.toByteArray()
            val candidate = "data:image/jpeg;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP)
            base64 = candidate
            if (candidate.length <= MAX_BASE64_CHARS) {
                break
            }
        }
        if (scaled !== bitmap) scaled.recycle()
        return base64.take(MAX_BASE64_CHARS)
    }

    fun decodeDataUri(raw: String): Bitmap? {
        if (raw.isBlank()) return null
        return runCatching {
            val clean = if (raw.contains("base64,")) raw.substringAfter("base64,") else raw
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }

    private fun decodeSampledBitmap(context: Context, uri: Uri, maxSizePx: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOpts)
        }
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var inSample = 1
        val maxDim = maxOf(boundsOpts.outWidth, boundsOpts.outHeight)
        while (maxDim / inSample > maxSizePx * 2) {
            inSample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = inSample }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOpts)
        } ?: return null

        val fitted = scaleDownIfNeeded(decoded, maxSizePx)
        if (fitted !== decoded) decoded.recycle()
        return fitted
    }

    private fun scaleDownIfNeeded(source: Bitmap, maxEdge: Int): Bitmap {
        val w = source.width
        val h = source.height
        val longest = maxOf(w, h)
        if (longest <= maxEdge) return source
        val ratio = maxEdge.toFloat() / longest.toFloat()
        val nw = (w * ratio).toInt().coerceAtLeast(1)
        val nh = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, nw, nh, true)
    }
}
