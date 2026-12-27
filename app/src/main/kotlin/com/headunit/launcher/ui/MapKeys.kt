package com.headunit.launcher.ui

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.composed
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import kotlinx.coroutines.delay

/*
 * The map buttons while navigating on an upright screen (Settings, HUD). Folded: compass and menu, one above the other, at the
 * middle of the right side. Opened, one of three designs: a column, labelled pills or a sheet of tiles. They follow Settings >
 * Map buttons.
 */

/** One button of the opened menu. [compass]: draws the live compass instead of [icon]. */
private class MapKey(val label: String, val icon: ImageVector?, val tint: Color? = null, val active: Boolean = false,
                     val compass: Boolean = false, val act: () -> Unit)

// ---- the menu's own icons: round and solid, in the Material 3 Expressive manner ----
private fun glyph(fill: String? = null, stroke: String? = null, width: Float = 2.8f): ImageVector {
    val b = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
    if (fill != null) b.addPath(addPathNodes(fill), pathFillType = PathFillType.EvenOdd, fill = SolidColor(Color.Black),
        stroke = SolidColor(Color.Black), strokeLineWidth = 1.2f, strokeLineJoin = StrokeJoin.Round)
    if (stroke != null) b.addPath(addPathNodes(stroke), stroke = SolidColor(Color.Black), strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
    return b.build()
}

private fun dot(x: Float, y: Float, r: Float) = "M${x - r} ${y}a$r $r 0 1 0 ${2 * r} 0a$r $r 0 1 0 ${-2 * r} 0z"

private object Glyphs {
    val layers = glyph("M12 3L21 8L12 13L3 8Z", "M3.5 13L12 17.7L20.5 13M3.5 17L12 21.7L20.5 17", 2.4f)
    val routes = glyph(dot(6f, 19.5f, 2.6f) + dot(6f, 4.5f, 2.6f) + dot(18f, 5.5f, 2.6f), "M6 19V14Q6 11 9 11H15Q18 11 18 8V7M6 14V5")
    val eye = glyph("M1.5 12Q6 4.5 12 4.5T22.5 12Q18 19.5 12 19.5T1.5 12Z" + dot(12f, 12f, 4.2f) + dot(12f, 12f, 2f))
    val eyeOff = glyph("M1.5 12Q6 4.5 12 4.5T22.5 12Q18 19.5 12 19.5T1.5 12Z" + dot(12f, 12f, 4.2f), "M4 3L20 21")
    val overview = glyph(dot(5f, 19f, 2.8f) + "M19 1.5a3.5 3.5 0 0 1 3.5 3.5c0 2.5-3.5 5.5-3.5 5.5s-3.5-3-3.5-5.5a3.5 3.5 0 0 1 3.5-3.5z",
        "M8 19H15.5a3.5 3.5 0 0 0 0-7h-7a3.5 3.5 0 0 1 0-7H16")
    val plus = glyph(stroke = "M12 4.5V19.5M4.5 12H19.5", width = 4f)
    val minus = glyph(stroke = "M4.5 12H19.5", width = 4f)
    val close = glyph(stroke = "M6 6L18 18M18 6L6 18", width = 3.6f)
    val save = glyph("M5 4Q5 2 7 2H17Q19 2 19 4V22L12 17.5L5 22ZM10.8 5.5H13.2V8.3H16V10.7H13.2V13.5H10.8V10.7H8V8.3H10.8Z")
    val reset = glyph("M5 4Q5 2 7 2H17Q19 2 19 4V22L12 17.5L5 22ZM8 8.3H16V10.7H8Z")
    val menu = glyph("M3 3H11V11H3Z" + dot(17f, 7f, 4.2f) + dot(7f, 17f, 4.2f) + "M13 13H21V21H13Z")
}

/** A wavy round shape for the close button of the pill menu. */
private val Cookie = GenericShape { size, _ ->
    val r = size.minDimension / 2f
    for (i in 0..90) {
        val a = i / 90.0 * 2 * Math.PI
        val d = r * (0.92 + 0.08 * kotlin.math.cos(9 * a))
        val x = (size.width / 2 + d * kotlin.math.cos(a)).toFloat()
        val y = (size.height / 2 + d * kotlin.math.sin(a)).toFloat()
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** The compass needle; the bearing is read only while drawing, so turning the map redraws without recomposing. */
@Composable
private fun CompassNeedle(engine: NavEngine, ink: Color, size: androidx.compose.ui.unit.Dp) {
    val c = LocalVw.current
    val north = remember { androidx.compose.ui.graphics.Path() }
    val south = remember { androidx.compose.ui.graphics.Path() }
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height
        if (north.isEmpty) {
            north.moveTo(w / 2, 0f); north.lineTo(w * 0.73f, h / 2); north.lineTo(w * 0.27f, h / 2); north.close()
            south.moveTo(w / 2, h); south.lineTo(w * 0.73f, h / 2); south.lineTo(w * 0.27f, h / 2); south.close()
        }
        rotate(-engine.compassDeg.toFloat()) {
            drawPath(north, Bad)
            // (blue while north stays up)
            drawPath(south, if (engine.northUp && ink != c.onAccent) c.accent else ink)
        }
    }
}

@Composable
private fun KeyFace(engine: NavEngine, k: MapKey, ink: Color, size: androidx.compose.ui.unit.Dp) {
    if (k.compass) CompassNeedle(engine, ink, size)
    else Icon(k.icon!!, k.label, tint = ink, modifier = Modifier.size(size))
}

private fun zoomText(v: Double) = (if (v >= 0) "+" else "") + String.format(java.util.Locale.getDefault(), "%.1f", v)

/**
 * [style]: "column", "cookie" or "sheet". [topPx] and [bottomPx] keep clear of the turn card and the trip values;
 * [home]: with no route, without the buttons that are about one. [hudPx] is the extra room the folded buttons leave for the speed and trip read-outs.
 */
@Composable
internal fun MapKeys(engine: NavEngine, style: String, open: Boolean, setOpen: (Boolean) -> Unit, topPx: Float, bottomPx: Float, hudPx: Float,
                     away: Boolean, optionsOpen: Boolean, cleanView: Int, onClean: () -> Unit, onOptions: () -> Unit, onSettings: () -> Unit, onReport: () -> Unit,
                     modifier: Modifier, home: Boolean = false) {
    val c = LocalVw.current
    val hidden = engine.prefs.s(PreferenceKeys.RAIL_HIDDEN, "overview").split(",")
    val dens = LocalDensity.current
    val topNow by androidx.compose.animation.core.animateFloatAsState(topPx.coerceAtLeast(0f), if (home && com.headunit.launcher.AppLook.anim) tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing) else androidx.compose.animation.core.snap(), label = "keysTop")
    val top = with(dens) { topNow.toDp() }
    val bottom = with(dens) { bottomPx.toDp() }
    // (folds again by itself after a while)
    var touched by remember { mutableStateOf(0) }
    LaunchedEffect(open, touched) { if (open) { delay(10_000L); setOpen(false) } }
    // (the weather circle keeps clear of them)
    androidx.compose.runtime.SideEffect { KeysSpot.open = open }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { KeysSpot.open = false; KeysSpot.rect = androidx.compose.ui.geometry.Rect.Zero } }
    fun tap(act: () -> Unit) { touched++; act() }
    Box(modifier.fillMaxSize()) {
        if (open && style == "cookie") Box(Modifier.fillMaxSize().background(Color(0x7305060A)).clickable { setOpen(false) })
        // where the folded buttons were dragged to: -1000 (just under the turn card) to 1000 (just above the trip read-outs),
        // so a taller card or a smaller screen can never leave them on top of either
        var place by remember { mutableStateOf(engine.prefs.i(PreferenceKeys.MAP_KEYS_Y, 0).coerceIn(-1000, 1000) / 1000f) }
        var areaH by remember { mutableStateOf(0) }
        // (glides along when the trip display opens or folds, instead of jumping)
        val hudNow = androidx.compose.animation.core.animateFloatAsState(hudPx, if (com.headunit.launcher.AppLook.anim) tween(340, easing = androidx.compose.animation.core.FastOutSlowInEasing) else androidx.compose.animation.core.snap(), label = "hud")
        var keysH by remember { mutableStateOf(0) }
        var menuH by remember { mutableStateOf(0) }
        val haptic = LocalHapticFeedback.current
        Box(Modifier.fillMaxSize().padding(top = top + 8.dp, bottom = bottom + 8.dp).onSizeChanged { areaH = it.height }, contentAlignment = Alignment.TopEnd) {
          // Where each sits: [place] as a share of the room above the trip read-outs. The same share for both, so the menu opens
          // downwards from the top, upwards from the bottom and evenly both ways from the middle. A menu too tall for that room
          // starts at the top and reaches down over the read-outs.
          fun at(height: Int) = IntOffset(0, ((place + 1f) / 2f * (areaH - hudNow.value - height).coerceAtLeast(0f)).toInt())
          val anim = com.headunit.launcher.AppLook.anim
          Box(Modifier.offset { at(keysH) }.onSizeChanged { if (it.height > 0) keysH = it.height }.onGloballyPositioned { if (it.size.height > 0 && !open) { val r = it.boundsInRoot(); if (r != KeysSpot.rect) KeysSpot.rect = r } }) {
            androidx.compose.animation.AnimatedVisibility(!open,
                enter = if (anim) androidx.compose.animation.fadeIn(tween(240, delayMillis = 170)) else androidx.compose.animation.EnterTransition.None,
                exit = if (anim) androidx.compose.animation.fadeOut(tween(90)) else androidx.compose.animation.ExitTransition.None) {
                // design 1, whichever menu is chosen: compass on top, menu below
                // hold either button and slide to move the pair up or down; it stays there
                Column(Modifier.holdToSlide(onStart = { try { haptic.performHapticFeedback(HapticFeedbackType.LongPress) } catch (_: Exception) {} },
                        onEnd = { engine.prefs.put(PreferenceKeys.MAP_KEYS_Y, (place * 1000).toInt()) }) { dy ->
                        val half = (areaH - hudNow.value - keysH) / 2f
                        if (half > 0f) place = (place + dy / half).coerceIn(-1f, 1f)
                    }
                    .padding(end = 12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if ("compass" !in hidden) Box(Modifier.size(width = 56.dp, height = 60.dp)
                        .pressClick { engine.toggleNorthUp() }.panel(6.dp, RoundedCornerShape(28.dp, 28.dp, 8.dp, 8.dp), c.surface),
                        contentAlignment = Alignment.Center) { CompassNeedle(engine, c.text, 32.dp) }
                    val shape = if ("compass" !in hidden) RoundedCornerShape(8.dp, 8.dp, 28.dp, 28.dp) else RoundedCornerShape(28.dp)
                    Box(Modifier.size(width = 56.dp, height = 60.dp).pressClick { setOpen(true) }.panel(6.dp, shape, c.accent),
                        contentAlignment = Alignment.Center) { Icon(Glyphs.menu, L.t("More"), tint = c.onAccent, modifier = Modifier.size(26.dp)) }
                }
            }
          }
          // (grows a little out of the side and height the buttons are at: no bounce)
          // (read once per opening or closing, so sliding the buttons rebuilds nothing)
          val from = remember(open) { androidx.compose.runtime.snapshots.Snapshot.withoutReadObservation { TransformOrigin(1f, (place + 1f) / 2f) } }
          Box(Modifier.offset { at(menuH) }.onSizeChanged { if (it.height > 0) menuH = it.height }) {
            androidx.compose.animation.AnimatedVisibility(open,
                enter = if (anim) androidx.compose.animation.fadeIn(tween(180)) +
                    androidx.compose.animation.scaleIn(tween(220, easing = androidx.compose.animation.core.FastOutSlowInEasing), initialScale = 0.92f, transformOrigin = from)
                    else androidx.compose.animation.EnterTransition.None,
                exit = if (anim) androidx.compose.animation.fadeOut(tween(280)) +
                    androidx.compose.animation.scaleOut(tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing), targetScale = 0.92f, transformOrigin = from)
                    else androidx.compose.animation.ExitTransition.None) {
                fun shut(act: () -> Unit): () -> Unit = { setOpen(false); act() }
                val keys = ArrayList<MapKey>()
                if ("compass" !in hidden) keys.add(MapKey(L.t("North up"), null, active = engine.northUp, compass = true) { engine.toggleNorthUp() })
                keys.add(MapKey(L.t("Layers"), Glyphs.layers, active = optionsOpen, act = shut(onOptions)))
                if ("sound" !in hidden) keys.add(MapKey(L.t("Sound"), soundIcon(engine.soundMode), tint = if (engine.soundMode == 2) Bad else null) { engine.cycleSound() })
                if (!home && "routes" !in hidden) keys.add(MapKey(L.t("Routes"), Glyphs.routes, act = shut { engine.findAlternatives() }))
                if (!home && "clean" !in hidden) keys.add(MapKey(if (cleanView == 0) L.t("Full view") else L.t("Map only"),
                    if (cleanView == 0) Glyphs.eye else Glyphs.eyeOff, active = cleanView != 0, act = onClean))
                if (!home && "overview" !in hidden) keys.add(MapKey(L.t("Overview"), Glyphs.overview, act = shut { engine.overview() }))
                if (engine.simMode != 0) {
                    keys.add(MapKey(L.t("Demo") + " ${engine.simMode}×", Icons.Rounded.PlayArrow, active = true) { engine.cycleSimSpeed() })
                    keys.add(MapKey(L.t("Demo"), Icons.Rounded.SkipNext) { engine.skipTurn() })
                    keys.add(MapKey(L.t("End demo"), Icons.Rounded.Stop) { engine.stopSim() })
                } else if (engine.prefs.b(PreferenceKeys.DEMO, false) && !(engine.driving && engine.prefs.b(PreferenceKeys.DRIVESIMPLE, true)))
                    keys.add(MapKey(L.t("Demo"), Icons.Rounded.PlayArrow) { engine.cycleSim() })
                if (away) keys.add(MapKey(L.t("Re-centre"), Icons.Rounded.MyLocation, tint = c.accent) { engine.recenter(byUser = true) })
                if ("report" !in hidden) keys.add(MapKey(L.t("Report"), Icons.Rounded.Warning, tint = Warn, act = shut(onReport)))
                // (on the home screen the weather bar has them)
                if (!home) keys.add(MapKey(L.t("Settings"), BoldGlyphs.gear, act = shut(onSettings)))
                // the zoom you set with + and -, kept for every route; with nothing changed the same button takes it back out
                val changed = kotlin.math.abs(engine.zoomOffset) > 0.01
                val saved = engine.navZoom
                val save = if (home || engine.walk != null) null else {
                    val resets = !changed && saved != 0.0
                    MapKey(if (resets) L.t("Reset zoom") else L.t("Save zoom"), if (resets) Glyphs.reset else Glyphs.save,
                        tint = SavedInk) { engine.saveNavZoom() }
                }
                val closer = MapKey(L.t("Closer"), Glyphs.plus) { engine.zoom(1.0) }
                val further = MapKey(L.t("Further"), Glyphs.minus) { engine.zoom(-1.0) }
                val close = { setOpen(false) }
                when (style) {
                    "cookie" -> PillMenu(engine, keys + listOfNotNull(closer, further, save), ::tap, close)
                    "sheet" -> SheetMenu(engine, keys + listOfNotNull(save), closer, further, saved, ::tap, close)
                    else -> ColumnMenu(engine, keys, listOfNotNull(closer, further, save), ::tap, close)
                }
            }
          }
        }
    }
}

