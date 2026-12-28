package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.core.graphics.ColorUtils
import com.headunit.launcher.CustomLook
import com.headunit.launcher.ThemePresets
import kotlin.math.roundToInt

/*
 * The map's colours made by hand: each part of the map as a tile in its colour, the one tapped set with three sliders, and the sets of
 * colours kept under a name as pictures of the map.
 */

private fun paint(hex: String?): Color = try { Color(android.graphics.Color.parseColor(hex)) } catch (_: Exception) { Color.Gray }

/** [s] with what it leaves out filled in from the preset that's on, so it can be drawn. */
private fun whole(prefs: Prefs, s: CustomLook.Spec, night: Boolean): CustomLook.Spec {
    val b = ThemePresets.side(ThemePresets.current(prefs), night).map
    return CustomLook.Spec(b.colours + s.colours, s.route ?: b.route)
}

/** The colours kept under a name, as the map looks in them; a tap uses one. */
@Composable
internal fun SavedThemes(prefs: Prefs) {
    val list = CustomLook.saved(prefs); if (list.isEmpty()) return
    val night = prefs.s(PreferenceKeys.CUSTOM_NIGHT, ""); val day = prefs.s(PreferenceKeys.CUSTOM_DAY, "")
    val on = if (prefs.s(PreferenceKeys.MAP_COLOURS, "horizon") != "custom") null else list.firstOrNull { it.night == night && it.day == day }
    SGroup(null) {
        SDesigns(L.t("Your themes"), null, list.map { it.name to it.name }, on?.name.orEmpty(), SampleSize(150, 170, 250, 283), { n -> list.firstOrNull { it.name == n }?.let { CustomLook.use(prefs, it) } },
            under = if (on == null) null else { { Row(Modifier.fillMaxWidth().padding(top = 8.dp)) { Twice(L.t("Delete")) { CustomLook.delete(prefs, on.name) } } } }) { n ->
            list.firstOrNull { it.name == n }?.let { t -> TownGround(remember(t.night, t.day) { MapInk(whole(prefs, CustomLook.parse(t.night.ifBlank { t.day }), true)) }) }
        }
    }
}

/**
 * Changes are a draft: the map at the top of the page shows each as it's made, and nothing is kept until Save. Leaving without
 * saving puts the map back as it was.
 */
@Composable
internal fun OwnColours(prefs: Prefs, engine: NavEngine) {
    var open by rememberSaveable { mutableStateOf(false) }
    SGroup(null) { SItem(L.t("Custom colours"), L.t("Tap a part of the map and set its colour"), onClick = { open = !open }) { SpringSwitch(open) { open = it } } }
    Reveal(open) { Column { OwnBody(prefs, engine) } }
}

@Composable
private fun OwnBody(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current; val map = engine.map; val anim = AppLook.anim
    val savedDay = prefs.s(PreferenceKeys.CUSTOM_DAY, ""); val savedNight = prefs.s(PreferenceKeys.CUSTOM_NIGHT, ""); val savedW = prefs.i(PreferenceKeys.CUSTOM_ROUTE_W, 100)
    val base = prefs.s(PreferenceKeys.CUSTOM_BASE, "mapbox")
    var day by remember(savedDay) { mutableStateOf(CustomLook.parse(savedDay)) }; var dark by remember(savedNight) { mutableStateOf(CustomLook.parse(savedNight)) }
    var width by remember(savedW) { mutableIntStateOf(savedW) }
    fun js(s: CustomLook.Spec) = if (s.isEmpty) "" else s.toJson()
    val changed = js(day) != js(CustomLook.parse(savedDay)) || js(dark) != js(CustomLook.parse(savedNight)) || width != savedW
    var night by rememberSaveable { mutableStateOf(true) }
    // (the map shows the side being changed)
    DisposableEffect(night) { PreviewLight.mode = if (night) "night" else "day"; onDispose { PreviewLight.mode = "now" } }
    LaunchedEffect(day, dark, width) { if (changed) try { map.setCustom(true, js(day), js(dark), width) } catch (_: Exception) { } }
    DisposableEffect(Unit) { onDispose { try { map.setColours(prefs.s(PreferenceKeys.CUSTOM_BASE, "mapbox"))
        map.setCustom(prefs.s(PreferenceKeys.MAP_COLOURS, "horizon") == "custom", prefs.s(PreferenceKeys.CUSTOM_DAY, ""), prefs.s(PreferenceKeys.CUSTOM_NIGHT, ""), prefs.i(PreferenceKeys.CUSTOM_ROUTE_W, 100)) } catch (_: Exception) { } } }
    val spec = if (night) dark else day; val shown = whole(prefs, spec, night)
    var part by rememberSaveable { mutableStateOf("land") }
    fun put(v: String?) { val s = if (part == "route") spec.copy(route = v) else spec.copy(colours = if (v == null) spec.colours - part else spec.colours + (part to v)); if (night) dark = s else day = s }
    val names = listOf("land" to L.t("Ground"), "green" to L.t("Parks"), "water" to L.t("Water"), "buildings" to L.t("Buildings"), "roads" to L.t("Roads"), "main" to L.t("Main roads"), "route" to L.t("Route"))
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).background(c.surface2, RoundedCornerShape(28.dp)).padding(14.dp)) {
        Joined(listOf("day" to L.t("Day"), "night" to L.t("Night")), if (night) "night" else "day", mapOf("day" to BoldGlyphs.sun, "night" to BoldGlyphs.moon)) { night = it == "night" }
        for (row in names.chunked(4)) Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for ((k, n) in row) {
                val sel = k == part; val fill = paint(if (k == "route") shown.route else shown.colours[k])
                val corner by animateDpAsState(if (sel) 26.dp else 16.dp, if (anim) spring(0.55f, 420f) else snap(), label = "corner")
                val edge by animateColorAsState(if (sel) c.accent else c.sub.copy(alpha = 0.28f), tween(if (anim) 180 else 0), label = "edge")
                Column(Modifier.weight(1f).pressClick { part = k }, horizontalAlignment = Alignment.CenterHorizontally) {
                    val shape = RoundedCornerShape(corner.coerceAtLeast(0.dp))
                    Box(Modifier.fillMaxWidth().height(54.dp).background(fill, shape).border(if (sel) 3.dp else 1.5.dp, edge, shape))
                    Words(n, 12.5.sp, if (sel) c.text else c.sub, Modifier.padding(top = 4.dp), FontWeight.Bold)
                }
            }
            repeat(4 - row.size) { Box(Modifier.weight(1f)) }
        }
        key(part, night) { Picker(if (part == "route") shown.route else shown.colours[part], live = part != "route") { put(it) } }
        if (part == "route") { val src = remember { MutableInteractionSource() }; var w by remember(width) { mutableFloatStateOf(width.toFloat()) }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) { Words(L.t("Width"), 15.sp, c.text, Modifier.weight(1f)); SliderFigure("${w.roundToInt()} %", src.held()) }
            ThickSlider(w, 60f..180f, 0, src, { w = it }) { width = (w / 10f).roundToInt() * 10 } }
        val own = if (part == "route") spec.route != null else part in spec.colours
        if (own) Row(Modifier.padding(top = 10.dp)) { SButton(L.t("Reset")) { put(null) } }
    }
    var name by remember { mutableStateOf("") }
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).background(c.surface2, RoundedCornerShape(28.dp)).padding(14.dp), Arrangement.spacedBy(9.dp)) {
        Words(L.t("Name (optional)"), 15.sp, c.text)
        SField(name, { name = it.take(30) }, L.t("My theme"), width = 620.dp, fill = true)
        val ready = changed || name.isNotBlank()
        MorphBox(if (ready) c.accent else c.tile, 27.dp, Modifier.fillMaxWidth().height(54.dp), {
            if (ready) { prefs.put(PreferenceKeys.CUSTOM_BASE, base); prefs.put(PreferenceKeys.CUSTOM_DAY, js(day)); prefs.put(PreferenceKeys.CUSTOM_NIGHT, js(dark)); prefs.put(PreferenceKeys.CUSTOM_ROUTE_W, width)
                if (name.isNotBlank()) { CustomLook.saveCurrent(prefs, name); name = "" } }
        }) { Words(L.t("Save"), 17.sp, if (ready) accentInk(c) else c.sub) }
    }
}

