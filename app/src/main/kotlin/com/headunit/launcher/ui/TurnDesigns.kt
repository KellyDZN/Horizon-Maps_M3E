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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.graphics.graphicsLayer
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

/**
 * The lanes along the bottom of the card: the ones to take are filled in the app's colour with a dark arrow, the others are grey, with thin
 * lines between them. A lane with several ways shows each beside the other, the one to take clearly on top.
 */
@Composable
private fun Lanes(sec: LaneSec, maneuver: String, c: Vw, high: Dp, modifier: Modifier) {
    val ink = accentInk(c); val dim = lerp(c.accent, ink, 0.42f)
    val grey = lerp(c.tile, c.text, 0.42f); val line = lerp(c.tile, c.text, 0.16f); val ground = c.tile.copy(alpha = 1f)
    FixedSides {
        val anyFollow = sec.lanes.any { it.follow != null }
        Canvas(modifier.fillMaxWidth().height(high).clip(RoundedCornerShape(20.dp)).background(ground)) {
            val n = sec.lanes.size.coerceAtLeast(1)
            val pad = 5.dp.toPx(); val gap = 4.dp.toPx(); val cw = (size.width - 2 * pad - gap * (n - 1)) / n; val h = size.height - 2 * pad
            val fill = Brush.verticalGradient(listOf(lerp(c.accent, Color.White, 0.12f), lerp(c.accent, Color.Black, 0.10f)), pad, pad + h)
            var before = true
            sec.lanes.forEachIndexed { i, lane ->
                val active = if (anyFollow) lane.follow != null else lane.dirs.any { laneMatches(it, maneuver) }
                val hit = if (!active) null else lane.follow ?: lane.dirs.firstOrNull { laneMatches(it, maneuver) }
                val x = pad + (cw + gap) * i
                if (active) drawRoundRect(fill, Offset(x, pad), Size(cw, h), CornerRadius(15.dp.toPx()))
                else if (i > 0 && !before) { val w = 3.dp.toPx(); drawRoundRect(line, Offset(x - gap / 2 - w / 2, size.height / 2 - h * 0.26f), Size(w, h * 0.52f), CornerRadius(w / 2)) }
                before = active
                val dirs = lane.dirs.ifEmpty { listOf(hit ?: "STRAIGHT") }.let { d -> if (hit != null && hit !in d) d + hit else d }.distinct()
                val side = minOf(h * (if (dirs.size > 1) 0.68f else 0.80f), cw * 0.92f / dirs.size)
                var at = x + (cw - side * dirs.size) / 2; val top = (size.height - side) / 2
                for (d in dirs) {
                    inset(at, top, size.width - at - side, size.height - top - side) { depthTurn(laneAngle(d), if (!active) grey else if (d == hit) ink else dim) }
                    at += side
                }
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
            val mine = k == t.exit; val s = if (mine) (if (small) 38.dp else 44.dp) else if (small) 26.dp else 28.dp
            Box(Modifier.size(s).clip(CircleShape).background(if (mine) Brush.verticalGradient(listOf(lerp(c.accent, Color.White, 0.12f), lerp(c.accent, Color.Black, 0.12f))) else Brush.verticalGradient(listOf(lerp(c.tile, c.text, 0.07f), c.tile))),
                contentAlignment = Alignment.Center) {
                Tight("$k", if (mine) (if (small) 22.sp else 25.sp) else if (small) 14.5.sp else 15.sp, if (mine) accentInk(c) else c.sub, FontWeight.ExtraBold)
            }
        }
    }
}

@Composable
internal fun Tight(s: String, f: TextUnit, color: Color, weight: FontWeight = FontWeight.ExtraBold, modifier: Modifier = Modifier) = Text(s, color = color, fontSize = f, fontWeight = weight, maxLines = 1, softWrap = false, modifier = modifier,
    style = TextStyle(fontFamily = AppFont, platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)))

/** A distance, its unit smaller than its number. */
@Composable
internal fun Far(s: String, f: TextUnit, color: Color, modifier: Modifier = Modifier) {
    val at = s.indexOfLast { it == ' ' || it == '\u00A0' || it == '\u202F' }
    val text = remember(s, f) {
        androidx.compose.ui.text.buildAnnotatedString { append(s); if (at > 0) addStyle(androidx.compose.ui.text.SpanStyle(fontSize = f * 0.58f), at, s.length) }
    }
    Text(text, color = color, fontSize = f, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, modifier = modifier,
        style = TextStyle(fontFamily = AppFont, lineHeight = f * 1.04f, platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)))
}

