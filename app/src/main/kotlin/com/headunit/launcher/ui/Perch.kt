package com.headunit.launcher.ui

import androidx.compose.animation.core.Animatable
import com.headunit.launcher.ui.springHud as spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import com.headunit.launcher.AppLook
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Where something hung at the side of the map stands: the music and the map menu. Its own place is a share ([place], 0 to 1) of the way
 * from just under the turn card, as low as that card gets, down to just above the round displays. When the card grows (lanes, a camera,
 * the weather) and reaches it, it glides down in front of it and back up afterwards. It never reaches the round displays, so it moves none of them.
 */
internal class Perch(start: Float, private val scope: CoroutineScope) {
    var place by mutableFloatStateOf(start)
    /** Being dragged by the finger. */
    var held by mutableStateOf(false)
    /** While it's dragged: how far, from where it was. */
    var pulled by mutableStateOf(Offset.Zero)
    /** From the top of the box; below 0 until it's known. */
    val y = Animatable(-1f)
    /** On its way into place after it was let go. */
    val x = Animatable(0f)
    /** The room there is: from the top, down to the end, and how tall it is itself. */
    var top = 0f; var end = 0f; var high = 1f
    private var low = Float.MAX_VALUE

    fun room(top: Float, end: Float, high: Float) { this.top = top; this.end = end; this.high = high; low = minOf(low, top) }
    private val free: Float get() = (end - high - low).coerceAtLeast(1f)
    private fun kept(v: Float) = v.coerceIn(top, maxOf(top, end - high))
    fun goal(): Float = kept(low + place * free)
    /** Where it's drawn. */
    fun now(): Float = (if (y.value < 0f) goal() else y.value).let { if (held) kept(it + pulled.y) else it }

    fun lift() { pulled = Offset.Zero; held = true }
    fun drag(by: Offset) { pulled += by }

    /** Let go: true when it goes to the other side ([right]: it's on the right one now), [way] pixels across. */
    fun drop(right: Boolean, way: Float): Boolean {
        val at = now(); val px = pulled.x; val over = kotlin.math.abs(px) > way * 0.38f && (px < 0f) == right
        place = ((at - low) / free).coerceIn(0f, 1f)
        val from = if (over) px + (if (right) way else -way) else px
        // (started right away, so nothing is drawn in between)
        scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { y.snapTo(at) }
        scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { x.snapTo(if (AppLook.anim) from else 0f); x.animateTo(0f, spring(0.8f, 420f)) }
        held = false; pulled = Offset.Zero; if (over) side = !right
        return over
    }

    private var side: Boolean? = null
    /** Sent to the other side without being dragged there itself (the other of the two came over): it glides across. */
    @Composable
    fun Side(right: Boolean, way: Float) {
        androidx.compose.runtime.SideEffect {
            val was = side; side = right
            if (was != null && was != right && AppLook.anim) scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { x.snapTo(if (right) -way else way); x.animateTo(0f, spring(0.82f, 260f)) }
        }
    }
}

/** [key]: another one starts its place afresh (with a route and without). */
@Composable
internal fun rememberPerch(start: Int, key: Any?, top: Float, end: Float, high: Float): Perch {
    val scope = rememberCoroutineScope()
    val p = remember(key) { Perch(start.coerceIn(0, 1000) / 1000f, scope) }
    p.room(top, end, high)
    val goal = p.goal()
    LaunchedEffect(p, goal, p.held) {
        if (p.held) return@LaunchedEffect
        if (p.y.value < 0f || !AppLook.anim) p.y.snapTo(goal) else p.y.animateTo(goal, spring(0.7f, 170f))
    }
    return p
}
