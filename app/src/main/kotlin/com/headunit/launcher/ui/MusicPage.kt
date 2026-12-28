package com.headunit.launcher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.MediaNow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/*
 * The trip card's first page: the music player, on the song's own artwork. A tap on the artwork turns it over to what's played next.
 */

/** Something on one of the card's pages coming up into place, one after another ([i]), as the page is opened. */
@Composable
internal fun Modifier.rise(i: Int): Modifier {
    // (with the card on its way up the page comes in as one: only a page swiped to builds itself up)
    val r = LocalRise.current
    val still = remember { !AppLook.anim || r != null && androidx.compose.runtime.snapshots.Snapshot.withoutReadObservation { r.share < 1f } } || LocalSampleDesign.current != null
    val a = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { if (a.value < 1f) { delay(40L + i.coerceAtMost(7) * 42L); a.animateTo(1f, spring(0.62f, 330f)) } }
    return graphicsLayer { val v = a.value; alpha = v.coerceIn(0f, 1f); translationY = 26.dp.toPx() * (1f - v); val s = 0.9f + 0.1f * v; scaleX = s; scaleY = s }
}

private fun clock(ms: Long): String { val s = (ms / 1000).coerceAtLeast(0); return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60) }

@Composable
internal fun MusicPage(height: Dp, onTouch: () -> Unit) {
    val ctx = LocalContext.current
    DisposableEffect(Unit) { MediaNow.start(ctx); MediaNow.wantQueue(true); onDispose { MediaNow.wantQueue(false); MediaNow.stop() } }
    var list by remember { mutableStateOf(false) }
    val anim = AppLook.anim
    AnimatedContent(list, Modifier.fillMaxWidth().height(height), transitionSpec = {
        if (!anim) EnterTransition.None togetherWith ExitTransition.None using SizeTransform(false) { _, _ -> snap() }
        else if (targetState) (fadeIn(tween(220)) + slideInVertically(spring(0.8f, 380f)) { it / 3 }) togetherWith (fadeOut(tween(160)) + scaleOut(tween(260), targetScale = 0.9f)) using SizeTransform(false)
        else (fadeIn(tween(220)) + scaleIn(spring(0.7f, 380f), initialScale = 0.9f)) togetherWith (fadeOut(tween(160)) + slideOutVertically(tween(240)) { it / 3 }) using SizeTransform(false)
    }, label = "music") { l ->
        if (l) SongList(onTouch) { list = false; onTouch() } else Player(onTouch) { list = true; onTouch() }
    }
}

// ---------------------------------------------------------------- the player

