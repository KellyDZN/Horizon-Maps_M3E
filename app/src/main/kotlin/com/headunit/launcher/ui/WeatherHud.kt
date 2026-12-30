package com.headunit.launcher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springHud as spring
import com.headunit.launcher.ui.tweenHud as tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.clipRect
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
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

/** Where the two map buttons and the music player are on the screen, and whether the buttons' menu is open: the weather circle keeps clear of them. */
internal object KeysSpot { var rect by mutableStateOf(Rect.Zero); var open by mutableStateOf(false); var music by mutableStateOf(Rect.Zero)
    /** The map pill's menu, and the music capsule: only one is open at a time. */
    var menu by mutableStateOf(false); var player by mutableStateOf(false) }

/** What falls: "0,8 mm", "1,5 cm" of snow; inches where degrees are in Fahrenheit. */
internal fun fallen(v: Double, snow: Boolean, inches: Boolean): String =
    if (inches) String.format(L.locale, "%.2f in", v / (if (snow) 2.54 else 25.4)) else String.format(L.locale, "%.1f", v) + (if (snow) " cm" else " mm")

private val RainInk = Color(0xFF5BB8FF)
private val IceInk = Color(0xFF9FE0FF)
internal fun kindTint(k: String) = when (k) { "ice" -> IceInk; "snow" -> Color(0xFFF1F4FF); "thunder" -> Color(0xFFC9B8FF); else -> RainInk }
@Composable internal fun kindWord(k: String) = when (k) { "ice" -> L.t("Ice"); "snow" -> L.t("Snow"); "thunder" -> L.t("Thunderstorm"); else -> L.t("Rain") }

/** One page of the circle: its sign, the number, the unit small under it, and how full the ring is (none: no ring). */
private class Face(val icon: ImageVector, val value: String, val unit: String, val tint: Color, val ring: Float?)

/**
 * The weather on the way while navigating (upright screen): a circle at the side of the map. A swipe goes between the sky, what's falling
 * and how slippery it may be; a tap opens a card with the way's weather and the next one closes it; held, it goes up, down or to the other side. What's
 * coming up is said by a card under the turn card (WarnCard.kt); the circle always stays as small as it is.
 * [cardPx]: under the turn card, where the opened card goes; [lo], [end]: the room for the circle, both from the top of this box; [pct]: the
 * speedometer's size, which is the circle's too; [onCard]: how much room the opened card takes (0 while closed); [onTop]: nothing stands on it, so it can be slid up; [wide]: the screen's width.
 */
