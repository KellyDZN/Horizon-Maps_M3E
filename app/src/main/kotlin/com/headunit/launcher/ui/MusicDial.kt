package com.headunit.launcher.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springHud as spring
import com.headunit.launcher.ui.tweenHud as tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.MediaNow
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The music while navigating, design 7: the cover in a ring that is the volume. A tap pauses and goes on, a swipe to the side skips,
 * turning along the ring (or swiping up and down on the cover) sets the volume. Held and let go it opens into a capsule with large
 * buttons and a wide volume slider, which folds by itself; held and dragged it moves, to the other side as well.
 */

private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
private const val RING = 43.5f
/** The capsule's size, and the disc's. */
private const val WIDE = 282f; private const val TALL = 122f; private const val DISC = 104f

/** [top] to [end]: the room for it, in pixels of the box it's in, which is [across] wide. [size]: 1 is as large as a round display of standard size. */
@Composable
internal fun MusicDial(prefs: Prefs, top: Float, end: Float, right: Boolean, across: Float, size: Float, modifier: Modifier, hide: () -> Float, onSide: (Boolean) -> Unit) {
    val d = LocalDensity.current
    val high = DISC * size * d.density
    val perch = rememberPerch(prefs.i(PreferenceKeys.MUSIC_Y, 0), Unit, top, end, high)
    // (hardly any room left between the turn card and the displays: smaller, and gone where even that doesn't fit)
    val room = end - top
    val fit = animateFloatAsState((room / high).coerceIn(0.62f, 1f), if (AppLook.anim) spring(0.8f, 200f) else snap(), label = "fit")
    val fits = room > high * 0.6f
    var open by remember { mutableStateOf(false) }
    // (too full for the opened player, or the map menu was opened: it folds)
    val full = room < TALL * size * d.density
    LaunchedEffect(full, KeysSpot.menu) { if (full || KeysSpot.menu) open = false }
    // (the trip card on its way up: it folds and fades)
    val hidden by rememberUpdatedState(hide)
    LaunchedEffect(Unit) { snapshotFlow { hidden() > 0f || HudShow.away }.collect { if (it) open = false } }
    SideEffect { KeysSpot.player = open }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val margin = 14f * d.density
    // (the weather circle keeps clear of where the folded player stands: opened, it lies over the map and moves nothing)
    val goal = perch.goal(); val x0 = if (right) across - margin - high else margin
    SideEffect { val r = Rect(origin.x + x0, origin.y + goal, origin.x + x0 + high, origin.y + goal + high); if (KeysSpot.music != r) KeysSpot.music = r }
    DisposableEffect(Unit) { onDispose { KeysSpot.music = Rect.Zero; KeysSpot.player = false } }
    val rightNow by rememberUpdatedState(right); val sideNow by rememberUpdatedState(onSide); val way by rememberUpdatedState(across - 2 * margin - high)
    perch.Side(right, across - 2 * margin - high)
    Box(modifier.fillMaxSize().onGloballyPositioned { val p = it.positionInRoot(); if (p != origin) origin = p }) {
        AnimatedVisibility(fits, Modifier.layout { m, c ->
            val p = m.measure(Constraints()); val y = perch.now()
            // (opened it's taller: it grows upwards where there's room, so what stands under it stays free)
            val grown = p.height - high; val at = if (y - perch.top >= grown) y - grown else minOf(y, perch.top)
            layout(c.maxWidth, c.maxHeight) { p.place(((if (right) c.maxWidth - margin - p.width else margin) + perch.x.value + (if (perch.held) perch.pulled.x else 0f)).roundToInt(), at.roundToInt()) }
        }, enter = fadeIn(tween(200)), exit = fadeOut(tween(160))) {
            CompositionLocalProvider(LocalDensity provides Density(d.density * size, 1f)) { TextSides { FixedSides {
                Box(Modifier.fades(hide, right).swings(right) { HudShow.music.value }.graphicsLayer { scaleX = fit.value; scaleY = fit.value; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (right) 1f else 0f, 0f) }) {
                    DialDisc(right, open, { if (!it || !full) open = it }, perch) {
                        if (perch.drop(rightNow, way)) sideNow(!rightNow)
                        prefs.put(PreferenceKeys.MUSIC_Y, (perch.place * 1000).toInt())
                    }
                }
            } } }
        }
    }
}

