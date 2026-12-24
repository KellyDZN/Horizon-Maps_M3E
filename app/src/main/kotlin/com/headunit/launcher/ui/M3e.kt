package com.headunit.launcher.ui

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.Shape
import kotlin.math.cos
import kotlin.math.sin

/** The soft twelve-lobed "cookie" of Material 3 Expressive, for the round dials in M3E Extended. */
internal val CookieShape: Shape = GenericShape { size, _ ->
    val cx = size.width / 2f; val cy = size.height / 2f
    val r = minOf(cx, cy)
    val steps = 144
    for (i in 0..steps) {
        val a = 2.0 * Math.PI * i / steps
        val d = r * (0.975 + 0.025 * cos(12 * a))
        val x = cx + (d * cos(a)).toFloat(); val y = cy + (d * sin(a)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

internal fun dialShape(c: Vw): Shape = if (c.m3e) CookieShape else CircleShape
