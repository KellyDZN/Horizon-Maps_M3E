package com.headunit.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.headunit.launcher.AppLook
import com.headunit.launcher.Clock
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Place
import com.headunit.launcher.PreferenceKeys
import kotlinx.coroutines.delay

private const val MAX_STOPS = 8

/** Within a list, a row's corners: big at the very top and bottom, small in between. */
private fun corners(first: Boolean, last: Boolean) = RoundedCornerShape(if (first) 24.dp else 8.dp, if (first) 24.dp else 8.dp, if (last) 24.dp else 8.dp, if (last) 24.dp else 8.dp)

@Composable
private fun Words(text: String, size: TextUnit, color: Color, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.ExtraBold) {
    Text(text, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier,
        style = TextStyle(fontFamily = AppFont, fontSize = size, fontWeight = weight, fontFeatureSettings = "tnum"))
}

@Composable
private fun Dot(color: Color, content: @Composable () -> Unit) {
    Box(Modifier.size(40.dp).background(color, CircleShape), contentAlignment = Alignment.Center) { content() }
}

/**
 * The stops on the way, on a phone held upright: search (typed or spoken), kinds of place along the route, and the stops with
 * what each adds to the trip. The handle on the right moves a stop up or down. Nothing changes until "Update route" is tapped,
 * which says beforehand how much longer the trip gets.
 */
@Composable
internal fun StopsSheet(engine: NavEngine, modifier: Modifier, onClose: () -> Unit) {
    val c = LocalVw.current
    val focus = LocalFocusManager.current
    // (picked up again when a stop is added from the list of places along the route, or one is reached)
    var stops by remember(engine.via) { mutableStateOf(engine.via) }
    var q by remember { mutableStateOf("") }
    var typing by remember { mutableStateOf(false) }
    var results by remember { mutableStateOf<List<Place>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(q) {
        if (q.trim().length < 3) { results = emptyList(); busy = false; return@LaunchedEffect }
        delay(500)
        busy = true
        results = try { engine.findPlaces(q) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { emptyList() }
        busy = false
    }
    // what the stops come to; kept on screen while a changed list is worked out, but not used for it
    var plan by remember { mutableStateOf<Pair<List<Place>, NavEngine.StopPlan>?>(null) }
    LaunchedEffect(stops) {
        if (stops.isEmpty() && stops == engine.via) { plan = null; return@LaunchedEffect }
        delay(600)
        engine.planStops(stops)?.let { plan = stops to it }
    }
    val fits = plan?.takeIf { it.first == stops }?.second
    val changed = stops != engine.via
    val voice = rememberVoiceInput(L.t("Search for a stop to add")) { said -> q = said }
    val along = engine.route != null && engine.dest != null
    fun add(p: Place) { stops = (stops + p).take(MAX_STOPS); q = ""; results = emptyList(); focus.clearFocus() }
    val onAccent = if (c.m3e) c.onAccent else if (c.accent.luminance() > 0.4f) Color(0xFF0C1C38) else Color.White
    val solid = c.surface.copy(alpha = 1f)

    Column(modifier.panel(14.dp, ExpressiveSheetShape, solid).pointerInput(Unit) { detectTapGestures { focus.clearFocus() } }
        .navigationBarsPadding().padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(start = 6.dp)) {
                Words(if (stops.isEmpty() && engine.via.isEmpty()) L.t("Add a stop") else L.t("Stops on the way"), 22.sp, c.text)
                Words(engine.dest?.name ?: L.t("Destination"), 14.sp, c.sub, weight = FontWeight.Bold)
            }
            Box(Modifier.size(46.dp).pressClick(onClose).clip(CircleShape).background(c.tile), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Close, L.t("Close"), tint = c.text, modifier = Modifier.size(24.dp))
            }
        }
        // search
        Row(Modifier.fillMaxWidth().height(56.dp).clip(CircleShape).background(c.tile).padding(start = 18.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Search, null, tint = c.accent, modifier = Modifier.size(24.dp))
            Box(Modifier.weight(1f).padding(horizontal = 12.dp), contentAlignment = Alignment.CenterStart) {
                if (q.isEmpty()) Words(L.t("Search for a stop to add"), 16.sp, c.sub, weight = FontWeight.Bold)
                BasicTextField(q, { q = it }, Modifier.fillMaxWidth().onFocusChanged { typing = it.isFocused }, singleLine = true,
                    textStyle = TextStyle(color = c.text, fontFamily = AppFont, fontSize = 16.sp, fontWeight = FontWeight.Bold), cursorBrush = SolidColor(c.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    // the keyboard's search key: everything matching along the route, on the map
                    keyboardActions = KeyboardActions(onSearch = { if (q.trim().length >= 2 && along) engine.openStopSearch(q.trim()) }))
            }
            if (busy) CircularProgressIndicator(Modifier.padding(end = 8.dp).size(22.dp), color = c.accent, strokeWidth = 3.dp)
            Box(Modifier.size(42.dp).pressClick { if (q.isEmpty()) voice() else q = "" }.clip(CircleShape).background(if (q.isEmpty()) c.accent else c.sub.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                if (q.isEmpty()) Icon(Icons.Rounded.Mic, L.t("Voice search"), tint = onAccent, modifier = Modifier.size(23.dp))
                else Icon(Icons.Rounded.Close, L.t("Clear"), tint = c.text, modifier = Modifier.size(22.dp))
            }
        }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(11.dp)) {
            if (q.trim().length >= 3) {
                val rows = results.take(8)
                val lead = if (along) 1 else 0
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (along) Found(corners(true, rows.isEmpty()), Icons.Rounded.Map, L.t("See them along your route"), L.t("On the map, with the time each adds")) { engine.openStopSearch(q.trim()) }
                    rows.forEachIndexed { i, p -> Found(corners(i + lead == 0, i == rows.size - 1), Icons.Rounded.Add, p.name, p.sub) { add(p) } }
                }
            } else {
                if (along) Kinds(engine)
                // your own places: while you're looking for something, or with no stops yet
                if (typing || stops.isEmpty()) {
                    val mine = remember { listOfNotNull(engine.places.slot("home")?.let { L.t("Home") to it }, engine.places.slot("work")?.let { L.t("Work") to it }) +
                        engine.places.favourites().take(6).map { "★ " + it.name to it } }
                    if (mine.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for ((name, p) in mine) Box(Modifier.height(42.dp).clip(RoundedCornerShape(14.dp)).background(c.tile).clickable { add(p) }.padding(horizontal = 15.dp), contentAlignment = Alignment.Center) {
                            Words(name, 14.sp, c.text)
                        }
                    }
                }
                StopRows(engine, stops, fits, !changed) { stops = it }
            }
        }
        if (changed) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(56.dp).pressClick { stops = engine.via }.clip(CircleShape).background(c.tile), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Rounded.Undo, L.t("Undo changes"), tint = c.text, modifier = Modifier.size(25.dp))
            }
            Row(Modifier.weight(1f).height(56.dp).pressClick { engine.setStops(stops); onClose() }.clip(CircleShape).background(c.accent).padding(horizontal = 14.dp),
                Arrangement.Center, Alignment.CenterVertically) {
                Icon(Icons.Rounded.Check, null, tint = onAccent, modifier = Modifier.size(24.dp))
                Words(L.t("Update route"), 17.sp, onAccent, Modifier.padding(start = 8.dp).weight(1f, fill = false))
                // how much longer (or shorter) than the trip as it is now, and when you'd be there
                val now = engine.eta?.secs
                if (fits != null && now != null) {
                    val min = Math.round((fits.secs - now) / 60.0).toInt()
                    Words((if (min < 0) "−" else "+") + L.t("{0} min", Math.abs(min)) + " · " + clockIn(fits.secs), 13.sp, onAccent.copy(alpha = 0.75f), Modifier.padding(start = 9.dp))
                }
            }
        }
    }
}