/** The volume as the device has it, followed while the player shows. */
@Composable
internal fun rememberVolume(): MediaVolume {
    val ctx = LocalContext.current
    val vol = remember { MediaVolume(ctx.applicationContext) }
    DisposableEffect(vol) {
        val heard = object : BroadcastReceiver() { override fun onReceive(c: Context?, i: Intent?) { try { vol.refresh() } catch (_: Exception) { } } }
        val on = try { androidx.core.content.ContextCompat.registerReceiver(ctx.applicationContext, heard, IntentFilter("android.media.VOLUME_CHANGED_ACTION"), androidx.core.content.ContextCompat.RECEIVER_EXPORTED); true } catch (_: Exception) { false }
        onDispose { if (on) try { ctx.applicationContext.unregisterReceiver(heard) } catch (_: Exception) { } }
    }
    return vol
}

/** What the finger is doing on the folded player. */
private class DialHand {
    var down by mutableStateOf(false)
    var turning by mutableStateOf(false)
    /** The volume being set, before it's rounded to the device's steps. */
    var want by mutableFloatStateOf(0f)
    /** How far the cover is swiped aside. */
    val swipe = Animatable(0f)
}

@Composable
private fun DialDisc(right: Boolean, open: Boolean, setOpen: (Boolean) -> Unit, perch: Perch?, dropped: () -> Unit) {
    val c = LocalVw.current; val anim = AppLook.anim; val ctx = LocalContext.current; val sample = perch == null
    val scope = rememberCoroutineScope(); val haptic = LocalHapticFeedback.current
    fun buzz(k: HapticFeedbackType) { try { haptic.performHapticFeedback(k) } catch (_: Exception) { } }
    val vol = rememberVolume()
    val hand = remember { DialHand() }
    LaunchedEffect(Unit) { if (!sample && !MediaNow.hasAccess && MediaNow.accessGranted(ctx)) MediaNow.recheck() }

    // folds by itself five seconds after the last touch; a line runs out over the last part of it
    var touched by remember { mutableIntStateOf(0) }
    val line = remember { Animatable(0f) }
    LaunchedEffect(open, touched) { line.snapTo(0f); if (open && !sample) { delay(3_200); line.snapTo(1f); line.animateTo(0f, tween(1_800, easing = LinearEasing)); setOpen(false) } }

    val go = animateFloatAsState(if (open) 1f else 0f, if (!anim) snap() else if (open) spring(0.64f, 190f) else spring(0.8f, 240f), label = "open")
    val shown by remember { derivedStateOf { go.value > 0.02f } }
    val playing = MediaNow.playing || sample
    val paused = animateFloatAsState(if (playing) 0f else 1f, if (anim) spring(0.52f, 320f) else snap(), label = "paused")
    val turn = animateFloatAsState(if (hand.turning) 1f else 0f, if (anim) spring(0.7f, 260f) else snap(), label = "turn")
    val press = animateFloatAsState(if (hand.down && !hand.turning) 1f else 0f, if (anim) spring(0.5f, 500f) else snap(), label = "press")
    val lifted = animateFloatAsState(if (perch?.held == true) 1f else 0f, if (anim) spring(0.6f, 400f) else snap(), label = "lift")
    val rest = animateFloatAsState(if (sample) 0.6f else vol.level, if (anim) spring(1f, 500f) else snap(), label = "level")
    fun level() = if (hand.turning) hand.want else rest.value
    // (the play sign lights up for a moment as it goes on)
    val flash = remember { Animatable(0f) }
    var was by remember { mutableStateOf(playing) }
    LaunchedEffect(playing) { if (playing && !was && anim) { flash.snapTo(1f); flash.animateTo(0f, tween(620)) }; was = playing }

    fun tap() { buzz(HapticFeedbackType.TextHandleMove); touched++; MediaNow.press(ctx, "toggle") }
    // the song and who it's by, beside the cover after a skip
    var said by remember { mutableIntStateOf(0) }
    var tell by remember { mutableStateOf(false) }
    LaunchedEffect(said) { if (said > 0) { tell = true; delay(2_000); tell = false } }
    fun skip(next: Boolean) {
        buzz(HapticFeedbackType.LongPress); touched++
        val song = MediaNow.title; val dir = if (next) -1f else 1f
        MediaNow.press(ctx, if (next) "next" else "prev")
        scope.launch {
            if (anim) hand.swipe.animateTo(dir * 74f, tween(130))
            // (the new cover comes in from the other side once the player has it)
            withTimeoutOrNull(900) { snapshotFlow { MediaNow.title }.first { it != song }; delay(120) }
            if (!anim) { hand.swipe.snapTo(0f); said++; return@launch }
            hand.swipe.snapTo(-dir * 74f); said++
            hand.swipe.animateTo(0f, spring(0.62f, 200f))
        }
    }

    val surface = c.surface.copy(alpha = 1f); val track = lerp(c.tile, c.text, 0.06f).copy(alpha = 1f)
    val edge = presetEdge(c.surface) ?: if (AppLook.amoled && c.surface == Color.Black) AmoledEdge else lerp(surface, c.text, 0.1f)
    val corner = if (right) AbsoluteAlignment.TopRight else AbsoluteAlignment.TopLeft
    // (from the edge it stands at, so nothing slides while it grows)
    fun Modifier.at(x: () -> Float, y: () -> Float) = offset { IntOffset(((if (right) -x() else x()) * density).roundToInt(), (y() * density).roundToInt()) }

    Box(Modifier.graphicsLayer { val s = 1f - 0.06f * press.value * (1f - go.value.coerceIn(0f, 1f)) + 0.05f * lifted.value; scaleX = s; scaleY = s }) {
        // ---- the song's name, out from behind the disc
        if (!sample) Box(Modifier.align(corner).layout { m, _ -> val p = m.measure(Constraints(maxWidth = 250.dp.roundToPx())); layout(0, 0) { p.place(if (right) -p.width - 46.dp.roundToPx() else 46.dp.roundToPx(), 29.dp.roundToPx()) } }) {
            val from = if (right) Alignment.End else Alignment.Start
            AnimatedVisibility(tell && !open && MediaNow.title.isNotEmpty(), enter = fadeIn(tween(120)) + expandHorizontally(if (anim) spring(0.72f, 260f) else snap(), from),
                exit = fadeOut(tween(260)) + shrinkHorizontally(tween(if (anim) 280 else 0), from)) {
                Column(Modifier.height(46.dp).panel(6.dp, if (right) RoundedCornerShape(23.dp, 0.dp, 0.dp, 23.dp) else RoundedCornerShape(0.dp, 23.dp, 23.dp, 0.dp), surface)
                    .padding(start = if (right) 18.dp else 68.dp, end = if (right) 68.dp else 18.dp), verticalArrangement = Arrangement.Center) {
                    Words(MediaNow.title, 15.sp, c.text, Modifier.widthIn(max = 160.dp))
                    if (MediaNow.artist.isNotEmpty()) Words(MediaNow.artist, 12.sp, c.sub, Modifier.widthIn(max = 160.dp), androidx.compose.ui.text.font.FontWeight.Medium)
                }
            }
        }
        // ---- the disc, which is also the capsule
        Box(Modifier.layout { m, _ ->
            val q = go.value; val p = m.measure(Constraints.fixed(mix(DISC, WIDE, q).dp.roundToPx(), mix(DISC, TALL, q).dp.roundToPx())); layout(p.width, p.height) { p.place(0, 0) }
        }.graphicsLayer { shape = RoundedCornerShape(mix(52f, 36f, go.value.coerceIn(0f, 1f)).dp); clip = true; shadowElevation = 10.dp.toPx() }.background(surface)
            .drawBehind { val w = 1.4.dp.toPx(); drawRoundRect(edge, Offset(w / 2, w / 2), Size(this.size.width - w, this.size.height - w), CornerRadius(mix(52f, 36f, go.value.coerceIn(0f, 1f)) * density - w / 2), style = androidx.compose.ui.graphics.drawscope.Stroke(w)) }) {
            Canvas(Modifier.align(corner).size(DISC.dp).graphicsLayer { val q = go.value.coerceIn(0f, 1f); alpha = (1f - 2.6f * q).coerceAtLeast(0f); scaleX = 1f + 0.3f * q; scaleY = scaleX }) {
                if (go.value > 0.45f) return@Canvas
                val t = turn.value; val to = -135f + 270f * level().coerceIn(0f, 1f) * (if (sample) 1f else HudShow.ring.value); val w = 7.5f + 3.5f * t
                if (to + 14f + 3f * t < 135f) dialArc(track, to + 14f + 3f * t, 135f, RING, w)
                lavaRing(c.accent).let { if (it != null) dialArc(it, -135f, maxOf(to, -134.9f), RING, w) else dialArc(c.accent, -135f, maxOf(to, -134.9f), RING, w) }
                if (t > 0.02f) { val a = Math.toRadians(to - 90.0); drawCircle(Color.White, 7.6f * t.coerceIn(0f, 1.1f) * density, center + Offset(cos(a).toFloat(), sin(a).toFloat()) * (RING * density)) }
            }
            if (shown) {
                DialKeys(right, open, playing, ::skip, ::tap, corner)
                DialVolume(vol, sample, track, right, open, corner) { touched++ }
                Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 3.5.dp).size(210.dp, 3.dp).graphicsLayer { scaleX = line.value; alpha = if (line.value > 0f) go.value.coerceIn(0f, 1f) * 0.9f else 0f }.background(c.accent, CircleShape))
            }
            // ---- the cover
            val mid = { mix(52f, 38f, go.value) }
            Box(Modifier.align(corner).at({ mid() - 32f }, { mid() - 32f }).size(64.dp).graphicsLayer {
                val q = go.value.coerceIn(0f, 1f); val s = mix(1f, 55f / 64f, go.value); scaleX = s; scaleY = s
                shape = RoundedCornerShape(mix(32f, mix(19f, 20f, q), maxOf(paused.value, q).coerceIn(0f, 1f)).dp); clip = true
            }.background(track).then(if (open && !sample) Modifier.pointerInput(Unit) { detectTapGestures { buzz(HapticFeedbackType.TextHandleMove); setOpen(false) } } else Modifier), contentAlignment = Alignment.Center) {
                val art = MediaNow.art
                Icon(MusicGlyphs.next, null, tint = c.accent, modifier = Modifier.size(30.dp).graphicsLayer { val s = hand.swipe.value; alpha = (kotlin.math.abs(s) / 40f).coerceIn(0f, 1f); scaleX = if (s > 0f) -1f else 1f })
                Box(Modifier.size(64.dp).graphicsLayer { translationX = hand.swipe.value * density; rotationZ = hand.swipe.value * 0.12f + (if (sample) 0f else HudShow.cover.value) }.background(c.tile), contentAlignment = Alignment.Center) {
                    if (art != null) Image(art, L.t("Music player"), Modifier.size(64.dp), contentScale = ContentScale.Crop) else Icon(MusicGlyphs.note, L.t("Music player"), tint = c.sub, modifier = Modifier.size(32.dp))
                }
                Box(Modifier.size(64.dp).drawBehind { val a = maxOf(paused.value * 0.48f, turn.value * 0.6f, flash.value * 0.35f).coerceIn(0f, 0.7f); if (a > 0.01f) drawRect(Color.Black, alpha = a) })
                Icon(MusicGlyphs.pause, null, tint = Color.White, modifier = Modifier.size(38.dp).graphicsLayer { val p = paused.value * (1f - turn.value.coerceIn(0f, 1f)); alpha = p.coerceIn(0f, 1f); scaleX = 0.4f + 0.6f * p; scaleY = scaleX })
                Icon(MusicGlyphs.play, null, tint = Color.White, modifier = Modifier.size(38.dp).graphicsLayer { val f = flash.value; alpha = (f * 1.6f).coerceIn(0f, 1f); scaleX = 1.35f - 0.55f * f; scaleY = scaleX })
                if (hand.turning || turn.value > 0.02f) DialPercent(turn) { (level() * 100).roundToInt() }
            }
        }
        // ---- the fingers on it, folded: a little beyond the disc too
        if (!open && perch != null) {
            val tapped by rememberUpdatedState(::tap); val skipped by rememberUpdatedState(::skip); val opened by rememberUpdatedState(setOpen); val done by rememberUpdatedState(dropped)
            val name = L.t("Music player")
            Box(Modifier.align(corner).size(DISC.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.requiredSize((DISC + 24f).dp).semantics { contentDescription = name; onClick { tapped(); true } }.pointerInput(perch) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val u = 1.dp.toPx(); val mid = Offset(this.size.width / 2f, this.size.height / 2f)
                        val down = awaitFirstDown(requireUnconsumed = false); down.consume()
                        val ring = (down.position - mid).getDistance() > 35.5f * u
                        var moved = Offset.Zero
                        hand.down = true
                        try {
                            // 0: let go, 1: moving, 2: lost, none: held
                            val what = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                var r = -1
                                while (r < 0) {
                                    val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                    if (ch == null) r = 2
                                    else if (ch.isConsumed) r = 2 // (taken by the system, for a screenshot say: neither a tap nor held)
                                    else { moved += ch.positionChange(); val up = !ch.pressed; ch.consume(); if (up) r = 0 else if (moved.getDistance() > slop) r = 1 }
                                }
                                r
                            }
                            if (what == 0) tapped()
                            else if (what == null) {
                                buzz(HapticFeedbackType.LongPress)
                                var far = Offset.Zero
                                try {
                                    val let = follow(down.id) { by, _ -> far += by; if (perch.held) perch.drag(by) else if (far.getDistance() > slop) { perch.lift(); perch.drag(far) } }
                                    if (let && !perch.held) opened(true)
                                } finally { if (perch.held) done() }
                            } else if (what == 1 && (ring || kotlin.math.abs(moved.y) > kotlin.math.abs(moved.x))) {
                                hand.want = vol.level; hand.turning = true
                                fun put() { vol.set(hand.want) }
                                if (ring) {
                                    var last = atan2(down.position.y + moved.y - mid.y, down.position.x + moved.x - mid.x)
                                    follow(down.id) { _, p ->
                                        val a = atan2(p.y - mid.y, p.x - mid.x); var by = Math.toDegrees((a - last).toDouble()).toFloat()
                                        if (by > 180f) by -= 360f else if (by < -180f) by += 360f
                                        last = a; hand.want = (hand.want + by / 270f).coerceIn(0f, 1f); put()
                                    }
                                } else follow(down.id) { by, _ -> hand.want = (hand.want - by.y / (170f * u)).coerceIn(0f, 1f); put() }
                            } else if (what == 1) {
                                var x = moved.x / u
                                val let = follow(down.id) { by, _ -> x += by.x / u; val at = x.coerceIn(-60f, 60f); scope.launch { hand.swipe.snapTo(at) } }
                                if (let && kotlin.math.abs(x) > 18f) skipped(x < 0f) else scope.launch { hand.swipe.animateTo(0f, spring(0.6f, 400f)) }
                            }
                        } finally { hand.down = false; hand.turning = false }
                    }
                })
            }
        }
    }
}

