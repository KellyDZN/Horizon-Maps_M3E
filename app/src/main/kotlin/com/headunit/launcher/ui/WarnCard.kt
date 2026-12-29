package com.headunit.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springHud as spring
import com.headunit.launcher.ui.tweenHud as tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AlertInfo
import com.headunit.launcher.AppLook
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.RouteWeather
import com.headunit.launcher.WarnArt
import com.headunit.launcher.WazeLink
import kotlinx.coroutines.delay

/*
 * The warnings on the way (cameras, roadworks, hazards, jams) and the app's own notices, as a second card that unfolds under the turn
 * card while navigating, and the weather coming up the same way. Docked to it or round and apart from it, with a coloured line round
 * it, glowing or fine: Settings > HUD.
 */

/** Something ahead as the card shows it, and what comes after it. */
internal data class WayWarning(val w: WazeLink.Warning, val name: String, val next: WazeLink.Warning? = null, val lateMin: Int = 0)

/** For the settings' pictures: a warning (none: rain ahead), "dock" or "ring", and "glow" or "fine". */
internal class WarnSampleLook(val warning: WayWarning?, val look: String, val edge: String)
internal val LocalWarnSample = staticCompositionLocalOf<WarnSampleLook?> { null }

/** Whether warnings go in the card under the turn card (they do unless they're switched off). */
internal fun warnInCard(engine: NavEngine) = !engine.isCar && engine.prefs.s(PreferenceKeys.WAZE_ALERTS, "off") != "off"

/** How far off the app's own roadworks and incidents move from their line into the card (m). */
internal const val INCIDENT_M = 5000.0

private fun warnName(kind: Int) = L.t(when (kind) { WazeLink.CAMERA -> "Speed camera"; WazeLink.WORKS -> "Roadworks"; WazeLink.HAZARD -> "Hazard"; else -> "Traffic jam" })

private fun incidentKind(label: String): Int { val l = label.lowercase(); return if ("work" in l) WazeLink.WORKS else if ("jam" in l || "traffic" in l || "queue" in l || "congest" in l) WazeLink.JAM else WazeLink.HAZARD }

/** The nearest thing ahead out of everything the app knows: Waze and the cameras, and the traffic service's roadworks and incidents. */
internal fun wayWarning(engine: NavEngine): WayWarning? {
    val all = ArrayList<WayWarning>(4)
    engine.waze.warning?.let { all += WayWarning(it, warnName(it.kind)) }
    engine.waze.following?.let { all += WayWarning(it, warnName(it.kind)) }
    engine.incidentAhead?.takeIf { it.dist <= INCIDENT_M }?.let { i ->
        val kind = incidentKind(i.label)
        // (Waze may know the same one)
        if (all.none { it.w.kind == kind && Math.abs(it.w.dist - i.dist) < 250 })
            all += WayWarning(WazeLink.Warning(kind, (Math.round(i.dist / 10) * 10).toInt(), (1 - i.dist / INCIDENT_M).toFloat().coerceIn(0f, 1f), if (i.mapbox) "m" else "t"), L.t(i.label), lateMin = i.delaySec / 60)
    }
    val cam = engine.cameraDist
    if (cam != null && cam <= 1000 && engine.avgInfo == null && all.none { it.w.kind == WazeLink.CAMERA })
        all += WayWarning(WazeLink.Warning(WazeLink.CAMERA, cam / 10 * 10, (1 - cam / 1000f).coerceIn(0f, 1f), engine.camAhead?.let { engine.waze.sources(it.first) } ?: "o"), L.t(if (engine.cameraRed) "Red-light camera" else "Speed camera"))
    val first = all.minByOrNull { it.w.dist } ?: return null
    // (two roadworks or incidents in a row: the second one too)
    val then = engine.incidentNext?.takeIf { it.dist <= INCIDENT_M + 2000 && it.dist > first.w.dist + 250 }?.let { WazeLink.Warning(incidentKind(it.label), (Math.round(it.dist / 10) * 10).toInt(), 0f, "") }
    return first.copy(next = (all.filter { it !== first && it.w.dist <= (if (first.w.kind == WazeLink.CAMERA) 1500 else 3000) }.map { it.w } + listOfNotNull(then)).minByOrNull { it.dist })
}

