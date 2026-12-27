package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.graphics.PathParser

/**
 * The pins of places on the map, in two designs: "shape" (each kind has its own shape, lying on the place) and "capsule" (a round sign
 * standing on its name, whose tip points at the place). In two shades like the road signs, the map's ground round them. The place is
 * always the middle of the picture.
 */
internal object PinArt {
    const val HOME = "home"; const val WORK = "work"; const val SAVED = "fav"; const val GOAL = "dest"; const val STOP = "stop"; const val CAR = "car"; const val TAP = "tap"

    fun colour(kind: String, accent: Int): Int = when (kind) {
        HOME -> accent; WORK -> 0xFFFFB547.toInt(); SAVED -> 0xFFFF9BD0.toInt(); GOAL -> 0xFF4FD18B.toInt()
        STOP -> 0xFFFF9B54.toInt(); CAR -> 0xFF6FA8FF.toInt(); else -> 0xFFF1EEF8.toInt()
    }

    // (Material's round icons, 24 units wide)
    private val signs = mapOf(
        HOME to "M10 19v-5h4v5c0 .55.45 1 1 1h3c.55 0 1-.45 1-1v-7h1.7c.46 0 .68-.57.33-.87L12.67 3.6c-.38-.34-.96-.34-1.34 0l-8.36 7.53c-.34.3-.13.87.33.87H5v7c0 .55.45 1 1 1h3c.55 0 1-.45 1-1z",
        WORK to "M20 6h-4V4c0-1.11-.89-2-2-2h-4c-1.11 0-2 .89-2 2v2H4c-1.11 0-1.99.89-1.99 2L2 19c0 1.11.89 2 2 2h16c1.11 0 2-.89 2-2V8c0-1.11-.89-2-2-2zm-6 0h-4V4h4v2z",
        SAVED to "M17 3H7c-1.1 0-2 .9-2 2v16l7-3 7 3V5c0-1.1-.9-2-2-2z",
        GOAL to "m14.4 6-.24-1.2c-.09-.46-.5-.8-.98-.8H6c-.55 0-1 .45-1 1v15c0 .55.45 1 1 1s1-.45 1-1v-6h5.6l.24 1.2c.09.47.5.8.98.8H19c.55 0 1-.45 1-1V7c0-.55-.45-1-1-1h-4.6z",
        CAR to "M18.92 6.01C18.72 5.42 18.16 5 17.5 5h-11c-.66 0-1.21.42-1.42 1.01l-1.97 5.67c-.07.21-.11.43-.11.66v7.16c0 .83.67 1.5 1.5 1.5S6 20.33 6 19.5V19h12v.5c0 .82.67 1.5 1.5 1.5.82 0 1.5-.67 1.5-1.5v-7.16c0-.22-.04-.45-.11-.66l-1.97-5.67zM6.5 16c-.83 0-1.5-.67-1.5-1.5S5.67 13 6.5 13s1.5.67 1.5 1.5S7.33 16 6.5 16zm11 0c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 1.5-1.5 1.5zM5 11l1.27-3.82c.14-.4.52-.68.95-.68h9.56c.43 0 .81.28.95.68L19 11H5z",
        TAP to "M12 2c-4.2 0-8 3.22-8 8.2 0 3.18 2.45 6.92 7.34 11.23.38.33.95.33 1.33 0C17.55 17.12 20 13.38 20 10.2 20 5.22 16.2 2 12 2zm0 10c-1.1 0-2-.9-2-2s.9-2 2-2 2 .9 2 2-.9 2-2 2z",
    )
    private val ready = HashMap<String, Path>()
    /** The sign itself, its own middle at 0,0 (they don't all fill their 24 units evenly). */
    private fun sign(kind: String): Path? = synchronized(ready) { ready[kind] ?: signs[kind]?.let { d ->
        PathParser.createPathFromPathData(d).also { p -> val b = RectF(); p.computeBounds(b, true); p.transform(Matrix().apply { setTranslate(-b.centerX(), -b.centerY()) }); ready[kind] = p }
    } }

