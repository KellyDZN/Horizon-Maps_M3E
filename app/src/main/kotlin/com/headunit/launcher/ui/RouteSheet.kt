package com.headunit.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Clock
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.MapBinding
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Route
import com.headunit.launcher.RouteWeather
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Choosing a route on an upright phone: the map in a rounded frame, the weather on the way as pills to swipe through, and the routes
 * compared by whichever of them shows. Four designs (Settings > HUD): "1" the weather at four places and the routes as a list, "3" a
 * band of weather under a map that reaches the edges, "5" the weather on the map itself, "6" the routes side by side.
 */

internal fun routeLook(engine: NavEngine): String = engine.prefs.s(PreferenceKeys.ROUTE_LOOK, "1")

/** One route as shown: which it is, what it's called, its figures. */
private class Choice(val i: Int, val r: Route, val name: String, val good: Boolean, val cost: String, val wx: RouteWeather?,
                     /** The time, distance and delay left: the whole route's, or while driving what's still to go. */
                     val time: Double = r.time, val len: Double = r.len, val late: Double = r.delay,
                     /** While driving: whether it's the one picked, and picking it (null: the engine's own choice of a route before setting off). */
                     val on: Boolean? = null, val pick: (() -> Unit)? = null)

/** The colours of the routes to choose from, by their numbers, as on the map; null: the ones while driving. */
private val LocalHues = androidx.compose.runtime.staticCompositionLocalOf<List<Color>?> { null }
@Composable
private fun hueOf(x: Choice): Color? = LocalHues.current?.let { it[x.i % it.size] }

/** The colour of a kind of weather, dark enough to read on a light card. */
@Composable
private fun kindInk(kind: String) = hintLook(kind).tint.read()

