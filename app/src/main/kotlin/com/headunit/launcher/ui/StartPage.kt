package com.headunit.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springStart as spring
import com.headunit.launcher.ui.tweenStart as tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.headunit.launcher.AppLook
import com.headunit.launcher.DriveHead
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Place
import com.headunit.launcher.PreferenceKeys
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * The upright start page (Settings › HUD › Start page): the weather on top, the map as a rounded window in the page, and under it the
 * search, your places and contacts, and the kinds of place looked for. Pulled up, the window gets smaller and the last destinations
 * come in; all the way up it's gone. A swipe sideways goes to the drives made (HistoryPage).
 *
 * The map itself always fills the screen: the page is drawn over it with a hole in it, so nothing of the map is laid out anew while
 * the window changes. Where the page is hangs on two numbers in StartUi, read only while placing and drawing.
 */

/** The design picked: "a1", "a2", "a3", or "stock" for the page as it was. */
internal fun startLook(engine: NavEngine): String = engine.prefs.s(PreferenceKeys.START_LOOK, "a1")

internal object StartUi {
    /** 0 the start page, 1 or -1 the drives made, in between while it slides. */
    var side by mutableFloatStateOf(0f)
    /** 0 at rest, 1 with the last destinations, 2 with them alone. */
    var pull by mutableFloatStateOf(0f)
    /** The window at rest, in pixels of the screen's box; 0 until it's known. */
    var top by mutableFloatStateOf(0f)
    var end by mutableFloatStateOf(0f)
    /** How far the map's buttons are from the screen's edge. */
    var inset by mutableFloatStateOf(0f)
    /** Its colour while it shows, for the strips behind the clock and the gesture bar. */
    var page by mutableStateOf<Color?>(null)
    /** The weather is folded out. */
    var wx by mutableStateOf(false)
    internal var wide = 1f
    internal var half = 0f

    /** The window's lower edge now. */
    fun edge(): Float { val p = pull; return if (p <= 1f) end + (half - end) * p else half + (top - half) * (p - 1f) }
    /** What stands in the window goes along with it: [at] how far down it stands, 0 to 1. */
    // (with a card at the bottom of the window they stand above it, and there's that much less to go)
    fun slide(at: Float): Offset { val e = end - ResumeSpot.px; return Offset(-side * wide, (minOf(edge(), e) - e) * at) }
    fun hides(): Float = smooth((pull - 1f) * 2.2f)
}

/** At the bottom of the start page's window and moving with it: aside with the page, up with its edge, and gone once the window is. */
internal fun Modifier.inWindow(high: Float): Modifier = graphicsLayer {
    val a = 1f - StartUi.hides(); alpha = a
    translationX = if (a > 0f) -StartUi.side * StartUi.wide else 9_999f
    if (StartUi.end > 0f) translationY = StartUi.edge() - ResumeSpot.px - high
}

/** Moves the page: the finger takes it over from whatever it was doing. */
internal class StartMove(private val scope: CoroutineScope) {
    private var up: Job? = null
    private var across: Job? = null
    /** Which page it was on as the finger came: a fifth of the way over is enough to go on. */
    private var started = 0f
    fun hold(sideways: Boolean) { (if (sideways) across else up)?.cancel(); if (sideways) started = Math.round(StartUi.side).toFloat() }

    private val first: Float get() = (StartUi.end - StartUi.half).coerceAtLeast(1f)
    private val second: Float get() = (StartUi.half - StartUi.top).coerceAtLeast(1f)
    private fun far(p: Float) = if (p <= 1f) p * first else first + (p - 1f) * second
    private fun share(y: Float) = if (y <= first) y / first else 1f + (y - first) / second

    /** Down is more; what it moved comes back. */
    fun drag(dy: Float): Float {
        val was = far(StartUi.pull); val to = (was - dy).coerceIn(0f, first + second)
        if (to != was) StartUi.pull = share(to)
        return was - to
    }
    fun to(p: Float, speed: Float = 0f) {
        up?.cancel()
        if (!AppLook.anim) { StartUi.pull = p; return }
        up = scope.launch { animate(StartUi.pull, p, speed, spring(0.92f, 230f, 0.002f)) { v, _ -> StartUi.pull = v.coerceIn(0f, 2f) } }
    }
    /** Let go with [speed], pixels a second. */
    fun drop(speed: Float, fast: Float) {
        val p = StartUi.pull; val low = kotlin.math.floor(p); val near = if (speed < -fast) low + 1f else if (speed > fast) (if (p == low) low - 1f else low) else Math.round(p).toFloat()
        to(near.coerceIn(0f, 2f), (-speed / (if (p < 1f) first else second)).coerceIn(-14f, 14f))
    }
    val between: Boolean get() = StartUi.pull.let { it > 0f && it < 2f && it != 1f }

