package com.lumivo.themes.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager
import com.lumivo.themes.model.ThemeSpec
import com.lumivo.themes.model.WallpaperSource
import kotlin.math.max

enum class WallpaperTarget(val label: String) { BOTH("Home + Lock"), HOME("Home"), LOCK("Lock") }

object BitmapUtil {

    fun screenSize(context: Context): Pair<Int, Int> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val b = wm.maximumWindowMetrics.bounds
            minOf(b.width(), b.height()) to maxOf(b.width(), b.height())
        } else {
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(dm)
            minOf(dm.widthPixels, dm.heightPixels) to maxOf(dm.widthPixels, dm.heightPixels)
        }
    }

    /** Scales and crops [src] so it exactly fills width x height. */
    fun centerCrop(src: Bitmap, width: Int, height: Int): Bitmap {
        val out = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val scale = max(width / src.width.toFloat(), height / src.height.toFloat())
        val dx = (width - src.width * scale) / 2f
        val dy = (height - src.height * scale) / 2f
        val m = Matrix().apply { setScale(scale, scale); postTranslate(dx, dy) }
        Canvas(out).drawBitmap(src, m, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        return out
    }

    private fun sampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var s = 1
        while (srcW / (s * 2) >= reqW && srcH / (s * 2) >= reqH) s *= 2
        return s
    }

    /** Loads a photo the user picked, roughly at the requested size, with correct rotation. */
    fun decodeUri(context: Context, uri: Uri, reqW: Int, reqH: Int): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                decoder.setTargetSampleSize(sampleSize(info.size.width, info.size.height, reqW, reqH))
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, reqW, reqH)
            }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        }
    }.getOrNull()

    fun decodeFile(path: String, reqW: Int, reqH: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, bounds)
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, reqW, reqH) }
        BitmapFactory.decodeFile(path, opts)
    }.getOrNull()

    fun decodeBytes(bytes: ByteArray, reqW: Int, reqH: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, reqW, reqH) }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }.getOrNull()

    /** The full-size wallpaper for a theme (or the user's own photo). */
    fun wallpaperFor(context: Context, spec: ThemeSpec, customUri: Uri?, width: Int, height: Int): Bitmap {
        if (customUri != null) {
            decodeUri(context, customUri, width, height)?.let { return centerCrop(it, width, height) }
        }
        return when (val src = spec.wallpaper) {
            is WallpaperSource.Builtin -> WallpaperArt.render(src.artId, width, height)
            is WallpaperSource.File -> decodeFile(src.path, width, height)?.let { centerCrop(it, width, height) }
                ?: WallpaperArt.render("dark_minimal", width, height)
        }
    }
}

object WallpaperApplier {
    /** Sets the phone's wallpaper. On Android 12+ this also recolors the system (Material You). */
    fun apply(context: Context, spec: ThemeSpec, customUri: Uri?, target: WallpaperTarget) {
        val (w, h) = BitmapUtil.screenSize(context)
        val bmp = BitmapUtil.wallpaperFor(context, spec, customUri, w, h)
        val wm = WallpaperManager.getInstance(context)
        val flags = when (target) {
            WallpaperTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            WallpaperTarget.HOME -> WallpaperManager.FLAG_SYSTEM
            WallpaperTarget.LOCK -> WallpaperManager.FLAG_LOCK
        }
        wm.setBitmap(bmp, null, true, flags)
    }
}
