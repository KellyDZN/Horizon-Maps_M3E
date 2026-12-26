package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import kotlinx.coroutines.delay

/*
 * Choosing between designs by looking at them: a row of cards to swipe through, each with the design itself drawn small from
 * example figures (the app's own cards, not pictures of them, so they follow the theme). Tap one to use it.
 */

/** The colours of the map screen, for what's shown of it in the settings (whose own differ). */
internal val LocalMapVw = staticCompositionLocalOf<Vw?> { null }

/** A design to draw whatever is picked in the settings: set only round an example. */
internal val LocalSampleDesign = staticCompositionLocalOf<String?> { null }

/** [cardW] x [cardH]: a card on the screen; [w] x [h]: the room the design is laid out in, at its real size. */
internal class SampleSize(val cardW: Int, val cardH: Int, val w: Int, val h: Int)

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun SDesigns(title: String, sub: String?, options: List<Pair<String, String>>, value: String, room: SampleSize, onPick: (String) -> Unit, sample: @Composable BoxScope.(String) -> Unit) {
    Segment {
        val at = options.indexOfFirst { it.first == value }.coerceAtLeast(0)
        val state = rememberLazyListState(at)
        // (put together only once the page has opened and the row is about to be seen: a page of them at once would hold it up)
        var near by remember { mutableStateOf(false) }
        var ready by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { delay(if (AppLook.anim) 470 else 60); ready = true }
        val below = with(LocalDensity.current) { LocalConfiguration.current.screenHeightDp.dp.toPx() } * 1.25f
        Column(Modifier.fillMaxWidth().onGloballyPositioned { if (!near && it.positionInRoot().y < below) near = true }.padding(bottom = 12.dp)) {
            SItem(title, sub)
            LazyRow(Modifier.bleed(14).fillMaxWidth(), state, contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Start)) {
                itemsIndexed(options, key = { _, o -> o.first }) { i, (id, label) -> DesignCard(label, id == value, room, near && ready, i, { onPick(id) }) { sample(id) } }
            }
        }
    }
}

@Composable
private fun DesignCard(label: String, on: Boolean, room: SampleSize, show: Boolean, i: Int, pick: () -> Unit, body: @Composable BoxScope.() -> Unit) {
    val c = LocalVw.current
    val map = LocalMapVw.current ?: c
    val src = remember { MutableInteractionSource() }
    val held by src.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val press = animateFloatAsState(if (held && AppLook.anim) 1f else 0f, spring(0.45f, 600f), label = "card")
    val corner by animateDpAsState(if (on) 30.dp else 20.dp, if (AppLook.anim) spring(0.55f, 380f) else snap(), label = "corner")
    val edge by animateColorAsState(if (on) c.accent else Color.Transparent, tween(if (AppLook.anim) 200 else 0), label = "edge")
    val come = remember { Animatable(0f) }
    LaunchedEffect(show) { if (show) { if (AppLook.anim) { delay(i.coerceAtMost(3) * 45L); come.animateTo(1f, tween(260)) } else come.snapTo(1f) } }
    Column(Modifier.width((room.cardW + 8).dp).graphicsLayer { val s = 1f - 0.045f * press.value; scaleX = s; scaleY = s }, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size((room.cardW + 8).dp, (room.cardH + 8).dp).background(edge, RoundedCornerShape((corner + 4.dp).coerceAtLeast(0.dp))).padding(4.dp).clip(RoundedCornerShape(corner.coerceAtLeast(0.dp))).background(if (map.dark) Color(0xFF0B0D15) else Color(0xFFE9ECF2))) {
            if (show) Box(Modifier.fillMaxSize().clearAndSetSemantics { }.graphicsLayer { alpha = come.value }) {
                val d = LocalDensity.current
                val k = minOf(room.cardW.toFloat() / room.w, room.cardH.toFloat() / room.h)
                CompositionLocalProvider(LocalVw provides map, LocalPageLook provides null, LocalTiles provides false, LocalFork provides false, LocalDensity provides Density(d.density * k, 1f)) {
                    // (as many of its own units as fill the card, so a map behind it reaches the edges)
                    Box(Modifier.requiredSize((room.cardW / k).dp, (room.cardH / k).dp), contentAlignment = Alignment.Center) { body() }
                }
            }
            // (on top of it all: the example takes no touches of its own)
            Box(Modifier.fillMaxSize().selectable(on, src, null, role = Role.RadioButton) { try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) { }; pick() })
        }
        Row(Modifier.padding(top = 6.dp).height(28.dp).background(if (on) c.accent else Color.Transparent, CircleShape).padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            if (on) Icon(Icons.Rounded.Check, null, tint = accentInk(c), modifier = Modifier.padding(end = 4.dp).size(17.dp))
            Words(label, 13.5.sp, if (on) accentInk(c) else c.sub)
        }
    }
}

