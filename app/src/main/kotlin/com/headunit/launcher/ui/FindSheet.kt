package com.headunit.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.FindPolicy
import com.headunit.launcher.FuelFinder
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys

/*
 * The places found by Fuel, Parking, Toilets and the like on an upright screen: a sheet along the bottom in one of five designs
 * (Settings > HUD), each with pins to match on the map (NavEngine.findLooks). It shows the places along a route (engine.chain) or
 * near you (engine.nearby) in the same way.
 */

/** The kinds of place near you that have this sheet; your own places, tracks and services keep their list, which has folders and filters. */
internal val FIND_KINDS = setOf("fuel", "charging", "food", "coffee", "parking", "lorrypark", "toilets", "shops")

/** One place found, whichever search it came from. */
private class Hit(val id: String, val name: String, val where: String, val near: String, val cents: Double?, val unit: String, val mins: Int, val plus: Boolean, val dist: Double,
                  val note: String, val free: String, val pick: () -> Unit, val go: () -> Unit) {
    val time: String get() = if (mins < 0) "" else L.t(if (plus) "+{0} min" else "{0} min", mins)
}

private fun minutes(secs: Double) = if (secs < 0) -1 else Math.max(1, Math.round(secs / 60.0).toInt())

/** What the places found are of: the sign and its colour. */
internal fun findSign(kind: String): Pair<ImageVector, Color> = when (kind) {
    "fuel" -> BoldGlyphs.fuel to Color(0xFFFFB020); "charging" -> BoldGlyphs.charger to Color(0xFF34C759); "parking", "lorrypark" -> BoldGlyphs.parking to Color(0xFF6AA5FF)
    "toilets" -> BoldGlyphs.toilets to Color(0xFF5BD0E0); "coffee" -> BoldGlyphs.cafe to Color(0xFFB58CFF); "food" -> BoldGlyphs.food to Color(0xFFFF8A5C); "shops" -> BoldGlyphs.shop to Color(0xFFFF8A5C)
    "rain" -> BoldGlyphs.drop to Color(0xFF5BB8FF); "ice" -> BoldGlyphs.flake to Color(0xFFA9D6FF); "snow" -> BoldGlyphs.flake to Color(0xFFE8EEFF)
    "thunder" -> BoldGlyphs.bolt to Color(0xFFC9B8FF); "wind" -> BoldGlyphs.wind to Color(0xFFFFB74D); "cloud" -> BoldGlyphs.cloud to Color(0xFFCFD6EA)
    "sun" -> BoldGlyphs.sun to Color(0xFFFFC53D); "moon" -> BoldGlyphs.moon to Color(0xFF8AB4F8)
    // (what's ahead on the route, on the pin that shows where it is)
    "camera", "avg" -> BoldGlyphs.camera to Color(0xFFFF7A7C); "works" -> BoldGlyphs.works to Color(0xFFFFA45C); "closed" -> BoldGlyphs.closed to Color(0xFFFF7A7C)
    "accident", "incident" -> BoldGlyphs.warn to Color(0xFFFFC05C); "jam" -> BoldGlyphs.jam to Color(0xFFFF7A7C); "services" -> BoldGlyphs.cafe to Color(0xFF8AB4F8)
    else -> BoldGlyphs.mark to Color(0xFF8AB4F8)
}