/**
 * Press and hold, then slide up or down. Everything after the hold is taken before the buttons see it, so letting go doesn't
 * also press one.
 */
internal fun Modifier.holdToSlide(onStart: () -> Unit, onEnd: () -> Unit, onSlide: (Float) -> Unit): Modifier = holdToDrag(onStart, onEnd) { onSlide(it.y) }

/** The same, any way. */
internal fun Modifier.holdToDrag(onStart: () -> Unit, onEnd: () -> Unit, onSlide: (androidx.compose.ui.geometry.Offset) -> Unit): Modifier = composed {
    val start by rememberUpdatedState(onStart)
    val end by rememberUpdatedState(onEnd)
    val slide by rememberUpdatedState(onSlide)
    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val held = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
            start()
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == held.id } ?: break
                    val by = change.positionChange()
                    change.consume()
                    if (!change.pressed) break
                    slide(by)
                }
            } finally { end() }
        }
    }
}

private val SavedInk = Color(0xFF6FE08F)
private val SavedFill = Color(0xFF213B37)

private fun segment(i: Int, n: Int) = RoundedCornerShape(
    topStart = if (i == 0) 28.dp else 8.dp, topEnd = if (i == 0) 28.dp else 8.dp,
    bottomStart = if (i == n - 1) 28.dp else 8.dp, bottomEnd = if (i == n - 1) 28.dp else 8.dp)

