package com.headunit.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springHud as spring
import com.headunit.launcher.ui.tweenHud as tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.GainColours
import com.headunit.launcher.L
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/*
 * What the round displays on the navigation screen share: their figures and arcs, swiping to the next design, and holding one to
 * drag it to the other side. They're drawn in a square of 104.
 */

/** The colours for time gained, time lost and standing in traffic (GainColours.kt). */
internal class GainInk(val gain: Color, val loss: Color, val jam: Color)
/** Set round a picture in the settings that shows another pair than the one in use. */
internal val LocalGainInk = staticCompositionLocalOf<GainInk?> { null }

@Composable
internal fun gainLoss(): GainInk {
    LocalGainInk.current?.let { return it }
    val p = GainColours.now(AppLook.prefs); val accent = LocalVw.current.accent
    return remember(p.gain, p.loss, p.jam, accent) { GainInk(if (p.gain == GainColours.ACCENT) accent else Color(p.gain), Color(p.loss), Color(p.jam)) }
}

/** Figures and words on a dial: one line, exactly in the middle of the height it's put at. */
@Composable
internal fun DialText(text: String, size: Float, color: Color, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.ExtraBold) =
    Text(text, color = color, maxLines = 1, softWrap = false, modifier = modifier,
        style = TextStyle(fontFamily = AppFont, fontSize = size.sp, lineHeight = (size * 1.2f).sp, fontWeight = weight, fontFeatureSettings = "tnum",
            platformStyle = PlatformTextStyle(includeFontPadding = false), lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)))

/** Its middle at [x], [y] of the square of 104. */
internal fun Modifier.centreAt(y: Float, x: Float = 52f): Modifier = layout { m, _ ->
    val p = m.measure(androidx.compose.ui.unit.Constraints())
    layout(0, 0) { p.place((x.dp.toPx() - p.width / 2f).toInt(), (y.dp.toPx() - p.height / 2f).toInt()) }
}

/** An arc round the middle: from [a0] to [a1] degrees (0: the top, clockwise), its middle line at [r] of 52. */
internal fun DrawScope.dialArc(color: Color, a0: Float, a1: Float, r: Float, w: Float, cap: StrokeCap = StrokeCap.Round) {
    val u = size.width / 104f; val i = (52f - r) * u
    drawArc(color, a0 - 90f, a1 - a0, false, Offset(i, i), Size(2 * r * u, 2 * r * u), style = Stroke(w * u, cap = cap))
}
internal fun DrawScope.dialArc(brush: androidx.compose.ui.graphics.Brush, a0: Float, a1: Float, r: Float, w: Float) {
    val u = size.width / 104f; val i = (52f - r) * u
    drawArc(brush, a0 - 90f, a1 - a0, false, Offset(i, i), Size(2 * r * u, 2 * r * u), style = Stroke(w * u, cap = StrokeCap.Round))
}

/** A piece of a ring with rounded corners, for a square of 104 with [u] pixels to each unit. */
internal fun ringPiece(a0: Float, a1: Float, r0: Float, r1: Float, corner: Float, u: Float) = Path().apply {
    fun p(r: Float, a: Float): Offset { val t = Math.toRadians(a - 90.0); return Offset((52f + r * cos(t).toFloat()) * u, (52f + r * sin(t).toFloat()) * u) }
    val d0 = Math.toDegrees((corner / r0).toDouble()).toFloat(); val d1 = Math.toDegrees((corner / r1).toDouble()).toFloat()
    fun round(r: Float) = Rect((52f - r) * u, (52f - r) * u, (52f + r) * u, (52f + r) * u)
    fun bend(c: Offset, to: Offset) = quadraticTo(c.x, c.y, to.x, to.y)
    p(r1, a0 + d1).let { moveTo(it.x, it.y) }
    arcTo(round(r1), a0 + d1 - 90f, a1 - a0 - 2 * d1, false)
    bend(p(r1, a1), p(r1 - corner, a1)); p(r0 + corner, a1).let { lineTo(it.x, it.y) }
    bend(p(r0, a1), p(r0, a1 - d0)); arcTo(round(r0), a1 - d0 - 90f, -(a1 - a0 - 2 * d0), false)
    bend(p(r0, a0), p(r0 + corner, a0)); p(r1 - corner, a0).let { lineTo(it.x, it.y) }
    bend(p(r1, a0), p(r1, a0 + d1)); close()
}

// ------------------------------------------------------------------ swiping