    /** From the drives either way goes back: seen from there the start page is on both sides. */
    fun slide(dx: Float) {
        var s = StartUi.side
        if (s == 1f && dx < 0f) s = -1f else if (s == -1f && dx > 0f) s = 1f
        if (s != StartUi.side) started = s
        StartUi.side = (s - dx / StartUi.wide).coerceIn(-1f, 1f)
    }
    fun beside(s: Float, speed: Float = 0f) {
        across?.cancel()
        if (!AppLook.anim) { StartUi.side = s; return }
        across = scope.launch { animate(StartUi.side, s, speed, spring(0.95f, 320f, 0.001f)) { v, _ -> StartUi.side = v.coerceIn(-1f, 1f) } }
    }
    fun leave(speed: Float, fast: Float) {
        val s = StartUi.side; val v = -speed / StartUi.wide; val far = s - started
        val to = if (abs(speed) > fast) (if (v > 0f) (if (s < 0f) 0f else 1f) else (if (s > 0f) 0f else -1f)) else if (abs(far) < 0.2f) Math.round(started).toFloat() else if (abs(started) > 0.5f) 0f else if (far > 0f) 1f else -1f
        beside(to, v.coerceIn(-9f, 9f))
    }
}

/** Where things were last placed, for reading the finger on what moves with it, and what's folded away at the top. */
private class StartGeo { var x = 0f; var y = 0f; var hx = 0f; var fold = 0; val path = Path() }

private fun Modifier.moves(geo: StartGeo, move: StartMove, upToo: Boolean): Modifier = pointerInput(geo, move, upToo) {
    fun there(p: Offset) = if (upToo) Offset(p.x + geo.x, p.y + geo.y) else Offset(p.x + geo.hx, p.y)
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        var way = 0; var over0 = Offset.Zero; val v = VelocityTracker(); v.addPosition(down.uptimeMillis, there(down.position))
        val from = awaitTouchSlopOrCancellation(down.id) { ch, over ->
            if (abs(over.x) > abs(over.y) * 1.15f) { way = 1; over0 = over; ch.consume() } else if (upToo) { way = 2; over0 = over; ch.consume() }
        } ?: return@awaitEachGesture
        move.hold(way == 1)
        var last = there(from.position); v.addPosition(from.uptimeMillis, last)
        // (what it had moved by then counts too: a quick flick on a slow device can be all there is)
        if (way == 1) move.slide(over0.x) else move.drag(over0.y)
        drag(from.id) { ch ->
            val at = there(ch.position); v.addPosition(ch.uptimeMillis, at)
            if (way == 1) move.slide(at.x - last.x) else move.drag(at.y - last.y)
            last = at; ch.consume()
        }
        val s = v.calculateVelocity(); val fast = 380.dp.toPx()
        if (way == 1) move.leave(s.x, fast) else move.drop(s.y, fast)
    }
}

/** The page's colours: the cards a shade off the page, as nothing on it casts a shadow. */
@Composable
private fun startVw(): Vw {
    val c = LocalVw.current
    // (as dark as the cards while navigating; a fine line round the window keeps it apart from the map)
    return remember(c) { val page = c.surface.copy(alpha = 1f); c.copy(surface = page, tile = if (c.dark && !c.low) c.sub.copy(alpha = 0.09f).compositeOver(page) else c.tile.compositeOver(page)) }
}
private fun onCard(c: Vw): Vw = c.copy(surface = c.tile, tile = c.sub.copy(alpha = 0.12f).compositeOver(c.tile))

/** Shows the page while [up], and takes it away when it isn't: the window grows to the whole screen. */
@Composable
internal fun BoxScope.StartPage(engine: NavEngine, up: Boolean, high: Float, across: Float, locked: Boolean, hidden: Boolean, barAt: (Float) -> Unit, voice: () -> Unit, search: () -> Unit,
                                settings: () -> Unit, edit: (PlaceDraft) -> Unit, notices: @Composable () -> Unit) {
    val on = remember { Animatable(if (up) 1f else 0f) }
    var there by remember { mutableStateOf(up) }
    LaunchedEffect(up) {
        if (up) { there = true; if (AppLook.anim) on.animateTo(1f, tween(420, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f))) else on.snapTo(1f) }
        else if (there) { if (AppLook.anim) on.animateTo(0f, tween(300, easing = CubicBezierEasing(0.3f, 0f, 0.2f, 1f))) else on.snapTo(0f); there = false; StartUi.side = 0f; StartUi.pull = 0f }
    }
    if (up || there) StartBody(engine, up, { on.value }, high, across, locked, hidden, barAt, voice, search, settings, edit, notices)
}