/** A motorway exit's number on a blue sign, large with "Exit" over it, or small beside the distance. */
@Composable
private fun ExitSign(no: String, junction: Boolean, c: Vw, small: Boolean) {
    val blue = remember { SignArt.cols(RoadSigns.Kind.MOTORWAY, false, 0) }
    val fill = Brush.verticalGradient(listOf(Color(blue.hi), Color(blue.lo))); val word = if (junction) L.t("Junction") else L.t("Exit")
    if (small) Row(Modifier.height(36.dp).clip(RoundedCornerShape(13.dp)).background(fill).padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        if (word.length <= 9) Tight(word, 13.sp, Color.White, FontWeight.Bold)
        Tight(no, 21.sp, Color.White)
    } else Column(Modifier.widthIn(min = 72.dp, max = 92.dp).height(70.dp).clip(RoundedCornerShape(20.dp)).background(fill).padding(horizontal = 9.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Tight(word, if (word.length > 9) 10.5.sp else 12.5.sp, Color.White, FontWeight.Bold)
        Tight(no, if (no.length > 3) 22.sp else 31.sp, Color.White)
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

/** The turn after this one: a round field on the right, or [small] beside the distance. */
@Composable
private fun Then(engine: NavEngine, t: TurnInfo, c: Vw, small: Boolean) {
    val next = t.thenManeuver ?: return
    val round = next.uppercase().startsWith("ROUNDABOUT")
    val art: @Composable (Dp) -> Unit = { s -> TurnArt(engine, remember(next, t.thenExit, t.thenRbIn, t.thenRbOut) { Turn(next, t.thenExit, t.thenRbIn, t.thenRbOut) }, if (round) s * 1.2f else s, c.text, c.tile, faint(c), number = t.thenExit > 0) }
    if (small) Row(Modifier.height(40.dp).clip(RoundedCornerShape(14.dp)).background(c.tile).padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) { Tight(L.t("then"), 14.sp, c.sub, FontWeight.Bold); art(25.dp) }
    else Column(Modifier.size(70.dp).clip(CircleShape).background(c.tile), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically)) { Tight(L.t("then"), 12.sp, c.sub, FontWeight.Bold); art(30.dp) }
}

@Composable
private fun Pill(s: String, fill: Color, ink: Color) = Tight(s, 14.sp, ink, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(fill).padding(horizontal = 13.dp, vertical = 9.dp))

/** How wide the line of [line] is at [f]. */
@Composable
private fun lineWidth(line: RoadSigns.Line, f: TextUnit, uk: Boolean): Dp {
    val m = rememberTextMeasurer(); val d = LocalDensity.current
    return remember(line.ref, line.name, f, d) {
        with(d) {
            val em = f.toDp() * 0.86f
            val sign = if (line.ref.isEmpty()) 0.dp else m.measure(RoadSigns.spaced(line.ref, uk), TextStyle(fontSize = f * 0.79f, fontWeight = FontWeight.ExtraBold, fontFamily = AppFont), maxLines = 1).size.width.toDp() + em * 1.36f + 8.dp
            val name = if (line.name.isEmpty()) 0.dp else m.measure(line.name, TextStyle(fontSize = f, fontWeight = FontWeight.Bold, fontFamily = AppFont), maxLines = 1).size.width.toDp()
            sign + name + 2.dp
        }
    }
}

/** The cards' corners. */
private val CardShape = RoundedCornerShape(30.dp)

@Composable
internal fun DesignTurnCard(engine: NavEngine, t: TurnInfo, design: String, slim: Boolean, footer: (@Composable () -> Unit)?, footerFill: Color) {
    val c = LocalVw.current
    val surface = c.surface.copy(alpha = 1f)
    val report = LocalCardBottom.current
    val open = Modifier.clickable { engine.itineraryOpen = true }
    // (a warning docks to it: its lower corners give way)
    val docked = rememberDocked(engine)
    fun corners(r: Float) = (r + (11f - r) * docked).dp.let { RoundedCornerShape(r.dp, r.dp, it, it) }
    Column(Modifier.fillMaxWidth().onGloballyPositioned { report?.invoke(it.boundsInRoot().bottom) }, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        val rise = LocalRise.current
        Column {
        if (rise != null && !slim && LocalSampleDesign.current == null && !arriving(engine, t)) Folding(engine, t, design, c, rise, Modifier.fillMaxWidth().panel(10.dp, corners(30f), surface).then(open))
        else if (slim) {
            val turn = remember(t.maneuver, t.exit, t.rbIn, t.rbOut, t.rbExits) { Turn(t.maneuver, t.exit, t.rbIn, t.rbOut, t.rbExits) }
            Row(Modifier.fillMaxWidth().panel(8.dp, corners(22f), surface).then(open).padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Field(engine, t, turn, c, 48.dp, true)
                Far(Geo.fmtDist(t.dist, engine.imperial), 25.sp, c.text, Modifier.padding(start = 11.dp))
                Spacer(Modifier.weight(0.1f))
                RoadLine(engine, remember(t.street, t.ref, t.sign) { RoadSigns.line(t.street, t.ref, t.sign) }, 16.sp, nameInk(c), Modifier.weight(1f, fill = false).padding(start = 8.dp))
            }
        } else Column(Modifier.fillMaxWidth().panel(10.dp, corners(30f), surface).then(open)) { if (LocalSampleDesign.current == null && arriving(engine, t)) ArriveHead(engine, t, design) else Head(engine, t, design, c, false) }
        WarnCards(engine)
        }
        if (footer != null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(footerFill)) { footer() }
    }
}

/** Where the ring, the distance and the road stand, on the whole card and on its one line, on the screen. */
private class Spots { val whole = arrayOfNulls<androidx.compose.ui.geometry.Rect>(3); val line = arrayOfNulls<androidx.compose.ui.geometry.Rect>(3) }

private fun androidx.compose.ui.layout.LayoutCoordinates.box(): androidx.compose.ui.geometry.Rect { val p = positionInRoot(); return androidx.compose.ui.geometry.Rect(p, Size(size.width.toFloat(), size.height.toFloat())) }

/** Part [i] of the whole card: gone while its double on the one line is on the way. */
private fun Modifier.leaves(s: Spots?, i: Int, rise: CardRise?): Modifier = if (s == null || rise == null) this else
    onGloballyPositioned { s.whole[i] = it.box() }.graphicsLayer { alpha = if (rise.share > 0f && s.line[i] != null) 0f else 1f }

/** Part [i] of the one line: it starts where, and as large as, the whole card has it. */
private fun Modifier.arrives(s: Spots, i: Int, rise: CardRise): Modifier = onGloballyPositioned { s.line[i] = it.box() }.graphicsLayer {
    val p = rise.share; val a = s.whole[i]; val b = s.line[i]
    if (p >= 1f || a == null || b == null || b.height <= 0f) return@graphicsLayer
    val q = smooth(p)
    // (the road steps aside first and goes up then, past the distance)
    val x = if (i == 2) smooth(q * 1.7f) else q; val y = if (i == 2) smooth((q - 0.4f) / 0.6f) else q
    val k = if (i == 2) (a.height / b.height).coerceIn(1f, 1.35f) else a.height / b.height
    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0f); scaleX = k + (1f - k) * q; scaleY = scaleX
    translationX = (a.left - b.left) * (1f - x); translationY = (a.top - b.top) * (1f - y)
}

/** The card folding to one line as the trip card comes up: the ring, the distance and the road travel to their places on it, the rest fades. */
@Composable
private fun Folding(engine: NavEngine, t: TurnInfo, design: String, c: Vw, rise: CardRise, modifier: Modifier) {
    val spots = remember(design) { Spots() }
    val some by remember(rise) { androidx.compose.runtime.derivedStateOf { rise.warm || rise.open || rise.share > 0f } }
    androidx.compose.ui.layout.Layout(modifier = modifier, content = {
        Box(Modifier.graphicsLayer { alpha = smooth(1f - rise.share * 2.2f) }) { Head(engine, t, design, c, false, spots, rise) }
        if (some) Box(Modifier.graphicsLayer { alpha = if (rise.share > 0f) 1f else 0f }) {
            val turn = remember(t.maneuver, t.exit, t.rbIn, t.rbOut, t.rbExits) { Turn(t.maneuver, t.exit, t.rbIn, t.rbOut, t.rbExits) }
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.arrives(spots, 0, rise)) { Field(engine, t, turn, c, 48.dp, true) }
                Far(Geo.fmtDist(t.dist, engine.imperial), 25.sp, c.text, Modifier.padding(start = 11.dp).arrives(spots, 1, rise))
                Spacer(Modifier.weight(0.1f))
                RoadLine(engine, remember(t.street, t.ref, t.sign) { RoadSigns.line(t.street, t.ref, t.sign) }, 16.sp, nameInk(c), Modifier.weight(1f, fill = false).padding(start = 8.dp).arrives(spots, 2, rise))
            }
        } else androidx.compose.runtime.SideEffect { spots.line.fill(null) }
    }) { list, cs ->
        val loose = cs.copy(minHeight = 0); val a = list[0].measure(loose); val b = list.getOrNull(1)?.measure(loose)
        val q = smooth((smooth(rise.share) - 0.3f) / 0.7f); val h = if (b == null) a.height else Math.round(a.height + (b.height - a.height) * q)
        layout(cs.maxWidth, h) { a.place(0, 0); b?.place(0, 0) }
    }
}

