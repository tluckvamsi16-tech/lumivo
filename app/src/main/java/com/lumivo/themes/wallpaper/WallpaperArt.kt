package com.lumivo.themes.wallpaper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Original wallpaper artwork for the built-in themes, drawn entirely in code.
 * Drawing in code means the art is sharp on every screen size and the app stays small.
 * Everything is laid out in a 1080 x 2400 "design space" and scaled to the real screen.
 */
object WallpaperArt {

    fun render(artId: String, width: Int, height: Int): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val w = width.toFloat()
        val h = height.toFloat()
        when (artId) {
            "sea_voyager" -> seaVoyager(c, w, h)
            "shinobi_night" -> shinobiNight(c, w, h)
            "dark_minimal" -> darkMinimal(c, w, h)
            "pure_minimal" -> pureMinimal(c, w, h)
            "ocean_breeze" -> oceanBreeze(c, w, h)
            "sakura" -> sakura(c, w, h)
            "forest_calm" -> forestCalm(c, w, h)
            "amoled_gold" -> amoledGold(c, w, h)
            "cosmic_space" -> cosmicSpace(c, w, h)
            else -> c.drawColor(Color.BLACK)
        }
        return bmp
    }

    // ---------- helpers ----------

    private fun col(hex: Long): Int = hex.toInt()

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color))

    private fun fill(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; style = Paint.Style.FILL }

    private fun stroke(color: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color; style = Paint.Style.STROKE; strokeWidth = width
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }

    private fun vGradient(c: Canvas, w: Float, top: Float, bottom: Float, colors: IntArray, positions: FloatArray? = null) {
        val p = Paint().apply { shader = LinearGradient(0f, top, 0f, bottom, colors, positions, Shader.TileMode.CLAMP) }
        c.drawRect(0f, top, w, bottom, p)
    }

    private fun glow(c: Canvas, x: Float, y: Float, r: Float, color: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(x, y, r, intArrayOf(color, withAlpha(color, 0)), null, Shader.TileMode.CLAMP)
        }
        c.drawCircle(x, y, r, p)
    }

    private fun stars(c: Canvas, w: Float, top: Float, bottom: Float, count: Int, seed: Int, u: Float) {
        val rnd = Random(seed)
        val p = fill(Color.WHITE)
        repeat(count) {
            val x = rnd.nextFloat() * w
            val y = top + rnd.nextFloat() * (bottom - top)
            val r = (0.8f + rnd.nextFloat() * 2.2f) * u
            p.alpha = 60 + rnd.nextInt(195)
            c.drawCircle(x, y, r, p)
        }
    }

    // ---------- 1. Sea Voyager ----------
    private fun seaVoyager(c: Canvas, w: Float, h: Float) {
        val u = w / 1080f
        val horizon = h * 0.62f
        vGradient(
            c, w, 0f, horizon,
            intArrayOf(col(0xFF2B1B4F), col(0xFF6B2C5F), col(0xFFC2405A), col(0xFFF08A4B), col(0xFFF7B267)),
            floatArrayOf(0f, 0.35f, 0.65f, 0.88f, 1f),
        )
        // anime-style cloud bands
        val cloud = fill(withAlpha(col(0xFFF28B6B), 150))
        listOf(0.18f to 0.30f, 0.62f to 0.22f, 0.35f to 0.42f, 0.8f to 0.38f).forEachIndexed { i, (cx, cy) ->
            val cw = (260 + i * 40) * u
            c.drawRoundRect(RectF(cx * w - cw, cy * h, cx * w + cw, cy * h + 34 * u), 20 * u, 20 * u, cloud)
            c.drawRoundRect(RectF(cx * w - cw * 0.6f, cy * h - 26 * u, cx * w + cw * 0.5f, cy * h + 10 * u), 20 * u, 20 * u, cloud)
        }
        // sun with glow and horizontal cut bands
        val sunX = w * 0.5f
        val sunY = horizon - 40 * u
        val sunR = 180 * u
        glow(c, sunX, sunY, sunR * 2.6f, withAlpha(col(0xFFFFD27A), 140))
        c.drawCircle(sunX, sunY, sunR, fill(col(0xFFFFE2A0)))
        val band = fill(col(0xFFF4A05A))
        for (i in 0 until 5) {
            val y = sunY + (20 + i * 30) * u
            c.drawRect(sunX - sunR, y, sunX + sunR, y + (4 + i * 3) * u, band)
        }
        // sea
        vGradient(c, w, horizon, h, intArrayOf(col(0xFF4A2A5C), col(0xFF241A45), col(0xFF0F1029)))
        // sun reflection
        val refl = stroke(withAlpha(col(0xFFFFD27A), 200), 7 * u)
        for (i in 0 until 14) {
            val y = horizon + (18 + i * 34) * u
            val half = (150 - i * 9).coerceAtLeast(20) * u
            c.drawLine(sunX - half, y, sunX + half, y, refl)
        }
        // wave lines
        val wave = stroke(withAlpha(Color.WHITE, 40), 3 * u)
        val rnd = Random(3)
        repeat(40) {
            val x = rnd.nextFloat() * w
            val y = horizon + 60 * u + rnd.nextFloat() * (h - horizon - 80 * u)
            val len = (40 + rnd.nextInt(90)) * u
            c.drawLine(x, y, x + len, y, wave)
        }
        // sailing ship silhouette
        val ship = fill(col(0xFF1A1030))
        val sx = w * 0.70f
        val sy = horizon + 6 * u
        val s = u * 1.1f
        val hull = Path().apply {
            moveTo(sx - 120 * s, sy - 30 * s)
            lineTo(sx + 130 * s, sy - 30 * s)
            lineTo(sx + 95 * s, sy + 10 * s)
            lineTo(sx - 95 * s, sy + 10 * s)
            close()
        }
        c.drawPath(hull, ship)
        val mast = stroke(col(0xFF1A1030), 6 * s)
        c.drawLine(sx - 30 * s, sy - 30 * s, sx - 30 * s, sy - 260 * s, mast)
        c.drawLine(sx + 50 * s, sy - 30 * s, sx + 50 * s, sy - 200 * s, mast)
        val sail = Path().apply {
            moveTo(sx - 95 * s, sy - 240 * s)
            quadTo(sx - 30 * s, sy - 215 * s, sx + 35 * s, sy - 240 * s)
            lineTo(sx + 30 * s, sy - 70 * s)
            quadTo(sx - 30 * s, sy - 50 * s, sx - 90 * s, sy - 70 * s)
            close()
        }
        c.drawPath(sail, ship)
        val sail2 = Path().apply {
            moveTo(sx + 55 * s, sy - 195 * s)
            lineTo(sx + 125 * s, sy - 60 * s)
            lineTo(sx + 55 * s, sy - 60 * s)
            close()
        }
        c.drawPath(sail2, ship)
        // flag (plain pennant)
        val flag = Path().apply {
            moveTo(sx - 30 * s, sy - 260 * s)
            lineTo(sx + 20 * s, sy - 250 * s)
            lineTo(sx - 30 * s, sy - 238 * s)
            close()
        }
        c.drawPath(flag, fill(col(0xFFB8322A)))
        // birds
        val bird = stroke(col(0xFF2B1B4F), 5 * u)
        listOf(Triple(0.22f, 0.20f, 1f), Triple(0.30f, 0.17f, 0.8f), Triple(0.26f, 0.25f, 0.7f)).forEach { (bx, by, sc) ->
            val x = bx * w; val y = by * h; val b = 28 * u * sc
            val p = Path().apply {
                moveTo(x - b, y - b * 0.4f); quadTo(x - b * 0.5f, y - b * 0.7f, x, y)
                quadTo(x + b * 0.5f, y - b * 0.7f, x + b, y - b * 0.4f)
            }
            c.drawPath(p, bird)
        }
    }

    // ---------- 2. Shinobi Night ----------
    private fun shinobiNight(c: Canvas, w: Float, h: Float) {
        val u = w / 1080f
        vGradient(c, w, 0f, h, intArrayOf(col(0xFF070A1C), col(0xFF141B3D), col(0xFF2E2350)), floatArrayOf(0f, 0.55f, 1f))
        stars(c, w, 0f, h * 0.6f, 160, 11, u)
        // moon
        val mx = w * 0.66f; val my = h * 0.24f; val mr = 230 * u
        glow(c, mx, my, mr * 2.4f, withAlpha(col(0xFFF4E9D0), 90))
        c.drawCircle(mx, my, mr, fill(col(0xFFF4E9D0)))
        val crater = fill(withAlpha(col(0xFFD8CBB0), 120))
        c.drawCircle(mx - 70 * u, my - 40 * u, 38 * u, crater)
        c.drawCircle(mx + 60 * u, my + 50 * u, 52 * u, crater)
        c.drawCircle(mx + 20 * u, my - 110 * u, 22 * u, crater)
        // cloud streaks across the moon
        val streak = fill(withAlpha(col(0xFF141B3D), 220))
        c.drawRoundRect(RectF(mx - 380 * u, my + 60 * u, mx + 120 * u, my + 88 * u), 14 * u, 14 * u, streak)
        c.drawRoundRect(RectF(mx - 100 * u, my + 120 * u, mx + 360 * u, my + 140 * u), 10 * u, 10 * u, streak)
        // far rooftops
        drawRooftops(c, w, h * 0.74f, u, col(0xFF1A1F3F), 1.0f, 5)
        // near rooftops with lanterns
        drawRooftops(c, w, h * 0.84f, u, col(0xFF090B18), 1.35f, 9)
        val lanternGlow = col(0xFFE03A3A)
        listOf(0.18f to 0.835f, 0.52f to 0.845f, 0.86f to 0.83f).forEach { (lx, ly) ->
            glow(c, lx * w, ly * h, 60 * u, withAlpha(lanternGlow, 170))
            c.drawRoundRect(RectF(lx * w - 12 * u, ly * h - 18 * u, lx * w + 12 * u, ly * h + 18 * u), 10 * u, 10 * u, fill(col(0xFFFF5A4A)))
        }
        // bamboo on the left
        val stalk = fill(col(0xFF0B1514))
        val node = fill(col(0xFF16302A))
        listOf(40f, 110f, 190f).forEachIndexed { i, x0 ->
            val x = x0 * u
            val top = h * (0.30f + i * 0.06f)
            c.drawRoundRect(RectF(x, top, x + 30 * u, h), 14 * u, 14 * u, stalk)
            var y = top + 120 * u
            while (y < h) {
                c.drawRect(x - 4 * u, y, x + 34 * u, y + 8 * u, node)
                y += 170 * u
            }
            for (k in 0 until 4) {
                val ly = top + (60 + k * 160) * u
                drawLeaf(c, x + 30 * u, ly, 140 * u, -25f + k * 8f, stalk)
                drawLeaf(c, x, ly + 60 * u, 120 * u, 200f - k * 6f, stalk)
            }
        }
        // drifting crimson leaves
        val rnd = Random(5)
        val leaf = fill(withAlpha(col(0xFFE03A3A), 210))
        repeat(14) {
            drawLeaf(c, rnd.nextFloat() * w, h * (0.35f + rnd.nextFloat() * 0.45f), (24 + rnd.nextInt(20)) * u, rnd.nextFloat() * 360f, leaf)
        }
    }

    private fun drawRooftops(c: Canvas, w: Float, baseY: Float, u: Float, color: Int, scale: Float, seed: Int) {
        val p = fill(color)
        val rnd = Random(seed)
        var x = -60f * u
        while (x < w + 60 * u) {
            val bw = (220 + rnd.nextInt(160)) * u * scale
            val roofH = (70 + rnd.nextInt(50)) * u * scale
            val wallTop = baseY - rnd.nextInt(90) * u * scale
            // curved roof with upturned eaves
            val roof = Path().apply {
                moveTo(x - 30 * u * scale, wallTop - 10 * u * scale)
                quadTo(x + bw * 0.15f, wallTop - roofH * 0.25f, x + bw * 0.3f, wallTop - roofH)
                lineTo(x + bw * 0.7f, wallTop - roofH)
                quadTo(x + bw * 0.85f, wallTop - roofH * 0.25f, x + bw + 30 * u * scale, wallTop - 10 * u * scale)
                lineTo(x + bw, wallTop + 6 * u)
                lineTo(x, wallTop + 6 * u)
                close()
            }
            c.drawPath(roof, p)
            c.drawRect(x + 14 * u, wallTop, x + bw - 14 * u, w * 10, p)
            x += bw + (10 + rnd.nextInt(30)) * u
        }
    }

    private fun drawLeaf(c: Canvas, x: Float, y: Float, len: Float, angle: Float, paint: Paint) {
        c.save()
        c.rotate(angle, x, y)
        val p = Path().apply {
            moveTo(x, y)
            quadTo(x + len * 0.5f, y - len * 0.18f, x + len, y)
            quadTo(x + len * 0.5f, y + len * 0.18f, x, y)
            close()
        }
        c.drawPath(p, paint)
        c.restore()
    }

    // ---------- 3. Dark Minimal ----------
    private fun darkMinimal(c: Canvas, w: Float, h: Float) {
        val u = w / 1080f
        c.drawColor(col(0xFF0D0D0D))
        val line = stroke(withAlpha(Color.WHITE, 10), 2 * u)
        var d = -h
        while (d < w + h) {
            c.drawLine(d, 0f, d + h, h, line)
            d += 56 * u
        }
        c.drawCircle(w * 0.78f, h * 0.30f, w * 0.42f, stroke(withAlpha(Color.WHITE, 26), 2.5f * u))
        c.drawCircle(w * 0.78f, h * 0.30f, w * 0.30f, stroke(withAlpha(Color.WHITE, 14), 2f * u))
        c.drawCircle(w * 0.78f + w * 0.42f * cos(PI.toFloat() * 0.8f), h * 0.30f + w * 0.42f * sin(PI.toFloat() * 0.8f), 7 * u, fill(withAlpha(Color.WHITE, 180)))
    }

    // ---------- 4. Pure Minimal ----------
    private fun pureMinimal(c: Canvas, w: Float, h: Float) {
        val u = w / 1080f
        c.drawColor(col(0xFFF5F5F2))
        c.drawCircle(w * 0.85f, h * 0.18f, w * 0.38f, fill(col(0xFFEAE8E3)))
        c.drawCircle(w * 0.05f, h * 0.78f, w * 0.30f, fill(col(0xFFEDEBE6)))
        val arc = stroke(withAlpha(col(0xFF111111), 40), 3 * u)
        c.drawArc(RectF(w * 0.15f, h * 0.42f, w * 1.15f, h * 0.42f + w), 190f, 70f, false, arc)
        c.drawCircle(w * 0.22f, h * 0.30f, 10 * u, fill(col(0xFF111111)))
    }

    // ---------- 5. Ocean Breeze ----------
    private fun oceanBreeze(c: Canvas, w: Float, h: Float) {
        val u = w / 1080f
        vGradient(c, w, 0f, h, intArrayOf(col(0xFFC9F1F5), col(0xFF7FD3E3), col(0xFF3BA7C9), col(0xFF0B5E86)), floatArrayOf(0f, 0.35f, 0.6f, 1f))
        glow(c, w * 0.8f, h * 0.12f, 300 * u, withAlpha(Color.WHITE, 160))
        val layers = listOf(
            Triple(0.52f, col(0x5539A9C9), 0f),
            Triple(0.60f, col(0x772C93B8), 1.3f),
            Triple(0.68f, col(0x991E7FA6), 2.4f),
            Triple(0.77f, col(0xBB136D94), 3.1f),
            Triple(0.87f, col(0xFF0B5E86), 4.0f),
        )
        layers.forEachIndexed { i, (yFrac, color, phase) ->
            val baseY = h * yFrac
            val amp = (26 + i * 8) * u
            val path = Path().apply {
                moveTo(0f, h)
                lineTo(0f, baseY)
                var x = 0f
                while (x <= w + 10) {
                    lineTo(x, baseY + amp * sin(x / (180 * u) + phase))
                    x += 8 * u
                }
                lineTo(w, h)
                close()
            }
            c.drawPath(path, fill(color))
            val foam = stroke(withAlpha(Color.WHITE, 70), 3 * u)
            val crest = Path().apply {
                moveTo(0f, baseY + amp * sin(phase))
                var x = 0f
                while (x <= w + 10) {
                    lineTo(x, baseY + amp * sin(x / (180 * u) + phase))
                    x += 8 * u
                }
            }
            c.drawPath(crest, foam)
        }
    }

    // ---------- 6. Sakura ----------
    private fun sakura(c: Canvas, w: Float, h: Float) {
        val u = w / 1080f
        vGradient(c, w, 0f, h, intArrayOf(col(0xFFFFF1F5), col(0xFFFFDCE6), col(0xFFF9BFD1)))
        val bark = col(0xFF5A3A3A)
        val branch = Path().apply {
            moveTo(-20 * u, h * 0.10f)
            cubicTo(w * 0.25f, h * 0.12f, w * 0.40f, h * 0.20f, w * 0.75f, h * 0.17f)
        }
        c.drawPath(branch, stroke(bark, 26 * u))
        val twig = stroke(bark, 12 * u)
        c.drawPath(Path().apply { moveTo(w * 0.30f, h * 0.145f); quadTo(w * 0.38f, h * 0.24f, w * 0.48f, h * 0.27f) }, twig)
        c.drawPath(Path().apply { moveTo(w * 0.55f, h * 0.18f); quadTo(w * 0.65f, h * 0.10f, w * 0.80f, h * 0.08f) }, twig)
        c.drawPath(Path().apply { moveTo(w * 0.12f, h * 0.115f); quadTo(w * 0.16f, h * 0.20f, w * 0.22f, h * 0.23f) }, twig)
        val blossoms = listOf(
            0.08f to 0.10f, 0.18f to 0.12f, 0.22f to 0.225f, 0.28f to 0.14f, 0.40f to 0.25f, 0.48f to 0.27f,
            0.45f to 0.18f, 0.58f to 0.17f, 0.66f to 0.11f, 0.73f to 0.17f, 0.80f to 0.08f, 0.36f to 0.19f, 0.15f to 0.19f,
        )
        val rnd = Random(9)
        blossoms.forEach { (bx, by) -> drawBlossom(c, bx * w, by * h, (34 + rnd.nextInt(18)) * u, rnd.nextFloat() * 72f) }
        // falling petals
        val petal = fill(withAlpha(col(0xFFFF9EB8), 200))
        repeat(40) {
            val x = rnd.nextFloat() * w
            val y = h * 0.25f + rnd.nextFloat() * h * 0.75f
            c.save()
            c.rotate(rnd.nextFloat() * 360f, x, y)
            val s = (10 + rnd.nextInt(10)) * u
            c.drawOval(RectF(x - s, y - s * 0.55f, x + s, y + s * 0.55f), petal)
            c.restore()
        }
    }

    private fun drawBlossom(c: Canvas, x: Float, y: Float, r: Float, rot: Float) {
        val petal = fill(col(0xFFFFC2D3))
        val petalEdge = fill(col(0xFFFFE3EC))
        for (i in 0 until 5) {
            val a = Math.toRadians((rot + i * 72f).toDouble())
            val px = x + (r * 0.55f * cos(a)).toFloat()
            val py = y + (r * 0.55f * sin(a)).toFloat()
            c.drawCircle(px, py, r * 0.52f, petal)
            c.drawCircle(px, py, r * 0.30f, petalEdge)
        }
        c.drawCircle(x, y, r * 0.22f, fill(col(0xFFE86A8E)))
        val dot = fill(col(0xFFB83B62))
        for (i in 0 until 5) {
            val a = Math.toRadians((rot + 36 + i * 72f).toDouble())
            c.drawCircle(x + (r * 0.3f * cos(a)).toFloat(), y + (r * 0.3f * sin(a)).toFloat(), r * 0.06f, dot)
        }
    }

    // ---------- 7. Forest Calm ----------
    private fun forestCalm(c: Canvas, w: Float, h: Float) {
        val u = w / 1080f
        vGradient(c, w, 0f, h, intArrayOf(col(0xFFE8F0E9), col(0xFFC9DCCD), col(0xFFA9C4B0)))
        glow(c, w * 0.3f, h * 0.2f, 260 * u, withAlpha(Color.WHITE, 200))
        mountainRange(c, w, h, h * 0.46f, 140 * u, col(0xFF9DB8A4), 21)
        mist(c, w, h * 0.50f, 160 * u)
        mountainRange(c, w, h, h * 0.56f, 170 * u, col(0xFF739783), 22)
        mist(c, w, h * 0.62f, 140 * u)
        mountainRange(c, w, h, h * 0.68f, 120 * u, col(0xFF4D705C), 23)
        // pine forest
        val pine = fill(col(0xFF1F3B2D))
        val rnd = Random(4)
        var x = -40 * u
        while (x < w + 40 * u) {
            val th = (260 + rnd.nextInt(220)) * u
            drawPine(c, x, h * 0.86f + rnd.nextInt(60) * u, th, pine)
            x += (60 + rnd.nextInt(50)) * u
        }
        c.drawRect(0f, h * 0.90f, w, h, fill(col(0xFF163024)))
    }

    private fun mountainRange(c: Canvas, w: Float, h: Float, baseY: Float, amp: Float, color: Int, seed: Int) {
        val rnd = Random(seed)
        val p = Path().apply {
            moveTo(0f, h)
            lineTo(0f, baseY)
            var x = 0f
            while (x < w) {
                x += w / 9f * (0.6f + rnd.nextFloat() * 0.8f)
                lineTo(x - w / 22f, baseY - amp * (0.4f + rnd.nextFloat() * 0.6f))
                lineTo(x, baseY - amp * rnd.nextFloat() * 0.3f)
            }
            lineTo(w, h)
            close()
        }
        c.drawPath(p, fill(color))
    }

    private fun mist(c: Canvas, w: Float, y: Float, thickness: Float) {
        vGradient(
            c, w, y - thickness, y + thickness,
            intArrayOf(withAlpha(Color.WHITE, 0), withAlpha(Color.WHITE, 120), withAlpha(Color.WHITE, 0)),
        )
    }

    private fun drawPine(c: Canvas, x: Float, baseY: Float, height: Float, paint: Paint) {
        val tiers = 4
        val width = height * 0.42f
        for (i in 0 until tiers) {
            val top = baseY - height + i * height * 0.2f
            val bottom = top + height * 0.38f
            val half = width * (0.45f + i * 0.18f) / 2f
            val p = Path().apply { moveTo(x, top); lineTo(x + half, bottom); lineTo(x - half, bottom); close() }
            c.drawPath(p, paint)
        }
        c.drawRect(x - height * 0.02f, baseY - height * 0.1f, x + height * 0.02f, baseY + height * 0.1f, paint)
    }

    // ---------- 8. AMOLED Gold ----------
    private fun amoledGold(c: Canvas, w: Float, h: Float) {
        val u = w / 1080f
        c.drawColor(Color.BLACK)
        val gold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3 * u
            shader = LinearGradient(0f, h * 0.5f, w, h, col(0xFFF7E7A1), col(0xFFB8860B), Shader.TileMode.CLAMP)
        }
        val cx = w / 2f
        val cy = h * 1.02f
        for (i in 1..9) {
            val r = i * 120 * u
            gold.alpha = 230 - i * 18
            c.drawArc(RectF(cx - r, cy - r, cx + r, cy + r), 180f, 180f, false, gold)
        }
        gold.alpha = 120
        for (i in 0..12) {
            val a = Math.toRadians((180 + i * 15).toDouble())
            val r = 1200 * u
            c.drawLine(cx, cy, cx + (r * cos(a)).toFloat(), cy + (r * sin(a)).toFloat(), gold)
        }
        // diamond at the top
        val dy = h * 0.2f
        val dia = Path().apply {
            moveTo(cx, dy - 60 * u); lineTo(cx + 40 * u, dy); lineTo(cx, dy + 60 * u); lineTo(cx - 40 * u, dy); close()
        }
        gold.alpha = 255
        c.drawPath(dia, gold)
        c.drawLine(cx - 220 * u, dy, cx - 70 * u, dy, gold)
        c.drawLine(cx + 70 * u, dy, cx + 220 * u, dy, gold)
        // gold dust
        val rnd = Random(8)
        val dust = fill(col(0xFFD4AF37))
        repeat(120) {
            dust.alpha = 40 + rnd.nextInt(150)
            c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * h * 0.9f, (1 + rnd.nextFloat() * 2.5f) * u, dust)
        }
    }

    // ---------- 9. Cosmic Space ----------
    private fun cosmicSpace(c: Canvas, w: Float, h: Float) {
        val u = w / 1080f
        vGradient(c, w, 0f, h, intArrayOf(col(0xFF050816), col(0xFF0D1440), col(0xFF1B1150)))
        glow(c, w * 0.75f, h * 0.25f, 520 * u, withAlpha(col(0xFF7B2FF7), 110))
        glow(c, w * 0.30f, h * 0.38f, 420 * u, withAlpha(col(0xFFE03FD8), 80))
        glow(c, w * 0.60f, h * 0.50f, 360 * u, withAlpha(col(0xFF22D3EE), 60))
        stars(c, w, 0f, h, 420, 42, u)
        // bright stars with glints
        val rnd = Random(77)
        val glint = stroke(withAlpha(Color.WHITE, 200), 2 * u)
        repeat(10) {
            val x = rnd.nextFloat() * w; val y = rnd.nextFloat() * h * 0.6f; val s = (14 + rnd.nextInt(14)) * u
            glow(c, x, y, s * 2, withAlpha(Color.WHITE, 120))
            c.drawLine(x - s, y, x + s, y, glint); c.drawLine(x, y - s, x, y + s, glint)
        }
        // ringed planet
        val px = w * 0.32f; val py = h * 0.74f; val pr = 230 * u
        val ringRect = RectF(px - pr * 1.9f, py - pr * 0.45f, px + pr * 1.9f, py + pr * 0.45f)
        val ring = stroke(withAlpha(col(0xFFA5B4FC), 170), 14 * u)
        c.save(); c.rotate(-18f, px, py)
        c.drawArc(ringRect, 180f, 180f, false, ring)
        c.restore()
        glow(c, px, py, pr * 1.6f, withAlpha(col(0xFF3B5BDB), 90))
        val planet = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(px - pr, py - pr, px + pr, py + pr, col(0xFF5C7CFA), col(0xFF12184A), Shader.TileMode.CLAMP)
        }
        c.drawCircle(px, py, pr, planet)
        val bandP = stroke(withAlpha(Color.WHITE, 28), 18 * u)
        c.save()
        c.clipPath(Path().apply { addCircle(px, py, pr, Path.Direction.CW) })
        c.drawLine(px - pr, py - pr * 0.3f, px + pr, py - pr * 0.1f, bandP)
        c.drawLine(px - pr, py + pr * 0.2f, px + pr, py + pr * 0.4f, bandP)
        c.restore()
        c.save(); c.rotate(-18f, px, py)
        c.drawArc(ringRect, 0f, 180f, false, ring)
        c.restore()
        // small moon
        c.drawCircle(w * 0.80f, h * 0.62f, 40 * u, fill(col(0xFFCBD5F5)))
        c.drawCircle(w * 0.80f + 14 * u, h * 0.62f - 8 * u, 40 * u, fill(withAlpha(col(0xFF0D1440), 170)))
    }
}
