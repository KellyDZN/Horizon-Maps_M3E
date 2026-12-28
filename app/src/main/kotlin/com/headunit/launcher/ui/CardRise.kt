package com.headunit.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import com.headunit.launcher.ui.springCard as spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import com.headunit.launcher.AppLook
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * How far the trip card is pulled up. Everything that moves with it hangs on this one value: the round displays ride on the card, the
 * music and the map menu fade, the turn card folds and your arrow keeps clear. It's only read while placing and drawing, so nothing is
 * rebuilt on the way.
 */
internal class CardRise(private val scope: CoroutineScope) {
    private val go = Animatable(0f)
    /** How far it can go, in pixels: as tall as its pages. */
    var most by mutableFloatStateOf(0f)
    /** Open, or on its way there. */
    var open by mutableStateOf(false)
        private set
    /** A finger is on it: what it shows further up is made ready before it moves. */
    var warm by mutableStateOf(false)
    val up: Float get() = go.value.coerceIn(0f, maxOf(0f, most))
    /** 0 folded, 1 open. */
    val share: Float get() = if (most <= 0f) 0f else up / most
    /** How much of what fades out is left: gone at half way. */
    val left: Float get() = smooth(1f - share * 2f)

    fun drag(dy: Float) { val to = (up - dy).coerceIn(0f, most); scope.launch(start = CoroutineStart.UNDISPATCHED) { go.snapTo(to) } }
    /** Let go with [speed] (pixels a second, down is more). */
    fun drop(speed: Float, fast: Float) = to(if (speed < -fast) true else if (speed > fast) false else share > 0.5f, -speed)
    fun to(on: Boolean, speed: Float = 0f) {
        open = on; if (on) warm = true
        if (most <= 0f) return
        scope.launch { val end = if (on) most else 0f; if (AppLook.anim) go.animateTo(end, spring(0.9f, 180f, 0.5f), speed) else go.snapTo(end) }
    }
    fun reset() { open = false; warm = false; scope.launch(start = CoroutineStart.UNDISPATCHED) { go.snapTo(0f) } }
}

internal fun smooth(x: Float): Float { val t = x.coerceIn(0f, 1f); return t * t * (3f - 2f * t) }

/** For the turn card, which folds to one line as the trip card comes up; none where that doesn't happen. */
internal val LocalRise = compositionLocalOf<CardRise?> { null }

/** Rides on the card. */
internal fun Modifier.riding(r: CardRise): Modifier = graphicsLayer { translationY = -r.up }

/** Pulled up and down by the finger. */
internal fun Modifier.pullsUp(r: CardRise, touched: () -> Unit): Modifier = this
    .pointerInput(r) { awaitEachGesture { awaitFirstDown(false, PointerEventPass.Initial); r.warm = true } }
    .pointerInput(r) {
        val v = VelocityTracker()
        detectVerticalDragGestures(onDragStart = { v.resetTracking(); touched() }, onDragCancel = { r.drop(0f, 1f) }, onDragEnd = { r.drop(v.calculateVelocity().y, 420.dp.toPx()) }) { ch, dy ->
            // (the card moves along under the finger: its speed is measured on the screen)
            v.addPosition(ch.uptimeMillis, androidx.compose.ui.geometry.Offset(0f, ch.position.y - r.up)); ch.consume(); r.drag(dy)
        }
    }

/** Back folds the card, and the map's camera and an opened trip display follow it. Apart, so the whole screen isn't rebuilt as it opens. */
@Composable
internal fun RiseWatch(engine: NavEngine, r: CardRise) {
    BackHandler(enabled = engine.route != null && r.open) { r.to(false) }
    LaunchedEffect(r.open) {
        if (r.open && engine.prefs.s(PreferenceKeys.TRIP_OPEN, "") == "1") engine.prefs.put(PreferenceKeys.TRIP_OPEN, "")
    }
    LaunchedEffect(r.warm, r.open) { if (r.warm && !r.open) { delay(2_500); while (r.share > 0f) delay(1_000); r.warm = false } }
    LaunchedEffect(r) { snapshotFlow { r.share }.collect { engine.cardMoves(it.toDouble()) } }
    DisposableEffect(r) { onDispose { engine.cardMoves(0.0) } }
}
