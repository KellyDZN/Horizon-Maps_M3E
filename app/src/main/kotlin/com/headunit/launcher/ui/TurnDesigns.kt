package com.headunit.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.LaneSec
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.TurnInfo
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * Settings > HUD > Turn card design: A (ring), B (accent) and D (island), each with its own lane bar and turn list. The original card
 * stays as "Original", and is what Android Auto and the small card always use.
 */

/** Where the turn card (without the small "then" pill at its side) ends on screen: the music button sits under it. */
internal val LocalCardBottom = compositionLocalOf<((Float) -> Unit)?> { null }

internal fun turnDesign(engine: NavEngine): String = engine.prefs.s(PreferenceKeys.TURN_DESIGN, "a")

/** The darker box for the distance and the lanes, in any theme. */
private fun darkBox(c: Vw): Color = lerp(c.surface.copy(alpha = 1f), Color.Black, if (c.dark) 0.38f else 0.07f)


/** A bold rounded manoeuvre arrow for the new designs. Roundabouts and U-turns keep the detailed drawing. */
@Composable
private fun TurnGlyph(engine: NavEngine, maneuver: String, color: Color, modifier: Modifier, exit: Int = 0, rbIn: Double = -1.0, rbOut: Double = -1.0,
    rbExits: List<Double> = emptyList(), showNumber: Boolean = false) {
    val u = maneuver.uppercase()
    if (u.startsWith("ROUNDABOUT") || u.contains("U_TURN") || u.contains("UTURN")) {
        ManeuverArrow(maneuver, Geo.maneuverAngle(maneuver), modifier, color = color, roundaboutExit = exit, roundaboutClockwise = engine.roundaboutClockwise,
            exitAngle = roundaboutTurn(rbIn, rbOut), exitNumber = if (showNumber) exit else 0, sides = if (u.startsWith("ROUNDABOUT")) roundaboutArms(rbIn, rbOut, rbExits) else null)
    } else {
        val flag = u.startsWith("ARRIVE")
        val angle = Geo.maneuverAngle(maneuver)
        Canvas(modifier) { if (flag) boldFlag(color) else boldArrow(angle, color) }
    }
}

private fun DrawScope.head(s: Float, tx: Float, ty: Float, deg: Float, color: Color) {
    // a triangle with its tip at (tx, ty), pointing [deg] degrees from straight up
    val a = Math.toRadians(deg.toDouble())
    val ux = sin(a).toFloat(); val uy = -cos(a).toFloat()
    val bx = tx - ux * 8f; val by = ty - uy * 8f
    val path = Path().apply {
        moveTo(tx * s, ty * s)
        lineTo((bx - uy * 7f) * s, (by + ux * 7f) * s)
        lineTo((bx + uy * 7f) * s, (by - ux * 7f) * s)
        close()
    }
    drawPath(path, color)
    drawPath(path, color, style = Stroke(1.8f * s, join = StrokeJoin.Round))
}