/** A price as on a station's board: the last digit of a price in euros small and raised. */
@Composable
private fun Price(h: Hit, size: TextUnit, color: Color, modifier: Modifier = Modifier) {
    val cents = h.cents ?: return
    val text = buildAnnotatedString {
        if (h.unit == "€") {
            val s = String.format(L.locale, "%.3f", cents / 100.0)
            append(s.dropLast(1))
            withStyle(SpanStyle(fontSize = 0.62.em, baselineShift = BaselineShift(0.45f))) { append(s.takeLast(1)) }
            append(" €")
        } else append(com.headunit.launcher.fmtFuelPrice(cents, h.unit))
    }
    Text(text, color = color, maxLines = 1, softWrap = false, modifier = modifier, style = TextStyle(fontFamily = AppFont, fontSize = size, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"))
}

@Composable
private fun lateInk() = if (LocalVw.current.surface.luminance() > 0.5f) Color(0xFFB26A00) else Color(0xFFFFB74D)
@Composable
private fun goodInk() = if (LocalVw.current.surface.luminance() > 0.5f) Color(0xFF1E8E3E) else Good

private class Sort(val id: String, val name: String)

@Composable
internal fun FindSheet(engine: NavEngine, modifier: Modifier) {
    val view = engine.chain
    val onRoute = view != null || engine.chainBusy
    val kind = if (onRoute) engine.chainKind() else engine.nearbyKind ?: ""
    val look = findLook(engine)
    val imperial = engine.imperial
    // where they're listed from, as one kind of row
    val hits: List<Hit> = if (view != null) remember(view, engine.chainSort, imperial) {
        engine.chainSorted().mapIndexed { i, s ->
            val far = Geo.fmtDist(if (view.forStop) s.ahead else if (s.road >= 0) s.road else s.dist, imperial)
            val near = if (view.forStop) L.t("{0} ahead", far) else far
            val (road, area) = roadOf(s.place)
            val aside = if (!view.forStop) area else if (s.off in 0.0..150.0) L.t("just off your route") else L.t("{0} off your route", Geo.fmtDist(s.off, imperial))
            val detour = view.forStop || engine.chainSort == "route"
            Hit("$i ${s.place.pos.lat},${s.place.pos.lon}", if (view.forStop) s.place.name else road, listOf(near, aside).filter { it.isNotBlank() }.joinToString(" · "), near, s.price, s.unit,
                minutes(if (detour) s.detour else s.secs), detour, if (view.forStop) s.ahead else s.dist, s.chargerExtra, s.chargerFree, { engine.selectChain(s) },
                { if (view.forStop) engine.chainAddStop(s) else engine.chainGo(s) })
        }
    } else {
        val adding = engine.stopMode || engine.route != null
        remember(engine.nearby, imperial, adding) {
            engine.nearby.mapIndexed { i, n ->
                val far = Geo.fmtDist(n.dist, imperial)
                val near = if (n.ahead) L.t("{0} ahead", far) else far
                Hit("$i ${n.place.pos.lat},${n.place.pos.lon}", n.place.name, listOf(near, if (kind == "fuel") n.place.sub else n.extra).filter { it.isNotBlank() }.joinToString(" · "), near,
                    n.price, n.unit, n.detourMin, true, n.dist, if (kind == "fuel") "" else "", n.free, { engine.selectNearby(i) }, { if (adding) engine.addStop(n.place) else engine.startRoute(n.place) })
            }
        }
    }
    val sel = (if (view != null) engine.chainSorted().indexOfFirst { it === engine.chainSel } else engine.nearbySel).coerceIn(0, (hits.size - 1).coerceAtLeast(0))
    val stops = if (view != null) view.forStop else engine.stopMode || engine.route != null
    val priced = hits.any { it.cents != null }
    val sorts = if (view != null && view.forStop) listOfNotNull(Sort("route", L.t("Detour")), if (priced) Sort("cheap", L.t("Price")) else null, Sort("soon", L.t("Soonest")), Sort("near", L.t("Nearest")))
        else if (view != null) listOfNotNull(if (view.spots.any { it.secs >= 0 }) Sort("quick", L.t("Quickest")) else null, Sort("near", L.t("Nearest")), if (view.spots.any { it.detour >= 0 }) Sort("route", L.t("Detour")) else null)
        else listOfNotNull(if (hits.any { it.mins >= 0 }) Sort("detour", L.t("Detour")) else null, Sort("near", L.t("Nearest")), if (priced) Sort("cheap", L.t("Price")) else null)
    val sorted = if (view != null) engine.chainSort else engine.nearbySort.let { s -> if (sorts.any { it.id == s }) s else "near" }
    fun sortBy(id: String) { if (view != null) engine.sortChainBy(id) else engine.changeNearbySort(id) }
    // (the line along the route reads best in the order you pass them, the price board by price: only as it opens)
    LaunchedEffect(view?.centre) {
        if (view == null || !view.forStop) return@LaunchedEffect
        if (look == "3" && engine.chainSort == "route") engine.sortChainBy("soon")
        if (look == "5" && priced && engine.chainSort == "route") engine.sortChainBy("cheap")
    }
    var small by remember { mutableStateOf(false) }
    fun back() { if (onRoute) engine.closeChain(back = true) else engine.clearNearby(back = true) }
    BackHandler { back() }

    SheetCard(modifier, up = { small = false }, down = { small = true }) {
        val c = LocalVw.current
        val (sign, tint) = findSign(kind)
        val busy = if (onRoute) view == null else engine.nearbyBusy
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            MorphBox(c.tile, 25.dp, Modifier.size(50.dp), { back() }) { p -> BoldIcon(BoldSign.DOWN, c.text, 27.dp, L.t("Back"), Modifier.graphicsLayer { rotationZ = 90f; translationX = -4.dp.toPx() * p.value }) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                Words(view?.name ?: if (onRoute) L.t("Add a stop") else findTitle(kind), 21.sp, c.text)
                val fuel = if (priced) FuelFinder.fuelName(engine.prefs.s(PreferenceKeys.FUEL_TYPE, "E10")) else if (kind == "charging") engine.chargerFilterText() else ""
                val count = if (hits.isEmpty()) "" else if (stops && (view != null || engine.nearby.any { it.ahead })) L.t("{0} along your route", hits.size) else L.t("{0} nearby", hits.size)
                Words(listOf(count, fuel).filter { it.isNotBlank() }.joinToString(" · "), 13.sp, c.sub, weight = FontWeight.Bold)
            }
            if (busy) CircularProgressIndicator(Modifier.size(26.dp), color = c.accent, strokeWidth = 3.dp)
            // (one place at a time: the order as one button that steps through them)
            else if (look == "2" && sorts.size > 1 && !small) {
                val i = sorts.indexOfFirst { it.id == sorted }.coerceAtLeast(0)
                MorphBox(c.tile, 22.dp, Modifier.height(44.dp), { sortBy(sorts[(i + 1) % sorts.size].id) }) { p ->
                    Row(Modifier.padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Words(sorts[i].name, 14.sp, c.text)
                        BoldIcon(BoldSign.DOWN, c.accent, 16.dp, null, Modifier.graphicsLayer { translationY = 3.dp.toPx() * p.value })
                    }
                }
            }
        }
        if (hits.isEmpty()) return@SheetCard
        val low = hits.mapNotNull { it.cents }.minOrNull()
        val add = if (stops) L.t("Add as a stop") else L.t("Go")
        val face = Look2(sign, tint, low, add, stops)
        val grow = if (AppLook.anim) expandVertically(spring(0.85f, 450f)) + fadeIn(tween(180)) else EnterTransition.None
        val shrink = if (AppLook.anim) shrinkVertically(spring(0.9f, 500f)) + fadeOut(tween(110)) else ExitTransition.None
        // swiped down: just the one picked, with its button
        AnimatedVisibility(small, enter = grow, exit = shrink) { Box(Modifier.padding(top = 11.dp)) { OneRow(hits[sel], face, RoundedCornerShape(26.dp), true, button = true) { hits[sel].go() } } }
        AnimatedVisibility(!small, Modifier.weight(1f, fill = false), enter = grow, exit = shrink) {
            Column(Modifier.padding(top = 11.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                if (sorts.size > 1 && look != "2" && look != "4") SortRow(sorts, sorted) { sortBy(it) }
                when (look) {
                    "2" -> key(sorted, hits.size) { Carousel(hits, sel, face) }
                    "3" -> AlongLine(hits, sel, face, Modifier.weight(1f, fill = false))
                    "4" -> BestFirst(hits, sel, face, Modifier.weight(1f, fill = false))
                    "5" -> Board(hits, sel, face, Modifier.weight(1f, fill = false))
                    else -> Rows(hits, sel, face, Modifier.weight(1f, fill = false))
                }
                if (hits.any { it.cents != null && it.unit == "p" }) Words(L.t("Prices: Fuel Finder (gov.uk)"), 12.sp, c.sub, weight = FontWeight.Bold)
            }
        }
    }
}

/** What every row of a list shares: the sign, its colour, the lowest price and the button's words. */
private class Look2(val sign: ImageVector, val tint: Color, val low: Double?, val add: String, val stops: Boolean)

/** The design picked in Settings: "1" to "5", or "stock". */
internal fun findLook(engine: NavEngine): String = engine.prefs.s(PreferenceKeys.FIND_LOOK, "1")

private fun findTitle(kind: String) = when (kind) {
    "fuel" -> L.t("Fuel"); "charging" -> L.t("Charging points"); "food" -> L.t("Food"); "coffee" -> L.t("Coffee"); "toilets" -> L.t("Toilets"); "lorrypark" -> L.t("Lorry parks"); "shops" -> L.t("Shops"); else -> L.t("Parking")
}

private fun ends(i: Int, n: Int): RoundedCornerShape { val a = if (i == 0) 26.dp else 8.dp; val b = if (i == n - 1) 26.dp else 8.dp; return RoundedCornerShape(a, a, b, b) }

@Composable
private fun SortRow(sorts: List<Sort>, on: String, pick: (String) -> Unit) {
    val c = LocalVw.current
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        sorts.forEachIndexed { i, s ->
            val fill by animateColorAsState(if (s.id == on) c.accent else c.tile, if (AppLook.anim) tween(200) else snap(), label = "sort")
            val round by animateFloatAsState(if (s.id == on) 1f else 0f, if (AppLook.anim) spring(0.6f, 420f) else snap(), label = "round")
            fun side(end: Boolean): Dp = if (end) 22.dp else (8 + 14 * round.coerceIn(0f, 1f)).dp
            MorphBox(fill, side(i == 0), Modifier.weight(1f).height(44.dp), { pick(s.id) }, endCorner = side(i == sorts.size - 1)) {
                Words(s.name, (if (s.name.length <= 9) 14f else 11.5f).sp, if (s.id == on) accentInk(c) else c.text, Modifier.padding(horizontal = 5.dp))
            }
        }
    }
}

@Composable
private fun picked(): Color { val c = LocalVw.current; return c.accent.copy(alpha = 0.22f).compositeOver(c.surface.copy(alpha = 1f)) }

@Composable
private fun SignDot(f: Look2, size: Dp, on: Boolean) {
    val c = LocalVw.current
    val base = c.sub.copy(alpha = 0.18f).compositeOver(c.tile.compositeOver(c.surface.copy(alpha = 1f)))
    val round by animateFloatAsState(if (on) 0.36f else 0.5f, if (AppLook.anim) spring(0.5f, 420f) else snap(), label = "sign")
    Box(Modifier.size(size).clip(RoundedCornerShape(size * round.coerceIn(0.2f, 0.5f))).background(if (on) f.tint else base), contentAlignment = Alignment.Center) {
        Icon(f.sign, null, tint = if (on) Color(0xFF14162A) else if (c.surface.luminance() > 0.5f) lerp(f.tint, Color.Black, 0.35f) else f.tint, modifier = Modifier.size(size * 0.6f))
    }
}

/** What stands at the end of a row: the price with the time under it, or the time alone. */
@Composable
private fun Worth(h: Hit, f: Look2, big: TextUnit) {
    val c = LocalVw.current
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy((-2).dp)) {
        if (h.cents != null) Price(h, big, if (f.low != null && h.cents <= f.low) goodInk() else c.text)
        if (h.time.isNotEmpty()) Words(h.time, if (h.cents != null) 13.sp else big, if (h.plus) lateInk() else c.text)
    }
}

