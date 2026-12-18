package com.lumivo.themes.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import com.lumivo.themes.model.EffectiveTheme
import com.lumivo.themes.model.IconShape
import com.lumivo.themes.model.IconStyle
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sign
import kotlin.math.sin

/** How icons should look for a theme. */
data class IconLook(
    val shape: IconShape,
    val style: IconStyle,
    val background: Int,
    val foreground: Int,
) {
    companion object {
        fun of(t: EffectiveTheme) = IconLook(t.iconShape, t.iconStyle, t.spec.surface, t.accent)
    }
}

object IconShapes {
    /** The outline path for an icon of the given size (pixels). */
    fun path(shape: IconShape, size: Float): Path = Path().apply {
        when (shape) {
            IconShape.CIRCLE -> addCircle(size / 2f, size / 2f, size / 2f, Path.Direction.CW)
            IconShape.ROUNDED_SQUARE -> addRoundRect(RectF(0f, 0f, size, size), size * 0.22f, size * 0.22f, Path.Direction.CW)
            IconShape.TEARDROP -> {
                val r = size / 2f
                val small = size * 0.16f
                addRoundRect(
                    RectF(0f, 0f, size, size),
                    floatArrayOf(r, r, r, r, small, small, r, r),
                    Path.Direction.CW,
                )
            }
            IconShape.SQUIRCLE -> {
                val n = 4.0
                val r = size / 2f
                val steps = 72
                for (i in 0..steps) {
                    val t = 2 * Math.PI * i / steps
                    val c = cos(t); val s = sin(t)
                    val x = r + r * sign(c) * abs(c).pow(2.0 / n)
                    val y = r + r * sign(s) * abs(s).pow(2.0 / n)
                    if (i == 0) moveTo(x.toFloat(), y.toFloat()) else lineTo(x.toFloat(), y.toFloat())
                }
                close()
            }
        }
    }
}

object IconRenderer {

    private val cache = HashMap<String, Bitmap>()

    fun render(app: AppEntry, sizePx: Int, look: IconLook): Bitmap {
        val key = "${app.key}|$sizePx|$look"
        synchronized(cache) { cache[key]?.let { return it } }
        val bmp = draw(app.icon, sizePx, look)
        synchronized(cache) {
            if (cache.size > 600) cache.clear()
            cache[key] = bmp
        }
        return bmp
    }

    private fun copyOf(d: Drawable): Drawable = (d.constantState?.newDrawable() ?: d).mutate()

    fun draw(icon: Drawable, sizePx: Int, look: IconLook): Bitmap {
        val size = sizePx.toFloat()
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val shapePath = IconShapes.path(look.shape, size)
        c.save()
        c.clipPath(shapePath)

        val adaptive = icon as? AdaptiveIconDrawable
        // Adaptive icon layers are 1.5x the visible area.
        val pad = (size * 0.25f).toInt()

        when (look.style) {
            IconStyle.ORIGINAL -> {
                if (adaptive != null) {
                    adaptive.background?.let { bg -> copyOf(bg).apply { setBounds(-pad, -pad, sizePx + pad, sizePx + pad) }.draw(c) }
                    adaptive.foreground?.let { fg -> copyOf(fg).apply { setBounds(-pad, -pad, sizePx + pad, sizePx + pad) }.draw(c) }
                } else {
                    c.drawColor(Color.WHITE)
                    val inset = (size * 0.12f).toInt()
                    copyOf(icon).apply { setBounds(inset, inset, sizePx - inset, sizePx - inset) }.draw(c)
                }
            }
            IconStyle.THEMED, IconStyle.OUTLINE -> {
                if (look.style == IconStyle.THEMED) {
                    c.drawColor(look.background)
                } else {
                    c.drawColor(Color.argb(110, Color.red(look.background), Color.green(look.background), Color.blue(look.background)))
                }
                val glyph: Drawable
                val fromAdaptive: Boolean
                if (adaptive != null) {
                    val mono = if (Build.VERSION.SDK_INT >= 33) adaptive.monochrome else null
                    glyph = copyOf(mono ?: adaptive.foreground ?: icon)
                    fromAdaptive = mono != null || adaptive.foreground != null
                } else {
                    glyph = copyOf(icon)
                    fromAdaptive = false
                }
                glyph.colorFilter = PorterDuffColorFilter(look.foreground, PorterDuff.Mode.SRC_IN)
                if (fromAdaptive) glyph.setBounds(-pad, -pad, sizePx + pad, sizePx + pad)
                else {
                    val inset = (size * 0.24f).toInt()
                    glyph.setBounds(inset, inset, sizePx - inset, sizePx - inset)
                }
                glyph.draw(c)
            }
        }
        c.restore()

        if (look.style == IconStyle.OUTLINE) {
            val strokeW = size * 0.05f
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = strokeW; color = look.foreground
            }
            // Draw the border slightly inside so it isn't clipped.
            val inner = IconShapes.path(look.shape, size - strokeW)
            c.save()
            c.translate(strokeW / 2f, strokeW / 2f)
            c.drawPath(inner, p)
            c.restore()
        }
        return bmp
    }
}