/** The app's notice on screen, unless the warning on the card says the same. */
private fun notice(engine: NavEngine, way: WayWarning?): AlertInfo? = engine.alert?.takeIf { a ->
    way == null || !(when (a.kind) { "camera" -> way.w.kind == WazeLink.CAMERA; "incident", "jam" -> way.w.kind != WazeLink.CAMERA; else -> false })
}

/** The form ("dock" or "ring") and the line ("glow" or "fine") of the cards: the weather's follow the warnings' unless it has its own. */
internal fun warnForm(prefs: com.headunit.launcher.Prefs, weather: Boolean) = if (weather && prefs.s(PreferenceKeys.CARD_SAME, "") == "own") prefs.s(PreferenceKeys.WX_CARD, "dock") else prefs.s(PreferenceKeys.WARN_CARD, "dock")
internal fun warnEdge(prefs: com.headunit.launcher.Prefs, weather: Boolean) = if (weather && prefs.s(PreferenceKeys.CARD_SAME, "") == "own") prefs.s(PreferenceKeys.WX_EDGE, "glow") else prefs.s(PreferenceKeys.WARN_EDGE, "glow")

/** The weather coming up that's on its card now, and what has been said already on this route. */
private object WayWx { var now by mutableStateOf<RouteWeather.Ahead?>(null); val told = HashSet<String>() }

/** Says what's coming up when it's new on the way, and once more when it's ten kilometres off. */
@Composable
private fun FollowWeather(engine: NavEngine) {
    val at by remember(engine) { derivedStateOf { engine.eta?.dist?.let { Math.round(it / 200.0) * 200.0 } } }
    val wx = if (engine.prefs.b(PreferenceKeys.WX_HUD, true)) engine.driveWx else null
    val ahead = remember(wx, at) { at?.let { a -> wx?.let { RouteWeather.next(it.points, a) } } }
    val close = ahead != null && ahead.far in 1.0..10_000.0
    var telling by remember { mutableStateOf(false) }
    LaunchedEffect(ahead?.kind, close, engine.demoWxNo) {
        telling = false
        if (ahead == null) { if (wx != null) WayWx.told.clear(); return@LaunchedEffect }
        if (WayWx.told.add("${engine.dest?.pos?.hashCode()} ${ahead.kind} $close ${engine.demoWxNo}")) { telling = true; delay(if (close) 25_000 else 15_000); telling = false }
    }
    val say = if (telling) ahead else null
    SideEffect { if (WayWx.now !== say) WayWx.now = say }
    DisposableEffect(Unit) { onDispose { WayWx.now = null } }
}

/** How far the turn card is docked to what's under it: 0 with nothing there (or apart from it), 1 with a card right under it. */
@Composable
internal fun rememberDocked(engine: NavEngine): Float {
    val sample = LocalWarnSample.current
    if (sample != null) return if (sample.look == "dock") 1f else 0f
    if (LocalSampleDesign.current != null || engine.isCar) return 0f
    val live = liveCardUp(engine)
    val on by remember(engine, live) { derivedStateOf { val warn = warnInCard(engine) && (engine.alert != null || engine.avgInfo != null || wayWarning(engine) != null)
        if ((live || engine.faster != null) && warnForm(engine.prefs, false) == "dock") true else if (warn) warnForm(engine.prefs, false) == "dock" else if (parksUp(engine)) true else WayWx.now != null && warnForm(engine.prefs, true) == "dock" } }
    val g by animateFloatAsState(if (on) 1f else 0f, if (AppLook.anim) spring(0.9f, 420f) else snap(), label = "dock")
    return g.coerceIn(0f, 1f)
}