@Composable
internal fun BoxScope.RouteSheet(engine: NavEngine, look: String, progress: Animatable<Float, AnimationVector1D>, part: String, setPart: (String) -> Unit, arriveBy: () -> Unit) {
    val deep = deepVw(LocalVw.current)
    val hues = remember(engine.routes, engine.active, deep) { engine.routeHues().map { Color(it) } }
    CompositionLocalProvider(LocalVw provides deep, LocalHues provides if (engine.routes.size > 1) hues else null) {
        val c = LocalVw.current
        val fill = c.surface.copy(alpha = 1f)
        val rs = engine.routes.take(3)
        val driving = engine.tripMode == "drive"
        val allWx = engine.routesWx
        val wx = rs.map { allWx[it] }
        val fastest = rs.indices.minByOrNull { rs[it].time } ?: 0
        val shortest = rs.indices.minByOrNull { rs[it].len } ?: 0
        // (the kinds are the same whichever route is picked, so the pills don't jump about)
        val kinds = remember(allWx, rs) { val l = wx.filterNotNull(); if (l.isEmpty()) emptyList() else RouteWeather.kinds(l) }
        val pager = rememberPagerState { kinds.size.coerceAtLeast(1) }
        val kind = kinds.getOrNull(pager.currentPage.coerceIn(0, (kinds.size - 1).coerceAtLeast(0)))
        // (looking through the weather holds the countdown, like opening any of the other choices)
        val swiping by remember { derivedStateOf { pager.isScrollInProgress } }
        LaunchedEffect(swiping) { if (swiping && part.isEmpty()) setPart("weather") }
        // back: closes what's open here first (the screen itself is closed by the map's own back, in ImmersiveNav)
        androidx.activity.compose.BackHandler(enabled = part == "more" || part == "fun") { setPart("") }
        val better = if (kind == null) -1 else RouteWeather.better(wx, fastest, kind)
        val ev = engine.prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV"
        val mpg = engine.prefs.s(if (ev) "evmpk" else "fuelmpg", "").toDoubleOrNull()?.takeIf { it > 0 }
        val ppl = pricePence(engine.prefs.s(if (ev) "evppk" else "fuelppl", ""), ev, engine.prefs)
        val scenic = engine.funOn
        val list = remember(rs, allWx, kind, better, mpg, ppl, scenic) {
            // two routes the same (the same minutes, the same distance give or take 1%, the same way): shown once
            val shown = rs.indices.filter { j -> (0 until j).none { i -> Math.round(rs[i].time / 60.0) == Math.round(rs[j].time / 60.0) &&
                Math.abs(rs[i].len - rs[j].len) <= rs[i].len * 0.01 && viaOf(rs[i]) == viaOf(rs[j]) } }
            val shorter = shortest != fastest && rs[fastest].len - rs[shortest].len > maxOf(200.0, rs[fastest].len * 0.02)
            // (scenic country roads on: the nicest to drive is the first)
            shown.sortedBy { if (scenic && rs[it].nice) -1 else if (it == fastest) 0 else if (it == better) 1 else 2 + it }.map { i ->
                val r = rs[i]
                val name = if (r.mine.isNotBlank()) L.t("Your route") else if (r.tuned) L.t("Adjusted") else if (r.nice) L.t("Driving fun") else if (i == fastest) L.t("Fastest")
                    else if (i == better) L.t(when (kind) { "ice" -> "Less slippery"; "snow" -> "Less snow"; "wind" -> "Less wind"; "thunder" -> "Less thunder"; else -> "Less rain" })
                    else if (r.noToll) L.t("No tolls") else if (r.mainRoads) L.t("Main roads") else if (r.simpler) L.t("Simplest")
                    else if (i == shortest && shorter) L.t("Shortest") else L.t("Alternative")
                Choice(i, r, name, i == better || r.nice || r.tuned, if (mpg == null || ppl == null) "" else formatMoney(engine.prefs, if (ev) r.len / 1609.344 / mpg * ppl / 100.0 else r.len / 1609.344 / mpg * 4.54609 * ppl / 100.0), wx[i])
            }
        }
        val leaveAt = if (engine.departAtMs > 0) engine.departAtMs else System.currentTimeMillis()
        val cur = rs.getOrNull(engine.active)
        val curWx = wx.getOrNull(engine.active)
        val points = remember(curWx, kinds) { curWx?.shown(kinds).orEmpty() }
        LaunchedEffect(points) { if (points.isNotEmpty()) engine.nameRoutePoints((points.drop(1).dropLast(1) + kinds.filter { (curWx?.chance(it) ?: 0) > 0 }.mapNotNull { curWx?.worst(it) }).distinct()) }
        RouteTags(engine, look, rs, list, curWx, points, kind, driving)

        // ---- the frame the map shows through: what it leaves clear is told to the map, which fits the routes into it
        var box by remember { mutableStateOf(Rect.Zero) }
        var hole by remember { mutableStateOf(Rect.Zero) }
        val dens = LocalDensity.current
        LaunchedEffect(box, hole, look) {
            if (box.height < 1f || hole.height < 1f) return@LaunchedEffect
            delay(60)
            val side = with(dens) { 34.dp.toPx() }
            val top = with(dens) { (if (look == "3") 92.dp else 30.dp).toPx() }
            val low = with(dens) { 48.dp.toPx() }
            engine.map.previewHole = doubleArrayOf((hole.left - box.left + side) / box.width.toDouble(), (hole.top - box.top + top) / box.height.toDouble(),
                (box.right - hole.right + side) / box.width.toDouble(), (box.bottom - hole.bottom + low) / box.height.toDouble())
            engine.refitPreview()
        }
        DisposableEffect(Unit) { onDispose { engine.map.previewHole = null; engine.showRouteTags(emptyList()) } }

        val screen = LocalConfiguration.current.screenHeightDp.dp
        val edge = look == "3"
        // how far the header and the panel are off the screen (1: gone). They slide in when the choice opens and out again when it's
        // closed, the map opening up between them; Android's back gesture pulls them part of the way along
        val away = remember { Animatable(if (AppLook.anim) 1f else 0f) }
        LaunchedEffect(Unit) { away.animateTo(0f, tween(340, easing = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f))) }
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        var going by remember { mutableStateOf(false) }
        var pulled by remember { mutableStateOf<Animatable<Float, AnimationVector1D>?>(null) }
        fun close() {
            if (going) return
            going = true
            if (!AppLook.anim) { engine.endRoute(); return }
            // (holds the countdown, so it can't set off half way out)
            setPart("weather")
            scope.launch {
                away.snapTo(maxOf(away.value, (pulled?.value ?: 0f) * 0.3f))
                away.animateTo(1f, tween(280, easing = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0f, 0.7f, 0.6f)))
                if (engine.previewing) engine.endRoute()
            }
        }
        pulled = rememberBackProgress(part != "more" && part != "fun" && !engine.flyingOver && engine.nearbyKind == null && engine.here == null && !engine.stopsEditor && engine.chain == null && !engine.chainBusy) { close() }
        fun off() = maxOf(away.value, (pulled?.value ?: 0f) * 0.3f)
        // (taps and drags on the panel stay there; in the frame they go to the map, which nothing in it may catch)
        val solid = Modifier.fillMaxWidth().pointerInput(Unit) { detectTapGestures { } }.background(fill)
        Column(Modifier.fillMaxSize().onGloballyPositioned { box = Rect(it.positionInRoot(), Size(it.size.width.toFloat(), it.size.height.toFloat())) }) {
            val buttons: @Composable RowScope.(Color) -> Unit = { back ->
                // (one pill in two halves)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    val on = part == "more"
                    MorphBox(if (on) c.accent else back, 24.dp, Modifier.size(54.dp, 48.dp), { setPart(if (on) "" else "more") }, endCorner = 8.dp) { Icon(BoldGlyphs.dots, L.t("More"), tint = if (on) accentInk(c) else c.text, modifier = Modifier.padding(start = 3.dp).size(25.dp).turning(it, 90f)) }
                    MorphBox(back, 8.dp, Modifier.size(54.dp, 48.dp), { close() }, endCorner = 24.dp) { Icon(BoldGlyphs.cross, L.t("Close"), tint = c.text, modifier = Modifier.padding(end = 3.dp).size(23.dp).turning(it, 90f)) }
                }
            }
            val title = engine.dest?.name.orEmpty()
            if (!edge) Row(Modifier.graphicsLayer { translationY = -size.height * 1.15f * off() }.then(solid).padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                    Words(title, 22.sp, c.text)
                    val sub = listOfNotNull(cur?.let { viaOf(it) }?.ifBlank { null }?.let { "via $it" }, list.firstOrNull { it.i == engine.active }?.cost?.ifBlank { null }?.let { "≈ $it" }).joinToString(" · ")
                    if (driving && sub.isNotEmpty()) Words(sub, 13.sp, c.sub, weight = FontWeight.Bold)
                }
                buttons(c.sub.copy(alpha = 0.16f).compositeOver(fill))
            }
            Box(Modifier.fillMaxWidth().weight(1f).drawBehind {
                val o = off()
                // (nothing of the frame is left once the header and the panel are clear of it)
                if (o > 0.98f) return@drawBehind
                val still = (1f - o * 2.2f).coerceIn(0f, 1f)
                val m = if (edge) 0f else 14.dp.toPx() * still; val r = CornerRadius((if (edge) 40.dp else 32.dp).toPx() * still)
                val p = Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(0f, 0f, size.width, size.height))
                    addRoundRect(if (edge) RoundRect(Rect(0f, 0f, size.width, size.height), CornerRadius.Zero, CornerRadius.Zero, r, r) else RoundRect(Rect(m, 0f, size.width - m, size.height), r))
                }
                drawPath(p, fill)
            }) {
                Box(Modifier.fillMaxSize().padding(horizontal = if (edge) 0.dp else 14.dp).onGloballyPositioned { hole = Rect(it.positionInRoot(), Size(it.size.width.toFloat(), it.size.height.toFloat())) })
                if (edge) Row(Modifier.graphicsLayer { translationY = -(size.height + 40.dp.toPx()) * off() }.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Box(Modifier.weight(1f)) { Box(Modifier.panel(6.dp, CircleShape, fill).height(48.dp).padding(horizontal = 19.dp), contentAlignment = Alignment.Center) { Words(title, 18.sp, c.text) } }
                    buttons(fill)
                }
                // (the routes are told apart by their colours alone; a tap on one takes it)
                if (driving && list.size > 1) Box(Modifier.align(Alignment.BottomStart).graphicsLayer { alpha = 1f - off() }.padding(start = if (edge) 24.dp else 26.dp, bottom = if (edge) 14.dp else 12.dp).background(fill.copy(alpha = 0.92f), CircleShape).padding(horizontal = 13.dp, vertical = 6.dp)) { Words(L.t("Tap a route to switch"), 12.5.sp, c.sub, weight = FontWeight.Bold) }
                MapboxPill(engine, Modifier.align(Alignment.BottomEnd).graphicsLayer { alpha = 1f - off() }.padding(end = if (edge) 24.dp else 26.dp, bottom = if (edge) 14.dp else 12.dp))
            }
            Column(Modifier.graphicsLayer { translationY = size.height * off() }.then(solid).heightIn(max = screen * (if (look == "5") 0.58f else 0.68f)).navigationBarsPadding().padding(start = 14.dp, end = 14.dp, top = 9.dp, bottom = 14.dp)) {
                Column(Modifier.weight(1f, fill = false).calmScroll(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (part == "more") RouteMore(engine) { setPart("") }
                    if (driving) {
                        // (the weather makes room for the scenic roads' options while they're open)
                        Reveal(part != "fun") { Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            if (points.isNotEmpty() && kind != null) {
                                if (look == "1") Places(engine, points, kind)
                                if (look == "3") Band(engine, points, kind)
                            }
                            if (kinds.isNotEmpty() && curWx != null) key(kinds) { Pills(engine, pager, kinds, curWx) }
                        } }
                        if (engine.funOffered) FunRow(engine, part == "fun") { setPart(if (it) "fun" else "") }
                        when (look) {
                            "5" -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(4.dp)) { list.forEachIndexed { n, x -> key(x.r) { SmallColumn(engine, x, n, list.size, leaveAt) } } }
                            "6" -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(4.dp)) { list.forEachIndexed { n, x -> key(x.r) { TallColumn(engine, x, n, list.size, leaveAt, kind) } } }
                            else -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { list.forEachIndexed { n, x -> key(x.r) { Line(engine, x, n, list.size, leaveAt, kind) } } }
                        }
                        // (other ways for just a part of the route picked)
                        PieceCards(engine)
                        // the rest there may be to say about the route picked: its stops, a lorry's limits, zones, the battery
                        if (cur != null) {
                            val stops = remember(cur, engine.via, engine.departAtMs) { engine.previewStopEtas(cur, leaveAt) }
                            stops.forEach { s -> Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Words(s.place.name, 14.sp, c.text, Modifier.weight(1f)); Figure(BoldGlyphs.flag, s.arrive, c.text); Words(Geo.fmtDist(s.dist, engine.imperial), 14.sp, c.sub, Modifier.padding(start = 12.dp))
                            } }
                            LorryBadge(cur); LorryCheck(engine, cur)
                        }
                        ZonesRow(engine)
                        if (ev) EvRow(engine)
                    } else ModeLine(engine)
                }
                Column(Modifier.padding(top = 9.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    if (driving) Extras(engine, part, setPart, arriveBy)
                    Go(engine, progress, cur, leaveAt)
                }
            }
        }
    }
}