/** Which way a display is swiped: up and down unless picked otherwise (Settings, HUD). */
internal fun swipesUp(prefs: com.headunit.launcher.Prefs, key: String) = prefs.s(key, "v") != "h"

/** A swipe far enough goes on: +1 (up or left) the next one, -1 the one before. The display follows the finger by [slide]. */
internal fun Modifier.swipeOn(up: Boolean, slide: Animatable<Float, AnimationVector1D>, onNext: (Int) -> Unit): Modifier = composed {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val next by rememberUpdatedState(onNext)
    // (sideways near the screen's edge, a swipe mustn't be taken for Android's back gesture)
    (if (up) Modifier else Modifier.systemGestureExclusion()).pointerInput(up) {
        var dragged = 0f
        fun span() = (if (up) size.height else size.width).toFloat().coerceAtMost(104.dp.toPx() * 1.3f)
        val end: () -> Unit = {
            val s = span(); val dir = if (dragged > 0f) 1 else -1; val far = kotlin.math.abs(dragged) > s * 0.3f
            scope.launch {
                if (far) {
                    try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) { }
                    if (AppLook.anim) slide.animateTo(dir * s, tween(110))
                    next(-dir)
                    if (AppLook.anim) slide.snapTo(-dir * s)
                }
                slide.animateTo(0f, if (AppLook.anim) spring(0.75f, 400f) else snap())
            }
        }
        val move: (androidx.compose.ui.input.pointer.PointerInputChange, Float) -> Unit = { ch, d -> ch.consume(); dragged += d; val s = span(); val x = dragged.coerceIn(-s, s); scope.launch { slide.snapTo(x) } }
        val stop: () -> Unit = { scope.launch { slide.animateTo(0f, spring(0.8f, 400f)) } }
        if (up) detectVerticalDragGestures({ dragged = 0f }, end, stop, move) else detectHorizontalDragGestures({ dragged = 0f }, end, stop, move)
    }
}

// ------------------------------------------------------------------ dragging to the other side

/** A place a held display can be let go at: another one ([id]: they swap) or a free one on top of a column. */
internal class HudTarget(val centre: Offset, val r: Float, val id: String?, val left: Boolean)

/** The display being dragged, how far, and where it can go. Read while drawing only, so dragging rebuilds nothing. */
internal class HudMover {
    var id by mutableStateOf<String?>(null)
    var by by mutableStateOf(Offset.Zero)
    /** The one it swaps with, on its way over. */
    var other by mutableStateOf<String?>(null)
    var otherBy by mutableStateOf(Offset.Zero)
    var targets by mutableStateOf<List<HudTarget>>(emptyList())
    var aim by mutableStateOf<HudTarget?>(null)
    var landing by mutableStateOf(false)
    /** Where each one is while nobody touches it (on the screen). */
    val at = mutableStateMapOf<String, Rect>()
    /** Counts up each time one was dropped somewhere new: it stands there at once instead of gliding there. */
    val landed = mutableStateMapOf<String, Int>()
}

/**
 * Held, the display lifts and follows the finger. [targets] says where it may go when it's lifted; [drop] is told where it was let
 * go, once it has settled there, or null with how far it was moved (the display then goes back by itself, unless [drop] says it's taken care of).
 */