/** The card, or two of them when a notice comes while a warning is up. Takes no room while there's nothing to say. */
@Composable
internal fun WarnCards(engine: NavEngine, canDock: Boolean = true) {
    val sample = LocalWarnSample.current
    if (sample != null) { val d = sample.look == "dock"
        Box(Modifier.padding(top = if (d) 4.dp else 8.dp)) { if (sample.warning != null) WarnFace(engine, sample.warning, d, sample.edge, true) else WxFace(engine, RainSample, d, sample.edge) }; return }
    if (LocalSampleDesign.current != null || engine.isCar) return
    FollowWeather(engine)
    val cards = warnInCard(engine)
    val dock = canDock && warnForm(engine.prefs, false) == "dock"; val edge = warnEdge(engine.prefs, false)
    val wxDock = canDock && warnForm(engine.prefs, true) == "dock"; val wxEdge = warnEdge(engine.prefs, true)
    val way by remember(engine, cards) { derivedStateOf { if (cards) wayWarning(engine) else null } }
    val note by remember(engine, cards) { derivedStateOf { if (cards) notice(engine, way) else null } }
    // (car parks near the destination: once there's no warning up, and before the weather)
    val parks by remember(engine) { derivedStateOf { parksUp(engine) } }
    val wx = if (parks) null else WayWx.now
    val avg = if (cards) engine.avgInfo else null
    // (sharing live has begun: the last card, for a few seconds)
    val live = liveCardUp(engine); val quick = engine.faster; val end = !((live || quick != null) && dock)
    Unfold(avg, if (dock) 4.dp else 8.dp) { AvgFace(engine, it, dock, edge, end && way == null && note == null && !(wx != null && wxDock)) }
    Unfold(way, if (dock) 4.dp else 8.dp) { WarnFace(engine, it, dock, edge, end && note == null && !(wx != null && wxDock)) }
    Unfold(note, if (dock) 4.dp else 8.dp) { NoticeFace(engine, it, dock, edge, end && !(wx != null && wxDock)) }
    if (canDock) Unfold(if (parks && way == null && note == null && avg == null) "parks" else null, 4.dp) { ParkList(engine) }
    // (with a warning up the weather is only a slim line under it)
    val slim = way != null || note != null || avg != null
    Unfold(wx, if (wxDock) 4.dp else 8.dp) { if (slim) WxLine(engine, it, wxDock) else WxFace(engine, it, wxDock, wxEdge) }
    Unfold(quick, if (dock) 4.dp else 8.dp) { FasterFace(engine, it, dock, edge, !(live && dock)) }
    Unfold(if (live) "live" else null, if (dock) 4.dp else 8.dp) { LiveCard(engine, corners(dock, true)) }
}

/** What the weather's card says about what's coming up: how much of it, with the unit, and its name with how long or from where. */
private class WxWords(val value: String, val unit: String, val line: String)
@Composable
private fun wxWords(engine: NavEngine, x: RouteWeather.Ahead): WxWords {
    val f = isImperial(engine.prefs); val word = kindWord(x.kind)
    if (x !== RainSample) LaunchedEffect(x.first.cell) { engine.nameRoutePoints(listOf(x.first)) }
    val town = engine.wxTowns[x.first.cell].orEmpty()
    val snow = x.kind == "snow"
    val (v, u) = when (x.kind) {
        "ice" -> "${x.worst.chance("ice")} %" to L.t("at {0}", degrees(x.worst.temp, f).replace("-", "−"))
        "thunder" -> "${x.worst.chance("thunder")} %" to (if (x.worst.gust >= 40) L.t("up to {0}", if (engine.imperial) "${Math.round(x.worst.gust / 1.609344)} mph" else "${Math.round(x.worst.gust)} km/h") else "")
        else -> fallen(if (snow) x.worst.cm else x.worst.mm, snow, f).let { it.substringBeforeLast(' ') to it.substringAfterLast(' ') + "/h" }
    }
    val line = if ((x.kind == "ice" || snow) && x.far > 0 && town.isNotEmpty()) L.t("{0} from {1}", word, town) else if (x.mins >= 10) L.t("{0} for about {1} min", word, Math.round(x.mins / 5.0) * 5) else word
    return WxWords(v, u, line)
}
private fun wxIcon(kind: String) = when (kind) { "rain" -> Icons.Rounded.WaterDrop; "thunder" -> Icons.Rounded.Bolt; else -> Icons.Rounded.AcUnit }

