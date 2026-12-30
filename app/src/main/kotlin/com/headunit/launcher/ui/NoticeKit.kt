package com.headunit.launcher.ui

import androidx.compose.ui.composed
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.ui.springCard as spring
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * The cards that only turn up now and then (a trip that is planned, where the car is parked, new map data, a pop-up...): one look, and
 * one way of coming in. Only layers read what moves, so nothing is laid out again meanwhile.
 */

/** Comes in with a spring as it first shows: from [from] of its size and a little lower. */
@Composable
internal fun Modifier.popIn(from: Float = 0.9f, rise: Dp = 14.dp): Modifier {
    val a = remember { Animatable(if (AppLook.anim) 0f else 1f) }
    LaunchedEffect(Unit) { a.animateTo(1f, spring(0.68f, 380f)) }
    return graphicsLayer {
        val v = a.value; val s = from + (1f - from) * v
        alpha = (v * 1.6f).coerceIn(0f, 1f); scaleX = s; scaleY = s; translationY = rise.toPx() * (1f - v)
    }
}

/** A sign turning in with a bounce, a moment after its card. */
@Composable
internal fun Modifier.spinIn(degrees: Float = -70f): Modifier {
    val a = remember { Animatable(if (AppLook.anim) 0f else 1f) }
    LaunchedEffect(Unit) { a.animateTo(1f, spring(0.5f, 260f)) }
    return graphicsLayer { val v = a.value; rotationZ = degrees * (1f - v); val s = 0.4f + 0.6f * v; scaleX = s; scaleY = s }
}

/** A sign in a disc of its own colour. */
@Composable
internal fun SignDisc(icon: ImageVector, tint: Color, size: Dp = 48.dp, solid: Boolean = false) {
    val c = LocalVw.current
    val fill = if (solid) tint else tint.copy(alpha = 0.2f).compositeOver(c.surface.copy(alpha = 1f))
    Box(Modifier.size(size).clip(CircleShape).filled(fill), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = if (solid) (if (tint == c.accent) accentInk(c) else inkOn(tint)) else tint, modifier = Modifier.size(size * 0.54f).spinIn())
    }
}

/** What a pop-up lies on. */
@Composable
internal fun Modifier.dialogBox(most: Dp): Modifier {
    val c = LocalVw.current; val shape = Look.PanelShape
    return popIn(0.86f, 30.dp).widthIn(max = most).fillMaxWidth().clip(shape).background(c.panel).border(1.dp, c.line, shape).padding(22.dp)
}

internal class NoticeAct(val name: String, val icon: ImageVector? = null, val act: () -> Unit)

/**
 * A card with something to tell: its sign, a title with a line under it, and what can be done about it as connected buttons below.
 * [tap]: the card itself can be tapped; [close]: a round ✕ at its end; [hot]: it's urgent, so the sign is filled.
 */
@Composable
internal fun NoticeCard(icon: ImageVector, tint: Color, title: String, sub: String, modifier: Modifier = Modifier, subTint: Color? = null, hot: Boolean = false,
                        go: NoticeAct? = null, other: NoticeAct? = null, tap: (() -> Unit)? = null, close: (() -> Unit)? = null, closeName: String? = null) {
    val c = LocalVw.current
    Column(modifier.fillMaxWidth().popIn().panel(8.dp, RoundedCornerShape(32.dp), c.surface.copy(alpha = 1f))
        .then(if (tap != null) Modifier.clickable(remember { MutableInteractionSource() }, null) { tap() } else Modifier).padding(11.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SignDisc(icon, tint, solid = hot)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((-1).dp)) {
                Words(title, 16.5.sp, c.text)
                if (sub.isNotBlank()) Words(sub, 13.sp, subTint ?: c.sub, weight = FontWeight.Bold)
            }
            // (a card with one thing to do has it at its end)
            if (go != null && other == null) NoticeButton(go, true, Modifier.height(46.dp), 23.dp, 23.dp)
            if (close != null) MorphBox(c.tile, 21.dp, Modifier.size(42.dp), close) { p -> Icon(Icons.Rounded.Close, closeName ?: L.t("Close"), tint = c.text, modifier = Modifier.size(22.dp).turning(p, 90f)) }
        }
        if (go != null && other != null) Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            NoticeButton(go, true, Modifier.weight(1.25f).height(48.dp), 24.dp, 12.dp)
            NoticeButton(other, false, Modifier.weight(1f).height(48.dp), 12.dp, 24.dp)
        }
    }
}

@Composable
internal fun NoticeButton(a: NoticeAct, main: Boolean, modifier: Modifier, start: Dp, end: Dp, fill: Color? = null, ink: Color? = null) {
    val c = LocalVw.current
    val fg = ink ?: if (main) accentInk(c) else c.text
    MorphBox(fill ?: if (main) c.accent else c.tile, start, modifier, a.act, endCorner = end) { p ->
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (a.icon != null) Icon(a.icon, null, tint = fg, modifier = Modifier.size(21.dp).turning(p))
            Words(a.name, 15.5.sp, fg)
        }
    }
}

/** Busy: a soft flower turning round, whose petals come and go. */
@Composable
internal fun Loader(size: Dp, color: Color, modifier: Modifier = Modifier) {
    val turn = androidx.compose.animation.core.rememberInfiniteTransition(label = "loader")
    val at = turn.animateFloat(0f, 1f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(2600, easing = androidx.compose.animation.core.LinearEasing)), label = "turn")
    val path = remember { Path() }
    Canvas(modifier.size(size)) {
        val t = at.value; val half = this.size.minDimension / 2
        // (three beats in one round: from a near circle to deep petals and back)
        val deep = 0.05f + 0.13f * (0.5f - 0.5f * cos(t * 6 * PI).toFloat()); val lean = (t * 2 * PI).toFloat()
        path.rewind()
        for (i in 0 until 84) {
            val a = i / 84f * 2 * PI.toFloat()
            val r = half * (1f - deep + deep * cos(7 * a))
            val x = half + r * cos(a + lean); val y = half + r * sin(a + lean)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        drawPath(path, color)
    }
}

/** The corners of row [i] of [n] in a connected list. */
internal fun rowCorners(i: Int, n: Int, out: Dp = 24.dp, inner: Dp = 8.dp) = RoundedCornerShape(if (i == 0) out else inner, if (i == 0) out else inner, if (i == n - 1) out else inner, if (i == n - 1) out else inner)

/** A tap on a row of a list: what's on it gives way a little. */
internal fun Modifier.rowClick(onClick: () -> Unit): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val p = animateFloatAsState(if (pressed && AppLook.anim) 1f else 0f, spring(0.45f, 520f), label = "row")
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    graphicsLayer { val s = 1f - 0.045f * p.value; scaleX = s; scaleY = s }.clickable(src, null) {
        try { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove) } catch (_: Exception) { }
        onClick()
    }
}
