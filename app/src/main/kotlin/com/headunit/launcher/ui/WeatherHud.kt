package com.headunit.launcher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Clock
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.RouteWeather
import kotlinx.coroutines.delay

/** Where the two map buttons are on the screen, and whether their menu is open: the weather circle keeps clear of them. */
internal object KeysSpot { var rect by mutableStateOf(Rect.Zero); var open by mutableStateOf(false) }

/** What falls: "0,8 mm", "1,5 cm" of snow; inches where degrees are in Fahrenheit. */
internal fun fallen(v: Double, snow: Boolean, inches: Boolean): String =
    if (inches) String.format(L.locale, "%.2f in", v / (if (snow) 2.54 else 25.4)) else String.format(L.locale, "%.1f", v) + (if (snow) " cm" else " mm")

private val RainInk = Color(0xFF5BB8FF)
private val IceInk = Color(0xFF9FE0FF)
private fun kindTint(k: String) = when (k) { "ice" -> IceInk; "snow" -> Color(0xFFF1F4FF); "thunder" -> Color(0xFFC9B8FF); else -> RainInk }
@Composable private fun kindWord(k: String) = when (k) { "ice" -> L.t("Ice"); "snow" -> L.t("Snow"); "thunder" -> L.t("Thunderstorm"); else -> L.t("Rain") }

/** One page of the circle: its sign, the number, the unit small under it, and how full the ring is (none: no ring). */
private class Face(val icon: ImageVector, val value: String, val unit: String, val tint: Color, val ring: Float?)

/**
 * The weather on the way while navigating (upright screen): a circle at the side of the map. A swipe goes between the sky, what's falling
 * and how slippery it may be; tapped, it opens a card with the way's weather; held, it slides up and down. When something comes up
 * ahead it turns to that by itself and says where for a while.
 * [topPx], [endPx]: the room between the turn card and what's along the bottom, on the right; [leftTop], [leftEnd]: on the left; from the top of this box.
 */
