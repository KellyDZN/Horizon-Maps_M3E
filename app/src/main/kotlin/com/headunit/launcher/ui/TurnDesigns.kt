package com.headunit.launcher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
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
import com.headunit.launcher.RoadSigns
import com.headunit.launcher.RouteLegs
import com.headunit.launcher.SignArt
import com.headunit.launcher.TurnInfo
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * Settings > HUD > Turn card design: 1 (arrow on the left), 3 (what matters most on the right), 4 (a large arrow on the right) and 5 (one
 * line), and the list of turns that opens from them. The original card stays as "Original", and is what Android Auto and the small card use.
 */

/** Where the turn card (without the small "then" pill at its side) ends on screen: the music button sits under it. */
internal val LocalCardBottom = compositionLocalOf<((Float) -> Unit)?> { null }

/** (The designs before these, a, b and d, are now 3.) */
internal fun turnDesign(engine: NavEngine): String = engine.prefs.s(PreferenceKeys.TURN_DESIGN, "3").let { if (it in listOf("1", "3", "4", "5", "stock")) it else "3" }

/** The darker box for the arrow and the lanes, in any theme. */
private fun darkBox(c: Vw): Color = lerp(c.surface.copy(alpha = 1f), Color.Black, if (c.dark) 0.6f else 0.07f)
private fun faint(c: Vw): Color = if (c.dark) lerp(c.tile, Color.White, 0.18f) else lerp(c.tile, Color.Black, 0.16f)

