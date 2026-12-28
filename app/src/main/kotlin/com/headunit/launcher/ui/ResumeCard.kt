package com.headunit.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.OpenTrip
import com.headunit.launcher.ui.springStart as spring
import com.headunit.launcher.ui.tweenStart as tween

/** How much of the map the card takes from the bottom, with the gap over it (px; 0: it isn't there). What stands on the map keeps above it. */
internal object ResumeSpot { var px by mutableFloatStateOf(0f) }

/**
 * The trip that was closed before its destination, to carry on with: at the bottom of the start page's window ([start]), or above
 * whatever is at the bottom of the map while driving on without a route ([below] px). [slim]: a low screen, without the figures.
 */
@Composable
internal fun BoxScope.ResumeCard(engine: NavEngine, show: Boolean, start: Boolean, across: Float, high: Float, below: Float, slim: Boolean) {
    val trip = engine.openTrip
    // (kept while it leaves)
    var last by remember { mutableStateOf<OpenTrip?>(null) }
    if (trip != null && last !== trip) last = trip
    val up = remember { MutableTransitionState(false) }
    up.targetState = show && trip != null
    DisposableEffect(Unit) { onDispose { ResumeSpot.px = 0f; engine.resumeCover = 0.0 } }
    // (measured once: shown again at the same size it isn't told anew)
    var tall by remember { mutableFloatStateOf(0f) }
    val takes = if (up.targetState) tall else 0f
    androidx.compose.runtime.SideEffect { if (ResumeSpot.px != takes) ResumeSpot.px = takes }
    // (your arrow keeps above it while driving; on the start page the window's own share does it)
    LaunchedEffect(takes, start, below, high) { engine.resumeCover = if (takes > 0f && !start && high > 0f) ((takes + below) / high).toDouble() else 0.0 }
    if (!up.currentState && !up.targetState) return
    val real = LocalDensity.current
    val u = if (start) minOf(across / 411f, real.density * 1.35f) else real.density
    val dens = remember(u, real.fontScale, start) { Density(u, if (start) 1f else real.fontScale) }
    CompositionLocalProvider(LocalDensity provides dens) {
        AnimatedVisibility(up, Modifier.align(Alignment.BottomCenter).graphicsLayer {
            if (start) { val a = (1f - StartUi.pull * 2f).coerceIn(0f, 1f); alpha = a
                translationX = if (a > 0f) -StartUi.side * StartUi.wide else 9_999f; translationY = StartUi.edge() - high } else translationY = -below
        }.padding(bottom = if (start) 10.dp else 8.dp),
            enter = if (AppLook.anim) slideInVertically(spring(0.8f, 380f)) { it / 2 } + scaleIn(spring(0.8f, 380f), 0.9f) + fadeIn(tween(200)) else fadeIn(androidx.compose.animation.core.snap()),
            exit = if (AppLook.anim) slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 3 } + scaleOut(tween(220), 0.94f) + fadeOut(tween(160)) else fadeOut(androidx.compose.animation.core.snap())) {
            val t = last ?: return@AnimatedVisibility
            Box(Modifier.onSizeChanged { val h = it.height + (if (start) 14f else 10f) * u; if (tall != h) tall = h }.padding(horizontal = if (start) 20.dp else 12.dp).widthIn(max = if (slim) 440.dp else 480.dp)) {
                ResumeFace(engine, t, slim)
            }
        }
    }
}

@Composable
private fun ResumeFace(engine: NavEngine, t: OpenTrip, slim: Boolean) {
    val c = LocalVw.current; val surface = c.surface.copy(alpha = 1f); val shape = RoundedCornerShape(28.dp)
    val line = presetEdge(surface) ?: androidx.compose.ui.graphics.lerp(surface, c.text, 0.1f)
    Column(Modifier.fillMaxWidth().panel(8.dp, shape, surface).drawBehind { val w = 1.4.dp.toPx(); drawRoundRect(line, androidx.compose.ui.geometry.Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(28.dp.toPx() - w / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(w)) }
        .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = if (slim) 14.dp else 13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).background(c.accent.copy(alpha = 0.22f), RoundedCornerShape(15.dp)), Alignment.Center) { Icon(BoldGlyphs.route, null, tint = c.accent, modifier = Modifier.size(25.dp)) }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Words(L.t("Trip interrupted"), 12.8.sp, c.sub)
                Words(t.dest.name, 19.sp, c.text)
            }
            if (slim) Go(engine, 44.dp, Modifier.padding(end = 6.dp))
            Tap(Icons.Rounded.Close, L.t("Dismiss")) { engine.dropOpen() }
        }
        if (!slim) {
            val dim = c.sub.copy(alpha = 0.2f); val lit = c.accent
            Box(Modifier.padding(top = 12.dp, bottom = 11.dp).fillMaxWidth().height(8.dp).drawBehind {
                val r = CornerRadius(size.height / 2); drawRoundRect(dim, cornerRadius = r)
                drawRoundRect(lit, size = Size((size.width * t.frac).coerceIn(size.height, size.width), size.height), cornerRadius = r)
            })
            ResumeFigures(engine, t)
            Go(engine, 48.dp, Modifier.padding(top = 12.dp).fillMaxWidth())
        }
    }
}

/** (On its own: they count on while you drive without a route.) */
@Composable
private fun ResumeFigures(engine: NavEngine, t: OpenTrip) {
    val c = LocalVw.current; val v = engine.openValues; val ink = gainLoss()
    val secs = v.gainedSecs - v.lostSecs; val away = Math.abs(secs)
    val time = v.seconds.let { if (it >= 3600) "%d:%02d h".format(it / 3600, it / 60 % 60) else "${it / 60} min" }
    val by = if (away >= 3600) "%d:%02d h".format(away / 3600, away / 60 % 60) else "%d:%02d".format(away / 60, away % 60)
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        val one = Modifier.weight(1f)
        Figure(time, L.t("on the road"), c.text, one)
        Figure(v.avg?.let { "${Math.round(it * (if (engine.imperial) 2.23694 else 3.6))}" } ?: "–", if (engine.imperial) "Ø mph" else "Ø km/h", c.text, one)
        Figure((if (secs > 0) "+" else if (secs < 0) "−" else "±") + by, L.t(if (secs < 0) "lost" else "gained"), if (secs > 0) ink.gain.read() else if (secs < 0) ink.loss.read() else c.text, one)
        Figure(Geo.fmtDist(t.left, engine.imperial), L.t("still to drive"), c.text, one)
    }
}

@Composable
private fun Figure(value: String, name: String, ink: Color, modifier: Modifier) = Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
    Words(value, (if (value.length <= 7) 18f else 15.5f).sp, ink); Words(name, 12.sp, LocalVw.current.sub)
}

@Composable
private fun Go(engine: NavEngine, high: Dp, modifier: Modifier) {
    val c = LocalVw.current; val ink = accentInk(c)
    MorphBox(c.accent, high / 2, modifier.height(high), { engine.carryOnTrip() }) {
        Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.PlayCircle, null, tint = ink, modifier = Modifier.size(24.dp)); Words(L.t("Carry on with the trip"), 16.sp, ink, Modifier.padding(start = 9.dp))
        }
    }
}

@Composable
private fun Tap(icon: ImageVector, name: String, act: () -> Unit) {
    val c = LocalVw.current
    Box(Modifier.size(42.dp).semantics { contentDescription = name }.pressClick(act).background(c.sub.copy(alpha = 0.15f), CircleShape), Alignment.Center) { Icon(icon, null, tint = c.text.copy(alpha = 0.8f), modifier = Modifier.size(20.dp)) }
}
