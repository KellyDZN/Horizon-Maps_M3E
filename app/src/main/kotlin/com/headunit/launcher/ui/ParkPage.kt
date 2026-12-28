package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.ArrivalInfo
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.LL
import com.headunit.launcher.MapBinding
import com.headunit.launcher.NavEngine
import com.headunit.launcher.ParkSpot
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.TurnInfo
import kotlinx.coroutines.delay

/*
 * Arriving and parking on an upright phone: the turn card's last 500 m, the car parks docked under it, their overview on the map,
 * the page once you've parked, and the card once you've arrived.
 */

private val ParkGreen = Color(0xFF4FD18B)
private val ParkBlue = Color(0xFF5B8CFF)
private val ParkOrange = Color(0xFFFFB547)
private fun tint(p: ParkSpot) = when (p.kind) { ParkSpot.LOT -> ParkGreen; ParkSpot.STREET -> ParkOrange; else -> ParkBlue }
private fun kindWord(p: ParkSpot) = L.t(when (p.kind) { ParkSpot.LOT -> "Car park"; ParkSpot.GARAGE -> "Multi-storey car park"; ParkSpot.UNDERGROUND -> "Underground car park"; else -> "On the street" })
private fun nameOf(p: ParkSpot) = p.n.place.name.let { if (it.isBlank() || it == "Car park") kindWord(p) else it }
private fun hex(c: Color) = "#%06X".format(c.toArgb() and 0xFFFFFF)

/** A car from the front, 16 wide round the middle of [at], in [colour] with its windscreen and lamps in [hole]. */
private fun DrawScope.car(at: Offset, u: Float, colour: Color, hole: Color) {
    fun p(vararg v: Float) = Path().apply { moveTo(at.x + v[0] * u, at.y + v[1] * u); for (i in 2 until v.size step 2) lineTo(at.x + v[i] * u, at.y + v[i + 1] * u); close() }
    fun box(x0: Float, y0: Float, x1: Float, y1: Float, r: Float) = drawRoundRect(colour, Offset(at.x + x0 * u, at.y + y0 * u), Size((x1 - x0) * u, (y1 - y0) * u), CornerRadius(r * u))
    drawPath(p(-7f, 0f, -4.7f, -6.7f, -4f, -7f, 4f, -7f, 4.7f, -6.7f, 7f, 0f), colour)
    box(-8f, -1.4f, 8f, 5f, 1.8f); box(-8f, 2f, -4.6f, 7.2f, 1.2f); box(4.6f, 2f, 8f, 7.2f, 1.2f)
    drawPath(p(-5.3f, -1.3f, -3.7f, -5.2f, 3.7f, -5.2f, 5.3f, -1.3f), hole)
    drawCircle(hole, 1.25f * u, Offset(at.x - 4.6f * u, at.y + 1.7f * u)); drawCircle(hole, 1.25f * u, Offset(at.x + 4.6f * u, at.y + 1.7f * u))
}

/** What kind of car park, as a coloured tile. */
@Composable
private fun ParkTile(kind: Int, s: Dp) {
    val fill = when (kind) { ParkSpot.LOT -> ParkGreen; ParkSpot.STREET -> ParkOrange; else -> ParkBlue }
    val shape = RoundedCornerShape(s * 0.3f)
    Box(Modifier.size(s).background(fill, shape).border(1.4.dp, lerp(fill, Color.Black, 0.35f), shape), contentAlignment = Alignment.Center) {
        if (kind == ParkSpot.LOT) Words("P", (s.value * 0.56f).sp, Color.White)
        else Canvas(Modifier.size(s)) {
            val u = size.width / 36f; val m = Offset(size.width / 2, size.height / 2)
            if (kind == ParkSpot.STREET) car(m, u * 1.2f, Color.White, fill)
            else { drawRoundRect(Color.White, Offset(m.x - 9.5f * u, m.y - 9.5f * u), Size(19 * u, 19 * u), CornerRadius(2.6f * u)); car(Offset(m.x, m.y + 0.5f * u), u * 0.86f, fill, Color.White) }
        }
    }
}