@Composable
private fun BoxScope.StartBody(engine: NavEngine, up: Boolean, on: () -> Float, high: Float, across: Float, locked: Boolean, hidden: Boolean, barAt: (Float) -> Unit, voice: () -> Unit, search: () -> Unit,
                               settings: () -> Unit, edit: (PlaceDraft) -> Unit, notices: @Composable () -> Unit) {
    val real = LocalDensity.current
    // (everything is in the units of a page 411 wide, so it looks the same on every phone; not blown up on a tablet)
    val u = minOf(across / 411f, real.density * 1.35f)
    val dens = remember(u) { Density(u, 1f) }
    val bar = remember(u) { Density(u * 0.93f, 1f) }
    val scope = rememberCoroutineScope()
    val move = remember { StartMove(scope) }
    val geo = remember { StartGeo() }
    val c = startVw()
    val look = startLook(engine)
    val top = 5f * u + 56f * u * 0.93f + 8f * u
    DisposableEffect(Unit) { onDispose { engine.startCover = -1.0; engine.cardMoves(0.0); StartUi.wx = false; StartUi.page = null } }
    androidx.compose.runtime.SideEffect { val p = if (up && !hidden) c.surface else null; if (StartUi.page != p) StartUi.page = p }
    // your arrow stands in the lower part of the window, also as it gets smaller
    LaunchedEffect(up, high) {
        if (!up) { engine.startCover = -1.0; engine.cardMoves(0.0); return@LaunchedEffect }
        launch { snapshotFlow { StartUi.top to StartUi.end - ResumeSpot.px }.collect { (a, b) -> if (b > a) {
            engine.startCover = 1.0 - (a + 0.7 * (b - a)) / high - 0.09
            engine.cardOpenCover = 1.0 - (a + 0.68 * (StartUi.half - a)) / high - 0.085
        } } }
        snapshotFlow { StartUi.pull.coerceAtMost(1f) }.collect { engine.cardMoves(it.toDouble()) }
    }
    // a trip to carry on with, or a place sent from your phone: the list comes up, so it's seen
    LaunchedEffect(engine.resume != null, engine.phoneDest) { if (up && (engine.resume != null || engine.phoneDest != null)) engine.prefs.put(PreferenceKeys.START_LIST, "places"); if (up && (engine.resume != null || engine.phoneDest != null)) { move.beside(0f); if (StartUi.pull < 1f) move.to(1f) } }
    val raised by remember { derivedStateOf { StartUi.pull > 0.5f } }
    val aside by remember { derivedStateOf { StartUi.side != 0f } }
    val listed by remember { derivedStateOf { StartUi.pull > 0f } }
    // (the list is put together once the page has settled, so it's there when it's pulled up)
    var warm by remember { mutableStateOf(false) }
    // (and the drives made after it: put together only as it's swiped, the first swipe stuttered)
    var behind by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(1_500); warm = true; delay(1_500); behind = true }
    BackHandler(enabled = up && !hidden && (raised || aside)) { if (aside) move.beside(0f) else move.to(0f) }
    var shut by remember { mutableIntStateOf(0) }

    val line = presetEdge(c.surface) ?: androidx.compose.ui.graphics.lerp(c.surface, c.text, 0.1f)
    CompositionLocalProvider(LocalVw provides c, LocalDensity provides dens) {
        Box(Modifier.matchParentSize().drawBehind {
            // the page, with the map showing through its window
            val o = on(); val dx = -StartUi.side * size.width
            val a = StartUi.top; val b = StartUi.edge(); val r = 34f * u; val m = 10f * u
            geo.path.rewind(); geo.path.fillType = PathFillType.EvenOdd
            geo.path.addRect(Rect(-600f, -600f, size.width + 600f, size.height + 600f))
            if (b - a > 2f && abs(dx) < size.width) {
                val out = (1f - o) * r
                val box = Rect((m + dx) * o - out, a * o - out * 3f, (size.width - m + dx) * o + (size.width + out) * (1f - o), b * o + (size.height + out * 3f) * (1f - o))
                val round = minOf(r, box.height / 2)
                geo.path.addRoundRect(RoundRect(box, CornerRadius(round)))
            }
            drawPath(geo.path, c.surface)
            if (c.dark && b - a > 2f && abs(dx) < size.width) drawRoundRect(line, Offset(m + dx, a), Size(size.width - 2 * m, b - a), CornerRadius(minOf(r, (b - a) / 2)), alpha = ((o - 0.8f) * 5f).coerceIn(0f, 1f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(1.4f * u))
        })
        Box(Modifier.matchParentSize().graphicsLayer { val o = on(); translationY = (1f - o) * (size.height - StartUi.edge()).coerceAtLeast(0f); alpha = (o * 1.4f).coerceAtMost(1f)
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha }) {
            // (everything under the window can be taken hold of, so the finger is read on what holds it all)
            Layout(modifier = Modifier.layout { m, k ->
                val p = m.measure(k)
                layout(p.width, p.height) { val x = (-StartUi.side * p.width).roundToInt(); val y = StartUi.edge().roundToInt(); geo.x = x.toFloat(); geo.y = y.toFloat(); p.place(x, y) }
            }.moves(geo, move, true), content = {
                Column(Modifier.fillMaxWidth()) {
                    StartHead(engine, look, geo, edit) {
                        CompositionLocalProvider(LocalDensity provides bar) {
                            Box(Modifier.padding(horizontal = 11.dp).onGloballyPositioned { if (!hidden) barAt(it.positionInRoot().y) }.graphicsLayer { alpha = if (hidden) 0f else 1f }) {
                                StopSearch("", {}, if (locked) L.t("Tap the mic to search while driving") else L.t("Where to?"), false, false, remember { FocusRequester() }, c.surface, voice,
                                    locked = locked, up = !raised, downLabel = if (raised) L.t("Hide saved and recent") else L.t("Show saved and recent"), open = search, onSearch = {},
                                    onDown = { move.to(if (StartUi.pull > 0.5f) 0f else 1f) })
                            }
                        }
                    }
                }
                Box(Modifier.graphicsLayer { alpha = (StartUi.pull * 1.8f).coerceIn(0f, 1f) }) { if (warm || listed) StartList(engine, move, notices) }
            }) { parts, k ->
                val w = k.maxWidth; val h = k.maxHeight
                val head = parts[0].measure(Constraints(minWidth = w, maxWidth = w))
                // (as tall as it is with nothing folded away)
                val whole = head.height + geo.fold - (geo.fold * keep()).roundToInt()
                val end = maxOf(h - 20f * u - whole, top + 90f * u)
                StartUi.wide = w.toFloat(); StartUi.half = top + minOf(256f * u, (end - top) * 0.52f)
                if (StartUi.top != top) StartUi.top = top
                if (StartUi.end != end) StartUi.end = end
                if (StartUi.inset != 20f * u) StartUi.inset = 20f * u
                // (always as tall as it is with the window gone, so it isn't laid out anew on the way)
                val list = parts[1].measure(Constraints.fixed(w, (h - top - (whole - geo.fold)).roundToInt().coerceAtLeast(0)))
                layout(w, h) { head.place(0, 0); list.place(0, if (StartUi.pull <= 0f) 2 * h else head.height) }
            }
        }
        if (aside || behind) Box(Modifier.matchParentSize().layout { m, k -> val p = m.measure(k); layout(p.width, p.height) {
                val s = StartUi.side; val x = ((if (s >= 0f) 1f - s else -1f - s) * p.width).roundToInt(); geo.hx = x.toFloat(); if (s != 0f) p.place(x, 0) } }
            .moves(geo, move, false).background(c.surface)) { CompositionLocalProvider(LocalDensity provides bar) { HistoryPage(engine, 70.dp) } }
        // the list runs out softly, down to the very edge of the screen
        if (listed || aside) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(96.dp).graphicsLayer { alpha = on() * maxOf((StartUi.pull * 1.8f).coerceIn(0f, 1f), abs(StartUi.side)) }.drawBehind {
            drawRect(androidx.compose.ui.graphics.Brush.verticalGradient(0f to c.surface.copy(alpha = 0f), 0.66f to c.surface.copy(alpha = 0.93f), 1f to c.surface))
            drawRect(c.surface, Offset(0f, size.height - 1f), Size(size.width, 600f))
        })
        // which of the two pages it is
        val lit = c.accent; val dim = c.sub.copy(alpha = 0.4f)
        Canvas(Modifier.align(Alignment.BottomCenter).size(96.dp, 22.dp).graphicsLayer { alpha = on() * (2f - StartUi.pull).coerceIn(0f, 1f) }.clickable(remember { MutableInteractionSource() }, null) { move.beside(if (StartUi.side == 0f) 1f else 0f) }) {
            val s = abs(StartUi.side); val d = 6.dp.toPx(); val a = d + 14.dp.toPx() * (1f - s); val b = d + 14.dp.toPx() * s; val g = 6.dp.toPx()
            val x = (size.width - a - b - g) / 2; val y = size.height / 2 - d / 2
            drawRoundRect(androidx.compose.ui.graphics.lerp(lit, dim, s), Offset(x, y), Size(a, d), CornerRadius(d / 2))
            drawRoundRect(androidx.compose.ui.graphics.lerp(dim, lit, s), Offset(x + a + g, y), Size(b, d), CornerRadius(d / 2))
        }
        if (StartUi.wx) Box(Modifier.matchParentSize().zIndex(8.5f).background(Color.Black.copy(alpha = 0.62f)).clickable(remember { MutableInteractionSource() }, null) { shut++ })
        // (folded a shade off the page like the other cards; open it lies over them, as dark as the page itself)
        val lying = remember(c) { onCard(c) }
        val wxBack by androidx.compose.animation.animateColorAsState(if (StartUi.wx) c.surface else lying.surface, label = "wx"); val wxTile by androidx.compose.animation.animateColorAsState(if (StartUi.wx) c.tile else lying.tile, label = "wxTile")
        CompositionLocalProvider(LocalDensity provides bar, LocalVw provides lying.copy(surface = wxBack, tile = wxTile)) {
            Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().zIndex(if (StartUi.wx) 9f else 1f)
                .graphicsLayer { translationX = -StartUi.side * size.width; translationY = -(1f - on()) * 90f * u; alpha = on() }.padding(horizontal = 10.7.dp, vertical = 5.4.dp)) {
                WeatherBar(engine, true, shut, { StartUi.wx = it }, settings)
            }
        }
    }
}