private fun DrawScope.boldArrow(angle: Float, color: Color) {
    val s = size.minDimension / 24f
    val st = Stroke(4.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val path = Path()
    if (angle == 0f) {
        path.moveTo(12 * s, 20.5f * s); path.lineTo(12 * s, 10 * s)
        drawPath(path, color, style = st); head(s, 12f, 2.5f, 0f, color)
        return
    }
    val m = if (angle < 0f) -1f else 1f
    fun x(v: Float) = (12f + (v - 12f) * m) * s
    val a = abs(angle)
    if (a in 75f..105f) {
        path.moveTo(x(6.5f), 20.5f * s); path.lineTo(x(6.5f), 13.5f * s); path.quadraticTo(x(6.5f), 9f * s, x(11f), 9f * s); path.lineTo(x(14f), 9f * s)
        drawPath(path, color, style = st); head(s, 12f + 9.5f * m, 9f, 90f * m, color)
    } else {
        // slight, keep and sharp turns: a stem that bends to the turn's own angle
        val rad = Math.toRadians(a.toDouble())
        val dx = sin(rad).toFloat(); val dy = -cos(rad).toFloat()
        val bendX = if (a > 105f) 7.5f else 12f - 3.5f * dx
        val bendY = if (a > 105f) 9f else 13f
        val tipX = bendX + dx * 11f; val tipY = bendY + dy * 11f
        path.moveTo(x(bendX), 20.5f * s); path.lineTo(x(bendX), bendY * s); path.lineTo(x(tipX - dx * 6f), (tipY - dy * 6f) * s)
        drawPath(path, color, style = st)
        head(s, 12f + (tipX - 12f) * m, tipY, a * m, color)
    }
}

private fun DrawScope.boldFlag(color: Color) {
    val s = size.minDimension / 24f
    val pole = Path().apply { moveTo(6 * s, 21 * s); lineTo(6 * s, 3.5f * s) }
    drawPath(pole, color, style = Stroke(4.6f * s, cap = StrokeCap.Round))
    val f = Path().apply { moveTo(7 * s, 4 * s); lineTo(19.5f * s, 4 * s); lineTo(16 * s, 8.5f * s); lineTo(19.5f * s, 13 * s); lineTo(7 * s, 13 * s); close() }
    drawPath(f, color); drawPath(f, color, style = Stroke(1.8f * s, join = StrokeJoin.Round))
}

/** One lane: the direction to take as a bold arrow, everything else thin and grey, on one stem. */
private fun DrawScope.laneArrows(dirs: List<String>, hit: String?, on: Color, off: Color) {
    val s = size.minDimension / 24f
    val thin = Stroke(1.9f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
    for (d in dirs) {
        if (d == hit) continue
        val a = laneAngle(d)
        val path = Path()
        if (abs(a) >= 180f) {
            val m = if (a < 0) -1f else 1f
            fun x(v: Float) = (12f + (v - 12f) * m) * s
            path.moveTo(x(9f), 20f * s); path.lineTo(x(9f), 10f * s); path.cubicTo(x(9f), 4f * s, x(17f), 4f * s, x(17f), 10f * s); path.lineTo(x(17f), 14f * s)
            path.moveTo(x(13.5f), 11f * s); path.lineTo(x(17f), 14.5f * s); path.lineTo(x(20.5f), 11f * s)
        } else {
            val rad = Math.toRadians(a.toDouble())
            val dx = sin(rad).toFloat(); val dy = -cos(rad).toFloat()
            val jy = 12f
            val tx = 12f + dx * 7.5f; val ty = jy + dy * 7.5f
            path.moveTo(12f * s, 20f * s); path.lineTo(12f * s, jy * s); path.lineTo(tx * s, ty * s)
            for (side in intArrayOf(-1, 1)) {
                val w = Math.toRadians(a + side * 135.0)
                path.moveTo(tx * s, ty * s); path.lineTo((tx + sin(w).toFloat() * 4.5f) * s, (ty - cos(w).toFloat() * 4.5f) * s)
            }
        }
        drawPath(path, off, style = thin)
    }
    if (hit != null) {
        val a = laneAngle(hit)
        if (abs(a) >= 180f) {
            val m = if (a < 0) -1f else 1f
            fun x(v: Float) = (12f + (v - 12f) * m) * s
            val path = Path().apply { moveTo(x(8f), 20.5f * s); lineTo(x(8f), 9f * s); cubicTo(x(8f), 2f * s, x(17f), 2f * s, x(17f), 9f * s); lineTo(x(17f), 12f * s) }
            drawPath(path, on, style = Stroke(4.6f * s, cap = StrokeCap.Round, join = StrokeJoin.Round))
            head(s, 12f + 5f * m, 21f, 180f, on)
        } else boldArrow(a, on)
    }
}

/** The lane bar: a dark rounded box, the lanes to use bold, rounded pieces between them. */
@Composable
private fun LaneBar(sec: LaneSec, maneuver: String, box: Color, on: Color, off: Color, sep: Color, shape: Shape, modifier: Modifier) {
    FixedSides {
        val anyFollow = sec.lanes.any { it.follow != null }
        Canvas(modifier.fillMaxWidth().height(70.dp).clip(shape).background(box)) {
            val n = sec.lanes.size.coerceAtLeast(1)
            val pad = 5.dp.toPx()
            val cw = (size.width - 2 * pad) / n
            sec.lanes.forEachIndexed { i, lane ->
                if (i > 0) {
                    val seg = size.height * 0.15f; val gap = size.height * 0.075f
                    val top = (size.height - (3 * seg + 2 * gap)) / 2
                    val w = 5.dp.toPx()
                    for (j in 0..2) drawRoundRect(sep, Offset(pad + cw * i - w / 2, top + j * (seg + gap)), Size(w, seg), CornerRadius(w / 2))
                }
                val active = if (anyFollow) lane.follow != null else lane.dirs.any { laneMatches(it, maneuver) }
                val hit = if (!active) null else lane.follow ?: lane.dirs.firstOrNull { laneMatches(it, maneuver) }
                val side = minOf(size.height * (if (active) 0.64f else 0.56f), cw * 0.86f)
                // a bent arrow sits off-centre in its square: moved back so it looks centred
                val a = if (hit != null) laneAngle(hit) else 0f
                val shift = if (a > 0f && a < 180f) -side * 0.05f else if (a < 0f && a > -180f) side * 0.05f else 0f
                val left = pad + cw * i + (cw - side) / 2 + shift
                val top = (size.height - side) / 2
                inset(left, top, size.width - left - side, size.height - top - side) { laneArrows(lane.dirs.ifEmpty { listOf("STRAIGHT") }, hit, on, off) }
            }
        }
    }
}

/** The distance in its own darker pill; at lights or a stop sign, that instead. */
@Composable
private fun DistancePill(text: String, fill: Color, color: Color, size: TextUnit) {
    Box(Modifier.clip(RoundedCornerShape(50)).background(fill).padding(horizontal = 16.dp, vertical = 2.dp), contentAlignment = Alignment.Center) {
        Text(text, color = color, fontSize = size, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun Chip(text: String, fill: Color, color: Color) {
    Text(text, color = color, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(fill).padding(horizontal = 9.dp, vertical = 2.dp))
}

/** Exit number, "2nd exit" and the road sign, as small pills. */
@Composable
private fun Chips(t: TurnInfo, fill: Color, color: Color) {
    val exitNo = t.exitNo.takeIf { it.isNotBlank() }?.let { L.t("Exit {0}", it) }
    val tag = t.tag.takeIf { it.isNotBlank() && !(exitNo != null && it.startsWith("Exit")) }
    val sign = t.sign.takeIf { it.isNotBlank() && it != t.street }
    if (exitNo == null && tag == null && sign == null) return
    Row(Modifier.padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        exitNo?.let { Chip(it, fill, color) }
        tag?.let { Chip(it, fill, color) }
        sign?.let { Box(Modifier.weight(1f, fill = false)) { Chip(it, fill, color) } }
    }
}

private fun roadText(t: TurnInfo): String = if (t.ref.isNotBlank() && !t.street.contains(t.ref)) listOf(t.ref, t.street).filter { it.isNotBlank() }.joinToString(" · ") else t.street

@Composable
internal fun DesignTurnCard(engine: NavEngine, t: TurnInfo, design: String, slim: Boolean, footer: (@Composable () -> Unit)?, footerFill: Color) {
    val c = LocalVw.current
    val surface = c.surface.copy(alpha = 1f)
    val deep = darkBox(c)
    val report = LocalCardBottom.current
    val closeupHasLanes = !engine.alertsUnderTurn && !engine.minimalHud && laneCloseupUp(engine)
    val laneOn = engine.prefs.b(PreferenceKeys.LANE_STRIP, true)
    val lanes = if (laneOn && !closeupHasLanes && !slim) t.lanes?.takeIf { it.lanes.isNotEmpty() } else null
    val advice = if (lanes == null && !slim) t.laneAdvice else null
    val landmark = t.landmark
    val distance = Geo.fmtDist(t.dist, engine.imperial)
    val big = landmark.ifBlank { distance }
    val street = if (landmark.isBlank()) roadText(t) else listOf(distance, roadText(t)).filter { it.isNotBlank() }.joinToString(" · ")
    val progress = ((450.0 - t.dist) / 450.0).coerceIn(0.0, 1.0).toFloat()
    val then = if (slim) null else t.thenManeuver
    val open = Modifier.clickable { engine.itineraryOpen = true }
    val extras: @Composable () -> Unit = { if (footer != null) Column(Modifier.fillMaxWidth().padding(top = 0.dp).clip(RoundedCornerShape(22.dp)).background(footerFill)) { footer() } }
    val thenPill: @Composable () -> Unit = {
        if (then != null) Box(Modifier.fillMaxWidth().padding(top = 5.dp), contentAlignment = Alignment.CenterEnd) {
            Row(Modifier.panel(6.dp, RoundedCornerShape(50), surface).then(open).padding(start = 14.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(L.t("then"), color = c.sub, fontSize = 14.sp)
                TurnGlyph(engine, then, c.text, Modifier.size(24.dp), t.thenExit, t.thenRbIn, t.thenRbOut)
            }
        }
    }
    val reportBottom = Modifier.onGloballyPositioned { report?.invoke(it.boundsInRoot().bottom) }

    if (slim) {
        Column(reportBottom.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            val fill = if (design == "b") c.accent else surface
            val ink = if (design == "b") c.onAccent else c.text
            Row(Modifier.fillMaxWidth().panel(8.dp, RoundedCornerShape(50), fill).then(open).padding(start = 8.dp, end = 16.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(40.dp).clip(CircleShape).background(if (design == "b") c.onAccent else deep), contentAlignment = Alignment.Center) {
                    TurnGlyph(engine, t.maneuver, if (design == "b") c.accent else c.text, Modifier.size(26.dp), t.exit, t.rbIn, t.rbOut, t.rbExits)
                }
                Text(distance, color = ink, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, modifier = Modifier.padding(start = 10.dp))
                BadgedLine(if (landmark.isBlank()) roadText(t) else landmark, engine.ukRoadBadges, 16.sp, ink, Modifier.padding(start = 12.dp))
            }
            extras()
        }
        return
    }

    when (design) {
        "b" -> Column(reportBottom.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            val shape = RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp, bottomStart = 29.dp, bottomEnd = 29.dp)
            Column(Modifier.fillMaxWidth().panel(10.dp, shape, c.accent).then(open).padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 8.dp)) {
                Row(Modifier.padding(start = 4.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                        CookieFill(c.onAccent)
                        TurnGlyph(engine, t.maneuver, c.accent, Modifier.size(40.dp), t.exit, t.rbIn, t.rbOut, t.rbExits, showNumber = true)
                    }
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        DistancePill(big, c.onAccent, if (c.onAccent.luminance() < 0.4f) Color.White else c.accent, if (landmark.isBlank()) 35.sp else 24.sp)
                        BadgedLine(street, engine.ukRoadBadges, 20.sp, c.onAccent, Modifier.padding(start = 2.dp, top = 2.dp), maxLines = 2)
                        Chips(t, c.onAccent.copy(alpha = 0.16f), c.onAccent)
                        if (advice != null) Text(advice, color = c.onAccent.copy(alpha = 0.8f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (lanes != null) LaneBar(lanes, t.maneuver, c.onAccent.copy(alpha = 1f), c.accent, lerp(c.onAccent, c.accent, 0.45f), lerp(c.onAccent, c.accent, 0.25f),
                    RoundedCornerShape(topStart = 17.dp, topEnd = 17.dp, bottomStart = 22.dp, bottomEnd = 22.dp), Modifier.padding(top = 8.dp))
            }
            extras()
            thenPill()
        }
        "d" -> Column(reportBottom.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().heightIn(min = 88.dp).panel(10.dp, RoundedCornerShape(44.dp), surface).then(open).padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(70.dp).clip(CircleShape).background(c.accent), contentAlignment = Alignment.Center) {
                    TurnGlyph(engine, t.maneuver, c.onAccent, Modifier.size(42.dp), t.exit, t.rbIn, t.rbOut, t.rbExits, showNumber = true)
                }
                Column(Modifier.padding(start = 10.dp, end = 6.dp).weight(1f)) {
                    DistancePill(big, deep, c.text, if (landmark.isBlank()) 31.sp else 21.sp)
                    BadgedLine(street, engine.ukRoadBadges, 17.sp, c.sub, Modifier.padding(start = 4.dp, top = 2.dp), maxLines = 2)
                    Chips(t, deep, c.text)
                    if (advice != null) Text(advice, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (then != null) Column(Modifier.size(64.dp).clip(CircleShape).background(c.tile), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                    Text(L.t("then"), color = c.sub, fontSize = 11.sp, maxLines = 1)
                    TurnGlyph(engine, then, c.text, Modifier.size(24.dp), t.thenExit, t.thenRbIn, t.thenRbOut)
                }
            }
            if (lanes != null) LaneBar(lanes, t.maneuver, deep, c.accent, lerp(deep, c.text, 0.45f), lerp(deep, c.text, 0.25f), RoundedCornerShape(50),
                Modifier.then(open).fillMaxWidth(0.78f))
            extras()
        }
        else -> Column(reportBottom.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            val shape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp, bottomStart = 29.dp, bottomEnd = 29.dp)
            Column(Modifier.fillMaxWidth().panel(10.dp, shape, surface).then(open).padding(start = 8.dp, end = 8.dp, top = 10.dp, bottom = 8.dp)) {
                Row(Modifier.padding(start = 6.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                        val track = c.tile
                        Canvas(Modifier.size(68.dp)) {
                            val w = 7.dp.toPx()
                            drawCircle(deep)
                            drawCircle(track, size.minDimension / 2 - w / 2, style = Stroke(w))
                            if (progress > 0f) drawArc(c.accent, -90f, 360f * progress, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
                        }
                        TurnGlyph(engine, t.maneuver, c.text, Modifier.size(36.dp), t.exit, t.rbIn, t.rbOut, t.rbExits, showNumber = true)
                    }
                    Column(Modifier.padding(start = 14.dp).weight(1f)) {
                        DistancePill(big, deep, c.text, if (landmark.isBlank()) 34.sp else 23.sp)
                        BadgedLine(street, engine.ukRoadBadges, 19.sp, c.text, Modifier.padding(start = 2.dp, top = 2.dp), maxLines = 2)
                        Chips(t, deep, c.text)
                        if (advice != null) Text(advice, color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                if (lanes != null) LaneBar(lanes, t.maneuver, deep, c.accent, lerp(deep, c.text, 0.45f), lerp(deep, c.text, 0.25f),
                    RoundedCornerShape(topStart = 15.dp, topEnd = 15.dp, bottomStart = 22.dp, bottomEnd = 22.dp), Modifier.padding(top = 8.dp))
            }
            extras()
            thenPill()
        }
    }
}

/** Design B's scalloped shape behind the arrow (the path is built once per size). */
@Composable
private fun CookieFill(color: Color) {
    Box(Modifier.size(72.dp).drawBehind {
        val path = Path()
        val r = size.minDimension / 2
        for (i in 0 until 120) {
            val a = i / 120.0 * 2 * Math.PI
            val rad = r * (0.93 + 0.07 * cos(10 * a))
            val x = (center.x + rad * cos(a)).toFloat(); val y = (center.y + rad * sin(a)).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color)
    })
}

/** The turn list in the chosen design; behaves as the original one (tap a turn to see it, avoid a road, closes by itself). */
@Composable
internal fun DesignTurnList(engine: NavEngine, design: String) {
    @Suppress("UNUSED_VARIABLE") val tick = engine.turn
    val rows = engine.itinerary()
    val c = LocalVw.current
    val surface = c.surface.copy(alpha = 1f)
    val deep = darkBox(c)
    var picked by remember { mutableStateOf(-1) }
    var touched by remember { mutableStateOf(0) }
    val listState = rememberLazyListState()
    LaunchedEffect(listState.isScrollInProgress) { if (listState.isScrollInProgress) touched++ }
    LaunchedEffect(touched, listState.isScrollInProgress) { if (!listState.isScrollInProgress) { delay(5_000); engine.closeItinerary() } }
    LaunchedEffect(rows.isEmpty()) { if (rows.isEmpty()) engine.closeItinerary() }

    val e = engine.eta
    val summary = "${rows.size} " + L.t(if (rows.size == 1) "step" else "steps") + (if (e != null) " · " + Geo.fmtDist(e.dist, engine.imperial) + L.t(" · arrive ") + e.arrive else "")
    val close: @Composable (Color, Color) -> Unit = { fill, tint ->
        Box(Modifier.size(44.dp).clip(CircleShape).background(fill).clickable { engine.closeItinerary() }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, L.t("Close"), tint = tint, modifier = Modifier.size(22.dp))
        }
    }
    fun pick(row: NavEngine.ItinRow) { touched++; picked = row.index; engine.previewTurn(row) }
    fun sub(row: NavEngine.ItinRow) = listOfNotNull(row.tag.ifBlank { null }, L.t("Arrive") + " " + row.arrive).joinToString(" · ")
    val avoid: @Composable (NavEngine.ItinRow, Color) -> Unit = { row, ink ->
        if (picked == row.index && row.road.isNotBlank()) Text(L.t("Avoid {0}", row.road), color = ink, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp).clip(RoundedCornerShape(50)).background(ink.copy(alpha = 0.16f)).clickable { engine.avoidTurnRoad(row) }.padding(horizontal = 14.dp, vertical = 7.dp))
    }
    val glyph: @Composable (NavEngine.ItinRow, Color, Dp) -> Unit = { row, ink, size ->
        TurnGlyph(engine, row.maneuver, ink, Modifier.size(size), row.exit, showNumber = false)
    }

    if (design == "b") {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            val first = rows.firstOrNull()
            Row(Modifier.fillMaxWidth().panel(10.dp, RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp, bottomStart = 11.dp, bottomEnd = 11.dp), c.accent)
                .clickable { first?.let { pick(it) } }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (first != null) {
                    Box(Modifier.size(70.dp), contentAlignment = Alignment.Center) { CookieFill(c.onAccent); glyph(first, c.accent, 38.dp) }
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        DistancePill(Geo.fmtDist(first.dist, engine.imperial), c.onAccent, if (c.onAccent.luminance() < 0.4f) Color.White else c.accent, 32.sp)
                        Text(first.text, color = c.onAccent, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(summary, color = c.onAccent.copy(alpha = 0.75f), fontSize = 12.sp, maxLines = 1)
                        avoid(first, c.onAccent)
                    }
                } else Box(Modifier.weight(1f))
                close(c.onAccent.copy(alpha = 0.16f), c.onAccent)
            }
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp), state = listState, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(rows.drop(1), key = { _, r -> r.index }) { i, row ->
                    val last = i == rows.size - 2
                    val shape = RoundedCornerShape(topStart = 11.dp, topEnd = 11.dp, bottomStart = if (last) 30.dp else 11.dp, bottomEnd = if (last) 30.dp else 11.dp)
                    Row(Modifier.fillMaxWidth().clip(shape).background(if (picked == row.index) c.tile else surface).clickable { pick(row) }.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(43.dp).clip(CircleShape).background(deep), contentAlignment = Alignment.Center) { glyph(row, c.accent, 25.dp) }
                        Column(Modifier.padding(horizontal = 10.dp).weight(1f)) {
                            Text(row.text, color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(sub(row), color = c.sub, fontSize = 12.sp, maxLines = 1)
                            avoid(row, c.text)
                        }
                        DistancePill(Geo.fmtDist(row.dist, engine.imperial), deep, c.text, 16.sp)
                    }
                }
            }
        }
        return
    }

    val island = design == "d"
    Column(Modifier.fillMaxWidth().panel(12.dp, RoundedCornerShape(if (island) 38.dp else 34.dp), surface).padding(8.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(L.t("Your route"), color = c.text, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                Text(summary, color = c.sub, fontSize = 13.sp, maxLines = 1)
            }
            close(c.tile, c.text)
        }
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 420.dp), state = listState) {
            itemsIndexed(rows, key = { _, r -> r.index }) { i, row ->
                val first = i == 0
                val sel = picked == row.index
                val line = c.tile
                val last = i == rows.size - 1
                val back = if (island) Modifier.clip(RoundedCornerShape(30.dp)).background(if (sel) c.tile.copy(alpha = 0.55f) else Color.Transparent)
                    // the timeline that joins the circles
                    .drawBehind {
                        val x = 6.dp.toPx() + 30.dp.toPx(); val w = 7.dp.toPx(); val mid = size.height / 2
                        drawLine(line, Offset(x, if (first) mid else 0f), Offset(x, if (last) mid else size.height), w, StrokeCap.Round)
                    }
                else Modifier.clip(RoundedCornerShape(36.dp)).background(if (first || sel) c.tile else Color.Transparent)
                Row(Modifier.fillMaxWidth().then(back).clickable { pick(row) }.padding(horizontal = 6.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(60.dp), contentAlignment = Alignment.Center) {
                        if (island) Box(Modifier.size(if (first) 58.dp else 44.dp).clip(CircleShape).background(if (first) c.accent else c.tile), contentAlignment = Alignment.Center) {
                            glyph(row, if (first) c.onAccent else c.text, if (first) 34.dp else 25.dp)
                        } else {
                            if (first) {
                                val progress = ((450.0 - row.dist) / 450.0).coerceIn(0.0, 1.0).toFloat()
                                Canvas(Modifier.size(52.dp)) {
                                    val w = 5.dp.toPx()
                                    drawCircle(deep)
                                    if (progress > 0f) drawArc(c.accent, -90f, 360f * progress, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
                                }
                            } else Box(Modifier.size(47.dp).clip(CircleShape).background(deep))
                            glyph(row, c.text, 27.dp)
                        }
                    }
                    Column(Modifier.padding(start = 12.dp, end = 8.dp).weight(1f)) {
                        if (island) Text(row.text, color = c.text, fontSize = if (first) 18.sp else 16.sp, fontWeight = if (first) FontWeight.ExtraBold else FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            DistancePill(Geo.fmtDist(row.dist, engine.imperial), if (island && first) c.accent else deep, if (island && first) c.onAccent else c.text, if (first) 19.sp else 15.sp)
                            Text(sub(row), color = c.sub, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (!island) Text(row.text, color = c.sub, fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 4.dp))
                        avoid(row, c.text)
                    }
                }
            }
        }
    }
}