/** "Free", "Paid" or the price, with its colour; null when the map doesn't say. */
@Composable
private fun fee(p: ParkSpot): Pair<String, Color>? = when (p.paid) { false -> L.t("Free") to ParkGreen.read(); true -> p.price.ifEmpty { L.t("Paid") } to ParkOrange.read(); else -> null }

// ------------------------------------------------------------------ the last 500 m

/** Whether the turn card is the destination's now: the last 500 m with nothing left to turn at. */
internal fun arriving(engine: NavEngine, t: TurnInfo) = !engine.isCar && LAST_M >= t.dist && t.maneuver.uppercase().startsWith("ARRIVE") && engine.via.isEmpty() && engine.dest != null

private const val LAST_M = 500.0

/** The destination in place of a turn: a flag in the ring, how far, its name, and the road with the house on its side. */
@Composable
internal fun ArriveHead(engine: NavEngine, t: TurnInfo, design: String) {
    val c = LocalVw.current; val deep = lerp(c.surface.copy(alpha = 1f), Color.Black, if (c.dark) 0.6f else 0.07f)
    val u = t.maneuver.uppercase(); val side = if (u == "ARRIVE_LEFT") -1 else if (u == "ARRIVE_RIGHT") 1 else 0
    val near = (1 - t.dist / LAST_M).coerceIn(0.0, 1.0).toFloat(); val ring = if (design == "5") 72.dp else 88.dp
    Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        TurnField(ring, near, c.accent, lerp(c.tile, c.text, 0.05f), deep) { Icon(Icons.Rounded.Flag, null, tint = ParkGreen, modifier = Modifier.size(ring * 0.5f)) }
        Column(Modifier.weight(1f).padding(start = 14.dp, end = 8.dp)) {
            Far(Geo.fmtDist(t.dist, engine.imperial), 38.sp, c.text)
            Words(engine.dest?.name.orEmpty(), 18.sp, lerp(c.sub, c.text, if (c.dark) 0.75f else 0.45f), weight = androidx.compose.ui.text.font.FontWeight.Bold)
            if (side != 0) Words(L.t(if (side < 0) "On the left" else "On the right"), 13.5.sp, ParkGreen.read())
        }
        RoadPicture(side, near, Modifier.size(92.dp, ring - 6.dp))
    }
}

/** You on the road, and the house on its side, coming closer; straight ahead when the side isn't known. */
@Composable
private fun RoadPicture(side: Int, near: Float, modifier: Modifier) {
    val c = LocalVw.current; val ground = c.tile.copy(alpha = 1f); val road = lerp(ground, c.text, 0.2f); val block = lerp(ground, c.text, 0.09f); val line = lerp(ground, c.text, 0.6f)
    val at by androidx.compose.animation.core.animateFloatAsState(near, if (AppLook.anim) tween(700) else androidx.compose.animation.core.snap(), label = "house")
    Box(modifier.clip(RoundedCornerShape(20.dp)).background(ground)) {
        Canvas(Modifier.fillMaxSize()) {
            val u = 1.dp.toPx(); val m = size.width / 2; val w = 22 * u
            drawRect(road, Offset(m - w / 2, 0f), Size(w, size.height))
            drawLine(line, Offset(m, 2 * u), Offset(m, size.height), 1.8f * u, StrokeCap.Round, PathEffect.dashPathEffect(floatArrayOf(6 * u, 6 * u), (1 - at) * 60 * u))
            for (s in intArrayOf(-1, 1)) for (k in 0..3) {
                // (the houses pass by as you come closer, only where the destination isn't)
                val y = ((k * 26 + at * 78) % 104 - 22) * u
                if (s == side && Math.abs(y + 9 * u - (14 + at * 24) * u) < 27 * u) continue
                drawRoundRect(block, Offset(m + s * 28 * u - 8.5f * u, y), Size(17 * u, 18 * u), CornerRadius(5 * u))
            }
            val y = size.height - 21 * u
            val a = Path().apply { moveTo(m, y - 11 * u); lineTo(m + 9 * u, y + 11 * u); quadraticTo(m, y + 6 * u, m - 9 * u, y + 11 * u); close() }
            drawPath(a, Color.Black.copy(alpha = 0.45f), style = androidx.compose.ui.graphics.drawscope.Stroke(4 * u, join = androidx.compose.ui.graphics.StrokeJoin.Round)); drawPath(a, Color.White)
        }
        Box(Modifier.align(if (side == 0) Alignment.TopCenter else if (side < 0) Alignment.TopStart else Alignment.TopEnd)
            .padding(horizontal = 5.dp).padding(top = if (side == 0) 5.dp else (14 + at * 24).dp - 9.dp).size(26.dp).background(ParkGreen, RoundedCornerShape(8.dp)).border(1.3.dp, lerp(ParkGreen, Color.Black, 0.35f), RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Home, null, tint = Color(0xFF06210F), modifier = Modifier.size(18.dp))
        }
    }
}

