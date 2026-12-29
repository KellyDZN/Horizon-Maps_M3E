package com.headunit.launcher.ui

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.CustomLook
import com.headunit.launcher.Hsl
import com.headunit.launcher.L
import com.headunit.launcher.Prefs
import com.headunit.launcher.ThemePreset
import com.headunit.launcher.ThemePresets
import kotlin.math.roundToInt
import kotlin.random.Random
import kotlinx.coroutines.launch

/*
 * One colour for the whole app, and for the map by night (ThemePreset.kt): the two rows of pictures to pick from, and the page with
 * three sliders for making one of your own.
 */

/** What a preset is called on the screen. */
internal fun ThemePreset.label(): String = if (own) name else if (dark) L.t("Dark {0}", L.t(name)) else L.t(name)

/** The page for making a preset: open over the settings while [open] holds one to start from (an id of "" for a new one). */
internal object PresetEditor {
    var open by mutableStateOf<ThemePreset?>(null)
    /** Opened from the map's row: the map takes the colours when they're saved, otherwise the app does. */
    var forMap = false
    /** Of the map: its colours by day. */
    var forDay = false
    /** The page's own background, for the strips behind Android's bars; null while it's closed. */
    var page by mutableStateOf<Color?>(null)

    fun new(prefs: Prefs, map: Boolean, day: Boolean) {
        val now = (if (day) ThemePresets.currentDay(prefs) else if (map) ThemePresets.currentMap(prefs) else null) ?: ThemePresets.current(prefs)
        forMap = map; forDay = day
        open = ThemePreset("", "", now.hue, now.sat, now.light, now.dark)
    }
    fun change(p: ThemePreset, map: Boolean) { forMap = map; open = p }
}

// ------------------------------------------------------------------ the pictures

private fun hexColour(s: String?): Color = try { Color(android.graphics.Color.parseColor(s ?: "#808080")) } catch (_: Exception) { Color.Gray }

/** The colours of a map, ready to draw with. */
internal class MapInk(s: CustomLook.Spec) {
    val land = hexColour(s.colours["land"]); val water = hexColour(s.colours["water"]); val green = hexColour(s.colours["green"])
    val roads = hexColour(s.colours["roads"]); val main = hexColour(s.colours["main"]); val buildings = hexColour(s.colours["buildings"])
    val route = hexColour(s.route)
    val all get() = listOf(land, green, water, roads, main, route)
}

