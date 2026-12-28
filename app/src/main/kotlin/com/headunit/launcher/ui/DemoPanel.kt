package com.headunit.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The demo drive's card, along the bottom in the trip card's place: the route to drag along, skipping, winding, pause and the speed.
 * The small button at the top opens what the skip buttons go to and weather to try out.
 */

private val RoundInk = Color(0xFF6FB1FF)
private val CamInk = Color(0xFFFF5A5A)
private val WetInk = Color(0xFF5BB8FF)
private val GoalInk = Color(0xFF4FD18B)

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DemoPanel(engine: NavEngine, afloat: Boolean = false) {
    val c = LocalVw.current
    var more by remember { mutableStateOf(false) }
    val tile = lerp(c.tile, c.text, 0.06f).copy(alpha = 1f)
    Column(Modifier.fillMaxWidth().then(if (afloat) Modifier.panel(12.dp, RoundedCornerShape(30.dp), c.surface.copy(alpha = 1f)) else Modifier.bottomCard(12.dp, c.surface.copy(alpha = 1f)))
        .pointerInput(Unit) { awaitEachGesture { awaitFirstDown(); waitForUpOrCancellation() } }.then(if (afloat) Modifier else Modifier.navigationBarsPadding()).padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.background(c.accent, RoundedCornerShape(9.dp)).padding(horizontal = 9.dp, vertical = 3.dp)) { DialText("DEMO", 12f, accentInk(c)) }
            engine.eta?.let { e ->
                Words(Geo.fmtDur(e.secs), 15.sp, c.text, Modifier.padding(start = 10.dp)); Words(" · " + e.arrive + " · " + Geo.fmtDist(e.dist, engine.imperial), 15.sp, c.sub, Modifier.weight(1f), FontWeight.Bold)
            } ?: Box(Modifier.weight(1f))
            MorphBox(if (more) c.accent else tile, 18.dp, Modifier.size(38.dp), { more = !more }) { Icon(Icons.Rounded.Tune, L.t("More"), tint = if (more) accentInk(c) else c.text, modifier = Modifier.size(21.dp)) }
            MorphBox(Bad, 19.dp, Modifier.padding(start = 6.dp).size(38.dp), { engine.stopSim() }) { Icon(Icons.Rounded.Close, L.t("End demo"), tint = Color.White, modifier = Modifier.size(22.dp)) }
        }
        DemoRoute(engine, tile, Modifier.padding(top = 10.dp, bottom = 10.dp, start = 3.dp, end = 3.dp))
        Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            MorphBox(tile, 28.dp, Modifier.weight(1f).fillMaxHeight(), { engine.demoSkip(true) }, onLong = { more = true }, endCorner = 12.dp) { Icon(Icons.Rounded.SkipPrevious, L.t("Previous"), tint = c.text, modifier = Modifier.size(28.dp)) }
            WindKey(engine, -1, tile)
            MorphBox(c.accent, 20.dp, Modifier.weight(1.55f).fillMaxHeight(), { engine.demoPaused = !engine.demoPaused }) {
                Icon(if (engine.demoPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause, L.t(if (engine.demoPaused) "Play" else "Pause"), tint = accentInk(c), modifier = Modifier.size(33.dp)) }
            WindKey(engine, 1, tile)
            MorphBox(tile, 12.dp, Modifier.weight(1f).fillMaxHeight(), { engine.demoSkip(false) }, onLong = { more = true }, endCorner = 28.dp) { Icon(Icons.Rounded.SkipNext, L.t("Next"), tint = c.text, modifier = Modifier.size(28.dp)) }
        }
        AnimatedVisibility(more) {
            Column {
                Words(L.t("Skip to"), 12.5.sp, c.sub, Modifier.padding(start = 4.dp, top = 13.dp, bottom = 7.dp), FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    for ((k, t, i) in listOf(Triple("", L.t("Next turn"), Icons.Rounded.NearMe), Triple("round", L.t("Roundabout"), Icons.Rounded.Loop), Triple("exit", L.t("Exit"), Icons.Rounded.ExitToApp),
                        Triple("lanes", L.t("Lanes"), Icons.Rounded.ViewWeek), Triple("cam", L.t("Speed camera"), Icons.Rounded.PhotoCamera), Triple("wx", L.t("Weather"), Icons.Rounded.WaterDrop)))
                        Chip(t, i, engine.demoGoal == k, tile) { engine.demoGoal = k }
                }
                Words(L.t("Try out weather"), 12.5.sp, c.sub, Modifier.padding(start = 4.dp, top = 13.dp, bottom = 7.dp), FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    for ((k, t, i) in listOf(Triple("", L.t("Real one"), Icons.Rounded.Check), Triple("rain", L.t("Rain"), Icons.Rounded.WaterDrop), Triple("ice", L.t("Ice"), Icons.Rounded.AcUnit),
                        Triple("snow", L.t("Snow"), Icons.Rounded.AcUnit), Triple("thunder", L.t("Thunderstorm"), Icons.Rounded.Bolt)))
                        Chip(t, i, engine.demoWx == k, tile) { engine.tryDemoWx(k) }
                }
            }
        }
        SpeedRow(engine)
    }
}