@Composable
private fun WxFace(engine: NavEngine, x: RouteWeather.Ahead, dock: Boolean, edge: String) {
    val c = LocalVw.current; val say = wxWords(engine, x); val colour = kindTint(x.kind); val ink = colour.read()
    val near = animateFloatAsState((1 - x.far / 40_000.0).toFloat().coerceIn(0.1f, 1f), if (AppLook.anim && x !== RainSample) tween(900) else snap(), label = "wx")
    val ground = colour.copy(alpha = 0.13f).compositeOver(c.surface.copy(alpha = 1f)); val track = lerp(c.tile, c.text, 0.05f).copy(alpha = 1f)
    Row(Modifier.fillMaxWidth().edged(colour, edge, dock, true) { 1f }.heightIn(min = 82.dp).padding(start = 10.dp, end = 18.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(64.dp).drawBehind {
            val w = 6.dp.toPx(); val r = (size.minDimension - w) / 2
            drawCircle(ground, r); drawCircle(track, r, style = Stroke(w))
            drawArc(ink, -90f, 360f * near.value, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
        }, contentAlignment = Alignment.Center) { Icon(wxIcon(x.kind), null, tint = ink, modifier = Modifier.size(29.dp)) }
        Column(Modifier.weight(1f).padding(start = 13.dp, end = 8.dp)) {
            Far(if (x.far > 0) Geo.fmtDist(x.far, engine.imperial) else L.t("Now"), 30.sp, c.text)
            Words(say.line, 16.5.sp, lerp(c.sub, c.text, 0.75f), weight = FontWeight.Bold)
        }
        Column(horizontalAlignment = Alignment.End) {
            Tight(say.value, 25.sp, ink)
            if (say.unit.isNotEmpty()) Tight(say.unit, 13.5.sp, c.sub, FontWeight.Bold)
        }
    }
}

@Composable
private fun WxLine(engine: NavEngine, x: RouteWeather.Ahead, dock: Boolean) {
    val c = LocalVw.current; val say = wxWords(engine, x); val colour = kindTint(x.kind); val ink = colour.read()
    val shape = if (dock) RoundedCornerShape(11.dp, 11.dp, 23.dp, 23.dp) else RoundedCornerShape(23.dp)
    Row(Modifier.fillMaxWidth().panel(6.dp, shape, c.surface.copy(alpha = 1f), edged = false).border(2.dp, colour.copy(alpha = 0.5f), shape).heightIn(min = 46.dp).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(wxIcon(x.kind), null, tint = ink, modifier = Modifier.size(21.dp))
        Tight(if (x.far > 0) Geo.fmtDist(x.far, engine.imperial) else L.t("Now"), 17.sp, c.text, modifier = Modifier.padding(start = 11.dp, end = 10.dp))
        Words(kindWord(x.kind), 15.sp, lerp(c.sub, c.text, 0.6f), Modifier.weight(1f), FontWeight.Bold)
        Tight(say.value + (if (x.kind == "rain" || x.kind == "snow") " " + say.unit else ""), 16.sp, ink)
    }
}

/** Rain in 12 km, for the settings. */
private val RainSample = RouteWeather.Point(0.0, com.headunit.launcher.LL(0.0, 0.0), 0L, 9.0, 61, true, mapOf("rain" to 80), mm = 2.4).let { RouteWeather.Ahead("rain", 12_000.0, it, it, 45) }

/** Grows downwards out of the card above, and folds back into it still showing what it last said. */
@Composable
private fun <T : Any> Unfold(what: T?, gap: Dp, body: @Composable (T) -> Unit) {
    val last = remember { arrayOfNulls<Any>(1) }
    if (what != null) last[0] = what
    val g by animateFloatAsState(if (what != null) 1f else 0f, if (AppLook.anim) spring(0.82f, 420f) else snap(), label = "unfold")
    if (what == null && g <= 0.005f) { last[0] = null; return }
    @Suppress("UNCHECKED_CAST") val shown = last[0] as T? ?: return
    Box(Modifier.layout { m, c ->
        val p = m.measure(c); val f = g.coerceIn(0f, 1f)
        // (its lower end leads, as if it were pulled out from behind the card above)
        layout(p.width, Math.round(p.height * f)) { p.placeWithLayer(0, 0) { alpha = (f * 1.6f - 0.6f).coerceIn(0f, 1f); scaleY = 0.86f + 0.14f * f; scaleX = 0.97f + 0.03f * f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.5f, 0f) } }
    }.padding(top = gap)) { body(shown) }
}

private fun corners(dock: Boolean, last: Boolean) = if (!dock) RoundedCornerShape(27.dp) else if (last) RoundedCornerShape(11.dp, 11.dp, 28.dp, 28.dp) else RoundedCornerShape(11.dp)