private fun nameInk(c: Vw): Color = if (c.dark) lerp(c.sub, c.text, 0.75f) else lerp(c.sub, c.text, 0.45f)

/** The arrow in its ring, which fills over the last 450 m. */
@Composable
private fun Field(engine: NavEngine, t: TurnInfo, turn: Turn, c: Vw, s: Dp, number: Boolean) {
    val deep = darkBox(c); val near = ((450.0 - t.dist) / 450.0).coerceIn(0.0, 1.0).toFloat()
    TurnField(s, near, c.accent, lerp(c.tile, c.text, 0.05f), deep) { TurnArt(engine, turn, s * (if (turn.round) 0.82f else 0.60f), c.accent, deep, faint(c), number = number) }
}

/**
 * What the card says: the arrow in its ring, how far, the road, what else matters, and the lanes. The opened list has the same on top
 * ([listed]: without the lanes' box when there's nothing to choose), so the card grows into the list instead of being swapped for it.
 */
@Composable
private fun Head(engine: NavEngine, t: TurnInfo, design: String, c: Vw, listed: Boolean, spots: Spots? = null, rise: CardRise? = null) {
    val deep = darkBox(c)
    val pass = if (engine.prefs.b(PreferenceKeys.LANE_STRIP, true)) t.passLanes else null
    val lanes = if (engine.prefs.b(PreferenceKeys.LANE_STRIP, true) && pass == null) t.lanes?.takeIf { it.lanes.isNotEmpty() } else null
    val advice = if (lanes == null && pass == null) t.laneAdvice else null
    val turn = remember(t.maneuver, t.exit, t.rbIn, t.rbOut, t.rbExits) { Turn(t.maneuver, t.exit, t.rbIn, t.rbOut, t.rbExits) }
    val line = remember(t.street, t.ref, t.sign) { RoadSigns.line(t.street, t.ref, t.sign) }
    val distance = Geo.fmtDist(t.dist, engine.imperial)
    val u = t.maneuver.uppercase()
    val sets = when (t.landmark) { "" -> 0; L.t("At the lights") -> 1; L.t("At the second set of lights") -> 2; else -> -1 }
    val round = turn.round && t.exit > 0
    val junction = line.ref.isNotEmpty() && !engine.ukRoadBadges && RoadSigns.kind(line.ref) == RoadSigns.Kind.MOTORWAY
    val arrive = u.startsWith("ARRIVE")
    val side = if (u == "ARRIVE_LEFT") L.t("left side") else if (u == "ARRIVE_RIGHT") L.t("right side") else null
    val green = Color(0xFF4FD18B)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        // (a narrow card, on a split screen say, gets everything a little smaller)
        val z = (maxWidth / 380.dp).coerceIn(0.74f, 1f)
        val ring = (when (design) { "4" -> 94.dp; "5" -> 64.dp; else -> 88.dp }) * z
        val fd = (when (design) { "1" -> 41.sp; "4" -> 45.sp; "5" -> 31.sp; else -> 38.sp }) * z
        val f = (when (design) { "4" -> 21.sp; "1" -> 20.sp; "5" -> 18.sp; else -> 19.sp }) * z
        val need = lineWidth(line, f, engine.ukRoadBadges)
        val room = maxWidth - ring - 38.dp
        // the one thing that matters most after the turn itself: large on the right, or, where the road's name needs the room, small beside the distance
        val what = when { round -> 1; t.exitNo.isNotBlank() -> 2; side != null -> 3; t.thenManeuver != null && !arrive -> 4; sets > 0 -> 5; else -> 0 }
        val bigW = when (what) { 2 -> 92.dp; 3 -> 92.dp; 4 -> 70.dp; 5 -> if (sets > 1) 54.dp else 30.dp; else -> 0.dp }
        val large = design == "3" && !listed && what >= 2 && lanes == null && need < room - bigW - 14.dp
        @Composable fun extra(small: Boolean) { when (what) {
            1 -> Exits(t, turn, c, small)
            2 -> ExitSign(t.exitNo, junction, c, small)
            3 -> Pill(side.orEmpty(), green, Color(0xFF06210F))
            4 -> Then(engine, t, c, small)
            5 -> Lights(sets, c, deep, small)
        } }
        val words: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Far(distance, fd, c.text, Modifier.leaves(spots, 1, rise)); Spacer(Modifier.weight(1f))
                    if (what != 0 && !large) extra(true) else if (sets < 0) Tight(t.landmark, 12.5.sp, c.sub, FontWeight.Bold)
                    else if (sets > 0 && what != 5) Lights(sets, c, deep, true)
                }
                if (line.ref.isNotEmpty() || line.name.isNotEmpty()) (need > (if (large) room - bigW - 14.dp else room)).let { two -> RoadLine(engine, line, if (two) f * 0.88f else f, nameInk(c), Modifier.leaves(spots, 2, rise), lines = if (two) 2 else 1) }
                if (advice != null) Text(advice, color = c.sub, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Column {
            when (design) {
                "4" -> Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 10.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f).padding(end = 12.dp)) { words() }
                    Box(Modifier.leaves(spots, 0, rise)) { Field(engine, t, turn, c, ring, true) }
                }
                "5" -> Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.leaves(spots, 0, rise)) { Field(engine, t, turn, c, ring, true) }
                    // (one line while it all fits on one)
                    if (what == 0 && advice == null && sets == 0 && need < room - 118.dp * z) {
                        Far(distance, fd, c.text, Modifier.padding(start = 12.dp).leaves(spots, 1, rise)); Spacer(Modifier.weight(1f)); RoadLine(engine, line, f, nameInk(c), Modifier.padding(start = 10.dp).leaves(spots, 2, rise))
                    } else Box(Modifier.padding(start = 13.dp).weight(1f)) { words() }
                }
                else -> Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 14.dp, top = 10.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.leaves(spots, 0, rise)) { Field(engine, t, turn, c, ring, true) }
                    Box(Modifier.padding(start = 14.dp).weight(1f)) { words() }
                    if (large) Box(Modifier.padding(start = 12.dp)) { extra(false) }
                }
            }
            // a junction on the way that you go straight on at: said so, or its lanes would be taken for the turn's
            if (pass != null) {
                Row(Modifier.fillMaxWidth().padding(start = 17.dp, end = 19.dp, bottom = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(19.dp)) { depthTurn(0f, c.accent) }
                    Text(L.t("Next junction: straight on"), color = c.sub, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, fontFamily = AppFont, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(start = 7.dp, end = 8.dp))
                    Tight(Geo.fmtDist(t.passDist, engine.imperial), 14.sp, c.text)
                }
                Lanes(pass, "STRAIGHT", c, 54.dp, Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp))
            }
            if (lanes != null) Lanes(lanes, t.maneuver, c, if (design == "5") 54.dp else 60.dp, Modifier.padding(start = 10.dp, end = 10.dp, bottom = 10.dp))
        }
    }
}

