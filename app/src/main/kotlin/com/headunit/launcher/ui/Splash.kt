package com.headunit.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Once per start of the app, not again when the screen is rebuilt. */
private var splashShown = false

/** The app's icon over the map for a moment at start, glowing once. The map loads underneath meanwhile. */
@Composable
fun LaunchGlow() {
    var show by remember { mutableStateOf(!splashShown) }
    if (!show) return
    val glow = remember { Animatable(0f) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        splashShown = true
        if (com.headunit.launcher.AppLook.anim) {
            glow.animateTo(1f, tween(550, easing = FastOutSlowInEasing))
            glow.animateTo(0.45f, tween(350, easing = FastOutSlowInEasing))
            fade.animateTo(0f, tween(250))
        } else delay(500)
        show = false
    }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.background(Color.Black)
        .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
        contentAlignment = Alignment.Center) {
        // (the size Android's own splash draws it at, so nothing jumps when this takes over)
        val prefs = com.headunit.launcher.AppLook.prefs
        val icon = painterResource(com.headunit.launcher.AppIcon.front(if (prefs == null) "road" else com.headunit.launcher.AppIcon.shape(prefs), com.headunit.launcher.AppLook.preset))
        Image(icon, null, Modifier.size(288.dp))
        // the glow: just a faint light on the icon itself, no halo round it
        Image(icon, null, Modifier.size(288.dp).graphicsLayer { alpha = 0.28f * glow.value }, colorFilter = ColorFilter.tint(Color.White))
    }
}

/** The app's icon in the colours the app is in, as on the home screen: for a box cut to its shape. */
@Composable
internal fun IconPicture(shape: String, modifier: Modifier) = Box(modifier.graphicsLayer { clip = true }) {
    // (the outer sixth of an icon's picture is only there for the home screen's movements)
    val big = Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f }
    if (shape == "map") Image(painterResource(com.headunit.launcher.AppIcon.back(shape)), null, big) else Box(Modifier.fillMaxSize().background(Color(0xFF030304)))
    Image(painterResource(com.headunit.launcher.AppIcon.front(shape, com.headunit.launcher.AppLook.preset)), null, big)
}

/** For the settings. */
@Composable
internal fun androidx.compose.foundation.layout.BoxScope.IconSample(shape: String) = IconPicture(shape, Modifier.matchParentSize())
