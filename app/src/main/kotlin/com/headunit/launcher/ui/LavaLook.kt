package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import com.headunit.launcher.LavaTone

/*
 * The Lava theme: what is filled with its accent colour (large buttons, the rings, the bar of the trip) shows the whole run of colours,
 * from violet over pink and orange to light yellow. Small signs and words keep the accent. It goes by the colour itself, so the
 * pictures in the settings show it too.
 */

internal val LavaAccent = Color(LavaTone.ACCENT)
// (eight colours at most: with more, the graphics chip needs a picture of the run for each thing drawn, and a line drawn with one brought
// the test phone down)
private fun some(from: Int) = Array(8) { i -> val at = Math.round(from + (LavaTone.stops.size - 1 - from) * i / 7f); (at - from) / (LavaTone.stops.size - 1f - from) to Color(LavaTone.stops[at]) }
private val whole = some(0)
// (from pink on: dark writing can be read on all of it)
private val bright = some(9)

/** For a button filled with [c]: the run of colours, or null for any other theme. */
internal fun lavaFill(c: Color): Brush? = if (c == LavaAccent) buttons else null
private val buttons = Brush.horizontalGradient(*bright)
/** For a long bar. */
internal fun lavaBar(c: Color): Brush = if (c == LavaAccent) bar else SolidColor(c)
private val bar = Brush.horizontalGradient(*whole)
/** For a ring in a square of [s]: violet low on the left, yellow on the right. */
internal fun lavaRing(c: Color, s: Size): Brush? = if (c != LavaAccent) null else Brush.linearGradient(*whole, start = Offset(s.width * 0.06f, s.height * 0.73f), end = Offset(s.width * 0.92f, s.height * 0.31f))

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