/** A bit of town in the map's colours, with a route through it. [u] is one dp of the picture. */
private fun DrawScope.town(m: MapInk, u: Float) {
    val w = size.width; val h = size.height
    fun line(color: Color, wide: Float, vararg p: Pair<Float, Float>) {
        val path = Path().apply { moveTo(p[0].first * w, p[0].second * h); for (q in p.drop(1)) lineTo(q.first * w, q.second * h) }
        drawPath(path, color, style = Stroke(wide * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    drawRect(m.land)
    drawPath(Path().apply { moveTo(0f, h * 0.30f); cubicTo(w * 0.16f, h * 0.27f, w * 0.24f, h * 0.36f, w * 0.20f, h * 0.48f); cubicTo(w * 0.16f, h * 0.60f, w * 0.06f, h * 0.60f, 0f, h * 0.62f); close() }, m.green)
    drawRoundRect(m.green, Offset(w * 0.62f, h * 0.66f), Size(w * 0.26f, h * 0.16f), CornerRadius(14 * u))
    line(m.water, 34f, -0.05f to 0.94f, 0.22f to 0.84f, 0.5f to 0.90f, 0.76f to 0.98f, 1.05f to 0.93f)
    for ((x, y) in listOf(0.30f to 0.20f, 0.40f to 0.20f, 0.30f to 0.36f, 0.56f to 0.30f, 0.90f to 0.30f, 0.30f to 0.52f, 0.62f to 0.50f, 0.90f to 0.56f, 0.06f to 0.12f, 0.70f to 0.10f))
        drawRoundRect(m.buildings, Offset(x * w, y * h), Size(26 * u, 30 * u), CornerRadius(5 * u))
    line(m.roads, 9f, -0.05f to 0.24f, 0.45f to 0.28f, 1.05f to 0.20f)
    line(m.roads, 9f, 0.26f to -0.05f, 0.26f to 0.5f, 0.18f to 1.05f)
    line(m.roads, 9f, -0.05f to 0.68f, 0.5f to 0.64f, 1.05f to 0.62f)
    line(m.roads, 7f, 0.52f to 0.27f, 0.54f to 0.64f)
    line(m.main, 11f, 0.84f to -0.05f, 0.82f to 0.4f, 0.92f to 1.05f)
    line(androidx.compose.ui.graphics.lerp(m.route, Color.Black, 0.45f), 17f, 0.48f to 1.05f, 0.49f to 0.645f, 0.825f to 0.625f, 0.82f to 0.4f, 0.84f to -0.05f)
    if (m.route == LavaAccent) drawPath(Path().apply { moveTo(0.48f * w, 1.05f * h); lineTo(0.49f * w, 0.645f * h); lineTo(0.825f * w, 0.625f * h); lineTo(0.82f * w, 0.4f * h); lineTo(0.84f * w, -0.05f * h) },
        Brush.linearGradient(com.headunit.launcher.LavaTone.stops.map { Color(it) }, Offset(w * 0.45f, h * 0.95f), Offset(w * 0.85f, h * 0.05f)), style = Stroke(11.5f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    else line(m.route, 11.5f, 0.48f to 1.05f, 0.49f to 0.645f, 0.825f to 0.625f, 0.82f to 0.4f, 0.84f to -0.05f)
    val x = w * 0.488f; val y = h * 0.74f
    drawCircle(Color.White, 15 * u, Offset(x, y))
    drawPath(Path().apply { moveTo(x, y - 9 * u); lineTo(x + 7 * u, y + 7 * u); lineTo(x, y + 3.5f * u); lineTo(x - 7 * u, y + 7 * u); close() }, androidx.compose.ui.graphics.lerp(m.route, Color.Black, 0.35f))
}

/** The map in a preset's colours, filling the picture. */
@Composable
internal fun BoxScope.TownGround(ink: MapInk) { Canvas(Modifier.matchParentSize()) { town(ink, 1.dp.toPx()) } }

/** The screen while navigating, small: the turn, two map buttons, the speed and the trip, over the map. */
@Composable
private fun BoxScope.HudScene(v: Vw, ink: MapInk) {
    val edge = v.look?.takeIf { v.low }?.let { Color(it.edge) }
    fun card(round: Int, fill: Color = v.surface): Modifier = Modifier.background(if (edge != null && fill == v.surface) edge else fill, RoundedCornerShape(round.dp)).padding(if (edge != null && fill == v.surface) 1.5.dp else 0.dp).background(fill, RoundedCornerShape(round.dp))
    TownGround(ink)
    Row(Modifier.align(Alignment.TopCenter).padding(14.dp).fillMaxWidth().then(card(34)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).background(v.accent, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.TurnRight, null, tint = v.onAccent, modifier = Modifier.size(34.dp)) }
        Column(Modifier.padding(start = 13.dp).weight(1f)) { Words("300 m", 25.sp, v.text); Box(Modifier.padding(top = 4.dp).size(118.dp, 9.dp).background(v.sub.copy(alpha = 0.55f), CircleShape)) }
        Box(Modifier.size(54.dp, 40.dp).background(v.tile, RoundedCornerShape(16.dp)))
    }
    Column(Modifier.align(Alignment.CenterEnd).padding(end = 14.dp, top = 10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(50.dp).then(card(25)), contentAlignment = Alignment.Center) { Icon(BoldGlyphs.star, null, tint = v.text, modifier = Modifier.size(25.dp)) }
        Box(Modifier.size(50.dp).background(v.accent, RoundedCornerShape(18.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Layers, null, tint = v.onAccent, modifier = Modifier.size(25.dp)) }
    }
    Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
        Box(Modifier.padding(start = 14.dp, bottom = 12.dp).size(66.dp).then(card(33)), contentAlignment = Alignment.Center) { Words("52", 27.sp, v.text) }
        Box(Modifier.fillMaxWidth().background(edge ?: v.surface, RoundedCornerShape(34.dp, 34.dp, 0.dp, 0.dp)).padding(top = if (edge != null) 1.5.dp else 0.dp)) {
            Column(Modifier.fillMaxWidth().background(v.surface, RoundedCornerShape(34.dp, 34.dp, 0.dp, 0.dp)).padding(horizontal = 18.dp, vertical = 15.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Words("12:48", 28.sp, v.accent, Modifier.weight(1f)); Words("24 min", 17.sp, v.sub)
                }
                Row(Modifier.padding(top = 11.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    Box(Modifier.weight(1f).height(40.dp).background(v.tile, CircleShape))
                    Box(Modifier.size(78.dp, 40.dp).background(v.accent, CircleShape))
                }
            }
        }
    }
}

@Composable
private fun BoxScope.AppPicture(p: ThemePreset) {
    val map = LocalVw.current
    // (blue is the app as it is; by day the light presets show themselves as they are by day)
    val v = remember(p, map.dark) { (if (map.dark || p.dark) DarkVw else LightVw).let { if (p.plain) navVw(it).copy(onAccent = if (it.dark) Color(0xFF0C1C38) else Color.White) else presetVw(it, p) } }
    HudScene(v, remember(p) { MapInk(p.map) })
}

@Composable
private fun BoxScope.MapPicture(p: ThemePreset) {
    val ink = remember(p) { MapInk(p.map) }
    TownGround(ink)
    Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp).background(Color.Black.copy(alpha = 0.55f), CircleShape).padding(7.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (c in ink.all) Box(Modifier.size(22.dp).background(Color.White.copy(alpha = 0.25f), CircleShape).padding(1.5.dp).background(c, CircleShape))
    }
}

// ------------------------------------------------------------------ the rows in the settings

/** "Your own": the card in front of the presets that opens the page with the sliders. */
@Composable
private fun NewCard(room: SampleSize, onClick: () -> Unit) {
    val c = LocalVw.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        MorphBox(c.tile.copy(alpha = 0.5f), 24.dp, Modifier.padding(4.dp).size(room.cardW.dp, room.cardH.dp), onClick) { p ->
            Canvas(Modifier.fillMaxSize().padding(1.dp)) {
                drawRoundRect(c.accent, cornerRadius = CornerRadius(24.dp.toPx()), style = Stroke(2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 7.dp.toPx()))))
            }
            Box(Modifier.size(60.dp).background(c.accent, CircleShape), contentAlignment = Alignment.Center) { Icon(BoldGlyphs.plus, null, tint = accentInk(c), modifier = Modifier.size(30.dp).turning(p, 90f)) }
        }
        Box(Modifier.padding(top = 6.dp).height(28.dp), contentAlignment = Alignment.Center) { Words(L.t("Your own"), 13.5.sp, c.sub) }
    }
}

/** Under a row: what can be done with one of your own, the one held or the one in use. */
@Composable
private fun OwnRow(p: ThemePreset?, map: Boolean, prefs: Prefs, done: () -> Unit) {
    Box(Modifier.fillMaxWidth().then(if (AppLook.anim) Modifier.animateContentSize(spring(0.8f, 420f)) else Modifier)) {
        if (p != null) Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Words(p.name, 15.sp, LocalVw.current.text, Modifier.weight(1f).padding(start = 4.dp))
            SButton(L.t("Change")) { PresetEditor.change(p, map); done() }
            SButton(L.t("Delete"), danger = true) { ThemePresets.delete(prefs, p.id); done() }
        }
    }
}

