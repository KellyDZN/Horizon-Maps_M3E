package com.headunit.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import com.headunit.launcher.ui.tweenHud as tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.MutableFloatState
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.Sectors
import com.headunit.launcher.TripValues
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The chosen design: "arc" (gained to the right, lost to the left), "seg" (the route in twelve pieces), "time" (the time large), "r" race, or "off". */
internal fun tripStyle(prefs: Prefs): String = when (val s = prefs.s(PreferenceKeys.TRIP_HUD, "seg")) { "off", "r", "arc", "time" -> s; "w" -> "arc"; else -> "seg" }

/** How big the trip display is at 100%, folded and opened. */
internal fun tripHudWidth(open: Boolean): Dp = if (open) 262.dp else 104.dp
internal fun tripHudHeight(open: Boolean): Dp = if (open) 358.dp else 104.dp

private val Styles = listOf("arc", "seg", "time")

/**
 * The trip display. Tap: it opens (and stays open until tapped again). Swipe: the next design. Held it's lifted, to drag it to the
 * other side ([lift]). Opened, a button holds everything for a break and another, held for a second, starts from zero.
 *
 * Opening, the circle itself grows into the card while its figures give way to the card's: one shape all along, no bounce.
 * [size] and [openSize] are how large each is drawn.
 */
@Composable
internal fun TripHud(engine: NavEngine, style: String, open: Boolean, onLeft: Boolean, size: Float, openSize: Float, modifier: Modifier, lift: Modifier = Modifier) {
    val d = LocalDensity.current
    val c = LocalVw.current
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
    val hold = remember { mutableFloatStateOf(0f) }
    val up = swipesUp(engine.prefs, PreferenceKeys.SWIPE_TRIP)
    val small = Density(d.density * size, 1f)
    val large = Density(d.density * openSize, 1f)
    // (the race is a little lower than the round ones, and sits in the middle of their space)
    val foldH = with(small) { (if (style == "r") 90.dp else 104.dp).toPx() }
    val foldW = with(small) { 104.dp.toPx() }
    val below = with(small) { (if (style == "r") 7.dp else 0.dp).toPx() }
    val openW = with(large) { tripHudWidth(true).toPx() }
    val openH = with(large) { tripHudHeight(true).toPx() }
    val foldR = with(small) { (if (style == "r") 28.dp else 52.dp).toPx() }
    val openR = with(large) { 32.dp.toPx() }
    fun mix(a: Float, b: Float) = a + (b - a) * grow.value
    val solid = c.surface.alpha >= 0.99f
    val edgeColour = presetEdge(c.surface) ?: if (AppLook.amoled && c.surface == Color.Black) AmoledEdge else lerp(c.surface.copy(alpha = 1f), c.text, 0.1f)
    val corner = if (onLeft) Alignment.BottomStart else Alignment.BottomEnd
    Box(modifier
        // (the growing is read while laying out and drawing only: nothing is rebuilt for it)
        .layout { m, _ ->
            val w = mix(foldW, openW).roundToInt(); val h = mix(foldH, openH).roundToInt()
            val p = m.measure(Constraints.fixed(w, h))
            layout(w, h + mix(below, 0f).roundToInt()) { p.place(0, 0) }
        }
        .then(lift)
        .then(if (open) Modifier else Modifier.swipeOn(up, slide) { dir -> engine.prefs.put(PreferenceKeys.TRIP_HUD, Styles[(Styles.indexOf(style).coerceAtLeast(0) + dir + Styles.size) % Styles.size]) })
        .pointerInput(open) { detectTapGestures(onLongPress = {}, onTap = { engine.prefs.put(PreferenceKeys.TRIP_OPEN, if (open) "" else "1") }) }
        .graphicsLayer {
            if (up) translationY = slide.value else translationX = slide.value
            compositingStrategy = CompositingStrategy.ModulateAlpha
            alpha = 1f - 0.7f * (kotlin.math.abs(slide.value) / this.size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
        }) {
        // the shape behind it all
        Box(Modifier.matchParentSize().graphicsLayer {
            shape = RoundedCornerShape(mix(foldR, openR)); clip = true
            shadowElevation = if (solid) 10.dp.toPx() else 0f
        }.background(c.surface).drawBehind { drawRoundRect(edgeColour, cornerRadius = CornerRadius(mix(foldR, openR)), style = Stroke(2.dp.toPx())) })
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
                CompositionLocalProvider(LocalDensity provides large) { Opened(engine, hold) }
            }
        }
        if (showOpen) HoldLine(hold, openR)
    }
}