/** A bit of map: streets, and the route through them. */
internal fun DrawScope.sketchMap(dark: Boolean, route: Boolean, unit: Float) {
    val road = if (dark) Color(0xFF1F2540) else Color.White
    val w = size.width; val h = size.height
    fun line(color: Color, wide: Float, vararg p: Pair<Float, Float>) {
        val path = Path().apply { moveTo(p[0].first * w, p[0].second * h); for (q in p.drop(1)) lineTo(q.first * w, q.second * h) }
        drawPath(path, color, style = Stroke(wide * unit, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    line(road, 13f, -0.05f to 0.22f, 0.4f to 0.3f, 1.05f to 0.14f)
    line(road, 13f, 0.18f to -0.05f, 0.28f to 0.5f, 0.14f to 1.05f)
    line(road, 13f, -0.05f to 0.72f, 0.5f to 0.62f, 1.05f to 0.8f)
    line(road, 13f, 0.86f to -0.05f, 0.78f to 0.55f, 0.9f to 1.05f)
    if (route) { line(Color(0xFFD8F3FF), 17f, 0.52f to 1.05f, 0.5f to 0.62f, 0.8f to 0.42f, 0.84f to -0.05f); line(Color(0xFF0CC0FF), 12f, 0.52f to 1.05f, 0.5f to 0.62f, 0.8f to 0.42f, 0.84f to -0.05f) }
}

@Composable
internal fun BoxScope.MapGround(route: Boolean = true) {
    val dark = LocalVw.current.dark
    Canvas(Modifier.matchParentSize()) { sketchMap(dark, route, 1.dp.toPx()) }
}

/** "Off", as a card of its own. */
@Composable
internal fun OffSample() {
    val c = LocalVw.current
    Icon(Icons.Rounded.Block, null, tint = c.sub.copy(alpha = 0.6f), modifier = Modifier.size(46.dp))
}

/** An app theme, as a small home screen in its own colours and shapes. */
@Composable
internal fun BoxScope.ThemeSample(id: String) {
    val ctx = LocalContext.current
    val dark = LocalVw.current.dark || id == "amoled"
    val v = remember(id, dark) {
        val base = if (dark) DarkVw else LightVw
        when (id) {
            "horizon" -> richVw(base)
            "m3e" -> if (android.os.Build.VERSION.SDK_INT >= 31) (if (dark) androidx.compose.material3.dynamicDarkColorScheme(ctx) else androidx.compose.material3.dynamicLightColorScheme(ctx)).let {
                base.copy(surface = it.surfaceContainer, tile = it.surfaceContainerHighest, text = it.onSurface, sub = it.onSurfaceVariant, accent = it.primary, onAccent = it.onPrimary, m3e = true) }
                else navVw(base).copy(accent = Color(0xFFB0C6FF), onAccent = Color(0xFF0F2153), m3e = true)
            "amoled" -> navVw(base).copy(surface = Color.Black, tile = Color(0xFF121318))
            else -> navVw(base)
        }
    }
    val round = when (id) { "horizon" -> 12.dp; "m3e", "amoled" -> 34.dp; else -> 24.dp }
    val key = when (id) { "horizon" -> 12.dp; else -> 26.dp }
    val line = if (id == "amoled") Modifier.background(AmoledEdge, RoundedCornerShape(round)).padding(1.5.dp) else Modifier
    if (id == "amoled") Box(Modifier.matchParentSize().background(Color.Black))
    MapGround()
    Row(Modifier.align(Alignment.TopCenter).padding(12.dp).fillMaxWidth().then(line).background(v.surface.copy(alpha = 1f), RoundedCornerShape(round)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(46.dp).background(v.accent, RoundedCornerShape(if (id == "horizon") 10.dp else 23.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.TurnRight, null, tint = accentInk(v), modifier = Modifier.size(30.dp)) }
        Column(Modifier.padding(start = 12.dp)) { Words("300 m", 22.sp, v.text); Box(Modifier.padding(top = 3.dp).size(96.dp, 9.dp).background(v.sub.copy(alpha = 0.5f), CircleShape)) }
    }
    Column(Modifier.align(Alignment.CenterEnd).padding(end = 12.dp, top = 46.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (n in 0..1) Box(Modifier.size(46.dp).background(if (n == 0) v.surface.copy(alpha = 1f) else v.accent, RoundedCornerShape(key)), contentAlignment = Alignment.Center) {
            Icon(if (n == 0) BoldGlyphs.star else Icons.Rounded.Layers, null, tint = if (n == 0) v.text else accentInk(v), modifier = Modifier.size(23.dp))
        }
    }
    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(v.surface.copy(alpha = 1f), RoundedCornerShape(round, round, 0.dp, 0.dp)).padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.weight(1f).height(34.dp).background(v.tile, RoundedCornerShape(if (id == "horizon") 8.dp else 17.dp)))
        Box(Modifier.size(56.dp, 34.dp).background(v.accent, RoundedCornerShape(if (id == "horizon") 8.dp else 17.dp)))
    }
}

/** Out over the padding of the card it's in, [by] dp on each side. */
private fun Modifier.bleed(by: Int): Modifier = layout { m, cons ->
    val x = by.dp.roundToPx()
    val p = m.measure(cons.copy(minWidth = 0, maxWidth = cons.maxWidth + 2 * x))
    layout(cons.maxWidth, p.height) { p.place(-x, 0) }
}