@Composable
private fun PresetRow(prefs: Prefs, title: String, sub: String, now: String, map: Boolean, room: SampleSize, onPick: (ThemePreset) -> Unit, day: Boolean = false, picture: @Composable BoxScope.(ThemePreset) -> Unit) {
    val own = ThemePresets.own(prefs)
    // (the map: by day the normal ones, by night the nearly black ones; one of your own has both)
    val all = if (map) ThemePresets.sides(prefs, !day) else own + ThemePresets.builtIn
    var held by remember { mutableStateOf<String?>(null) }
    val pick: (String) -> Unit = { id -> held = null; all.firstOrNull { it.id == id }?.let(onPick) }
    SDesigns(title, listOf(sub, if (own.isEmpty()) "" else L.t("Press and hold one of your own to change or delete it")).filter { it.isNotEmpty() }.joinToString(". "), all.map { it.id to it.label() }, now, room, pick,
        first = { NewCard(room) { PresetEditor.new(prefs, map, day) } },
        onLong = { id -> held = id.takeIf { it.startsWith("own:") } },
        under = { OwnRow(own.firstOrNull { it.id == (held ?: now) }, map, prefs) { held = null } }) { id -> all.firstOrNull { it.id == id }?.let { picture(it) } }
}

/** The colours of the whole app. */
@Composable
internal fun AppPresets(prefs: Prefs) = PresetRow(prefs, L.t("App colours"), L.t("The whole app in one colour: cards, menus, buttons and search. The dark ones are nearly black"),
    ThemePresets.current(prefs).id, false, SampleSize(172, 197, 410, 470), { ThemePresets.pickApp(prefs, it) }) { AppPicture(it) }

