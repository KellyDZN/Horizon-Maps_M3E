package com.headunit.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.FunRoutes
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Piece
import com.headunit.launcher.PieceSet
import com.headunit.launcher.Prefs
import com.headunit.launcher.RoadPart
import com.headunit.launcher.Route
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max

/*
 * Scenic country roads on the route choice: the switch above the routes with its options behind it, and on every route its points for
 * driving fun as a ring and its kinds of road as a coloured strip.
 */

private val FunGreen = Color(0xFF5FE0A0)
private val FunTown = Color(0xFFFFB020)
private val FunMotorway = Color(0xFF6AA5FF)

/** The green of the scenic roads, dark enough to read on a light card. */
@Composable
internal fun funInk(): Color = FunGreen.read()

private fun joyText(v: Double) = if (v >= 9.95) "10" else String.format(L.locale, "%.1f", v)

/** "7,5" or "8": half minutes as minutes. */
private fun minutes(half: Int) = if (half % 2 == 0) "${half / 2}" else String.format(L.locale, "%.1f", half / 2.0)

/** What's inside slides open and shut. */
@Composable
internal fun Reveal(open: Boolean, content: @Composable () -> Unit) {
    if (!AppLook.anim) { if (open) content(); return }
    AnimatedVisibility(open, enter = expandVertically(spring(0.86f, 380f)) + fadeIn(tween(220, 60)), exit = shrinkVertically(spring(1f, 480f)) + fadeOut(tween(120))) { content() }
}

/** Glides to its new place when the order of the things beside it changes. */
internal fun Modifier.glides(): Modifier = composed {
    val off = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val last = remember { arrayOf<Offset?>(null) }
    val scope = rememberCoroutineScope()
    onPlaced { p ->
        val at = p.positionInParent()
        val was = last[0]
        last[0] = at
        if (was != null && AppLook.anim && (abs(was.x - at.x) > 2f || abs(was.y - at.y) > 2f)) scope.launch(start = CoroutineStart.UNDISPATCHED) {
            off.snapTo(off.value + was - at)
            off.animateTo(Offset.Zero, spring(0.8f, 320f))
        }
    }.graphicsLayer { translationX = off.value.x; translationY = off.value.y }
}

/** The points of route [r] in a ring that fills up to them; nothing when they aren't known. */
@Composable
internal fun JoyRing(r: Route, size: Dp, modifier: Modifier = Modifier) {
    if (r.joy < 0.0) return
    val c = LocalVw.current
    val joy = r.joy
    val at = remember(r) { Animatable(if (AppLook.anim) 0f else joy.toFloat()) }
    LaunchedEffect(r, joy) { if (AppLook.anim) at.animateTo(joy.toFloat(), tween(900, 120, FastOutSlowInEasing)) else at.snapTo(joy.toFloat()) }
    // (the number counts up in steps, so only it is written again, not on every frame)
    val shown by remember(r, joy) { derivedStateOf { if (abs(at.value - joy) < 0.05) joy else Math.round(at.value * 5) / 5.0 } }
    val tint = if (joy >= 6.0) FunGreen else FunTown
    val ink = tint.read()
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.width * 0.105f
            val box = Size(this.size.width - w, this.size.height - w); val o = Offset(w / 2, w / 2)
            drawArc(ink.copy(alpha = 0.2f), 0f, 360f, false, o, box, style = Stroke(w))
            if (at.value > 0.05f) drawArc(ink, -90f, 36f * at.value.coerceIn(0f, 10f), false, o, box, style = Stroke(w, cap = StrokeCap.Round))
        }
        Words(joyText(shown), (size.value * 0.34f).sp, if (c.surface.luminance() > 0.5f) c.text else ink)
    }
}

/** The way as a strip: green open country road, orange towns, blue motorway. It grows from the start to the destination. */
@Composable
internal fun JoyStrip(r: Route, modifier: Modifier = Modifier, height: Dp = 7.dp) {
    val runs = remember(r) { FunRoutes.strip(r.parts, r.len) }
    if (runs.isEmpty()) return
    val grow = remember(r) { Animatable(if (AppLook.anim) 0f else 1f) }
    LaunchedEffect(r) { grow.animateTo(1f, tween(750, 80, FastOutSlowInEasing)) }
    val land = funInk(); val town = FunTown.read(); val fast = FunMotorway.read()
    Canvas(modifier.fillMaxWidth().height(height)) {
        val gap = 2.dp.toPx(); val round = CornerRadius(size.height / 2)
        val end = size.width * grow.value
        var x = 0f
        for ((kind, share) in runs) {
            val w = share * size.width
            val stop = minOf(x + w - gap, end)
            if (stop > x) drawRoundRect(if (kind == RoadPart.TOWN) town else if (kind == RoadPart.MOTORWAY) fast else land, Offset(x, 0f), Size(max(stop - x, 1f), size.height), round)
            x += w
            if (x >= end) break
        }
    }
}