/** What's shown; the figures are read here, so only this is redrawn as they change. */
@Composable
private fun Folded(engine: NavEngine, style: String) = Face(engine.tripValues, style, if (engine.imperial) 2.23694 else 3.6, engine.eta?.arrive.orEmpty(), if (engine.imperial) "mph" else "km/h")

@Composable
private fun Face(v: TripValues, style: String, k: Double, arrive: String, unit: String) = when (style) {
    "r" -> Race(v, k)
    "arc" -> ArcFace(v, k, unit)
    "time" -> TimeFace(v, arrive)
    else -> Pieces(v, k, unit)
}

/** The colour of a break, deep enough to read on a light card. */
@Composable
private fun breakInk(): Color = if (LocalVw.current.surface.luminance() > 0.5f) Color(0xFFB26A00) else Color(0xFFFFB74D)

private fun num(v: Double?, k: Double) = if (v == null) "–" else "${Math.round(v * k)}"

/** 4:20, or 1:02:03 from an hour on. */
private fun clock(s: Long) = if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)

/** Seconds gained (lost: below 0) against the plan. */
private fun gain(v: TripValues) = v.gainedSecs - v.lostSecs

private fun signed(secs: Int) = (if (secs > 0) "+" else if (secs < 0) "−" else "±") + clock(Math.abs(secs).toLong())

@Composable
private fun tint(secs: Int, even: Color): Color { val g = gainLoss(); return if (secs > 0) g.gain.read() else if (secs < 0) g.loss.read() else even }

// ------------------------------------------------------------------ folded

/** The pill along the bottom of a dial: tinted, with a rim of the dial's own colour so the ring stops short of it. */
@Composable
internal fun FootPill(text: String, ink: Color, size: Float, w: Float, h: Float, modifier: Modifier) {
    val c = LocalVw.current; val surface = c.surface.copy(alpha = 1f)
    Box(modifier.background(surface, CircleShape).padding(2.8.dp).size(w.dp, h.dp).background(ink.copy(alpha = 0.2f).compositeOver(surface), CircleShape), contentAlignment = Alignment.Center) {
        DialText(text, if (text.length > 7) size * 0.68f else if (text.length > 5) size * 0.8f else size, ink)
    }
}

/** On a break, whatever the design: the cup, and how long it has been. */
@Composable
private fun OnBreak(v: TripValues) {
    val ink = breakInk()
    Box(Modifier.size(104.dp)) {
        Canvas(Modifier.size(104.dp)) { dialArc(ink.copy(alpha = 0.28f), -135f, 135f, 43f, 9f) }
        Icon(Icons.Rounded.LocalCafe, L.t("Pause"), Modifier.align(Alignment.TopCenter).padding(top = 24.dp).size(36.dp), tint = ink)
        FootPill(clock(v.pausedFor), ink, 18.5f, 66f, 28f, Modifier.centreAt(84f))
    }
}