@Composable
internal fun WeatherHud(engine: NavEngine, cardPx: Float, lo: Float, end: Float, right: Boolean, pct: Float, onTop: Boolean, wide: Float, modifier: Modifier,
                       mover: HudMover, targets: () -> List<HudTarget>, rise: CardRise, onCard: (Float) -> Unit, drop: (HudTarget?) -> Boolean) {
    val wx = engine.driveWx ?: return
    val left = engine.eta?.dist ?: return
    val prefs = engine.prefs
    val size = pct
    val f = isImperial(prefs)
    // (looked at again every 200 m at most: the distance changes many times a second)
    val at = Math.round(left / 200.0) * 200.0
    val now = remember(wx, at) { RouteWeather.here(wx.points, at) } ?: return
    val ahead = remember(wx, at) { RouteWeather.next(wx.points, at) }
    var open by remember { mutableStateOf(false) }
    val told by androidx.compose.runtime.rememberUpdatedState(onCard)
    var cardTall by remember { mutableIntStateOf(0) }
    androidx.compose.runtime.SideEffect { told(if (open) cardTall.toFloat() else 0f) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { told(0f) } }
    var page by remember { mutableIntStateOf(prefs.i(PreferenceKeys.WX_HUD_PAGE, 0).coerceIn(0, 2)) }
    val shown = page

    val dens = LocalDensity.current
    var boxTop by remember { mutableFloatStateOf(0f) }
    var tall by remember { mutableIntStateOf(0) }
    val gap = with(dens) { 8.dp.toPx() }
    Box(modifier.fillMaxSize().onGloballyPositioned { val y = it.positionInRoot().y; if (y != boxTop) boxTop = y }) {
        val hi = (end - tall).coerceAtLeast(lo)
        // (thousandths of the way up from its place at the bottom)
        var place by remember { mutableIntStateOf(prefs.i(PreferenceKeys.WX_HUD_Y, 0).coerceIn(0, 1000)) }
        val saved = prefs.i(PreferenceKeys.WX_HUD_Y, 0).coerceIn(0, 1000)
        LaunchedEffect(saved) { place = saved }
        // (the buttons and the music player on the same side: it goes just above or just below them, whichever is nearer and has room)
        fun busy(): List<Rect> = listOf(KeysSpot.rect, KeysSpot.music).filter { it.height > 0f && (it.center.x > wide / 2) == right }
        fun y(at: Int): Float {
            val want = hi - (hi - lo) * (if (onTop) at else 0) / 1000f
            val taken = busy().map { (it.top - boxTop - gap) to (it.bottom - boxTop + gap) }
            fun free(v: Float) = v >= lo - 1f && v <= hi + 1f && taken.none { v < it.second - 1f && v + tall > it.first + 1f }
            if (free(want)) return want
            return taken.flatMap { listOf(it.first - tall, it.second) }.filter { free(it) }.minByOrNull { Math.abs(it - want) } ?: want
        }
        // (the opened player can take the whole side: then the circle goes until it's folded again)
        // (only the tall ones of the older designs: with the others it always stays)
        val blocked = KeysSpot.music.let { m -> m.height > 200f * dens.density && (m.center.x > wide / 2) == right && y(place).let { at -> at < m.bottom - boxTop && at + tall > m.top - boxTop } }
        val glide = remember(mover.landed["wx"]) { androidx.compose.animation.core.Animatable(-1f) }
        val goal = y(place)
        LaunchedEffect(glide, goal) { if (glide.value < 0f || !AppLook.anim) glide.snapTo(goal) else glide.animateTo(goal, spring(0.85f, Spring.StiffnessMediumLow)) }
        val slide = remember { androidx.compose.animation.core.Animatable(0f) }
        val up = swipesUp(prefs, PreferenceKeys.SWIPE_WX)
        AnimatedVisibility(!blocked && !(right && KeysSpot.open), Modifier.align(if (right) Alignment.TopEnd else Alignment.TopStart).offset {
            // (as the trip card comes up it goes along, from wherever it was slid to onto the top of its column)
            val at = if (glide.value < 0f) goal else glide.value; IntOffset(0, Math.round(at + (hi - at) * rise.share - rise.up)) },
            enter = if (AppLook.anim) fadeIn(tween(200)) + scaleIn(spring(0.7f, 500f), 0.8f) else EnterTransition.None, exit = if (AppLook.anim) fadeOut(tween(120)) + scaleOut(tween(120), 0.9f) else ExitTransition.None) {
            // (in the middle over the speedometer, whatever their sizes)
            Column(Modifier.onSizeChanged { if (it.height > 0) tall = it.height }.padding(horizontal = (16f + 52f * (pct - size)).coerceAtLeast(8f).dp)
                .liftable(mover, "wx", true, targets) { t, by ->
                    if (t != null) drop(t)
                    else if (!onTop || hi <= lo) false
                    else {
                        // (let go on its own side: it stays at that height)
                        val at = (y(place) + by.y).coerceIn(lo, hi)
                        val p = ((hi - at) / (hi - lo) * 1000).toInt().coerceIn(0, 1000)
                        place = p; prefs.put(PreferenceKeys.WX_HUD_Y, p)
                        true
                    }
                }
                .swipeOn(up, slide) { d -> page = (page + d + 3) % 3; prefs.put(PreferenceKeys.WX_HUD_PAGE, page) }) {
                val base = LocalDensity.current
                androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides androidx.compose.ui.unit.Density(base.density * size, 1f)) {
                Bubble(now, ahead, shown, up, f, wx, at, open) { open = !open }
                }
            }
        }
        // ---- opened: over the map under the turn card, until the circle is tapped again
        val under = animateFloatAsState(cardPx, if (AppLook.anim) spring(0.85f, 300f) else snap(), label = "under")
        AnimatedVisibility(open, Modifier.align(Alignment.TopCenter).offset { IntOffset(0, under.value.toInt()) }.onSizeChanged { if (it.height > cardTall || open && it.height > 0) cardTall = it.height }.padding(horizontal = 14.dp),
            enter = if (AppLook.anim) fadeIn(tween(180)) + scaleIn(spring(0.72f, 380f), 0.86f, TransformOrigin(0.5f, 0f)) + slideInVertically(spring(0.8f, 380f)) { -it / 6 } else EnterTransition.None,
            exit = if (AppLook.anim) fadeOut(tween(150)) + scaleOut(tween(170), 0.9f, TransformOrigin(0.5f, 0f)) else ExitTransition.None) {
            WayCard(engine, wx, now, ahead, at, f)
        }
    }
}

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
private fun Bubble(now: RouteWeather.Point, ahead: RouteWeather.Ahead?, page: Int, up: Boolean, f: Boolean, wx: RouteWeather, left: Double, open: Boolean, tap: () -> Unit) {
    val c = LocalVw.current
    // (what's coming up is on its card; here it only counts once it's close, so the figure is the weather you're in for)
    val near = ahead?.takeIf { it.far <= 10_000.0 }
    // (lit in the theme's colour while its card is open)
    val lit = animateFloatAsState(if (open) 1f else 0f, if (AppLook.anim) spring(0.7f, 260f) else snap(), label = "lit")
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed && AppLook.anim) 1f else 0f, spring(0.45f, 500f), label = "press")
    val rim = remember(c.accent) { lavaRing(c.accent) ?: SolidColor(c.accent) }
    Box(Modifier.graphicsLayer { val s = 1f - 0.07f * press.value; scaleX = s; scaleY = s }.panel(6.dp, CircleShape, c.surface.copy(alpha = 1f)).drawWithContent {
        val v = lit.value.coerceIn(0f, 1f)
        if (v > 0.01f) drawCircle(c.accent, alpha = 0.16f * v)
        drawContent()
        if (v > 0.01f) { val w = 3.dp.toPx(); drawCircle(rim, size.minDimension / 2 - w / 2, alpha = v, style = Stroke(w)) }
    }.clickable(src, null) { tap() }) {
        AnimatedContent(page, transitionSpec = {
            if (!AppLook.anim) EnterTransition.None togetherWith ExitTransition.None
            else { val d = if ((targetState - initialState + 3) % 3 == 1) 1 else -1
                (if (up) slideInVertically(spring(0.8f, 420f)) { it * d } + fadeIn(tween(160)) togetherWith slideOutVertically(tween(180)) { -it * d } + fadeOut(tween(120))
                else slideInHorizontally(spring(0.8f, 420f)) { it * d } + fadeIn(tween(160)) togetherWith slideOutHorizontally(tween(180)) { -it * d } + fadeOut(tween(120))) using SizeTransform(clip = true) }
        }, label = "page") { p -> Disc(face(now, near, p, f, wx.points, left)) }
    }
}

