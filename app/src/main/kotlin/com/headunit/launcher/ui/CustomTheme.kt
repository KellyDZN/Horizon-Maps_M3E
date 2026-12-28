package com.headunit.launcher.ui

import com.headunit.launcher.L

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springMenu as spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import com.headunit.launcher.CustomLook
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs

/** The settings' map preview's light ("day", "night" or "now"): the Custom theme's Day / Night tabs set it, so you see what you edit. */
object PreviewLight {
    var mode by mutableStateOf("now")
}

private val palette = listOf(
    "#0F1424", "#1F2840", "#2A2F4A", "#33405F", "#3A5590", "#4C8DFF", "#7FA6FF", "#C6D4FF",
    "#14304F", "#2C4A42", "#3F6B4F", "#6B5A3A", "#5D6A86", "#8A8F99", "#D0D4DC", "#FFFFFF",
    "#F4F2EE", "#E6E9F0", "#AADAF5", "#CDEBC4", "#F2D9B8", "#E8C4C4", "#3A2A4A", "#000000",
)

/**
 * The Custom theme's settings: what it starts from, Day and Night tabs (the preview at the top shows the one being edited), the
 * colours of the ground, water, parks, roads, main roads and buildings, the route line's colour and width, night brightness, save,
 * and reset.
 *
 * Changes are a draft: the preview at the top shows each one as it's made (while a slider is still moving, too), but nothing is
 * kept until Save. Leaving without saving puts the map back as it was.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun CustomThemeGroup(prefs: Prefs, engine: com.headunit.launcher.NavEngine) {
    val c = LocalVw.current
    val night = PreviewLight.mode == "night"
    // what's saved now
    val savedBase = prefs.s(PreferenceKeys.CUSTOM_BASE, "mapbox")
    val savedDay = prefs.s(PreferenceKeys.CUSTOM_DAY, "")
    val savedNight = prefs.s(PreferenceKeys.CUSTOM_NIGHT, "")
    val savedW = prefs.i(PreferenceKeys.CUSTOM_ROUTE_W, 100)
    // the draft being edited (starts again from what's saved whenever that changes: after Save, or Use on a saved theme)
    var base by remember(savedBase) { mutableStateOf(savedBase) }
    var day by remember(savedDay) { mutableStateOf(CustomLook.parse(savedDay)) }
    var nightSpec by remember(savedNight) { mutableStateOf(CustomLook.parse(savedNight)) }
    var width by remember(savedW) { mutableStateOf(savedW) }
    fun js(sp: CustomLook.Spec) = if (sp.isEmpty) "" else sp.toJson()
    val changed = base != savedBase || js(day) != savedDay || js(nightSpec) != savedNight || width != savedW
    val map = engine.map
    // the preview shows the draft
    androidx.compose.runtime.LaunchedEffect(base, day, nightSpec, width) {
        try { map.setColours(base); map.setCustom(true, js(day), js(nightSpec), width) } catch (e: Exception) { }
    }
    // leaving without saving: the map goes back to what's saved (read fresh, in case the theme itself was changed meanwhile)
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose {
            try {
                val on = prefs.s(PreferenceKeys.MAP_COLOURS, "horizon") == "custom"
                if (on) map.setColours(prefs.s(PreferenceKeys.CUSTOM_BASE, "mapbox"))
                map.setCustom(on, prefs.s(PreferenceKeys.CUSTOM_DAY, ""), prefs.s(PreferenceKeys.CUSTOM_NIGHT, ""), prefs.i(PreferenceKeys.CUSTOM_ROUTE_W, 100))
            } catch (e: Exception) { }
        }
    }
    val spec = if (night) nightSpec else day
    fun edit(sp: CustomLook.Spec) { if (night) nightSpec = sp else day = sp }
    var open by remember { mutableStateOf<String?>(null) }
    SGroup(L.t("Custom colours")) {
        // what it starts from
        SChoice(L.t("Starts from"), listOf("mapbox" to L.t("Mapbox"), "horizon" to L.t("Horizon"), "twilight" to L.t("Twilight"), "mono" to L.t("Mono"), "ember" to L.t("Ember"), "arctic" to L.t("Arctic")), base,
            L.t("The theme your colours go on top of"), wrap = true) { base = it }
        // Day / Night: which colours you're editing, and how the preview shows the map
        Segment { Box(Modifier.padding(top = 10.dp)) {
            Joined(listOf("day" to L.t("Day colours"), "night" to L.t("Night colours")), if (night) "night" else "day") { PreviewLight.mode = it; open = null }
        } }
        for (part in CustomLook.parts) {
            ColourRow(part.name, part.sub, spec.colours[part.key], open == part.key, { open = if (open == part.key) null else part.key }, live = true) { v ->
                edit(spec.copy(colours = if (v == null) spec.colours - part.key else spec.colours + (part.key to v)))
            }
        }
        // (the route line's colour is part of the map's layers, so each change loads the map again: only when a slider is let go)
        ColourRow(L.t("Route line"), L.t("The route you're following (traffic still shows amber and red)"), spec.route, open == "route", { open = if (open == "route") null else "route" }, live = false) { v ->
            edit(spec.copy(route = v))
        }
        // (a draft too: shown when the slider is let go, as it loads the map again)
        SSlider(L.t("Route line width"), width.toFloat(), 60f..180f, "%", L.t("Day and night"), steps = 11, reset = 100f) { width = (Math.round(it / 10f) * 10).coerceIn(60, 180) }
        if (night) SPercent(L.t("Night brightness"), L.t("How bright the whole night map is (for every theme; also in Light & 3D; kept straight away)"), prefs, PreferenceKeys.NIGHT_BRIGHT, 30, 200, 80, scale = 80)
    }
    SGroup(footer = L.t("Changes show on the preview at the top as you make them, and are only kept when you press Save. A part you haven't changed keeps the colour of the theme it starts from. At night the light darkens the colours you pick, as it does every theme.")) {
        // save: keeps the changes, and with a name also adds them to Your themes
        var name by remember { mutableStateOf("") }
        SFieldItem(L.t("Name (optional)"), name, L.t("Give it a name to also keep it under Your themes"), placeholder = L.t("My theme")) { name = it }
        Segment { Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (changed) Text(L.t("Not saved yet: leave without saving and the map goes back as it was"), color = c.accent.read(), fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 2.dp))
            val back by androidx.compose.animation.animateColorAsState(if (changed) c.accent else c.tile, label = "save")
            MorphBox(back, 28.dp, Modifier.fillMaxWidth().height(56.dp), {
                prefs.put(PreferenceKeys.CUSTOM_BASE, base)
                prefs.put(PreferenceKeys.CUSTOM_DAY, js(day))
                prefs.put(PreferenceKeys.CUSTOM_NIGHT, js(nightSpec))
                prefs.put(PreferenceKeys.CUSTOM_ROUTE_W, width)
                if (name.isNotBlank()) { CustomLook.saveCurrent(prefs, name); name = "" }
            }) { Text(L.t("Save"), color = if (changed) accentInk(c) else c.text, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold) }
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (changed) SButton(L.t("Undo changes")) {
                    base = savedBase; day = CustomLook.parse(savedDay); nightSpec = CustomLook.parse(savedNight); width = savedW; open = null
                }
                SButton(if (night) L.t("Reset night") else L.t("Reset day")) { edit(CustomLook.Spec()); open = null }
                SButton(L.t("Reset all")) { day = CustomLook.Spec(); nightSpec = CustomLook.Spec(); width = 100; open = null }
            }
        } }
    }
}

/** Themes saved from Custom: use one (it becomes the Custom theme) or delete it. */
@Composable
internal fun SavedThemesGroup(prefs: Prefs) {
    val list = CustomLook.saved(prefs)
    if (list.isEmpty()) return
    SGroup(L.t("Your themes")) {
        for (t in list) {
            val dayCols = CustomLook.parse(t.day).colours
            SItem(t.name, L.t("Starts from ") + t.base.replaceFirstChar { it.uppercase() }) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    for (k in listOf("land", "water", "green", "buildings")) dayCols[k]?.let { Swatch(it, 18) }
                    Spacer(Modifier.width(6.dp))
                    SButton(L.t("Use"), primary = true) { CustomLook.use(prefs, t) }
                    SButton(L.t("Delete")) { CustomLook.delete(prefs, t.name) }
                }
            }
        }
    }
}