/** One lane: the way to take as a bold arrow with depth, everything else thin and grey, on one stem. */
private fun DrawScope.laneArrows(dirs: List<String>, hit: String?, on: Color, off: Color) {
    val s = size.minDimension / 24f
    val thin = Stroke(2.2f * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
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
    if (hit != null) depthTurn(laneAngle(hit), on)
}

/** The lanes along the bottom of the card, thin lines between them; the ones to take in colour. */
@Composable
private fun Lanes(sec: LaneSec, maneuver: String, deep: Color, on: Color, off: Color, line: Color, high: Dp, modifier: Modifier) {
    FixedSides {
        val anyFollow = sec.lanes.any { it.follow != null }
        Canvas(modifier.fillMaxWidth().height(high).clip(RoundedCornerShape(50)).background(deep)) {
            val n = sec.lanes.size.coerceAtLeast(1)
            val pad = 8.dp.toPx(); val cw = (size.width - 2 * pad) / n; val w = 3.dp.toPx()
            sec.lanes.forEachIndexed { i, lane ->
                if (i > 0) drawRoundRect(line, Offset(pad + cw * i - w / 2, size.height * 0.28f), Size(w, size.height * 0.44f), CornerRadius(w / 2))
                val active = if (anyFollow) lane.follow != null else lane.dirs.any { laneMatches(it, maneuver) }
                val hit = if (!active) null else lane.follow ?: lane.dirs.firstOrNull { laneMatches(it, maneuver) }
                val side = minOf(size.height * (if (active) 0.64f else 0.54f), cw * 0.86f)
                val left = pad + cw * i + (cw - side) / 2; val top = (size.height - side) / 2
                inset(left, top, size.width - left - side, size.height - top - side) { laneArrows(lane.dirs.ifEmpty { listOf("STRAIGHT") }, hit, on, off) }
            }
        }
    }
}

// ---- what stands on the right of card 3, or small beside the distance ----

/** The exits of a roundabout, yours large in the app's colour; three at most, and only yours when the others aren't known. */
@Composable
private fun Exits(t: TurnInfo, turn: Turn, c: Vw, small: Boolean) {
    val known = turn.arms?.let { it.size + 1 }
    val last = maxOf(known ?: t.exit, t.exit)
    val from = (t.exit - 1).coerceAtMost(last - 2).coerceAtLeast(1)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(if (small) 5.dp else 6.dp)) {
        for (k in (if (known == null) t.exit..t.exit else from..minOf(last, from + 2))) {
            val mine = k == t.exit; val s = if (mine) (if (small) 32.dp else 40.dp) else if (small) 21.dp else 25.dp
            Box(Modifier.size(s).clip(CircleShape).background(if (mine) Brush.verticalGradient(listOf(lerp(c.accent, Color.White, 0.25f), lerp(c.accent, Color.Black, 0.16f))) else Brush.verticalGradient(listOf(lerp(c.tile, c.text, 0.07f), c.tile))),
                contentAlignment = Alignment.Center) {
                Tight("$k", if (mine) (if (small) 20.sp else 24.sp) else if (small) 11.5.sp else 13.sp, if (mine) c.onAccent else c.sub, FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
private fun Tight(s: String, f: TextUnit, color: Color, weight: FontWeight = FontWeight.Bold, modifier: Modifier = Modifier) = Text(s, color = color, fontSize = f, fontWeight = weight, maxLines = 1, softWrap = false, modifier = modifier,
    style = TextStyle(platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)))

/** A motorway exit's number on its blue sign, "Exit" under it. */
@Composable
private fun ExitSign(no: String, junction: Boolean, c: Vw, small: Boolean) {
    val col = SignArt.cols(RoadSigns.Kind.MOTORWAY, false, 0)
    if (small) SignCapsule(no, col, 19.sp)
    else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SignCapsule(no, col, 23.sp)
        Tight(if (junction) L.t("Junction") else L.t("Exit"), 12.sp, c.sub)
    }
}

/** The turn is at traffic lights ([count]: the second set of them); which colour they show isn't known. */
@Composable
private fun Lights(count: Int, c: Vw, deep: Color, small: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (count > 1) Tight("$count.", if (small) 14.sp else 18.sp, c.sub, FontWeight.ExtraBold)
        Canvas(if (small) Modifier.size(42.dp, 20.dp) else Modifier.size(30.dp, 60.dp)) {
            drawRoundRect(deep, cornerRadius = CornerRadius(size.minDimension / 2))
            val r = size.minDimension * 0.25f; val long = size.maxDimension
            listOf(Color(0xFFFF5C5C), Color(0xFFFFC940), Color(0xFF43D17C)).forEachIndexed { i, k ->
                val at = long * (0.21f + 0.29f * i); val o = if (small) Offset(at, size.height / 2) else Offset(size.width / 2, at)
                drawCircle(Brush.radialGradient(listOf(lerp(k, Color.White, 0.35f), k), Offset(o.x, o.y - r * 0.4f), r * 1.3f), r, o)
            }
        }
    }
}

@Composable
private fun Then(engine: NavEngine, t: TurnInfo, c: Vw) {
    val next = t.thenManeuver ?: return
    Column(Modifier.size(62.dp).clip(CircleShape).background(c.tile), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)) {
        Tight(L.t("then"), 11.sp, c.sub)
        TurnArt(engine, remember(next, t.thenExit, t.thenRbIn, t.thenRbOut) { Turn(next, t.thenExit, t.thenRbIn, t.thenRbOut) }, if (next.uppercase().startsWith("ROUNDABOUT")) 32.dp else 25.dp, c.text, c.tile, faint(c), number = t.thenExit > 0)
    }
}

@Composable
private fun Pill(s: String, fill: Color, ink: Color) = Tight(s, 14.sp, ink, modifier = Modifier.clip(RoundedCornerShape(50)).background(fill).padding(horizontal = 13.dp, vertical = 7.dp))

/** How wide the line of [line] is at [f]. */
@Composable
private fun lineWidth(line: RoadSigns.Line, f: TextUnit): Dp {
    val m = rememberTextMeasurer(); val d = LocalDensity.current
    return remember(line.ref, line.name, f, d) {
        with(d) {
            val em = f.toDp() * 0.88f
            val sign = if (line.ref.isEmpty()) 0.dp else m.measure(line.ref, TextStyle(fontSize = f * 0.81f, fontWeight = FontWeight.Bold, fontFamily = AppFont), maxLines = 1).size.width.toDp() + em * 1.36f + 7.dp
            val name = if (line.name.isEmpty()) 0.dp else m.measure(line.name, TextStyle(fontSize = f, fontWeight = FontWeight.Medium, fontFamily = AppFont), maxLines = 1).size.width.toDp()
            sign + name + 2.dp
        }
    }
}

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
    val turn = remember(t.maneuver, t.exit, t.rbIn, t.rbOut, t.rbExits) { Turn(t.maneuver, t.exit, t.rbIn, t.rbOut, t.rbExits) }
    val line = remember(t.street, t.ref, t.sign) { RoadSigns.line(t.street, t.ref, t.sign) }
    val distance = Geo.fmtDist(t.dist, engine.imperial)
    val near = ((450.0 - t.dist) / 450.0).coerceIn(0.0, 1.0).toFloat()
    val then = if (slim) null else t.thenManeuver
    val open = Modifier.clickable { engine.itineraryOpen = true }
    val u = t.maneuver.uppercase()
    val sets = when (t.landmark) { "" -> 0; L.t("At the lights") -> 1; L.t("At the second set of lights") -> 2; else -> -1 }
    val round = turn.round && t.exit > 0
    val junction = line.ref.isNotEmpty() && !engine.ukRoadBadges && RoadSigns.kind(line.ref) == RoadSigns.Kind.MOTORWAY
    val arrive = u.startsWith("ARRIVE")
    val side = if (u == "ARRIVE_LEFT") L.t("left side") else if (u == "ARRIVE_RIGHT") L.t("right side") else null
    val field: @Composable (Dp, Boolean) -> Unit = { s, number ->
        TurnField(s, near, c.accent, c.tile, deep) { TurnArt(engine, turn, s * (if (turn.round) 0.79f else 0.5f), c.accent, deep, faint(c), number = number) }
    }
    val dist: @Composable (TextUnit) -> Unit = { Tight(distance, it, c.text, FontWeight.ExtraBold) }

    Column(Modifier.fillMaxWidth().onGloballyPositioned { report?.invoke(it.boundsInRoot().bottom) }, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        if (slim) Row(Modifier.fillMaxWidth().panel(8.dp, RoundedCornerShape(50), surface).then(open).padding(start = 6.dp, end = 18.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
            field(44.dp, true)
            Box(Modifier.padding(start = 10.dp)) { dist(23.sp) }
            Spacer(Modifier.weight(0.1f))
            RoadLine(engine, line, 15.sp, c.sub, Modifier.weight(1f, fill = false).padding(start = 8.dp))
        } else {
            val shape = RoundedCornerShape(if (lanes != null) 44.dp else 48.dp)
            Column(Modifier.fillMaxWidth().panel(10.dp, shape, surface).then(open)) {
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val wide = maxWidth
                    // (what can stand on the right, the most important first; the rest goes small beside the distance)
                    val big: (@Composable () -> Unit)?; val bigW: Dp
                    val thenRight = design == "3" && then != null && !round && t.exitNo.isBlank() && !arrive
                    when {
                        design != "3" -> { big = null; bigW = 0.dp }
                        round -> { big = { Exits(t, turn, c, false) }; bigW = if (turn.arms == null) 40.dp else 102.dp }
                        t.exitNo.isNotBlank() -> { big = { ExitSign(t.exitNo, junction, c, false) }; bigW = 74.dp }
                        side != null -> { big = { Pill(side, Color(0xFF4FD18B), Color(0xFF06210F)) }; bigW = 78.dp }
                        thenRight -> { big = { Then(engine, t, c) }; bigW = 62.dp }
                        sets > 0 -> { big = { Lights(sets, c, deep, false) }; bigW = if (sets > 1) 54.dp else 30.dp }
                        else -> { big = null; bigW = 0.dp }
                    }
                    val f = 16.5.sp
                    val need = lineWidth(line, f)
                    val room = wide - 8.dp - 74.dp - 13.dp
                    // too long for the space beside it: it moves up next to the distance and the name gets the whole width
                    val up = big != null && !thenRight && need > room - bigW - 28.dp
                    val small: @Composable () -> Unit = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (sets > 0 && (design != "3" || big != null && (up || round || t.exitNo.isNotBlank() || side != null || thenRight))) Lights(sets, c, deep, true)
                            if (sets < 0) Tight(t.landmark, 12.5.sp, c.sub)
                            if (design == "3" && up) { if (round) Exits(t, turn, c, true) else if (t.exitNo.isNotBlank()) ExitSign(t.exitNo, junction, c, true) else if (side != null) Tight(side, 13.sp, Color(0xFF4FD18B)) }
                            if (design != "3") { if (t.exitNo.isNotBlank()) ExitSign(t.exitNo, junction, c, true); if (side != null) Tight(side, 13.sp, Color(0xFF4FD18B)) }
                        }
                    }
                    val words: @Composable (TextUnit, TextUnit) -> Unit = { fd, fl ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { dist(fd); Spacer(Modifier.weight(1f)); small() }
                            if (line.ref.isNotEmpty() || line.name.isNotEmpty()) RoadLine(engine, line, fl, c.sub.let { if (c.dark) lerp(it, c.text, 0.45f) else it })
                            if (advice != null) Text(advice, color = c.sub, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    when (design) {
                        "4" -> Row(Modifier.fillMaxWidth().heightIn(min = 94.dp).padding(start = 24.dp, end = 9.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.weight(1f).padding(end = 12.dp)) { words(33.sp, 17.sp) }
                            field(80.dp, true)
                        }
                        "5" -> {
                            val one = advice == null && t.landmark.isBlank() && t.exitNo.isBlank() && side == null && need + 8.dp < wide - 7.dp - 52.dp - 12.dp - 118.dp
                            if (one) Row(Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = 6.dp, end = 20.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                field(52.dp, true)
                                Box(Modifier.padding(start = 12.dp)) { dist(27.sp) }
                                Spacer(Modifier.weight(1f))
                                RoadLine(engine, line, 16.sp, if (c.dark) lerp(c.sub, c.text, 0.45f) else c.sub, Modifier.padding(start = 10.dp))
                            } else Row(Modifier.fillMaxWidth().heightIn(min = 80.dp).padding(start = 8.dp, end = 22.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                                field(64.dp, true)
                                Box(Modifier.padding(start = 13.dp).weight(1f)) { words(26.sp, 16.sp) }
                            }
                        }
                        else -> Row(Modifier.fillMaxWidth().heightIn(min = 90.dp).padding(start = 8.dp, end = if (big != null && !up) 15.dp else 22.dp, top = 7.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            field(74.dp, design != "3" || !round)
                            Box(Modifier.padding(start = 13.dp).weight(1f)) { words(31.sp, f) }
                            if (big != null && !up) Box(Modifier.padding(start = 12.dp)) { big() }
                        }
                    }
                }
                if (lanes != null) Lanes(lanes, t.maneuver, deep, c.accent, faint(c), lerp(deep, c.text, 0.2f), if (design == "5") 44.dp else 48.dp, Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp))
            }
            // the turn after this one, where the card itself doesn't show it
            val shown = design == "3" && !round && t.exitNo.isBlank() && !arrive
            if (then != null && !shown) Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Row(Modifier.panel(6.dp, RoundedCornerShape(50), surface).then(open).padding(start = 14.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tight(L.t("then"), 14.sp, c.sub)
                    TurnArt(engine, remember(then, t.thenExit, t.thenRbIn, t.thenRbOut) { Turn(then, t.thenExit, t.thenRbIn, t.thenRbOut) }, if (then.uppercase().startsWith("ROUNDABOUT")) 32.dp else 24.dp, c.text, surface, faint(c), number = t.thenExit > 0)
                }
            }
        }
        if (footer != null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(footerFill)) { footer() }
    }
}

// ---- the list of turns, and the whole route put short ----

/** Which of the two was open last: it opens there again. */
private var showWhole by mutableStateOf(false)

/** Every turn still ahead, or the longer roads of the route; behaves as the original list (tap a turn to see it, avoid a road, closes by itself). */
@Composable
internal fun DesignTurnList(engine: NavEngine) {
    @Suppress("UNUSED_VARIABLE") val tick = engine.turn
    val rows = engine.itinerary()
    val c = LocalVw.current
    val surface = c.surface.copy(alpha = 1f)
    var picked by remember { mutableStateOf(-1) }
    var touched by remember { mutableStateOf(0) }
    val listState = rememberLazyListState(); val wholeState = rememberLazyListState()
    val moving = listState.isScrollInProgress || wholeState.isScrollInProgress
    LaunchedEffect(moving) { if (moving) touched++ }
    LaunchedEffect(touched, moving, showWhole) { if (!moving) { delay(if (showWhole) 12_000 else 6_000); engine.closeItinerary() } }
    LaunchedEffect(rows.isEmpty()) { if (rows.isEmpty()) engine.closeItinerary() }

    Column(Modifier.fillMaxWidth().panel(12.dp, RoundedCornerShape(36.dp), surface).padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.weight(1f).clip(RoundedCornerShape(50)).background(c.tile).padding(4.dp)) {
                for ((whole, name) in listOf(false to L.t("Steps"), true to L.t("Overview"))) {
                    val on = whole == showWhole
                    Box(Modifier.weight(1f).height(40.dp).clip(RoundedCornerShape(50)).background(if (on) c.accent else Color.Transparent).clickable { showWhole = whole; touched++ }, contentAlignment = Alignment.Center) {
                        Tight(name, 15.sp, if (on) c.onAccent else c.sub)
                    }
                }
            }
            Box(Modifier.size(48.dp).clip(CircleShape).background(c.tile).clickable(onClickLabel = L.t("Close")) { engine.closeItinerary() }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.ExpandLess, L.t("Close"), tint = c.sub, modifier = Modifier.size(26.dp)) }
        }
        if (showWhole) Whole(engine, c, wholeState)
        else LazyColumn(Modifier.fillMaxWidth().heightIn(max = 400.dp), state = listState) {
            itemsIndexed(rows, key = { _, r -> r.index }) { i, row ->
                val first = i == 0; val last = i == rows.size - 1; val sel = picked == row.index
                val ink = if (first) c.text else lerp(c.sub, c.text, 0.75f)
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(31.dp)).background(if (first || sel) c.tile else Color.Transparent).clickable { touched++; picked = row.index; engine.previewTurn(row) }) {
                    Row(Modifier.fillMaxWidth().height(if (first) 62.dp else 53.dp).padding(start = 4.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Tight(Geo.fmtDist(row.dist, engine.imperial), if (first) 17.5.sp else 15.5.sp, if (first) c.text else c.sub, modifier = Modifier.width(76.dp), weight = FontWeight.Bold)
                        // the way as a line through the arrows
                        val rail = lerp(c.tile, c.text, 0.06f)
                        Box(Modifier.width(56.dp).height(if (first) 62.dp else 53.dp).drawBehind {
                            val w = 6.dp.toPx(); val x = size.width / 2
                            drawLine(rail, Offset(x, if (first) size.height / 2 else 0f), Offset(x, if (last) size.height / 2 else size.height), w)
                        }, contentAlignment = Alignment.Center) {
                            val s = if (first) 48.dp else 41.dp; val ground = if (first) c.accent else rail
                            Box(Modifier.size(s).clip(CircleShape).background(ground), contentAlignment = Alignment.Center) {
                                val t = remember(row.maneuver, row.exit, row.rbIn, row.rbOut) { Turn(row.maneuver, row.exit, row.rbIn, row.rbOut, row.rbExits) }
                                TurnArt(engine, t, s * (if (t.round) 0.92f else 0.56f), if (first) c.onAccent else c.text, ground, if (first) lerp(c.accent, Color.Black, 0.22f) else faint(c))
                            }
                        }
                        val line = remember(row.road, row.ref, row.sign) { if (row.road.isEmpty() && row.ref.isEmpty()) RoadSigns.Line("", row.text) else RoadSigns.line(row.road, row.ref, row.sign) }
                        // (a long name gets smaller before it's cut short)
                        val f = if (first) 18.5.sp else 17.sp
                        BoxWithConstraints(Modifier.weight(1f).padding(start = 6.dp)) { RoadLine(engine, line, if (lineWidth(line, f) > maxWidth) 13.4.sp else f, ink) }
                    }
                    if (sel && row.road.isNotBlank()) Text(L.t("Avoid {0}", row.road), color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(start = 136.dp, end = 14.dp, bottom = 10.dp).clip(RoundedCornerShape(50)).background(c.text.copy(alpha = 0.14f)).clickable { engine.avoidTurnRoad(row) }.padding(horizontal = 14.dp, vertical = 7.dp))
                }
            }
        }
    }
}