@Composable
private fun Disc(x: Face) {
    val c = LocalVw.current
    val part by animateFloatAsState(x.ring ?: 0f, if (AppLook.anim) spring(0.8f, 200f) else snap(), label = "ring")
    val track = lerp(c.tile, c.text, 0.05f).copy(alpha = 1f); val tint = x.tint.read()
    // (as large as the speedometer, 104, and kept well inside its ring)
    Column(Modifier.size(104.dp).drawBehind {
        val w = 5.5.dp.toPx(); val i = 4.5.dp.toPx() + w / 2; val s = Size(size.width - 2 * i, size.height - 2 * i); val o = Offset(i, i)
        drawArc(track, 0f, 360f, false, o, s, style = Stroke(w))
        if (x.ring != null && part > 0.01f) drawArc(tint, -90f, 360f * part, false, o, s, style = Stroke(w, cap = StrokeCap.Round))
    }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val plain = x.unit.isEmpty()
        Icon(x.icon, null, tint = tint, modifier = Modifier.size(if (plain) 31.dp else 20.dp))
        Snug(x.value, if (plain || x.value.length <= 3) 28.sp else 23.sp, 30.sp, c.text)
        if (!plain) Snug(x.unit, 13.sp, 14.sp, c.sub)
    }
}

/** A line of figures no taller than [high]: the font's own room above and below pushed the sign and the unit onto the ring. */
@Composable
private fun Snug(s: String, f: androidx.compose.ui.unit.TextUnit, high: androidx.compose.ui.unit.TextUnit, color: Color) = androidx.compose.material3.Text(s, color = color, maxLines = 1, softWrap = false,
    style = androidx.compose.ui.text.TextStyle(fontFamily = AppFont, fontSize = f, lineHeight = high, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold, fontFeatureSettings = "tnum",
        platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false),
        lineHeightStyle = androidx.compose.ui.text.style.LineHeightStyle(androidx.compose.ui.text.style.LineHeightStyle.Alignment.Center, androidx.compose.ui.text.style.LineHeightStyle.Trim.None)))

@Composable
internal fun headline(x: RouteWeather.Ahead, engine: NavEngine) =
    if (x.far > 0) L.t("{0} in {1}", kindWord(x.kind), Geo.fmtDist(x.far, engine.imperial)) else if (x.mins >= 10) L.t("{0} for about {1} min", kindWord(x.kind), Math.round(x.mins / 5.0) * 5) else kindWord(x.kind)