/** Hue, saturation and brightness of one colour. [live]: told while a slider moves too, a few times a second. */
@Composable
private fun Picker(hex: String?, live: Boolean, set: (String) -> Unit) {
    val c = LocalVw.current
    val hsl = remember { FloatArray(3).also { ColorUtils.colorToHSL(try { android.graphics.Color.parseColor(hex) } catch (_: Exception) { android.graphics.Color.GRAY }, it) } }
    var h by remember { mutableFloatStateOf(hsl[0]) }; var s by remember { mutableFloatStateOf(hsl[1]) }; var l by remember { mutableFloatStateOf(hsl[2]) }
    val told = remember { longArrayOf(0L) }; val sent = remember { arrayOf(hex) }
    // (set back from outside: the sliders follow)
    LaunchedEffect(hex) { if (hex != sent[0] && hex != null) { ColorUtils.colorToHSL(android.graphics.Color.parseColor(hex), hsl); h = hsl[0]; s = hsl[1]; l = hsl[2]; sent[0] = hex } }
    fun tell(over: Boolean) { val now = android.os.SystemClock.elapsedRealtime(); if (!over && (!live || now - told[0] < 130L)) return
        told[0] = now; val v = CustomLook.hex(ColorUtils.HSLToColor(floatArrayOf(h, s, l))); sent[0] = v; set(v) }
    val full = Color.hsl(h.coerceIn(0f, 359.9f), s.coerceIn(0f, 1f), 0.5f)
    @Composable fun row(name: String, figure: String, v: Float, range: ClosedFloatingPointRange<Float>, brush: Brush, move: (Float) -> Unit) {
        val src = remember { MutableInteractionSource() }
        Row(Modifier.fillMaxWidth().padding(top = 7.dp), verticalAlignment = Alignment.CenterVertically) { Words(name, 15.sp, c.text, Modifier.weight(1f)); SliderFigure(figure, src.held()) }
        ThickSlider(v.coerceIn(range.start, range.endInclusive), range, 0, src, { move(it); tell(false) }, brush = brush) { tell(true) }
    }
    row(L.t("Hue"), "${h.roundToInt()}°", h, 0f..359f, remember { Brush.horizontalGradient((0..12).map { Color.hsl((it * 30f).coerceAtMost(359.9f), 0.8f, 0.55f) }) }) { h = it }
    row(L.t("Saturation"), "${(s * 100).roundToInt()} %", s, 0f..1f, Brush.horizontalGradient(listOf(Color.hsl(h.coerceIn(0f, 359.9f), 0f, 0.5f), Color.hsl(h.coerceIn(0f, 359.9f), 1f, 0.5f)))) { s = it }
    row(L.t("Brightness"), "${(l * 100).roundToInt()} %", l, 0f..1f, Brush.horizontalGradient(listOf(Color.Black, full, Color.White))) { l = it }
}