/**
 * The other routes while driving (the Routes button), on an upright phone: the same designs as for choosing a route before setting off,
 * in a sheet over the map. Tapping a route shows it on the map; the button at the bottom takes it.
 */
@Composable
internal fun LiveRoutes(engine: NavEngine, look: String) {
    val deep = deepVw(LocalVw.current)
    val alts = engine.liveAlts
    val mine = engine.route ?: return
    val picked = engine.altPicked
    val at = alts.indexOfFirst { it === picked }
    // (the arrival time moves on by the second: whole minutes are enough here)
    val left by remember(engine) { derivedStateOf { Math.round((engine.eta?.secs ?: 0.0) / 60.0) * 60.0 } }
    val dist by remember(engine) { derivedStateOf { Math.round((engine.eta?.dist ?: 0.0) / 100.0) * 100.0 } }
    val late by remember(engine) { derivedStateOf { (engine.eta?.delayMin ?: 0) * 60.0 } }
    LaunchedEffect(mine, alts, left > 0) { if (left > 0) engine.loadLiveWeather(alts) }
    val allWx = engine.routesWx
    val rs = remember(mine, alts) { listOf(mine) + alts.map { it.route } }
    val wx = rs.map { allWx[it] }
    val kinds = remember(allWx, rs) { val l = wx.filterNotNull(); if (l.isEmpty()) emptyList() else RouteWeather.kinds(l) }
    val pager = rememberPagerState { kinds.size.coerceAtLeast(1) }
    val kind = kinds.getOrNull(pager.currentPage.coerceIn(0, (kinds.size - 1).coerceAtLeast(0)))
    val list = remember(rs, allWx, at, left, dist, late, L.locale) {
        listOf(Choice(0, mine, L.t("Your route"), false, "", wx[0], left, dist, late, at < 0) { engine.chooseAlt(-1) }) + alts.mapIndexed { i, a ->
            // (what's left of yours up to where it turns off, then the rest of its own)
            val split = a.route.cum.getOrNull(a.divIdx) ?: 0.0
            val far = ((dist - (mine.len - a.divergeOff)).coerceAtLeast(0.0) + (a.route.len - split)).coerceAtLeast(0.0)
            val name = if (a.diffMin < 0) L.t("{0} min faster", -a.diffMin) else if (a.diffMin > 0) L.t("{0} min slower", a.diffMin) else L.t("Same time")
            Choice(i + 1, a.route, name, a.diffMin < 0, "", wx[i + 1], left + a.diffMin * 60.0, far, a.route.delay, i == at) { engine.chooseAlt(i) }
        }
    }
    val cur = list.getOrNull(at + 1) ?: list[0]
    // (your own route's time goes on what's still ahead of you)
    val ahead = remember(mine, alts) { mine.pts.drop(mine.cum.indexOfFirst { it >= mine.len - dist }.coerceIn(0, (mine.pts.size - 2).coerceAtLeast(0))) }
    val points = remember(cur.wx, kinds) { cur.wx?.shown(kinds).orEmpty() }
    LaunchedEffect(points) { if (points.isNotEmpty()) engine.nameRoutePoints((points.drop(1).dropLast(1) + kinds.filter { (cur.wx?.chance(it) ?: 0) > 0 }.mapNotNull { cur.wx?.worst(it) }).distinct()) }

    // the sheet slides in, and out again before the map goes back to the drive; Android's back gesture pulls it along
    val away = remember { Animatable(if (AppLook.anim) 1f else 0f) }
    LaunchedEffect(Unit) { away.animateTo(0f, tween(340, easing = androidx.compose.animation.core.CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f))) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    var going by remember { mutableStateOf(false) }
    fun leave(then: () -> Unit) {
        if (going) return
        going = true
        scope.launch { if (AppLook.anim) away.animateTo(1f, tween(230, easing = androidx.compose.animation.core.CubicBezierEasing(0.4f, 0f, 0.7f, 0.6f))); then() }
    }
    val back = rememberBackProgress(!going) { leave { engine.closeAlternatives() } }
    // each route's time stands on the map itself, instead of the cards beside the lines
    DisposableEffect(Unit) { engine.map.hideAltCards(true); onDispose { engine.map.hideAltCards(false); if (engine.stopShownAt == null) engine.showRouteTags(emptyList()) } }

    CompositionLocalProvider(LocalVw provides deep) {
        val c = LocalVw.current
        RouteTags(engine, look, rs, list, cur.wx, points, kind, !going, ahead)
        SheetCard(Modifier.fillMaxWidth().graphicsLayer { translationY = size.height * maxOf(away.value, back.value * 0.3f) }, up = {}, down = { leave { engine.closeAlternatives() } }) {
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 10.dp), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                    Words(L.t("Routes"), 24.sp, c.text)
                    val via = viaOf(cur.r)
                    if (via.isNotEmpty()) Words("via $via", 13.sp, c.sub, weight = FontWeight.Bold)
                }
                MorphBox(c.sub.copy(alpha = 0.16f).compositeOver(c.surface.copy(alpha = 1f)), 24.dp, Modifier.size(54.dp, 48.dp), { leave { engine.closeAlternatives() } }) { Icon(BoldGlyphs.cross, L.t("Close"), tint = c.text, modifier = Modifier.size(23.dp).turning(it, 90f)) }
            }
            Column(Modifier.fillMaxWidth().heightIn(max = LocalConfiguration.current.screenHeightDp.dp * 0.42f).calmScroll(), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (points.isNotEmpty() && kind != null) {
                    if (look == "1") Places(engine, points, kind)
                    if (look == "3") Band(engine, points, kind)
                }
                if (kinds.isNotEmpty() && cur.wx != null) key(kinds) { Pills(engine, pager, kinds, cur.wx) }
                val now = System.currentTimeMillis()
                when (look) {
                    "5" -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(4.dp)) { list.forEachIndexed { n, x -> key(x.r) { SmallColumn(engine, x, n, list.size, now) } } }
                    "6" -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(4.dp)) { list.forEachIndexed { n, x -> key(x.r) { TallColumn(engine, x, n, list.size, now, kind) } } }
                    else -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { list.forEachIndexed { n, x -> key(x.r) { Line(engine, x, n, list.size, now, kind) } } }
                }
                if (alts.isEmpty()) Box(Modifier.fillMaxWidth().height(54.dp).background(c.tile, RoundedCornerShape(26.dp)), contentAlignment = Alignment.Center) {
                    Words(if (engine.altSearching) L.t("Looking for other routes…") else L.t("No other routes right now"), 14.5.sp, c.sub)
                }
            }
            val ink = accentInk(c)
            MorphBox(c.accent, 30.dp, Modifier.padding(top = 10.dp).fillMaxWidth().height(60.dp), { if (at < 0) leave { engine.closeAlternatives() } else leave { engine.liveAlts.indexOfFirst { it === engine.altPicked }.let { if (it >= 0) engine.switchToAlt(it) else engine.closeAlternatives() } } }) { p ->
                Row(Modifier.fillMaxSize().padding(start = 20.dp, end = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(if (at < 0) Icons.Rounded.Navigation else BoldGlyphs.route, null, tint = ink, modifier = Modifier.size(27.dp).turning(p))
                    Words(if (at < 0) L.t("Back to the drive") else L.t("Switch"), 20.sp, ink, Modifier.weight(1f).padding(horizontal = 10.dp))
                    val on = if (ink.luminance() > 0.5f) Color(0xFF14162A) else Color.White
                    Box(Modifier.height(42.dp).background(ink, RoundedCornerShape(21.dp, 21.dp, 21.dp, 21.dp)).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) { Figure(BoldGlyphs.flag, arrives(cur, System.currentTimeMillis()), on, 16, if (ink.luminance() > 0.5f) on else c.accent) }
                }
            }
        }
    }
}

