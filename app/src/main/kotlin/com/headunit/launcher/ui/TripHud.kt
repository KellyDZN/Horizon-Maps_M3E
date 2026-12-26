package com.headunit.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.Sectors
import com.headunit.launcher.TripValues
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The chosen design: "w" time balance ring, "s" route ring, "r" race, or "off". (The earlier designs "a" and "c" count as "w".) */
internal fun tripStyle(prefs: Prefs): String = prefs.s(PreferenceKeys.TRIP_HUD, "w").let { if (it == "off" || it == "s" || it == "r") it else "w" }

/** How big the trip display is at 100%, folded and opened. */
internal fun tripHudWidth(open: Boolean): Dp = if (open) 176.dp else 104.dp
internal fun tripHudHeight(open: Boolean): Dp = if (open) 264.dp else 104.dp

private val Styles = listOf("w", "s", "r")

/**
 * The trip display across from the speedometer. Tap: it opens (and stays open until tapped again). Swipe: the next design,
 * or, opened, the other view. Hold: a red ring runs round once, then everything counts from zero.
 *
 * Opening, the circle itself grows into the card while its figures give way to the card's: one shape all along, no bounce.
 * [size] and [openSize] are how large each is drawn.
 */
@Composable
internal fun TripHud(engine: NavEngine, style: String, open: Boolean, onLeft: Boolean, size: Float, openSize: Float, modifier: Modifier) {
    val d = LocalDensity.current
    val c = LocalVw.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val slide = remember { Animatable(0f) }
    // 0 folded, 1 opened
    val grow = remember { Animatable(if (open) 1f else 0f) }
    LaunchedEffect(open) {
        val to = if (open) 1f else 0f
        if (AppLook.anim) grow.animateTo(to, tween(340, easing = FastOutSlowInEasing)) else grow.snapTo(to)
    }
    val showFold by remember { derivedStateOf { grow.value < 0.36f } }
    val showOpen by remember { derivedStateOf { grow.value > 0.38f } }
    // how far the hold to reset has got (0..1)
    var hold by remember { mutableFloatStateOf(0f) }
    val nowStyle by rememberUpdatedState(style)
    val nowOpen by rememberUpdatedState(open)
    fun tick(type: HapticFeedbackType) { try { haptic.performHapticFeedback(type) } catch (_: Exception) {} }
    val small = Density(d.density * size, 1f)
    val large = Density(d.density * openSize, 1f)
    // (Design 5 is a little lower than the round ones, and sits in the middle of their space)
    val foldH = with(small) { (if (style == "r") 90.dp else 104.dp).toPx() }
    val foldW = with(small) { 104.dp.toPx() }
    val below = with(small) { (if (style == "r") 7.dp else 0.dp).toPx() }
    val openW = with(large) { tripHudWidth(true).toPx() }
    val openH = with(large) { tripHudHeight(true).toPx() }
    val foldR = with(small) { (if (style == "r") 28.dp else 52.dp).toPx() }
    val openR = with(large) { 32.dp.toPx() }
    fun mix(a: Float, b: Float) = a + (b - a) * grow.value
    val solid = c.surface.alpha >= 0.99f
    val edge = (AppLook.amoled && c.surface == Color.Black) || presetEdge(c.surface) != null
    val edgeColour = presetEdge(c.surface) ?: AmoledEdge
    val corner = if (onLeft) Alignment.BottomStart else Alignment.BottomEnd
    Box(modifier
        // (the growing is read while laying out and drawing only: nothing is rebuilt for it)
        .layout { m, _ ->
            val w = mix(foldW, openW).roundToInt(); val h = mix(foldH, openH).roundToInt()
            val p = m.measure(Constraints.fixed(w, h))
            layout(w, h + mix(below, 0f).roundToInt()) { p.place(0, 0) }
        }
        // (near the screen's edge, so the swipe mustn't be taken for Android's back gesture)
        .systemGestureExclusion()
        .pointerInput(Unit) {
            var dragged = 0f
            detectHorizontalDragGestures(onDragStart = { dragged = 0f },
                onDragCancel = { scope.launch { slide.animateTo(0f, spring(0.8f, 400f)) } },
                onDragEnd = {
                    val width = this.size.width.toFloat()
                    val far = kotlin.math.abs(dragged) > width * 0.3f
                    val dir = if (dragged > 0f) 1f else -1f
                    scope.launch {
                        if (far) {
                            tick(HapticFeedbackType.TextHandleMove)
                            if (AppLook.anim) slide.animateTo(dir * width, tween(110))
                            if (nowOpen) {
                                val panel = engine.prefs.s(PreferenceKeys.TRIP_PANEL, "")
                                engine.prefs.put(PreferenceKeys.TRIP_PANEL, if (panel == "watch") "" else "watch")
                            } else {
                                // (left: the next one, right: the one before, like the speedometer)
                                val i = Styles.indexOf(nowStyle).coerceAtLeast(0)
                                engine.prefs.put(PreferenceKeys.TRIP_HUD, Styles[(i + if (dir < 0f) 1 else Styles.size - 1) % Styles.size])
                            }
                            if (AppLook.anim) slide.snapTo(-dir * width)
                        }
                        slide.animateTo(0f, if (AppLook.anim) spring(0.8f, 400f) else snap())
                    }
                }) { change, dx ->
                change.consume()
                dragged += dx
                val width = this.size.width.toFloat()
                scope.launch { slide.snapTo(dragged.coerceIn(-width, width)) }
            }
        }
        .pointerInput(Unit) {
            detectTapGestures(
                onPress = {
                    // (timed by hand, so it takes as long with the system's animations turned off)
                    val job = scope.launch {
                        delay(300)
                        for (i in 1..30) { hold = i / 30f; delay(30) }
                        tick(HapticFeedbackType.LongPress)
                        engine.restartTrip()
                        engine.toast(L.t("Trip values reset"), 2000)
                        hold = 0f
                    }
                    try { tryAwaitRelease() } finally { job.cancel(); hold = 0f }
                },
                // (given, so that a long press isn't also taken as a tap)
                onLongPress = {},
                onTap = { engine.prefs.put(PreferenceKeys.TRIP_OPEN, if (nowOpen) "" else "1") })
        }
        .graphicsLayer {
            translationX = slide.value
            compositingStrategy = CompositingStrategy.ModulateAlpha
            alpha = 1f - 0.7f * (kotlin.math.abs(slide.value) / this.size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
        }) {
        // the shape behind it all
        Box(Modifier.matchParentSize().graphicsLayer {
            shape = RoundedCornerShape(mix(foldR, openR)); clip = true
            shadowElevation = if (solid) 10.dp.toPx() else 0f
        }.background(c.surface).drawBehind {
            if (edge) drawRoundRect(edgeColour, cornerRadius = CornerRadius(mix(foldR, openR)), style = Stroke(2.dp.toPx()))
        })
        if (showFold) Box(Modifier.align(corner).graphicsLayer {
            compositingStrategy = CompositingStrategy.ModulateAlpha
            alpha = (1f - grow.value / 0.35f).coerceIn(0f, 1f)
        }) { CompositionLocalProvider(LocalDensity provides small) { Folded(engine, style) } }
        if (showOpen) Box(Modifier.matchParentSize().graphicsLayer {
            shape = RoundedCornerShape(mix(foldR, openR)); clip = true
            alpha = ((grow.value - 0.4f) / 0.5f).coerceIn(0f, 1f)
        }) {
            // (always its full size, anchored in its corner, so nothing in it moves while the card grows)
            Box(Modifier.matchParentSize().wrapContentSize(corner, unbounded = true)) {
                CompositionLocalProvider(LocalDensity provides large) { Opened(engine) }
            }
        }
        Canvas(Modifier.matchParentSize()) {
            val h = hold
            if (h > 0f) {
                val sw = 7.dp.toPx()
                val side = minOf(this.size.width, this.size.height) - sw
                val tl = Offset((this.size.width - side) / 2, (this.size.height - side) / 2)
                drawArc(c.surface.copy(alpha = 0.85f), 0f, 360f, false, tl, Size(side, side), style = Stroke(sw))
                drawArc(Bad, -90f, 360f * h, false, tl, Size(side, side), style = Stroke(sw, cap = StrokeCap.Round))
            }
        }
    }
}

/** What's shown; the figures are read here, so only this is redrawn as they change. */
@Composable
private fun Folded(engine: NavEngine, style: String) {
    val v = engine.tripValues
    val k = if (engine.imperial) 2.23694 else 3.6
    when (style) {
        "s" -> RouteRing(v, k, ringEdge(engine))
        "r" -> Race(v, k)
        else -> BalanceRing(v, k, ringEdge(engine))
    }
}

@Composable
private fun Opened(engine: NavEngine) {
    val v = engine.tripValues
    val watch = engine.prefs.s(PreferenceKeys.TRIP_PANEL, "") == "watch"
    Column(Modifier.width(tripHudWidth(true)).height(tripHudHeight(true)).padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (watch) Stopwatch(v, if (engine.imperial) 2.23694 else 3.6, engine.imperial) else Balance(v)
        Spacer(Modifier.height(9.dp))
        PauseButton(v) { engine.toggleTripPause() }
    }
}

/** The colour of a break, deep enough to read on a light card. */
@Composable
private fun breakInk(): Color = if (LocalVw.current.surface.luminance() > 0.5f) Color(0xFFB26A00) else Color(0xFFFFB74D)

/** "Pause", for the services: the figures stand still until it's tapped again, or until you're driving on. */
@Composable
private fun PauseButton(v: TripValues, onClick: () -> Unit) {
    val c = LocalVw.current
    val ink = breakInk()
    val fg = if (v.paused) (if (ink.luminance() > 0.4f) Color(0xFF1F2133) else Color.White) else ink
    Row(Modifier.fillMaxWidth().height(40.dp).graphicsLayer { alpha = if (v.started) 1f else 0.4f }.clip(CircleShape)
        .background(if (v.paused) ink else ink.copy(alpha = 0.2f).compositeOver(c.surface)).clickable(enabled = v.started, onClick = onClick),
        Arrangement.Center, Alignment.CenterVertically) {
        Icon(if (v.paused) Icons.Rounded.PlayArrow else Icons.Rounded.LocalCafe, null, Modifier.size(20.dp), tint = fg)
        Figure(L.t(if (v.paused) "Continue" else "Pause"), 15.sp, fg, Modifier.padding(start = 6.dp))
    }
}

private fun pauseText(v: TripValues) = L.t("Pause") + " · " + L.t("{0} min", v.pausedFor / 60)

/** Dimmed while on a pause. */
private fun Modifier.held(v: TripValues) = if (v.paused) graphicsLayer { alpha = 0.45f } else this

/** How far in the ring starts: as on the speedometer beside it, so both circles look the same size. */
private fun ringEdge(engine: NavEngine): Dp = if (speedStyle(engine) == "round") 6.dp else 1.dp

private fun num(v: Double?, k: Double) = if (v == null) "–" else "${Math.round(v * k)}"

/** 4:20, or 1:02:03 from an hour on. */
private fun clock(s: Long) = if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)

