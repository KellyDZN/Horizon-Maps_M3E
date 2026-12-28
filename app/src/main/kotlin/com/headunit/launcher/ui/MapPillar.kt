package com.headunit.launcher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import kotlin.math.roundToInt

/*
 * The map menu as one pill at the side ("pillar"): the compass, the menu button and Mapbox's logo in a small pill of its own inside it.
 * Opened it grows sideways, two rows of buttons beside it. Held and dragged it moves, to the other side as well.
 */

private const val PW = 62f; private const val PAD = 5f; private const val GAP = 5f
private const val PH = 144f
/** The buttons' height: two rows of them as tall as the pill. */
private const val TILE = (PH - 2 * PAD - 4f) / 2

/** [top] to [end]: the room for it, in pixels of the box it's in, which is [across] wide. [keys]: the buttons, in reading order. */
@Composable
internal fun MapPillar(engine: NavEngine, keys: List<MapKey>, open: Boolean, setOpen: (Boolean) -> Unit, touch: () -> Unit, top: Float, end: Float, across: Float, home: Boolean,
                       compass: Boolean, modifier: Modifier, hide: () -> Float, inset: Float? = null, placeKey: String = PreferenceKeys.KEYS_PLACE, away: (Float) -> Offset = { Offset.Zero }) {
    val dens = LocalDensity.current; val prefs = engine.prefs; val u = dens.density
    val right = prefs.s(PreferenceKeys.KEYS_SIDE, "right") != "left"
    val high = PH * u; val margin = inset ?: (14f * u)
    val perch = rememberPerch(prefs.i(placeKey, if (placeKey == PreferenceKeys.KEYS_PLACE) 0 else 500), placeKey, top, end, high)
    val fit = animateFloatAsState(((end - top) / high).coerceIn(0.66f, 1f), if (AppLook.anim) spring(0.8f, 200f) else snap(), label = "fit")
    var origin by remember { mutableStateOf(Offset.Zero) }
    val goal = perch.goal(); val x0 = if (right) across - margin - PW * u else margin
    SideEffect { val r = Rect(origin.x + x0, origin.y + goal, origin.x + x0 + PW * u, origin.y + goal + high); if (KeysSpot.rect != r) KeysSpot.rect = r; KeysSpot.menu = open }
    DisposableEffect(Unit) { onDispose { KeysSpot.rect = Rect.Zero; KeysSpot.menu = false } }
    LaunchedEffect(Unit) { androidx.compose.runtime.snapshotFlow { hide() > 0f }.collect { if (it) setOpen(false) } }
    LaunchedEffect(KeysSpot.player) { if (KeysSpot.player) setOpen(false) }
    val haptic = LocalHapticFeedback.current
    perch.Side(right, across - 2 * margin - PW * u)
    Box(modifier.fillMaxSize().onGloballyPositioned { val p = it.positionInRoot(); if (p != origin) origin = p }) {
        Box(Modifier.layout { m, c ->
            val p = m.measure(Constraints())
            layout(c.maxWidth, c.maxHeight) { p.place(((if (right) c.maxWidth - margin - p.width else margin) + perch.x.value + (if (perch.held) perch.pulled.x else 0f)).roundToInt(), perch.now().roundToInt()) }
        }.graphicsLayer { val o = away(perch.place); translationX = o.x; translationY = o.y }.fades(hide, right).graphicsLayer { scaleX = fit.value; scaleY = fit.value; transformOrigin = TransformOrigin(if (right) 1f else 0f, 0f) }) {
            FixedSides {
                PillarBody(engine, keys, open, setOpen, touch, right, across - 2 * margin, compass, perch.held, Modifier.holdToDrag(
                    onStart = { setOpen(false); perch.lift(); try { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } catch (_: Exception) { } },
                    onEnd = {
                        if (perch.drop(right, across - 2 * margin - PW * u)) {
                            prefs.put(PreferenceKeys.KEYS_SIDE, if (right) "left" else "right")
                            // (never both on one side: the music goes to the one this came from)
                            if (prefs.s(PreferenceKeys.MUSIC_HUD, "7") == "7") prefs.put(PreferenceKeys.MUSIC_SIDE, if (right) "right" else "left")
                        }
                        prefs.put(placeKey, (perch.place * 1000).toInt())
                    }) { perch.drag(it) })
            }
        }
    }
}

