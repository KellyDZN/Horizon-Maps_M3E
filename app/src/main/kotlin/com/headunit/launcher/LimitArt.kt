package com.headunit.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The round speed limit sign, drawn the same way everywhere: on the speedometer, in the warnings and on the map. In two tones like the
 * road signs, light above and darker below. Four looks: "u2" a red rim with a fine dark line inside it, "u3" a red rim with a white line
 * round it, each a disc ("a") or a capsule ("b").
 */
object LimitArt {
    const val DEFAULT = "u2b"
    val looks = listOf("u2a", "u2b", "u3a", "u3b")
    /** The look picked in the settings. */
    var look by mutableStateOf(DEFAULT)

    fun capsule(look: String) = look.endsWith("b")
    /** Width and height of a sign "[size] across": the capsule is wider and lower, about as large to the eye. */
    fun width(look: String, size: Float) = if (capsule(look)) size * 1.36f else size
    fun height(look: String, size: Float) = if (capsule(look)) size * 0.86f else size

    private var face: Typeface? = null
    fun face(ctx: Context): Typeface = face ?: (try { androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.gsflex_rounded_extrabold) } catch (e: Throwable) { null } ?: Typeface.DEFAULT_BOLD).also { face = it }

    private const val W1 = 0xFFFFFFFF.toInt(); private const val W2 = 0xFFD3D7E6.toInt()
    private const val R1 = 0xFFFF5252.toInt(); private const val R2 = 0xFFD63A45.toInt()

    /** The sign with its top left corner at ([x], [y]). [hot]: too fast, its face is red. */
    fun draw(c: Canvas, x: Float, y: Float, size: Float, text: String, look: String, hot: Boolean, tf: Typeface) {
        val cap = capsule(look); val w = if (cap) 136f else 100f; val h = if (cap) 86f else 100f
        val p = Paint(Paint.ANTI_ALIAS_FLAG); val r = RectF()
        c.save(); c.translate(x, y); c.scale(size / 100f, size / 100f)
        fun shape(i: Float, col: Int) { p.color = col; r.set(i, i, w - i, h - i); c.drawRoundRect(r, h / 2 - i, h / 2 - i, p) }
        fun two(i: Float, a: Int, b: Int) { shape(i, a); c.save(); c.clipRect(0f, h / 2, w, h); shape(i, b); c.restore() }
        val f1 = if (hot) 0xFFFF7070.toInt() else W1; val f2 = if (hot) R1 else W2
        if (look.startsWith("u3")) { two(1f, W1, W2); two(6.5f, R1, R2); two(17f, f1, f2) }
        else { two(1f, R1, R2); shape(11.5f, 0xFF0A0B0B.toInt()); two(16f, f1, f2) }
        p.color = if (hot) 0xFFFFFFFF.toInt() else 0xFF14181C.toInt()
        p.typeface = tf; p.textAlign = Paint.Align.CENTER
        p.textSize = if (cap) (if (text.length < 3) 48f else 41f) else (if (text.length < 3) 42f else 32f)
        // (a lorry's limit may be as long as "12.5t")
        val room = if (cap) 92f else 60f; val wide = p.measureText(text)
        if (wide > room) p.textSize *= room / wide
        val b = android.graphics.Rect(); p.getTextBounds("0", 0, 1, b)
        c.drawText(text, w / 2, h / 2 - (b.top + b.bottom) / 2f, p)
        c.restore()
    }

    /** The sign as a picture for the map, [size] pixels across, with a soft shadow. */
    fun bitmap(size: Float, text: String, look: String, hot: Boolean, tf: Typeface): Bitmap {
        val m = size * 0.05f; val w = width(look, size); val h = height(look, size)
        val b = Bitmap.createBitmap((w + 2 * m).toInt(), (h + 2 * m).toInt(), Bitmap.Config.ARGB_8888); val c = Canvas(b)
        c.drawRoundRect(RectF(m, m * 1.7f, m + w, m * 1.7f + h), h / 2, h / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66000000 })
        draw(c, m, m, size, text, look, hot, tf)
        return b
    }
}

/** The colours of the routes to choose from: the one picked always in the route's own colour, the others in two quiet ones. */
object RouteHues {
    fun of(own: Int, n: Int, active: Int): List<Int> {
        val hsv = FloatArray(3).also { android.graphics.Color.colorToHSV(own, it) }
        // (a route that is nearly white itself: darker ones beside it)
        val calm = if (hsv[1] < 0.15f) listOf(0xFF8FA1AA.toInt(), 0xFF56676F.toInt()) else listOf(0xFFDFE8EC.toInt(), 0xFF7F97A1.toInt())
        var k = 0
        return (0 until maxOf(n, 1)).map { if (it == active) own else calm[k++ % calm.size] }
    }
}