/** Seconds gained (lost: below 0) against the plan. */
private fun gain(v: TripValues) = v.gainedSecs - v.lostSecs

private fun signed(secs: Int) = (if (secs > 0) "+" else if (secs < 0) "−" else "±") + clock(Math.abs(secs).toLong())

@Composable
private fun tint(secs: Int, even: Color): Color = if (secs > 0) Good else if (secs < 0) Bad else even

@Composable
private fun Figure(text: String, size: TextUnit, color: Color, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.ExtraBold) {
    Text(text, color = color, maxLines = 1, softWrap = false, modifier = modifier,
        style = TextStyle(fontFamily = AppFont, fontSize = size, fontWeight = weight, fontFeatureSettings = "tnum"))
}

/** The arc of a dial: its square, inset from the edge. */
private fun DrawScope.ringArc(color: Color, start: Float, sweep: Float, stroke: Float, inset: Float) {
    val at = inset + stroke / 2
    drawArc(color, start, sweep, false, Offset(at, at), Size(this.size.width - at * 2, this.size.height - at * 2), style = Stroke(stroke, cap = StrokeCap.Round))
}

@Composable
private fun Dial(ring: DrawScope.() -> Unit, pill: String, pillText: Color, pillFill: Color, content: @Composable () -> Unit) {
    val c = LocalVw.current
    Box(Modifier.size(104.dp)) {
        Canvas(Modifier.size(104.dp), ring)
        Column(Modifier.align(Alignment.TopCenter).padding(top = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) { content() }
        Box(Modifier.align(Alignment.BottomCenter).width(if (pill.length > 6) 74.dp else 58.dp).height(23.dp).clip(CircleShape).background(pillFill), contentAlignment = Alignment.Center) {
            Figure(pill, if (pill.length > 6) 10.sp else 13.sp, pillText)
        }
    }
}

/** Design 1: the ring runs from the top, green to the right when early, red to the left when late (±10 minutes fill a side). */
@Composable
private fun BalanceRing(v: TripValues, k: Double, edge: Dp) {
    val c = LocalVw.current
    val secs = gain(v)
    val color = tint(secs, c.text)
    val time = clock(Math.abs(secs).toLong())
    Dial({
        val sw = 8.dp.toPx(); val inset = edge.toPx()
        ringArc(c.tile, 135f, 270f, sw, inset)
        val sweep = (Math.abs(secs) / 600f).coerceAtMost(1f) * 135f
        if (secs > 0) ringArc(Good, -90f, sweep, sw, inset) else if (secs < 0) ringArc(Bad, -90f - sweep, sweep, sw, inset)
        drawLine(c.text, Offset(this.size.width / 2, inset + 1.dp.toPx()), Offset(this.size.width / 2, inset + sw + 3.dp.toPx()), 3.5.dp.toPx(), StrokeCap.Round)
    }, if (v.paused) L.t("Pause") else "Ø " + num(v.avg, k), if (v.paused) breakInk() else c.text, c.tile) {
        if (v.paused) Cup() else {
        Figure(time, if (time.length > 5) 20.sp else 27.sp, color)
        Figure(L.t("Minutes"), 9.sp, c.sub, weight = FontWeight.Bold)
        }
    }
}

/** Design 3: the route in twelve pieces, each coloured by how it went. */
@Composable
private fun RouteRing(v: TripValues, k: Double, edge: Dp) {
    val c = LocalVw.current
    val secs = gain(v)
    Dial({
        val step = 270f / Sectors.COUNT
        for (i in 0 until Sectors.COUNT) {
            val s = v.sectors.getOrNull(i)
            val color = if (s == null) c.tile else if (s > 0) Good else if (s < 0) Bad else c.accent
            ringArc(color, 135f + i * step + 4f, step - 8f, 6.dp.toPx(), edge.toPx())
        }
    }, if (v.paused) L.t("Pause") else signed(secs), if (v.paused) breakInk() else tint(secs, c.sub),
        if (v.paused) breakInk().copy(alpha = 0.2f).compositeOver(c.surface) else if (secs == 0) c.tile else tint(secs, c.tile).copy(alpha = 0.22f).compositeOver(c.surface)) {
        if (v.paused) Cup() else {
            Figure(num(v.avg, k), 30.sp, c.text)
            Figure("Ø", 12.sp, c.accent, Modifier.offset(y = (-3).dp))
        }
    }
}

/** On a pause, in place of the figures. */
@Composable
private fun Cup() { Icon(Icons.Rounded.LocalCafe, L.t("Pause"), Modifier.padding(top = 5.dp).size(36.dp), tint = breakInk()) }

/** Design 5: you (the arrow) against the plan (the flag), each on its own lane. */
@Composable
private fun Race(v: TripValues, k: Double) {
    val c = LocalVw.current
    val secs = gain(v)
    Box(Modifier.size(104.dp, 90.dp)) {
        Column(Modifier.size(104.dp, 90.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 10.dp, top = 12.dp), verticalAlignment = Alignment.Bottom) {
                if (v.paused) {
                    Icon(Icons.Rounded.LocalCafe, null, Modifier.padding(bottom = 3.dp).size(22.dp), tint = breakInk())
                    Spacer(Modifier.weight(1f))
                    Figure(L.t("Pause"), 14.sp, breakInk(), Modifier.padding(bottom = 4.dp))
                } else {
                    Figure("Ø", 11.sp, c.accent, Modifier.padding(bottom = 2.dp, end = 2.dp))
                    Figure(num(v.avg, k), 22.sp, c.text)
                    Spacer(Modifier.weight(1f))
                    Figure(signed(secs), if (Math.abs(secs) < 3600) 13.sp else 10.sp, tint(secs, c.sub), Modifier.padding(bottom = 2.dp))
                }
            }
            val mine = tint(secs, c.accent)
            Canvas(Modifier.padding(top = 4.dp).size(104.dp, 40.dp)) {
                val u = 1.dp.toPx()
                fun lane(y: Float, at: Float, color: Color) {
                    val x0 = 32 * u; val w = 62 * u; val h = 6 * u
                    drawRoundRect(c.tile, Offset(x0, y - h / 2), Size(w, h), CornerRadius(h / 2))
                    val x = x0 + 5 * u + (w - 10 * u) * at
                    drawRoundRect(color.copy(alpha = 0.55f), Offset(x0, y - h / 2), Size(x - x0, h), CornerRadius(h / 2))
                    drawCircle(color, 5.5f * u, Offset(x, y))
                }
                // the arrow and the flag, in front of their lanes
                val arrow = Path().apply { moveTo(19 * u, 3 * u); lineTo(25 * u, 16 * u); lineTo(19 * u, 13 * u); lineTo(13 * u, 16 * u); close() }
                drawPath(arrow, mine)
                drawLine(c.sub, Offset(15 * u, 23 * u), Offset(15 * u, 36 * u), 2 * u, StrokeCap.Round)
                val flag = Path().apply { moveTo(16 * u, 23 * u); lineTo(25 * u, 23 * u); lineTo(22.5f * u, 26.5f * u); lineTo(25 * u, 30 * u); lineTo(16 * u, 30 * u); close() }
                drawPath(flag, c.sub)
                lane(10 * u, v.progress, mine)
                lane(30 * u, v.planProgress, c.sub)
            }
        }
    }
}