@Composable
private fun Notes(h: Hit) {
    if (h.note.isNotBlank()) Words(h.note, 13.sp, LocalVw.current.sub, weight = FontWeight.Bold)
    if (h.free.isNotBlank()) Words(h.free, 13.sp, if (h.free.startsWith("0 of")) Bad else if (h.free.startsWith("No")) LocalVw.current.sub else goodInk())
}

@Composable
private fun OneRow(h: Hit, f: Look2, shape: RoundedCornerShape, on: Boolean, button: Boolean = false, fill: Color? = null, onClick: () -> Unit) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().pressClick(onClick).clip(shape).background(fill ?: if (on) picked() else c.tile).padding(start = 11.dp, end = if (button) 7.dp else 15.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        SignDot(f, 42.dp, on)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
            Words(h.name, 17.sp, c.text)
            Words(h.where, 13.sp, c.sub, weight = FontWeight.Bold)
            Notes(h)
        }
        Worth(h, f, 18.sp)
        if (button) MorphBox(c.accent, 25.dp, Modifier.padding(start = 11.dp).size(50.dp), h.go) { p -> GoIcon(f, 24.dp, Modifier.turning(p, if (f.stops) 90f else 16f)) }
    }
}

@Composable
private fun GoIcon(f: Look2, size: Dp, modifier: Modifier = Modifier) {
    Icon(if (f.stops) BoldGlyphs.plus else Icons.Rounded.Navigation, f.add, tint = accentInk(LocalVw.current), modifier = Modifier.size(size).then(modifier))
}

