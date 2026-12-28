package com.headunit.launcher.ui

import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.togetherWith
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.AnimatedContent
import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import com.headunit.launcher.Prefs
import com.headunit.launcher.PreferenceKeys
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.material3.Text
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.headunit.launcher.L
import com.headunit.launcher.MediaNow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/*
 * Settings > HUD > Music player: a cover button with the song's progress round it, under the turn card. Tapping it opens back,
 * pause, next and volume; it stays open until the cover is tapped again. Design "7", with the volume as its ring, is in MusicDial.kt. Designs "1", "2", "4", "5", "5b" (5 with the volume beside the cover) and "6".
 */

/** The media volume of the device, as a share of its loudest. */
internal class MediaVolume(ctx: Context) {
    private val am = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    var level by mutableStateOf(read())
        private set
    private fun read(): Float = am.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
    fun refresh() { level = read() }
    fun set(f: Float) {
        val v = (f.coerceIn(0f, 1f) * max).roundToInt()
        if (v == (level * max).roundToInt()) return
        // (some devices refuse in Do Not Disturb)
        try { am.setStreamVolume(AudioManager.STREAM_MUSIC, v, 0) } catch (e: Exception) { }
        level = v.toFloat() / max
    }
    fun step(by: Int) = set(level + by.toFloat() / max)
}

/** Tap or drag anywhere on a slider. */
internal fun Modifier.slide(vertical: Boolean, onValue: () -> (Float) -> Unit): Modifier = pointerInput(vertical) {
    awaitEachGesture {
        fun send(p: Offset) = onValue()(if (vertical) 1f - p.y / size.height else p.x / size.width)
        val down = awaitFirstDown()
        down.consume(); send(down.position)
        while (true) {
            val ch = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
            if (!ch.pressed) break
            ch.consume(); send(ch.position)
        }
    }
}

/** The thick Material 3 slider: filled part, a handle line, the rest of the track. */
@Composable
private fun VolumeSlider(vol: MediaVolume, vertical: Boolean, track: Color, modifier: Modifier, onTouch: () -> Unit) {
    val c = LocalVw.current
    val set by rememberUpdatedState<(Float) -> Unit>({ onTouch(); vol.set(it) })
    Box(modifier.slide(vertical) { set }, contentAlignment = Alignment.BottomCenter) {
        Canvas(Modifier.matchParentSize()) {
            val gap = 4.dp.toPx()
            val line = 5.dp.toPx()
            val thick = if (vertical) size.width else size.height
            val len = if (vertical) size.height else size.width
            val bar = thick * 0.78f
            val inset = (thick - bar) / 2
            val at = (len * vol.level).coerceIn(line / 2, len - line / 2)
            val r = CornerRadius(bar / 2)
            val fill = (at - line / 2 - gap).coerceAtLeast(0f)
            val rest = (len - at - line / 2 - gap).coerceAtLeast(0f)
            if (vertical) {
                if (fill > 0f) drawRoundRect(c.accent, Offset(inset, len - fill), Size(bar, fill), r)
                if (rest > 0f) drawRoundRect(track, Offset(inset, 0f), Size(bar, rest), r)
                drawRoundRect(c.text, Offset(0f, len - at - line / 2), Size(thick, line), CornerRadius(line / 2))
            } else {
                if (fill > 0f) drawRoundRect(c.accent, Offset(0f, inset), Size(fill, bar), r)
                if (rest > 0f) drawRoundRect(track, Offset(len - rest, inset), Size(rest, bar), r)
                drawRoundRect(c.text, Offset(at - line / 2, 0f), Size(line, thick), CornerRadius(line / 2))
            }
        }
        if (vertical) Icon(Icons.Rounded.VolumeUp, L.t("Volume"), tint = if (vol.level > 0.2f) c.onAccent else c.text, modifier = Modifier.padding(bottom = 10.dp).size(22.dp))
    }
}

