package com.headunit.launcher.ui

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Matrix
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.headunit.launcher.LavaTone
import kotlin.math.atan2
import kotlin.math.hypot

/*
 * The Lava theme: what is filled with its accent colour (large buttons, the rings, the bar of the trip) shows the whole run of colours,
 * from violet over pink and orange to light yellow. Small signs and words keep the accent. It goes by the colour itself, so the
 * pictures in the settings show it too.
 */

internal val LavaAccent = Color(LavaTone.ACCENT)

/*
 * The run is worked out once into a strip of 256 colours, and laid out over whatever is filled with it. A gradient of that many colours
 * made the graphics chip build a program of its own for each kind of thing drawn, which brought the test phone down.
 */
private const val STRIP = 256
/** The colour at [t] (0..1) of the run. */
private fun lavaAt(t: Float): Int { val x = t.coerceIn(0f, 1f) * (LavaTone.stops.size - 1); val i = x.toInt().coerceAtMost(LavaTone.stops.size - 2); return lerp(Color(LavaTone.stops[i]), Color(LavaTone.stops[i + 1]), x - i).toArgb() }
private fun strip(from: Float, to: Float = 1f): Bitmap = Bitmap.createBitmap(IntArray(STRIP) { lavaAt(from + (to - from) * it / (STRIP - 1)) }, STRIP, 1, Bitmap.Config.ARGB_8888)
private val whole by lazy { strip(0f) }
// (from pink on: dark writing can be read on all of it)
private val bright by lazy { strip(0.4f) }

/** [strip] laid from [a] to [b], both as parts of the size filled. */
private class StripBrush(private val strip: Bitmap, private val a: Offset, private val b: Offset) : ShaderBrush() {
    override fun createShader(size: Size): Shader {
        val x = (b.x - a.x) * size.width; val y = (b.y - a.y) * size.height
        val m = Matrix().apply {
            setScale(hypot(x, y).coerceAtLeast(1f) / STRIP, maxOf(size.width, size.height, 1f) * 4)
            postRotate(Math.toDegrees(atan2(y, x).toDouble()).toFloat()); postTranslate(a.x * size.width, a.y * size.height)
        }
        return BitmapShader(strip, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { setLocalMatrix(m) }
    }
}

/** For a button filled with [c]: the run of colours, or null for any other theme. */
internal fun lavaFill(c: Color): Brush? = if (c == LavaAccent) buttons else null
private val buttons by lazy { StripBrush(bright, Offset(0f, 0f), Offset(1f, 0f)) }
/** For a long bar. */
internal fun lavaBar(c: Color): Brush = if (c == LavaAccent) bar else SolidColor(c)
private val bar by lazy { StripBrush(whole, Offset(0f, 0f), Offset(1f, 0f)) }
/** For a ring in a square: violet low on the left, yellow on the right. */
internal fun lavaRing(c: Color): Brush? = if (c == LavaAccent) ring else null
private val ring by lazy { StripBrush(whole, Offset(0.06f, 0.73f), Offset(0.92f, 0.31f)) }

/** The same for the speedometer, only from violet to pink: amber and red mean something there. */
internal fun lavaCool(c: Color): Brush? = if (c == LavaAccent) cool else null
private val cool by lazy { StripBrush(strip(0f, 0.42f), Offset(0.06f, 0.73f), Offset(0.92f, 0.31f)) }

/** A road along [p] in the run of colours: put together from short pieces, each in its own colour. */
internal fun DrawScope.lavaLine(p: List<Offset>, wide: Float) {
    val all = p.zipWithNext { a, b -> (b - a).getDistance() }.sum(); var gone = 0f; val last = LavaTone.stops.size - 1
    for ((a, b) in p.zipWithNext()) {
        val far = (b - a).getDistance(); val n = (far / all * last).toInt().coerceAtLeast(1)
        for (i in 0 until n) drawLine(Color(LavaTone.stops[((gone + far * (i + 0.5f) / n) / all * last).toInt().coerceIn(0, last)]), a + (b - a) * (i / n.toFloat()), a + (b - a) * ((i + 1f) / n), wide, StrokeCap.Round)
        gone += far
    }
}

/** The background in [c], or in the run of colours. */
internal fun Modifier.filled(c: Color): Modifier = lavaFill(c)?.let { background(it) } ?: background(c)