@Composable
internal fun WeatherHud(engine: NavEngine, topPx: Float, brandPx: Float, endPx: Float, leftTop: Float, leftEnd: Float, modifier: Modifier) {
    val wx = engine.driveWx ?: return
    val left = engine.eta?.dist ?: return
    val prefs = engine.prefs
    val right = prefs.s(PreferenceKeys.WX_HUD_SIDE, "right") != "left"
    val f = isImperial(prefs)
    // (looked at again every 200 m at most: the distance changes many times a second)
    val at = Math.round(left / 200.0) * 200.0
    val now = remember(wx, at) { RouteWeather.here(wx.points, at) } ?: return
    val ahead = remember(wx, at) { RouteWeather.next(wx.points, at) }
    var open by remember { mutableStateOf(false) }
    var page by remember { mutableIntStateOf(prefs.i(PreferenceKeys.WX_HUD_PAGE, 0).coerceIn(0, 2)) }
    // something new ahead: shown as a pill for twenty seconds, and again over the last ten kilometres before it
    var told by remember { mutableStateOf("") }
    var telling by remember { mutableStateOf(false) }
    val close = ahead != null && ahead.far in 1.0..10_000.0
    LaunchedEffect(ahead?.kind, close) { if (ahead != null) { val k = ahead.kind + close; if (k != told) { told = k; telling = true; delay(20_000); telling = false } } else { told = ""; telling = false } }
    // (swiped away: quiet until something else comes up)
    var quiet by remember { mutableStateOf("") }
    val pill = ahead != null && !open && (telling || close) && quiet != ahead.kind + close
    val shown = if (pill) (if (ahead!!.kind == "ice") 2 else 1) else page

    val dens = LocalDensity.current
    var boxTop by remember { mutableFloatStateOf(0f) }
    var tall by remember { mutableIntStateOf(0) }
    val gap = with(dens) { 8.dp.toPx() }
    Box(modifier.fillMaxSize().onGloballyPositioned { val y = it.positionInRoot().y; if (y != boxTop) boxTop = y }) {
        val lo = if (right) topPx + brandPx else leftTop; val hi = ((if (right) endPx else leftEnd) - tall).coerceAtLeast(lo)
        var place by remember { mutableIntStateOf(prefs.i(PreferenceKeys.WX_HUD_Y, -1)) }
        val saved = prefs.i(PreferenceKeys.WX_HUD_Y, -1)
        LaunchedEffect(saved) { place = saved }
        fun y(): Float {
            val keys = KeysSpot.rect
            val ka = keys.top - boxTop - gap; val kb = keys.bottom - boxTop + gap
            val busy = right && keys.height > 0f
            val want = (if (place < 0) (if (busy) kb else lo) else lo + (hi - lo) * place / 1000f).coerceIn(lo, hi)
            if (!busy || want >= kb || want + tall <= ka) return want
            // (on the buttons: just above or just below them, whichever is nearer and has room)
            val up = ka - tall; val canUp = up >= lo; val canDown = kb <= hi
            return if (canUp && (!canDown || want + tall / 2f < (ka + kb) / 2f)) up else if (canDown) kb else want
        }
        val glide by animateFloatAsState(y(), if (AppLook.anim) spring(0.85f, Spring.StiffnessMediumLow) else snap(), label = "wx")
        var held by remember { mutableStateOf(false) }
        val haptic = LocalHapticFeedback.current
        AnimatedVisibility(!open && !KeysSpot.open && tall >= 0, Modifier.align(if (right) Alignment.TopEnd else Alignment.TopStart).offset { IntOffset(0, (if (held) y() else glide).toInt()) },
            enter = if (AppLook.anim) fadeIn(tween(200)) + scaleIn(spring(0.7f, 500f), 0.8f) else EnterTransition.None, exit = if (AppLook.anim) fadeOut(tween(120)) + scaleOut(tween(120), 0.9f) else ExitTransition.None) {
            val pages by rememberUpdatedState(shown)
            Column(Modifier.onSizeChanged { tall = it.height }.padding(horizontal = 12.dp)
                .holdToSlide(onStart = { held = true; try { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } catch (_: Exception) { }
                        // (from where it is now, wherever that came from)
                        place = if (hi > lo) ((y() - lo) / (hi - lo) * 1000).toInt().coerceIn(0, 1000) else 0; slid = place.toFloat() },
                    onEnd = { held = false; prefs.put(PreferenceKeys.WX_HUD_Y, place) }) { dy -> if (hi > lo) { slid = (slid + dy / (hi - lo) * 1000f).coerceIn(0f, 1000f); place = slid.toInt() } }
                .pointerInput(Unit) {
                    var far = 0f
                    detectHorizontalDragGestures(onDragStart = { far = 0f }, onDragEnd = {
                        if (Math.abs(far) > 24.dp.toPx()) { telling = false; quiet = told; page = (pages + (if (far < 0) 1 else 2)) % 3; prefs.put(PreferenceKeys.WX_HUD_PAGE, page) }
                    }) { ch, d -> ch.consume(); far += d }
                }, horizontalAlignment = if (right) Alignment.End else Alignment.Start) {
                Bubble(engine, now, if (pill) ahead else null, shown, f, right, wx, at) { open = true }
            }
        }
        // ---- opened: over the map under the turn card, closed by itself
        AnimatedVisibility(open, Modifier.align(Alignment.TopCenter).offset { IntOffset(0, topPx.toInt()) }.padding(horizontal = 14.dp),
            enter = if (AppLook.anim) fadeIn(tween(180)) + scaleIn(spring(0.8f, 480f), 0.9f) else EnterTransition.None, exit = if (AppLook.anim) fadeOut(tween(130)) + scaleOut(tween(130), 0.94f) else ExitTransition.None) {
            WayCard(engine, wx, now, ahead, at, f) { open = false }
        }
    }
}

/** (the slide in progress, finer than the thousandths that are kept) */
private var slid = 0f

