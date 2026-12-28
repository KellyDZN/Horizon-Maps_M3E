package com.headunit.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.LL
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Place
import com.headunit.launcher.PreferenceKeys

/** One trip made before: to [place], with its stops when it had any. */
private class Trip(val place: Place, val journey: NavEngine.JourneyHistory?)

/**
 * The opened home sheet under the saved places: the last trip large, to start again with one tap, the ones before it as a slim list
 * (tap: go there, a swipe sideways takes one off), and at the end where the car stands.
 */
@Composable
internal fun HomeRecents(engine: NavEngine) {
    val c = LocalVw.current
    val rawRecent = engine.prefs.s(PreferenceKeys.PLACES_RECENT, "")
    val rawTrips = engine.prefs.s("journey_history", "[]")
    val rawFav = engine.prefs.s(PreferenceKeys.PLACES_FAVOURITES, ""); val rawOwn = engine.prefs.s(PreferenceKeys.PLACES_CUSTOM, "")
    val trips = remember(rawRecent, rawTrips, rawFav, rawOwn) {
        fun near(a: LL, b: LL) = Geo.dist(a, b) < 60
        val recent = engine.places.recents(); val journeys = engine.journeyHistory()
        val saved = engine.places.customs().map { it.place.pos } + engine.places.favourites().map { it.pos }
        // (every trip's destination is put on top of the recent places, so the first of those is the last trip)
        val first = recent.firstOrNull()?.let { r -> Trip(r, journeys.firstOrNull { near(it.dest.pos, r.pos) }) } ?: journeys.firstOrNull()?.let { Trip(it.dest, it) }
        val rest = journeys.filter { it.id != first?.journey?.id }.map { Trip(it.dest, it) } +
            recent.filter { r -> first == null || !near(first.place.pos, r.pos) }.filter { r -> saved.none { near(it, r.pos) } }.map { Trip(it, null) }
        listOfNotNull(first) + rest
    }
    val here = engine.fix?.pos
    fun go(t: Trip) { if (t.journey != null) engine.startJourneyHistory(t.journey) else engine.startRoute(t.place) }
    fun far(t: Trip) = if (here == null) "" else Geo.fmtDist(Geo.dist(here, t.place.pos), engine.imperial)
    fun under(t: Trip) = t.journey?.stops?.size?.let { if (it == 1) L.t("1 stop") else L.t("{0} stops", it) } ?: t.place.sub
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val top = trips.firstOrNull()
        if (top == null) Words(L.t("Places you drive to show up here"), 13.sp, c.sub, Modifier.padding(horizontal = 14.dp, vertical = 6.dp), FontWeight.Bold)
        else Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.tile).clickable { go(top) }.padding(start = 18.dp, end = 12.dp, top = 14.dp, bottom = 12.dp)) {
            Words(L.t("Last trip"), 12.5.sp, c.accent)
            Text(top.place.name, color = c.text, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(end = 6.dp),
                style = TextStyle(fontFamily = AppFont, fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold))
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Words(listOf(under(top), far(top)).filter { it.isNotBlank() }.joinToString(" · "), 14.sp, c.sub, Modifier.weight(1f).padding(end = 10.dp), FontWeight.Bold)
                Row(Modifier.height(46.dp).clip(CircleShape).background(c.accent).clickable { go(top) }.padding(start = 15.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Navigation, null, tint = c.onAccent, modifier = Modifier.size(20.dp))
                    Words(L.t("Go"), 16.sp, c.onAccent, Modifier.padding(start = 7.dp))
                }
            }
        }
        val rest = trips.drop(1)
        if (rest.isNotEmpty()) LazyColumn(Modifier.fillMaxWidth().heightIn(max = 236.dp)) {
            itemsIndexed(rest, key = { i, t -> "${t.journey?.id ?: "r"}/${t.place.pos.lat},${t.place.pos.lon}/$i" }) { i, t ->
                Column {
                    if (i > 0) Box(Modifier.padding(start = 52.dp, end = 12.dp).fillMaxWidth().height(1.5.dp).background(c.sub.copy(alpha = 0.16f)))
                    TripLine(t, under(t), far(t), { go(t) }) {
                        if (t.journey != null) engine.removeJourneyHistory(t.journey) else engine.places.removeRecent(t.place)
                        engine.toast(L.t("Removed from recent places"), 2000)
                    }
                }
            }
        }
        if (parkedAt(engine) == null || here == null || Geo.dist(here, parkedAt(engine)!!.first) < 80.0) ParkHere(engine)
    }
}