@Composable
private fun GoButton(h: Hit, f: Look2, modifier: Modifier = Modifier, text: String = f.add) {
    val c = LocalVw.current
    MorphBox(c.accent, 26.dp, modifier.fillMaxWidth().height(52.dp), h.go) { p ->
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            GoIcon(f, 22.dp, Modifier.turning(p, if (f.stops) 90f else 16f))
            Words(text, 17.sp, accentInk(c))
        }
    }
}

// ---- design 1: a list, the one picked opened out with its button ----
@Composable
private fun Rows(hits: List<Hit>, sel: Int, f: Look2, modifier: Modifier) {
    val state = rememberLazyListState()
    LaunchedEffect(sel, hits) { try { state.animateScrollToItem(sel) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { } }
    LazyColumn(modifier.clip(RoundedCornerShape(26.dp)), state, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        itemsIndexed(hits, key = { _, h -> h.id }) { i, h ->
            val on = i == sel
            Column(Modifier.fillMaxWidth().clip(if (on) RoundedCornerShape(26.dp) else ends(i, hits.size)).background(if (on) picked() else Color.Transparent)) {
                OneRow(h, f, if (on) RoundedCornerShape(26.dp) else ends(i, hits.size), on, fill = if (on) Color.Transparent else null) { h.pick() }
                AnimatedVisibility(on, enter = if (AppLook.anim) expandVertically(spring(0.8f, 450f)) + fadeIn() else EnterTransition.None, exit = if (AppLook.anim) shrinkVertically(spring(0.9f, 500f)) + fadeOut() else ExitTransition.None) {
                    GoButton(h, f, Modifier.padding(start = 9.dp, end = 9.dp, bottom = 9.dp))
                }
            }
        }
    }
}

// ---- design 2: one at a time, swiped sideways ----
@Composable
private fun Carousel(hits: List<Hit>, sel: Int, f: Look2) {
    val c = LocalVw.current
    val state = rememberPagerState(sel) { hits.size }
    val now by rememberUpdatedState(sel)
    val list by rememberUpdatedState(hits)
    // (a swipe picks the place it stops at; a pin tapped on the map brings its card)
    LaunchedEffect(state.settledPage) { if (state.settledPage != now) list.getOrNull(state.settledPage)?.pick?.invoke() }
    LaunchedEffect(sel) { if (sel != state.currentPage) { if (AppLook.anim) state.animateScrollToPage(sel) else state.scrollToPage(sel) } }
    Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
        HorizontalPager(state, contentPadding = androidx.compose.foundation.layout.PaddingValues(end = if (hits.size > 1) 34.dp else 0.dp), pageSpacing = 8.dp) { i ->
            val h = hits.getOrNull(i) ?: return@HorizontalPager
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(c.tile).padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SignDot(f, 52.dp, true)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                        Words(h.name, 20.sp, c.text)
                        Words(h.where.substringAfter(" · ", ""), 13.sp, c.sub, weight = FontWeight.Bold)
                        Notes(h)
                    }
                    if (h.cents != null) Price(h, 25.sp, if (f.low != null && h.cents <= f.low) goodInk() else c.text)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    val tone = c.sub.copy(alpha = 0.14f).compositeOver(c.tile.compositeOver(c.surface.copy(alpha = 1f)))
                    val both = h.time.isNotEmpty()
                    Box(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(23.dp, if (both) 8.dp else 23.dp, if (both) 8.dp else 23.dp, 23.dp)).background(tone), contentAlignment = Alignment.Center) { Words(h.near, 15.sp, c.text, Modifier.padding(horizontal = 10.dp)) }
                    if (both) Box(Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(8.dp, 23.dp, 23.dp, 8.dp)).background(tone), contentAlignment = Alignment.Center) { Words(h.time, 15.sp, if (h.plus) lateInk() else c.text) }
                }
                GoButton(h, f)
            }
        }
        if (hits.size > 1) Row(Modifier.fillMaxWidth().height(12.dp), Arrangement.Center, Alignment.CenterVertically) {
            if (hits.size <= 10) for (i in hits.indices) {
                val w by animateFloatAsState(if (i == state.currentPage) 22f else 8f, if (AppLook.anim) spring(0.6f, 400f) else snap(), label = "dot")
                Box(Modifier.padding(horizontal = 3.dp).size(w.coerceAtLeast(4f).dp, 8.dp).background(if (i == state.currentPage) c.accent else c.sub.copy(alpha = 0.4f), CircleShape))
            } else Words("${state.currentPage + 1} / ${hits.size}", 12.sp, c.sub)
        }
    }
}