/** The colours of the map by day: the normal presets, lighter than the nearly black ones for the night. */
@Composable
internal fun DayPresets(prefs: Prefs) { val now = ThemePresets.currentDay(prefs)?.id ?: ""
    PresetRow(prefs, L.t("Map colours by day"), "", now, true, SampleSize(150, 178, 300, 356),
        { PreviewLight.mode = "day"; ThemePresets.pickDay(prefs, it) }, day = true) { MapPicture(it) } }

/** The colours of the map by night. */
@Composable
internal fun MapPresets(prefs: Prefs) = PresetRow(prefs, L.t("Map colours by night"), L.t("The night map in one colour. Each part can still be changed under Custom colours"),
    ThemePresets.currentMap(prefs)?.id ?: "", true, SampleSize(150, 178, 300, 356), { PreviewLight.mode = "night"; ThemePresets.pickMap(prefs, it) }) { MapPicture(it) }

// ------------------------------------------------------------------ making one

/**
 * Three sliders (hue, saturation, brightness) and normal or dark: the app's and the map's colours are worked out from them as they
 * move (ThemePreset), shown in the picture at the top and on this page itself. Nothing is kept until Save.
 */
@Composable
internal fun PresetCreator(prefs: Prefs, from: ThemePreset) {
    val scope = rememberCoroutineScope()
    var hue by remember { mutableFloatStateOf(from.hue.toFloat()) }
    var sat by remember { mutableFloatStateOf(from.sat.toFloat()) }
    var light by remember { mutableFloatStateOf(from.light.toFloat()) }
    var dark by remember { mutableStateOf(from.dark) }
    var name by remember { mutableStateOf(from.name) }
    val p = remember(hue.roundToInt(), sat.roundToInt(), light.roundToInt(), dark) { ThemePreset("own:0", "", hue.roundToInt(), sat.roundToInt(), light.roundToInt(), dark) }
    val hud = remember(p) { presetVw(DarkVw, p) }
    val v = remember(hud) { settingsVw(hud) }
    val ink = remember(p) { MapInk(p.map) }

    val shown = remember { Animatable(if (AppLook.anim) 0f else 1f) }
    var leaving by remember { mutableStateOf(false) }
    fun close() {
        if (leaving) return
        leaving = true
        scope.launch { if (AppLook.anim) shown.animateTo(0f, tween(190)); PresetEditor.page = null; PresetEditor.open = null }
    }
    LaunchedEffect(Unit) { shown.animateTo(1f, spring(0.78f, 380f)) }
    val back = rememberBackProgress(!leaving) { close() }
    SideEffect { if (!leaving) PresetEditor.page = v.bg }
    DisposableEffect(Unit) { onDispose { PresetEditor.page = null; PresetEditor.open = null } }

    fun save() {
        val fallback = L.t("My theme")
        val called = name.trim().take(24).ifEmpty { ThemePresets.own(prefs).map { it.name }.let { taken -> if (fallback !in taken) fallback else (2..99).map { "$fallback $it" }.firstOrNull { it !in taken } ?: fallback } }
        val made = p.copy(id = from.id.ifEmpty { "own:" + System.currentTimeMillis() }, name = called)
        ThemePresets.save(prefs, made)
        if (from.id.isEmpty()) { if (PresetEditor.forDay) { PreviewLight.mode = "day"; ThemePresets.pickDay(prefs, made) } else if (PresetEditor.forMap) { PreviewLight.mode = "night"; ThemePresets.pickMap(prefs, made) } else ThemePresets.pickApp(prefs, made) }
        close()
    }

    CompositionLocalProvider(LocalVw provides v, LocalMapVw provides hud, LocalPageLook provides null, LocalFork provides false) {
        BoxWithConstraints(Modifier.fillMaxSize().backShrink(back).graphicsLayer {
            val s = shown.value; alpha = s.coerceIn(0f, 1f); translationY = (1f - s) * 70.dp.toPx(); val k = 0.94f + 0.06f * s; scaleX = k; scaleY = k
        }.background(v.bg).pointerInput(Unit) { detectTapGestures { } }) {
            val wide = maxWidth > maxHeight && maxWidth > 560.dp
            Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    MorphBox(v.accent, 28.dp, Modifier.size(60.dp, 56.dp), { close() }) { Icon(Icons.Rounded.ArrowBack, L.t("Back"), tint = v.onAccent, modifier = Modifier.size(27.dp).turning(it, -20f)) }
                    Words(L.t("Your own colours"), 23.sp, v.text, Modifier.weight(1f).padding(horizontal = 13.dp))
                    val roll = remember { Animatable(0f) }
                    MorphBox(v.panel, 20.dp, Modifier.size(56.dp), {
                        val h0 = hue; val s0 = sat; val b0 = light
                        val h1 = Random.nextInt(0, 360).toFloat(); val s1 = Random.nextInt(45, 96).toFloat(); val b1 = Random.nextInt(35, 71).toFloat()
                        if (AppLook.anim) {
                            scope.launch { roll.snapTo(0f); roll.animateTo(360f, tween(620, easing = FastOutSlowInEasing)) }
                            scope.launch { animate(0f, 1f, animationSpec = tween(520, easing = FastOutSlowInEasing)) { t, _ -> hue = h0 + (h1 - h0) * t; sat = s0 + (s1 - s0) * t; light = b0 + (b1 - b0) * t } }
                        } else { hue = h1; sat = s1; light = b1 }
                    }) { Icon(Icons.Rounded.Casino, L.t("Random colours"), tint = v.accent, modifier = Modifier.size(28.dp).graphicsLayer { rotationZ = roll.value }) }
                }
                val controls: @Composable () -> Unit = {
                    Palette(hud, ink)
                    Box(Modifier.padding(top = 12.dp)) { Joined(listOf("n" to L.t("Normal"), "d" to L.t("Dark")), if (dark) "d" else "n") { dark = it == "d" } }
                    Slide(L.t("Hue"), "${hue.roundToInt()}°", hue, 0f..360f, remember { Brush.horizontalGradient((0..12).map { Color(Hsl.of(it * 30.0, 0.75, 0.62)) }) }) { hue = it }
                    Slide(L.t("Saturation"), "${sat.roundToInt()} %", sat, 0f..100f, remember(p.hue) { Brush.horizontalGradient(listOf(Color(Hsl.of(p.hue.toDouble(), 0.04, 0.55)), Color(Hsl.of(p.hue.toDouble(), 0.85, 0.62)))) }) { sat = it }
                    Slide(L.t("Brightness"), "${light.roundToInt()} %", light, 0f..100f, remember(p.hue, p.sat) { Brush.horizontalGradient(listOf(0.22, 0.52, 0.82).map { Color(Hsl.of(p.hue.toDouble(), 0.6 * p.sat / 70.0, it)) }) }) { light = it }
                    Column(Modifier.fillMaxWidth().padding(top = 14.dp).background(v.panel, RoundedCornerShape(28.dp)).padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Words(L.t("Name (optional)"), 15.sp, v.text, Modifier.padding(start = 2.dp, bottom = 8.dp))
                        SField(name, { name = it.take(24) }, L.t("My theme"), false, false, width = 460.dp, fill = true)
                    }
                    MorphBox(v.accent, 32.dp, Modifier.padding(top = 12.dp, bottom = 22.dp).fillMaxWidth().height(62.dp), { save() }) { Words(L.t("Save"), 19.sp, v.onAccent) }
                }
                if (wide) Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Preview(hud, ink, Modifier.weight(0.42f).fillMaxHeight().padding(bottom = 14.dp))
                    Column(Modifier.weight(0.58f).fillMaxHeight().imePadding().verticalScroll(rememberScrollState())) { controls() }
                } else {
                    // (the picture stays where it is while the rest scrolls under it)
                    Preview(hud, ink, Modifier.fillMaxWidth().height((this@BoxWithConstraints.maxHeight * 0.36f).coerceIn(150.dp, 330.dp)))
                    Column(Modifier.fillMaxWidth().weight(1f).imePadding().verticalScroll(rememberScrollState()).padding(top = 12.dp)) { controls() }
                }
            }
        }
    }
}

