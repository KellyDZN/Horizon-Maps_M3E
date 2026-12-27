package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface

/** Road-number signs, the pill with the road you're on, and the pills with the towns' names, as pictures for the map. */
internal object SignArt {
    const val BLUE = 0xFF1F5FD6.toInt()
    const val YELLOW = 0xFFFFC72E.toInt()

    fun mix(a: Int, b: Int, t: Float): Int = Color.rgb((Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(), (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(), (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt())
    fun inkOn(c: Int): Int = if ((0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) > 140) mix(c, 0xFF040814.toInt(), 0.9f) else Color.WHITE

    /** The sign's colours: its upper half, its lower half, one for all of it, and the writing. [themed]: every sign in the route's colour. */
    class Cols(val hi: Int, val lo: Int, val flat: Int, val ink: Int)
    fun cols(kind: RoadSigns.Kind, themed: Boolean, accent: Int): Cols = when {
        !themed && kind == RoadSigns.Kind.MOTORWAY -> Cols(mix(BLUE, -1, 0.10f), mix(BLUE, 0xFF000000.toInt(), 0.20f), BLUE, -1)
        !themed && kind == RoadSigns.Kind.FEDERAL -> Cols(mix(YELLOW, -1, 0.10f), 0xFFF2A91B.toInt(), YELLOW, 0xFF12151F.toInt())
        else -> Cols(mix(accent, -1, 0.10f), mix(accent, 0xFF000000.toInt(), 0.20f), accent, inkOn(accent))
    }

    /** A capsule at [r] in two shades with a fine line inside its edge. [f]: the letter size it belongs to. */
    fun capsule(c: Canvas, r: RectF, col: Cols, split: Boolean, f: Float) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG); val rad = r.height() / 2
        p.color = if (split) col.hi else col.flat; c.drawRoundRect(r, rad, rad, p)
        if (split) { c.save(); c.clipRect(r.left, r.centerY(), r.right, r.bottom); p.color = col.lo; c.drawRoundRect(r, rad, rad, p); c.restore() }
        p.style = Paint.Style.STROKE; p.strokeWidth = f * 0.095f; p.color = (col.ink and 0xFFFFFF) or (0xE6 shl 24)
        val i = f * 0.15f
        c.drawRoundRect(RectF(r).apply { inset(i, i) }, rad - i, rad - i, p)
    }

    private fun letters(tf: Typeface, size: Float, col: Int) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { typeface = tf; textSize = size; color = col }
    private fun Canvas.middle(s: String, x: Float, y: Float, p: Paint) = drawText(s, x, y - (p.ascent() + p.descent()) / 2, p)

    /** The pill under your arrow. [split]: in two shades like the arrow; the line round it is the map's ground. */
    fun road(name: String, area: String, ref: String, kind: RoadSigns.Kind, split: Boolean, themed: Boolean, accent: Int, land: Int, tf: Typeface): Bitmap {
        val f = 40f; val ring = 13f; val h = if (area.isEmpty()) 84f else 120f
        val tp = letters(tf, f, 0xFF12151F.toInt()); val sp = letters(tf, 29f, 0xCC12151F.toInt()); val rp = letters(tf, f * 0.92f, -1)
        val most = 640f
        fun fit(t: String, p: Paint, w: Float) = if (p.measureText(t) > w) android.text.TextUtils.ellipsize(t, android.text.TextPaint(p), w, android.text.TextUtils.TruncateAt.END).toString() else t
        val bh = f * 1.62f; val bw = if (ref.isEmpty()) 0f else rp.measureText(ref) + bh * 0.84f; val gap = (84f - bh) / 2
        val txt = fit(name, tp, most - bw); val sub = if (area.isEmpty()) "" else fit(area, sp, most)
        val nameW = if (txt.isEmpty()) 0f else tp.measureText(txt)
        val w = if (ref.isEmpty()) maxOf(nameW, if (sub.isEmpty()) 0f else sp.measureText(sub)) + f * 1.9f else if (txt.isEmpty()) bw + gap * 2 else gap + bw + f * 0.52f + nameW + f * 0.95f
        val bmp = Bitmap.createBitmap((w + ring * 2 + 2).toInt(), (h + ring * 2 + 2).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); val r = RectF(ring + 1, ring + 1, ring + 1 + w, ring + 1 + h); val rad = if (sub.isEmpty()) h / 2 else 42f
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = land }
        c.drawRoundRect(RectF(r).apply { inset(-ring, -ring) }, rad + ring, rad + ring, p)
        p.color = -1; c.drawRoundRect(r, rad, rad, p)
        if (split) { c.save(); c.clipRect(r.left, r.centerY(), r.right, r.bottom); p.color = 0xFFC9D0E4.toInt(); c.drawRoundRect(r, rad, rad, p); c.restore() }
        if (ref.isNotEmpty()) {
            val b = RectF(r.left + gap, r.centerY() - bh / 2, r.left + gap + bw, r.centerY() + bh / 2); val col = cols(kind, themed, accent)
            capsule(c, b, col, split, f)
            rp.color = col.ink; rp.textAlign = Paint.Align.CENTER; c.middle(ref, b.centerX(), b.centerY(), rp)
            if (txt.isNotEmpty()) c.middle(txt, b.right + f * 0.52f, r.centerY(), tp)
        } else {
            tp.textAlign = Paint.Align.CENTER; sp.textAlign = Paint.Align.CENTER
            if (sub.isEmpty()) c.middle(txt, r.centerX(), r.centerY(), tp) else { c.middle(txt, r.centerX(), r.top + 41f, tp); c.middle(sub, r.centerX(), r.top + 86f, sp) }
        }
        return bmp
    }