@Composable
private fun TripLine(t: Trip, under: String, far: String, go: () -> Unit, remove: () -> Unit) {
    val c = LocalVw.current
    var dx by remember { mutableFloatStateOf(0f) }
    var wide by remember { mutableIntStateOf(1) }
    val shown by animateFloatAsState(dx, label = "swipe")
    Row(Modifier.fillMaxWidth().onSizeChanged { wide = it.width.coerceAtLeast(1) }
        .pointerInput(t) { detectHorizontalDragGestures(onDragEnd = { if (kotlin.math.abs(dx) > wide * 0.35f) remove(); dx = 0f }, onDragCancel = { dx = 0f }) { ch, d -> ch.consume(); dx += d } }
        .graphicsLayer { translationX = shown; alpha = 1f - (kotlin.math.abs(shown) / wide).coerceIn(0f, 0.7f) }
        .clip(RoundedCornerShape(16.dp)).clickable { go() }.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (t.journey != null) BoldGlyphs.route else BoldGlyphs.clock, null, tint = c.accent, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Words(t.place.name, 16.sp, c.text)
            if (under.isNotBlank()) Words(under, 13.sp, c.sub, weight = FontWeight.SemiBold)
        }
        if (far.isNotEmpty()) Words(far, 14.sp, c.text)
    }
}

/** Where the car was parked and when, kept for two days. */
internal fun parkedAt(engine: NavEngine): Pair<LL, Long>? {
    val p = engine.prefs.s(PreferenceKeys.PARKED_SPOT, "").split(',')
    val la = p.getOrNull(0)?.toDoubleOrNull() ?: return null; val lo = p.getOrNull(1)?.toDoubleOrNull() ?: return null; val at = p.getOrNull(2)?.toLongOrNull() ?: return null
    return if (System.currentTimeMillis() - at > 48 * 3_600_000L) null else LL(la, lo) to at
}

/** Remember the car here: only once you've driven and stopped, and not on the phone while Android Auto is on (it saves by itself). */
@Composable
internal fun ParkHere(engine: NavEngine) {
    if (parkedAt(engine) != null || engine.fix == null || !engine.justParked()) return
    if (!engine.isCar && com.headunit.launcher.RouteSync.carConnected()) return
    val c = LocalVw.current
    fun save() { engine.fix?.pos?.let { p ->
        engine.prefs.put(PreferenceKeys.PARKED_SPOT, String.format(java.util.Locale.US, "%.6f,%.6f,%d", p.lat, p.lon, System.currentTimeMillis())); engine.toast(L.t("Saved where you parked"), 2500)
    } }
    Row(Modifier.fillMaxWidth().clip(CircleShape).background(c.tile).clickable { save() }.padding(start = 16.dp, end = 6.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.DirectionsCar, null, tint = c.accent, modifier = Modifier.size(24.dp))
        Words(L.t("Remember the car here"), 15.sp, c.text, Modifier.weight(1f).padding(horizontal = 12.dp))
        Box(Modifier.size(40.dp).background(c.accent, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.LocalParking, L.t("Park here"), tint = c.onAccent, modifier = Modifier.size(22.dp)) }
    }
}

/** The car's place, once you're away from it: walk back, or forget it. */
@Composable
internal fun CarStands(engine: NavEngine) {
    val (spot, at) = parkedAt(engine) ?: return
    val here = engine.fix?.pos
    if (here != null && Geo.dist(here, spot) < 80.0) return
    val c = LocalVw.current
    val min = ((System.currentTimeMillis() - at) / 60_000L).coerceAtLeast(0L)
    val ago = when { min < 1 -> L.t("just now"); min < 60 -> L.t("{0} min ago", min); min < 24 * 60 -> L.t("{0} h ago", min / 60); else -> L.t("yesterday") }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.surface).padding(start = 16.dp, end = 6.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.DirectionsCar, null, tint = c.accent, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Words(L.t("Your car"), 16.sp, c.text)
            Words(L.t("Parked {0}", ago) + (if (here != null) " · " + Geo.fmtDist(Geo.dist(here, spot), engine.imperial) else ""), 13.sp, c.sub, weight = FontWeight.SemiBold)
        }
        Box(Modifier.size(44.dp).clip(CircleShape).background(c.accent).clickable { engine.walkTo(spot, L.t("Your car"), car = true) }, contentAlignment = Alignment.Center) { Icon(Icons.AutoMirrored.Rounded.DirectionsWalk, L.t("Walk back"), tint = c.onAccent, modifier = Modifier.size(23.dp)) }
        Box(Modifier.size(42.dp).clip(CircleShape).clickable { engine.prefs.put(PreferenceKeys.PARKED_SPOT, "") }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Close, L.t("Forget where you parked"), tint = c.sub, modifier = Modifier.size(22.dp)) }
    }
}