/** The picture at the top of the page: the map with the navigation screen's cards on it, as large as fits. */
@Composable
private fun Preview(hud: Vw, ink: MapInk, modifier: Modifier) {
    BoxWithConstraints(modifier.clip(RoundedCornerShape(32.dp)).background(ink.land).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        val d = LocalDensity.current
        // (at least this much room for the cards, whatever the shape of the picture)
        val k = minOf(maxWidth / 380.dp, maxHeight / 410.dp)
        CompositionLocalProvider(LocalVw provides hud, LocalDensity provides Density(d.density * k, 1f)) {
            Box(Modifier.requiredSize((maxWidth / k), (maxHeight / k))) { HudScene(hud, ink) }
        }
    }
}

/** What the colours come out as: the app's on the left, the map's on the right. */
@Composable
private fun Palette(hud: Vw, ink: MapInk) {
    val cols = listOf(hud.accent, hud.surface, hud.tile) + ink.all
    Row(Modifier.fillMaxWidth().height(40.dp).clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        cols.forEachIndexed { i, c ->
            val a = if (i == 0 || i == 3) 20.dp else 7.dp; val b = if (i == 2 || i == cols.lastIndex) 20.dp else 7.dp
            val s = RoundedCornerShape(a, b, b, a)
            Box(Modifier.padding(start = if (i == 3) 8.dp else 0.dp).weight(1f).fillMaxHeight().background(Color.White.copy(alpha = 0.16f), s).padding(1.dp).background(c, s))
        }
    }
}

@Composable
private fun Slide(title: String, figure: String, value: Float, range: ClosedFloatingPointRange<Float>, brush: Brush, onChange: (Float) -> Unit) {
    val v = LocalVw.current
    val src = remember { MutableInteractionSource() }
    Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Words(title, 16.sp, v.text, Modifier.weight(1f)); SliderFigure(figure, src.held())
    }
    ThickSlider(value.coerceIn(range.start, range.endInclusive), range, 0, src, onChange, brush = brush) { }
}