// ------------------------------------------------------------------ the car parks under the turn card

/** From 800 m before the end, while nothing else needs the place. */
internal fun parksUp(engine: NavEngine) = engine.parks.isNotEmpty() && engine.parkingNear.isNotEmpty() && engine.arrival == null && engine.parkedNow == null &&
    (engine.eta?.dist ?: 1e9) <= 800.0 && engine.parkLook()

/** The nearest three: the longer the dotted line, the longer the walk. A tap opens the overview, a swipe up puts them away. */
@Composable
internal fun ParkList(engine: NavEngine) {
    val c = LocalVw.current; val list = engine.parks.take(3)
    val most = list.maxOfOrNull { it.metres } ?: 1.0
    Column(Modifier.fillMaxWidth().panel(8.dp, RoundedCornerShape(11.dp, 11.dp, 30.dp, 30.dp), c.surface.copy(alpha = 1f))
        .pointerInput(Unit) { var d = 0f; detectVerticalDragGestures({ d = 0f }, { if (d < -26.dp.toPx()) engine.parkingNear = emptyList() }) { ch, y -> ch.consume(); d += y } }.padding(vertical = 3.dp)) {
        list.forEachIndexed { i, p ->
            if (i > 0) Box(Modifier.padding(horizontal = 14.dp).fillMaxWidth().height(1.dp).background(c.text.copy(alpha = 0.09f)))
            Row(Modifier.fillMaxWidth().clickable { engine.openParks(i) }.padding(start = 13.dp, end = 17.dp).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                ParkTile(p.kind, 38.dp)
                Column(Modifier.weight(1f).padding(horizontal = 11.dp)) {
                    Words(nameOf(p), 16.sp, c.text)
                    val f = fee(p); Words(f?.first ?: kindWord(p), 13.sp, f?.second ?: c.sub)
                }
                Canvas(Modifier.width(106.dp).height(14.dp)) {
                    val u = 1.dp.toPx(); val y = size.height / 2; val far = (size.width - 8 * u) * (p.metres / most).toFloat().coerceIn(0.2f, 1f); var x = size.width - 14 * u
                    while (x > size.width - 5 * u - far) { drawCircle(tint(p), 2.1f * u, Offset(x, y)); x -= 6.6f * u }
                    drawCircle(ParkGreen, 5 * u, Offset(size.width - 5 * u, y))
                }
                Box(Modifier.width(58.dp), contentAlignment = Alignment.CenterEnd) { Words(L.t("{0} min", p.mins), 16.sp, c.text) }
            }
        }
    }
}

// ------------------------------------------------------------------ the pages over the map

@Composable
private fun quiet(): Color { val c = LocalVw.current; return c.sub.copy(alpha = 0.16f).compositeOver(c.surface.copy(alpha = 1f)) }

