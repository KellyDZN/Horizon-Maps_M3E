package com.headunit.launcher.ui

import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.TripValues
import kotlinx.coroutines.launch

/** How tall the trip display is at 100%, per design. */
internal fun tripHudHeight(style: String): Dp = if (style == "c") 115.dp else 104.dp

/**
 * The trip display across from the speedometer: the route's moving average, top speed and minutes gained or lost.
 * Design A is a twin of the speedometer ring (full at the planned average); design C is three stacked pills.
 */
@Composable
internal fun TripHud(engine: NavEngine, style: String, size: Float, modifier: Modifier) {
    // (read here, so only this redraws as the figures change)
    val v = engine.tripValues
    val k = if (engine.imperial) 2.23694 else 3.6
    val d = LocalDensity.current
    // sized like the speedometer, by its size setting alone: a bigger text size would spill out of the ring
    // tapped: the figures fold away for the pause button and the time counted; tapped again, they come back
    var controls by remember { mutableStateOf(false) }
    val anim = com.headunit.launcher.AppLook.anim
    // a tap turns the display over like a coin: the back comes into view as it passes edge-on
    val turn = remember { Animatable(0f) }
    LaunchedEffect(controls) {
        val to = if (controls) 180f else 0f
        if (anim) turn.animateTo(to, spring(0.62f, 240f)) else turn.snapTo(to)
    }
    val back by remember { derivedStateOf { turn.value > 90f } }
    // swiped sideways: it follows the finger, leaves that way and the next design comes in from the other side
    val slide = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val current by rememberUpdatedState(style)
    CompositionLocalProvider(LocalDensity provides Density(d.density * size, 1f)) {
        Box(modifier.width(104.dp).height(tripHudHeight(style))
            // (near the screen's edge, so the swipe mustn't be taken for Android's back gesture)
            .systemGestureExclusion()
            .pointerInput(Unit) {
                var dragged = 0f
                detectHorizontalDragGestures(onDragStart = { dragged = 0f },
                    onDragCancel = { scope.launch { slide.animateTo(0f, spring(0.6f, 400f)) } },
                    onDragEnd = {
                        val width = this.size.width.toFloat()
                        val far = kotlin.math.abs(dragged) > width * 0.3f
                        val dir = if (dragged > 0f) 1f else -1f
                        scope.launch {
                            if (far) {
                                try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}
                                if (com.headunit.launcher.AppLook.anim) slide.animateTo(dir * width, tween(110))
                                // (two designs: either direction leads to the other one)
                                engine.prefs.put(PreferenceKeys.TRIP_HUD, if (current == "c") "a" else "c")
                                if (com.headunit.launcher.AppLook.anim) slide.snapTo(-dir * width)
                            }
                            slide.animateTo(0f, if (com.headunit.launcher.AppLook.anim) spring(0.6f, 400f) else snap())
                        }
                    }) { change, dx ->
                    change.consume()
                    dragged += dx
                    scope.launch { slide.snapTo(dragged.coerceIn(-this@pointerInput.size.width.toFloat(), this@pointerInput.size.width.toFloat())) }
                }
            }
            .clickable(remember { MutableInteractionSource() }, null) { controls = !controls }) {
            // (only the layer reads the turn and the slide: nothing is rebuilt while they move)
            Box(Modifier.graphicsLayer {
                val t = turn.value
                rotationY = if (t <= 90f) t else t - 180f
                val s = 1f - 0.14f * kotlin.math.abs(kotlin.math.sin(t / 180f * Math.PI.toFloat()))
                scaleX = s; scaleY = s
                cameraDistance = 12f * density
                translationX = slide.value
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
                alpha = 1f - 0.7f * (kotlin.math.abs(slide.value) / this.size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
            }) {
                if (back) Controls(v, style) { engine.toggleTripPause() } else if (style == "c") TripPills(v, k) else TripRing(v, k)
            }
            // green: counting; red: waiting, on a break or paused
            val c = LocalVw.current
            Box(Modifier.align(Alignment.TopEnd).padding(if (style == "c") 0.dp else 8.dp).size(13.dp).background(c.surface, CircleShape)
                .padding(2.5.dp).background(if (v.running) Good else Bad, CircleShape))
        }
    }
}

@Composable
private fun Controls(v: TripValues, style: String, onPause: () -> Unit) {
    val c = LocalVw.current
    val shape = if (style == "c") RoundedCornerShape(28.dp) else dialShape(c)
    Column(Modifier.width(104.dp).height(tripHudHeight(style)).panel(10.dp, shape, c.surface),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val s = v.seconds
        Figure(if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60), 18.sp, c.text)
        // play while paused, pause otherwise; a pill while it's held, so the state reads at a glance
        Box(Modifier.padding(top = 8.dp).size(if (v.paused) 64.dp else 52.dp, 52.dp)
            .clip(RoundedCornerShape(if (v.paused) 18.dp else 26.dp)).background(c.accent).clickable(onClick = onPause),
            contentAlignment = Alignment.Center) {
            Icon(if (v.paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, L.t(if (v.paused) "Play" else "Pause"),
                Modifier.size(30.dp), tint = if (c.m3e) c.onAccent else c.surface.copy(alpha = 1f))
        }
    }
}