// ---- design 3: numbered along a line, as on the map ----
@Composable
private fun AlongLine(hits: List<Hit>, sel: Int, f: Look2, modifier: Modifier) {
    val c = LocalVw.current
    val state = rememberLazyListState()
    LaunchedEffect(sel, hits) { try { state.animateScrollToItem(sel) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { } }
    val road = Color(0xFF0CC0FF)
    LazyColumn(modifier, state) {
        itemsIndexed(hits, key = { _, h -> h.id }) { i, h ->
            val on = i == sel
            Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(48.dp).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Column(Modifier.fillMaxHeight()) {
                        Box(Modifier.width(8.dp).weight(1f).background(if (i == 0) Color.Transparent else road))
                        Box(Modifier.width(8.dp).weight(1f).background(if (i == hits.size - 1) Color.Transparent else road))
                    }
                    val s by animateFloatAsState(if (on) 42f else 31f, if (AppLook.anim) spring(0.5f, 420f) else snap(), label = "no")
                    Box(Modifier.size(s.coerceAtLeast(20f).dp).background(if (on) c.accent else c.surface.copy(alpha = 1f), CircleShape).border(3.dp, if (on) c.text else c.accent, CircleShape), contentAlignment = Alignment.Center) {
                        Words("${i + 1}", (if (on) 18 else 14).sp, if (on) accentInk(c) else c.accent)
                    }
                }
                Row(Modifier.weight(1f).padding(start = 8.dp, top = 3.dp, bottom = 3.dp).pressClick { h.pick() }.clip(RoundedCornerShape(24.dp)).background(if (on) picked() else c.tile)
                    .padding(start = 16.dp, end = if (on) 8.dp else 15.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                        Words(h.name, 16.sp, c.text)
                        Words(h.near + if (h.cents != null && h.time.isNotEmpty()) " · " + h.time else "", 13.sp, c.sub, weight = FontWeight.Bold)
                        Notes(h)
                    }
                    if (h.cents != null) Price(h, 18.sp, if (f.low != null && h.cents <= f.low) goodInk() else c.text, Modifier.padding(start = 8.dp))
                    else if (h.time.isNotEmpty()) Words(h.time, 17.sp, if (h.plus) lateInk() else c.text, Modifier.padding(start = 8.dp))
                    if (on) MorphBox(c.accent, 25.dp, Modifier.padding(start = 10.dp).size(50.dp), h.go) { p -> GoIcon(f, 24.dp, Modifier.turning(p, if (f.stops) 90f else 16f)) }
                }
            }
        }
    }
}