@Composable
private fun Chip(text: String, icon: ImageVector, on: Boolean, tile: Color, pick: () -> Unit) {
    val c = LocalVw.current
    val back by animateColorAsState(if (on) c.accent else tile, tween(if (AppLook.anim) 180 else 0), label = "chip"); val ink = if (on) accentInk(c) else lerp(c.sub, c.text, 0.7f)
    Row(Modifier.height(38.dp).clip(CircleShape).background(back).clickable(onClick = pick).padding(start = 10.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = ink, modifier = Modifier.size(19.dp)); Words(text, 13.5.sp, ink, Modifier.padding(start = 6.dp), FontWeight.Bold)
    }
}

/** Tapped: 200 m on or back. Held: it winds, faster the longer it's held. */
@Composable
private fun RowScope.WindKey(engine: NavEngine, dir: Int, tile: Color) {
    val c = LocalVw.current; val scope = rememberCoroutineScope(); val haptic = LocalHapticFeedback.current
    var down by remember { mutableStateOf(false) }
    val back by animateColorAsState(if (down) c.accent else tile, tween(if (AppLook.anim) 140 else 0), label = "wind")
    val name = L.t(if (dir > 0) "Forward" else "Back")
    Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(12.dp)).background(back).semantics { contentDescription = name; onClick { engine.demoJump(engine.demoAt + dir * 200.0); true } }.pointerInput(dir) {
        awaitEachGesture {
            awaitFirstDown().consume(); down = true
            var wound = false
            val job = scope.launch {
                delay(380); wound = true
                try { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } catch (_: Exception) { }
                var step = 60.0
                while (true) { engine.demoJump(engine.demoAt + dir * step); step = (step * 1.08).coerceAtMost(900.0); delay(150) }
            }
            try { val up = waitForUpOrCancellation(); if (up != null && !wound) { up.consume(); engine.demoJump(engine.demoAt + dir * 200.0) } } finally { job.cancel(); down = false }
        }
    }, contentAlignment = Alignment.Center) { Icon(if (dir > 0) Icons.Rounded.FastForward else Icons.Rounded.FastRewind, null, tint = if (down) accentInk(c) else c.text, modifier = Modifier.size(28.dp)) }
}

private fun markIcon(k: String) = when (k) { "round" -> Icons.Rounded.Loop; "exit" -> Icons.Rounded.ExitToApp; "cam" -> Icons.Rounded.PhotoCamera; "wx" -> Icons.Rounded.WaterDrop; "lanes" -> Icons.Rounded.ViewWeek; else -> Icons.Rounded.TurnRight }