/** How much of what folds away shows: 1 with the window there, 0 with the list alone. */
private fun keep() = (2f - StartUi.pull).coerceIn(0f, 1f)

/** Folds away as the window goes. */
private fun Modifier.folds(geo: StartGeo): Modifier = graphicsLayer { val k = keep(); alpha = (k * 1.6f - 0.6f).coerceIn(0f, 1f); clip = k < 1f }.layout { m, k ->
    val p = m.measure(k); if (geo.fold != p.height) geo.fold = p.height
    layout(p.width, (p.height * keep()).roundToInt()) { p.place(0, 0) }
}

private class Find(val kind: String, val name: String, val icon: ImageVector, val tint: Color)
@Composable
private fun finds(engine: NavEngine): List<Find> {
    val electric = engine.hideFuel
    return remember(electric, L.locale) { listOf(Find("parking", L.t("Parking"), BoldGlyphs.parking, Color(0xFF72A5F7)),
        if (electric) Find("charging", L.t("Charger"), BoldGlyphs.charger, Color(0xFF34C759)) else Find("fuel", L.t("Fuel"), BoldGlyphs.fuel, Color(0xFFFFB347)),
        Find("shops", L.t("Shops"), BoldGlyphs.shop, Color(0xFFFF8A5C))) }
}