/** A page over the map with a card at the top and [below] at the bottom; [fit] is told how much of the screen each covers. */
@Composable
private fun OverMap(engine: NavEngine, icon: @Composable () -> Unit, ground: Color, title: String, sub: String, close: () -> Unit, fit: (Double, Double) -> Unit, key: Any?, below: @Composable ColumnScope.() -> Unit) {
    val dens = LocalDensity.current
    CompositionLocalProvider(LocalVw provides navVw(LocalVw.current), LocalDensity provides Density(dens.density, 1f)) {
        val c = LocalVw.current
        val back = rememberBackProgress(true) { close() }
        var h by remember { mutableIntStateOf(0) }; var top by remember { mutableIntStateOf(0) }; var low by remember { mutableIntStateOf(0) }
        fun go() { if (h > 0 && top > 0 && low > 0) fit(top / h.toDouble(), low / h.toDouble()) }
        LaunchedEffect(h, top, low, key) { delay(160); go() }
        // (something else took the map back to the car: a new route, say)
        LaunchedEffect(engine.following) { if (engine.following) { delay(60); go() } }
        Box(Modifier.fillMaxSize().onSizeChanged { h = it.height }.backShrink(back)) {
            Row(Modifier.align(Alignment.TopCenter).padding(14.dp).widthIn(max = 440.dp).fillMaxWidth().onGloballyPositioned { top = (it.positionInRoot().y + it.size.height).toInt() }
                .panel(10.dp, RoundedCornerShape(32.dp), c.surface.copy(alpha = 1f)).pointerInput(Unit) { detectTapGestures { } }.padding(9.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(46.dp).background(ground, CircleShape), contentAlignment = Alignment.Center) { icon() }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Words(title, 19.sp, c.text); Words(sub, 14.sp, c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold) }
                MorphBox(quiet(), 22.dp, Modifier.size(44.dp), close) { Icon(BoldGlyphs.cross, L.t("Close"), tint = c.text, modifier = Modifier.size(20.dp).turning(it, 90f)) }
            }
            Column(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 14.dp).widthIn(max = 468.dp).fillMaxWidth().onSizeChanged { low = it.height + with(dens) { 14.dp.roundToPx() } }, content = below)
        }
    }
}

@Composable
private fun Big(icon: ImageVector, text: String, on: Boolean, modifier: Modifier, a: Dp = 26.dp, b: Dp = 26.dp, tap: () -> Unit) {
    val c = LocalVw.current; val ink = if (on) accentInk(c) else c.text
    MorphBox(if (on) c.accent else quiet(), a, modifier.height(52.dp), tap, endCorner = b) { p ->
        Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = ink, modifier = Modifier.size(23.dp).turning(p)); Words(text, 17.sp, ink, Modifier.padding(start = 9.dp)) }
    }
}