/** Design 1: a slim column of icons; zoom as its own group, Close as a round button underneath. */
@Composable
private fun ColumnMenu(engine: NavEngine, keys: List<MapKey>, zoom: List<MapKey>, tap: (() -> Unit) -> Unit, close: () -> Unit) {
    val c = LocalVw.current
    @Composable
    fun group(list: List<MapKey>) {
        list.forEachIndexed { i, k ->
            val green = k.tint == SavedInk
            Box(Modifier.size(width = 56.dp, height = 50.dp).pressClick { tap(k.act) }.panel(4.dp, segment(i, list.size), if (k.active) c.accent else if (green) SavedFill else c.surface), contentAlignment = Alignment.Center) {
                KeyFace(engine, k, if (k.active) c.onAccent else k.tint ?: c.text, 26.dp)
            }
        }
    }
    Column(Modifier.padding(end = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(3.dp)) { group(keys) }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { group(zoom) }
        Box(Modifier.size(56.dp).pressClick { close() }.panel(6.dp, CircleShape, Bad), contentAlignment = Alignment.Center) {
            Icon(Glyphs.close, L.t("Close"), tint = Color.White, modifier = Modifier.size(26.dp))
        }
    }
}

/** Design 2: pills with their names over a dimmed map, a wavy Close button underneath. */
@Composable
private fun PillMenu(engine: NavEngine, keys: List<MapKey>, tap: (() -> Unit) -> Unit, close: () -> Unit) {
    val c = LocalVw.current
    Column(Modifier.padding(end = 12.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (k in keys) {
                val green = k.tint == SavedInk
                val ink = if (k.active) c.onAccent else k.tint ?: c.text
                Row(Modifier.height(48.dp).pressClick { tap(k.act) }.panel(4.dp, CircleShape, if (k.active) c.accent else if (green) SavedFill else c.surface)
                    .padding(start = 16.dp, end = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    KeyFace(engine, k, ink, 24.dp)
                    Text(k.label, color = ink, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
                        modifier = Modifier.padding(start = 10.dp))
                }
            }
        }
        Box(Modifier.size(64.dp).clip(Cookie).background(Bad).clickable { close() }, contentAlignment = Alignment.Center) {
            Icon(Glyphs.close, L.t("Close"), tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}

/** Design 3: a sheet from the right edge with large tiles, and zoom along the bottom. */
@Composable
private fun SheetMenu(engine: NavEngine, keys: List<MapKey>, closer: MapKey, further: MapKey, saved: Double,
                      tap: (() -> Unit) -> Unit, close: () -> Unit) {
    val c = LocalVw.current
    Column(Modifier.width(214.dp).panel(10.dp, RoundedCornerShape(topStart = 32.dp, bottomStart = 32.dp), c.surface)
        .padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 8.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(L.t("Map"), color = c.text, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, modifier = Modifier.weight(1f))
            Box(Modifier.size(44.dp).clip(CircleShape).background(Bad).clickable { close() }, contentAlignment = Alignment.Center) {
                Icon(Glyphs.close, L.t("Close"), tint = Color.White, modifier = Modifier.size(22.dp))
            }
        }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (row in keys.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (k in row) {
                    val green = k.tint == SavedInk
                    val ink = if (k.active) c.onAccent else k.tint ?: c.text
                    Column(Modifier.size(width = 95.dp, height = 82.dp).pressClick { tap(k.act) }.clip(RoundedCornerShape(if (k.active) 32.dp else 18.dp))
                        .background(if (k.active) c.accent else if (green) SavedFill else c.tile).padding(horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        KeyFace(engine, k, ink, 30.dp)
                        Text(k.label, color = ink, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for ((i, k) in listOf(further, closer).withIndex()) {
                val shape = if (i == 0) RoundedCornerShape(32.dp, 8.dp, 8.dp, 32.dp) else RoundedCornerShape(8.dp, 32.dp, 32.dp, 8.dp)
                Box(Modifier.size(width = 95.dp, height = 64.dp).clip(shape).background(c.tile).clickable { tap(k.act) },
                    contentAlignment = Alignment.Center) { Icon(k.icon!!, k.label, tint = c.text, modifier = Modifier.size(32.dp)) }
            }
        }
        if (saved != 0.0) Text(L.t("Saved zoom") + ": " + zoomText(saved), color = c.sub, fontSize = 12.sp, maxLines = 1,
            modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

/** The opened map menu in design [style], for the settings. */
@Composable
internal fun MapKeysSample(engine: NavEngine, style: String) {
    val c = LocalVw.current
    val keys = remember(L.locale) { listOf(MapKey(L.t("Compass"), null, compass = true, act = {}), MapKey(L.t("Map"), Glyphs.layers, active = true, act = {}), MapKey(L.t("Report"), Icons.Rounded.Warning, tint = Color(0xFFFFB020), act = {}),
        MapKey(L.t("Overview"), Glyphs.overview, act = {})) }
    val plus = MapKey("+", Glyphs.plus, act = {}); val minus = MapKey("−", Glyphs.minus, act = {})
    when (style) {
        "cookie" -> PillMenu(engine, keys, {}, {})
        "sheet" -> SheetMenu(engine, keys, plus, minus, 0.0, {}, {})
        "stock" -> Column(Modifier.panel(6.dp, RoundedCornerShape(26.dp), c.surface), horizontalAlignment = Alignment.CenterHorizontally) {
            for (k in keys + plus + minus) Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) { KeyFace(engine, k, k.tint ?: c.text, 24.dp) }
        }
        else -> ColumnMenu(engine, keys, listOf(plus, minus), {}, {})
    }
}