internal fun Modifier.liftable(m: HudMover, id: String, on: Boolean, targets: () -> List<HudTarget>, drop: (HudTarget?, Offset) -> Boolean): Modifier = composed {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val where by rememberUpdatedState(targets)
    val done by rememberUpdatedState(drop)
    fun buzz(k: HapticFeedbackType) { try { haptic.performHapticFeedback(k) } catch (_: Exception) { } }
    androidx.compose.runtime.DisposableEffect(id) { onDispose { m.at.remove(id); if (m.id == id) { m.id = null; m.by = Offset.Zero; m.other = null; m.aim = null; m.landing = false } } }
    onGloballyPositioned { val p = it.positionInRoot(); val r = Rect(p, Size(it.size.width.toFloat(), it.size.height.toFloat())); if (m.at[id] != r) m.at[id] = r }
        .then(if (!on) Modifier else Modifier.pointerInput(id) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val held = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
                if (m.id != null) return@awaitEachGesture
                m.targets = where(); m.aim = null; m.by = Offset.Zero; m.landing = false; m.id = id
                buzz(HapticFeedbackType.LongPress)
                try {
                    while (true) {
                        val ch = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == held.id } ?: break
                        val d = ch.positionChange(); ch.consume()
                        if (!ch.pressed) break
                        m.by += d
                        val c = (m.at[id] ?: Rect.Zero).center + m.by
                        val near = m.targets.minByOrNull { (it.centre - c).getDistance() }
                        val mid = (m.targets.firstOrNull { it.id == null })
                        // (right on another one, or anywhere past the middle of the screen)
                        val hit = near?.takeIf { (it.centre - c).getDistance() < it.r * 1.15f } ?: mid?.takeIf { val half = this.size.width / 2f; val home = (m.at[id] ?: Rect.Zero).center.x; kotlin.math.abs(c.x - home) > (kotlin.math.abs(it.centre.x - home) * 0.5f).coerceAtLeast(half) }
                        if (hit !== m.aim) { m.aim = hit; if (hit != null) buzz(HapticFeedbackType.TextHandleMove) }
                    }
                } finally {
                    val aim = m.aim; val rest = m.at[id] ?: Rect.Zero; val moved = m.by
                    m.landing = true
                    scope.launch {
                        try {
                            if (aim == null) { if (done(null, moved)) m.landed[id] = (m.landed[id] ?: 0) + 1 else back(m, Offset.Zero, null, Offset.Zero) }
                            else {
                                val swap = aim.id?.let { o -> m.at[o]?.let { o to (rest.center - it.center) } }
                                back(m, aim.centre - rest.center, swap?.first, swap?.second ?: Offset.Zero)
                                if (done(aim, moved)) for (i in listOfNotNull(id, swap?.first)) m.landed[i] = (m.landed[i] ?: 0) + 1
                            }
                        } finally { m.by = Offset.Zero; m.otherBy = Offset.Zero; m.other = null; m.aim = null; m.id = null; m.landing = false }
                    }
                }
            }
        })
        .graphicsLayer {
            if (m.id == id) { translationX = m.by.x; translationY = m.by.y; if (!m.landing) { scaleX = 1.06f; scaleY = 1.06f } }
            else if (m.other == id) { translationX = m.otherBy.x; translationY = m.otherBy.y }
        }
}

private suspend fun back(m: HudMover, to: Offset, other: String?, otherTo: Offset) {
    if (!AppLook.anim) { m.by = to; m.other = other; m.otherBy = otherTo; return }
    m.other = other; m.otherBy = Offset.Zero
    coroutineScope {
        launch { Animatable(m.by, Offset.VectorConverter).animateTo(to, spring(0.78f, 420f)) { m.by = value } }
        if (other != null) launch { Animatable(Offset.Zero, Offset.VectorConverter).animateTo(otherTo, spring(0.82f, 420f)) { m.otherBy = value } }
    }
}

/** While one is held: a glow round it, and the places it can go to as dashed circles, the one it would land on lit. */
@Composable
internal fun HudPlaces(m: HudMover, modifier: Modifier) {
    val id = m.id ?: return
    if (m.landing) return
    val c = LocalVw.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    val dash = remember { floatArrayOf(14f, 12f) }
    Box(modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
        Canvas(Modifier.fillMaxSize()) {
            val st = Stroke(2.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(dash)); val aim = m.aim
            val home = m.at[id] ?: Rect.Zero
            drawCircle(c.text.copy(alpha = 0.35f), minOf(home.width, home.height) / 2, home.center - origin, style = st)
            for (t in m.targets) { val lit = t === aim
                if (t.id != null && !lit) continue
                if (lit) drawCircle(c.accent.copy(alpha = 0.22f), t.r, t.centre - origin)
                drawCircle(if (lit) c.accent else c.text.copy(alpha = 0.35f), t.r, t.centre - origin, style = st)
            }
            // (a glow made of a few see-through rings: a real blur is slow, and missing on older Android)
            val r = minOf(home.width, home.height) / 2 * 1.06f + 4.dp.toPx(); val at = home.center + m.by - origin
            for (i in 1..3) drawCircle(c.accent.copy(alpha = 0.13f), r, at, style = Stroke(3.dp.toPx() + i * 5.dp.toPx()))
            drawCircle(c.accent, r, at, style = Stroke(3.dp.toPx()))
        }
        val aim = m.aim
        if (aim != null && aim.id == null) DialText(L.t("Here"), 15f, c.accent, Modifier.layout { me, _ -> val p = me.measure(androidx.compose.ui.unit.Constraints()); layout(0, 0) { val q = aim.centre - origin; p.place((q.x - p.width / 2f).toInt(), (q.y - p.height / 2f).toInt()) } })
    }
}