/** The car parks near the destination: every walk on the map, and a card each to swipe through. */
@Composable
internal fun ParkPage(engine: NavEngine) {
    val all = engine.parks; val dest = engine.dest
    var only by remember { mutableStateOf("") }
    val shown = remember(all, only) { all.filter { when (only) { "free" -> it.paid == false; "cover" -> it.covered; else -> true } } }
    val sel = all.getOrNull(engine.parkSel)?.takeIf { it in shown }
    val dark = LocalVw.current.dark; val accent = LocalVw.current.accent
    val drive = sel?.let { engine.parkDrives[it.n.place.pos] }
    LaunchedEffect(sel?.n) { if (sel != null) engine.driveToPark(sel) }
    LaunchedEffect(shown, sel, drive, dark, dest) {
        val grey = if (dark) "#4A4A53" else "#A9AFBB"; val lines = ArrayList<MapBinding.ParkLine>()
        fun way(p: ParkSpot, c: String) { if (dest != null) lines += MapBinding.ParkLine(c, if (p.walk.size > 1) p.walk else listOf(p.n.place.pos, dest.pos)) }
        for (p in shown) if (p.n != sel?.n) way(p, if (sel == null) hex(tint(p)) else grey)
        if (drive != null) lines += MapBinding.ParkLine(hex(accent), drive, true)
        if (sel != null) way(sel, hex(tint(sel)))
        engine.map.setParks(lines, shown.map { MapBinding.ParkMark(it.n.place.pos, it.kind, if (sel == null) 0 else if (it.n == sel.n) 1 else 2, L.t("{0} min", it.mins)) }, drive != null)
    }
    val pages = rememberPagerState { shown.size }
    fun pick(p: ParkSpot) { engine.parkSel = all.indexOfFirst { it.n == p.n } }
    DisposableEffect(engine, shown) { engine.map.onParkTap = { i -> shown.getOrNull(i)?.let { pick(it) } }; onDispose { engine.map.onParkTap = null } }
    // (the card follows the one picked on the map, and the one picked follows the card)
    LaunchedEffect(sel?.n, only) { val i = shown.indexOfFirst { it.n == sel?.n }; if (i >= 0 && i != pages.currentPage) { if (AppLook.anim) pages.animateScrollToPage(i) else pages.scrollToPage(i) } }
    var swiped by remember { mutableStateOf(false) }
    LaunchedEffect(pages.isScrollInProgress) { if (pages.isScrollInProgress) swiped = true else if (swiped) { swiped = false; shown.getOrNull(pages.currentPage)?.let { pick(it) } } }
    // (left open while driving on, it goes away by itself)
    LaunchedEffect(engine.parkSel, only) { while (true) { delay(45_000); if ((engine.fix?.speed ?: 0.0) > 4.0) { engine.closeParks(); break } } }
    OverMap(engine, { Icon(Icons.Rounded.Flag, null, tint = Color(0xFF06210F), modifier = Modifier.size(26.dp)) }, ParkGreen, dest?.name.orEmpty(),
        L.t("Car parks nearby: {0}", all.size), { engine.closeParks() },
        { t, b -> val pts = shown.flatMap { p -> listOf(p.n.place.pos) + p.walk.filterIndexed { i, _ -> i % 4 == 0 } } + listOfNotNull(dest?.pos); if (pts.size > 1) engine.fitDrive(pts, 0.12, t + 0.06, 0.12, b + 0.05) },
        shown.map { it.n }.hashCode() * 31 + shown.count { it.walk.isNotEmpty() }) {
        val c = LocalVw.current; val solid = c.surface.copy(alpha = 1f)
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            @Composable fun chip(k: String, text: String, sign: @Composable (Color) -> Unit) {
                val on = only == k; val ground by animateColorAsState(if (on) c.accent else solid, tween(if (AppLook.anim) 180 else 0), label = "chip"); val ink = if (on) accentInk(c) else c.text
                Row(Modifier.height(40.dp).panel(6.dp, CircleShape, ground).clickable { only = k }.padding(start = 12.dp, end = 15.dp), verticalAlignment = Alignment.CenterVertically) { sign(ink); Words(text, 15.sp, ink, Modifier.padding(start = 7.dp)) }
            }
            chip("", L.t("Nearest")) { Icon(Icons.Rounded.DirectionsWalk, null, tint = it, modifier = Modifier.size(20.dp)) }
            if (all.any { it.paid == false }) chip("free", L.t("Free")) { Icon(Icons.Rounded.CheckCircle, null, tint = it, modifier = Modifier.size(19.dp)) }
            if (all.any { it.covered }) chip("cover", L.t("Covered")) { ink -> Canvas(Modifier.size(19.dp)) { val u = size.width / 19f; drawRoundRect(ink, cornerRadius = CornerRadius(3 * u)); car(Offset(size.width / 2, size.height / 2 + u), 0.88f * u, if (only == "cover") c.accent else solid, ink) } }
        }
        HorizontalPager(pages, Modifier.padding(top = 10.dp).fillMaxWidth(), contentPadding = PaddingValues(start = 14.dp, end = if (shown.size > 1) 62.dp else 14.dp), pageSpacing = 9.dp) { i ->
            val p = shown.getOrNull(i) ?: return@HorizontalPager
            val on = sel?.n == p.n; val shape = RoundedCornerShape(30.dp)
            Column(Modifier.fillMaxWidth().panel(10.dp, shape, solid).then(if (on || (sel == null && i == pages.currentPage)) Modifier.border(2.2.dp, tint(p), shape) else Modifier).clickable { pick(p) }.padding(13.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ParkTile(p.kind, 50.dp)
                    Column(Modifier.padding(start = 13.dp)) {
                        Words(nameOf(p), 20.sp, c.text)
                        Words(kindWord(p) + (if (p.spaces > 0) " · " + L.t("{0} spaces", p.spaces) else ""), 14.sp, c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    val f = fee(p)
                    @Composable fun RowScope.tile(a: Dp, b: Dp, body: @Composable RowScope.() -> Unit) = Row(Modifier.weight(1f).height(46.dp).background(quiet(), RoundedCornerShape(a, b, b, a)).padding(horizontal = 8.dp), Arrangement.Center, Alignment.CenterVertically, body)
                    tile(20.dp, if (f == null) 20.dp else 8.dp) {
                        Icon(Icons.Rounded.DirectionsWalk, null, tint = tint(p).read(), modifier = Modifier.size(23.dp)); Words(L.t("{0} min", p.mins), 16.5.sp, c.text, Modifier.padding(start = 5.dp)); Words(Geo.fmtDist(p.metres, engine.imperial), 13.5.sp, c.sub, Modifier.padding(start = 6.dp), androidx.compose.ui.text.font.FontWeight.Bold)
                    }
                    if (f != null) tile(8.dp, 20.dp) { Icon(if (p.paid == false) Icons.Rounded.CheckCircle else Icons.Rounded.Payments, null, tint = f.second, modifier = Modifier.size(20.dp)); Words(f.first, 15.5.sp, f.second, Modifier.padding(start = 6.dp)) }
                }
                Big(Icons.Rounded.Navigation, L.t("Park here"), true, Modifier.fillMaxWidth()) { engine.parkAt(p.n) }
            }
        }
    }
}

/** Parked at the car park picked on the way: where the car is, and the walk that's left. */
@Composable
internal fun ParkedPage(engine: NavEngine, p: NavEngine.Parked) {
    val spot = p.spot
    LaunchedEffect(p) {
        val way = if (spot.walk.size > 1) spot.walk else listOf(p.car, p.to.pos)
        engine.map.setParks(listOf(MapBinding.ParkLine(hex(tint(spot)), way)), listOf(MapBinding.ParkMark(p.car, spot.kind, 1, ""), MapBinding.ParkMark(p.to.pos, ParkSpot.FLAG, 0, "")), false)
    }
    // (the route's own end tidies the map a few seconds after arriving)
    var late by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { delay(4_600); late = 1 }
    OverMap(engine, { Words("P", 26.sp, Color.White) }, ParkBlue, L.t("Parked"), p.name + (if (p.saved) " · " + L.t("Saved") else ""), { engine.closeParked(false) },
        { t, b -> engine.fitDrive(spot.walk.filterIndexed { i, _ -> i % 4 == 0 } + listOf(p.car, p.to.pos), 0.2, t + 0.1, 0.2, b + 0.08) }, spot.walk.size * 2 + late) {
        val c = LocalVw.current
        Column(Modifier.padding(horizontal = 14.dp).fillMaxWidth().panel(10.dp, RoundedCornerShape(32.dp), c.surface.copy(alpha = 1f)).pointerInput(Unit) { detectTapGestures { } }.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(56.dp).background(ParkGreen.copy(alpha = 0.2f), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.DirectionsWalk, null, tint = ParkGreen.read(), modifier = Modifier.size(32.dp)) }
                Column(Modifier.padding(start = 13.dp)) {
                    Words(L.t("{0} min walk", spot.mins), 21.sp, c.text)
                    Words(L.t("{0} to {1}", Geo.fmtDist(spot.metres, engine.imperial), p.to.name), 14.5.sp, c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 13.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Big(Icons.Rounded.DirectionsWalk, L.t("Start walking"), true, Modifier.weight(1.4f), 26.dp, 9.dp) { engine.closeParked(true) }
                Big(Icons.Rounded.Check, L.t("Done"), false, Modifier.weight(1f), 9.dp, 26.dp) { engine.closeParked(false) }
            }
        }
    }
}

// ------------------------------------------------------------------ arrived

/** How the drive went, with the car's place and the drive kept at a tap; what else there is to do in a row under it. */
@Composable
internal fun ArrivedCard(engine: NavEngine, a: ArrivalInfo, modifier: Modifier = Modifier) {
    val c = LocalVw.current; val d = engine.drives; val k = if (engine.imperial) 2.23694 else 3.6
    Column(modifier.widthIn(max = 440.dp).fillMaxWidth().panel(12.dp, RoundedCornerShape(32.dp), c.surface.copy(alpha = 1f)).pointerInput(Unit) { detectTapGestures { } }.padding(13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(62.dp).background(ParkGreen, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Flag, null, tint = Color(0xFF06210F), modifier = Modifier.size(34.dp)) }
            Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
                Words(L.t("You've arrived"), 22.sp, c.text)
                Words(a.name + (if (a.side.isEmpty()) "" else " · " + L.t(if (a.side == "left") "On the left" else "On the right")), 14.5.sp, c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
            MorphBox(quiet(), 22.dp, Modifier.size(44.dp), { engine.dismissArrival() }) { Icon(BoldGlyphs.cross, L.t("Close"), tint = c.text, modifier = Modifier.size(20.dp).turning(it, 90f)) }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 11.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val g = gainLoss(); val gain = a.gain
            @Composable fun RowScope.tile(v: String, name: String, ink: Color, l: Dp, r: Dp) = Column(Modifier.weight(1f).height(58.dp).background(quiet(), RoundedCornerShape(l, r, r, l)), Arrangement.Center, Alignment.CenterHorizontally) {
                Words(v, 18.sp, ink); Words(name, 12.5.sp, c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold) }
            tile(Geo.fmtDur(a.secs), L.t("Driving time"), c.text, 21.dp, 8.dp)
            tile("${Math.round(a.avgMs * k)}", if (engine.imperial) "Ø mph" else "Ø km/h", c.text, 8.dp, if (gain == null) 21.dp else 8.dp)
            if (gain != null) tile((if (gain > 0) "+" else if (gain < 0) "−" else "±") + "%d:%02d".format(Math.abs(gain) / 60, Math.abs(gain) % 60), L.t("to plan"), if (gain > 0) g.gain.read() else if (gain < 0) g.loss.read() else c.text, 8.dp, 21.dp)
        }
        var kept by remember { mutableStateOf(false) }
        val id = d.ended
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            // (a demo drive didn't move the car)
            Big(if (kept) Icons.Rounded.Check else Icons.Rounded.LocalParking, if (kept) L.t("Saved") else L.t("Remember car"), true, Modifier.weight(1f), 26.dp, if (id != null) 9.dp else 26.dp) { if (engine.simMode == 0) engine.keepCar(); kept = true }
            if (id != null) Big(if (d.endedSaved) Icons.Rounded.Check else Icons.Rounded.Bookmark, if (d.endedSaved) L.t("Saved") else L.t("Save drive"), false, Modifier.weight(1f), 9.dp, 26.dp) { d.save(id, !d.endedSaved) }
        }
        Extras(engine, a)
    }
}