    /** A flower with [n] petals round [r]. */
    private fun wavy(n: Int, r: Float, a: Float) = Path().apply {
        val m = n * 24
        for (i in 0 until m) {
            val t = 2 * Math.PI * i / m; val q = r + a * Math.cos(n * t)
            val x = (q * Math.sin(t)).toFloat(); val y = (-q * Math.cos(t)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    private fun box(w: Float, h: Float, r: Float) = Path().apply { addRoundRect(RectF(-w, -h, w, h), r, r, Path.Direction.CW) }
    private fun shape(kind: String): Path = when (kind) {
        HOME -> Path().apply { addRoundRect(RectF(-18f, -19.5f, 18f, 19f), floatArrayOf(18f, 18f, 18f, 18f, 5f, 5f, 5f, 5f), Path.Direction.CW) }
        WORK -> box(18f, 18f, 8f)
        SAVED -> wavy(8, 18.4f, 1.9f)
        GOAL -> wavy(10, 21.5f, 2.5f)
        STOP -> wavy(4, 17.5f, 2.6f)
        CAR -> box(21f, 17f, 14f)
        else -> wavy(3, 16.5f, 2.4f)
    }

    /**
     * [name]: written under it ("" for none); [number]: a stop's, in place of a sign. [land]: the map's ground, [k]: pixels per unit.
     */
    fun draw(design: String, kind: String, name: String, number: Int, accent: Int, land: Int, tf: Typeface, k: Float): Bitmap {
        val label = if (name.length > 24) name.take(23).trimEnd() + "…" else name
        val capsule = design == "capsule"
        val col = colour(kind, accent); val hi = SignArt.mix(col, -1, 0.10f); val lo = SignArt.mix(col, 0xFF000000.toInt(), 0.16f); val ink = SignArt.mix(col, 0xFF000000.toInt(), 0.84f)
        val r = if (kind == GOAL) 21f else 18f
        val f = if (capsule) 14f else 13.5f
        val tp = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { typeface = tf; textSize = f; color = 0xFFF6F6F8.toInt(); textAlign = Paint.Align.CENTER }
        val pw = if (label.isEmpty()) 0f else tp.measureText(label) + 21f; val ph = f * 1.75f
        // where the sign and the name's pill are, down from the place
        val signY = if (capsule && label.isNotEmpty()) -32f - r + 4f else 0f
        val pillY = if (capsule) -32f else if (kind == GOAL) 29f else 24f
        val round = if (capsule) Path().apply { addCircle(0f, 0f, r, Path.Direction.CW) } else shape(kind)
        val b = RectF(); round.computeBounds(b, true)
        val halfW = maxOf(b.width() / 2, pw / 2) + 5f
        val halfH = maxOf(Math.abs(signY) + b.height() / 2, if (label.isEmpty()) 0f else Math.abs(pillY) + (if (capsule) 0f else ph)) + 5f
        val bmp = Bitmap.createBitmap((halfW * 2 * k).toInt() + 1, (halfH * 2 * k).toInt() + 1, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp); c.scale(k, k); c.translate(bmp.width / 2f / k, bmp.height / 2f / k)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeJoin = Paint.Join.ROUND }
        fun edged(path: Path, fill: Int) {
            p.style = Paint.Style.FILL_AND_STROKE; p.strokeWidth = 6.5f; p.color = land; c.drawPath(path, p)
            p.style = Paint.Style.FILL; p.color = fill; c.drawPath(path, p)
        }
        if (label.isNotEmpty()) {
            val pill = Path().apply { addRoundRect(RectF(-pw / 2, pillY, pw / 2, pillY + ph), ph / 2, ph / 2, Path.Direction.CW) }
            // (joined before drawing: apart, one's edge would cut into the other)
            if (capsule) pill.op(Path().apply { moveTo(-7.5f, -10f); lineTo(0f, -1f); lineTo(7.5f, -10f); close() }, Path.Op.UNION)
            edged(pill, 0xFF1B1B1F.toInt())
            c.drawText(label, 0f, pillY + ph / 2 - (tp.ascent() + tp.descent()) / 2, tp)
        }
        c.translate(0f, signY)
        edged(round, hi)
        c.save(); c.clipRect(-60f, 0f, 60f, 60f); p.color = lo; c.drawPath(round, p); c.restore()
        p.color = ink
        if (number > 0) { tp.color = ink; tp.textSize = if (number > 9) 17f else 21f; c.drawText("$number", 0f, -(tp.ascent() + tp.descent()) / 2, tp) }
        else sign(kind)?.let { s -> val z = r / 18f * (if (capsule) 0.93f else 0.90f); c.save(); c.scale(z, z); c.drawPath(s, p); c.restore() }
        return bmp
    }
}
