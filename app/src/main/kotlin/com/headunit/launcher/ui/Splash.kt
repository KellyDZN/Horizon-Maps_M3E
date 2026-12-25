package com.headunit.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.headunit.launcher.R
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
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade.value }.background(Color(0xFF22104A))
        .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } },
        contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(340.dp)) {
            val g = glow.value
            if (g > 0f) drawCircle(Brush.radialGradient(listOf(Color(0xFFFF7AC3).copy(alpha = 0.75f * g), Color(0xFF9D6BFF).copy(alpha = 0.4f * g), Color.Transparent),
                radius = size.minDimension / 2f))
        }
        Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.size(240.dp).graphicsLayer {
            val s = 0.94f + 0.08f * glow.value; scaleX = s; scaleY = s })
    }
}