// ---- the list of turns, and the whole route put short ----

/** Which of the two was open last: it opens there again. */
private var showWhole by mutableStateOf(false)

/** The turn card grown downwards: every turn still ahead, or the longer roads of the route (tap a turn to see it, avoid a road, closes by itself). */
@Composable
internal fun DesignTurnList(engine: NavEngine) {
    val now = engine.turn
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
    // (what's left of the screen under the turn itself)
    val most = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp - 330).coerceIn(130, 400).dp

    Column(Modifier.fillMaxWidth().panel(12.dp, CardShape, surface)) {
        // the turn itself stays on top, as it was; tapped, the list goes again
        if (now != null) Box(Modifier.clickable(onClickLabel = L.t("Close")) { engine.closeItinerary() }) { Head(engine, now, turnDesign(engine).let { if (it == "stock") "3" else it }, c, true) }
        Column(Modifier.padding(start = 10.dp, end = 10.dp, top = if (now == null) 10.dp else 0.dp)) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.tile).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for ((whole, name) in listOf(false to L.t("Steps"), true to L.t("Overview"))) {
                    val on = whole == showWhole
                    Box(Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(16.dp)).background(if (on) c.accent else Color.Transparent).clickable { showWhole = whole; touched++ }, contentAlignment = Alignment.Center) {
                        Tight(name, 16.5.sp, if (on) accentInk(c) else c.sub, if (on) FontWeight.ExtraBold else FontWeight.Bold)
                    }
                }
            }
            if (showWhole) Whole(engine, c, wholeState, most)
            else {
                // (the first turn is the one above)
                val left = if (now != null && rows.size > 1) rows.drop(1) else rows
                LazyColumn(Modifier.fillMaxWidth().padding(top = 6.dp).heightIn(max = most), state = listState) {
                    itemsIndexed(left, key = { _, r -> r.index }) { i, row -> Step(engine, row, i == 0, i == left.size - 1, picked == row.index, c) { touched++; picked = row.index; engine.previewTurn(row) } }
                }
            }
        }
        Box(Modifier.fillMaxWidth().clickable(onClickLabel = L.t("Close")) { engine.closeItinerary() }.padding(top = 9.dp, bottom = 10.dp), contentAlignment = Alignment.Center) { Box(Modifier.size(44.dp, 5.dp).clip(CircleShape).background(lerp(c.tile, c.text, 0.10f))) }
    }
}

