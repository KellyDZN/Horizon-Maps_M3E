package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import kotlinx.coroutines.launch

/** The speedometers a swipe goes through, in order: round dial, the limit sign as the dial, filling level. */
private val SPEED_STYLES = listOf("round", "sign", "level")

/** The chosen speedometer: "stock" (the app's own) or one of [SPEED_STYLES]. */
internal fun speedStyle(engine: NavEngine): String = engine.prefs.s(PreferenceKeys.SPEED_STYLE, "round")

private class SpeedState(val text: String, val unit: String, val limit: Int?, val estimated: Boolean, val over: Boolean,
                         /** 0..1: how far towards the limit (with no limit, towards 120 km/h). */
                         val frac: Float, val color: Color)

@Composable
private fun speedState(engine: NavEngine, k: Double): SpeedState {
    val c = LocalVw.current
    val lim = shownLimit(engine)
    val sp = shownSpeed(engine) ?: 0.0
    val estimated = shownEstimated(engine)
    val ratio = if (lim != null && lim > 0 && !estimated) (sp / lim).toFloat() else 0f
    val over = shownOver(engine) || ratio > 1.04f
    val color = when {
        over -> Bad
        ratio >= 0.9f -> lerp(Warn, Bad, ((ratio - 0.9f) / 0.14f).coerceIn(0f, 1f))
        else -> c.accent
    }
    val full = if (lim != null && lim > 0) lim else 33.3
    return SpeedState("${Math.round(sp * k)}", if (engine.imperial) "mph" else "km/h",
        lim?.let { (Math.round(it * k / 5.0) * 5).toInt() }, estimated, over, (sp / full).toFloat().coerceIn(0f, 1f), color)
}

/** One of the new speedometers; swiped left or right it gives way to the next. */
@Composable
internal fun SpeedDesign(engine: NavEngine, style: String, k: Double) {
    val slide = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val current by rememberUpdatedState(style)
    Box(Modifier.size(104.dp)
        // (near the screen's edge, so the swipe mustn't be taken for Android's back gesture)
        .systemGestureExclusion()
        .pointerInput(Unit) {
            var dragged = 0f
            val width = size.width.toFloat()
            detectHorizontalDragGestures(onDragStart = { dragged = 0f },
                onDragCancel = { scope.launch { slide.animateTo(0f, spring(0.6f, 400f)) } },
                onDragEnd = {
                    val dir = if (dragged > 0f) 1 else -1
                    val far = kotlin.math.abs(dragged) > width * 0.3f
                    scope.launch {
                        if (far) {
                            try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}
                            if (AppLook.anim) slide.animateTo(dir * width, tween(110))
                            // (left: the next one, right: the one before)
                            val at = SPEED_STYLES.indexOf(current).coerceAtLeast(0)
                            engine.prefs.put(PreferenceKeys.SPEED_STYLE, SPEED_STYLES[(at - dir + SPEED_STYLES.size) % SPEED_STYLES.size])
                            if (AppLook.anim) slide.snapTo(-dir * width)
                        }
                        slide.animateTo(0f, if (AppLook.anim) spring(0.6f, 400f) else snap())
                    }
                }) { change, dx ->
                change.consume()
                dragged += dx
                val x = dragged.coerceIn(-width, width)
                scope.launch { slide.snapTo(x) }
            }
        }) {
        // (only the layer reads the slide; it fades without clipping, so the sign on the corner isn't cut off on the way)
        Box(Modifier.graphicsLayer {
            translationX = slide.value
            alpha = 1f - 0.7f * (kotlin.math.abs(slide.value) / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }) {
            val s = speedState(engine, k)
            when (style) {
                "sign" -> SignDial(engine, s)
                "level" -> { LevelDial(engine, s); CornerSign(engine, s) }
                else -> { RoundDial(engine, s); CornerSign(engine, s) }
            }
        }
    }
}