/** The switch above the routes. A tap beside it opens the options under it. */
@Composable
internal fun FunRow(engine: NavEngine, open: Boolean, setOpen: (Boolean) -> Unit) {
    val c = LocalVw.current
    val prefs = engine.prefs
    val on = prefs.b(PreferenceKeys.FUN_ROUTES, false)
    val green = funInk()
    val base = c.surface.copy(alpha = 1f)
    val back by animateColorAsState(if (on) green.copy(alpha = 0.16f).compositeOver(base) else c.tile.compositeOver(base), tween(if (AppLook.anim) 260 else 0), label = "fun")
    val tint by animateColorAsState(if (on) green else c.sub, tween(if (AppLook.anim) 260 else 0), label = "funIcon")
    val turn = animateFloatAsState(if (open) 180f else 0f, if (AppLook.anim) spring(0.6f, 380f) else snap(), label = "funArrow")
    // (the hills hop when it's switched on)
    val hop = remember { Animatable(0f) }
    var was by remember { mutableStateOf(on) }
    LaunchedEffect(on) { if (on && !was && AppLook.anim) { hop.snapTo(1f); hop.animateTo(0f, spring(0.35f, 260f)) }; was = on }
    Column {
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(back).clickable { setOpen(!open) }.padding(start = 14.dp, end = 9.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(BoldGlyphs.hills, null, tint = tint, modifier = Modifier.size(25.dp).graphicsLayer { translationY = -6.dp.toPx() * hop.value; scaleX = 1f + 0.2f * hop.value; scaleY = 1f + 0.2f * hop.value })
            Column(Modifier.weight(1f).padding(horizontal = 10.dp), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                Words(L.t("Scenic country roads"), 15.5.sp, c.text)
                Words(if (engine.busy && on) L.t("Looking for other routes…") else if (on) L.t("max. +{0} min", minutes(prefs.i(PreferenceKeys.FUN_EXTRA, 15))) else L.t("Off"), 12.5.sp, c.sub)
            }
            Icon(BoldGlyphs.down, L.t("Settings"), tint = c.sub, modifier = Modifier.padding(end = 9.dp).size(21.dp).graphicsLayer { rotationZ = turn.value })
            CompositionLocalProvider(LocalVw provides c.copy(accent = green)) { SpringSwitch(on) { engine.setFunRoutes(it) } }
        }
        Reveal(open) {
            CompositionLocalProvider(LocalVw provides c.copy(accent = green)) { Box(Modifier.padding(top = 9.dp).clipToBounds()) { SGroup { FunSettings(prefs, false) } } }
        }
    }
    // the trip is planned again a moment after the last change to what's looked for
    val looked = listOf(prefs.i(PreferenceKeys.FUN_EXTRA, 15), prefs.s(PreferenceKeys.FUN_TOWNS, "strong"), prefs.b(PreferenceKeys.FUN_SMALL, true), prefs.b(PreferenceKeys.FUN_LONG, true))
    val planned = remember { arrayOf<Any>(looked) }
    LaunchedEffect(looked, on) {
        if (planned[0] == looked) return@LaunchedEffect
        delay(900)
        while (engine.busy) delay(200)
        planned[0] = looked
        if (on) engine.replanFun()
    }
}

/** What to look for on scenic routes: on the route choice, and in the settings (there with its own switch, [all]). */
@Composable
internal fun FunSettings(prefs: Prefs, all: Boolean) {
    if (all) SToggle(prefs, L.t("Scenic country roads"), PreferenceKeys.FUN_ROUTES, false, L.t("The route with the most driving fun is picked first"))
    Segment {
        val saved = prefs.i(PreferenceKeys.FUN_EXTRA, 15).coerceIn(2, 40).toFloat()
        var v by remember(saved) { mutableFloatStateOf(saved) }
        val src = remember { MutableInteractionSource() }
        val held = src.held()
        Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
            SItem(L.t("May take longer"), L.t("For the whole trip, not for each town")) { SliderFigure(minutes(Math.round(v)) + " min", held) }
            ThickSlider(v, 2f..40f, 0, src, { v = Math.round(it).toFloat() }) { prefs.put(PreferenceKeys.FUN_EXTRA, Math.round(v)) }
        }
    }
    SChoice(L.t("Avoid towns"), listOf("little" to L.t("A little"), "medium" to L.t("Moderately"), "strong" to L.t("Strongly")), prefs.s(PreferenceKeys.FUN_TOWNS, "strong"), L.t("Counts how long they are, and 30 zones most")) { prefs.put(PreferenceKeys.FUN_TOWNS, it) }
    SToggle(prefs, L.t("Small country roads"), PreferenceKeys.FUN_SMALL, true, L.t("Narrow, winding roads count more"))
    SToggle(prefs, L.t("On long trips too"), PreferenceKeys.FUN_LONG, true, L.t("Looks for nicer stretches near the start and the end; the motorway stays"))
    SToggle(prefs, L.t("Show points"), PreferenceKeys.FUN_POINTS, true, L.t("Driving fun from 0 to 10 and the kinds of road: green country road, orange town, blue motorway"))
}