/** What's written on the map: each route's time, or in design 5 the weather along the one picked. */
@Composable
private fun RouteTags(engine: NavEngine, look: String, rs: List<Route>, list: List<Choice>, curWx: RouteWeather?, points: List<RouteWeather.Point>, kind: String?, driving: Boolean, own: List<com.headunit.launcher.LL>? = null) {
    val c = LocalVw.current
    var spots by remember { mutableStateOf<Pair<List<Route>, List<com.headunit.launcher.LL?>>?>(null) }
    LaunchedEffect(rs) { spots = rs to withContext(Dispatchers.Default) { RouteWeather.spots(rs.mapIndexed { i, r -> if (i == 0 && own != null) own else r.pts }) } }
    val fill = c.surface.copy(alpha = 1f)
    val f = isImperial(engine.prefs)
    val pieces = if (own == null) pieceTags(engine) else emptyList()
    LaunchedEffect(look, spots, list, points, kind, engine.active, driving, engine.nearbyKind, fill, pieces) {
        // (choosing before setting off: nothing over the routes, their colours are on the cards; design 5 is the weather on the map)
        if (!driving || (own == null && look != "5")) { engine.showRouteTags(emptyList()); return@LaunchedEffect }
        val card = fill.toArgb(); val ink = c.text.toArgb(); val dark = 0xFF14162A.toInt()
        val sp = spots?.takeIf { it.first === rs || it.first == rs }?.second
        val tags = ArrayList<NavEngine.RouteTag>()
        if (look == "5" && curWx != null && kind != null) {
            val worst = curWx.worst(kind)?.takeIf { it.chance(kind) >= 10 }
            for (p in (points + listOfNotNull(worst)).distinct()) {
                if (p === worst) tags += NavEngine.RouteTag(-1, p.pos, MapBinding.PinLook("tag", kind, (if (RouteWeather.guess(kind)) "~" else "") + "${p.chance(kind)} %" + much(p, kind, f).let { if (it.isEmpty()) "" else " · $it" }, hintLook(kind).tint.toArgb(), dark, card, true), true)
                else tags += NavEngine.RouteTag(-1, p.pos, MapBinding.PinLook("tag", skySign(p), degrees(p.temp, f), card, ink, card, false), false)
            }
        } else if (sp != null) for (x in list) {
            val at = sp.getOrNull(x.i) ?: continue
            val on = x.on ?: (x.i == engine.active)
            tags += NavEngine.RouteTag(x.i, at, MapBinding.PinLook("tag", "", Geo.fmtDur(x.time), if (on) c.accent.toArgb() else if (x.good) Good.toArgb() else card,
                if (on) accentInk(c).toArgb() else if (x.good) dark else ink, card, on), on)
        }
        engine.showRouteTags(tags + pieces)
    }
}

/** How much falls at [p] of [kind] in an hour, "" for next to nothing or for ice and wind. */
private fun much(p: RouteWeather.Point?, kind: String, f: Boolean): String {
    if (p == null) return ""
    val snow = kind == "snow"; val v = if (snow) p.cm else if (kind == "rain" || kind == "thunder") p.mm else 0.0
    return if (v < 0.1) "" else fallen(v, snow, f)
}
/** The most of it on the whole way. */
private fun most(w: RouteWeather, kind: String, f: Boolean) = much(w.points.maxByOrNull { if (kind == "snow") it.cm else it.mm }, kind, f)

private fun skySign(p: RouteWeather.Point) = when {
    p.code in 71..77 || p.code in 85..86 -> "snow"
    p.code >= 95 -> "thunder"
    p.code >= 51 -> "rain"
    p.code <= 1 -> if (p.day) "sun" else "moon"
    else -> "cloud"
}