@Composable
private fun Chips(engine: NavEngine, high: Dp, modifier: Modifier = Modifier) {
    val c = LocalVw.current; val all = finds(engine)
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        all.forEachIndexed { i, f -> MorphBox(c.tile, if (i == 0) high / 2 else 11.dp, Modifier.weight(1f).height(high), { engine.loadNearby(f.kind, false) }, endCorner = if (i == all.size - 1) high / 2 else 11.dp) { p ->
            Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(f.icon, null, tint = shade(f.tint), modifier = Modifier.size(21.dp).turning(p))
                Words(f.name, (if (f.name.length <= 9) 14.5f else 11.5f).sp, c.text, Modifier.padding(start = 7.dp))
            }
        } }
    }
}

/** A sign's colour, deeper on a light page. */
@Composable
private fun shade(t: Color): Color = if (LocalVw.current.dark) t else androidx.compose.ui.graphics.lerp(t, Color.Black, 0.35f)

/** One of a few, the picked one under a pill that glides over to it. */
@Composable
private fun Seg(items: List<Pair<ImageVector, String>>, at: Int, modifier: Modifier, follow: (() -> Float)? = null, pick: (Int) -> Unit) {
    val c = LocalVw.current
    val go = animateFloatAsState(at.toFloat(), if (AppLook.anim) spring(0.78f, 420f) else snap(), label = "seg")
    Row(modifier.height(42.dp).background(c.tile, CircleShape).padding(4.dp).drawBehind {
        val w = size.width / items.size; drawRoundRect(c.accent, Offset(w * (follow?.invoke() ?: go.value), 0f), Size(w, size.height), CornerRadius(size.height / 2)) }) {
        items.forEachIndexed { i, (icon, text) ->
            val ink by animateColorAsState(if (i == at) accentInk(c) else c.text.copy(alpha = 0.78f), tween(if (AppLook.anim) 180 else 0), label = "ink")
            Row(Modifier.weight(1f).fillMaxHeight().clip(CircleShape).clickable(remember { MutableInteractionSource() }, null) { pick(i) }.padding(horizontal = 6.dp), Arrangement.Center, Alignment.CenterVertically) {
                Icon(icon, null, tint = ink, modifier = Modifier.size(19.dp)); Words(text, (if (text.length <= 13) 14f else 12f).sp, ink, Modifier.padding(start = 6.dp))
            }
        }
    }
}

/** The search, your places and contacts, and the kinds of place, as the design has them. */
@Composable
private fun StartHead(engine: NavEngine, look: String, geo: StartGeo, edit: (PlaceDraft) -> Unit, bar: @Composable () -> Unit) {
    val spots = savedSpots(engine, true); val people = savedContacts(engine)
    val rawRecent = engine.prefs.s(PreferenceKeys.PLACES_RECENT, "")
    // the drive to each, looked up now and then (the engine keeps count of when)
    LaunchedEffect(spots, people, rawRecent) {
        val pts = spots.filter { it.place != null && it.draft?.kind != "home" && it.draft?.kind != "work" }.take(4).mapNotNull { it.place?.pos } + people.take(3).map { it.place.pos } + engine.places.recents().take(3).map { it.pos }
        while (true) { engine.refreshSlotTimes(); engine.refreshPlaceTimes(pts); delay(if (engine.fix == null) 5_000 else 60_000) }
    }
    fun take(p: Place) = engine.startRoute(p)
    val who = engine.prefs.s(PreferenceKeys.STOPS_TAB, "places") == "contacts"
    fun pick(i: Int) = engine.prefs.put(PreferenceKeys.STOPS_TAB, if (i == 1) "contacts" else "places")
    val spot: @Composable (Int, Modifier, Dp) -> Unit = { i, m, r -> spots.getOrNull(i)?.let { s ->
        SpotTile(engine, s, m, r, { if (s.route != null) engine.startSavedRoute(s.route) else if (s.place != null) take(s.place) else s.draft?.let(edit) }, s.draft?.let { d -> { edit(d) } }) } }
    val person: @Composable (Int, Modifier, Dp) -> Unit = { i, m, r -> people.getOrNull(i)?.let { k -> ContactTile(engine, k, m, r, { take(k.stop()) }) { edit(PlaceDraft("contact", k.name, k.place, contact = k)) } } }
    fun new(contact: Boolean) = edit(PlaceDraft(if (contact) "contact" else "place"))
    val alone by remember { derivedStateOf { StartUi.pull > 1.02f } }
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        bar()
        val page = Modifier.padding(horizontal = 10.dp)
        when (look) {
            "a2" -> {
                Box(Modifier.folds(geo).padding(top = 8.dp, start = 10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Upright(who, ::pick)
                        Turn(who, up = true) { contacts ->
                            LazyRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp), contentPadding = PaddingValues(end = 10.dp)) {
                                items(if (contacts) people.size else spots.size) { i -> val m = Modifier.width(92.dp).height(96.dp); if (contacts) person(i, m, 14.dp) else spot(i, m, 14.dp) }
                                item("+") { Plus(contacts, (if (contacts) people.size else spots.size) == 0, 96.dp) { new(contacts) } }
                            }
                        }
                    }
                }
                Chips(engine, 40.dp, page.padding(top = 6.dp))
            }
            "a3" -> {
                Column(Modifier.folds(geo).then(page).padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    TileRow(spots.size, false, { new(false) }, 86.dp, spot)
                    val c = LocalVw.current
                    Box(Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(26.dp)).background(c.tile), contentAlignment = Alignment.CenterStart) {
                        val one: @Composable (Int, Modifier) -> Unit = { i, m ->
                            val k = people.getOrNull(i)
                            Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
                                MorphBox(if (k == null) onCard(c).tile else face(k.color), 23.dp, Modifier.size(46.dp), { if (k == null) new(true) else take(k.stop()) }, k?.let { { edit(PlaceDraft("contact", it.name, it.place, contact = it)) } }) { p ->
                                    if (k == null) Icon(BoldGlyphs.plus, null, tint = c.accent, modifier = Modifier.size(22.dp).turning(p, 90f)) else Face(k.name, k.photo, 46.dp)
                                }
                                Words(k?.name ?: if (people.isEmpty()) L.t("New contact") else L.t("New"), 12.8.sp, c.text, Modifier.padding(top = 3.dp))
                            }
                        }
                        if (people.size < 5) Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) { for (i in 0..people.size) one(i, Modifier.weight(1f)) }
                        else LazyRow(Modifier.fillMaxWidth(), contentPadding = PaddingValues(horizontal = 6.dp)) { items(people.size + 1) { one(it, Modifier.width(72.dp)) } }
                    }
                }
                Chips(engine, 44.dp, page.padding(top = 6.dp))
            }
            else -> {
                Box(page.padding(top = 8.dp)) {
                    Row(Modifier.graphicsLayer { alpha = keep() }, horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                        val c = LocalVw.current
                        Seg(listOf(BoldGlyphs.home to L.t("Places"), BoldGlyphs.people to L.t("Contacts")), if (who) 1 else 0, Modifier.weight(1f), pick = ::pick)
                        for (f in finds(engine)) MorphBox(c.tile, 21.dp, Modifier.size(46.dp, 42.dp), { engine.loadNearby(f.kind, false) }) { p -> Icon(f.icon, f.name, tint = shade(f.tint), modifier = Modifier.size(22.dp).turning(p)) }
                    }
                    // (with the list alone there's no row of places to switch, so the names have the room)
                    if (alone) Chips(engine, 42.dp, Modifier.graphicsLayer { alpha = 1f - keep() }.background(LocalVw.current.surface))
                }
                Box(Modifier.folds(geo).then(page).padding(top = 6.dp)) {
                    Turn(who, up = false) { contacts -> TileRow(if (contacts) people.size else spots.size, contacts, { new(contacts) }, 90.dp, if (contacts) person else spot) }
                }
            }
        }
    }
}