private fun face(p: RouteWeather.Point, ahead: RouteWeather.Ahead?, page: Int, f: Boolean, points: List<RouteWeather.Point>, left: Double): Face {
    val q = ahead?.worst ?: p
    return when (page) {
        0 -> Face(skyIcon(p.code, p.day), degrees(p.temp, f), "", skyTint(p.code, p.day), null)
        1 -> { val snow = q.cm >= 0.1; val v = if (snow) q.cm else q.mm
            val (n, u) = fallen(v, snow, f).let { it.substringBeforeLast(' ') to it.substringAfterLast(' ') }
            Face(if (snow) Icons.Rounded.AcUnit else Icons.Rounded.WaterDrop, n, u, if (snow) kindTint("snow") else RainInk, Math.sqrt((v / (if (snow) 3.0 else 5.0)).coerceIn(0.0, 1.0)).toFloat()) }
        // (how slippery it may get over the next half hour or so)
        else -> { val n = ahead?.worst?.chance("ice") ?: points.filter { left - it.left in -7_000.0..35_000.0 }.maxOfOrNull { it.chance("ice") } ?: p.chance("ice"); Face(Icons.Rounded.AcUnit, "$n", "%", IceInk, n / 100f) }
    }
}

@Composable
private fun Bubble(engine: NavEngine, now: RouteWeather.Point, ahead: RouteWeather.Ahead?, page: Int, f: Boolean, right: Boolean, wx: RouteWeather, left: Double, tap: () -> Unit) {
    val c = LocalVw.current
    val fill = c.surface.copy(alpha = 1f)
    // (the pill's text on the inner side, so the circle stays where it is)
    Row(Modifier.panel(6.dp, RoundedCornerShape(33.dp), fill).clickable(remember { MutableInteractionSource() }, null) { tap() }.then(if (AppLook.anim) Modifier.animateContentSize(spring(0.8f, 420f)) else Modifier), verticalAlignment = Alignment.CenterVertically) {
        if (right && ahead != null) Say(engine, ahead, f, Modifier.padding(start = 18.dp, end = 9.dp), Alignment.End)
        AnimatedContent(page, transitionSpec = {
            if (!AppLook.anim) EnterTransition.None togetherWith ExitTransition.None
            else { val d = if ((targetState - initialState + 3) % 3 == 1) 1 else -1; (slideInHorizontally(spring(0.8f, 420f)) { it * d } + fadeIn(tween(160)) togetherWith slideOutHorizontally(tween(180)) { -it * d } + fadeOut(tween(120))) using SizeTransform(clip = true) }
        }, label = "page") { p -> Disc(face(now, ahead, p, f, wx.points, left)) }
        if (!right && ahead != null) Say(engine, ahead, f, Modifier.padding(start = 9.dp, end = 18.dp), Alignment.Start)
    }
    if (ahead == null) Row(Modifier.padding(top = 6.dp).size(66.dp, 5.dp), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)) {
        for (i in 0..2) Box(Modifier.size(if (i == page) 13.dp else 5.dp, 5.dp).background(if (i == page) c.text else lerp(c.tile, c.text, 0.25f).copy(alpha = 1f), CircleShape))
    }
}

@Composable
private fun Disc(x: Face) {
    val c = LocalVw.current
    val part by animateFloatAsState(x.ring ?: 0f, if (AppLook.anim) spring(0.8f, 200f) else snap(), label = "ring")
    val track = lerp(c.tile, c.text, 0.05f).copy(alpha = 1f); val tint = x.tint.read()
    Column(Modifier.size(66.dp).drawBehind {
        if (x.ring != null) { val w = 4.5.dp.toPx(); val s = Size(size.width - w - 3.dp.toPx(), size.height - w - 3.dp.toPx()); val o = Offset((size.width - s.width) / 2, (size.height - s.height) / 2)
            drawArc(track, 0f, 360f, false, o, s, style = Stroke(w))
            if (part > 0.01f) drawArc(tint, -90f, 360f * part, false, o, s, style = Stroke(w, cap = StrokeCap.Round))
        }
    }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(x.icon, null, tint = tint, modifier = Modifier.size(if (x.unit.isEmpty()) 22.dp else 17.dp))
        Tight(x.value, if (x.unit.isEmpty()) 17.sp else 15.5.sp, c.text)
        if (x.unit.isNotEmpty()) Tight(x.unit, 11.sp, c.sub)
    }
}

@Composable
private fun headline(x: RouteWeather.Ahead, engine: NavEngine) =
    if (x.far > 0) L.t("{0} in {1}", kindWord(x.kind), Geo.fmtDist(x.far, engine.imperial)) else if (x.mins >= 10) L.t("{0} for about {1} min", kindWord(x.kind), Math.round(x.mins / 5.0) * 5) else kindWord(x.kind)