/** The pills, one kind of weather each, a swipe apart. */
@Composable
private fun Pills(engine: NavEngine, state: PagerState, kinds: List<String>, w: RouteWeather) {
    val c = LocalVw.current
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            HorizontalPager(state, pageSpacing = 14.dp) { i ->
                val k = kinds.getOrNull(i) ?: return@HorizontalPager
                val p = w.worst(k)
                val n = w.chance(k)
                val town = p?.let { engine.wxTowns[it.cell] }.orEmpty()
                val time = p?.let { Clock.hm(it.atMs) }.orEmpty()
                val where = if (n < 10 || p == null) L.t("The whole way") else if (town.isEmpty()) L.t("Around {0}", time) else L.t("Near {0}, around {1}", town, time)
                HintPill(k, n, RouteWeather.guess(k), where + (if (n < 10) "" else most(w, k, isImperial(engine.prefs)).let { if (it.isEmpty()) "" else " · $it/h" }), Modifier.fillMaxWidth())
            }
        if (kinds.size > 1) Row(Modifier.fillMaxWidth(), Arrangement.Center) {
            for (i in kinds.indices) {
                val on = i == state.currentPage
                Box(Modifier.padding(horizontal = 2.5.dp).size(if (on) 20.dp else 7.dp, 7.dp).background(if (on) c.accent else c.sub.copy(alpha = 0.4f), CircleShape))
            }
        }
    }
}

@Composable
private fun placeName(engine: NavEngine, points: List<RouteWeather.Point>, i: Int) = when (i) {
    0 -> L.t("Start")
    points.size - 1 -> L.t("Destination")
    else -> if (LocalSampleDesign.current != null) (if (i == 1) "Kassel" else "Fulda") else engine.wxTowns[points[i].cell].orEmpty()
}

private fun ends(i: Int, n: Int, out: Dp, inner: Dp) = RoundedCornerShape(if (i == 0) out else inner, if (i == n - 1) out else inner, if (i == n - 1) out else inner, if (i == 0) out else inner)

/** Design 1: four places on the way, each with its weather when you're there. */
@Composable
private fun Places(engine: NavEngine, points: List<RouteWeather.Point>, kind: String) {
    val c = LocalVw.current
    val f = isImperial(engine.prefs)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        points.forEachIndexed { i, p ->
            Column(Modifier.weight(1f).height(106.dp).background(c.tile, ends(i, points.size, 24.dp, 9.dp)).padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Words(placeName(engine, points, i).ifEmpty { "–" }, 11.5.sp, c.sub)
                Icon(skyIcon(p.code, p.day), null, tint = skyTint(p.code, p.day).read(), modifier = Modifier.padding(vertical = 1.dp).size(24.dp))
                Words(degrees(p.temp, f), 15.sp, c.text)
                val n = p.chance(kind)
                if (n >= 10) Words((if (RouteWeather.guess(kind)) "~" else "") + "$n %", 11.5.sp, kindInk(kind)) else Words(Clock.hm(p.atMs), 11.5.sp, c.text)
                val fall = much(p, if (p.cm >= 0.1) "snow" else "rain", f)
                Words(fall.ifEmpty { "–" }, 11.5.sp, if (fall.isEmpty()) c.sub else kindInk(if (p.cm >= 0.1) "snow" else "rain"))
            }
        }
    }
}

/** Design 3: the way as a band, its worst stretch for the weather in view lit up. */
@Composable
private fun Band(engine: NavEngine, points: List<RouteWeather.Point>, kind: String) {
    val c = LocalVw.current
    val f = isImperial(engine.prefs)
    val worst = points.indices.maxByOrNull { points[it].chance(kind) }?.takeIf { points[it].chance(kind) >= 10 }
    val tint = hintLook(kind).tint
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            points.forEachIndexed { i, p ->
                val on = i == worst
                val sky = skyTint(p.code, p.day)
                val back by androidx.compose.animation.animateColorAsState(if (on) tint else sky.copy(alpha = 0.16f).compositeOver(c.surface.copy(alpha = 1f)), label = "band")
                Row(Modifier.weight(1f).height(46.dp).background(back, ends(i, points.size, 23.dp, 7.dp)), Arrangement.Center, Alignment.CenterVertically) {
                    Icon(if (on) hintLook(kind).icon else skyIcon(p.code, p.day), null, tint = if (on) Color(0xFF14162A) else sky.read(), modifier = Modifier.size(22.dp))
                    Words(degrees(p.temp, f), 16.sp, if (on) Color(0xFF14162A) else c.text, Modifier.padding(start = 5.dp))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            points.forEachIndexed { i, p ->
                val name = if (i == 0 || i == points.size - 1) "" else placeName(engine, points, i)
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { Words(listOf(name, Clock.hm(p.atMs)).filter { it.isNotEmpty() }.joinToString(" "), 11.5.sp, if (i == worst) kindInk(kind) else c.sub) }
            }
        }
    }
}

/** A small bold sign with its figure. */
@Composable
private fun Figure(icon: ImageVector, text: String, color: Color, size: Int = 14, sign: Color = color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = sign, modifier = Modifier.size((size + 2).dp))
        Words(text, size.sp, color, Modifier.padding(start = 6.dp))
    }
}

@Composable
private fun nameInk(x: Choice, on: Boolean): Color {
    val c = LocalVw.current
    hueOf(x)?.let { return if (on) it.read() else c.sub }
    return if (x.good) (if (c.surface.luminance() > 0.5f) Color(0xFF1E8E3E) else Good) else if (on) c.accent else c.sub
}

@Composable
private fun picked() = LocalVw.current.let { it.accent.copy(alpha = 0.26f).compositeOver(it.surface.copy(alpha = 1f)) }

/** A drive's length for a narrow card: "6:22 h", or minutes. */
private fun short(secs: Double): String { val m = Math.round(secs / 60.0); return if (m < 60) Geo.fmtDur(secs) else "%d:%02d h".format(java.util.Locale.US, m / 60, m % 60) }

private fun arrives(x: Choice, leaveAt: Long) = Clock.hm(leaveAt + (x.time * 1000).toLong())

