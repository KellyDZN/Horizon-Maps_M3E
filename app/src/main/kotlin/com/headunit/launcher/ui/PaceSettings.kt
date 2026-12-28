package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import kotlin.math.roundToInt
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal object PacePage { var open by mutableStateOf(false) }

/** Settings › HUD › Animation speed: all of it at once, or each part by itself, with a small screen that moves as it's set. */
@Composable
internal fun PaceSettings(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current; val scope = rememberCoroutineScope()
    val shown = remember { Animatable(if (AppLook.anim) 0f else 1f) }
    var leaving by remember { mutableStateOf(false) }
    fun close() { if (leaving) return; leaving = true; scope.launch { if (AppLook.anim) shown.animateTo(0f, tweenMenu(190)); PacePage.open = false } }
    LaunchedEffect(Unit) { shown.animateTo(1f, springMenu(0.78f, 380f)) }
    val back = rememberBackProgress(!leaving) { close() }
    val on = prefs.b(PreferenceKeys.ANIMATIONS, true); val now = Pace.keys.map { Pace.of(prefs, it) }
    fun all(p: Int) { prefs.put(PreferenceKeys.ANIMATIONS, true); for (k in Pace.keys) prefs.put(k, p) }
    val quick = listOf(L.t("Calm") to 70, L.t("Normal") to 100, L.t("Brisk") to 140, L.t("Instant") to 0)
    val at = if (!on) 3 else quick.indexOfFirst { q -> now.all { it == q.second } }
    Box(Modifier.fillMaxSize().backShrink(back).graphicsLayer { val s = shown.value; alpha = s.coerceIn(0f, 1f); translationY = (1f - s) * 70.dp.toPx(); val k = 0.94f + 0.06f * s; scaleX = k; scaleY = k }
        .background(c.bg).pointerInput(Unit) { detectTapGestures { } }, contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 620.dp).fillMaxSize().padding(horizontal = 14.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                MorphBox(c.accent, 28.dp, Modifier.size(60.dp, 56.dp), { close() }) { Icon(Icons.Rounded.ArrowBack, L.t("Back"), tint = accentInk(c), modifier = Modifier.size(27.dp).turning(it, -20f)) }
                Words(L.t("Animation speed"), 23.sp, c.text, Modifier.weight(1f).padding(horizontal = 13.dp))
            }
            Stage(212, 411) { Moving(engine, on, now) }
            Row(Modifier.padding(top = 10.dp).fillMaxWidth().height(50.dp).background(c.surface2, CircleShape).padding(4.dp)) {
                quick.forEachIndexed { i, (name, p) ->
                    val fill by animateColorAsState(if (i == at) c.accent else c.accent.copy(alpha = 0f), tweenMenu(if (AppLook.anim) 200 else 0), label = "all")
                    Box(Modifier.weight(1f).height(42.dp).clip(CircleShape).background(fill).clickable { if (p == 0) prefs.put(PreferenceKeys.ANIMATIONS, false) else all(p) }, contentAlignment = Alignment.Center) {
                        Words(name, (if (name.length <= 8) 15f else 12.5f).sp, if (i == at) accentInk(c) else c.sub) }
                }
            }
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(top = 10.dp, bottom = 22.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val rows = listOf(L.t("Bottom card") to L.t("Swiping it up and down"), L.t("Turn card") to L.t("Opening the steps and the overview"), L.t("Displays, music and map menu") to L.t("Coming, going and moving"),
                    L.t("Start page") to L.t("Pulling up, and the history"), L.t("Menus and pages") to "")
                rows.forEachIndexed { i, (name, sub) ->
                    val a = if (i == 0) 27.dp else 9.dp; val b = if (i == rows.size - 1) 27.dp else 9.dp
                    Column(Modifier.fillMaxWidth().background(c.surface2, RoundedCornerShape(a, a, b, b)).padding(start = 17.dp, end = 17.dp, top = 13.dp, bottom = 15.dp).graphicsLayer { alpha = if (on) 1f else 0.45f }) {
                        var v by remember(now[i]) { mutableIntStateOf(now[i]) }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) { Words(name, 17.sp, c.text); if (sub.isNotEmpty()) Words(sub, 13.sp, c.sub, weight = FontWeight.Bold) }
                            Words("%.1f×".format(v / 100f), 16.sp, c.accent.read())
                        }
                        Bar(name, v, { v = it }) { prefs.put(PreferenceKeys.ANIMATIONS, true); prefs.put(Pace.keys[i], v) }
                    }
                }
            }
        }
    }
}