/** Opened: what matters in short, and a swipe further the places on the way with the weather when you're there. */
@Composable
private fun WayCard(engine: NavEngine, wx: RouteWeather, now: RouteWeather.Point, ahead: RouteWeather.Ahead?, left: Double, f: Boolean) {
    val c = LocalVw.current
    val state = rememberPagerState { 2 }
    val rest = remember(wx, left) { wx.points.filter { it.left <= left + 1500.0 }.ifEmpty { listOf(now) } }
    val places = remember(rest) { RouteWeather(rest).shown(listOf("rain", "ice", "snow"), 5) }
    LaunchedEffect(places) { engine.nameRoutePoints(places) }
    val top = ahead?.let { kindTint(it.kind) } ?: skyTint(now.code, now.day)
    Column(Modifier.fillMaxWidth().panel(12.dp, RoundedCornerShape(34.dp), c.surface.copy(alpha = 1f)).clickable(remember { MutableInteractionSource() }, null) { }.padding(12.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, top = 2.dp, bottom = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (ahead == null) skyIcon(now.code, now.day) else if (ahead.kind == "rain") Icons.Rounded.WaterDrop else hintLook(ahead.kind).icon, null, tint = top.read(), modifier = Modifier.size(33.dp).spinIn(-40f))
            Words(degrees(now.temp, f), 30.sp, c.text, Modifier.padding(start = 9.dp, end = 11.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                Words(if (ahead != null) headline(ahead, engine) else L.t("Stays dry"), 16.sp, c.text)
                val p = ahead?.first ?: rest.last(); val town = engine.wxTowns[p.cell].orEmpty(); val time = Clock.hm(p.atMs)
                Words(if (town.isEmpty()) L.t("Around {0}", time) else L.t("Near {0}, around {1}", town, time), 13.sp, c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold)
            }
        }
        HorizontalPager(state, Modifier.fillMaxWidth(), pageSpacing = 12.dp, verticalAlignment = Alignment.Top) { i -> if (i == 0) InShort(rest, f, engine) else OnTheWay(engine, places, f) }
        Row(Modifier.fillMaxWidth().padding(top = 9.dp), Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)) {
            for (i in 0..1) { val w by androidx.compose.animation.core.animateDpAsState(if (i == state.currentPage) 18.dp else 6.dp, spring(0.6f, 500f), label = "dot"); Box(Modifier.size(w, 6.dp).background(if (i == state.currentPage) c.accent else c.sub.copy(alpha = 0.4f), CircleShape)) }
        }
    }
}

@Composable
private fun InShort(rest: List<RouteWeather.Point>, f: Boolean, engine: NavEngine) {
    val c = LocalVw.current
    val snow = rest.maxOf { it.cm } >= 0.1 && rest.maxOf { it.chance("snow") } > rest.maxOf { it.chance("rain") }
    val wet = rest.maxByOrNull { if (snow) it.cm else it.mm } ?: return
    val gust = rest.maxOf { it.gust }
    // (the rings fill as the card opens)
    val grow = remember { Animatable(if (AppLook.anim) 0f else 1f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, spring(0.75f, 90f)) }
    val track = lerp(c.tile, c.text, 0.04f).copy(alpha = 1f)
    @Composable fun RowScope.one(icon: ImageVector, value: String, unit: String, word: String, tint: Color, part: Double) = Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val ink = tint.read(); val full = part.coerceIn(0.0, 1.0).toFloat()
        Column(Modifier.size(86.dp).drawBehind {
            val w = 6.5.dp.toPx(); val o = Offset(w / 2, w / 2); val s = Size(size.width - w, size.height - w)
            drawArc(track, 0f, 360f, false, o, s, style = Stroke(w))
            if (full > 0.005f) drawArc(ink, -90f, 360f * (full * grow.value).coerceIn(0f, 1f), false, o, s, style = Stroke(w, cap = StrokeCap.Round))
        }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = ink, modifier = Modifier.size(18.dp).spinIn(-90f))
            Snug(value, if (value.length <= 3) 21.sp else 18.sp, 23.sp, c.text)
            Snug(unit, 11.sp, 12.sp, c.sub)
        }
        Words(word, 13.sp, c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold)
    }
    Row(Modifier.fillMaxWidth().padding(top = 1.dp)) {
        val rain = rest.maxOf { it.chance(if (snow) "snow" else "rain") }; val ice = rest.maxOf { it.chance("ice") }
        val (n, u) = fallen(if (snow) wet.cm else wet.mm, snow, f).let { it.substringBeforeLast(' ') to it.substringAfterLast(' ') }
        one(if (snow) BoldGlyphs.flake else BoldGlyphs.drop, n, u, (if (snow) L.t("Snow") else L.t("Rain")) + " $rain %", if (snow) kindTint("snow") else RainInk, rain / 100.0)
        one(BoldGlyphs.flake, "$ice", "%", L.t("Ice"), IceInk, ice / 100.0)
        one(BoldGlyphs.wind, if (engine.imperial) "${Math.round(gust / 1.609344)}" else "${Math.round(gust)}", if (engine.imperial) "mph" else "km/h", L.t("Wind"), Color(0xFFA9D8B8), gust / 80.0)
    }
}