/** The whole route: where you are on it, to drag, and what's worth going to. */
@Composable
private fun DemoRoute(engine: NavEngine, tile: Color, modifier: Modifier) {
    val c = LocalVw.current; val r = engine.route ?: return
    // (dragged: only the handle moves until it's let go)
    var drag by remember { mutableFloatStateOf(-1f) }
    val near by remember(r) { derivedStateOf { (engine.demoAt / 2_000.0).toInt() } }
    val goal = engine.demoGoal
    val marks = remember(r, near, goal, engine.demoWxNo) {
        // (no more than fit beside each other, what's rarer first)
        val out = ArrayList<NavEngine.DemoMark>()
        for (m in engine.demoMarks().filter { it.kind != "lanes" || goal == "lanes" }.sortedBy { m -> if (m.kind == goal) 0 else listOf("wx", "round", "cam", "exit", "turn", "lanes").indexOf(m.kind) + 1 }) {
            val f = m.off / r.len
            if (f in 0.03..0.93 && out.none { Math.abs(it.off - m.off) / r.len < 0.075 }) out += m
        }
        out
    }
    BoxWithConstraints(modifier.fillMaxWidth().height(34.dp).pointerInput(r) {
        awaitEachGesture {
            val d = awaitFirstDown(); d.consume(); drag = (d.position.x / size.width).coerceIn(0f, 1f)
            var done = false
            while (!done) {
                val ch = awaitPointerEvent().changes.firstOrNull { it.id == d.id } ?: break
                if (!ch.pressed) done = true else drag = (ch.position.x / size.width).coerceIn(0f, 1f)
                ch.consume()
            }
            if (done) engine.demoJump(drag * r.len)
            drag = -1f
        }
    }) {
        val w = maxWidth
        Box(Modifier.fillMaxWidth().height(34.dp).drawBehind {
            val h = 10.dp.toPx(); val y = (size.height - h) / 2; val f = if (drag >= 0f) drag else (engine.demoAt / r.len).toFloat().coerceIn(0f, 1f)
            drawRoundRect(tile, Offset(0f, y), Size(size.width, h), CornerRadius(h / 2)); drawRoundRect(c.accent, Offset(0f, y), Size(size.width * f, h), CornerRadius(h / 2))
        })
        val ground = c.surface.copy(alpha = 1f)
        @Composable fun sign(f: Float, icon: ImageVector, ink: Color) = Box(Modifier.offset(x = w * f - 13.dp, y = 4.dp).size(26.dp).background(ground, CircleShape).padding(2.dp).background(ink, CircleShape), contentAlignment = Alignment.Center) { Icon(icon, null, tint = Color(0xFF0D0D10), modifier = Modifier.size(15.dp)) }
        for (m in marks) sign((m.off / r.len).toFloat(), markIcon(m.kind), when (m.kind) { "round", "exit" -> RoundInk; "cam" -> CamInk; "wx" -> WetInk; else -> c.accent })
        sign(0.968f, Icons.Rounded.Flag, GoalInk)
        // the handle
        Box(Modifier.graphicsLayer { translationX = (if (drag >= 0f) drag else (engine.demoAt / r.len).toFloat().coerceIn(0f, 1f)) * w.toPx() - 6.dp.toPx() }.size(12.dp, 34.dp).background(ground, CircleShape).padding(3.dp).background(c.text, CircleShape))
        if (drag >= 0f) Box(Modifier.offset(x = (w * drag - 36.dp).coerceIn(0.dp, w - 72.dp), y = (-28).dp).width(72.dp).background(c.accent, CircleShape).padding(vertical = 3.dp), contentAlignment = Alignment.Center) { DialText(Geo.fmtDist(drag * r.len, engine.imperial), 13f, accentInk(c)) }
    }
}

/** The speed: the slider sets one's own; the sign at its end goes back to keeping to the limit. */
@Composable
private fun SpeedRow(engine: NavEngine) {
    val c = LocalVw.current; val k = if (engine.imperial) 2.23694 else 3.6; val most = if (engine.imperial) 155f else 250f
    val src = remember { MutableInteractionSource() }
    val v = (engine.demoSpeed * k).toFloat()
    Row(Modifier.fillMaxWidth().padding(top = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(62.dp)) { DialText("${v.roundToInt()}", 27f, c.text); DialText(if (engine.imperial) "mph" else "km/h", 12f, c.sub, weight = FontWeight.Bold) }
        Box(Modifier.weight(1f).padding(end = 10.dp)) { ThickSlider(v.coerceIn(0f, most), 0f..most, 0, src, { x -> engine.demoFollow = false; engine.demoSpeed = x / k }) { } }
        val follow = engine.demoFollow
        val lim = engine.speedLimit?.let { (Math.round(it * k / 5.0) * 5).toInt() }
        Box(Modifier.size(52.dp).then(if (follow) Modifier.border(3.dp, c.accent, CircleShape) else Modifier).clip(CircleShape).clickable {
            engine.demoFollow = !follow; engine.toast(L.t(if (follow) "Your own speed" else "Keeps to the speed limit"), 1500) }, contentAlignment = Alignment.Center) {
            if (lim != null) LimitSignFace(lim, engine.limitSignStyle, 38.dp) else Box(Modifier.size(38.dp).background(lerp(c.tile, c.text, 0.06f), CircleShape), contentAlignment = Alignment.Center) { DialText("–", 17f, c.sub) }
        }
    }
}