@Composable
private fun PillarBody(engine: NavEngine, keys: List<MapKey>, open: Boolean, setOpen: (Boolean) -> Unit, touch: () -> Unit, right: Boolean, room: Float, compass: Boolean, held: Boolean, handle: Modifier) {
    val c = LocalVw.current; val anim = AppLook.anim; val u = LocalDensity.current.density
    val go = animateFloatAsState(if (open) 1f else 0f, if (!anim) snap() else if (open) spring(0.72f, 260f) else spring(0.9f, 320f), label = "pillar")
    val lift = animateFloatAsState(if (held) 1f else 0f, if (anim) spring(0.6f, 400f) else snap(), label = "lift")
    val shown by remember { derivedStateOf { go.value > 0.02f } }
    val cols = maxOf(1, (keys.size + 1) / 2)
    // (as wide as they're meant to be, or as the screen leaves them)
    val wide = minOf(50f, (room / u - PW - PAD - 4f * (cols - 1)) / cols)
    val grid = cols * wide + 4f * (cols - 1)
    val surface = c.surface.copy(alpha = 1f)
    val edge = presetEdge(c.surface) ?: if (AppLook.amoled && c.surface == Color.Black) AmoledEdge else lerp(surface, c.text, 0.1f)
    val corner = if (right) AbsoluteAlignment.TopRight else AbsoluteAlignment.TopLeft
    Box(Modifier.layout { m, _ ->
        val p = m.measure(Constraints.fixed(((PW + (grid + PAD) * go.value.coerceAtLeast(0f)) * density).roundToInt(), (PH * density).roundToInt())); layout(p.width, p.height) { p.place(0, 0) }
    }.graphicsLayer { shape = RoundedCornerShape(27.dp); clip = true; shadowElevation = 10.dp.toPx(); scaleX = 1f + 0.05f * lift.value; scaleY = scaleX }.background(surface)
        .drawBehind { val w = 1.4.dp.toPx(); drawRoundRect(edge, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(27.dp.toPx() - w / 2), style = Stroke(w)) }) {
        // ---- the buttons, on the inner side, the nearest first
        if (shown) for ((i, k) in keys.withIndex()) {
            val row = i / cols; val col = i % cols; val near = if (right) cols - 1 - col else col
            val x = if (right) -(PW + (cols - 1 - col) * (wide + 4f)) else PW + col * (wide + 4f)
            androidx.compose.runtime.key(k.short) {
                PillarTile(engine, k, open, 30 + near * 34 + row * 18, wide, Modifier.align(corner).offset { IntOffset((x * density).roundToInt(), ((PAD + row * (TILE + 4f)) * density).roundToInt()) }) { touch(); k.act() }
            }
        }
        // ---- the pill itself
        Column(Modifier.align(corner).width(PW.dp).height(PH.dp).then(handle).padding(PAD.dp), verticalArrangement = Arrangement.spacedBy(GAP.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (compass) Box(Modifier.fillMaxWidth().height(45.dp).pressClick { touch(); engine.toggleNorthUp() }, contentAlignment = Alignment.Center) { CompassNeedle(engine, c.text, 33.dp) }
            Box(Modifier.fillMaxWidth().weight(1f).pressClick { setOpen(!open) }.clip(RoundedCornerShape(if (compass) 19.dp else 22.dp)).background(c.accent), contentAlignment = Alignment.Center) {
                AnimatedContent(open, label = "menu", transitionSpec = {
                    if (!anim) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                    else (scaleIn(spring(0.55f, 420f), 0.4f) + fadeIn(tween(110))) togetherWith (scaleOut(tween(110), 0.4f) + fadeOut(tween(110)))
                }) { o -> Icon(if (o) MenuGlyphs.close else MenuGlyphs.menu, L.t(if (o) "Close" else "More"), tint = c.onAccent, modifier = Modifier.size(26.dp)) }
            }
            LogoPill(engine)
        }
    }
}

/** Mapbox's logo, theirs unchanged, in its own small pill; a tap opens the credits. While it shows, the map's own logo and (i) step aside. */
@Composable
private fun LogoPill(engine: NavEngine) {
    if (engine.prefs.s(PreferenceKeys.MAPBOX_LOGO, "tr") != "tr") return
    val ctx = LocalContext.current; val c = LocalVw.current; val s = c.surface.copy(alpha = 1f)
    val logo = remember { ctx.resources.getIdentifier("mapbox_logo_icon", "drawable", ctx.packageName) }
    if (logo == 0) return
    DisposableEffect(Unit) { engine.map.brandPill(true); onDispose { engine.map.brandPill(false) } }
    val fill = if (s.luminance() < 0.25f) lerp(s, Color.Black, 0.42f) else Color(0xFF1F2133)
    Box(Modifier.padding(bottom = 3.dp).size(50.dp, 23.dp).clip(CircleShape).background(fill).clickable(remember { MutableInteractionSource() }, null) { engine.map.showCredits(ctx) }, contentAlignment = Alignment.Center) {
        Image(painterResource(logo), "Mapbox", Modifier.width(41.dp), contentScale = ContentScale.FillWidth)
    }
}

@Composable
private fun PillarTile(engine: NavEngine, k: MapKey, open: Boolean, after: Int, wide: Float, modifier: Modifier, act: () -> Unit) {
    val c = LocalVw.current; val anim = AppLook.anim
    val on = remember { Animatable(if (anim) 0f else 1f) }
    LaunchedEffect(open) { if (!anim) on.snapTo(1f) else if (open) { kotlinx.coroutines.delay(after.toLong()); on.animateTo(1f, spring(0.62f, 380f)) } else on.animateTo(0f, tween(130)) }
    val fill by animateColorAsState(if (k.active) c.accent else c.tile, tween(if (anim) 180 else 0), label = "tile")
    val ink = if (k.active) c.onAccent else k.tint ?: c.text
    Column(modifier.size(wide.dp, TILE.dp).graphicsLayer { val s = on.value; alpha = (s * 1.4f).coerceIn(0f, 1f); scaleX = 0.6f + 0.4f * s; scaleY = scaleX }
        .pressClick(act).clip(RoundedCornerShape(17.dp)).background(fill), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        if (k.compass) CompassNeedle(engine, ink, 25.dp) else Icon(k.icon!!, k.label, tint = ink, modifier = Modifier.size(25.dp))
        // (a long word is drawn smaller rather than cut)
        DialText(k.short, 10.8f, if (k.active) c.onAccent else lerp(c.text, c.sub, 0.35f), Modifier.padding(top = 3.dp).layout { m, _ ->
            val p = m.measure(Constraints()); val most = (wide - 5f) * density; val s = (most / p.width.coerceAtLeast(1)).coerceAtMost(1f)
            layout(minOf(p.width, most.toInt()), p.height) { p.placeWithLayer(((minOf(p.width.toFloat(), most) - p.width) / 2).roundToInt(), 0) { scaleX = s; scaleY = s } }
        }, androidx.compose.ui.text.font.FontWeight.Bold)
    }
}

/** The folded pill alone, for a picture of the start page. */
@Composable
internal fun MapPillarFolded(engine: NavEngine) = PillarBody(engine, emptyList(), false, {}, {}, true, 400f * LocalDensity.current.density, true, false, Modifier)

/** For the settings: folded, or opened with a few buttons. */
@Composable
internal fun MapPillarSample(engine: NavEngine, keys: List<MapKey>) {
    val d = LocalDensity.current
    Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PillarBody(engine, keys, false, {}, {}, true, 400f * d.density, true, false, Modifier)
        androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides androidx.compose.ui.unit.Density(d.density * 0.62f, 1f)) { PillarBody(engine, keys, true, {}, {}, true, 400f * d.density, true, false, Modifier) }
    }
}