/** A plain filled bar from 0.4 to 2 times, the usual speed in its middle. */
@Composable
private fun Bar(name: String, v: Int, set: (Int) -> Unit, done: () -> Unit) {
    val c = LocalVw.current; val haptic = LocalHapticFeedback.current
    val put by rememberUpdatedState(set); val over by rememberUpdatedState(done); val now by rememberUpdatedState(v)
    fun at(x: Float): Int { val f = x.coerceIn(0f, 1f); return ((if (f < 0.5f) 40f + f * 120f else 100f + (f - 0.5f) * 200f) / 10f).roundToInt() * 10 }
    fun pick(x: Float) { val n = at(x); if (n != now) { try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) { }; put(n) } }
    Canvas(Modifier.padding(top = 11.dp).fillMaxWidth().height(34.dp).semantics { contentDescription = name }
        .pointerInput(Unit) { detectTapGestures { pick(it.x / size.width); over() } }
        .pointerInput(Unit) { detectHorizontalDragGestures(onDragEnd = { over() }, onDragCancel = { over() }) { ch, _ -> ch.consume(); pick(ch.position.x / size.width) } }) {
        val r = CornerRadius(size.height / 2); val f = if (v <= 100) (v - 40) / 120f else 0.5f + (v - 100) / 200f
        drawRoundRect(c.tile, cornerRadius = r)
        drawRoundRect(c.accent, size = Size(size.height + (size.width - size.height) * f.coerceIn(0f, 1f), size.height), cornerRadius = r)
    }
}

