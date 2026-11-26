package com.example.mp3retrowidget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Turns the picture the user cropped into the bitmap that is painted on the
 * widget body: centre-cropped to the widget proportions, brightness / darken
 * applied and clipped by the per-skin photo mask, so the LCD, the keys and the
 * printed labels always stay on top of the photo.
 */
object PhotoProcessor {

    private const val SOURCE_NAME = "photo_source.png"

    /** Opaque pixels budget: 150k px ARGB is ~600 KB, safe for a RemoteViews. */
    private const val TARGET_AREA = 150_000f

    private var cache: Bitmap? = null
    private var cacheKey: String? = null

    fun sourceFile(context: Context): File = File(context.filesDir, SOURCE_NAME)

    fun hasSource(context: Context): Boolean = sourceFile(context).exists()

    fun saveCropped(context: Context, bitmap: Bitmap): Boolean = try {
        FileOutputStream(sourceFile(context)).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        invalidate()
        true
    } catch (e: Exception) {
        false
    }

    fun delete(context: Context) {
        sourceFile(context).delete()
        invalidate()
    }

    fun invalidate() {
        val previous = cache
        cache = null
        cacheKey = null
        if (previous != null && !previous.isRecycled) previous.recycle()
    }

    /** Mask bitmap of a skin, cached (they are large PNGs). */
    private var maskCache: Bitmap? = null
    private var maskCacheRes: Int = 0

    private fun mask(context: Context, spec: SkinSpec): Bitmap? {
        if (maskCache != null && maskCacheRes == spec.maskRes) return maskCache
        val decoded = try {
            BitmapFactory.decodeResource(context.resources, spec.maskRes)
        } catch (e: Throwable) {
            null
        } ?: return null
        maskCache?.recycle()
        maskCache = decoded
        maskCacheRes = spec.maskRes
        return decoded
    }

    /**
     * Bitmap ready to be handed to RemoteViews, or null when there is no photo.
     * [widthDp] is the real widget width so the mask keeps its proportions.
     */
    fun render(context: Context, spec: SkinSpec, widthDp: Int): Bitmap? {
        val file = sourceFile(context)
        if (!file.exists()) return null

        val brightness = WidgetPrefs.photoBrightness(context)
        val darken = WidgetPrefs.photoDarken(context)
        val key = "${file.lastModified()}|${spec.id}|$brightness|$darken|$widthDp"
        cache?.let { cached ->
            if (key == cacheKey && !cached.isRecycled) return cached
        }

        val bitmap = build(context, spec, file, brightness, darken, widthDp) ?: return null
        val previous = cache
        cache = bitmap
        cacheKey = key
        if (previous != null && previous !== bitmap && !previous.isRecycled) {
            previous.recycle()
        }
        return bitmap
    }

    private fun build(
        context: Context,
        spec: SkinSpec,
        file: File,
        brightness: Int,
        darken: Int,
        widthDp: Int
    ): Bitmap? {
        val source = decode(file) ?: return null

        // The mask has the exact aspect of the artwork, so the photo does too.
        val aspect = spec.artW.toFloat() / spec.artH.toFloat()
        var width = sqrt(TARGET_AREA * aspect)
        var height = width / aspect

        // Do not render much wider than the widget itself.
        val widgetPx = max(widthDp, 90) * 3f
        if (width > widgetPx) {
            width = widgetPx
            height = width / aspect
        }

        val outW = max(width.toInt(), 64)
        val outH = max(height.toInt(), 64)

        val output = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(brightnessMatrix(brightness))
        }
        canvas.drawBitmap(source, centreCrop(source, outW, outH), Rect(0, 0, outW, outH), paint)

        if (darken > 0) {
            canvas.drawColor(Color.argb(darkenAlpha(darken), 0, 0, 0))
        }

        // Clip the photo to the shell: LCD, keys and labels are punched out.
        val mask = mask(context, spec)
        if (mask != null) {
            val scaled = if (mask.width == outW && mask.height == outH) {
                mask
            } else {
                Bitmap.createScaledBitmap(mask, outW, outH, true)
            }
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            }
            canvas.drawBitmap(scaled, 0f, 0f, maskPaint)
            if (scaled !== mask) scaled.recycle()
        }

        source.recycle()
        return output
    }

    private fun centreCrop(source: Bitmap, dstW: Int, dstH: Int): Rect {
        val srcW = source.width
        val srcH = source.height
        val srcAspect = srcW.toFloat() / srcH
        val dstAspect = dstW.toFloat() / dstH
        return if (srcAspect > dstAspect) {
            val w = (srcH * dstAspect).toInt().coerceAtLeast(1)
            val left = (srcW - w) / 2
            Rect(left, 0, left + w, srcH)
        } else {
            val h = (srcW / dstAspect).toInt().coerceAtLeast(1)
            val top = (srcH - h) / 2
            Rect(0, top, srcW, top + h)
        }
    }

    private fun decode(file: File): Bitmap? = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)

        var sample = 1
        val largest = max(bounds.outWidth, bounds.outHeight)
        while (largest / sample > 1600) sample *= 2

        BitmapFactory.decodeFile(
            file.absolutePath,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
        )
    } catch (e: Throwable) {
        null
    }

    /** Small thumbnail for the settings screen, with the same brightness and darken. */
    fun preview(context: Context, maxSize: Int): Bitmap? {
        val source = decode(sourceFile(context)) ?: return null
        val scale = min(maxSize.toFloat() / source.width, maxSize.toFloat() / source.height)
        val w = max((source.width * scale).toInt(), 1)
        val h = max((source.height * scale).toInt(), 1)
        val scaled = Bitmap.createScaledBitmap(source, w, h, true)
        if (scaled !== source) source.recycle()

        val brightness = WidgetPrefs.photoBrightness(context)
        val darken = WidgetPrefs.photoDarken(context)
        if (brightness == 50 && darken == 0) return scaled

        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(brightnessMatrix(brightness))
        }
        canvas.drawBitmap(scaled, 0f, 0f, paint)
        if (darken > 0) canvas.drawColor(Color.argb(darkenAlpha(darken), 0, 0, 0))
        if (!scaled.isRecycled) scaled.recycle()
        return out
    }

    /** 50 leaves the photo untouched; 0 is darker and 100 is brighter. */
    private fun brightnessMatrix(brightness: Int): ColorMatrix {
        val scale = 0.45f + (brightness.coerceIn(0, 100) / 100f) * 1.1f
        return ColorMatrix().apply { setScale(scale, scale, scale, 1f) }
    }

    private fun darkenAlpha(darken: Int): Int =
        (darken.coerceIn(0, 100) * 2.4f).toInt().coerceIn(0, 245)
}