/** The weather at each place as one soft line: as high as it's warm, its colour going over from one place's weather to the next. */
@Composable
private fun OnTheWay(engine: NavEngine, points: List<RouteWeather.Point>, f: Boolean) {
    val c = LocalVw.current; val n = points.size
    if (n == 0) return
    fun tint(p: RouteWeather.Point) = if (p.chance("ice") >= 40) IceInk else if (p.cm >= 0.1) kindTint("snow") else if (p.mm >= 0.1) RainInk else c.accent
    val inks = points.map { tint(it).read() }
    // (from 34 below the top for the warmest to 72 for the coldest; less than 4 degrees apart stays a gentle line)
    val hot = points.maxOf { it.temp }; val span = (hot - points.minOf { it.temp }).coerceAtLeast(4.0)
    val high = points.map { (34 + 38 * (hot - it.temp) / span).toFloat() }
    val grow = remember { Animatable(if (AppLook.anim) 0f else 1f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, androidx.compose.animation.core.tween((900 / Pace.hud).toInt(), easing = androidx.compose.animation.core.FastOutSlowInEasing)) }
    val line = remember { Path() }; val area = remember { Path() }
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.tile).drawBehind {
        val k = density; val step = size.width / n; val floor = 112 * k; val edge = 8 * k
        fun x(i: Int) = step * (i + 0.5f)
        line.rewind(); line.moveTo(-edge, high[0] * k); line.lineTo(x(0), high[0] * k)
        for (i in 1 until n) { val a = x(i - 1); val b = x(i); val m = (b - a) * 0.45f; line.cubicTo(a + m, high[i - 1] * k, b - m, high[i] * k, b, high[i] * k) }
        line.lineTo(size.width + edge, high[n - 1] * k)
        area.rewind(); area.addPath(line); area.lineTo(size.width + edge, floor); area.lineTo(-edge, floor); area.close()
        val run: Brush = if (n == 1) SolidColor(inks[0]) else Brush.horizontalGradient(inks, x(0), x(n - 1))
        clipRect(right = size.width * grow.value) {
            drawPath(area, run, alpha = 0.34f)
            // (fading out downwards into the tile)
            drawRect(Brush.verticalGradient(listOf(c.tile.copy(alpha = 0f), c.tile), 34 * k, floor), Offset(0f, 34 * k), Size(size.width, floor - 34 * k + 1f))
            drawPath(line, run, style = Stroke(5 * k, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
        }
        for (i in 0 until n) { val s = ((grow.value * n - i) * 1.4f).coerceIn(0f, 1f); if (s > 0f) { drawCircle(c.tile, 9 * k * s, Offset(x(i), high[i] * k)); drawCircle(Color.White, 5.5f * k * s, Offset(x(i), high[i] * k)) } }
    }) {
        Row(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
            points.forEachIndexed { i, p ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.height(94.dp)) { Words(degrees(p.temp, f), 16.sp, c.text, Modifier.padding(top = (high[i] - 30f).coerceAtLeast(0f).dp)) }
                    Icon(skyIcon(p.code, p.day), null, tint = skyTint(p.code, p.day).read(), modifier = Modifier.size(22.dp))
                    Words(if (i == 0) L.t("Now") else Clock.hm(p.atMs), 12.5.sp, c.text, Modifier.padding(top = 3.dp))
                    Words(if (i == n - 1) L.t("Destination") else engine.wxTowns[p.cell].orEmpty().ifEmpty { "–" }, 11.5.sp, c.sub, Modifier.padding(horizontal = 2.dp), androidx.compose.ui.text.font.FontWeight.Bold)
                }
            }
        }
    }
}

/** The circle with example figures, for the settings. */
@Composable
internal fun WeatherPill() {
    val c = navVw(LocalVw.current)
    androidx.compose.runtime.CompositionLocalProvider(LocalVw provides c) {
        Box(Modifier.background(c.surface.copy(alpha = 1f), CircleShape)) { Disc(Face(Icons.Rounded.WaterDrop, String.format(L.locale, "%.1f", 2.4), "mm", RainInk, 0.7f)) }
    }
}