@Composable
private fun Step(engine: NavEngine, row: NavEngine.ItinRow, first: Boolean, last: Boolean, sel: Boolean, c: Vw, tap: () -> Unit) {
    val rail = lerp(c.tile, c.text, 0.05f)
    val turn = remember(row.maneuver, row.exit, row.rbIn, row.rbOut) { Turn(row.maneuver, row.exit, row.rbIn, row.rbOut, row.rbExits) }
    val end = row.maneuver.uppercase().startsWith("ARRIVE")
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(if (sel) c.tile else Color.Transparent).clickable { tap() }) {
        Row(Modifier.fillMaxWidth().height(62.dp).padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            // the way as a line through the arrows
            Box(Modifier.width(60.dp).height(62.dp).drawBehind {
                val x = size.width / 2
                drawLine(rail, Offset(x, 0f), Offset(x, if (last) size.height / 2 else size.height), 6.dp.toPx())
            }, contentAlignment = Alignment.Center) {
                val ground = if (end && last) Color(0xFF4FD18B) else rail
                Box(Modifier.size(50.dp).clip(CircleShape).background(ground), contentAlignment = Alignment.Center) {
                    TurnArt(engine, turn, if (turn.round) 47.dp else if (end) 27.dp else 32.dp, if (end && last) Color(0xFF06210F) else c.text, ground, lerp(c.tile, c.text, 0.34f))
                }
            }
            val line = remember(row.road, row.ref, row.sign, row.text) { if (row.road.isEmpty() && row.ref.isEmpty()) RoadSigns.Line("", row.text) else RoadSigns.line(row.road, row.ref, row.sign) }
            BoxWithConstraints(Modifier.weight(1f).padding(start = 9.dp, end = 8.dp)) { (lineWidth(line, 18.sp, engine.ukRoadBadges) > maxWidth).let { two -> RoadLine(engine, line, if (two) 16.sp else 18.sp, c.text, lines = if (two) 2 else 1) } }
            Far(Geo.fmtDist(row.dist, engine.imperial), 20.sp, lerp(c.sub, c.text, 0.6f))
        }
        if (sel && row.road.isNotBlank()) Text(L.t("Avoid {0}", row.road), color = c.text, fontSize = 14.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 69.dp, end = 12.dp, bottom = 11.dp).clip(RoundedCornerShape(14.dp)).background(c.text.copy(alpha = 0.14f)).clickable { engine.avoidTurnRoad(row) }.padding(horizontal = 14.dp, vertical = 9.dp))
    }
}