/** From the places over to the contacts and back. */
@Composable
private fun Turn(who: Boolean, up: Boolean, body: @Composable (Boolean) -> Unit) = AnimatedContent(who, transitionSpec = {
    val d = if (targetState) 1 else -1
    if (!AppLook.anim) EnterTransition.None togetherWith ExitTransition.None
    else if (up) fadeIn(tween(200, 40)) togetherWith fadeOut(tween(110))
    else (slideInHorizontally(spring(0.85f, 420f)) { it * d } + fadeIn(tween(160))) togetherWith (slideOutHorizontally(spring(0.9f, 420f)) { -it * d } + fadeOut(tween(160)))
}, label = "who") { body(it) }

@Composable
private fun Plus(contacts: Boolean, alone: Boolean, high: Dp, act: () -> Unit) {
    val c = LocalVw.current
    MorphBox(c.tile, 14.dp, Modifier.width(if (alone) 170.dp else 46.dp).height(high), act) { p -> Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(BoldGlyphs.plus, L.t("New"), tint = c.accent, modifier = Modifier.size(25.dp).turning(p, 90f)); if (alone) Words(if (contacts) L.t("New contact") else L.t("New place"), 14.sp, c.text, Modifier.padding(start = 8.dp)) } }
}

/** Places or contacts, one above the other at the start of the row. */
@Composable
private fun Upright(who: Boolean, pick: (Int) -> Unit) {
    val c = LocalVw.current
    val go = animateFloatAsState(if (who) 1f else 0f, if (AppLook.anim) spring(0.75f, 420f) else snap(), label = "who")
    Column(Modifier.size(46.dp, 96.dp).background(c.tile, RoundedCornerShape(23.dp)).padding(4.dp).drawBehind { drawRoundRect(c.accent, Offset(0f, size.height / 2 * go.value), Size(size.width, size.height / 2), CornerRadius(19.dp.toPx())) }) {
        for ((i, x) in listOf(BoldGlyphs.home to L.t("Places"), BoldGlyphs.people to L.t("Contacts")).withIndex())
            Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(19.dp)).clickable(remember { MutableInteractionSource() }, null) { pick(i) }, contentAlignment = Alignment.Center) {
                Icon(x.first, x.second, tint = if ((i == 1) == who) accentInk(c) else c.text.copy(alpha = 0.78f), modifier = Modifier.size(22.dp)) }
    }
}

private class StartRow(val key: String, val title: String, val sub: String, val end: String, val route: Boolean, val go: () -> Unit, val drop: (() -> Unit)?)

