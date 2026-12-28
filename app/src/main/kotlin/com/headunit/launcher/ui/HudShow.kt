package com.headunit.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.headunit.launcher.AppLook
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The music and the map pill while the turn card is opened: they leave to their sides, and swing back in once it folds. The music rolls
 * in and its ring fills, the pill glides after it and its needle settles. All of it is read only while drawing.
 */
internal object HudShow {
    /** They're out, or on their way. */
    var away by mutableStateOf(false)
    /** 1 in place, 0 gone; a little past 1 as they swing. */
    val music = Animatable(1f); val pill = Animatable(1f)
    /** How much of the ring and of the logo shows; how far the cover and the needle are turned, in degrees. */
    val ring = Animatable(1f); val brand = Animatable(1f); val cover = Animatable(0f); val needle = Animatable(0f)
}

@Composable
internal fun HudShowWatch(out: Boolean) = LaunchedEffect(out) {
    val h = HudShow; h.away = out
    if (!AppLook.anim) { val v = if (out) 0f else 1f; h.music.snapTo(v); h.pill.snapTo(v); h.ring.snapTo(1f); h.brand.snapTo(v); h.cover.snapTo(0f); h.needle.snapTo(0f); return@LaunchedEffect }
    fun wait(ms: Int) = (ms / Pace.hud).toLong()
    if (out) {
        launch { h.music.animateTo(0f, tweenHud(170)); h.ring.snapTo(0f); h.cover.snapTo(-110f) }
        launch { h.pill.animateTo(0f, tweenHud(170, 30)); h.needle.snapTo(-150f) }
        launch { h.brand.animateTo(0f, tweenHud(100)) }
    } else {
        launch { delay(wait(100)); h.music.animateTo(1f, springHud(0.62f, 170f)) }
        launch { delay(wait(100)); h.cover.animateTo(0f, springHud(0.7f, 120f)) }
        launch { delay(wait(180)); h.pill.animateTo(1f, springHud(0.64f, 170f)) }
        launch { delay(wait(200)); h.needle.animateTo(0f, springHud(0.3f, 72f)) }
        launch { delay(wait(220)); h.ring.animateTo(1f, tweenHud(500)) }
        launch { delay(wait(500)); h.brand.animateTo(1f, tweenHud(250)) }
    }
}

/** Out to its side and back in, as far as [at] says. */
internal fun Modifier.swings(right: Boolean, at: () -> Float): Modifier = graphicsLayer {
    val v = at(); if (v == 1f) return@graphicsLayer
    alpha = (v * 2.2f).coerceIn(0f, 1f); scaleX = 0.62f + 0.38f * v; scaleY = scaleX
    translationX = if (v <= 0f) 9_999f else (if (right) 96f else -96f) * density * (1f - v)
}
