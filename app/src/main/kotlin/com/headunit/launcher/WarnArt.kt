package com.headunit.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface

/**
 * The signs of warnings (a speed camera, roadworks, a hazard, a jam) and the small index on them that says who they come from, drawn
 * the same way on the map, over the speedometer and on the trip card.
 *
 * Where a warning comes from is a string of letters, the most important first: w (Waze), o (OpenStreetMap), c (other drivers of this
 * app), t (TomTom), m (Mapbox).
 */
object WarnArt {
    const val WAZE = 'w'
    const val OSM = 'o'
    const val DRIVERS = 'c'
    const val TOMTOM = 't'
    const val MAPBOX = 'm'
    private const val ORDER = "woctm"

    /** The icon of the Waze installed on this phone, once a warning has come from it. */
    @Volatile var wazeIcon: Bitmap? = null
        private set
    private var iconOf: String? = null

    fun loadWazeIcon(ctx: Context, pkg: String): Boolean {
        if (iconOf == pkg) return false
        iconOf = pkg
        return try {
            val d = ctx.packageManager.getApplicationIcon(pkg)
            val n = 96
            val b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, n, n); d.draw(Canvas(b))
            wazeIcon = b; true
        } catch (e: Exception) { false }
    }

    /** Several sources as one, each once and in order. */
    fun join(a: String, b: String): String = ORDER.filter { it in a || it in b }

    fun name(k: Char): String = when (k) { WAZE -> "Waze"; OSM -> "OpenStreetMap"; DRIVERS -> L.appName; TOMTOM -> "TomTom"; else -> "Mapbox" }

    /** A kind's bright colour, and its dark ground. */
    fun colour(kind: Int): Int = when (kind) {
        WazeLink.CAMERA -> 0xFFFF6B6B.toInt(); WazeLink.WORKS -> 0xFFFF9A3D.toInt(); WazeLink.HAZARD -> 0xFFFFC940.toInt(); else -> 0xFFB98CFF.toInt()
    }
    fun ground(kind: Int): Int = when (kind) {
        WazeLink.CAMERA -> 0xFF2A0D13.toInt(); WazeLink.WORKS -> 0xFF2B1704.toInt(); WazeLink.HAZARD -> 0xFF2A2006.toInt(); else -> 0xFF1D1230.toInt()
    }

    private val camera = Path().apply {
        moveTo(-21f, -11f); quadTo(-21f, -16f, -16f, -16f); lineTo(-9f, -16f); lineTo(-6f, -21f); quadTo(-5f, -23f, -3f, -23f); lineTo(3f, -23f)
        quadTo(5f, -23f, 6f, -21f); lineTo(9f, -16f); lineTo(16f, -16f); quadTo(21f, -16f, 21f, -11f); lineTo(21f, 11f); quadTo(21f, 16f, 16f, 16f)
        lineTo(-16f, 16f); quadTo(-21f, 16f, -21f, 11f); close()
    }

    /** The symbol of [kind], about 42 units across, round (0, 0). */
    private fun glyph(c: Canvas, kind: Int, ink: Int, hole: Int, p: Paint) {
        p.style = Paint.Style.FILL; p.color = ink
        when (kind) {
            WazeLink.CAMERA -> { c.drawPath(camera, p); p.color = hole; c.drawCircle(0f, -1f, 9.5f, p); p.color = ink; c.drawCircle(0f, -1f, 4.6f, p) }
            WazeLink.WORKS -> {
                c.drawPath(Path().apply { moveTo(-5f, -21f); lineTo(5f, -21f); lineTo(15f, 13f); lineTo(-15f, 13f); close() }, p)
                c.drawRoundRect(RectF(-21f, 12f, 21f, 19f), 3f, 3f, p); p.color = hole; c.drawRect(-9.5f, -7f, 9.5f, -1.5f, p); c.drawRect(-12f, 3f, 12f, 7.5f, p)
            }
            WazeLink.HAZARD -> {
                p.style = Paint.Style.FILL_AND_STROKE; p.strokeWidth = 6f; p.strokeJoin = Paint.Join.ROUND
                c.drawPath(Path().apply { moveTo(0f, -17f); lineTo(18f, 14f); lineTo(-18f, 14f); close() }, p)
                p.style = Paint.Style.FILL; p.color = hole; c.drawRoundRect(RectF(-2.6f, -8f, 2.6f, 4f), 2.6f, 2.6f, p); c.drawCircle(0f, 9.5f, 3f, p)
            }
            else -> for (i in 0..2) c.drawRoundRect(RectF(-19f, -17f + i * 13f, 19f, -9f + i * 13f), 4f, 4f, p)
        }
    }

    /**
     * The sign round ([cx], [cy]), [size] across. [look]: "1" a dark square with a coloured line, "3" a ring, "6" the same as 1 with
     * the speed [limit] in it (0: not known). [edge]: the colour of what it stands on, as a gap round it.
     */
    fun sign(c: Canvas, cx: Float, cy: Float, size: Float, kind: Int, look: String, limit: Int, edge: Int, redLight: Boolean = false) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val ink = colour(kind); val dark = ground(kind)
        c.save(); c.translate(cx, cy); c.scale(size / 100f, size / 100f)
        if (look == "3") {
            p.color = edge; c.drawCircle(0f, 0f, 49f, p); p.color = dark; c.drawCircle(0f, 0f, 43f, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 8f; p.color = ink; c.drawCircle(0f, 0f, 38f, p)
            glyph(c, kind, ink, dark, p)
        } else {
            p.color = edge; c.drawRoundRect(RectF(-49f, -49f, 49f, 49f), 35f, 35f, p)
            p.color = dark; c.drawRoundRect(RectF(-42f, -42f, 42f, 42f), 29f, 29f, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = 4.5f; p.color = ink; c.drawRoundRect(RectF(-41f, -41f, 41f, 41f), 28f, 28f, p)
            if (look == "6" && limit > 0) {
                c.save(); c.translate(0f, -13f); c.scale(0.74f, 0.74f); glyph(c, kind, ink, dark, p); c.restore()
                p.style = Paint.Style.FILL; p.color = ink; p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); p.textSize = if (limit >= 100) 25f else 28f
                c.drawText(limit.toString(), 0f, 29f, p)
            } else { c.save(); c.translate(0f, 2f); c.scale(1.2f, 1.2f); glyph(c, kind, ink, dark, p); c.restore() }
        }
        if (redLight) {
            // (one that also watches the lights: a small traffic light at its foot)
            p.style = Paint.Style.FILL
            p.color = edge; c.drawRoundRect(RectF(14f, 4f, 46f, 52f), 13f, 13f, p); p.color = 0xFF10141F.toInt(); c.drawRoundRect(RectF(18f, 8f, 42f, 48f), 9f, 9f, p)
            p.color = 0xFFFF5B52.toInt(); c.drawCircle(30f, 16f, 4.6f, p); p.color = 0xFFFFC940.toInt(); c.drawCircle(30f, 28f, 4.6f, p); p.color = 0xFF4FD18B.toInt(); c.drawCircle(30f, 40f, 4.6f, p)
        }
        c.restore()
    }

    /** A place on the road in the look of the warnings: a school (9), a level crossing or ford (10), an average speed check (11). */
    fun place(kind: Int, edge: Int, n: Int): Bitmap {
        val b = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888); val c = Canvas(b); val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val like = if (kind == 11) WazeLink.CAMERA else WazeLink.HAZARD; val ink = colour(like); val dark = ground(like)
        c.translate(n / 2f, n / 2f); c.scale(n / 104f, n / 104f)
        p.color = edge; c.drawRoundRect(RectF(-49f, -49f, 49f, 49f), 35f, 35f, p)
        p.color = dark; c.drawRoundRect(RectF(-42f, -42f, 42f, 42f), 29f, 29f, p)
        p.style = Paint.Style.STROKE; p.strokeWidth = 4.5f; p.color = ink; c.drawRoundRect(RectF(-41f, -41f, 41f, 41f), 28f, 28f, p)
        p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        when (kind) {
            9 -> {
                p.strokeWidth = 6.5f; c.drawPath(Path().apply { moveTo(-13f, 1f); lineTo(-13f, 12f); quadTo(0f, 21f, 13f, 12f); lineTo(13f, 1f) }, p)
                p.style = Paint.Style.FILL_AND_STROKE; p.strokeWidth = 5f; c.drawPath(Path().apply { moveTo(0f, -18f); lineTo(23f, -6f); lineTo(0f, 6f); lineTo(-23f, -6f); close() }, p)
            }
            10 -> { p.strokeWidth = 9.5f; c.drawLine(-19f, -14f, 19f, 14f, p); c.drawLine(19f, -14f, -19f, 14f, p) }
            else -> { p.strokeWidth = 8f; c.drawCircle(0f, 0f, 15f, p); c.drawLine(-17f, 18f, 17f, -18f, p) }
        }
        return b
    }

    /** Only the symbol of [kind] round ([cx], [cy]), [size] across, for a ground of its own colour. */
    fun symbol(c: Canvas, cx: Float, cy: Float, size: Float, kind: Int) {
        c.save(); c.translate(cx, cy + size * 0.02f); c.scale(size / 42f, size / 42f)
        glyph(c, kind, colour(kind), ground(kind), Paint(Paint.ANTI_ALIAS_FLAG)); c.restore()
    }

    private fun ground(k: Char) = when (k) { WAZE -> 0xFF35C8F5; OSM -> 0xFF7ED36B; DRIVERS -> 0xFFC9B6FF; TOMTOM -> 0xFFFF6B6B; else -> 0xFF6F8CFF }.toInt()
    private fun ink(k: Char) = when (k) { WAZE -> 0xFF06222D; OSM -> 0xFF0D2609; DRIVERS -> 0xFF1F1440; TOMTOM -> 0xFF3A0608; else -> 0xFF0A1240 }.toInt()

    /** One source's own sign, [s] across, its left edge at [x] and its top at [y]. */
    fun source(c: Canvas, k: Char, x: Float, y: Float, s: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val r = s / 2f; val cx = x + r; val cy = y + r
        val own = if (k == WAZE) wazeIcon else null
        if (own != null) {
            c.save(); c.clipPath(Path().apply { addCircle(cx, cy, r, Path.Direction.CW) })
            c.drawBitmap(own, null, RectF(x, y, x + s, y + s), p); c.restore(); return
        }
        p.color = ground(k); c.drawCircle(cx, cy, r, p)
        p.color = ink(k)
        c.save(); c.translate(cx, cy); c.scale(s / 24f, s / 24f)
        when (k) {
            // a folded map
            OSM -> { c.drawPath(Path().apply { moveTo(-7f, -4.8f); lineTo(-2.9f, -6.4f); lineTo(-2.9f, 4.8f); lineTo(-7f, 6.4f); close()
                moveTo(-1.8f, -6.4f); lineTo(1.8f, -4.9f); lineTo(1.8f, 6.3f); lineTo(-1.8f, 4.8f); close(); moveTo(2.9f, -4.8f); lineTo(7f, -6.4f); lineTo(7f, 4.8f); lineTo(2.9f, 6.4f); close() }, p) }
            // people
            DRIVERS -> { c.drawCircle(0f, -3.4f, 2.9f, p); c.drawCircle(-6f, -1.6f, 2f, p); c.drawCircle(6f, -1.6f, 2f, p)
                c.drawRoundRect(RectF(-4.6f, 0.8f, 4.6f, 9f), 4.4f, 4.4f, p); c.drawRoundRect(RectF(-8.8f, 1.6f, -5.4f, 6f), 1.7f, 1.7f, p); c.drawRoundRect(RectF(5.4f, 1.6f, 8.8f, 6f), 1.7f, 1.7f, p) }
            else -> { p.textAlign = Paint.Align.CENTER; p.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD); p.textSize = 15f
                c.drawText(when (k) { WAZE -> "W"; TOMTOM -> "T"; else -> "M" }, 0f, 5.4f, p) }
        }
        c.restore()
    }

    private fun step(look: String, s: Float) = if (look == "coins") s * 0.78f else s * 1.1f
    private fun inset(look: String, s: Float) = if (look == "coins") s * 0.12f else s * 0.24f

    /** How wide the index is for [n] sources with signs [s] across, and how high. */
    fun indexWidth(n: Int, s: Float, look: String): Float = if (n == 0) 0f else s + (n - 1) * step(look, s) + 2 * inset(look, s)
    fun indexHeight(s: Float, look: String): Float = s + 2 * inset(look, s)

    /** The index with its top left corner at ([x], [y]). [look]: "pill" (nearly black, a fine line round it) or "coins". */
    fun index(c: Canvas, src: String, x: Float, y: Float, s: Float, look: String, edge: Int) {
        if (src.isEmpty()) return
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val i = inset(look, s)
        if (look == "coins") {
            src.forEachIndexed { n, k ->
                val l = x + i + n * step(look, s)
                p.color = edge; c.drawCircle(l + s / 2, y + i + s / 2, s / 2 + i, p)
                source(c, k, l, y + i, s)
            }
            return
        }
        val w = indexWidth(src.length, s, look); val h = indexHeight(s, look)
        p.color = edge; c.drawRoundRect(RectF(x, y, x + w, y + h), h / 2, h / 2, p)
        val g = s * 0.09f
        p.color = 0xFF232C46.toInt(); c.drawRoundRect(RectF(x + g * 0.6f, y + g * 0.6f, x + w - g * 0.6f, y + h - g * 0.6f), h / 2, h / 2, p)
        p.color = 0xFF04060C.toInt(); c.drawRoundRect(RectF(x + g * 1.5f, y + g * 1.5f, x + w - g * 1.5f, y + h - g * 1.5f), h / 2, h / 2, p)
        src.forEachIndexed { n, k -> source(c, k, x + i + n * step(look, s), y + i, s) }
    }

    /** The sign with its index as a picture for the map, [px] pixels across the sign itself, which sits in the middle of it. */
    fun bitmap(kind: Int, look: String, limit: Int, src: String, index: String, edge: Int, px: Int, redLight: Boolean = false): Bitmap {
        val s = px * 0.4f
        val out = if (src.isEmpty()) 0f else px * 0.18f + indexWidth(src.length, s, index) - px * 0.5f
        val w = (px + 2 * maxOf(out, 0f) + px * 0.1f).toInt(); val h = (px * (if (src.isEmpty()) 1.1f else 1.75f)).toInt()
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val cx = w / 2f; val cy = h / 2f
        sign(c, cx, cy, px.toFloat(), kind, look, limit, edge, redLight)
        if (src.isNotEmpty()) index(c, src, cx + px * 0.18f, cy - px * 0.14f - indexHeight(s, index), s, index, edge)
        return b
    }
}