/** [use] is told each move of the finger [id] and where it is; true: let go, false: taken away. */
private suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.follow(id: androidx.compose.ui.input.pointer.PointerId, use: (Offset, Offset) -> Unit): Boolean {
    while (true) {
        val ch = awaitPointerEvent().changes.firstOrNull { it.id == id } ?: return false
        val by = ch.positionChange(); ch.consume()
        if (!ch.pressed) return true
        use(by, ch.position)
    }
}

/** Its own small scope: only the figure is drawn anew while the volume changes. */
@Composable
private fun DialPercent(turn: State<Float>, value: () -> Int) {
    val v by remember { derivedStateOf { value() } }
    Box(Modifier.graphicsLayer { val t = turn.value.coerceIn(0f, 1.2f); alpha = t.coerceAtMost(1f); scaleX = 0.5f + 0.5f * t; scaleY = scaleX }) { DialText("$v", 27f, Color.White) }
}

/** Back, pause and next, coming in one after another. */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.DialKeys(right: Boolean, open: Boolean, playing: Boolean, skip: (Boolean) -> Unit, tap: () -> Unit, corner: Alignment) {
    val c = LocalVw.current
    val list = remember(right) { if (right) listOf(27f to 54f, 85f to 68f, 157f to 54f) else listOf(71f to 54f, 129f to 68f, 201f to 54f) }
    for ((i, k) in list.withIndex()) {
        val order = if (right) 2 - i else i
        val on = pop(open, 60 + 55 * order)
        val (x, w) = k
        Box(Modifier.align(corner).offset { IntOffset(((if (right) -(WIDE - x - w) else x) * density).roundToInt(), (9f * density).roundToInt()) }
            .graphicsLayer { val s = on.value; alpha = (s * 1.4f).coerceIn(0f, 1f); scaleX = 0.4f + 0.6f * s; scaleY = scaleX; translationX = (1f - s) * (if (right) 18f else -18f) * density }) {
            when (i) {
                0 -> MusicKey(MusicGlyphs.back, L.t("Previous"), c.tile, c.text, 54.dp, 54.dp, RoundedCornerShape(27.dp, 13.dp, 13.dp, 27.dp), 28.dp, kick = -1) { skip(false) }
                1 -> MusicKey(if (playing) MusicGlyphs.pause else MusicGlyphs.play, L.t(if (playing) "Pause" else "Play"), c.accent, c.onAccent, 68.dp, 54.dp, RoundedCornerShape(18.dp), 33.dp) { tap() }
                else -> MusicKey(MusicGlyphs.next, L.t("Next"), c.tile, c.text, 54.dp, 54.dp, RoundedCornerShape(13.dp, 27.dp, 27.dp, 13.dp), 28.dp, kick = 1) { skip(true) }
            }
        }
    }
}

