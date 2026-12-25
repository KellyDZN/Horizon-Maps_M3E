package com.headunit.launcher.ui

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.headunit.launcher.AppLook
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/** Back, with the page following the finger of the back gesture (Android 14 and up; older ones just go back). */
@Composable
internal fun rememberBackProgress(enabled: Boolean, onBack: () -> Unit): Animatable<Float, AnimationVector1D> {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    PredictiveBackHandler(enabled) { events ->
        try {
            events.collect { progress.snapTo(if (AppLook.anim) it.progress else 0f) }
            onBack()
            scope.launch { progress.animateTo(0f, tween(220)) }
        } catch (e: CancellationException) {
            scope.launch { progress.animateTo(0f, spring(0.6f, 500f)) }
            throw e
        }
    }
    return progress
}

/** Shrinks the page into a rounded card as the back gesture goes on. Only the layer reads the progress: no recomposing. */
internal fun Modifier.backShrink(progress: Animatable<Float, AnimationVector1D>): Modifier = graphicsLayer {
    val v = progress.value
    val s = 1f - 0.1f * v
    scaleX = s; scaleY = s
    translationX = 36.dp.toPx() * v
    if (v > 0.001f) { shape = RoundedCornerShape(36.dp); clip = true } else clip = false
}

/** A card that springs open downwards from its top edge. */
@Composable
internal fun AppearFromTop(content: @Composable () -> Unit) {
    val a = remember { Animatable(if (AppLook.anim) 0f else 1f) }
    LaunchedEffect(Unit) { a.animateTo(1f, spring(0.65f, 380f)) }
    Box(Modifier.graphicsLayer {
        val v = a.value
        scaleY = 0.7f + 0.3f * v; scaleX = 0.94f + 0.06f * v
        alpha = v.coerceIn(0f, 1f)
        transformOrigin = TransformOrigin(0.5f, 0f)
    }) { content() }
}