/** Designs 5 and 5B: one wide, thick slider with the speaker inside its filled part and the level in figures beside it. */
@Composable
private fun VolumeBar(vol: MediaVolume, width: Dp, onTouch: () -> Unit) {
    val c = LocalVw.current
    val surface = c.surface.copy(alpha = 1f)
    val deep = lerp(surface, Color.Black, if (c.dark) 0.38f else 0.07f)
    var w by remember { mutableStateOf(1) }
    var h by remember { mutableStateOf(1) }
    val set by rememberUpdatedState<(Float) -> Unit>({ f ->
        onTouch()
        // the fill starts as a circle round the speaker, so the first and last half circle are 0 and 100
        vol.set((f * w - h / 2f) / (w - h).coerceAtLeast(1))
    })
    Row(Modifier.width(width).height(68.dp).panel(10.dp, RoundedCornerShape(34.dp), surface).padding(start = 9.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(50.dp).onSizeChanged { w = it.width; h = it.height }.slide(false) { set }, contentAlignment = Alignment.CenterStart) {
            Canvas(Modifier.matchParentSize()) {
                val r = CornerRadius(size.height / 2)
                drawRoundRect(deep, cornerRadius = r)
                val fill = size.height + (size.width - size.height) * vol.level
                drawRoundRect(c.accent, size = Size(fill, size.height), cornerRadius = r)
                // the handle, just inside the end of the fill
                if (fill > size.height * 1.5f) drawRoundRect(c.onAccent, Offset(fill - 14.dp.toPx(), size.height * 0.26f), Size(5.dp.toPx(), size.height * 0.48f), CornerRadius(2.5f.dp.toPx()))
            }
            val icon = if (vol.level <= 0f) Icons.Rounded.VolumeOff else if (vol.level < 0.5f) Icons.Rounded.VolumeDown else Icons.Rounded.VolumeUp
            Box(Modifier.size(50.dp), contentAlignment = Alignment.Center) { Icon(icon, L.t("Volume"), tint = c.onAccent, modifier = Modifier.size(28.dp)) }
        }
        Text("${(vol.level * 100).roundToInt()}%", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false,
            textAlign = TextAlign.Center, modifier = Modifier.width(58.dp))
    }
}

/**
 * A player button: it squeezes when pressed (round ones turn squarer), its picture pops over to the next one (play and pause),
 * and [kick] nudges the picture the way it skips.
 */
@Composable
internal fun MusicKey(icon: ImageVector, desc: String, fill: Color, tint: Color, width: Dp, height: Dp, shape: Shape, iconSize: Dp, kick: Int = 0, onClick: () -> Unit) {
    val anim = com.headunit.launcher.AppLook.anim
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val squeeze by animateFloatAsState(if (pressed && anim) 1f else 0f, spring(0.4f, 600f), label = "key")
    val nudge = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val round = if (shape == CircleShape && squeeze > 0.02f) RoundedCornerShape((50 - 24 * squeeze).toInt().coerceIn(20, 50)) else shape
    Box(Modifier.size(width, height).graphicsLayer { val s = 1f - 0.14f * squeeze; scaleX = s; scaleY = s }.clip(round).background(fill)
        .clickable(interactionSource = src, indication = null) {
            try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}
            if (kick != 0 && anim) scope.launch { nudge.animateTo(kick.toFloat(), tween(80)); nudge.animateTo(0f, spring(0.35f, 500f)) }
            onClick()
        }, contentAlignment = Alignment.Center) {
        AnimatedContent(icon, label = "keyIcon", transitionSpec = {
            if (!anim) EnterTransition.None togetherWith ExitTransition.None
            else (scaleIn(spring(0.45f, 500f), initialScale = 0.4f) + fadeIn(tween(100))) togetherWith (scaleOut(tween(100), targetScale = 0.4f) + fadeOut(tween(100)))
        }) { shown -> Icon(shown, desc, tint = tint, modifier = Modifier.size(iconSize).graphicsLayer { translationX = 7.dp.toPx() * nudge.value }) }
    }
}