@Composable
private fun Whole(engine: NavEngine, c: Vw, state: androidx.compose.foundation.lazy.LazyListState) {
    val e = engine.eta
    // (put together again only every half kilometre: the first road gets shorter as you drive)
    val legs = remember(engine.itinerary().size, ((e?.dist ?: 0.0) / 500).toInt()) { engine.routeLegs() }
    val high = remember(legs) { RouteLegs.heights(legs, 40f, 92f) }
    if (e != null) Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        @Composable fun one(i: ImageVector, s: String, col: Color, tint: Color) = Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) { Icon(i, null, tint = tint, modifier = Modifier.size(19.dp)); Tight(s, 17.sp, col, FontWeight.ExtraBold) }
        one(Icons.Rounded.Route, Geo.fmtDist(e.dist, engine.imperial), c.text, c.accent)
        one(Icons.Rounded.Schedule, Geo.fmtDur(e.secs), Color(0xFF4FD18B), Color(0xFF4FD18B))
        one(Icons.Rounded.Flag, e.arrive, c.text, c.accent)
    }
    val themed = engine.prefs.s(PreferenceKeys.SIGN_COLS, "road") == "theme"
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 400.dp).padding(horizontal = 8.dp), state = state) {
        itemsIndexed(legs) { i, leg ->
            val kind = if (engine.ukRoadBadges || leg.ref.isEmpty()) (if (leg.ref.startsWith("M")) RoadSigns.Kind.MOTORWAY else RoadSigns.Kind.OTHER) else RoadSigns.kind(leg.ref)
            val col = SignArt.cols(kind, themed, c.accent.toArgb())
            Row(Modifier.fillMaxWidth().height((high.getOrNull(i) ?: 48f).dp), verticalAlignment = Alignment.CenterVertically) {
                val a = 9.dp; val b = 3.dp
                Box(Modifier.width(16.dp).height(((high.getOrNull(i) ?: 48f) - 3f).dp).clip(RoundedCornerShape(topStart = if (i == 0) a else b, topEnd = if (i == 0) a else b, bottomStart = if (i == legs.size - 1) a else b, bottomEnd = if (i == legs.size - 1) a else b))
                    .background(Brush.horizontalGradient(listOf(Color(col.hi), Color(col.lo)))))
                Box(Modifier.width(98.dp).padding(start = 15.dp)) { if (leg.ref.isNotEmpty()) RefSign(engine, leg.ref, 15.5.sp) }
                Text(leg.name, color = c.text, fontSize = 16.5.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                Tight(Geo.fmtDist(leg.len, engine.imperial), 16.sp, c.sub, modifier = Modifier.padding(start = 8.dp))
            }
        }
    }
}