@Composable
private fun Number(text: String, size: TextUnit, color: Color) {
    Text(text, color = color, maxLines = 1, softWrap = false,
        style = TextStyle(fontFamily = AppFont, fontSize = size, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"))
}

/** The speed with its unit under it, in the middle. */
@Composable
private fun Readout(s: SpeedState, size: TextUnit, color: Color, unit: Color) {
    androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy((-6).dp)) {
        Number(s.text, if (s.text.length >= 3) size * 0.82f else size, color)
        Text(s.unit, color = unit, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Design 1: a plain round dial with a bold arc up to the limit; over it, the whole dial turns reddish. */
@Composable
private fun RoundDial(engine: NavEngine, s: SpeedState) {
    val c = LocalVw.current
    val frac by animateFloatAsState(s.frac, tween(350), label = "dial")
    val arc by animateColorAsState(s.color, tween(400), label = "dialCol")
    val fill = if (s.over) lerp(c.surface.copy(alpha = 1f), Bad, 0.2f) else c.surface
    Box(Modifier.size(104.dp).panel(10.dp, CircleShape, fill), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 9.dp.toPx(); val inset = w / 2 + 6.dp.toPx()
            val at = Offset(inset, inset); val sz = Size(size.width - 2 * inset, size.height - 2 * inset)
            val st = Stroke(w, cap = StrokeCap.Round)
            drawArc(c.tile, 135f, 270f, false, at, sz, style = st)
            if (frac > 0.005f) drawArc(arc, 135f, 270f * frac, false, at, sz, style = st)
        }
        Readout(s, 36.sp, speedTint(engine) ?: c.text, c.sub)
    }
}

/** How far over the limit the ring of Design 2 is full and red: 21 km/h (13 mph). */
private const val FULL_OVER_KMH = 21
private const val FULL_OVER_MPH = 13

/**
 * Design 2: a ring that fills with your speed, the limit in a small plate along the bottom. Blue below the limit, orange from the
 * limit on (not quite full yet), and full and red at 21 km/h over it.
 */
@Composable
private fun SignDial(engine: NavEngine, s: SpeedState) {
    val c = LocalVw.current
    val surface = c.surface.copy(alpha = 1f)
    if (s.limit == null) {
        Box(Modifier.size(104.dp).panel(10.dp, CircleShape, surface), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 4.dp.toPx()
                drawCircle(c.tile, size.minDimension / 2 - 7.dp.toPx(), style = Stroke(w))
            }
            Readout(s, 34.sp, speedTint(engine) ?: c.text, c.sub)
        }
        return
    }
    // (by the figures shown, so the colour changes exactly when the number reaches the limit on the plate)
    val shown = s.text.toIntOrNull() ?: 0
    val full = s.limit + if (engine.imperial) FULL_OVER_MPH else FULL_OVER_KMH
    val far = shown >= full
    val frac by animateFloatAsState((shown.toFloat() / full).coerceIn(0f, 1f), tween(350), label = "sign")
    val ring by animateColorAsState(if (far) Color(0xFFE3262F) else if (shown >= s.limit) Color(0xFFFF9800) else c.accent, tween(300), label = "signCol")
    Box(Modifier.size(104.dp).panel(10.dp, CircleShape, if (far) lerp(surface, Bad, 0.28f) else surface), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 11.dp.toPx()
            val at = Offset(w / 2, w / 2); val sz = Size(size.width - w, size.height - w)
            drawArc(c.tile, 0f, 360f, false, at, sz, style = Stroke(w))
            // (from behind the plate at the bottom, round clockwise)
            if (frac > 0.005f) drawArc(ring, 90f, 360f * frac, false, at, sz, style = Stroke(w, cap = if (frac < 0.995f) StrokeCap.Round else StrokeCap.Butt))
        }
        Readout(s, 32.sp, c.text, c.sub)
    }
    // (a guessed limit is marked with ~)
    Box(Modifier.size(104.dp), contentAlignment = Alignment.BottomCenter) {
        Box(Modifier.widthIn(min = 40.dp).panel(4.dp, RoundedCornerShape(50), Color.White)
            .padding(horizontal = 9.dp, vertical = 1.dp), contentAlignment = Alignment.Center) {
            Number((if (s.estimated) "~" else "") + s.limit, 15.sp, Color(0xFF111111))
        }
    }
}

/** Design 4: the dial fills like a glass, up to the limit; red once over it. */
@Composable
private fun LevelDial(engine: NavEngine, s: SpeedState) {
    val c = LocalVw.current
    val surface = c.surface.copy(alpha = 1f)
    val level by animateFloatAsState(s.frac, tween(450), label = "level")
    val water by animateColorAsState(if (s.over) Bad else lerp(s.color, surface, 0.45f), tween(400), label = "levelCol")
    // (kept and reused: nothing new is made while driving)
    val round = remember { Path() }
    val wave = remember { Path() }
    Box(Modifier.size(104.dp).panel(10.dp, CircleShape, surface), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            if (level <= 0.005f) return@Canvas
            val w = size.width; val h = size.height
            round.rewind(); round.addOval(Rect(0f, 0f, w, h))
            val top = h - h * 0.82f * level
            val rise = 4.dp.toPx()
            wave.rewind()
            wave.moveTo(0f, top)
            for (i in 0..3) wave.quadraticTo(w * (i * 0.25f + 0.125f), top + if (i % 2 == 0) -rise else rise, w * (i + 1) * 0.25f, top)
            wave.lineTo(w, h); wave.lineTo(0f, h); wave.close()
            clipPath(round) { drawPath(wave, water) }
        }
        Readout(s, 36.sp, if (s.over) Color.White else speedTint(engine) ?: c.text, if (s.over) Color.White else c.text.copy(alpha = 0.75f))
    }
}

/** The limit sign on the dial's inner top corner, as on the app's own speedometer. */
@Composable
private fun CornerSign(engine: NavEngine, s: SpeedState) {
    if (s.limit == null) return
    var onLeftHalf by remember { mutableStateOf(engine.mirrored) }
    Box(Modifier.size(104.dp).onGloballyPositioned { lc ->
        val rootW = lc.findRootCoordinates().size.width
        if (rootW > 0) { val left = lc.positionInRoot().x + lc.size.width / 2f < rootW / 2f; if (left != onLeftHalf) onLeftHalf = left }
    }) {
        val right = LocalSpeedDemo.current?.onLeft ?: onLeftHalf
        val atTop = LocalSpeedAtTop.current
        Box(Modifier.align(if (atTop) (if (right) Alignment.BottomEnd else Alignment.BottomStart) else if (right) Alignment.TopEnd else Alignment.TopStart)
            .offset(x = if (right) 22.dp else (-22).dp, y = if (atTop) 14.dp else (-14).dp)) {
            SpeedLimitSign(engine, if (engine.limitSignStyle != "round") 56.dp else 48.dp)
        }
    }
}