/** Name, and what there is to warn of: a queue or tolls. */
@Composable
private fun NameLine(x: Choice, on: Boolean, tight: Boolean = false) {
    val late = Math.round(x.late / 60.0).toInt()
    // (a narrow card: the name, or in its place the minutes in traffic, as there's no room for both)
    if (tight && late >= 1) {
        val ink = if (late >= 10) Bad else Warn
        Row(verticalAlignment = Alignment.CenterVertically) {
            hueOf(x)?.let { Box(Modifier.padding(end = 7.dp).size(if (on) 15.dp else 9.dp, 9.dp).background(it, CircleShape)) }
            Icon(BoldGlyphs.car, null, tint = ink, modifier = Modifier.padding(end = 4.dp).size(15.dp))
            Words(L.t("+{0} min", late), 12.5.sp, ink)
        }
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        hueOf(x)?.let { Box(Modifier.padding(end = 6.dp).size(if (on) 15.dp else 9.dp, 9.dp).background(it, CircleShape)) }
        Words(x.name, 12.5.sp, nameInk(x, on), Modifier.weight(1f, fill = false))
        val more = listOf(if (late >= 1) L.t("+{0} min traffic", late) else "", if (x.r.toll) L.t("Tolls") else "").filter { it.isNotEmpty() }.joinToString(" · ")
        if (more.isNotEmpty()) Words(" · $more", 12.5.sp, if (late >= 10) Bad else Warn)
    }
}

/** Designs 1 and 3: a route as a row. */
@Composable
private fun Line(engine: NavEngine, x: Choice, n: Int, all: Int, leaveAt: Long, kind: String?) {
    val c = LocalVw.current
    val on = x.on ?: (x.i == engine.active)
    val back by androidx.compose.animation.animateColorAsState(if (on) picked() else c.tile, label = "route")
    val top = if (n == 0) 26.dp else 9.dp; val low = if (n == all - 1) 26.dp else 9.dp
    val joy = engine.prefs.b(PreferenceKeys.FUN_POINTS, true) && x.r.joy >= 0.0
    // (a narrow phone: the sign of the weather goes, so the ring has room beside it)
    val tight = joy && LocalConfiguration.current.screenWidthDp < 400
    Column(Modifier.glides().fillMaxWidth().clip(RoundedCornerShape(top, top, low, low)).background(back).clickable { x.pick?.invoke() ?: engine.selectRoute(x.i) }.padding(start = 18.dp, end = if (joy) 9.dp else 12.dp, top = 5.dp, bottom = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(if (joy) 116.dp else 128.dp).padding(end = 6.dp), verticalArrangement = Arrangement.spacedBy((-4).dp)) {
                NameLine(x, on)
                Words(Geo.fmtDur(x.time), (if (on) 24 else 21).sp, c.text)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                Figure(BoldGlyphs.flag, arrives(x, leaveAt), c.text, 15)
                Figure(BoldGlyphs.route, Geo.fmtDist(x.len, engine.imperial), c.sub, 15)
            }
            if (kind != null && x.wx != null) {
                val h = hintLook(kind)
                Row(Modifier.height(36.dp).background(if (on) h.tint else h.tint.copy(alpha = 0.16f), CircleShape).padding(start = 8.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    val ink = if (on) Color(0xFF14162A) else h.tint.read()
                    if (!tight) Icon(h.icon, h.name, tint = ink, modifier = Modifier.size(20.dp))
                    val fall = most(x.wx, kind, isImperial(engine.prefs))
                    Column(Modifier.padding(start = 4.dp), verticalArrangement = Arrangement.spacedBy((-5).dp)) {
                        Words((if (RouteWeather.guess(kind)) "~" else "") + "${x.wx.chance(kind)} %", (if (fall.isNotEmpty()) 13.5f else if (joy) 14f else 15f).sp, ink)
                        if (fall.isNotEmpty()) Words(fall, 11.sp, ink)
                    }
                }
            }
            if (joy) JoyRing(x.r, 44.dp, Modifier.padding(start = 7.dp))
        }
        if (joy) JoyStrip(x.r, Modifier.padding(top = 5.dp, bottom = 4.dp, end = 5.dp))
    }
}

/** Design 5: a route as a small column. */
@Composable
private fun RowScope.SmallColumn(engine: NavEngine, x: Choice, n: Int, all: Int, leaveAt: Long) {
    val c = LocalVw.current
    val on = x.on ?: (x.i == engine.active)
    val back by androidx.compose.animation.animateColorAsState(if (on) picked() else c.tile, label = "route")
    val joy = engine.prefs.b(PreferenceKeys.FUN_POINTS, true) && x.r.joy >= 0.0
    Column(Modifier.weight(if (on) 1.15f else 1f).glides().fillMaxHeight().clip(if (on) RoundedCornerShape(28.dp) else ends(n, all, 28.dp, 11.dp)).background(back).clickable { x.pick?.invoke() ?: engine.selectRoute(x.i) }.padding(horizontal = 7.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        // (two routes: the ring stands beside the time; three: there's only room for it under it)
        val beside = joy && all < 3
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Column(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.CenterHorizontally) {
                NameLine(x, on, true)
                Words(short(x.time), (if (on) 21 else 18).sp, c.text)
                Figure(BoldGlyphs.flag, arrives(x, leaveAt), c.text, 14)
                Words(Geo.fmtDist(x.len, engine.imperial), 12.5.sp, c.sub)
            }
            if (beside) JoyRing(x.r, 44.dp)
        }
        if (joy && !beside) JoyRing(x.r, 38.dp, Modifier.padding(top = 5.dp))
        if (joy) JoyStrip(x.r, Modifier.padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 2.dp))
    }
}

