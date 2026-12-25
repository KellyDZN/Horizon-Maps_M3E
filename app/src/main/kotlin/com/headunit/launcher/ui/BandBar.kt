package com.headunit.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.WazeLink

/**
 * The slim bottom bar as a route band: every warning still ahead takes its own piece of the band, with its symbol (a "W" on the
 * ones from Waze), and traffic colours the road between them. Below it (or above, [swapped]) the time left, arrival and distance.
 */
@Composable
internal fun BandTrip(engine: NavEngine, swapped: Boolean, time: String, timeColor: Color, arrive: String, dist: String) {
    Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        if (swapped) BandStats(engine, time, timeColor, arrive, dist)
        if (engine.showRouteBar) RouteBand(engine)
        if (!swapped) BandStats(engine, time, timeColor, arrive, dist)
    }
}

@Composable
private fun BandStats(engine: NavEngine, time: String, timeColor: Color, arrive: String, dist: String) {
    val c = LocalVw.current
    val big = 22.dp
    val small = 8.dp
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        Stat(Icons.Rounded.Schedule, time, Modifier.weight(1.1f), RoundedCornerShape(big, small, small, big), timeColor,
            timeColor.copy(alpha = 0.18f).compositeOver(c.surface), timeColor)
        Stat(Icons.Rounded.Flag, arrive, Modifier.weight(1f), RoundedCornerShape(small), c.text, c.tile, c.accent)
        Stat(Icons.Rounded.Route, dist, Modifier.weight(1f), RoundedCornerShape(small, big, big, small), c.text, c.tile, c.accent)
        Box(Modifier.padding(start = 5.dp).size(52.dp).pressClick { engine.endRoute() }.clip(CircleShape).background(Bad), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, L.t("End"), tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun Stat(icon: ImageVector, value: String, modifier: Modifier, shape: RoundedCornerShape, ink: Color, fill: Color, iconTint: Color) {
    Row(modifier.height(52.dp).clip(shape).background(fill).padding(horizontal = 4.dp), horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(18.dp))
        // (smaller the longer it is, so "1 h 25 min" still fits a narrow phone)
        val size = if (value.length > 9) 13.sp else if (value.length > 7) 15.sp else 18.sp
        Text(value, color = ink, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp),
            style = TextStyle(fontFamily = AppFont, fontSize = size, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"))
    }
}

/** Like the plain route bar's colours, but deep enough for a white symbol, and roadworks in the same orange as Waze's. */
private fun bandColour(kind: String): Color = when (kind) {
    "works" -> wazeColour(WazeLink.WORKS)
    "incident" -> wazeColour(WazeLink.HAZARD)
    "jam" -> wazeColour(WazeLink.JAM)
    "rail", "ford" -> Color(0xFF5B6B8C)
    else -> barColor(kind)
}

private class Slot(val x: Dp, val colour: Color, val icon: ImageVector, val waze: Boolean)

@Composable
private fun RouteBand(engine: NavEngine) {
    val r = engine.route ?: return
    val c = LocalVw.current
    val len = maxOf(1.0, r.len)
    val frac = (engine.barProgress / len).coerceIn(0.0, 1.0).toFloat()
    val height = 28.dp
    val slot = 30.dp
    BoxWithConstraints(Modifier.fillMaxWidth().height(height + 10.dp)) {
        val w = maxWidth
        val own = engine.barEvents
        val waze = engine.waze.onRoute
        // Waze first, so where two would sit on top of each other the camera or warning from Waze is the one shown
        val slots = remember(own, waze, w, frac, len) {
            val out = ArrayList<Slot>()
            val taken = ArrayList<Pair<String, Double>>()
            val low = (w * frac).coerceAtLeast(0.dp)
            val high = maxOf(0.dp, w - slot - 26.dp)
            for (e in waze.sortedBy { it.kind } + own) {
                val f = (e.off / len).toFloat()
                if (f <= frac || f > 1f) continue
                val kind = if (e.kind.startsWith("waze")) e.kind.removePrefix("waze").toIntOrNull() else null
                val group = when (kind) { null -> e.kind; WazeLink.CAMERA -> "camera"; WazeLink.WORKS -> "works"; WazeLink.HAZARD -> "incident"; else -> "jam" }
                // (the same thing from two sources is shown once)
                if (taken.any { it.first == group && kotlin.math.abs(it.second - e.off) < 300.0 }) continue
                val at = (w * f - slot / 2).coerceIn(0.dp, high)
                fun free(x: Dp) = out.none { kotlin.math.abs((it.x - x).value) < slot.value - 0.5f }
                // its own place, or right beside the one that's already there: on a long route two warnings can be a few pixels apart
                val x = if (free(at)) at else out.flatMap { listOf(it.x - slot, it.x + slot) }
                    .filter { it >= low && it <= high && kotlin.math.abs((it - at).value) <= slot.value * 1.5f && free(it) }
                    .minByOrNull { kotlin.math.abs((it - at).value) } ?: continue
                taken.add(group to e.off)
                out.add(if (kind != null) Slot(x, wazeColour(kind), wazeIcon(kind), true) else Slot(x, bandColour(e.kind), barIcon(e.kind), false))
            }
            out
        }
        val driven = c.accent.copy(alpha = 0.3f).compositeOver(c.surface)
        Canvas(Modifier.offset(y = 5.dp).fillMaxWidth().height(height)) {
            val path = androidx.compose.ui.graphics.Path().apply {
                addRoundRect(androidx.compose.ui.geometry.RoundRect(0f, 0f, size.width, size.height, CornerRadius(size.height / 2f)))
            }
            clipPath(path) {
                drawRect(c.accent)
                for (i in r.sev.indices) {
                    if (r.sev[i] <= 0 || i + 1 >= r.cum.size) continue
                    val a = (r.cum[i] / len * size.width).toFloat()
                    val b = (r.cum[i + 1] / len * size.width).toFloat()
                    drawRect(if (r.sev[i] == 1) Warn else Bad, Offset(a, 0f), Size(maxOf(b - a, 2f), size.height))
                }
                drawRect(driven, Offset.Zero, Size(size.width * frac, size.height))
            }
        }
        for (s in slots) {
            Box(Modifier.offset(x = s.x, y = 5.dp).size(slot, height).clip(RoundedCornerShape(8.dp)).background(s.colour)
                .border(2.dp, c.surface, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
                Icon(s.icon, null, tint = Color.White, modifier = Modifier.size(17.dp))
            }
        }
        for (s in slots) if (s.waze) {
            Box(Modifier.offset(x = s.x + slot - 9.dp, y = 0.dp).size(13.dp).background(Color.White, CircleShape).padding(1.5.dp)
                .background(Color(0xFF33CCFF), CircleShape), contentAlignment = Alignment.Center) {
                Text("W", color = Color(0xFF06364A), maxLines = 1,
                    style = TextStyle(fontSize = 7.sp, fontWeight = FontWeight.Black, lineHeight = 8.sp,
                        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)))
            }
        }
        Icon(Icons.Rounded.Flag, null, tint = Color(0xFF0C1C38), modifier = Modifier.offset(x = w - 24.dp, y = 5.dp + (height - 18.dp) / 2).size(18.dp))
        Box(Modifier.offset(x = (w * frac - 4.dp).coerceIn(0.dp, maxOf(0.dp, w - 8.dp))).size(8.dp, height + 10.dp)
            .background(c.surface, CircleShape).padding(1.dp).background(Color.White, CircleShape))
    }
}