/** The ring from the top: to the right gained, to the left lost, five minutes fill a side. A flat bar with a fine darker edge. */
@Composable
private fun Balance(secs: Int) {
    val c = LocalVw.current; val g = gainLoss()
    val at by androidx.compose.animation.core.animateFloatAsState((secs / 300f).coerceIn(-1f, 1f) * 135f, tween(500), label = "balance")
    Canvas(Modifier.size(104.dp)) {
        dialArc(c.tile, -135f, 135f, 43f, 9f)
        if (Math.abs(at) > 0.5f) { val ink = if (at > 0) g.gain else g.loss; val a = minOf(0f, at); val b = maxOf(0f, at)
            dialArc(lerp(Color.Black, ink, 0.5f), a, b, 43f, 9f); dialArc(ink, a, b, 43f, 6.4f) }
        drawCircle(c.text, 2.6f * size.width / 104f, Offset(size.width / 2, 9f * size.width / 104f))
    }
}

@Composable
private fun ArcFace(v: TripValues, k: Double, unit: String) {
    if (v.paused) { OnBreak(v); return }
    val c = LocalVw.current; val secs = gain(v)
    Box(Modifier.size(104.dp)) {
        Balance(secs)
        num(v.avg, k).let { DialText(it, if (it.length >= 3) 29f else 34f, c.text, Modifier.centreAt(40f)) }
        DialText("Ø $unit", 10f, c.sub, Modifier.centreAt(60f))
        FootPill(signed(secs), tint(secs, c.sub), 19.5f, 68f, 29f, Modifier.centreAt(84f))
    }
}

/** The time large, when you'll be there in the pill. */
@Composable
private fun TimeFace(v: TripValues, arrive: String) {
    if (v.paused) { OnBreak(v); return }
    val c = LocalVw.current; val secs = gain(v)
    Box(Modifier.size(104.dp)) {
        Balance(secs)
        signed(secs).let { DialText(it, if (it.length > 6) 17f else if (it.length > 5) 21f else 25f, tint(secs, c.text), Modifier.centreAt(44f)) }
        DialText(L.t("to plan"), 10.5f, c.sub, Modifier.centreAt(63f))
        FootPill(arrive.ifEmpty { "–" }, lerp(c.sub, c.text, 0.7f), 15f, if (arrive.length > 5) 62f else 54f, 24f, Modifier.centreAt(87f))
    }
}

/** The route in twelve pieces, each in the colour of how it went. */
@Composable
private fun Pieces(v: TripValues, k: Double, unit: String) {
    if (v.paused) { OnBreak(v); return }
    val c = LocalVw.current; val secs = gain(v); val g = gainLoss()
    Box(Modifier.size(104.dp)) {
        Box(Modifier.size(104.dp).drawWithCache {
            val u = size.width / 104f; val step = 270f / Sectors.COUNT
            val parts = List(Sectors.COUNT) { val a = -135f + it * step + 2.1f; ringPiece(a, a + step - 4.2f, 38f, 48.2f, 3f, u) }
            val line = Stroke(1.3f * u)
            onDrawBehind {
                for (i in parts.indices) {
                    val s = v.sectors.getOrNull(i)
                    if (s == null) { drawPath(parts[i], c.tile); continue }
                    val ink = if (s > 0) g.gain else if (s < 0) g.loss else g.jam
                    drawPath(parts[i], ink); drawPath(parts[i], lerp(Color.Black, ink, 0.5f), style = line)
                }
            }
        })
        num(v.avg, k).let { DialText(it, if (it.length >= 3) 28f else 33f, c.text, Modifier.centreAt(40f)) }
        DialText("Ø $unit", 10f, c.sub, Modifier.centreAt(59.5f))
        FootPill(signed(secs), tint(secs, c.sub), 18.5f, 64f, 28f, Modifier.centreAt(84f))
    }
}