private fun clockIn(secs: Double) = Clock.hm(System.currentTimeMillis() + (secs * 1000).toLong())

@Composable
private fun Found(shape: RoundedCornerShape, icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().height(60.dp).clip(shape).background(c.tile).clickable(onClick = onClick).padding(start = 10.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Dot(c.accent.copy(alpha = 0.22f).compositeOver(c.surface)) { Icon(icon, null, tint = c.accent, modifier = Modifier.size(23.dp)) }
        Column(Modifier.padding(start = 12.dp).weight(1f), verticalArrangement = Arrangement.spacedBy((-3).dp)) {
            Words(title, 16.sp, c.text)
            if (sub.isNotBlank()) Words(sub, 13.sp, c.sub, weight = FontWeight.Bold)
        }
    }
}

/** The kinds of place looked for along the route (by these words: the search services know them in any country). */
@Composable
private fun Kinds(engine: NavEngine) {
    val c = LocalVw.current
    val ev = engine.prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV"
    class Kind(val term: String, val name: String, val icon: ImageVector, val tint: Color)
    val kinds = listOfNotNull(if (ev) null else Kind("petrol station", L.t("Fuel"), Icons.Rounded.LocalGasStation, Color(0xFFFFB020)),
        Kind("EV charging station", L.t("Charger"), Icons.Rounded.EvStation, Good), Kind("coffee", L.t("Coffee"), Icons.Rounded.LocalCafe, Color(0xFFB58CFF)),
        Kind("restaurant", L.t("Food"), Icons.Rounded.Restaurant, Color(0xFFFF8A5C)), Kind("parking", L.t("Parking"), Icons.Rounded.LocalParking, Color(0xFF6AA5FF)),
        Kind("public toilet", L.t("Toilets"), Icons.Rounded.Wc, Color(0xFF45BFD0)))
    val fixed = androidx.compose.ui.unit.Density(LocalDensity.current.density, 1f)
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides fixed) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            for (k in kinds) Column(Modifier.weight(1f).pressClick { engine.openStopSearch(k.term, title = k.name, category = true) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(19.dp)).background(k.tint.copy(alpha = 0.18f).compositeOver(c.surface)), contentAlignment = Alignment.Center) {
                    Icon(k.icon, null, tint = k.tint, modifier = Modifier.size(27.dp))
                }
                Words(k.name, (if (k.name.length <= 7) 12f else if (k.name.length <= 10) 10f else 8.5f).sp, c.text, Modifier.padding(top = 3.dp))
            }
        }
    }
}

