package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import com.headunit.launcher.LavaTone

/*
 * The Lava theme: what is filled with its accent colour (large buttons, the rings, the bar of the trip) shows the whole run of colours,
 * from violet over pink and orange to light yellow. Small signs and words keep the accent. It goes by the colour itself, so the
 * pictures in the settings show it too.
 */

internal val LavaAccent = Color(LavaTone.ACCENT)
private val whole = LavaTone.stops.map { Color(it) }
// (from pink on: dark writing can be read on all of it)
private val bright = whole.drop(9)

/** For a button filled with [c]: the run of colours, or null for any other theme. */
internal fun lavaFill(c: Color): Brush? = if (c == LavaAccent) buttons else null
private val buttons = Brush.horizontalGradient(bright)
/** For a long bar. */
internal fun lavaBar(c: Color): Brush = if (c == LavaAccent) bar else SolidColor(c)
private val bar = Brush.horizontalGradient(whole)
/** For a ring in a square of [s]: violet low on the left, yellow on the right. */
internal fun lavaRing(c: Color, s: Size): Brush? = if (c != LavaAccent) null else Brush.linearGradient(whole, Offset(s.width * 0.06f, s.height * 0.73f), Offset(s.width * 0.92f, s.height * 0.31f))

/** The background in [c], or in the run of colours. */
internal fun Modifier.filled(c: Color): Modifier = lavaFill(c)?.let { background(it) } ?: background(c)