/** The race: you (the arrow) against the plan (the flag), each on its own lane. */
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
                    DialText(L.t("Pause"), 14f, breakInk(), Modifier.padding(bottom = 4.dp))
                } else {
                    DialText("Ø", 11f, c.accent, Modifier.padding(bottom = 2.dp, end = 2.dp))
                    DialText(num(v.avg, k), 22f, c.text)
                    Spacer(Modifier.weight(1f))
                    DialText(signed(secs), if (Math.abs(secs) < 3600) 13f else 10f, tint(secs, c.sub), Modifier.padding(bottom = 2.dp))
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

// ------------------------------------------------------------------ opened

@Composable
private fun Opened(engine: NavEngine, hold: MutableFloatState) = OpenCard(engine.tripValues, if (engine.imperial) 2.23694 else 3.6, if (engine.imperial) "mph" else "km/h", hold,
    pause = { engine.toggleTripPause() }, reset = { engine.restartTrip() }, hint = { engine.toast(L.t("Hold to reset"), 1800) })

/** The opened card: the average and the balance, how the balance went, where the time went, and the two buttons. */
@Composable
internal fun OpenCard(v: TripValues, k: Double, unit: String, hold: MutableFloatState, pause: () -> Unit, reset: () -> Unit, hint: () -> Unit) {
    val c = LocalVw.current; val surface = c.surface.copy(alpha = 1f); val secs = gain(v); val g = gainLoss(); val cup = breakInk()
    Box(Modifier.size(tripHudWidth(true), tripHudHeight(true)).then(if (v.paused) Modifier.drawBehind { val w = 2.dp.toPx(); drawRoundRect(cup.copy(alpha = 0.6f), Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(32.dp.toPx() - w / 2), Stroke(w)) } else Modifier)) {
        Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 15.dp)) {
            Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically) {
                if (v.paused) {
                    Box(Modifier.size(46.dp).background(cup.copy(alpha = 0.2f).compositeOver(surface), CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.LocalCafe, null, Modifier.size(27.dp), tint = cup) }
                    Column(Modifier.padding(start = 12.dp)) { DialText(clock(v.pausedFor), 25f, cup); DialText(L.t("On a break"), 13f, c.sub, weight = androidx.compose.ui.text.font.FontWeight.Bold) }
                } else {
                    DialText(num(v.avg, k), 40f, c.text)
                    DialText("Ø $unit", 13f, c.sub, Modifier.padding(start = 6.dp, top = 13.dp), androidx.compose.ui.text.font.FontWeight.Bold)
                    Spacer(Modifier.weight(1f))
                    val ink = tint(secs, c.sub); val t = signed(secs)
                    Box(Modifier.height(44.dp).background((if (secs == 0) c.tile else ink.copy(alpha = 0.2f)).compositeOver(surface), CircleShape).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) { DialText(t, if (t.length > 6) 18f else if (t.length > 5) 22f else 25f, ink) }
                }
            }
            Column(Modifier.graphicsLayer { alpha = if (v.paused) 0.45f else 1f }) {
                BalanceLine(v.history, secs, Modifier.padding(top = 13.dp, bottom = 9.dp, end = 5.dp).fillMaxWidth().height(62.dp))
                Line(Icons.Rounded.TrendingUp, g.gain, L.t("Made up"), clock(v.gainedSecs.toLong()))
                Line(Icons.Rounded.TrendingDown, g.loss, L.t("Lost"), clock(v.lostSecs.toLong()))
                Line(Icons.Rounded.Traffic, g.jam, L.t("In traffic"), clock(v.jam))
                Line(Icons.Rounded.LocalCafe, Color(0xFFE0A36B), L.t("Pause"), clock(v.breaks))
            }
        }
        Row(Modifier.align(Alignment.BottomCenter).padding(14.dp).fillMaxWidth().height(46.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            val ground = if (v.paused) cup else c.accent; val ink = if (v.paused) (if (cup.luminance() > 0.4f) Color(0xFF2A1A00) else Color.White) else accentInk(c)
            Row(Modifier.weight(1.7f).fillMaxHeight().graphicsLayer { alpha = if (v.started) 1f else 0.4f }.clip(RoundedCornerShape(23.dp, 10.dp, 10.dp, 23.dp)).background(ground).clickable(enabled = v.started, onClick = pause), Arrangement.Center, Alignment.CenterVertically) {
                Icon(if (v.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, null, Modifier.size(22.dp), tint = ink)
                DialText(L.t(if (v.paused) "Carry on" else "Pause"), 15.5f, ink, Modifier.padding(start = 6.dp))
            }
            ResetButton(hold, Modifier.weight(0.85f).fillMaxHeight(), reset, hint)
        }
    }
}