// ---- design 4: the best two as big tiles, the rest under them ----
@Composable
private fun BestFirst(hits: List<Hit>, sel: Int, f: Look2, modifier: Modifier) {
    val c = LocalVw.current
    val best = remember(hits) { FindPolicy.best(hits.map { FindPolicy.Item(it.cents, it.mins, it.dist) }) }
    val rest = remember(hits, best) { hits.indices.filter { i -> best.none { it.index == i } } }
    val state = rememberLazyListState()
    val at = rest.indexOf(sel)
    LaunchedEffect(at) { if (at >= 0) try { state.animateScrollToItem(at + 1) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { } }
    LazyColumn(modifier.clip(RoundedCornerShape(28.dp)), state, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        item {
            Row(Modifier.padding(bottom = 5.dp).height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                best.forEachIndexed { n, b ->
                    val h = hits[b.index]
                    val tone = if (n == 0) goodInk() else c.accent
                    val l = if (n == 0) 28.dp else 9.dp; val r = if (n == best.size - 1) 28.dp else 9.dp
                    Column(Modifier.weight(1f).fillMaxHeight().pressClick { h.pick() }.clip(RoundedCornerShape(l, r, r, l)).background(tone.copy(alpha = if (sel == b.index) 0.26f else 0.14f).compositeOver(c.surface.copy(alpha = 1f)))
                        .padding(14.dp), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Words(when (b.why) { "cheap" -> L.t("Cheapest"); "quick" -> if (h.plus) L.t("Least detour") else L.t("Quickest"); else -> L.t("Nearest") }, 13.sp, tone)
                        Words(h.name, 19.sp, c.text)
                        if (h.cents != null) Price(h, 23.sp, tone) else Words(h.time.ifEmpty { h.near }, 22.sp, tone)
                        Words(if (h.cents != null && h.time.isNotEmpty()) h.near + " · " + h.time else h.where, 13.sp, c.sub, weight = FontWeight.Bold)
                        Notes(h)
                        Box(Modifier.weight(1f))
                        MorphBox(tone, 22.dp, Modifier.padding(top = 6.dp).fillMaxWidth().height(44.dp), h.go) { p ->
                            val ink = inkOn(tone)
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(if (f.stops) BoldGlyphs.plus else Icons.Rounded.Navigation, null, tint = ink, modifier = Modifier.size(19.dp).turning(p, if (f.stops) 90f else 16f))
                                Words(if (f.stops) L.t("Add") else L.t("Go"), 15.sp, ink)
                            }
                        }
                    }
                }
            }
        }
        itemsIndexed(rest, key = { _, i -> hits[i].id }) { n, i -> OneRow(hits[i], f, ends(n, rest.size), i == sel, button = i == sel) { hits[i].pick() } }
    }
}