@Composable
private fun Say(engine: NavEngine, x: RouteWeather.Ahead, f: Boolean, modifier: Modifier, side: Alignment.Horizontal) {
    val c = LocalVw.current
    val town = engine.wxTowns[x.first.cell].orEmpty()
    LaunchedEffect(x.first.cell) { engine.nameRoutePoints(listOf(x.first)) }
    Column(modifier, horizontalAlignment = side, verticalArrangement = Arrangement.spacedBy((-2).dp)) {
        Words(headline(x, engine), 15.sp, kindTint(x.kind).read())
        Words(when (x.kind) { "ice" -> (if (town.isEmpty()) "" else "$town, ") + degrees(x.worst.temp, f); else -> L.t("up to {0}", fallen(if (x.kind == "snow") x.worst.cm else x.worst.mm, x.kind == "snow", f) + "/h") }, 12.5.sp, c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold)
    }
}

/** Opened: what matters in short, and a swipe further the places on the way with the weather when you're there. */
@Composable
private fun WayCard(engine: NavEngine, wx: RouteWeather, now: RouteWeather.Point, ahead: RouteWeather.Ahead?, left: Double, f: Boolean, close: () -> Unit) {
    val c = LocalVw.current
    val state = rememberPagerState { 2 }
    var touched by remember { mutableIntStateOf(0) }
    LaunchedEffect(touched, state.currentPage) { delay(if (state.currentPage == 0) 8_000 else 14_000); close() }
    val rest = remember(wx, left) { wx.points.filter { it.left <= left + 1500.0 }.ifEmpty { listOf(now) } }
    val places = remember(rest) { RouteWeather(rest).shown(listOf("rain", "ice", "snow"), 5) }
    LaunchedEffect(places) { engine.nameRoutePoints(places) }
    val top = ahead?.let { kindTint(it.kind) } ?: skyTint(now.code, now.day)
    Column(Modifier.fillMaxWidth().panel(12.dp, RoundedCornerShape(28.dp), c.surface.copy(alpha = 1f)).clickable(remember { MutableInteractionSource() }, null) { touched++ }.padding(10.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (ahead == null) skyIcon(now.code, now.day) else if (ahead.kind == "rain") Icons.Rounded.WaterDrop else hintLook(ahead.kind).icon, null, tint = top.read(), modifier = Modifier.size(31.dp))
            Words(degrees(now.temp, f), 30.sp, c.text, Modifier.padding(start = 9.dp, end = 11.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                Words(if (ahead != null) headline(ahead, engine) else L.t("Stays dry"), 16.sp, c.text)
                val p = ahead?.first ?: rest.last(); val town = engine.wxTowns[p.cell].orEmpty(); val time = Clock.hm(p.atMs)
                Words(if (town.isEmpty()) L.t("Around {0}", time) else L.t("Near {0}, around {1}", town, time), 13.sp, c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
            Box(Modifier.size(40.dp).clip(CircleShape).background(c.tile).clickable { close() }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.ExpandLess, L.t("Close"), tint = c.text, modifier = Modifier.size(24.dp)) }
        }
        HorizontalPager(state, Modifier.fillMaxWidth(), pageSpacing = 12.dp, verticalAlignment = Alignment.Top) { i -> if (i == 0) InShort(rest, f, engine) else OnTheWay(engine, places, f) }
        Row(Modifier.fillMaxWidth().padding(top = 9.dp), Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)) {
            for (i in 0..1) Box(Modifier.size(if (i == state.currentPage) 18.dp else 6.dp, 6.dp).background(if (i == state.currentPage) c.accent else c.sub.copy(alpha = 0.4f), CircleShape))
        }
    }
}