/** The cover with the progress round it, in the shape of the chosen design. */
@Composable
private fun Cover(design: String, surface: Color, track: Color, handle: Modifier, onClick: () -> Unit) {
    val c = LocalVw.current
    // the ring moves once a second; only the drawing below reads it
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(MediaNow.playing) { while (MediaNow.playing) { delay(1000); tick++ } }
    val square = design == "2"
    val shape = if (square) RoundedCornerShape(24.dp) else CircleShape
    val outer = if (design == "6") c.accent else surface
    Box(Modifier.size(76.dp).panel(8.dp, shape, outer).then(handle).pressClick(onClick), contentAlignment = Alignment.Center) {
        if (design == "6") Box(Modifier.size(67.dp).clip(CircleShape).background(c.onAccent))
        val ringBack = if (design == "6") lerp(c.onAccent, c.accent, 0.3f) else track
        Canvas(Modifier.size(76.dp)) {
            @Suppress("UNUSED_VARIABLE") val t = tick
            val done = MediaNow.progress()
            val w = (if (design == "4" || design == "6") 4.5f else 6f).dp.toPx()
            val inset = 6.dp.toPx()
            val st = Stroke(w, cap = StrokeCap.Round)
            if (square) {
                val half = size.width / 2 - inset
                val corner = CornerRadius(18.dp.toPx())
                val path = Path().apply { addRoundRect(RoundRect(Rect(center.x - half, center.y - half, center.x + half, center.y + half), corner)) }
                drawPath(path, ringBack, style = Stroke(w))
                if (done > 0f) {
                    val m = PathMeasure(); m.setPath(path, false)
                    val part = Path(); m.getSegment(0f, m.length * done, part, true)
                    drawPath(part, c.accent, style = st)
                }
            } else {
                val arc = design == "5" || design == "5b"
                val start = if (arc) 135f else -90f
                val span = if (arc) 270f else 360f
                val tl = Offset(inset, inset); val sz = Size(size.width - 2 * inset, size.height - 2 * inset)
                drawArc(ringBack, start, span, false, tl, sz, style = st)
                if (done > 0f) drawArc(c.accent, start, span * done, false, tl, sz, style = st)
                if (arc) drawCircle(c.accent, 4.5.dp.toPx(), Offset(center.x, size.height - inset - 0.5f * w))
            }
        }
        val art = MediaNow.art
        val inner = if (design == "5" || design == "5b") 43.dp else if (design == "4") 52.dp else 48.dp
        Box(Modifier.size(inner).clip(if (square) RoundedCornerShape(13.dp) else CircleShape).background(c.tile), contentAlignment = Alignment.Center) {
            if (art != null) Image(art, L.t("Music player"), Modifier.size(inner), contentScale = ContentScale.Crop)
            else Icon(Icons.Rounded.MusicNote, L.t("Music player"), tint = c.sub, modifier = Modifier.size(26.dp))
        }
    }
}

/**
 * [height] is the room there is under the turn card: on a short screen the whole player is drawn smaller. [stop] is how far
 * down the folded cover may go, clear of the speed and trip read-outs.
 */
@Composable
internal fun MusicHud(prefs: Prefs, design: String, height: Dp, stop: Dp, right: Boolean = false, across: Float = 0f, modifier: Modifier = Modifier) {
    val needed = when (design) { "4" -> 335.dp; "5b" -> 325.dp; else -> 400.dp }
    val k = (height / needed).coerceIn(0.7f, 1f)
    val d = LocalDensity.current
    // the cover can be held and slid up or down: 0 (just under the turn card) to 1 (just above [stop]). In the lower half
    // the player opens upwards, in the upper half downwards
    var place by remember { mutableStateOf(prefs.i(PreferenceKeys.MUSIC_Y, 0).coerceIn(0, 1000) / 1000f) }
    var up by remember { mutableStateOf(place > 0.5f) }
    var free by remember { mutableStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    // (the weather circle keeps clear of it)
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { KeysSpot.music = androidx.compose.ui.geometry.Rect.Zero } }
    // (held it also goes across to the other side of the screen: how far it's from its place, in pixels)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val side = remember { androidx.compose.animation.core.Animatable(0f) }
    val way = (across - with(d) { 76.dp.toPx() } * k).coerceAtLeast(1f)
    val atRight by androidx.compose.runtime.rememberUpdatedState(right); val wayNow by androidx.compose.runtime.rememberUpdatedState(way)
    var pulled by remember { mutableStateOf(0f) }
    val handle = Modifier.holdToDrag(onStart = { pulled = 0f; try { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } catch (_: Exception) {} },
        onEnd = { up = place > 0.5f; prefs.put(PreferenceKeys.MUSIC_Y, (place * 1000).toInt())
            val over = kotlin.math.abs(pulled) > wayNow * 0.4f && (pulled < 0f) == atRight
            if (over) prefs.put(PreferenceKeys.MUSIC_SIDE, if (atRight) "left" else "right")
            // (from where the finger left it into its place on the new side)
            val from = if (over) pulled + (if (atRight) wayNow else -wayNow) else pulled
            pulled = 0f
            scope.launch { if (com.headunit.launcher.AppLook.anim) { side.snapTo(from); side.animateTo(0f, spring(0.8f, 420f)) } else side.snapTo(0f) }
        }) { by ->
        if (free > 0f) place = (place + by.y / free).coerceIn(0f, 1f)
        pulled += by.x
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides Density(d.density * k, d.fontScale)) {
        TextSides { FixedSides {
            val room = with(LocalDensity.current) { (height.value * d.density).toInt() }
            val stopPx = stop.value * d.density
            Box(modifier.height((height.value / k).dp).graphicsLayer { translationX = pulled + side.value }) {
                // (the place is only read while laying out, so sliding rebuilds nothing)
                Box(Modifier.layout { measurable, constraints ->
                    val p = measurable.measure(constraints.copy(minHeight = 0))
                    val cover = 76.dp.toPx()
                    free = (stopPx - cover).coerceAtLeast(0f)
                    val coverTop = place * free
                    // the cover stays where it is; only when the open player wouldn't fit does it make room
                    val y = if (up) coverTop + cover - p.height else minOf(coverTop, (room - p.height).toFloat())
                    layout(p.width, p.height) { p.place(0, y.coerceAtLeast(0f).toInt()) }
                }.onGloballyPositioned { val r = it.boundsInRoot(); if (r != KeysSpot.music) KeysSpot.music = r }) { Player(prefs, design, up, handle, right = right) }
            }
        } }
    }
}

