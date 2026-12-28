package com.headunit.launcher.ui

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import kotlin.math.roundToInt

/*
 * How fast things move (Settings › HUD › Animation speed): 1 is as it was made, 2 twice as fast. Each part of the app has its own, and
 * its files take their spring and tween from here instead of from Compose:
 *     import com.headunit.launcher.ui.springHud as spring
 */
internal object Pace {
    @Volatile var card = 1f
    @Volatile var turn = 1f
    @Volatile var hud = 1f
    @Volatile var start = 1f
    @Volatile var menu = 1f
    val keys = listOf(PreferenceKeys.PACE_CARD, PreferenceKeys.PACE_TURN, PreferenceKeys.PACE_HUD, PreferenceKeys.PACE_START, PreferenceKeys.PACE_MENU)
    fun of(prefs: Prefs, k: String) = prefs.i(k, 100).coerceIn(40, 200)
}

/** Keeps [Pace] as it's set. */
@Composable
internal fun PaceWatch(prefs: Prefs) {
    val v = Pace.keys.map { Pace.of(prefs, it) / 100f }
    SideEffect { Pace.card = v[0]; Pace.turn = v[1]; Pace.hud = v[2]; Pace.start = v[3]; Pace.menu = v[4] }
}

private fun <T> springAt(k: Float, damping: Float, stiffness: Float, near: T?): SpringSpec<T> = SpringSpec(damping, stiffness * k * k, near)
// (longer ones are not movements but time running, like the line of Undo: those stay)
private fun <T> tweenAt(k: Float, ms: Int, delay: Int, easing: Easing): TweenSpec<T> = if (ms > 1200) TweenSpec(ms, delay, easing) else TweenSpec((ms / k).roundToInt(), (delay / k).roundToInt(), easing)

internal fun <T> springCard(dampingRatio: Float = Spring.DampingRatioNoBouncy, stiffness: Float = Spring.StiffnessMedium, visibilityThreshold: T? = null) = springAt(Pace.card, dampingRatio, stiffness, visibilityThreshold)
internal fun <T> springTurn(dampingRatio: Float = Spring.DampingRatioNoBouncy, stiffness: Float = Spring.StiffnessMedium, visibilityThreshold: T? = null) = springAt(Pace.turn, dampingRatio, stiffness, visibilityThreshold)
internal fun <T> springHud(dampingRatio: Float = Spring.DampingRatioNoBouncy, stiffness: Float = Spring.StiffnessMedium, visibilityThreshold: T? = null) = springAt(Pace.hud, dampingRatio, stiffness, visibilityThreshold)
internal fun <T> springStart(dampingRatio: Float = Spring.DampingRatioNoBouncy, stiffness: Float = Spring.StiffnessMedium, visibilityThreshold: T? = null) = springAt(Pace.start, dampingRatio, stiffness, visibilityThreshold)
internal fun <T> springMenu(dampingRatio: Float = Spring.DampingRatioNoBouncy, stiffness: Float = Spring.StiffnessMedium, visibilityThreshold: T? = null) = springAt(Pace.menu, dampingRatio, stiffness, visibilityThreshold)
internal fun <T> tweenTurn(durationMillis: Int = 300, delayMillis: Int = 0, easing: Easing = FastOutSlowInEasing) = tweenAt<T>(Pace.turn, durationMillis, delayMillis, easing)
internal fun <T> tweenHud(durationMillis: Int = 300, delayMillis: Int = 0, easing: Easing = FastOutSlowInEasing) = tweenAt<T>(Pace.hud, durationMillis, delayMillis, easing)
internal fun <T> tweenStart(durationMillis: Int = 300, delayMillis: Int = 0, easing: Easing = FastOutSlowInEasing) = tweenAt<T>(Pace.start, durationMillis, delayMillis, easing)
internal fun <T> tweenMenu(durationMillis: Int = 300, delayMillis: Int = 0, easing: Easing = FastOutSlowInEasing) = tweenAt<T>(Pace.menu, durationMillis, delayMillis, easing)