/** What's under it all: where you went last, and the routes you drove, a swipe apart; the notices on top. */
@Composable
private fun StartList(engine: NavEngine, move: StartMove, notices: @Composable () -> Unit) {
    val scope = rememberCoroutineScope()
    val pages = androidx.compose.foundation.pager.rememberPagerState(if (engine.prefs.s(PreferenceKeys.START_LIST, "places") == "routes") 1 else 0) { 2 }
    LaunchedEffect(pages) { snapshotFlow { pages.settledPage }.collect { engine.prefs.put(PreferenceKeys.START_LIST, if (it == 1) "routes" else "places") } }
    val join = remember(move) { object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || available.y >= 0f || StartUi.pull >= 2f) return Offset.Zero
            move.hold(false); return Offset(0f, move.drag(available.y))
        }
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (source != NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
            move.hold(false); return Offset(0f, move.drag(available.y))
        }
        override suspend fun onPreFling(available: Velocity): Velocity { if (!move.between) return Velocity.Zero; move.drop(available.y, 1000f); return Velocity(0f, available.y) }
    } }
    Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
        Seg(listOf(BoldGlyphs.clock to L.t("Recent places"), BoldGlyphs.route to L.t("Recent routes")), pages.targetPage, Modifier.fillMaxWidth().padding(horizontal = 10.dp), { pages.currentPage + pages.currentPageOffsetFraction }) { i ->
            scope.launch { if (AppLook.anim) pages.animateScrollToPage(i, animationSpec = spring(0.9f, 420f)) else pages.scrollToPage(i) }
        }
        androidx.compose.foundation.pager.HorizontalPager(pages, Modifier.fillMaxWidth().weight(1f).nestedScroll(join), beyondViewportPageCount = 1) { p -> Rows(engine, p == 1, notices) }
    }
}