@Composable
private fun InShort(rest: List<RouteWeather.Point>, f: Boolean, engine: NavEngine) {
    val c = LocalVw.current
    val snow = rest.maxOf { it.cm } >= 0.1 && rest.maxOf { it.chance("snow") } > rest.maxOf { it.chance("rain") }
    val wet = rest.maxByOrNull { if (snow) it.cm else it.mm } ?: return
    val gust = rest.maxOf { it.gust }
    @Composable fun RowScope.one(icon: ImageVector, value: String, word: String, tint: Color) = Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(tint.copy(alpha = 0.17f).compositeOver(c.surface.copy(alpha = 1f))).padding(horizontal = 11.dp, vertical = 9.dp)) {
        Icon(icon, null, tint = tint.read(), modifier = Modifier.size(20.dp)); Words(value, 16.sp, tint.read(), Modifier.padding(top = 2.dp)); Words(word, 12.sp, c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        one(if (snow) Icons.Rounded.AcUnit else Icons.Rounded.WaterDrop, fallen(if (snow) wet.cm else wet.mm, snow, f) + "/h", (if (snow) L.t("Snow") else L.t("Rain")) + " ${rest.maxOf { it.chance(if (snow) "snow" else "rain") }} %", if (snow) kindTint("snow") else RainInk)
        one(Icons.Rounded.AcUnit, "~${rest.maxOf { it.chance("ice") }} %", L.t("Ice"), IceInk)
        one(Icons.Rounded.Air, if (engine.imperial) "${Math.round(gust / 1.609344)} mph" else "${Math.round(gust)} km/h", L.t("Wind"), Color(0xFFA9D8B8))
    }
}

@Composable
private fun OnTheWay(engine: NavEngine, points: List<RouteWeather.Point>, f: Boolean) {
    val c = LocalVw.current
    fun tint(p: RouteWeather.Point) = if (p.chance("ice") >= 40) IceInk else if (p.cm >= 0.1) kindTint("snow") else if (p.mm >= 0.1) RainInk else c.accent
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.tile).padding(horizontal = 4.dp, vertical = 9.dp)) {
        points.forEachIndexed { i, p ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Words(if (i == 0) L.t("Now") else Clock.hm(p.atMs), 12.sp, c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold)
                Icon(skyIcon(p.code, p.day), null, tint = skyTint(p.code, p.day).read(), modifier = Modifier.padding(vertical = 3.dp).size(25.dp))
                Words(degrees(p.temp, f), 17.sp, c.text)
                // the way itself, each half in the colour of the weather there
                val own = tint(p).read(); val dot = c.tile
                Box(Modifier.fillMaxWidth().height(18.dp).drawBehind {
                    val y = size.height / 2; val m = size.width / 2; val h = 5.dp.toPx()
                    if (i > 0) drawRect(own.copy(alpha = 0.75f), Offset(0f, y - h / 2), Size(m, h))
                    if (i < points.size - 1) drawRect(own.copy(alpha = 0.75f), Offset(m, y - h / 2), Size(m, h))
                    drawCircle(dot, 8.5.dp.toPx(), Offset(m, y)); drawCircle(Color.White, 5.5.dp.toPx(), Offset(m, y))
                })
                Words(if (i == points.size - 1) L.t("Destination") else engine.wxTowns[p.cell].orEmpty().ifEmpty { "–" }, 11.5.sp, c.sub, Modifier.padding(horizontal = 1.dp), androidx.compose.ui.text.font.FontWeight.Bold)
                val v = if (p.cm >= 0.1) p.cm else p.mm
                Words(if (v >= 0.05) fallen(v, p.cm >= 0.1, f) else "–", 12.5.sp, if (v >= 0.05) RainInk.read() else c.sub)
                val ice = p.chance("ice"); val rain = maxOf(p.chance("rain"), p.chance("snow"))
                Words(if (ice >= 40) L.t("Ice") else if (rain >= 10) "$rain %" else "", 11.5.sp, if (ice >= 40) IceInk.read() else c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        }
    }
}

/** The circle at its side of a small map, for the settings. */
@Composable
internal fun androidx.compose.foundation.layout.BoxScope.WeatherHudSample(right: Boolean, y: Int) {
    val c = navVw(LocalVw.current)
    val at = if (y < 0) 0f else y / 1000f * 2f - 1f
    Box(Modifier.align(androidx.compose.ui.BiasAlignment(if (right) 1f else -1f, at)).padding(12.dp).background(c.surface.copy(alpha = 1f), CircleShape)) {
        androidx.compose.runtime.CompositionLocalProvider(LocalVw provides c) { Disc(Face(Icons.Rounded.WaterDrop, String.format(L.locale, "%.1f", 2.4), "mm", RainInk, 0.7f)) }
    }
}