/** 0 to 1, a moment after [open]. */
@Composable
private fun pop(open: Boolean, after: Int): State<Float> {
    val a = remember { Animatable(if (AppLook.anim) 0f else 1f) }
    LaunchedEffect(open) { if (!AppLook.anim) a.snapTo(1f) else if (open) { delay(after.toLong()); a.animateTo(1f, spring(0.55f, 330f)) } else a.animateTo(0f, tween(150)) }
    return a.asState()
}

/** The capsule's volume slider is this tall. */
private const val HIGH = 42f

@Composable
private fun androidx.compose.foundation.layout.BoxScope.DialVolume(vol: MediaVolume, sample: Boolean, track: Color, right: Boolean, open: Boolean, corner: Alignment, onTouch: () -> Unit) {
    val on = pop(open, 130)
    VolumeStrip(vol, track, Modifier.align(corner).offset { IntOffset(((if (right) -9f else 9f) * density).roundToInt(), (70f * density).roundToInt()) }.size(264.dp, HIGH.dp)
        .graphicsLayer { val s = on.value; alpha = (s * 1.5f).coerceIn(0f, 1f); scaleX = 0.5f + 0.5f * s; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(if (right) 1f else 0f, 0.5f) }, sample, onTouch)
}

/** The volume as one wide bar: the filled part starts as a circle round the speaker. */
@Composable
internal fun VolumeStrip(vol: MediaVolume, track: Color, modifier: Modifier, sample: Boolean = false, onTouch: () -> Unit) {
    val c = LocalVw.current
    val level = animateFloatAsState(if (sample) 0.6f else vol.level, if (AppLook.anim) spring(0.9f, 900f) else snap(), label = "slider")
    val room = remember { intArrayOf(1, 0) }
    val set by rememberUpdatedState<(Float) -> Unit>({ f -> onTouch(); val (w, h) = room; vol.set((f * w - h / 2f) / (w - h).coerceAtLeast(1)) })
    Box(modifier.onSizeChanged { room[0] = it.width; room[1] = it.height }.then(if (sample) Modifier else Modifier.slide(false) { set }), contentAlignment = AbsoluteAlignment.CenterLeft) {
        Canvas(Modifier.fillMaxSize()) {
            val r = CornerRadius(size.height / 2); val fill = size.height + (size.width - size.height) * level.value.coerceIn(0f, 1f)
            drawRoundRect(track, cornerRadius = r); drawRoundRect(lavaBar(c.accent), size = Size(fill, size.height), cornerRadius = r)
        }
        Box(Modifier.fillMaxHeight().aspectRatio(1f), contentAlignment = Alignment.Center) { Icon(if (!sample && vol.level <= 0f) MenuGlyphs.mute else MenuGlyphs.sound, L.t("Volume"), tint = c.onAccent, modifier = Modifier.size(23.dp)) }
        val full = vol.level > 0.88f && !sample
        Box(Modifier.align(AbsoluteAlignment.CenterRight).padding(end = 16.dp)) { DialText("${((if (sample) 0.6f else vol.level) * 100).roundToInt()}", 15f, if (full) c.onAccent else if (c.surface.alpha > 0f && track.alpha < 1f) Color.White else c.text) }
    }
}

/** Out of the way as [far] (0 to 1) goes past half: smaller, a little up and to its side of the screen, and then out of reach of a finger. */
internal fun Modifier.fades(far: () -> Float, right: Boolean): Modifier = graphicsLayer {
    val f = far(); if (f <= 0f) return@graphicsLayer
    val g = smooth(1f - f * 2f)
    alpha = g; scaleX = 0.82f + 0.18f * g; scaleY = scaleX
    translationY = -14.dp.toPx() * (1f - g); translationX = if (g <= 0f) 9_999f else (if (right) 10f else -10f) * density * (1f - g)
}

/** Folded and opened, for the settings. */
@Composable
internal fun MusicDialSample() {
    val d = LocalDensity.current
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        DialDisc(false, false, {}, null) {}
        CompositionLocalProvider(LocalDensity provides Density(d.density * 0.5f, 1f)) { DialDisc(false, true, {}, null) {} }
    }
}