/** The small screen: the bottom card goes up and down, then the turn card opens and folds, over and over. */
@Composable
private fun BoxScope.Moving(engine: NavEngine, on: Boolean, now: List<Int>) {
    val c = LocalVw.current; val ground = c.surface.copy(alpha = 1f)
    val card = remember { Animatable(0f) }; val turn = remember { Animatable(0f) }; val hud = remember { Animatable(1f) }
    LaunchedEffect(on, now) {
        suspend fun go(a: Animatable<Float, *>, to: Float, spec: androidx.compose.animation.core.AnimationSpec<Float>) { if (on) a.animateTo(to, spec) else a.snapTo(to) }
        // (the speeds are put in place by the screen around this one, a moment after they're set)
        delay(60)
        while (true) {
            coroutineScope { launch { go(card, 0f, springCard(0.9f, 180f)) }; launch { go(turn, 0f, springTurn(0.94f, 320f)) }; launch { go(hud, 1f, springHud(0.64f, 170f)) } }
            for (which in listOf(card, turn)) {
                delay(650)
                coroutineScope { launch { if (which === card) go(card, 1f, springCard(0.9f, 180f)) else go(turn, 1f, springTurn(0.78f, 340f)) }; launch { go(hud, 0f, tweenHud(190)) } }
                delay(550)
                coroutineScope { launch { if (which === card) go(card, 0f, springCard(0.9f, 180f)) else go(turn, 0f, springTurn(0.94f, 320f)) }; launch { delay((if (on) 100 / Pace.hud else 0f).toLong()); go(hud, 1f, springHud(0.64f, 170f)) } }
            }
        }
    }
    fun Modifier.tall(from: Float, to: Float, p: () -> Float) = layout { m, k -> val h = ((from + (to - from) * p()) * density).roundToInt().coerceAtLeast(0); val b = m.measure(Constraints.fixed(k.maxWidth, h)); layout(b.width, h) { b.place(0, 0) } }
    // the music, and the map pill
    Canvas(Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 68.dp).size(70.dp).swings(false) { hud.value }) {
        drawCircle(ground); val w = 6.dp.toPx(); val i = w; val s = Size(size.width - 2 * i, size.height - 2 * i)
        drawArc(c.tile, 135f, 270f, false, Offset(i, i), s, style = Stroke(w, cap = StrokeCap.Round)); drawArc(c.accent, 135f, 130f * hud.value.coerceIn(0f, 1f), false, Offset(i, i), s, style = Stroke(w, cap = StrokeCap.Round))
        drawCircle(Brush.linearGradient(listOf(Color(0xFFFF9A5C), Color(0xFF8A3B86))), size.width * 0.31f)
    }
    Box(Modifier.align(Alignment.TopEnd).padding(end = 16.dp, top = 64.dp).swings(true) { hud.value }.graphicsLayer { scaleX = 0.62f; scaleY = 0.62f; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0f) }) { MapPillarFolded(engine) }
    // the turn card
    Column(Modifier.align(Alignment.TopCenter).padding(12.dp).fillMaxWidth().tall(48f, 128f) { turn.value }.clip(RoundedCornerShape(23.dp)).background(ground).padding(horizontal = 14.dp)) {
        Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) { Icon(BoldGlyphs.route, null, tint = c.accent, modifier = Modifier.size(25.dp)); Words("350 m", 20.sp, c.text, Modifier.padding(start = 12.dp)) }
        for (w in listOf(0.7f, 0.5f, 0.62f)) Box(Modifier.padding(bottom = 13.dp).fillMaxWidth(w).height(10.dp).graphicsLayer { alpha = turn.value.coerceIn(0f, 1f) }.background(c.tile, CircleShape))
    }
    // the bottom card
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().tall(56f, 138f) { card.value }.clip(RoundedCornerShape(24.dp, 24.dp, 0.dp, 0.dp)).background(ground).padding(horizontal = 20.dp)) {
        Row(Modifier.fillMaxWidth().height(56.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) { Words("20 min", 18.sp, Good); Words("15:11", 18.sp, c.text); Words("19 km", 18.sp, c.text) }
        Box(Modifier.fillMaxWidth().height(70.dp).graphicsLayer { alpha = card.value.coerceIn(0f, 1f) }.background(c.tile, RoundedCornerShape(20.dp)))
    }
}

/** For the settings: where Mapbox's logo stands. */
@Composable
internal fun BoxScope.LogoSample(engine: NavEngine, place: String) {
    val c = LocalVw.current; val ground = c.surface.copy(alpha = 1f)
    MapGround()
    Row(Modifier.align(Alignment.TopCenter).padding(12.dp).fillMaxWidth().height(88.dp).background(ground, RoundedCornerShape(30.dp)).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(BoldGlyphs.route, null, tint = c.accent, modifier = Modifier.size(46.dp)); Words("350 m", 30.sp, c.text, Modifier.padding(start = 18.dp)) }
    if (place == "top") BrandBottom(engine, Modifier.align(Alignment.TopEnd).padding(top = 108.dp, end = 14.dp))
    Box(Modifier.align(Alignment.CenterEnd).padding(end = 14.dp)) { MapPillarPicture(engine, emptyList(), false, false, place, 63.dp, 150.dp) }
    Box(Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = 100.dp)) { SpeedSample(engine, speedStyle(engine)) }
    Box(Modifier.align(Alignment.BottomEnd).padding(end = 14.dp, bottom = 100.dp)) { TripHudSample(engine, tripStyle(engine.prefs).let { if (it == "off") "seg" else it }) }
    if (place == "bottom") BrandBottom(engine, Modifier.align(Alignment.BottomCenter).padding(bottom = 98.dp))
    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(90.dp).background(ground, RoundedCornerShape(30.dp, 30.dp, 0.dp, 0.dp)).padding(horizontal = 28.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Words("20 min", 23.sp, Good); Words("15:11", 23.sp, c.text); Words("19 km", 23.sp, c.text) }
}
