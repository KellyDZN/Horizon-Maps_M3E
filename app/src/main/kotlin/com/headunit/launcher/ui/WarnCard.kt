package com.headunit.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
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
import com.headunit.launcher.WarnArt
import com.headunit.launcher.WazeLink

/*
 * The warnings on the way (cameras, roadworks, hazards, jams) and the app's own notices, as a second card that unfolds under the turn
 * card while navigating. Docked to it with a coloured line round it, glowing or fine, or apart from it: Settings > HUD.
 */

/** Something ahead as the card shows it, and what comes after it. */
internal data class WayWarning(val w: WazeLink.Warning, val name: String, val next: WazeLink.Warning? = null)

/** For the settings' pictures: a warning, "dock" or "ring", and "glow" or "fine". */
internal class WarnSampleLook(val warning: WayWarning, val look: String, val edge: String)
internal val LocalWarnSample = staticCompositionLocalOf<WarnSampleLook?> { null }

/** Whether warnings go in the card under the turn card (they do unless they're switched off). */
internal fun warnInCard(engine: NavEngine) = !engine.isCar && engine.prefs.s(PreferenceKeys.WAZE_ALERTS, "off") != "off"

/** How far off the app's own roadworks and incidents move from their line into the card (m). */
private const val INCIDENT_M = 2000.0

private fun warnName(kind: Int) = L.t(when (kind) { WazeLink.CAMERA -> "Speed camera"; WazeLink.WORKS -> "Roadworks"; WazeLink.HAZARD -> "Hazard"; else -> "Traffic jam" })

/** The nearest thing ahead out of everything the app knows: Waze and the cameras, and the traffic service's roadworks and incidents. */
internal fun wayWarning(engine: NavEngine): WayWarning? {
    val all = ArrayList<WayWarning>(4)
    engine.waze.warning?.let { all += WayWarning(it, warnName(it.kind)) }
    engine.waze.following?.let { all += WayWarning(it, warnName(it.kind)) }
    engine.incidentAhead?.takeIf { it.dist <= INCIDENT_M }?.let { i ->
        val l = i.label.lowercase()
        val kind = if ("work" in l) WazeLink.WORKS else if ("jam" in l || "traffic" in l || "queue" in l || "congest" in l) WazeLink.JAM else WazeLink.HAZARD
        // (Waze may know the same one)
        if (all.none { it.w.kind == kind && Math.abs(it.w.dist - i.dist) < 250 })
            all += WayWarning(WazeLink.Warning(kind, (Math.round(i.dist / 10) * 10).toInt(), (1 - i.dist / INCIDENT_M).toFloat().coerceIn(0f, 1f), ""), L.t(i.label))
    }
    val cam = engine.cameraDist
    if (cam != null && cam <= 1000 && engine.avgInfo == null && all.none { it.w.kind == WazeLink.CAMERA })
        all += WayWarning(WazeLink.Warning(WazeLink.CAMERA, cam / 10 * 10, (1 - cam / 1000f).coerceIn(0f, 1f), "o"), L.t(if (engine.cameraRed) "Red-light camera" else "Speed camera"))
    val first = all.minByOrNull { it.w.dist } ?: return null
    return first.copy(next = all.filter { it !== first && it.w.dist <= 1500 }.minByOrNull { it.w.dist }?.w)
}

/** The app's notice on screen, unless the warning on the card says the same. */
private fun notice(engine: NavEngine, way: WayWarning?): AlertInfo? = engine.alert?.takeIf { a ->
    way == null || !(when (a.kind) { "camera" -> way.w.kind == WazeLink.CAMERA; "incident", "jam" -> way.w.kind != WazeLink.CAMERA; else -> false })
}

/** How far the turn card is docked to what's under it: 0 with nothing there (or apart from it), 1 with a card right under it. */
@Composable
internal fun rememberDocked(engine: NavEngine): Float {
    val sample = LocalWarnSample.current
    if (sample != null) return if (sample.look == "dock") 1f else 0f
    if (LocalSampleDesign.current != null || !warnInCard(engine) || engine.prefs.s(PreferenceKeys.WARN_CARD, "dock") != "dock") return 0f
    val on by remember(engine) { derivedStateOf { engine.alert != null || wayWarning(engine) != null } }
    val g by animateFloatAsState(if (on) 1f else 0f, if (AppLook.anim) spring(0.9f, 420f) else snap(), label = "dock")
    return g.coerceIn(0f, 1f)
}