/** The card's ground with the line round it in [colour]: "glow" thick and shining, "fine" thin. [beat]: how strongly it shines, read while drawing. */
@Composable
private fun Modifier.edged(colour: Color, edge: String, dock: Boolean, last: Boolean, beat: () -> Float): Modifier {
    val fill = LocalVw.current.surface.copy(alpha = 1f)
    val shape = corners(dock, last)
    val top = if (dock) 11.dp else 27.dp; val low = if (!dock) 27.dp else if (last) 28.dp else 11.dp
    val glow = edge == "glow"
    fun line(s: Size, w: Float, top: Float, low: Float) = Path().apply {
        val i = w / 2
        addRoundRect(RoundRect(i, i, s.width - i, s.height - i, CornerRadius(top - i), CornerRadius(top - i), CornerRadius(low - i), CornerRadius(low - i)))
    }
    // (the glow is a few see-through lines, one wider than the other: a real blur is slow, and missing on older Android)
    val shine = Modifier.drawWithCache {
        val p = line(size, 3.5.dp.toPx(), top.toPx(), low.toPx())
        val rings = (1..6).map { Stroke(3.5.dp.toPx() + it * 3.2.dp.toPx()) }
        onDrawBehind { val b = beat(); for (r in rings) drawPath(p, colour, alpha = 0.085f * b, style = r) }
    }
    val base = if (glow) this.then(shine).panel(8.dp, shape, fill, edged = false).then(shine) else panel(8.dp, shape, fill, edged = false)
    return base.drawWithCache {
        val w = if (glow) 3.5.dp.toPx() else 2.5.dp.toPx()
        val p = line(size, w, top.toPx(), low.toPx()); val st = Stroke(w)
        onDrawWithContent { drawContent(); drawPath(p, colour, style = st) }
    }
}