private fun num(v: Double?, k: Double) = if (v == null) "–" else "${Math.round(v * k)}"

@Composable
private fun Figure(text: String, size: TextUnit, color: Color, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.ExtraBold) {
    Text(text, color = color, maxLines = 1, softWrap = false, modifier = modifier,
        style = TextStyle(fontFamily = AppFont, fontSize = size, fontWeight = weight, fontFeatureSettings = "tnum"))
}

@Composable
private fun TripRing(v: TripValues, k: Double) {
    val c = LocalVw.current
    val avg = v.avg; val plan = v.plan
    val frac = if (avg != null && plan != null && plan > 0) (avg / plan).toFloat().coerceIn(0f, 1f) else 0f
    val arc = if (frac >= 1f) Good else c.accent
    Box(Modifier.size(104.dp)) {
        Box(Modifier.size(104.dp).panel(10.dp, dialShape(c), c.surface)) {
            Canvas(Modifier.size(104.dp)) {
                val sw = 7.dp.toPx(); val inset = sw / 2 + 4.dp.toPx()
                val tl = Offset(inset, inset); val sz = Size(this.size.width - inset * 2, this.size.height - inset * 2)
                val cap = Stroke(width = sw, cap = StrokeCap.Round)
                drawArc(c.tile, 135f, 270f, false, tl, sz, style = cap)
                if (frac > 0.005f) drawArc(arc, 135f, 270f * frac, false, tl, sz, style = cap)
            }
        }
        Column(Modifier.align(Alignment.TopCenter).padding(top = 14.dp), horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy((-4).dp)) {
            Figure("Ø", 13.sp, c.accent)
            Figure(num(avg, k), 28.sp, c.text)
            Figure("max " + num(v.max, k), 12.sp, c.sub, weight = FontWeight.Bold)
        }
        Delta(v.gained, Modifier.align(Alignment.BottomCenter).width(80.dp).height(25.dp), CircleShape, 13.sp)
    }
}

@Composable
private fun TripPills(v: TripValues, k: Double) {
    val c = LocalVw.current
    val first = RoundedCornerShape(19.dp, 19.dp, 6.dp, 6.dp)
    val middle = RoundedCornerShape(6.dp)
    val lastShape = RoundedCornerShape(6.dp, 6.dp, 19.dp, 19.dp)
    Column(Modifier.width(104.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        ValuePill("Ø", 16.sp, c.accent, num(v.avg, k), first)
        ValuePill("MAX", 11.sp, Color(0xFFFFB74D), num(v.max, k), middle)
        Delta(v.gained, Modifier.width(104.dp).height(37.dp), lastShape, 15.sp)
    }
}

@Composable
private fun ValuePill(label: String, labelSize: TextUnit, labelColor: Color, value: String, shape: RoundedCornerShape) {
    val c = LocalVw.current
    Row(Modifier.width(104.dp).height(37.dp).panel(6.dp, shape, c.surface).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(30.dp), contentAlignment = Alignment.Center) { Figure(label, labelSize, labelColor) }
        Box(Modifier.width(54.dp), contentAlignment = Alignment.Center) { Figure(value, 22.sp, c.text) }
    }
}

/** Minutes gained (green, arrows to the right) or lost (red, arrows to the left) against the arrival planned at the start. */
@Composable
private fun Delta(minutes: Int, modifier: Modifier, shape: androidx.compose.ui.graphics.Shape, textSize: TextUnit) {
    val c = LocalVw.current
    val fg = if (minutes > 0) Good else if (minutes < 0) Bad else c.sub
    val bg = if (minutes == 0) c.tile else fg.copy(alpha = 0.22f).compositeOver(c.surface)
    val m = Math.abs(minutes)
    val text = if (m < 60) L.t("{0} min", m) else "%d:%02d h".format(m / 60, m % 60)
    Row(modifier.clip(shape).background(bg), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
        if (minutes < 0) Arrows(fg, false)
        Figure(text, textSize, fg, Modifier.padding(horizontal = 4.dp))
        if (minutes > 0) Arrows(fg, true)
    }
}

@Composable
private fun Arrows(color: Color, right: Boolean) {
    Canvas(Modifier.size(16.dp, 10.dp)) {
        val w = 3.5.dp.toPx(); val h = this.size.height
        for (i in 0..2) {
            val x = i * 5.dp.toPx() + 1.dp.toPx()
            val tip = if (right) x + w else x
            val tail = if (right) x else x + w
            // fading towards the back, so they read as moving
            val a = 0.4f + 0.3f * (if (right) i else 2 - i)
            drawLine(color.copy(alpha = a), Offset(tail, 0f), Offset(tip, h / 2), 2.dp.toPx(), StrokeCap.Round)
            drawLine(color.copy(alpha = a), Offset(tip, h / 2), Offset(tail, h), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}