@Composable
private fun Player(onTouch: () -> Unit, open: () -> Unit) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    val anim = AppLook.anim
    val playing = MediaNow.playing
    val title = MediaNow.title
    val dark = Color(0xFF0B0D15)
    Box(Modifier.fillMaxSize().clip(RoundedCornerShape(32.dp)).background(c.accent.copy(alpha = 0.35f).compositeOver(Color(0xFF14162A))).clickable(remember { MutableInteractionSource() }, null, onClickLabel = L.t("Queue"), onClick = open)) {
        // the artwork, a little nearer while it plays
        val near = animateFloatAsState(if (playing) 1.07f else 1f, if (anim) spring(0.8f, 40f) else snap(), label = "near")
        val cover = MediaNow.cover
        val show: @Composable (ImageBitmap?) -> Unit = { b ->
            if (b != null) Image(b, null, Modifier.fillMaxSize().graphicsLayer { scaleX = near.value; scaleY = near.value }, contentScale = ContentScale.Crop)
            else Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) { Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.22f), modifier = Modifier.padding(top = 26.dp).size(92.dp)) }
        }
        if (anim) Crossfade(cover, animationSpec = tween(500), label = "cover") { show(it) } else show(cover)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to dark.copy(alpha = 0.12f), 0.32f to dark.copy(alpha = 0.34f), 0.72f to dark.copy(alpha = 0.9f), 1f to dark.copy(alpha = 0.95f))))

        Row(Modifier.align(Alignment.TopEnd).padding(12.dp).rise(0).height(34.dp).background(dark.copy(alpha = 0.66f), CircleShape).padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.QueueMusic, null, tint = Color.White, modifier = Modifier.size(20.dp))
            Words(if (MediaNow.queueAt >= 0 && MediaNow.queueSize > 1) "${MediaNow.queueAt + 1} / ${MediaNow.queueSize}" else L.t("Queue"), 13.sp, Color.White, Modifier.padding(start = 6.dp))
        }

        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 13.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            AnimatedContent(Triple(title, MediaNow.artist, MediaNow.album), Modifier.rise(1), transitionSpec = {
                if (anim) (fadeIn(tween(240, 60)) + slideInVertically(spring(0.75f, 420f)) { it / 2 }) togetherWith (fadeOut(tween(120)) + slideOutVertically(tween(180)) { -it / 3 }) using SizeTransform(false) else EnterTransition.None togetherWith ExitTransition.None
            }, label = "song") { (name, artist, album) ->
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy((-3).dp)) {
                    Words(name.ifEmpty { L.t(if (playing) "Media" else "Nothing playing") }, 25.sp, Color.White)
                    val sub = listOf(artist, album).filter { it.isNotBlank() }.joinToString(" · ")
                    if (sub.isNotEmpty() || !MediaNow.hasAccess) Words(sub.ifEmpty { L.t("Song and artwork") + ": " + L.t("Allow") }, 15.sp, Color(0xFFD8DEF5),
                        if (sub.isEmpty()) Modifier.clickable { MediaNow.openAccessSettings(ctx) } else Modifier, weight = FontWeight.Bold)
                }
            }
            if (MediaNow.durationMs > 0L) Box(Modifier.rise(2)) { Timeline(onTouch) }
            Row(Modifier.fillMaxWidth().rise(3), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val glass = Color.White.copy(alpha = 0.14f)
                val mix = MediaNow.shuffle; val again = MediaNow.repeat
                val n = 58.dp
                fun press(what: String) { onTouch(); MediaNow.press(ctx, what) }
                if (mix != null) Side(Icons.Rounded.Shuffle, L.t("Shuffle"), mix, true, Modifier.size(52.dp, n)) { onTouch(); MediaNow.toggleShuffle() }
                MorphBox(glass, if (mix == null) 29.dp else 9.dp, Modifier.weight(1f).height(n), { press("prev") }, endCorner = 9.dp) { p -> Icon(Icons.Rounded.SkipPrevious, L.t("Previous"), tint = Color.White, modifier = Modifier.size(34.dp).graphicsLayer { translationX = -6.dp.toPx() * p.value }) }
                // round while it plays, squarer while it waits
                val corner by animateDpAsState(if (playing) 29.dp else 17.dp, if (anim) spring(0.45f, 380f) else snap(), label = "play")
                MorphBox(c.accent, corner.coerceAtLeast(0.dp), Modifier.weight(1.5f).height(n), { press("toggle") }) {
                    AnimatedContent(playing, transitionSpec = {
                        if (anim) (fadeIn(tween(140)) + scaleIn(spring(0.45f, 500f), initialScale = 0.4f)) togetherWith (fadeOut(tween(90)) + scaleOut(tween(110), targetScale = 0.4f)) else EnterTransition.None togetherWith ExitTransition.None
                    }, label = "key") { on -> Icon(if (on) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, L.t(if (on) "Pause" else "Play"), tint = accentInk(c), modifier = Modifier.size(38.dp)) }
                }
                MorphBox(glass, 9.dp, Modifier.weight(1f).height(n), { press("next") }, endCorner = if (again.isEmpty()) 29.dp else 9.dp) { p -> Icon(Icons.Rounded.SkipNext, L.t("Next"), tint = Color.White, modifier = Modifier.size(34.dp).graphicsLayer { translationX = 6.dp.toPx() * p.value }) }
                if (again.isNotEmpty()) Side(if (again == "one") Icons.Rounded.RepeatOne else Icons.Rounded.Repeat, L.t("Repeat"), again != "off", false, Modifier.size(52.dp, n)) { onTouch(); MediaNow.nextRepeat() }
            }
            if (LocalSampleDesign.current == null) VolumeStrip(rememberVolume(), Color.White.copy(alpha = 0.14f), Modifier.fillMaxWidth().rise(4).height(40.dp), onTouch = onTouch)
        }
    }
}

/** Mixed order at one end, repeating at the other: lit while on, and the sign takes a turn when it changes. */
@Composable
private fun Side(icon: ImageVector, name: String, on: Boolean, first: Boolean, modifier: Modifier, act: () -> Unit) {
    val c = LocalVw.current
    val anim = AppLook.anim
    val fill by animateColorAsState(if (on) c.accent.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.14f), tween(if (anim) 220 else 0), label = "side")
    val ink by animateColorAsState(if (on) Color.White else Color.White.copy(alpha = 0.55f), tween(if (anim) 220 else 0), label = "ink")
    val turn = remember { Animatable(0f) }
    var was by remember { mutableStateOf(icon to on) }
    LaunchedEffect(icon, on) { if (was != (icon to on)) { was = icon to on; if (anim) { turn.snapTo(if (first) 0f else -180f); if (!first) turn.animateTo(0f, spring(0.6f, 260f)) else { turn.animateTo(12f, tween(70)); turn.animateTo(0f, spring(0.35f, 500f)) } } } }
    MorphBox(fill, if (first) 26.dp else 9.dp, modifier, act, endCorner = if (first) 9.dp else 26.dp) { Icon(icon, name, tint = ink, modifier = Modifier.size(26.dp).graphicsLayer { rotationZ = turn.value }) }
}