@Composable
private fun WarnFace(engine: NavEngine, way: WayWarning, dock: Boolean, edge: String, last: Boolean) {
    val c = LocalVw.current; val w = way.w
    val colour = Color(WarnArt.colour(w.kind))
    val live = LocalWarnSample.current == null
    // (over the limit at a camera: its sign turns red and the line beats)
    val hot = live && w.limit > 0 && w.kind == WazeLink.CAMERA && (shownSpeed(engine) ?: 0.0) * (if (engine.imperial) 2.23694 else 3.6) > w.limit + 2
    val beat = rememberPulse(hot && AppLook.anim, 520, 1f, 2f)
    Row(Modifier.fillMaxWidth().edged(colour, edge, dock, last) { beat.value }.heightIn(min = 82.dp).padding(start = 10.dp, end = 15.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Closing(w.kind, w.frac, 64.dp)
        Column(Modifier.weight(1f).padding(start = 13.dp, end = 8.dp)) {
            Far(Geo.fmtDist(w.dist.toDouble(), engine.imperial), 30.sp, c.text)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Words(way.name, 16.5.sp, lerp(c.sub, c.text, 0.75f), Modifier.weight(1f, fill = false), FontWeight.Bold)
                Sources(engine, w.src, 14.dp)
                // (the time it costs: here when the right side is taken)
                if (way.lateMin > 0 && (way.next != null || w.limit > 0)) Tight("+${way.lateMin} min", 15.sp, colour.read())
            }
        }
        if (way.lateMin > 0 && way.next == null && w.limit <= 0) Tight("+${way.lateMin} min", 22.sp, colour.read())
        way.next?.let { n ->
            // (what comes after it: with the limit beside it there's only room for its sign)
            Row(Modifier.padding(end = if (w.limit > 0) 10.dp else 0.dp).background(c.tile, CircleShape).padding(start = 6.dp, end = if (w.limit > 0) 6.dp else 13.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                WarnSign(engine, n.kind, 0, "", 30.dp, c.tile)
                if (w.limit <= 0) Tight(Geo.fmtDist(n.dist.toDouble(), engine.imperial), 14.5.sp, c.text, modifier = Modifier.padding(start = 7.dp))
            }
        }
        if (w.limit > 0) LimitDisc(w.limit, hot)
    }
}

/** An average speed check: how far to it, or in it your average in a ring that fills along the way, what's left of it and the speed that keeps you under. */
@Composable
private fun AvgFace(engine: NavEngine, a: com.headunit.launcher.AvgInfo, dock: Boolean, edge: String, last: Boolean) {
    val c = LocalVw.current; val k = if (engine.imperial) 2.23694 else 3.6; val unit = if (engine.imperial) "mph" else "km/h"
    val lim = a.limitMs?.let { (Math.round(it * k / 5.0) * 5).toInt() } ?: 0
    val colour = if (a.ahead) Color(WarnArt.colour(WazeLink.CAMERA)) else if (a.over) Bad else Good
    val far = if (a.ahead) (1 - a.toStartM / 1200.0).toFloat().coerceIn(0f, 1f) else if (a.lenM > 50) (1 - a.leftM / a.lenM).toFloat().coerceIn(0f, 1f) else 0f
    val ring = animateFloatAsState(far, if (AppLook.anim) tween(900) else snap(), label = "avg"); val track = lerp(c.tile, c.text, 0.05f).copy(alpha = 1f); val ink = colour.read()
    val safe = a.safeMs; val most = a.limitMs
    val say = when {
        a.ahead || safe == null || most == null -> L.t("Average speed check")
        safe <= 0.5 || Math.floor(safe * k) < Math.round(most * k) - 25 -> L.t("Slow down to bring your average back under")
        Math.floor(safe * k) < Math.round(most * k) -> L.t("Keep under {0} {1} for the rest", Math.floor(safe * k).toInt(), unit)
        else -> L.t("Average speed check")
    }
    Row(Modifier.fillMaxWidth().edged(colour, edge, dock, last) { 1f }.heightIn(min = 82.dp).padding(start = 10.dp, end = 15.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(64.dp).drawBehind {
            val w = 6.dp.toPx()
            drawCircle(track, (size.minDimension - w) / 2, style = Stroke(w))
            drawArc(ink, -90f, 360f * ring.value, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
        }, contentAlignment = Alignment.Center) {
            if (a.ahead) Tight("Ø", 27.sp, ink) else Column(horizontalAlignment = Alignment.CenterHorizontally) { Tight("${Math.round(a.avgMs * k)}", 21.sp, ink); Tight("Ø $unit", 9.5.sp, c.sub, FontWeight.Bold) }
        }
        Column(Modifier.weight(1f).padding(start = 13.dp, end = 8.dp)) {
            Far(Geo.fmtDist(if (a.ahead) a.toStartM else a.leftM, engine.imperial), 30.sp, c.text)
            androidx.compose.material3.Text(say, color = lerp(c.sub, c.text, 0.75f), fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
        }
        if (lim > 0) LimitDisc(lim, a.over)
    }
}

/** A quicker way has been found: what it saves, the road it takes and when you'd be there, with a ring running out, to switch or to stay. */
@Composable
private fun FasterFace(engine: NavEngine, f: NavEngine.FasterRoute, dock: Boolean, edge: String, last: Boolean) {
    val c = LocalVw.current; val left = remember(f) { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(f) { left.animateTo(0f, androidx.compose.animation.core.tween(25_000, easing = androidx.compose.animation.core.LinearEasing)) }
    val road = remember(f) { engine.mainRoad(f.route, 0.0) }; val there = remember(f) { com.headunit.launcher.Clock.hm(System.currentTimeMillis() + (f.route.time * 1000).toLong()) }
    val track = lerp(c.tile, c.text, 0.05f).copy(alpha = 1f); val ground = Good.copy(alpha = 0.16f).compositeOver(c.surface.copy(alpha = 1f)); val solid = c.surface.copy(alpha = 1f)
    Column(Modifier.fillMaxWidth().edged(Good, edge, dock, last) { 1f }.padding(start = 10.dp, end = 10.dp, top = 9.dp, bottom = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(60.dp).drawBehind {
                val w = 6.dp.toPx(); val r = (size.minDimension - w) / 2
                drawCircle(ground, r); drawCircle(track, r, style = Stroke(w))
                drawArc(Good, -90f, 360f * left.value, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
            }, contentAlignment = Alignment.Center) { Icon(BoldGlyphs.bolt, null, tint = Good.read(), modifier = Modifier.size(28.dp)) }
            Column(Modifier.weight(1f).padding(start = 13.dp)) {
                Words(L.t("{0} min faster", f.savedMin), 24.sp, c.text)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    if (road.isNotEmpty()) { if (Regex("^[A-Z]{1,3} ?\\d.*").matches(road) && road.length <= 8) RefSign(engine, road, 13.5.sp) else Words(road, 15.sp, lerp(c.sub, c.text, 0.75f), Modifier.weight(1f, fill = false), FontWeight.Bold) }
                    Icon(BoldGlyphs.flag, null, tint = c.sub, modifier = Modifier.size(14.dp)); Words(there, 15.sp, lerp(c.sub, c.text, 0.75f), weight = FontWeight.Bold)
                }
            }
        }
        Row(Modifier.padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            MorphBox(Good, 24.dp, Modifier.weight(1.5f).height(48.dp), { engine.acceptFaster() }, endCorner = 9.dp) { Words(L.t("Switch"), 17.sp, Color(0xFF06210F)) }
            MorphBox(c.tile.compositeOver(solid), 9.dp, Modifier.weight(1f).height(48.dp), { engine.dismissFaster() }, endCorner = 24.dp) { Words(L.t("Keep"), 17.sp, c.text, Modifier.padding(horizontal = 6.dp)) }
        }
    }
}

/** The sign of a warning in a ring that fills as it comes closer. */
@Composable
private fun Closing(kind: Int, frac: Float, s: Dp) {
    val c = LocalVw.current
    val f = animateFloatAsState(frac, if (AppLook.anim && LocalWarnSample.current == null) tween(900) else snap(), label = "near")
    val ink = Color(WarnArt.colour(kind)); val ground = Color(WarnArt.ground(kind)); val track = lerp(c.tile, c.text, 0.05f).copy(alpha = 1f)
    Canvas(Modifier.size(s)) {
        val w = 6.dp.toPx(); val r = (size.minDimension - w) / 2
        drawCircle(ground, r); drawCircle(track, r, style = Stroke(w))
        if (f.value > 0.01f) drawArc(ink, -90f, 360f * f.value, false, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), style = Stroke(w, cap = StrokeCap.Round))
        WarnArt.symbol(drawContext.canvas.nativeCanvas, size.width / 2, size.height / 2, size.width * 0.44f, kind)
    }
}

/** Who a warning comes from, in a row beside its name. */
@Composable
private fun Sources(engine: NavEngine, src: String, s: Dp) {
    if (src.isEmpty() || !engine.prefs.b(PreferenceKeys.SHOW_SOURCE, true)) return
    val look = engine.prefs.s(PreferenceKeys.INDEX_LOOK, "pill"); val ground = LocalVw.current.surface.copy(alpha = 1f).toArgb()
    val d = LocalDensity.current
    val px = with(d) { s.toPx() }
    val size = with(d) { androidx.compose.ui.unit.DpSize(WarnArt.indexWidth(src.length, px, look).toDp(), WarnArt.indexHeight(px, look).toDp()) }
    Canvas(Modifier.size(size)) { WarnArt.index(drawContext.canvas.nativeCanvas, src, 0f, 0f, px, look, ground) }
}

@Composable
private fun LimitDisc(n: Int, hot: Boolean) {
    LimitFace("$n", if (com.headunit.launcher.LimitArt.capsule(limitLook())) 46.dp else 50.dp, hot = hot)
}

/** One of the app's own notices: a new limit, a bend, another driver's report with its two buttons. */
@Composable
private fun NoticeFace(engine: NavEngine, a: AlertInfo, dock: Boolean, edge: String, last: Boolean) {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().edged(alertColor(a.kind), edge, dock, last) { 1f }) {
        Row(Modifier.heightIn(min = 74.dp).padding(start = 13.dp, end = 16.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            AlertSign(a, 54.dp)
            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                androidx.compose.material3.Text(a.text, color = c.text, maxLines = 3, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    style = androidx.compose.ui.text.TextStyle(fontFamily = AppFont, fontSize = 18.sp, lineHeight = 22.sp, fontWeight = FontWeight.ExtraBold))
                if (a.sub.isNotBlank()) Words(a.sub, 13.sp, c.sub, weight = FontWeight.Bold)
            }
        }
        if (a.voteId.isNotBlank()) VoteButtons(a.voteId, false) { id, still -> engine.voteShared(id, still) }
    }
}