/** Held for a second it starts everything from zero, while a red line runs once round the card; let go before that, nothing happens. */
@Composable
private fun ResetButton(hold: MutableFloatState, modifier: Modifier, reset: () -> Unit, hint: () -> Unit) {
    val c = LocalVw.current; val scope = rememberCoroutineScope(); val haptic = LocalHapticFeedback.current
    val on by remember { derivedStateOf { hold.floatValue > 0f } }
    Box(modifier.clip(RoundedCornerShape(10.dp, 23.dp, 23.dp, 10.dp)).background(if (on) Bad else lerp(c.tile, c.text, 0.05f)).semantics { contentDescription = L.t("Hold to reset"); role = Role.Button; onClick { reset(); true } }
        .pointerInput(Unit) {
            detectTapGestures(onLongPress = {}, onPress = {
                var done = false
                // (timed by hand, so it takes as long with the system's animations turned off)
                val job = scope.launch {
                    val from = withFrameNanos { it }
                    while (hold.floatValue < 1f) hold.floatValue = withFrameNanos { ((it - from) / 1e9f).coerceIn(0.001f, 1f) }
                    done = true
                    try { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } catch (_: Exception) { }
                    reset()
                    hold.floatValue = 0f
                }
                val let = try { tryAwaitRelease() } finally { job.cancel(); hold.floatValue = 0f }
                if (let && !done) hint()
            })
        }, contentAlignment = Alignment.Center) { Icon(Icons.Rounded.RestartAlt, null, Modifier.size(24.dp), tint = if (on) Color(0xFF2B0507) else c.text) }
}

/** The red line round the opened card while reset is held. */
@Composable
private fun BoxScope.HoldLine(hold: MutableFloatState, corner: Float) = Box(Modifier.matchParentSize().drawWithCache {
    val i = 2.dp.toPx(); val w = size.width; val h = size.height; val r = corner - i
    val all = Path().apply {
        moveTo(w / 2, i); lineTo(w - i - r, i); arcTo(androidx.compose.ui.geometry.Rect(w - i - 2 * r, i, w - i, i + 2 * r), -90f, 90f, false)
        lineTo(w - i, h - i - r); arcTo(androidx.compose.ui.geometry.Rect(w - i - 2 * r, h - i - 2 * r, w - i, h - i), 0f, 90f, false)
        lineTo(i + r, h - i); arcTo(androidx.compose.ui.geometry.Rect(i, h - i - 2 * r, i + 2 * r, h - i), 90f, 90f, false)
        lineTo(i, i + r); arcTo(androidx.compose.ui.geometry.Rect(i, i, i + 2 * r, i + 2 * r), 180f, 90f, false); lineTo(w / 2, i)
    }
    val measure = PathMeasure().apply { setPath(all, false) }; val part = Path()
    fun st(d: Float) = Stroke(d.dp.toPx(), cap = StrokeCap.Round)
    val wide = st(13f); val mid = st(7.5f); val fine = st(4f)
    onDrawBehind {
        val f = hold.floatValue
        if (f > 0f) { part.rewind(); measure.getSegment(0f, measure.length * f, part, true); drawPath(part, Bad, 0.16f, wide); drawPath(part, Bad, 0.28f, mid); drawPath(part, Bad, 1f, fine) }
    }
})