// ---- design 5: a price board ----
@Composable
private fun Board(hits: List<Hit>, sel: Int, f: Look2, modifier: Modifier) {
    val c = LocalVw.current
    val state = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    LaunchedEffect(sel, hits) { try { state.animateScrollToItem(sel) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { } }
    LazyVerticalGrid(GridCells.Fixed(2), modifier.clip(RoundedCornerShape(30.dp)), state, horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        items(hits.size, key = { hits[it].id }) { i ->
            val h = hits[i]; val on = i == sel
            val fill by animateColorAsState(if (on) c.accent else c.tile, if (AppLook.anim) tween(200) else snap(), label = "tile")
            val ink = if (on) accentInk(c) else c.text
            val low = !on && h.cents != null && f.low != null && h.cents <= f.low
            Column(Modifier.pressClick { h.pick() }.clip(RoundedCornerShape(if (on) 26.dp else 9.dp)).background(fill).padding(horizontal = 15.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Words(h.name, 15.sp, ink)
                if (h.cents != null) Price(h, 27.sp, if (low) goodInk() else ink) else Words(h.time.ifEmpty { h.near }, 25.sp, ink)
                Words(if (h.cents != null || h.time.isEmpty()) listOf(h.near, h.time).filter { it.isNotEmpty() }.joinToString(" · ") else h.near, 13.sp, ink.copy(alpha = 0.78f), weight = FontWeight.Bold)
                if (h.free.isNotBlank()) Words(h.free, 13.sp, ink)
            }
        }
    }
    GoButton(hits[sel], f)
}

// ---- examples for the settings ----

/** The list of places found in design [look], with three filling stations. */
@Composable
internal fun FindSample(look: String) {
    val hits = remember(L.locale) {
        listOf(Triple("Aral", 2800.0, 200.9), Triple("Shell", 11_000.0, 203.9), Triple("Avia", 16_000.0, 198.9), Triple("Esso", 21_000.0, 204.9)).mapIndexed { i, (n, far, price) ->
            val near = L.t("{0} ahead", Geo.fmtDist(far, false))
            Hit("s$i", n, near + " · " + L.t("just off your route"), near, price, "€", if (i == 0) 1 else 2, true, far, "", "", {}, {})
        }
    }
    CompositionLocalProvider(LocalVw provides deepVw(LocalVw.current)) {
        val c = LocalVw.current
        val (sign, tint) = findSign("fuel")
        val f = Look2(sign, tint, 198.9, L.t("Add as a stop"), true)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(36.dp)).background(c.surface.copy(alpha = 1f)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) { SignDot(f, 46.dp, true); Words(L.t("Fuel"), 22.sp, c.text, Modifier.padding(start = 12.dp)) }
            if (look != "2" && look != "4" && look != "stock") SortRow(listOf(Sort("a", L.t("Detour")), Sort("b", L.t("Price")), Sort("c", L.t("Nearest"))), "a") { }
            when (look) {
                "2" -> Carousel(hits, 0, f)
                "3" -> AlongLine(hits, 0, f, Modifier.weight(1f, fill = false))
                "4" -> BestFirst(hits, 0, f, Modifier.weight(1f, fill = false))
                "5" -> Board(hits, 0, f, Modifier.weight(1f, fill = false))
                "stock" -> for (h in hits.take(3)) Row(Modifier.fillMaxWidth().background(c.tile, RoundedCornerShape(16.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) { Words(h.name, 17.sp, c.text, weight = FontWeight.Medium); Words(h.near, 13.sp, c.sub, weight = FontWeight.Medium) }
                    Price(h, 17.sp, c.text)
                }
                else -> Rows(hits.take(3), 0, f, Modifier.weight(1f, fill = false))
            }
        }
    }
}