@Composable
private fun Player(prefs: Prefs, design: String, up: Boolean, handle: Modifier, sample: Boolean = false, right: Boolean = false) {
    val modifier: Modifier = Modifier
    val c = LocalVw.current
    val ctx = LocalContext.current
    val vol = remember { MediaVolume(ctx) }
    val surface = c.surface.copy(alpha = 1f)
    val deep = lerp(surface, Color.Black, if (c.dark) 0.38f else 0.07f)
    // (kept: it stays open over turn lists, restarts and pauses until you close it)
    var open by remember { mutableStateOf(sample || prefs.b(PreferenceKeys.MUSIC_OPEN, false)) }
    var volOpen by remember { mutableStateOf(false) }
    var touched by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) { if (!sample && !MediaNow.hasAccess && MediaNow.accessGranted(ctx)) MediaNow.recheck() }
    // (only the volume bar of designs 5 and 5B folds away, once it's left alone)
    LaunchedEffect(volOpen, touched) { if (volOpen) { delay(4_000); volOpen = false } }
    // (the volume keys on the device move the slider too)
    LaunchedEffect(open) { while (open && !sample) { vol.refresh(); delay(700) } }

    fun press(what: String) { touched++; MediaNow.press(ctx, what) }
    val playIcon = if (MediaNow.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
    val playDesc = L.t(if (MediaNow.playing) "Pause" else "Play")
    val prev = L.t("Previous"); val next = L.t("Next")
    val cover: @Composable () -> Unit = { Cover(design, surface, c.tile, handle) { open = !open; prefs.put(PreferenceKeys.MUSIC_OPEN, open); volOpen = false; touched++ } }
    val anim = com.headunit.launcher.AppLook.anim
    val from = androidx.compose.ui.graphics.TransformOrigin(0.5f, if (up) 1f else 0f)
    val edge = if (up) Alignment.Top else Alignment.Bottom
    val opening = if (!anim) EnterTransition.None else fadeIn(tween(160)) + expandVertically(spring(0.7f, 380f), expandFrom = edge) + scaleIn(spring(0.65f, 400f), initialScale = 0.8f, transformOrigin = from)
    val closing = if (!anim) ExitTransition.None else fadeOut(tween(280)) + shrinkVertically(tween(340), shrinkTowards = edge) + scaleOut(tween(320), targetScale = 0.85f, transformOrigin = from)
    // (the gap between the cover and what opens from it, on whichever side that is)
    fun gap(dp: Dp) = if (up) Modifier.padding(bottom = dp) else Modifier.padding(top = dp)

    when (design) {
        "1" -> Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            val more: @Composable () -> Unit = {
                androidx.compose.animation.AnimatedVisibility(open, enter = opening, exit = closing) {
                Column(gap(6.dp).width(70.dp).panel(8.dp, RoundedCornerShape(35.dp), surface).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MusicKey(Icons.Rounded.SkipPrevious, prev, c.tile, c.text, 52.dp, 52.dp, CircleShape, 30.dp, kick = -1) { press("prev") }
                    MusicKey(playIcon, playDesc, c.accent, c.onAccent, 58.dp, 65.dp, RoundedCornerShape(20.dp), 36.dp) { press("toggle") }
                    MusicKey(Icons.Rounded.SkipNext, next, c.tile, c.text, 52.dp, 52.dp, CircleShape, 30.dp, kick = 1) { press("next") }
                    VolumeSlider(vol, true, deep, Modifier.padding(top = 4.dp).size(46.dp, 112.dp)) { touched++ }
                }
            }
            }
            if (up) { more(); cover() } else { cover(); more() }
        }
        "2" -> Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            val more: @Composable () -> Unit = {
                androidx.compose.animation.AnimatedVisibility(open, enter = opening, exit = closing) {
                Column(gap(7.dp).width(76.dp).panel(8.dp, RoundedCornerShape(24.dp), surface).padding(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val w = 64.dp
                    MusicKey(Icons.Rounded.SkipPrevious, prev, c.tile, c.text, w, 56.dp, RoundedCornerShape(20.dp, 20.dp, 7.dp, 7.dp), 32.dp, kick = -1) { press("prev") }
                    MusicKey(playIcon, playDesc, c.accent, c.onAccent, w, 74.dp, RoundedCornerShape(7.dp), 40.dp) { press("toggle") }
                    MusicKey(Icons.Rounded.SkipNext, next, c.tile, c.text, w, 56.dp, RoundedCornerShape(7.dp, 7.dp, 20.dp, 20.dp), 32.dp, kick = 1) { press("next") }
                    MusicKey(Icons.Rounded.Add, L.t("Volume") + " +", deep, c.text, w, 46.dp, RoundedCornerShape(20.dp, 20.dp, 7.dp, 7.dp), 28.dp) { touched++; vol.step(1) }
                    Box(Modifier.width(w).height(16.dp), contentAlignment = Alignment.Center) {
                        // how loud it is, as a little bar
                        Canvas(Modifier.size(40.dp, 6.dp)) {
                            drawRoundRect(c.tile, cornerRadius = CornerRadius(size.height / 2))
                            drawRoundRect(c.accent, size = Size(size.width * vol.level, size.height), cornerRadius = CornerRadius(size.height / 2))
                        }
                    }
                    MusicKey(Icons.Rounded.Remove, L.t("Volume") + " −", deep, c.text, w, 46.dp, RoundedCornerShape(7.dp, 7.dp, 20.dp, 20.dp), 28.dp) { touched++; vol.step(-1) }
                }
            }
            }
            if (up) { more(); cover() } else { cover(); more() }
        }
        "4" -> {
            val box = if (open) Modifier.panel(10.dp, if (up) RoundedCornerShape(29.dp, 29.dp, 38.dp, 38.dp) else RoundedCornerShape(38.dp, 38.dp, 29.dp, 29.dp), surface) else Modifier
            val loud: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {
                AnimatedVisibility(open, enter = if (!anim) EnterTransition.None else fadeIn() + expandHorizontally() + expandVertically(expandFrom = edge),
                    exit = if (!anim) ExitTransition.None else fadeOut(tween(280)) + shrinkHorizontally(tween(340)) + shrinkVertically(tween(340), shrinkTowards = edge)) {
                    VolumeSlider(vol, true, deep, Modifier.padding(start = if (right) 8.dp else 2.dp, end = if (right) 2.dp else 8.dp, top = 8.dp, bottom = if (up) 8.dp else 0.dp).size(48.dp, 306.dp)) { touched++ }
                }
            }
            Row(modifier.then(box), verticalAlignment = if (up) Alignment.Bottom else Alignment.Top) {
                if (right) loud()
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val more: @Composable () -> Unit = {
                        androidx.compose.animation.AnimatedVisibility(open, enter = opening, exit = closing) {
                        Column(Modifier.padding(top = if (up) 8.dp else 6.dp, bottom = if (up) 6.dp else 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            MusicKey(Icons.Rounded.SkipPrevious, prev, c.tile, c.text, 62.dp, 70.dp, RoundedCornerShape(26.dp, 26.dp, 9.dp, 9.dp), 34.dp, kick = -1) { press("prev") }
                            MusicKey(playIcon, playDesc, c.accent, c.onAccent, 62.dp, 84.dp, RoundedCornerShape(31.dp), 42.dp) { press("toggle") }
                            MusicKey(Icons.Rounded.SkipNext, next, c.tile, c.text, 62.dp, 70.dp, RoundedCornerShape(9.dp, 9.dp, 26.dp, 26.dp), 34.dp, kick = 1) { press("next") }
                        }
                    }
                    }
                    if (up) { more(); cover() } else { cover(); more() }
                }
                if (!right) loud()
            }
        }
        "6" -> Column(modifier.then(if (open) Modifier.panel(10.dp, RoundedCornerShape(38.dp), surface) else Modifier), horizontalAlignment = Alignment.CenterHorizontally) {
            val more: @Composable () -> Unit = {
                androidx.compose.animation.AnimatedVisibility(open, enter = opening, exit = closing) {
                Column(Modifier.width(76.dp).padding(top = if (up) 8.dp else 0.dp, bottom = if (up) 0.dp else 8.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MusicKey(Icons.Rounded.SkipPrevious, prev, Color.Transparent, c.text, 64.dp, 52.dp, CircleShape, 36.dp, kick = -1) { press("prev") }
                    MusicKey(playIcon, playDesc, c.accent, c.onAccent, 64.dp, 86.dp, RoundedCornerShape(32.dp), 42.dp) { press("toggle") }
                    MusicKey(Icons.Rounded.SkipNext, next, Color.Transparent, c.text, 64.dp, 52.dp, CircleShape, 36.dp, kick = 1) { press("next") }
                    Box(Modifier.size(34.dp, 2.dp).background(c.tile))
                    VolumeSlider(vol, true, deep, Modifier.padding(top = 6.dp).size(46.dp, 104.dp)) { touched++ }
                }
            }
            }
            if (up) { more(); cover() } else { cover(); more() }
        }
        else -> {
            val beside = design == "5b"
            // 5: the volume bar under the buttons; 5b: beside the cover at the top. Either only after the volume button
            val bar: @Composable () -> Unit = { VolumeBar(vol, if (beside) 280.dp else 292.dp) { touched++ } }
            Column(modifier, horizontalAlignment = if (right) Alignment.End else Alignment.Start) {
                val coverRow: @Composable () -> Unit = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                    val loud: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = { if (beside) AnimatedVisibility(open && volOpen, enter = fadeIn() + expandHorizontally(), exit = fadeOut() + shrinkHorizontally()) {
                        Box(Modifier.padding(start = if (right) 0.dp else 8.dp, end = if (right) 8.dp else 0.dp)) { bar() }
                    } }
                    if (right) loud()
                    cover()
                    if (!right) loud()
                }
                }
                val buttons: @Composable () -> Unit = {
                    androidx.compose.animation.AnimatedVisibility(open, enter = opening, exit = closing) {
                    Column(gap(8.dp).width(76.dp).panel(8.dp, RoundedCornerShape(38.dp), surface).padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        MusicKey(Icons.Rounded.SkipPrevious, prev, deep, c.accent, 56.dp, 56.dp, CircleShape, 32.dp, kick = -1) { press("prev") }
                        Box(contentAlignment = Alignment.Center) {
                            MusicKey(playIcon, playDesc, c.accent, c.onAccent, 66.dp, 66.dp, CircleShape, 32.dp) { press("toggle") }
                            Canvas(Modifier.size(50.dp)) { drawCircle(c.onAccent, size.minDimension / 2, style = Stroke(3.dp.toPx())) }
                        }
                        MusicKey(Icons.Rounded.SkipNext, next, deep, c.accent, 56.dp, 56.dp, CircleShape, 32.dp, kick = 1) { press("next") }
                        MusicKey(Icons.Rounded.VolumeUp, L.t("Volume"), if (volOpen) c.accent else deep, if (volOpen) c.onAccent else c.accent, 56.dp, 56.dp, CircleShape, 30.dp) {
                            touched++; volOpen = !volOpen
                        }
                    }
                }
                }
                val under: @Composable () -> Unit = {
                    if (!beside) androidx.compose.animation.AnimatedVisibility(open && volOpen, enter = opening, exit = closing) { Box(gap(8.dp)) { bar() } }
                }
                if (up) { under(); buttons(); coverRow() } else { coverRow(); buttons(); under() }
            }
        }
    }
}

/** The player opened, in [design], for the settings. */
@Composable
internal fun MusicSample(prefs: Prefs, design: String) { if (design == "7") MusicDialSample() else Player(prefs, design, false, Modifier, sample = true) }