    /** A picture that can be drawn out to the length of its writing: which columns and rows may grow, and where the writing goes. */
    class Stretch(val bmp: Bitmap, val scale: Float, val x: Pair<Float, Float>, val y: List<Pair<Float, Float>>, val inside: RectF)

    /** An empty number sign, [h] map units high. */
    fun badge(col: Cols, h: Float = 17f, k: Float = 3f): Stretch {
        val w = h * 1.6f
        val bmp = Bitmap.createBitmap((w * k).toInt(), (h * k).toInt(), Bitmap.Config.ARGB_8888)
        val r = RectF(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat())
        capsule(Canvas(bmp), r, col, true, h * k / 1.62f)
        val m = r.centerX(); val y = r.centerY()
        // (the same above and below the middle, so the two shades still meet there)
        return Stretch(bmp, k, m - 1 to m + 1, listOf(y - 4 to y - 2, y + 2 to y + 4), r)
    }

    /** An empty town pill, [h] map units high, with the map's ground round it; [dot]: a point of colour before the name. */
    fun town(h: Float, dot: Int?, fill: Int, edge: Int, land: Int, k: Float = 3f): Stretch {
        val ring = 3f; val side = h * 0.44f; val d = if (dot == null) 0f else h * 0.26f; val lead = if (dot == null) 0f else d + h * 0.22f
        val w = side * 2 + lead + 6f
        val bmp = Bitmap.createBitmap(((w + ring * 2) * k).toInt(), ((h + ring * 2) * k).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val all = RectF(0f, 0f, bmp.width.toFloat(), bmp.height.toFloat()); val r = RectF(all).apply { inset(ring * k, ring * k) }
        p.color = land; c.drawRoundRect(all, all.height() / 2, all.height() / 2, p)
        p.color = fill; c.drawRoundRect(r, r.height() / 2, r.height() / 2, p)
        if (dot != null) { p.color = dot; c.drawCircle(r.left + (side + d / 2) * k, r.centerY(), d / 2 * k, p) }
        else { p.style = Paint.Style.STROKE; p.strokeWidth = 1.4f * k; p.color = edge; c.drawRoundRect(RectF(r).apply { inset(0.7f * k, 0.7f * k) }, r.height() / 2, r.height() / 2, p) }
        val x0 = r.left + (side + lead) * k; val x1 = r.right - side * k; val m = (x0 + x1) / 2
        // (only ever drawn out sideways, and its whole height is said to be for the writing: otherwise the dot is pulled into an oval)
        return Stretch(bmp, k, m - 1 to m + 1, emptyList(), RectF(x0, 0f, x1, all.bottom))
    }
}