/** Settings › Routes: the original app's own way of planning, or this version's additions, which are still being tried out. */
@Composable
internal fun RouteExtras(prefs: Prefs) {
    CompositionLocalProvider(LocalFork provides true) {
        val classic = prefs.b(PreferenceKeys.CLASSIC_ROUTES, false)
        SGroup { SToggle(prefs, L.t("Original route planning"), PreferenceKeys.CLASSIC_ROUTES, false, L.t("Routes and suggestions like in the original app")) }
        Reveal(!classic) {
            CompositionLocalProvider(LocalTrial provides true) {
                Column {
                    SGroup(L.t("Driving fun")) { FunSettings(prefs, true) }
                    SGroup(L.t("Swap stretches")) {
                        SToggle(prefs, L.t("Swap stretches"), PreferenceKeys.PIECES, true, L.t("Offers another way for just a part of the route"))
                        if (prefs.b(PreferenceKeys.PIECES, true)) {
                            SSlider(L.t("Longer per stretch"), prefs.i(PreferenceKeys.PIECES_MORE, 3).toFloat(), 1f..10f, " min", steps = 8, reset = 3f) { prefs.put(PreferenceKeys.PIECES_MORE, it) }
                            SChoice(L.t("How many"), listOf("1" to "1", "2" to "2", "3" to "3"), prefs.s(PreferenceKeys.PIECES_COUNT, "3")) { prefs.put(PreferenceKeys.PIECES_COUNT, it) }
                            SToggle(prefs, L.t("Only nicer ones"), PreferenceKeys.PIECES_NICER, false)
                            SToggle(prefs, L.t("While driving too"), PreferenceKeys.PIECES_DRIVE, true, L.t("Asks shortly before the turn-off"))
                        }
                    }
                }
            }
        }
    }
}

// ---- stretches to swap ----

private fun pieceMinutes(p: Piece) = p.minutes.let { if (it == 0) "±0 min" else if (it > 0) "+$it min" else "−${-it} min" }

/** What the map writes on a stretch: where it goes and how much longer it takes; green once it's in use. */
@Composable
internal fun pieceTags(engine: NavEngine): List<NavEngine.RouteTag> {
    val set = engine.pieceSet ?: return emptyList()
    val c = LocalVw.current
    val card = c.surface.copy(alpha = 1f)
    return remember(set, card) {
        set.list.mapIndexedNotNull { i, p ->
            val on = p in set.on
            // (written on its own way, also when that's the one being driven)
            val at = FunRoutes.point(p.route, (p.altFrom + p.altTo) / 2)
            NavEngine.RouteTag(100 + i, at, com.headunit.launcher.MapBinding.PinLook("tag", "", p.name + "  " + pieceMinutes(p), (if (on) FunGreen else card).toArgb(), (if (on) Color(0xFF07351F) else c.text).toArgb(), card.toArgb(), on), on)
        }
    }
}