/** Opened, first view: where the time went. */
@Composable
private fun Balance(v: TripValues) {
    val c = LocalVw.current
    val secs = gain(v)
    Figure(if (v.paused) pauseText(v) else L.t("Your time today"), 12.sp, if (v.paused) breakInk() else c.sub, weight = FontWeight.Bold)
    Column(Modifier.held(v), horizontalAlignment = Alignment.CenterHorizontally) {
        Figure(clock(Math.abs(secs).toLong()), 32.sp, tint(secs, c.text))
        Figure(L.t(if (secs > 0) "earlier than planned" else if (secs < 0) "later than planned" else "right on plan"), 10.sp, c.sub, weight = FontWeight.Bold)
        val rolling = (v.seconds - v.standing).coerceAtLeast(0L)
        // how much of the time was spent rolling and standing
        Canvas(Modifier.padding(top = 8.dp, bottom = 6.dp).fillMaxWidth().height(12.dp)) {
            val r = CornerRadius(this.size.height / 2)
            drawRoundRect(c.tile, cornerRadius = r)
            if (v.seconds > 0) {
                val gap = 2.dp.toPx()
                val x = this.size.width * (rolling.toFloat() / v.seconds)
                if (x > gap) drawRoundRect(c.accent, size = Size(x - gap, this.size.height), cornerRadius = r)
                if (this.size.width - x > gap) drawRoundRect(Warn, Offset(x + gap, 0f), Size(this.size.width - x - gap, this.size.height), r)
            }
        }
        Line(c.accent, L.t("Rolling"), L.t("{0} min", rolling / 60))
        Line(Warn, L.t("Standing"), L.t("{0} min", v.standing / 60))
        Line(Good, L.t("Caught up"), clock(v.gainedSecs.toLong()))
        Line(Bad, L.t("Lost"), clock(v.lostSecs.toLong()))
    }
}