/** The balance against the plan over the drive: above the line you're ahead of it. The dot is now. */
@Composable
internal fun BalanceLine(history: List<Float>, now: Int, modifier: Modifier) {
    val c = LocalVw.current; val g = gainLoss(); val ground = c.surface.copy(alpha = 1f)
    Box(modifier.drawWithCache {
        val w = size.width; val mid = size.height / 2; val pts = if (history.size < 2) listOf(now.toFloat(), now.toFloat()) else history + now.toFloat()
        // (at least a minute up and down, so a few seconds don't look like mountains)
        val most = maxOf(60f, pts.maxOf { Math.abs(it) } * 1.08f); val pad = 4.dp.toPx()
        fun x(i: Int) = w * i / (pts.size - 1)
        fun y(i: Int) = mid - pts[i] / most * (mid - pad)
        val line = Path().apply { moveTo(x(0), y(0)); for (i in 1 until pts.size) { val m = (x(i - 1) + x(i)) / 2; cubicTo(m, y(i - 1), m, y(i), x(i), y(i)) } }
        val fill = Path().apply { addPath(line); lineTo(w, mid); lineTo(0f, mid); close() }
        val st = Stroke(3.6.dp.toPx(), cap = StrokeCap.Round); val dash = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx()))
        val end = Offset(w, y(pts.size - 1))
        onDrawBehind {
            drawLine(c.sub.copy(alpha = 0.45f), Offset(0f, mid), Offset(w, mid), 1.5.dp.toPx(), pathEffect = dash)
            val out = 8.dp.toPx()
            clipRect(-out, -out, w + out, mid) { drawPath(fill, g.gain, 0.18f); drawPath(line, g.gain, style = st) }
            clipRect(-out, mid, w + out, size.height + out) { drawPath(fill, g.loss, 0.18f); drawPath(line, g.loss, style = st) }
            drawCircle(ground, 7.dp.toPx(), end); drawCircle(c.text, 4.6.dp.toPx(), end)
        }
    })
}

@Composable
private fun Line(icon: ImageVector, ink: Color, label: String, value: String) {
    val c = LocalVw.current; val surface = c.surface.copy(alpha = 1f)
    Row(Modifier.fillMaxWidth().height(34.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(27.dp).background(ink.copy(alpha = 0.18f).compositeOver(surface), RoundedCornerShape(9.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(18.dp), tint = ink.read()) }
        Words(label, 14.5.sp, lerp(c.sub, c.text, 0.7f), Modifier.weight(1f).padding(horizontal = 10.dp), androidx.compose.ui.text.font.FontWeight.Bold)
        DialText(value, 15.5f, c.text)
    }
}

// ------------------------------------------------------------------ for the settings

private val Sample = TripValues(avg = 61 / 3.6, max = 36.7, plan = 22.8, gained = 0, running = true, seconds = 1460, metres = 24_700.0, standing = 80, gainedSecs = 152, lostSecs = 128,
    progress = 0.56f, planProgress = 0.47f, sectors = listOf(1, 1, 1, 0, 1, 1, -1), started = true, jam = 70, breaks = 240,
    history = listOf(0, 6, 14, 10, 22, 35, 48, 40, 28, 12, -6, -22, -38, -30, -12, 4, 18, 30, 26, 20, 28).map { it.toFloat() })

/** The trip values in design [style]; [late]: behind the plan, for the colours' page. */
@Composable
internal fun TripHudSample(engine: NavEngine, style: String, late: Boolean = false) {
    val c = LocalVw.current; val surface = c.surface.copy(alpha = 1f)
    val v = remember(late) { if (late) Sample.copy(avg = 58 / 3.6, gainedSecs = 40, lostSecs = 132, sectors = listOf(1, 1, 1, 0, 1, 1, -1, -1, 0)) else Sample }
    Box(Modifier.size(104.dp).background(surface, CircleShape).drawBehind { drawCircle(lerp(surface, c.text, 0.1f), (size.width - 2.dp.toPx()) / 2, style = Stroke(1.4.dp.toPx())) }, contentAlignment = Alignment.Center) { Face(v, style, 3.6, "20:14", "km/h") }
}

@Composable
internal fun TripOpenSample() {
    val c = LocalVw.current
    Box(Modifier.panel(8.dp, RoundedCornerShape(32.dp), c.surface.copy(alpha = 1f))) { OpenCard(Sample, 3.6, "km/h", remember { mutableFloatStateOf(0f) }, {}, {}, {}) }
}