/** The stops in order, then where you're going. Held by its handle, a stop is dragged to another place. */
@Composable
private fun StopRows(engine: NavEngine, stops: List<Place>, plan: NavEngine.StopPlan?, asDriven: Boolean, change: (List<Place>) -> Unit) {
    val c = LocalVw.current
    val haptic = LocalHapticFeedback.current
    val step = with(LocalDensity.current) { 63.dp.toPx() }
    var held by remember { mutableIntStateOf(-1) }
    var moved by remember { mutableFloatStateOf(0f) }
    val list by rememberUpdatedState(stops)
    val put by rememberUpdatedState(change)
    val delayInk = if (c.surface.luminance() > 0.5f) Color(0xFFB26A00) else Color(0xFFFFB74D)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        // (the same place twice is told apart by which one it is)
        val seen = HashMap<Place, Int>()
        stops.forEachIndexed { i, p ->
            val nth = (seen[p] ?: 0).also { seen[p] = it + 1 }
            key(p, nth) {
                val at by rememberUpdatedState(i)
                val lift by animateFloatAsState(if (held == i) 1f else 0f, if (AppLook.anim) spring(0.8f, 500f) else snap(), label = "lift")
                Row(Modifier.zIndex(if (held == i) 1f else 0f).graphicsLayer {
                        translationY = if (held == at) moved else 0f
                        scaleX = 1f + 0.02f * lift; scaleY = 1f + 0.02f * lift
                        shadowElevation = 10.dp.toPx() * lift; shape = RoundedCornerShape(24.dp)
                    }.fillMaxWidth().height(60.dp).clip(if (held == i) RoundedCornerShape(24.dp) else corners(i == 0, false)).background(c.tile.compositeOver(c.surface.copy(alpha = 1f)))
                    .padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Dot(c.accent) { Words("${i + 1}", 17.sp, if (c.accent.luminance() > 0.4f) Color(0xFF0C1C38) else Color.White) }
                    Column(Modifier.weight(1f).padding(start = 12.dp, end = 6.dp), verticalArrangement = Arrangement.spacedBy((-3).dp)) {
                        Words(p.name, 16.sp, c.text)
                        // when you get there: on the route as it is, or as worked out for a changed list
                        val eta = if (asDriven) engine.stopEtas.firstOrNull { it.place === p } else null
                        val r = plan?.reach?.getOrNull(i)
                        val line = if (eta != null) eta.arrive + " · " + Geo.fmtDur(eta.secs) + " · " + Geo.fmtDist(eta.dist, engine.imperial)
                            else if (r != null) clockIn(r.first) + " · " + Geo.fmtDur(r.first) + " · " + Geo.fmtDist(r.second, engine.imperial) else p.sub
                        if (line.isNotBlank()) Words(line, 13.sp, c.sub, weight = FontWeight.Bold)
                    }
                    plan?.adds?.getOrNull(i)?.let { Words(L.t("+{0} min", Math.round(it / 60.0)), 14.sp, delayInk) }
                    Box(Modifier.size(38.dp, 60.dp).clickable { put(list.filterIndexed { n, _ -> n != at }) }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, L.t("Remove"), tint = Bad, modifier = Modifier.size(22.dp))
                    }
                    Box(Modifier.size(44.dp, 60.dp).pointerInput(Unit) {
                        detectVerticalDragGestures(onDragStart = {
                            held = at; moved = 0f
                            try { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } catch (_: Exception) { }
                        }, onDragEnd = { held = -1; moved = 0f }, onDragCancel = { held = -1; moved = 0f }) { ch, dy ->
                            ch.consume()
                            moved += dy
                            val from = held
                            val to = if (moved > step / 2) from + 1 else if (moved < -step / 2) from - 1 else from
                            if (from >= 0 && to != from && to in list.indices) {
                                put(list.toMutableList().also { l -> l.add(to, l.removeAt(from)) })
                                moved -= (to - from) * step
                                held = to
                                try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) { }
                            }
                        }
                    }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.DragHandle, L.t("Earlier") + " / " + L.t("Later"), tint = c.sub, modifier = Modifier.size(26.dp))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(60.dp).clip(corners(stops.isEmpty(), true)).background(c.tile).padding(start = 10.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Dot(Good) { Icon(Icons.Rounded.Flag, null, tint = Color.White, modifier = Modifier.size(22.dp)) }
            Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy((-3).dp)) {
                Words(engine.dest?.name ?: L.t("Destination"), 16.sp, c.text)
                val there = if (asDriven) engine.eta?.arrive else plan?.let { clockIn(it.secs) }
                if (there != null) Words(L.t("Arrive {0}", there), 13.sp, c.sub, weight = FontWeight.Bold)
            }
        }
    }
}