@Composable
private fun Rows(engine: NavEngine, routes: Boolean, notices: @Composable () -> Unit) {
    val c = LocalVw.current; val scope = rememberCoroutineScope()
    val rawRecent = engine.prefs.s(PreferenceKeys.PLACES_RECENT, ""); val rawTrips = engine.prefs.s("journey_history", "[]")
    val recents = remember(rawRecent) { engine.places.recents() }
    val trips = remember(rawTrips) { engine.journeyHistory() }
    val heads by produceState<List<DriveHead>>(emptyList(), engine.drives.version, routes) { if (routes) value = withContext(Dispatchers.IO) { engine.drives.store.all() } }
    fun gone(p: Place): Unit = engine.toast(L.t("Removed from recent places"), 2000)
    val rows = if (routes) remember(trips, heads, engine.imperial, L.locale) {
        trips.map { t -> StartRow("t${t.id}", t.dest.name, if (t.stops.size == 1) L.t("1 stop") else L.t("{0} stops", t.stops.size), "", true, { engine.startJourneyHistory(t) }, { engine.removeJourneyHistory(t); gone(t.dest) }) } +
            heads.filter { it.to.isNotBlank() }.distinctBy { it.from to it.to }.take(30).map { h -> StartRow("d${h.id}", driveTitle(h), driveDay(h.id), Geo.fmtDist(h.metres, engine.imperial), true, {
                scope.launch { withContext(Dispatchers.IO) { engine.drives.store.read(h.id)?.pts?.lastOrNull() }?.let { engine.startRoute(Place(h.to, "", it)) } } }, null) }
    } else recents.mapIndexed { i, p -> StartRow("r$i${p.pos.lat},${p.pos.lon}", p.name, p.sub, "", false, { engine.startRoute(p) }, { engine.places.removeRecent(p); gone(p) }) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 8.dp, bottom = 76.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        // (on the one page only: some of them do something by themselves after a while)
        if (!routes) item("notices") { CompositionLocalProvider(LocalVw provides remember(c) { onCard(c).let { it.copy(surface = it.surface.copy(alpha = 0.985f)) } }) { notices() } }
        if (rows.isEmpty()) item("none") { Words(if (routes) L.t("Your drives appear here by themselves") else L.t("Places you drive to show up here"), 14.sp, c.sub, Modifier.padding(16.dp)) }
        itemsIndexed(rows, key = { _, r -> r.key }) { i, r -> GoneRow(engine, r, if (!r.route) recents.getOrNull(i) else null, i, rows.size) }
        if (!routes) item("park") { Box(Modifier.padding(top = 5.dp)) { val here = engine.fix?.pos; if (parkedAt(engine) == null || here == null || Geo.dist(here, parkedAt(engine)!!.first) < 80.0) ParkHere(engine) } }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GoneRow(engine: NavEngine, r: StartRow, place: Place?, i: Int, n: Int) {
    val c = LocalVw.current
    val a = if (i == 0) 22.dp else 9.dp; val b = if (i == n - 1) 22.dp else 9.dp
    Row(Modifier.fillMaxWidth().height(58.dp).clip(RoundedCornerShape(a, a, b, b)).background(c.tile).combinedClickable(onLongClick = r.drop, onLongClickLabel = L.t("Remove")) { r.go() }.padding(start = 9.dp, end = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(40.dp).background(c.accent.copy(alpha = 0.2f), RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(if (r.route) BoldGlyphs.route else BoldGlyphs.clock, null, tint = c.accent, modifier = Modifier.size(23.dp)) }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy((-2).dp)) { Words(r.title, 15.5.sp, c.text); if (r.sub.isNotBlank()) Words(r.sub, 12.6.sp, c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold) }
        // (the drive there where it's known, or how far it is)
        val end = if (place == null) r.end else engine.placeMins[engine.placeTimeKey(place.pos)]?.takeIf { it > 0 }?.let { Geo.fmtDur(it * 60.0) } ?: engine.fix?.pos?.let { Geo.fmtDist(Geo.dist(it, place.pos), engine.imperial) }.orEmpty()
        if (end.isNotEmpty()) Words(end, 14.5.sp, c.accent)
    }
}

/** For the settings: the page in small. */
@Composable
internal fun StartSample(engine: NavEngine, look: String) {
    Box(Modifier.fillMaxSize()) {
        MapGround(false)
        val c = startVw()
        CompositionLocalProvider(LocalVw provides c) {
            val spots = listOf(Triple(BoldGlyphs.home, L.t("Home"), Color(0xFF6AA5FF)), Triple(BoldGlyphs.work, L.t("Work"), Color(0xFFFFB74D)), Triple(BoldGlyphs.shop, "Lidl", Color(0xFFFF8A5C)), Triple(BoldGlyphs.star, "Nagold", Color(0xFFB58CFF)))
            @Composable fun tiles(high: Dp, wide: Dp?) = Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                spots.take(if (wide == null) 4 else 3).forEachIndexed { i, (icon, name, tint) -> Column((if (wide == null) Modifier.weight(1f) else Modifier.width(wide)).height(high).background(tint.copy(alpha = 0.18f).compositeOver(c.surface), RoundedCornerShape(if (i == 0 && wide == null) 24.dp else 12.dp, 12.dp, 12.dp, if (i == 0 && wide == null) 24.dp else 12.dp)), Arrangement.Center, Alignment.CenterHorizontally) {
                    Icon(icon, null, tint = shade(tint), modifier = Modifier.size(28.dp)); Words(name, 13.sp, c.text) } }
                if (wide == null) Box(Modifier.size(43.dp, high).background(c.tile, RoundedCornerShape(12.dp, 24.dp, 24.dp, 12.dp)), contentAlignment = Alignment.Center) { Icon(BoldGlyphs.plus, null, tint = c.accent, modifier = Modifier.size(24.dp)) }
            }
            @Composable fun weather() = Row(Modifier.padding(10.dp).fillMaxWidth().height(54.dp).background(if (look == "stock") c.surface else c.tile, CircleShape).padding(start = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(BoldGlyphs.cloud, null, tint = shade(Color(0xFFB9C4D6)), modifier = Modifier.size(28.dp)); Words("4°", 22.sp, c.text, Modifier.padding(start = 12.dp)); Words("Nagold", 16.sp, c.text, Modifier.padding(start = 14.dp)) }
            @Composable fun bar() = StopSearch("", {}, L.t("Where to?"), false, false, remember { FocusRequester() }, c.surface, {}, up = true, open = {}, onSearch = {}, onDown = {})
            if (look == "stock") {
                Box(Modifier.align(Alignment.TopCenter)) { weather() }
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(c.surface, RoundedCornerShape(34.dp, 34.dp, 0.dp, 0.dp)).padding(12.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) { bar(); tiles(84.dp, null) }
                return@CompositionLocalProvider
            }
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.background(c.surface)) { weather() }
                val path = remember { Path() }
                Box(Modifier.weight(1f).fillMaxWidth().drawBehind {
                    path.rewind(); path.fillType = PathFillType.EvenOdd; path.addRect(Rect(0f, -1f, size.width, size.height + 1f)); path.addRoundRect(RoundRect(Rect(10.dp.toPx(), 0f, size.width - 10.dp.toPx(), size.height), CornerRadius(34.dp.toPx())))
                    drawPath(path, c.surface)
                }) { Box(Modifier.align(Alignment.CenterEnd).padding(end = 20.dp)) { MapPillarFolded(engine) } }
                Column(Modifier.background(c.surface).padding(horizontal = 10.dp).padding(top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    bar()
                    when (look) {
                        "a2" -> { Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { Upright(false) {}; tiles(96.dp, 100.dp) }; Chips(engine, 40.dp) }
                        "a3" -> { tiles(84.dp, null)
                            Row(Modifier.fillMaxWidth().height(80.dp).background(c.tile, RoundedCornerShape(26.dp)), Arrangement.SpaceAround, Alignment.CenterVertically) {
                                listOf("Anna", "Ben", "Mama", "Lukas", "Jana").forEachIndexed { i, n -> Column(horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(46.dp).background(face(i), CircleShape), contentAlignment = Alignment.Center) { Words(n.take(1), 20.sp, Color(0xFF1A1530)) }; Words(n, 12.5.sp, c.text) } } }
                            Chips(engine, 42.dp) }
                        else -> { Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) { Seg(listOf(BoldGlyphs.home to L.t("Places"), BoldGlyphs.people to L.t("Contacts")), 0, Modifier.weight(1f)) {}
                                for (f in finds(engine)) Box(Modifier.size(46.dp, 42.dp).background(c.tile, CircleShape), contentAlignment = Alignment.Center) { Icon(f.icon, null, tint = shade(f.tint), modifier = Modifier.size(22.dp)) } }
                            tiles(88.dp, null) }
                    }
                }
            }
        }
    }
}