@Composable
private fun Line(dot: Color, label: String, value: String) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().height(22.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).background(dot, CircleShape))
        Box(Modifier.weight(1f).padding(start = 7.dp)) { Figure(label, 11.sp, c.sub, weight = FontWeight.Bold) }
        Figure(value, 13.sp, c.text)
    }
}

/** Opened, second view: how long it has counted, how far that was, and the top speed. */
@Composable
private fun Stopwatch(v: TripValues, k: Double, imperial: Boolean) {
    val c = LocalVw.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.held(v).size(118.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(118.dp)) {
                ringArc(c.tile, 0f, 360f, 8.dp.toPx(), 0f)
                val sec = (v.seconds % 60).toInt()
                if (sec > 0) ringArc(c.accent, -90f, sec * 6f, 8.dp.toPx(), 0f)
            }
            val time = clock(v.seconds)
            Figure(time, if (time.length > 5) 23.sp else 32.sp, c.text)
        }
        // green: counting; red: waiting or on a break
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(9.dp).background(if (v.running) Good else Bad, CircleShape))
            Figure(if (v.paused) pauseText(v) else L.t(if (v.running) "counting" else "waiting"), 11.sp, c.sub, Modifier.padding(start = 6.dp), FontWeight.Bold)
        }
        Row(Modifier.held(v).padding(top = 8.dp).fillMaxWidth()) {
            val far = if (v.metres < 10.0) (if (imperial) "0 mi" else "0 km") else Geo.fmtDist(v.metres, imperial)
            Tile(Icons.Rounded.Route, L.t("driven"), far, Modifier.weight(1f))
            Spacer(Modifier.width(6.dp))
            Tile(Icons.Rounded.Speed, "max", num(v.max, k), Modifier.weight(1f))
        }
    }
}