@Composable
private fun Swatch(hex: String?, size: Int = 30) {
    val c = LocalVw.current
    val m = Modifier.size(size.dp).clip(RoundedCornerShape(8.dp))
    if (hex == null) Box(m.border(2.dp, c.line, RoundedCornerShape(8.dp)), contentAlignment = Alignment.Center) { Text("–", color = c.sub, fontSize = 13.sp) }
    else Box(m.background(Color(android.graphics.Color.parseColor(hex))).border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp)))
}

/** One part's colour: tap to open the palette and the shade / lightness sliders; "Theme's own" takes the change away. */
@Composable
private fun ColourRow(name: String, sub: String?, hex: String?, expanded: Boolean, onToggle: () -> Unit, live: Boolean = true, onPick: (String?) -> Unit) {
    val c = LocalVw.current
    // while a slider moves, the colour goes to the preview about eight times a second (every frame would be too much for a head unit)
    var lastPush by remember { mutableStateOf(0L) }
    fun push(v: String) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (live && now - lastPush >= 120L) { lastPush = now; onPick(v) }
    }
    val anim = com.headunit.launcher.AppLook.anim
    val turn = animateFloatAsState(if (expanded) 90f else 0f, if (anim) spring(0.5f, 420f) else snap(), label = "turn")
    Segment { Column(Modifier.fillMaxWidth()) {
        SItem(name, sub, onClick = onToggle, lead = {
            val m = Modifier.size(42.dp).clip(RoundedCornerShape(16.dp))
            if (hex == null) Box(m.background(c.tile), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Palette, null, tint = c.sub, modifier = Modifier.size(22.dp)) }
            else Box(m.background(Color(android.graphics.Color.parseColor(hex))).border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp)))
        }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ValuePill(hex?.uppercase() ?: L.t("Theme's own"), Modifier.widthIn(max = 130.dp))
                Icon(Icons.Rounded.ChevronRight, null, tint = c.sub, modifier = Modifier.size(26.dp).graphicsLayer { rotationZ = turn.value })
            }
        }
        if (expanded) {
            Column(Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (rowCols in palette.chunked(8)) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (p in rowCols) {
                        val sel = p.equals(hex, true)
                        val col = Color(android.graphics.Color.parseColor(p))
                        val corner by animateDpAsState(if (sel) 10.dp else 22.dp, if (anim) spring(0.5f, 420f) else snap(), label = "dot")
                        MorphBox(col, corner.coerceAtLeast(0.dp), Modifier.weight(1f).height(38.dp).border(1.dp, c.sub.copy(alpha = 0.25f), RoundedCornerShape(corner.coerceAtLeast(0.dp))), { onPick(p) }) {
                            if (sel) Icon(Icons.Rounded.Check, null, tint = if (col.luminance() > 0.45f) Color(0xFF14171C) else Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }
                // fine-tune: shade (hue) and lightness, keeping the colour's strength
                val hsl = FloatArray(3)
                ColorUtils.colorToHSL(android.graphics.Color.parseColor(hex ?: "#3A5590"), hsl)
                // (remembered per open picker, not per colour: a live update changes the colour mid-drag, which mustn't reset the slider)
                var hue by remember(expanded) { mutableStateOf(hsl[0]) }
                var light by remember(expanded) { mutableStateOf(hsl[2]) }
                var dragging by remember { mutableStateOf(false) }
                // a palette tap or "Theme's own" sets the sliders to that colour
                androidx.compose.runtime.LaunchedEffect(hex) { if (!dragging) { hue = hsl[0]; light = hsl[2] } }
                val satv = if (hsl[1] < 0.05f) 0.45f else hsl[1]
                fun make(h: Float, l: Float) = CustomLook.hex(ColorUtils.HSLToColor(floatArrayOf(h, satv, l)))
                val a = remember { MutableInteractionSource() }; val b = remember { MutableInteractionSource() }
                Text(L.t("Shade"), color = c.sub, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                ThickSlider(hue.coerceIn(0f, 359f), 0f..359f, 0, a, { hue = it; dragging = true; push(make(hue, light)) },
                    brush = Brush.horizontalGradient((0..6).map { Color.hsl(it * 60f % 360f, satv.coerceIn(0f, 1f), 0.5f) })) { dragging = false; onPick(make(hue, light)) }
                Text(L.t("Lightness"), color = c.sub, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                ThickSlider(light.coerceIn(0.02f, 0.98f), 0.02f..0.98f, 0, b, { light = it; dragging = true; push(make(hue, light)) },
                    brush = Brush.horizontalGradient(listOf(Color.Black, Color.hsl(hue.coerceIn(0f, 360f), satv.coerceIn(0f, 1f), 0.5f), Color.White))) { dragging = false; onPick(make(hue, light)) }
                if (hex != null) SButton(L.t("Theme's own")) { onPick(null) }
            }
        }
    } }
}