/** The card, or two of them when a notice comes while a warning is up. Takes no room while there's nothing to say. */
@Composable
internal fun WarnCards(engine: NavEngine, canDock: Boolean = true) {
    val sample = LocalWarnSample.current
    if (sample != null) { Box(Modifier.padding(top = if (sample.look == "dock") 4.dp else 8.dp)) { WarnFace(engine, sample.warning, sample.look == "dock", sample.edge, true) }; return }
    if (LocalSampleDesign.current != null || !warnInCard(engine)) return
    val dock = canDock && engine.prefs.s(PreferenceKeys.WARN_CARD, "dock") == "dock"
    val edge = engine.prefs.s(PreferenceKeys.WARN_EDGE, "glow")
    val way by remember(engine) { derivedStateOf { wayWarning(engine) } }
    val note by remember(engine) { derivedStateOf { notice(engine, way) } }
    Unfold(way, if (dock) 4.dp else 8.dp) { WarnFace(engine, it, dock, edge, note == null) }
    Unfold(note, if (dock) 4.dp else 8.dp) { NoticeFace(engine, it, dock, edge) }
}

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

/** The card's ground with the line round it in [colour]: "glow" thick and shining, "fine" thin, "" none. [beat]: how strongly it shines, read while drawing. */
@Composable
private fun Modifier.edged(colour: Color, edge: String, dock: Boolean, last: Boolean, beat: () -> Float): Modifier {
    val fill = LocalVw.current.surface.copy(alpha = 1f)
    val shape = corners(dock, last)
    if (edge.isEmpty()) return panel(8.dp, shape, fill)
    val glow = edge == "glow"
    fun line(s: Size, w: Float, top: Float, low: Float) = Path().apply {
        val i = w / 2
        addRoundRect(RoundRect(i, i, s.width - i, s.height - i, CornerRadius(top - i), CornerRadius(top - i), CornerRadius(low - i), CornerRadius(low - i)))
    }
    // (the glow is a few see-through lines, one wider than the other: a real blur is slow, and missing on older Android)
    val shine = Modifier.drawWithCache {
        val p = line(size, 3.5.dp.toPx(), 11.dp.toPx(), if (last) 28.dp.toPx() else 11.dp.toPx())
        val rings = (1..6).map { Stroke(3.5.dp.toPx() + it * 3.2.dp.toPx()) }
        onDrawBehind { val b = beat(); for (r in rings) drawPath(p, colour, alpha = 0.085f * b, style = r) }
    }
    val base = if (glow) this.then(shine).panel(8.dp, shape, fill, edged = false).then(shine) else panel(8.dp, shape, fill, edged = false)
    return base.drawWithCache {
        val w = if (glow) 3.5.dp.toPx() else 2.5.dp.toPx()
        val p = line(size, w, 11.dp.toPx(), if (last) 28.dp.toPx() else 11.dp.toPx()); val st = Stroke(w)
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
    Row(Modifier.fillMaxWidth().edged(colour, if (dock) edge else "", dock, last) { beat.value }.heightIn(min = 82.dp).padding(start = 10.dp, end = 15.dp, top = 9.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Closing(w.kind, w.frac, 64.dp)
        Column(Modifier.weight(1f).padding(start = 13.dp, end = 8.dp)) {
            Far(Geo.fmtDist(w.dist.toDouble(), engine.imperial), 30.sp, c.text)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Words(way.name, 16.5.sp, lerp(c.sub, c.text, 0.75f), Modifier.weight(1f, fill = false), FontWeight.Bold)
                Sources(engine, w.src, 14.dp)
            }
        }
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
    val face = if (hot) Color(0xFFFF4B4B) else Color(0xFFF4F4F6); val rim = if (hot) Color(0xFFFF9C9C) else Color(0xFFE02D2D)
    Box(Modifier.size(50.dp).drawBehind { drawCircle(face); val w = size.width * 0.115f; drawCircle(rim, (size.width - w) / 2, style = Stroke(w)) }, contentAlignment = Alignment.Center) {
        Tight("$n", if (n >= 100) 17.sp else 21.sp, if (hot) Color.White else Color(0xFF111111))
    }
}

/** One of the app's own notices: a new limit, a bend, another driver's report with its two buttons. */
@Composable
private fun NoticeFace(engine: NavEngine, a: AlertInfo, dock: Boolean, edge: String) {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().edged(alertColor(a.kind), if (dock) edge else "", dock, true) { 1f }) {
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