/** Design 6: a route as a column of joined tiles, to compare with the ones beside it. */
@Composable
private fun RowScope.TallColumn(engine: NavEngine, x: Choice, n: Int, all: Int, leaveAt: Long, kind: String?) {
    val c = LocalVw.current
    val on = x.on ?: (x.i == engine.active)
    val back by androidx.compose.animation.animateColorAsState(if (on) picked() else c.tile, label = "route")
    val shape = if (on) RoundedCornerShape(30.dp) else ends(n, all, 30.dp, 11.dp)
    val tile = if (on) c.surface.copy(alpha = 0.45f) else c.surface.copy(alpha = 1f)
    val joy = engine.prefs.b(PreferenceKeys.FUN_POINTS, true) && x.r.joy >= 0.0
    Column(Modifier.weight(1f).glides().fillMaxHeight().clip(shape).background(back).then(if (on) Modifier.border3(hueOf(x) ?: c.accent, 30.dp) else Modifier).clickable { x.pick?.invoke() ?: engine.selectRoute(x.i) }.padding(start = 9.dp, end = 9.dp, top = 12.dp, bottom = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        val beside = joy && all < 3
        Row(Modifier.padding(bottom = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Column(Modifier.weight(1f, fill = false), horizontalAlignment = Alignment.CenterHorizontally) {
                NameLine(x, on, true)
                Words(short(x.time), 21.sp, c.text)
            }
            if (beside) JoyRing(x.r, 46.dp)
        }
        if (joy && !beside) JoyRing(x.r, 40.dp, Modifier.padding(bottom = 4.dp))
        @Composable fun cell(h: Dp, top: Dp, low: Dp, body: @Composable () -> Unit) = Box(Modifier.fillMaxWidth().height(h).background(tile, RoundedCornerShape(top, top, low, low)), contentAlignment = Alignment.Center) { body() }
        val wet = kind != null && x.wx != null
        if (joy) cell(24.dp, 17.dp, 7.dp) { JoyStrip(x.r, Modifier.padding(horizontal = 11.dp)) }
        cell(40.dp, if (joy) 7.dp else 17.dp, 7.dp) { Figure(BoldGlyphs.flag, arrives(x, leaveAt), c.text, 16, c.accent) }
        cell(34.dp, 7.dp, if (!wet && x.cost.isEmpty()) 18.dp else 7.dp) { Figure(BoldGlyphs.route, Geo.fmtDist(x.len, engine.imperial), c.text, 13, c.sub) }
        if (x.cost.isNotEmpty()) cell(34.dp, 7.dp, if (wet) 7.dp else 18.dp) { Figure(BoldGlyphs.fuel, x.cost, c.text, 13, Color(0xFFFFB020)) }
        if (kind != null && x.wx != null) {
            val h = hintLook(kind); val p = x.wx.chance(kind)
            Box(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(7.dp, 7.dp, 20.dp, 20.dp)).drawBehind { drawRect(h.tint.copy(alpha = 0.16f)); drawRect(h.tint.copy(alpha = 0.4f), size = Size(size.width * p / 100f, size.height)) }, contentAlignment = Alignment.Center) {
                val fall = most(x.wx, kind, isImperial(engine.prefs))
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((-3).dp)) {
                    Figure(h.icon, (if (RouteWeather.guess(kind)) "~" else "") + "$p %", c.text, 15, h.tint.read())
                    if (fall.isNotEmpty()) Words(fall, 11.sp, c.text)
                }
            }
        }
    }
}

private fun Modifier.border3(color: Color, corner: Dp) = drawBehind {
    val w = 3.dp.toPx()
    drawRoundRect(color, androidx.compose.ui.geometry.Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(corner.toPx() - w / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(w))
}

/** The walking or cycling route in place of the driving ones. */
@Composable
private fun ModeLine(engine: NavEngine) {
    val c = LocalVw.current
    val bike = engine.tripMode == "cycle"
    val r = engine.modeRoute
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(picked()).padding(horizontal = 18.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Words(L.t(if (bike) "Cycle" else "Walk"), 12.5.sp, c.accent)
            Words(if (r == null) "…" else Geo.fmtDur(r.len / engine.modeSpeed(bike)), 26.sp, c.text)
        }
        if (r == null) Words(L.t(if (bike) "Finding a cycling route…" else "Finding a walking route…"), 13.sp, c.sub, weight = FontWeight.Bold)
        else Column {
            Figure(BoldGlyphs.flag, Clock.hm(System.currentTimeMillis() + (r.len / engine.modeSpeed(bike) * 1000).toLong()), c.text, 15)
            Figure(BoldGlyphs.route, Geo.fmtDist(r.len, engine.imperial), c.sub, 15)
        }
    }
}

/** When to leave, and stops: two buttons, each opening a sheet of its own. */
@Composable
private fun Extras(engine: NavEngine, part: String, setPart: (String) -> Unit, leave: () -> Unit) {
    val c = LocalVw.current
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        @Composable fun RowScope.button(icon: ImageVector, text: String, first: Boolean) {
            val on = if (first) engine.departAtMs > 0 else engine.via.isNotEmpty()
            MorphBox(if (on) picked() else c.tile, if (first) 23.dp else 9.dp, Modifier.weight(1f).height(46.dp), { if (part.isNotEmpty()) setPart(""); if (first) leave() else engine.stopsEditor = true }, endCorner = if (first) 9.dp else 23.dp) { p ->
                Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, tint = c.accent, modifier = Modifier.size(20.dp).turning(p))
                    Words(text, 14.sp, c.text, Modifier.padding(start = 8.dp))
                }
            }
        }
        button(BoldGlyphs.clock, L.t("Leave") + " · " + if (engine.departAtMs > 0) Clock.hm(engine.departAtMs) else L.t("Now"), true)
        button(BoldGlyphs.plus, if (engine.via.isEmpty()) L.t("+ Stop").removePrefix("+").trim() else engine.via.joinToString(" › ") { it.name }, false)
    }
}

/** Go, filling up as the countdown runs, with the arrival time in it; the other ways to travel beside it. */
@Composable
private fun Go(engine: NavEngine, progress: Animatable<Float, AnimationVector1D>, cur: Route?, leaveAt: Long) {
    val c = LocalVw.current
    val mode = engine.tripMode
    val hasFix by remember { derivedStateOf { engine.fix != null } }
    val to = engine.dest?.pos
    val phone = remember { engine.onPhone() }
    val ok = phone && !engine.stopMode && engine.via.isEmpty()
    val walk = remember(to, hasFix) { to?.let { engine.walkEstimateSecs(it) } }
    val bike = remember(to, hasFix) { to?.let { engine.walkEstimateSecs(it, bike = true) } }
    val others = buildList {
        if (mode != "drive") add(Triple("drive", Icons.Rounded.DirectionsCar, "Drive"))
        if (mode != "walk" && ok && walk != null) add(Triple("walk", Icons.Rounded.DirectionsWalk, "Walk"))
        if (mode != "cycle" && ok && bike != null) add(Triple("cycle", Icons.Rounded.DirectionsBike, "Cycle"))
    }
    val ink = accentInk(c)
    val base = c.surface.copy(alpha = 1f)
    val driving = mode == "drive"
    val ready = driving || engine.modeRoute != null
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        MorphBox(if (driving || !ready) c.accent.copy(alpha = 0.62f).compositeOver(base) else c.accent, 30.dp, Modifier.weight(1f).height(60.dp), { if (driving) engine.beginNavigation() else if (ready) engine.startMode() }, endCorner = if (others.isEmpty()) 30.dp else 11.dp) { p ->
            // (the countdown is read only while drawing)
            Row(Modifier.fillMaxSize().drawBehind { if (driving) drawRect(c.accent, size = Size(size.width * progress.value, size.height)) }.padding(start = 20.dp, end = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (mode == "walk") Icons.Rounded.DirectionsWalk else if (mode == "cycle") Icons.Rounded.DirectionsBike else Icons.Rounded.Navigation, null, tint = ink, modifier = Modifier.size(27.dp).turning(p))
                Words(L.t("Go"), 21.sp, ink, Modifier.weight(1f).padding(horizontal = 10.dp))
                if (driving && cur != null) Row(Modifier.height(42.dp).background(ink, RoundedCornerShape(21.dp, 9.dp, 9.dp, 21.dp)).padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Figure(BoldGlyphs.flag, Clock.hm(leaveAt + (cur.time * 1000).toLong()), if (ink.luminance() > 0.5f) Color(0xFF14162A) else Color.White, 16, if (ink.luminance() > 0.5f) Color(0xFF14162A) else c.accent)
                }
            }
        }
        others.forEachIndexed { i, (id, icon, name) ->
            MorphBox(c.sub.copy(alpha = 0.16f).compositeOver(base), 11.dp, Modifier.size(60.dp), { engine.pickMode(id) }, endCorner = if (i == others.size - 1) 30.dp else 11.dp) { p -> Icon(icon, L.t(name), tint = c.accent, modifier = Modifier.size(28.dp).turning(p)) }
        }
    }
}

