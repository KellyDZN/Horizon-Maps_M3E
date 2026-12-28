package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springHud as spring
import com.headunit.launcher.ui.tweenHud as tween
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
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.State
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import kotlin.math.roundToInt

/*
 * The map menu as one slim pill at the side ("pillar"): the compass, and the menu button under it. Opened it grows sideways into a few
 * tiles ("grid"), or the button steps aside and a list comes down ("list"). Held and dragged it moves, to the other side as well.
 */

private const val PW = 63f; private const val PAD = 5.5f; private const val PH = 127f
/** The gap between the pill and what's under it, and the room Mapbox's logo takes there. */
private const val GAP = 8f; private const val LOGO = 22f
private const val BTN = 52f; private const val TOP = 70f; private const val LOW = 52f; private const val SP = 4.5f; private const val LIST = 198f

/** Where Mapbox's logo stands on the upright screen: "pill" under the pill, "bottom" in the middle, "top" under the turn card, or "off". */
internal fun logoPlace(prefs: com.headunit.launcher.Prefs) = prefs.s(PreferenceKeys.LOGO_PLACE, "pill")

/** [top] to [end]: the room for it, in pixels of the box it's in, which is [across] wide. [keys]: the buttons, in reading order. */
@Composable
internal fun MapPillar(engine: NavEngine, keys: List<MapKey>, open: Boolean, setOpen: (Boolean) -> Unit, touch: () -> Unit, top: Float, end: Float, across: Float, home: Boolean,
                       compass: Boolean, modifier: Modifier, hide: () -> Float, inset: Float? = null, placeKey: String = PreferenceKeys.KEYS_PLACE, away: (Float) -> Offset = { Offset.Zero }) {
    val dens = LocalDensity.current; val prefs = engine.prefs; val u = dens.density
    val right = prefs.s(PreferenceKeys.KEYS_SIDE, "right") != "left"
    val logo = logoPlace(prefs)
    val high = (PH + if (logo == "pill") LOGO else 0f) * u; val margin = inset ?: (14f * u)
    val perch = rememberPerch(prefs.i(placeKey, if (placeKey == PreferenceKeys.KEYS_PLACE) 0 else 500), placeKey, top, end, high)
    val fit = animateFloatAsState(((end - top) / high).coerceIn(0.66f, 1f), if (AppLook.anim) spring(0.8f, 200f) else snap(), label = "fit")
    var origin by remember { mutableStateOf(Offset.Zero) }
    val goal = perch.goal(); val x0 = if (right) across - margin - PW * u else margin
    SideEffect { val r = Rect(origin.x + x0, origin.y + goal, origin.x + x0 + PW * u, origin.y + goal + high); if (KeysSpot.rect != r) KeysSpot.rect = r; KeysSpot.menu = open }
    DisposableEffect(Unit) { onDispose { KeysSpot.rect = Rect.Zero; KeysSpot.menu = false } }
    LaunchedEffect(Unit) { androidx.compose.runtime.snapshotFlow { hide() > 0f || HudShow.away }.collect { if (it) setOpen(false) } }
    LaunchedEffect(KeysSpot.player) { if (KeysSpot.player) setOpen(false) }
    // (the logo switched off or put elsewhere: the map's own doesn't come out instead)
    DisposableEffect(Unit) { engine.map.brandPill(true); onDispose { engine.map.brandPill(false) } }
    val haptic = LocalHapticFeedback.current
    perch.Side(right, across - 2 * margin - PW * u)
    Box(modifier.fillMaxSize().onGloballyPositioned { val p = it.positionInRoot(); if (p != origin) origin = p }
        .graphicsLayer {
            // (out with the trip card or the start page, and to its side as the turn card opens)
            val o = away(perch.place); val f = hide(); val g = if (f <= 0f) 1f else smooth(1f - f * 2f); val v = HudShow.pill.value
            compositingStrategy = CompositingStrategy.ModulateAlpha
            alpha = g * (v * 2.2f).coerceIn(0f, 1f)
            scaleX = fit.value * (0.82f + 0.18f * g) * (0.7f + 0.3f * v); scaleY = scaleX
            transformOrigin = TransformOrigin(((x0 + if (right) PW * u else 0f) / size.width).coerceIn(0f, 1f), (perch.now() / size.height).coerceIn(0f, 1f))
            translationX = if (g <= 0f || v <= 0f) 9_999f else o.x + (if (right) 1f else -1f) * density * (84f * (1f - v) + 10f * (1f - g)); translationY = o.y - 14.dp.toPx() * (1f - g)
        }) {
        FixedSides {
            Scene(engine, keys, prefs.s(PreferenceKeys.KEYS_MENU, "grid") == "list", right, { x0 + perch.x.value + (if (perch.held) perch.pulled.x else 0f) }, { perch.now() }, top, end,
                across / u - 2 * margin / u, open, setOpen, touch, compass, perch.held, logo, Modifier.holdToDrag(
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

/** Put at a place that's read only while laying out, in pixels of the box it's in. */
private fun Modifier.put(r: () -> Rect): Modifier = layout { m, k ->
    val q = r(); val p = m.measure(Constraints.fixed(q.width.roundToInt().coerceAtLeast(0), q.height.roundToInt().coerceAtLeast(0)))
    layout(k.maxWidth, k.maxHeight) { p.place(q.left.roundToInt(), q.top.roundToInt()) }
}

/** The pill at [x], [y] with what it opens into; [room]: how wide that may get. */
@Composable
private fun BoxScope.Scene(engine: NavEngine, keys: List<MapKey>, list: Boolean, right: Boolean, x: () -> Float, y: () -> Float, top: Float, end: Float, room: Float, open: Boolean, setOpen: (Boolean) -> Unit,
                           touch: () -> Unit, compass: Boolean, held: Boolean, logo: String, handle: Modifier) {
    val c = LocalVw.current; val anim = AppLook.anim; val u = LocalDensity.current.density
    val go = animateFloatAsState(if (open) 1f else 0f, if (!anim) snap() else if (open) spring(0.74f, 230f) else spring(0.9f, 320f), label = "pillar")
    val lift = animateFloatAsState(if (held) 1f else 0f, if (anim) spring(0.6f, 400f) else snap(), label = "lift")
    val shown by remember { derivedStateOf { go.value > 0.02f } }
    val surface = c.surface.copy(alpha = 1f)
    val edge = presetEdge(c.surface) ?: if (AppLook.amoled && c.surface == Color.Black) AmoledEdge else lerp(surface, c.text, 0.1f)
    // ---- what's in the menu: the tiles, the report, and the zoom with what keeps it or takes it back in the middle
    val report = keys.firstOrNull { it.icon === MenuGlyphs.report }; val less = keys.firstOrNull { it.icon === MenuGlyphs.minus }; val more = keys.firstOrNull { it.icon === MenuGlyphs.plus }
    val keep = keys.firstOrNull { it.icon === MenuGlyphs.save || it.icon === MenuGlyphs.reset }
    val tiles = keys.filter { it !== report && it !== less && it !== more && it !== keep }
    val rows = if (tiles.size > 4) 2 else 1; val cols = maxOf(1, (tiles.size + rows - 1) / rows)
    val inner = minOf(maxOf(cols * 74f + SP * (cols - 1), 250f), room - PW - PAD)
    val wide = PAD + inner + PW; val tall = 2 * PAD + rows * (TOP + SP) + LOW
    val slim = 2 * PAD + (tiles.size + if (report != null) 1 else 0) * (LOW + SP) + LOW
    val listHigh = minOf(slim, (end - top) / u - PW - GAP - (if (logo == "pill" || logo == "off") LOGO else 0f)).coerceAtLeast(160f)
    // ---- where everything is, folded, open and in between
    fun kept(v: Float, h: Float) = v.coerceIn(minOf(top, maxOf(0f, end - h)), maxOf(top, end - h))
    val listTop = { kept(y() + (PH - PW - GAP - listHigh) / 2 * u, (PW + GAP + listHigh) * u) }
    val pill: () -> Rect = {
        val g = go.value; val px = x(); val py = y()
        if (list) { val t = py + (listTop() - py) * g; Rect(px, t, px + PW * u, t + (PH + (PW - PH) * g).coerceAtLeast(PW) * u) }
        else {
            val w = (PW + (wide - PW) * g).coerceAtLeast(PW) * u; val h = (PH + (tall - PH) * g).coerceAtLeast(PH) * u
            val t = if (g <= 0f) py else py + (kept(py - (tall - PH) / 2 * u, tall * u) - py) * g; val l = if (right) px + PW * u - w else px
            Rect(l, t, l + w, t + h)
        }
    }
    val button: () -> Rect = {
        val q = pill(); val g = go.value; val i = (PW - BTN) / 2 * u; val b = BTN * u; val left = if (right) q.right - PW * u + i else q.left + i; val low = q.bottom - PAD * u - b
        if (!list || g <= 0f) Rect(left, low, left + b, low + b)
        else {
            // (out of the pill to its side, growing to the size of the compass)
            val s = (BTN + (PW - BTN) * g) * u; val py = q.top + PH * u - PAD * u - b
            val l = left + ((if (right) q.left - GAP * u - PW * u else q.right + GAP * u) - left) * g; val t = py + (q.top - py) * g
            Rect(l, t, l + s, t + s)
        }
    }
    val under: () -> Float = { val q = pill(); if (list) q.bottom + (GAP + listHigh) * u * go.value.coerceIn(0f, 1f) else q.bottom }

    // ---- the list, out from under the compass
    if (list && shown) Box(Modifier.put { val q = pill(); val w = LIST * u; val l = if (right) q.right - w else q.left; Rect(l, q.top + (PW + GAP) * u, l + w, q.top + (PW + GAP + listHigh) * u) }
        .graphicsLayer { val g = go.value; alpha = (g * 1.5f - 0.2f).coerceIn(0f, 1f); scaleX = 0.7f + 0.3f * g; scaleY = 0.5f + 0.5f * g; transformOrigin = TransformOrigin(if (right) 0.84f else 0.16f, 0f) }
        .card(surface, edge)) {
        Column(Modifier.fillMaxSize().padding(PAD.dp), verticalArrangement = Arrangement.spacedBy(SP.dp)) {
            Column(Modifier.weight(1f).clip(RoundedCornerShape(23.dp, 23.dp, 9.dp, 9.dp)).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(SP.dp)) {
                (tiles + listOfNotNull(report)).forEachIndexed { i, k -> androidx.compose.runtime.key(k.short) {
                    val s = come(open, 30 + i * 26)
                    Row(Modifier.fillMaxWidth().height(LOW.dp).popped(s).pressClick { touch(); k.act() }.clip(RoundedCornerShape(9.dp)).background(tint(k, c, surface)).padding(horizontal = 17.dp),
                        Arrangement.spacedBy(15.dp), Alignment.CenterVertically) { Icon(k.icon!!, null, tint = ink(k, c), modifier = Modifier.size(27.dp)); DialText(k.short, 16f, ink(k, c)) }
                } }
            }
            if (less != null && more != null) Zoom(less, keep, more, touch, RoundedCornerShape(9.dp, 9.dp, 23.dp, 23.dp), Modifier.fillMaxWidth().height(LOW.dp).popped(come(open, 180)))
        }
    }

    // ---- the pill
    Box(Modifier.put(pill).graphicsLayer { val s = 1f + 0.05f * lift.value; scaleX = s; scaleY = s }.card(surface, edge)) {
        if (!list && shown) Column(Modifier.align(if (right) AbsoluteAlignment.TopRight else AbsoluteAlignment.TopLeft).layout { m, k ->
            // (from the side the pill is on, so nothing slides while it grows)
            val p = m.measure(Constraints.fixed((inner * density).roundToInt(), ((tall - 2 * PAD) * density).roundToInt()))
            layout(0, 0) { p.place((if (right) -(PW + inner) else PW).let { it * density }.roundToInt(), (PAD * density).roundToInt()) }
        }, verticalArrangement = Arrangement.spacedBy(SP.dp)) {
            val out = 23.dp; val small = 9.dp
            for (r in 0 until rows) Row(Modifier.fillMaxWidth().height(TOP.dp), horizontalArrangement = Arrangement.spacedBy(SP.dp)) {
                for (q in 0 until cols) { val i = r * cols + q; val k = tiles.getOrNull(i)
                    if (k != null) androidx.compose.runtime.key(k.short) {
                        val near = if (right) cols - 1 - q else q; val far = near == cols - 1
                        val s = come(open, 30 + near * 34 + r * 18)
                        val shape = if (r > 0 || !far) RoundedCornerShape(small) else if (right) RoundedCornerShape(out, small, small, small) else RoundedCornerShape(small, out, small, small)
                        Column(Modifier.weight(1f).fillMaxSize().popped(s).pressClick { touch(); k.act() }.clip(shape).background(tint(k, c, surface)), Arrangement.Center, Alignment.CenterHorizontally) {
                            Icon(k.icon!!, k.label, tint = ink(k, c), modifier = Modifier.size(29.dp))
                            Fitted(k.short, 13f, if (k.active || k.tint != null) ink(k, c) else lerp(c.text, c.sub, 0.25f), Modifier.padding(top = 5.dp, start = 3.dp, end = 3.dp))
                        }
                    }
                }
            }
            val zoom: @Composable (Modifier) -> Unit = { m -> if (less != null && more != null) Zoom(less, keep, more, touch, if (right) RoundedCornerShape(small, small, small, out) else RoundedCornerShape(small, small, out, small), m.popped(come(open, 90))) }
            Row(Modifier.fillMaxWidth().height(LOW.dp), horizontalArrangement = Arrangement.spacedBy(SP.dp)) {
                if (right) zoom(Modifier.weight(1f).height(LOW.dp))
                report?.let { k -> Row(Modifier.weight(1f).height(LOW.dp).popped(come(open, 60)).pressClick { touch(); k.act() }.clip(RoundedCornerShape(small)).background(tint(k, c, surface)), Arrangement.Center, Alignment.CenterVertically) {
                    Icon(k.icon!!, null, tint = ink(k, c), modifier = Modifier.size(25.dp)); Fitted(k.short, 15.5f, ink(k, c), Modifier.padding(start = 9.dp)) } }
                if (!right) zoom(Modifier.weight(1f).height(LOW.dp))
            }
        }
        if (compass) Box(Modifier.align(if (list) (if (right) AbsoluteAlignment.TopRight else AbsoluteAlignment.TopLeft) else if (right) AbsoluteAlignment.BottomRight else AbsoluteAlignment.BottomLeft).layout { m, _ ->
            // (over the button; alone in its circle once the button has stepped aside for the list)
            val over = PH - BTN - PAD; val h = if (list) over + (PW - over) * go.value.coerceIn(0f, 1f) else over
            val p = m.measure(Constraints.fixed((PW * density).roundToInt(), (h * density).roundToInt()))
            layout(p.width, p.height) { p.place(0, if (list) 0 else -((BTN + PAD) * density).roundToInt()) }
        }.then(handle).pressClick { touch(); engine.toggleNorthUp() }, contentAlignment = Alignment.Center) {
            Box(Modifier.graphicsLayer { rotationZ = HudShow.needle.value }) { CompassNeedle(engine, c.text, 40.dp) }
        }
    }

    // ---- the menu button
    Box(Modifier.put(button).then(handle).pressClick { setOpen(!open) }.graphicsLayer { shape = CircleShape; clip = true; if (list) shadowElevation = 8.dp.toPx() * go.value.coerceIn(0f, 1f) }
        .drawBehind { drawRect(lerp(c.sub.copy(alpha = 0.19f).compositeOver(surface), c.accent, go.value.coerceIn(0f, 1f))) }, contentAlignment = Alignment.Center) {
        Icon(MenuGlyphs.menu, if (open) null else L.t("More"), tint = c.text, modifier = Modifier.size(25.dp).graphicsLayer { val g = go.value.coerceIn(0f, 1f); alpha = (1f - 2f * g).coerceAtLeast(0f); rotationZ = 90f * g; scaleX = 1f - 0.4f * g; scaleY = scaleX })
        if (shown) Icon(MenuGlyphs.close, L.t("Close"), tint = c.onAccent, modifier = Modifier.size(25.dp).graphicsLayer { val g = go.value; alpha = (2f * g - 1f).coerceIn(0f, 1f); rotationZ = -90f * (1f - g); scaleX = 0.6f + 0.4f * g; scaleY = scaleX })
    }

    // ---- the drive is being shared live
    if (engine.live.on) Box(Modifier.put { val q = button(); val s = 19f * u; Rect(q.right - s * 0.82f, q.top - s * 0.18f, q.right + s * 0.18f, q.top + s * 0.82f) }.graphicsLayer { alpha = (1f - 2f * go.value).coerceIn(0f, 1f) }
        .background(surface, CircleShape).padding(3.dp).background(if (engine.live.failing) Warn else LiveInk, CircleShape))

    // ---- whose map it is
    if (logo == "pill") Brand(engine, Modifier.put { val px = x(); val b = under() + 5f * u; Rect(px, b, px + PW * u, b + (LOGO - 4f) * u) }.graphicsLayer { alpha = HudShow.brand.value })
    else if (logo == "off" && shown) Box(Modifier.put { val q = pill(); val w = 230f * u; val b = under() + 5f * u; val l = if (right) q.right - w else q.left; Rect(l, b, l + w, b + 20f * u) }
        .graphicsLayer { alpha = go.value.coerceIn(0f, 1f) }.credits(engine), contentAlignment = if (right) AbsoluteAlignment.CenterRight else AbsoluteAlignment.CenterLeft) {
        DialText("© Mapbox © OpenStreetMap", 12.5f, c.sub, Modifier.padding(horizontal = 6.dp), androidx.compose.ui.text.font.FontWeight.Bold)
    }
}

/** A card's ground: the pill's and the list's. */
private fun Modifier.card(surface: Color, edge: Color): Modifier = graphicsLayer { shape = RoundedCornerShape(31.5.dp); clip = true; shadowElevation = 10.dp.toPx() }.background(surface)
    .drawBehind { val w = 1.4.dp.toPx(); drawRoundRect(edge, Offset(w / 2, w / 2), Size(size.width - w, size.height - w), CornerRadius(31.5.dp.toPx() - w / 2), style = Stroke(w)) }

private fun tint(k: MapKey, c: Vw, surface: Color): Color = if (k.active) c.accent else if (k.icon === MenuGlyphs.report) Warn.copy(alpha = 0.18f).compositeOver(surface) else c.tile.compositeOver(surface)
private fun ink(k: MapKey, c: Vw): Color = if (k.active) c.onAccent else k.tint ?: c.text

/** Pops in [after] so many milliseconds once the menu opens. */
@Composable
private fun come(open: Boolean, after: Int): State<Float> {
    val anim = AppLook.anim; val still = LocalStill.current; val on = remember { Animatable(if (anim && !still) 0f else 1f) }
    LaunchedEffect(open) { if (!anim) on.snapTo(1f) else if (open) { kotlinx.coroutines.delay((after / Pace.hud).toLong()); on.animateTo(1f, spring(0.62f, 380f)) } else on.animateTo(0f, tween(130)) }
    return on.asState()
}
private fun Modifier.popped(s: State<Float>): Modifier = graphicsLayer { val v = s.value; alpha = (v * 1.4f).coerceIn(0f, 1f); scaleX = 0.6f + 0.4f * v; scaleY = scaleX }
/** A picture for the settings: open from the start. */
private val LocalStill = androidx.compose.runtime.compositionLocalOf { false }

/** A long word is drawn smaller rather than cut. */
@Composable
private fun Fitted(text: String, size: Float, color: Color, modifier: Modifier) = DialText(text, size, color, modifier.layout { m, k ->
    val p = m.measure(Constraints()); val most = k.maxWidth; val s = (most.toFloat() / p.width.coerceAtLeast(1)).coerceAtMost(1f); val w = minOf(p.width, most)
    layout(w, p.height) { p.placeWithLayer((w - p.width) / 2, 0) { scaleX = s; scaleY = s } }
})

/** Further and closer as one control, with keeping the zoom, or taking it back, between them. */
@Composable
private fun Zoom(less: MapKey, keep: MapKey?, more: MapKey, touch: () -> Unit, shape: Shape, modifier: Modifier) {
    val c = LocalVw.current; val ground = c.tile.compositeOver(c.surface.copy(alpha = 1f)); val key = c.sub.copy(alpha = 0.17f).compositeOver(ground)
    Row(modifier.clip(shape).background(ground).padding(5.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        for (k in listOf(less, keep, more)) {
            if (k == null) continue
            Box(Modifier.size(if (k === keep) 32.dp else 46.dp, 42.dp).pressClick { touch(); k.act() }.clip(RoundedCornerShape(21.dp)).background(if (k === keep) Color.Transparent else key), contentAlignment = Alignment.Center) {
                Icon(k.icon!!, k.label, tint = ink(k, c), modifier = Modifier.size(23.dp))
            }
        }
    }
}

@Composable
private fun Modifier.credits(engine: NavEngine): Modifier { val ctx = LocalContext.current; return clickable(remember { MutableInteractionSource() }, null) { engine.map.showCredits(ctx) } }

/** Mapbox's logo, theirs unchanged, on the map as it is; a tap opens the credits. */
@Composable
private fun Brand(engine: NavEngine, modifier: Modifier) {
    val ctx = LocalContext.current; val dark = LocalVw.current.dark
    val logo = remember { ctx.resources.getIdentifier("mapbox_logo_icon", "drawable", ctx.packageName) }
    if (logo == 0) return
    // (white, so on a light map it stands on a dark ground of its own)
    Box(modifier.credits(engine), contentAlignment = Alignment.Center) {
        Box(if (dark) Modifier else Modifier.clip(CircleShape).background(Color(0xB31F2133)).padding(horizontal = 4.dp, vertical = 2.dp)) { Image(painterResource(logo), "Mapbox", Modifier.width(if (dark) 57.dp else 50.dp), contentScale = ContentScale.FillWidth) }
    }
}

/** The logo at the bottom, between the round displays: a small pill of its own. */
@Composable
internal fun BrandBottom(engine: NavEngine, modifier: Modifier) {
    val ctx = LocalContext.current; val c = LocalVw.current
    val logo = remember { ctx.resources.getIdentifier("mapbox_logo_icon", "drawable", ctx.packageName) }
    if (logo == 0) return
    val s = c.surface.copy(alpha = 1f)
    Box(modifier.panel(5.dp, CircleShape, if (c.dark) s else Color(0xFF1F2133)).credits(engine).height(26.dp).padding(horizontal = 11.dp), contentAlignment = Alignment.Center) {
        Image(painterResource(logo), "Mapbox", Modifier.width(54.dp), contentScale = ContentScale.FillWidth)
    }
}

/** The pill in small, for the settings and the picture of the start page: [open] or folded, in a box as large as it needs. */
@Composable
internal fun MapPillarPicture(engine: NavEngine, keys: List<MapKey>, list: Boolean, open: Boolean, logo: String, wide: Dp, high: Dp) {
    val u = LocalDensity.current.density
    Box(Modifier.size(wide, high)) { FixedSides { androidx.compose.runtime.CompositionLocalProvider(LocalStill provides true) {
        val h = (PH + if (logo == "pill") LOGO else 0f) * u
        Scene(engine, keys, list, true, { (wide.value - PW) * u }, { (high.value * u - h) / 2 }, 0f, high.value * u, wide.value, open, {}, {}, true, false, logo, Modifier)
    } } }
}

@Composable
internal fun MapPillarFolded(engine: NavEngine) = MapPillarPicture(engine, emptyList(), false, false, "pill", PW.dp, (PH + LOGO).dp)