/** The song as a wave up to where it is and a plain line after; slide or tap to go somewhere else in it. */
@Composable
private fun Timeline(onTouch: () -> Unit) {
    val playing = MediaNow.playing
    val anim = AppLook.anim
    val touch by rememberUpdatedState(onTouch)
    // (read only while drawing)
    val phase = remember { mutableFloatStateOf(0f) }
    var tick by remember { mutableIntStateOf(0) }
    val swing = animateFloatAsState(if (playing) 1f else 0f, if (anim) spring(0.8f, 120f) else snap(), label = "swing")
    LaunchedEffect(playing) {
        if (playing && anim) { var last = 0L; while (true) withFrameNanos { t -> if (last != 0L) phase.floatValue = (phase.floatValue + (t - last) / 1e9f * 3.2f) % 6.2831855f; last = t } }
    }
    LaunchedEffect(playing) { while (true) { tick++; delay(if (playing) 500 else 1500) } }
    var held by remember { mutableFloatStateOf(-1f) }
    val grip = animateFloatAsState(if (held >= 0f) 1f else 0f, if (anim) spring(0.5f, 500f) else snap(), label = "grip")
    val path = remember { Path() }
    Column {
        Canvas(Modifier.fillMaxWidth().height(30.dp).then(if (!MediaNow.canSeek) Modifier else Modifier.pointerInput(Unit) {
            awaitEachGesture {
                val down = awaitFirstDown()
                down.consume()
                fun at(x: Float) = (x / size.width).coerceIn(0f, 1f)
                held = at(down.position.x); touch()
                horizontalDrag(down.id) { held = at(it.position.x); it.consume() }
                MediaNow.seek(held); held = -1f; tick++
            }
        })) {
            @Suppress("UNUSED_VARIABLE") val redraw = tick
            val f = if (held >= 0f) held else MediaNow.progress()
            val w = size.width; val mid = size.height / 2; val x = w * f
            val gap = 7.dp.toPx(); val thick = 5.dp.toPx()
            if (x + gap + thick / 2 < w) drawLine(Color.White.copy(alpha = 0.26f), Offset(x + gap + thick / 2, mid), Offset(w - thick / 2, mid), thick, StrokeCap.Round)
            val end = x - gap
            if (end > thick) {
                val high = 4.5.dp.toPx() * swing.value; val step = 3.dp.toPx(); val long = 6.6.dp.toPx()
                path.rewind()
                var a = thick / 2
                path.moveTo(a, mid + kotlin.math.sin(a / long - phase.floatValue) * high)
                while (a < end) { a = minOf(a + step, end); path.lineTo(a, mid + kotlin.math.sin(a / long - phase.floatValue) * high) }
                drawPath(path, Color.White, style = Stroke(thick, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            val h = (24f + 6f * grip.value).dp.toPx(); val b = 5.5.dp.toPx()
            drawRoundRect(Color.White, Offset((x - b / 2).coerceIn(0f, w - b), mid - h / 2), Size(b, h), CornerRadius(b / 2))
        }
        Times(tick, held)
    }
}

@Composable
private fun Times(tick: Int, held: Float) {
    val len = MediaNow.durationMs
    val now = remember(tick, held, len) { ((if (held >= 0f) held else MediaNow.progress()) * len).toLong() }
    Row(Modifier.fillMaxWidth()) {
        Words(clock(now), 13.sp, Color.White.copy(alpha = 0.72f), Modifier.weight(1f), FontWeight.Bold)
        Words("−" + clock(len - now), 13.sp, Color.White.copy(alpha = 0.72f), weight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------- what's played next

@Composable
private fun SongList(onTouch: () -> Unit, back: () -> Unit) {
    val c = LocalVw.current
    val solid = c.surface.copy(alpha = 1f)
    val songs = MediaNow.queue
    val known = MediaNow.queueAt >= 0
    val next = if (known) songs.drop(1) else songs
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        // the song playing now
        val ink = accentInk(c)
        MorphBox(c.accent, 31.dp, Modifier.fillMaxWidth().height(62.dp).rise(0), back) {
            Row(Modifier.fillMaxSize().padding(start = 8.dp, end = 19.dp), verticalAlignment = Alignment.CenterVertically) {
                Picture(MediaNow.art, 46.dp, 23.dp)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy((-3).dp)) {
                    Words(MediaNow.title.ifEmpty { L.t("Media") }, 17.sp, ink)
                    if (MediaNow.artist.isNotBlank()) Words(MediaNow.artist, 13.sp, ink.copy(alpha = 0.75f), weight = FontWeight.Bold)
                }
                Beat(ink)
            }
        }
        if (next.isEmpty()) Box(Modifier.weight(1f).fillMaxWidth().rise(1).background(c.tile, RoundedCornerShape(22.dp)).padding(horizontal = 24.dp), contentAlignment = Alignment.Center) {
            Text(L.t("{0} doesn't say what's played next", MediaNow.app.ifEmpty { L.t("Media") }), color = c.sub, fontSize = 15.sp, fontFamily = AppFont, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        } else {
            val state = rememberLazyListState()
            val drag by state.interactionSource.collectIsDraggedAsState()
            LaunchedEffect(drag) { if (drag) onTouch() }
            LazyColumn(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(22.dp)), state, contentPadding = PaddingValues(bottom = 4.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                // (the same song can be in a list twice, with its own number each time; some apps number them all alike)
                itemsIndexed(next, key = { i, s -> if (next.count { it.id == s.id } > 1) "$i" else "s" + s.id }) { i, s -> NextSong(s, i, next.size, Modifier.animateItem().then(if (i < 6) Modifier.rise(i + 1) else Modifier)) { onTouch(); MediaNow.play(s) } }
            }
        }
        MorphBox(c.accent.copy(alpha = 0.26f).compositeOver(solid), 26.dp, Modifier.fillMaxWidth().height(50.dp).rise(4), back) { p ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                BoldIcon(BoldSign.DOWN, c.accent.read(), 23.dp, null, Modifier.graphicsLayer { translationY = 5.dp.toPx() * p.value })
                Words(L.t("Back to the player"), 16.sp, c.accent.read())
            }
        }
    }
}

@Composable
private fun NextSong(s: MediaNow.Song, i: Int, n: Int, modifier: Modifier, play: () -> Unit) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    var pic by remember(s.id, s.title) { mutableStateOf(MediaNow.thumb(s)) }
    LaunchedEffect(s.id, s.title) { if (pic == null) pic = withContext(Dispatchers.IO) { MediaNow.loadThumb(ctx, s) } }
    // (lit for a moment when tapped, until the app has changed over)
    var asked by remember(s.id, s.title) { mutableStateOf(false) }
    LaunchedEffect(asked) { if (asked) { delay(1800); asked = false } }
    val fill by animateColorAsState(if (asked) c.accent.copy(alpha = 0.3f).compositeOver(c.surface.copy(alpha = 1f)) else c.tile, tween(if (AppLook.anim) 200 else 0), label = "song")
    val top = if (i == 0) 22.dp else 8.dp; val low = if (i == n - 1) 22.dp else 8.dp
    Row(modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(top, top, low, low)).background(fill).clickable { asked = true; play() }.padding(start = 7.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Picture(pic, 43.dp, 14.dp)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy((-3).dp)) {
            Words(s.title, 16.sp, c.text)
            if (s.artist.isNotBlank()) Words(s.artist, 13.sp, c.sub, weight = FontWeight.Bold)
        }
        Icon(Icons.Rounded.PlayArrow, L.t("Play"), tint = c.accent.read(), modifier = Modifier.size(26.dp))
    }
}

@Composable
private fun Picture(b: ImageBitmap?, size: Dp, corner: Dp) {
    val c = LocalVw.current
    Box(Modifier.size(size).clip(RoundedCornerShape(corner)).background(c.accent.copy(alpha = 0.3f).compositeOver(Color(0xFF14162A))), contentAlignment = Alignment.Center) {
        if (b != null) Image(b, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else Icon(Icons.Rounded.MusicNote, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(size * 0.5f))
    }
}

/** Four bars that dance while the music plays. */
@Composable
private fun Beat(ink: Color) {
    val playing = MediaNow.playing && AppLook.anim
    val at = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) { if (playing) { var last = 0L; while (true) withFrameNanos { t -> if (last != 0L) at.floatValue += (t - last) / 1e9f; last = t } } }
    val live = animateFloatAsState(if (playing) 1f else 0f, spring(0.8f, 200f), label = "beat")
    Canvas(Modifier.size(27.dp, 24.dp)) {
        val w = 4.5.dp.toPx(); val gap = (size.width - 4 * w) / 3
        for (i in 0 until 4) {
            val s = 0.5f + 0.32f * kotlin.math.sin(at.floatValue * (5.1f + 1.7f * i) + i * 1.9f) + 0.18f * kotlin.math.sin(at.floatValue * (9.3f - i) + i)
            val h = size.height * (0.28f + (0.72f * s.coerceIn(0f, 1f)) * live.value)
            drawRoundRect(ink, Offset(i * (w + gap), size.height - h), Size(w, h), CornerRadius(w / 2))
        }
    }
}