// ---- examples for the settings ----

/** Choosing a route in design [look], with three routes on a slippery day. */
@Composable
internal fun BoxScope.RouteSample(engine: NavEngine, look: String) {
    val at = remember { com.headunit.launcher.LL(51.0, 9.0) }
    val now = remember { System.currentTimeMillis() }
    fun wx(ice: Int) = RouteWeather(listOf(Triple(4.0, 3, 0), Triple(-2.0, 73, ice), Triple(1.0, 61, ice / 3), Triple(6.0, 1, 0)).mapIndexed { i, (t, code, p) ->
        RouteWeather.Point(i / 3.0, at, now + i * 3_600_000L, t, code, true, mapOf("ice" to p)) })
    val list = remember(L.locale) {
        fun route(km: Double, min: Int, late: Int) = Route(listOf(at, at), doubleArrayOf(0.0, km * 1000), emptyList(), km * 1000, min * 60.0, late * 60.0)
        // (each with its points and the kinds of road along it, as shares of the way)
        fun Route.rated(points: Double, vararg way: Pair<Int, Double>): Route { var a = 0.0; joy = points; parts = way.map { (k, s) -> com.headunit.launcher.RoadPart(a * len, (a + s) * len, k).also { a += s } }; return this }
        listOf(Choice(0, route(212.0, 134, 0).rated(3.1, 0 to 0.15, 1 to 0.25, 0 to 0.1, 2 to 0.35, 1 to 0.15), L.t("Fastest"), false, "", wx(70)),
            Choice(1, route(228.0, 146, 0).rated(8.6, 0 to 0.2, 1 to 0.03, 0 to 0.4, 1 to 0.03, 0 to 0.34), L.t("Driving fun"), true, "", wx(15)),
            Choice(2, route(198.0, 151, 12).rated(5.4, 0 to 0.3, 1 to 0.15, 0 to 0.4, 1 to 0.15), L.t("Shortest"), false, "", wx(55)))
    }
    CompositionLocalProvider(LocalVw provides deepVw(LocalVw.current), LocalSampleDesign provides look) {
        val c = LocalVw.current
        val fill = c.surface.copy(alpha = 1f)
        val points = list[0].wx!!.points
        MapGround()
        if (look == "stock") {
            // (the app's own: a plain card over the map)
            Column(Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth().background(fill, RoundedCornerShape(26.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Words("Kassel", 21.sp, c.text)
                for (x in list) Row(Modifier.fillMaxWidth().background(if (x.i == 0) picked() else c.tile, RoundedCornerShape(16.dp)).padding(horizontal = 15.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Words(Geo.fmtDur(x.r.time), 19.sp, c.text); Words(x.name, 13.sp, c.sub) }
                    Words(Geo.fmtDist(x.r.len, engine.imperial), 15.sp, c.sub)
                }
                Box(Modifier.fillMaxWidth().height(52.dp).background(c.accent, CircleShape), contentAlignment = Alignment.Center) { Words(L.t("Go"), 19.sp, accentInk(c)) }
            }
            return@CompositionLocalProvider
        }
        val edge = look == "3"
        Column(Modifier.fillMaxSize()) {
            if (!edge) Box(Modifier.fillMaxWidth().background(fill).padding(start = 18.dp, top = 16.dp, bottom = 10.dp)) { Words("Kassel", 22.sp, c.text) }
            Box(Modifier.fillMaxWidth().weight(1f).drawBehind {
                val m = if (edge) 0f else 14.dp.toPx(); val r = CornerRadius((if (edge) 40.dp else 32.dp).toPx())
                drawPath(Path().apply {
                    fillType = PathFillType.EvenOdd
                    addRect(Rect(0f, 0f, size.width, size.height))
                    addRoundRect(if (edge) RoundRect(Rect(0f, 0f, size.width, size.height), CornerRadius.Zero, CornerRadius.Zero, r, r) else RoundRect(Rect(m, 0f, size.width - m, size.height), r))
                }, fill)
            }) {
                if (edge) Box(Modifier.padding(14.dp).background(fill, CircleShape).padding(horizontal = 19.dp, vertical = 11.dp)) { Words("Kassel", 18.sp, c.text) }
                if (look == "5") for ((i, p) in points.withIndex()) {
                    val icy = i == 1
                    Row(Modifier.align(listOf(Alignment.BottomCenter, Alignment.Center, Alignment.TopCenter, Alignment.TopEnd)[i]).padding(horizontal = 34.dp, vertical = 14.dp).background(if (icy) hintLook("ice").tint else fill, CircleShape).padding(horizontal = 11.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (icy) hintLook("ice").icon else skyIcon(p.code, p.day), null, tint = if (icy) Color(0xFF14162A) else skyTint(p.code, p.day).read(), modifier = Modifier.size(21.dp))
                        Words(if (icy) "~70 %" else degrees(p.temp, false), 15.sp, if (icy) Color(0xFF14162A) else c.text, Modifier.padding(start = 5.dp))
                    }
                }
            }
            Column(Modifier.fillMaxWidth().background(fill).padding(start = 14.dp, end = 14.dp, top = 9.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                if (look == "1") Places(engine, points, "ice")
                if (look == "3") Band(engine, points, "ice")
                HintPill("ice", 70, true, L.t("Near {0}, around {1}", "Kassel", Clock.hm(now + 3_600_000L)), Modifier.fillMaxWidth())
                when (look) {
                    "5" -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(4.dp)) { list.forEachIndexed { n, x -> key(x.r) { SmallColumn(engine, x, n, list.size, now) } } }
                    "6" -> Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(4.dp)) { list.forEachIndexed { n, x -> TallColumn(engine, x, n, list.size, now, "ice") } }
                    else -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) { list.forEachIndexed { n, x -> Line(engine, x, n, list.size, now, "ice") } }
                }
                Box(Modifier.fillMaxWidth().height(56.dp).background(c.accent, CircleShape).padding(horizontal = 22.dp), contentAlignment = Alignment.CenterStart) { Words(L.t("Go"), 21.sp, accentInk(c)) }
            }
        }
    }
}