@Composable
private fun Tile(icon: ImageVector, label: String, value: String, modifier: Modifier) {
    val c = LocalVw.current
    Row(modifier.height(34.dp).clip(RoundedCornerShape(17.dp)).background(c.tile), Arrangement.Center, Alignment.CenterVertically) {
        Icon(icon, label, Modifier.size(15.dp), tint = c.accent)
        Figure(value, 13.sp, c.text, Modifier.padding(start = 4.dp))
    }
}

/** The trip values in design [style], for the settings. */
@Composable
internal fun TripHudSample(engine: NavEngine, style: String) {
    val c = LocalVw.current
    val v = remember { TripValues(avg = 24.2, max = 36.7, plan = 22.8, gained = 2, running = true, seconds = 1260, metres = 28_000.0, standing = 80, gainedSecs = 210, lostSecs = 70,
        progress = 0.56f, planProgress = 0.47f, sectors = listOf(1, 1, 0, -1, 1, 1), started = true) }
    val k = if (engine.imperial) 2.23694 else 3.6
    Box(Modifier.size(104.dp).background(c.surface.copy(alpha = 1f), CircleShape), contentAlignment = Alignment.Center) {
        when (style) { "s" -> RouteRing(v, k, 6.dp); "r" -> Race(v, k); else -> BalanceRing(v, k, 6.dp) }
    }
}