@Composable
private fun Whole(engine: NavEngine, c: Vw, state: androidx.compose.foundation.lazy.LazyListState, most: Dp) {
    val e = engine.eta
    // (put together again only every half kilometre: the first road gets shorter as you drive)
    val legs = remember(engine.itinerary().size, ((e?.dist ?: 0.0) / 500).toInt()) { engine.routeLegs() }
    val green = Color(0xFF4FD18B).read()
    if (e != null) Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        @Composable fun one(i: ImageVector, s: String, col: Color, tint: Color) = Row(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(14.dp)).background(c.tile), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
            Icon(i, null, tint = tint, modifier = Modifier.size(19.dp)); Tight(s, if (s.length > 8) 14.sp else 17.sp, col)
        }
        one(Icons.Rounded.Schedule, Geo.fmtDur(e.secs), green, green)
        one(Icons.Rounded.Flag, e.arrive, c.text, c.accent)
        one(Icons.Rounded.Route, Geo.fmtDist(e.dist, engine.imperial), c.text, c.accent)
    }
    val themed = engine.prefs.s(PreferenceKeys.SIGN_COLS, "road") == "theme"
    // each road's colour: its sign's, and where that's the app's own, another shade each time so two in a row stay apart
    val cols = remember(legs, themed, c.accent) {
        var k = 0
        legs.map { leg ->
            val kind = if (leg.ref.isEmpty()) null else if (engine.ukRoadBadges) (if (leg.ref.startsWith("M")) RoadSigns.Kind.MOTORWAY else RoadSigns.Kind.OTHER) else RoadSigns.kind(leg.ref)
            if (kind == null) lerp(c.tile, c.text, 0.32f)
            else if (themed || kind == RoadSigns.Kind.OTHER) (if (k++ % 2 == 0) c.accent else lerp(c.accent, Color.Black, 0.30f))
            else Color(SignArt.cols(kind, false, c.accent.toArgb()).flat)
        }
    }
    val sum = legs.sumOf { it.len }.coerceAtLeast(1.0)
    Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 5.dp, start = 2.dp, end = 2.dp).height(14.dp).clip(RoundedCornerShape(8.dp)), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        legs.forEachIndexed { i, leg -> Box(Modifier.weight((leg.len / sum).toFloat().coerceAtLeast(0.03f)).height(14.dp).clip(RoundedCornerShape(3.dp)).background(cols[i])) }
    }
    val rule = lerp(c.surface.copy(alpha = 1f), c.text, 0.10f)
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = (most - 60.dp).coerceAtLeast(110.dp)), state = state) {
        itemsIndexed(legs) { i, leg ->
            Row(Modifier.fillMaxWidth().height(56.dp).drawBehind { if (i > 0) drawLine(rule, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(8.dp, 32.dp).clip(RoundedCornerShape(4.dp)).background(cols[i]))
                BoxWithConstraints(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) { val line = RoadSigns.Line(leg.ref, leg.name); (lineWidth(line, 18.sp, engine.ukRoadBadges) > maxWidth).let { two -> RoadLine(engine, line, if (two) 16.sp else 18.sp, c.text, lines = if (two) 2 else 1) } }
                Far(Geo.fmtDist(leg.len, engine.imperial), 19.sp, c.text)
            }
        }
    }
}

/** The lanes as the turn card shows them, for the settings: turning right, or [pass]: straight on past the turning lanes. */
@Composable
internal fun LanesSample(pass: Boolean) {
    val c = navVw(LocalVw.current)
    val sec = remember(pass) { fun l(d: String, on: Boolean) = com.headunit.launcher.Lane(listOf(d), if (on) d else null)
        LaneSec(0.0, 1.0, if (pass) listOf(l("LEFT", false), l("STRAIGHT", true), l("STRAIGHT", true), l("RIGHT", false)) else listOf(l("STRAIGHT", false), l("STRAIGHT", false), l("RIGHT", true), l("RIGHT", true))) }
    Lanes(sec, if (pass) "STRAIGHT" else "TURN_RIGHT", c, 62.dp, Modifier)
}