/** What the original card offers besides: look back, the nearest parking, your own route, the place, the way back. */
@Composable
private fun Extras(engine: NavEngine, a: ArrivalInfo) {
    val c = LocalVw.current; val d = engine.drives
    @Composable fun chip(text: String, tap: () -> Unit) = Box(Modifier.height(38.dp).clip(CircleShape).border(1.3.dp, c.text.copy(alpha = 0.16f), CircleShape).clickable { tap() }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) { Words(text, 14.sp, lerp(c.sub, c.text, 0.7f)) }
    Row(Modifier.padding(top = 9.dp).fillMaxWidth().clip(CircleShape).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        val id = d.ended
        if (id != null) chip(L.t("Look back")) { engine.dismissArrival(); if (engine.route != null) engine.endRoute(); d.show(id) }
        engine.arrivalParking?.let { pk -> chip("P " + pk.place.name.let { if (it == "Car park") L.t(it) else it } + " · " + Geo.fmtDist(pk.dist, engine.imperial)) { engine.dismissArrival(); engine.parkAt(pk, startNow = false) } }
        engine.finishedDrive?.let { f ->
            var naming by remember { mutableStateOf(false) }
            chip(L.t("Save as my route")) { naming = true }
            if (naming) SaveMyRouteDialog(f.suggested, onSave = { n -> naming = false; engine.saveMyRoute(n) }, onClose = { naming = false })
        }
        a.place?.let { p -> var fav by remember { mutableStateOf(engine.places.isFavourite(p)) }; chip(if (fav) L.t("Saved") else L.t("Save place")) { fav = engine.places.toggleFavourite(p) } }
        if (engine.tripFrom != null && engine.prefs.b(PreferenceKeys.ROUTEBACK, true)) chip(L.t("Route back")) { engine.routeBack() }
        a.fuelCost?.let { chip(formatMoney(engine.prefs, it)) { } }
    }
}