/** The stretches under the routes: tap one to drive it the other way, again to go back. */
@Composable
internal fun PieceCards(engine: NavEngine) {
    val set = engine.pieceSet
    // (they stay while they fold away)
    val kept = remember { mutableStateOf<PieceSet?>(null) }
    if (set != null && set.list.isNotEmpty()) kept.value = set
    // (looked for and found nothing: said, so it isn't taken for a fault)
    Reveal(set != null && set.list.isEmpty()) { Words(L.t("No other way worth it for a part of this route"), 13.sp, LocalVw.current.sub, Modifier.padding(horizontal = 16.dp)) }
    Reveal(set != null && set.list.isNotEmpty()) {
        val s = kept.value ?: return@Reveal
        val c = LocalVw.current
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Words(L.t("Swap stretches"), 13.sp, c.sub, Modifier.weight(1f))
                if (engine.pieceBusy) Words("…", 13.sp, c.accent)
                else if (s.on.isNotEmpty()) Words(L.t("Reset"), 13.sp, c.accent, Modifier.clip(RoundedCornerShape(10.dp)).clickable { engine.resetPieces() }.padding(horizontal = 8.dp, vertical = 3.dp))
            }
            Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                s.list.forEachIndexed { i, p ->
                    val on = p in s.on
                    val green = funInk()
                    val anim = AppLook.anim
                    val back by animateColorAsState(if (on) green.copy(alpha = 0.2f).compositeOver(c.surface.copy(alpha = 1f)) else c.tile, tween(if (anim) 240 else 0), label = "piece")
                    val a = androidx.compose.animation.core.animateDpAsState(if (on || i == 0) 24.dp else 9.dp, if (anim) spring(0.6f, 420f) else snap(), label = "pieceA")
                    val b = androidx.compose.animation.core.animateDpAsState(if (on || i == s.list.size - 1) 24.dp else 9.dp, if (anim) spring(0.6f, 420f) else snap(), label = "pieceB")
                    val shape = RoundedCornerShape(a.value.coerceAtLeast(0.dp), b.value.coerceAtLeast(0.dp), b.value.coerceAtLeast(0.dp), a.value.coerceAtLeast(0.dp))
                    Row(Modifier.weight(1f).fillMaxHeight().clip(shape).background(back).then(if (on) Modifier.border(2.5.dp, green, shape) else Modifier).clickable { engine.tapPiece(i) }.padding(start = 14.dp, end = 9.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                            Words(L.t(when (p.where) { 0 -> "At the start"; 2 -> "At the end"; else -> "In the middle" }), 11.5.sp, if (on) green else c.sub)
                            Words(p.name, 15.sp, c.text)
                            Words(pieceMinutes(p), 13.5.sp, if (on) green else c.text)
                        }
                        // (three beside each other: no room for the rings)
                        if (s.list.size < 3 && p.joy >= 0.0 && engine.prefs.b(PreferenceKeys.FUN_POINTS, true)) JoyRing(remember(p) { Route(emptyList(), DoubleArray(0), emptyList(), 0.0, 0.0, 0.0).also { it.joy = p.joy } }, 40.dp, Modifier.padding(start = 6.dp))
                    }
                }
            }
        }
    }
}

/** While driving, shortly before a stretch parts from the route: take it, or stay. Left alone, it goes and the route stays. */
@Composable
internal fun PieceOffer(engine: NavEngine, modifier: Modifier) {
    val now = engine.pieceOffer
    val kept = remember { mutableStateOf<Piece?>(null) }
    if (now != null) kept.value = now
    val anim = AppLook.anim
    AnimatedVisibility(now != null, modifier,
        enter = if (anim) fadeIn(tween(200)) + androidx.compose.animation.slideInVertically(spring(0.75f, 380f)) { -it / 2 } else androidx.compose.animation.EnterTransition.None,
        exit = if (anim) fadeOut(tween(160)) + androidx.compose.animation.slideOutVertically(tween(200)) { -it / 2 } else androidx.compose.animation.ExitTransition.None) {
        val p = kept.value ?: return@AnimatedVisibility
        val c = LocalVw.current
        val green = funInk()
        Column(Modifier.fillMaxWidth().panel(8.dp, RoundedCornerShape(30.dp), c.surface).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(BoldGlyphs.route, null, tint = green, modifier = Modifier.size(30.dp))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy((-1).dp)) {
                    Words(p.name, 18.sp, c.text)
                    Words(pieceMinutes(p) + " · " + L.t("Another way ahead"), 13.5.sp, c.sub)
                }
                if (p.joy >= 0.0 && engine.prefs.b(PreferenceKeys.FUN_POINTS, true)) JoyRing(remember(p) { Route(emptyList(), DoubleArray(0), emptyList(), 0.0, 0.0, 0.0).also { it.joy = p.joy } }, 44.dp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MorphBox(c.tile, 25.dp, Modifier.weight(1f).height(52.dp), { engine.dropPieceOffer() }, endCorner = 10.dp) { Words(L.t("Keep"), 16.sp, c.text) }
                MorphBox(green, 10.dp, Modifier.weight(1.5f).height(52.dp), { engine.takePieceOffer() }, endCorner = 25.dp) { Words(L.t("Take this stretch"), 16.sp, if (green.luminance() > 0.35f) Color(0xFF07351F) else Color.White) }
            }
        }
    }
}
