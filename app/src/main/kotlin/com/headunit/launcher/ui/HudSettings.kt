package com.headunit.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Crop169
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.GainColours
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/*
 * Settings, HUD: the cards under the turn card (form, line, and whether the weather's looks like the cameras'), which way each round
 * display is swiped, and the page with the colours for time gained and lost. One card each: a title, and rows with a sign.
 */

/** A card of settings with its title inside, and a thin line between the rows. */
@Composable
private fun RowsCard(title: String?, pad: Boolean = true, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().padding(bottom = if (pad) 12.dp else 0.dp).clip(RoundedCornerShape(30.dp)).background(c.surface2).border(1.dp, c.text.copy(alpha = 0.09f), RoundedCornerShape(30.dp))) {
        if (title != null) Words(title, 14.5.sp, c.accent.read(), Modifier.padding(start = 18.dp, top = 15.dp, bottom = 11.dp))
        content()
    }
}

/** One choice: its sign and name, and the options in a rounded track beside it, or under it where they're long. */
@Composable
private fun PickRow(icon: ImageVector, title: String, options: List<Triple<String, String, ImageVector?>>, value: String, under: Boolean = false, onPick: (String) -> Unit) {
    val c = LocalVw.current
    Box(Modifier.fillMaxWidth().height(1.dp).background(c.text.copy(alpha = 0.08f)))
    @Composable fun name(m: Modifier) = Row(m, verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = c.accent.read(), modifier = Modifier.size(24.dp))
        Words(title, 16.5.sp, c.text, Modifier.weight(1f, fill = false).padding(start = 12.dp, end = 8.dp), FontWeight.Bold)
        if (isNewSetting(title)) NewBadge()
    }
    @Composable fun track(m: Modifier, wide: Boolean) = Row(m.background(c.tile, RoundedCornerShape(21.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((k, label, sign) in options) {
            val on = k == value
            val ground by animateColorAsState(if (on) c.accent else c.accent.copy(alpha = 0f), tween(if (AppLook.anim) 180 else 0), label = "pick")
            val ink = if (on) accentInk(c) else lerp(c.sub, c.text, 0.7f)
            Row((if (wide) Modifier.weight(1f) else Modifier).height(38.dp).clip(RoundedCornerShape(17.dp)).background(ground).clickable { onPick(k) }.padding(horizontal = if (wide) 6.dp else 14.dp), Arrangement.Center, Alignment.CenterVertically) {
                if (sign != null) Icon(sign, null, tint = ink, modifier = Modifier.padding(end = 6.dp).size(20.dp))
                Words(label, 14.5.sp, ink, weight = FontWeight.Bold)
            }
        }
    }
    if (under) Column(Modifier.fillMaxWidth().padding(start = 18.dp, end = 14.dp, top = 11.dp, bottom = 12.dp)) { name(Modifier.fillMaxWidth()); track(Modifier.padding(top = 9.dp).fillMaxWidth(), true) }
    else Row(Modifier.fillMaxWidth().heightIn(min = 62.dp).padding(start = 18.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) { name(Modifier.weight(1f)); track(Modifier, false) }
}

/** A picture of the map screen, [w] units wide whatever the width it gets, with [content] at its real size in those units. */
@Composable
internal fun Stage(h: Int, w: Int, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val map = LocalMapVw.current ?: LocalVw.current
    BoxWithConstraints(modifier.fillMaxWidth().height(h.dp).clip(RoundedCornerShape(24.dp)).background(if (map.dark) Color(0xFF0B0C10) else Color(0xFFE9ECF2)).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        val d = LocalDensity.current; val k = maxWidth / w.dp
        CompositionLocalProvider(LocalVw provides map, LocalPageLook provides null, LocalTiles provides false, LocalFork provides false, LocalDensity provides Density(d.density * k, 1f)) {
            Box(Modifier.requiredSize(w.dp, (h / k).dp)) { MapGround(); content() }
        }
    }
}

/** The cards under the turn card, and swiping. */
@Composable
internal fun HudCards(prefs: Prefs, engine: NavEngine) {
    RowsCard(null) {
        val c = LocalVw.current
        Row(Modifier.fillMaxWidth().clickable { GainPage.open = true }.padding(start = 18.dp, end = 14.dp).heightIn(min = 70.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Palette, null, tint = c.accent.read(), modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
                Words(L.t("Time gained and lost"), 16.5.sp, c.text, weight = FontWeight.Bold)
                if (isNewSetting("Time gained and lost")) NewBadge()
            }
            gainLoss().let { GainDiscs(it.gain, it.loss, 28, c.surface2) }
            Icon(Icons.Rounded.ChevronRight, null, tint = c.sub, modifier = Modifier.padding(start = 8.dp).size(26.dp))
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.text.copy(alpha = 0.08f)))
        Row(Modifier.fillMaxWidth().clickable { PacePage.open = true }.padding(start = 18.dp, end = 14.dp).heightIn(min = 70.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(MenuGlyphs.demo, null, tint = c.accent.read(), modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
                Words(L.t("Animation speed"), 16.5.sp, c.text, weight = FontWeight.Bold)
                if (isNewSetting("Animation speed")) NewBadge()
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = c.sub, modifier = Modifier.padding(start = 8.dp).size(26.dp))
        }
    }
    LimitSource(prefs, engine)
    RowsCard(L.t("Curves on country roads")) {
        val look = bendStyle(prefs)
        Stage(150, 400, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 13.dp)) {
            Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(26.dp)) { for (k in listOf("next", "road")) Box(Modifier.graphicsLayer { alpha = if (look == "off" || look == k) 1f else 0.4f; if (look == "off") alpha = 0.4f }) { BendSample(k) } }
        }
        PickRow(Icons.Rounded.Route, L.t("Curve display"), listOf(Triple("next", L.t("Next curve"), null), Triple("road", L.t("Course of the road"), null), Triple("off", L.t("Off"), null)), look, under = true) { prefs.put(PreferenceKeys.BEND_HUD, it) }
        Hint(L.t("The speed is a comfortable one worked out from the road's shape. Signs and the road itself come first"))
    }
    val own = prefs.s(PreferenceKeys.CARD_SAME, "") == "own"
    var rain by remember { mutableStateOf(false) }
    val form = listOf(Triple("dock", L.t("Docked"), null), Triple("ring", L.t("Round"), null)); val line = listOf(Triple("glow", L.t("Glowing"), null), Triple("fine", L.t("Thin"), null))
    RowsCard(L.t("Cards")) {
        Stage(196, 400, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 13.dp)) {
            val way = remember(L.locale) { WayWarning(com.headunit.launcher.WazeLink.Warning(com.headunit.launcher.WazeLink.CAMERA, 300, 0.62f, "wo", 70), L.t("Speed camera")) }
            CompositionLocalProvider(LocalWarnSample provides WarnSampleLook(if (rain) null else way, warnForm(prefs, rain), warnEdge(prefs, rain))) {
                Box(Modifier.align(Alignment.TopCenter).padding(12.dp)) { TurnSample(engine, turnDesign(engine).let { if (it == "stock") "3" else it }) }
            }
        }
        PickRow(Icons.Rounded.Crop169, L.t("Form"), form, prefs.s(PreferenceKeys.WARN_CARD, "dock")) { rain = false; prefs.put(PreferenceKeys.WARN_CARD, it) }
        PickRow(Icons.Rounded.Flare, L.t("Line"), line, prefs.s(PreferenceKeys.WARN_EDGE, "glow")) { rain = false; prefs.put(PreferenceKeys.WARN_EDGE, it) }
        PickRow(Icons.Rounded.Link, L.t("Cameras and weather"), listOf(Triple("", L.t("Alike"), null), Triple("own", L.t("Separate"), null)), if (own) "own" else "", under = true) {
            rain = it == "own"
            // (separate begins with the weather as it was)
            if (it == "own" && !own) { prefs.put(PreferenceKeys.WX_CARD, prefs.s(PreferenceKeys.WARN_CARD, "dock")); prefs.put(PreferenceKeys.WX_EDGE, prefs.s(PreferenceKeys.WARN_EDGE, "glow")) }
            prefs.put(PreferenceKeys.CARD_SAME, it)
        }
        if (own) {
            PickRow(Icons.Rounded.WaterDrop, L.t("Weather") + ": " + L.t("Form"), form, prefs.s(PreferenceKeys.WX_CARD, "dock"), under = true) { rain = true; prefs.put(PreferenceKeys.WX_CARD, it) }
            PickRow(Icons.Rounded.WaterDrop, L.t("Weather") + ": " + L.t("Line"), line, prefs.s(PreferenceKeys.WX_EDGE, "glow"), under = true) { rain = true; prefs.put(PreferenceKeys.WX_EDGE, it) }
        }
    }
    val ways = listOf(Triple("v", L.t("Up, down"), Icons.Rounded.SwapVert), Triple("h", L.t("Left") + ", " + L.t("Right").lowercase(), Icons.Rounded.SwapHoriz))
    RowsCard(L.t("Swipe to change")) {
        PickRow(Icons.Rounded.Speed, L.t("Speedometer"), ways, prefs.s(PreferenceKeys.SWIPE_SPEED, "v"), under = true) { prefs.put(PreferenceKeys.SWIPE_SPEED, it) }
        PickRow(Icons.Rounded.Timer, L.t("Trip values"), ways, prefs.s(PreferenceKeys.SWIPE_TRIP, "v"), under = true) { prefs.put(PreferenceKeys.SWIPE_TRIP, it) }
        PickRow(Icons.Rounded.WaterDrop, L.t("Weather"), ways, prefs.s(PreferenceKeys.SWIPE_WX, "v"), under = true) { prefs.put(PreferenceKeys.SWIPE_WX, it) }
        PickRow(Icons.Rounded.Route, L.t("Curve display"), ways, prefs.s(PreferenceKeys.SWIPE_BEND, "v"), under = true) { prefs.put(PreferenceKeys.SWIPE_BEND, it) }
        Hint(L.t("Hold a round display and drag it to move it to the other side or swap it with another"))
    }
}

/** A few words under the rows of a card. */
@Composable
private fun Hint(text: String) = Text(text, color = LocalVw.current.sub, modifier = Modifier.padding(start = 18.dp, end = 18.dp, bottom = 15.dp),
    style = TextStyle(fontFamily = AppFont, fontSize = 13.5.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold))

/** Where the speed limits come from, and all the sources asked at once for the road you're on. */
@Composable
private fun LimitSource(prefs: Prefs, engine: NavEngine) {
    if (!prefs.b(PreferenceKeys.SHOW_LIMITS, true)) return
    val c = LocalVw.current
    // (not Mapbox in the Play edition: its lookups there would run on the app's shared Mapbox token on every drive)
    val shared = com.headunit.launcher.Plus.offered
    val now = prefs.s(PreferenceKeys.LIMIT_SOURCE, "auto").let { if (shared && it == "mapbox") "auto" else it }
    val all = listOf("auto" to L.t("Auto"), "mapbox" to "Mapbox", "tomtom" to "TomTom", "osm" to "OSM").filter { !(shared && it.first == "mapbox") }
    RowsCard(null) {
        PickRow(Icons.Rounded.Speed, L.t("Speed limit source"), all.map { Triple(it.first, it.second, null) }, now, under = true) { prefs.put(PreferenceKeys.LIMIT_SOURCE, it) }
        if ((now == "tomtom" && !engine.hasKey) || (now == "mapbox" && !engine.hasMapbox)) Hint(L.t("Needs a key in Settings › Keys & accounts. Until then, {0} is used", L.t("Auto")))
        Box(Modifier.fillMaxWidth().height(1.dp).background(c.text.copy(alpha = 0.08f)))
        Row(Modifier.fillMaxWidth().clickable { engine.checkLimits() }.padding(start = 18.dp, end = 14.dp).heightIn(min = 66.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CompareArrows, null, tint = c.accent.read(), modifier = Modifier.size(24.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
                Words(L.t("Compare here"), 16.5.sp, c.text, weight = FontWeight.Bold)
                val from = engine.limitFrom()
                if (from.isNotEmpty()) Words(L.t("The sign showing is from {0}", from), 13.5.sp, c.sub, weight = FontWeight.SemiBold)
            }
            if (engine.limitChecking) androidx.compose.material3.CircularProgressIndicator(Modifier.size(24.dp), color = c.accent, strokeWidth = 3.dp) else Icon(Icons.Rounded.Refresh, null, tint = c.sub, modifier = Modifier.size(25.dp))
        }
        val got = engine.limitChecks
        if (got.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 13.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            for (g in got) {
                val on = g.source == now
                Column(Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(c.tile).then(if (on) Modifier.border(2.2.dp, c.accent, RoundedCornerShape(18.dp)) else Modifier)
                    .clickable(enabled = g.source != "route") { prefs.put(PreferenceKeys.LIMIT_SOURCE, g.source) }.padding(top = 11.dp, bottom = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                        if (g.ms > 0) LimitSignFace((g.ms * (if (engine.imperial) 2.23694 else 3.6)).roundToInt(), engine.limitSignStyle, 44.dp) else Words("–", 24.sp, c.sub)
                    }
                    Words(when (g.source) { "route" -> L.t("Route"); "mapbox" -> "Mapbox"; "tomtom" -> "TomTom"; else -> "OSM" }, 13.sp, c.text, Modifier.padding(top = 6.dp), FontWeight.Bold)
                }
            }
        }
        if (now != "osm") Hint(L.t("{0} uses your route's limits, otherwise TomTom when you have a key, then Mapbox, then OpenStreetMap. Pick one to use it with or without a route; where it has no limit for the road, OpenStreetMap fills in", L.t("Auto")))
    }
}

// ------------------------------------------------------------------ the colours for time gained and lost

/** Whether the page is up, over the settings. */
internal object GainPage { var open by mutableStateOf(false) }

/** Two overlapping discs. */
@Composable
private fun GainDiscs(gain: Color, loss: Color, s: Int, ground: Color) = Box(Modifier.size((s * 1.55f).dp, s.dp)) {
    Box(Modifier.offset(x = (s * 0.55f).dp).size(s.dp).background(loss, CircleShape))
    Box(Modifier.offset(x = (-3).dp).requiredRing(s, ground)); Box(Modifier.size(s.dp).background(gain, CircleShape))
}
private fun Modifier.requiredRing(s: Int, ground: Color) = requiredSize((s + 6).dp).background(ground, CircleShape)

@Composable
internal fun GainSettings(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current
    val scope = rememberCoroutineScope()
    val shown = remember { Animatable(if (AppLook.anim) 0f else 1f) }
    var leaving by remember { mutableStateOf(false) }
    fun close() { if (leaving) return; leaving = true; scope.launch { if (AppLook.anim) shown.animateTo(0f, tween(190)); GainPage.open = false } }
    LaunchedEffect(Unit) { shown.animateTo(1f, spring(0.78f, 380f)) }
    val back = rememberBackProgress(!leaving) { close() }
    val pair = GainColours.now(prefs); val own = pair.id == "own"
    // (while a slider moves only this page follows; it's saved when it's let go)
    var gain by remember { mutableStateOf(GainColours.own(prefs, false)) }
    var loss by remember { mutableStateOf(GainColours.own(prefs, true)) }
    val ink = if (own) GainInk(Color(GainColours.colour(gain)), Color(GainColours.colour(loss)), Color(pair.jam)) else gainLoss()
    var tab by rememberSaveable { mutableStateOf("hud") }
    var more by rememberSaveable { mutableStateOf(own) }
    Box(Modifier.fillMaxSize().backShrink(back).graphicsLayer { val s = shown.value; alpha = s.coerceIn(0f, 1f); translationY = (1f - s) * 70.dp.toPx(); val k = 0.94f + 0.06f * s; scaleX = k; scaleY = k }
        .background(c.bg).pointerInput(Unit) { detectTapGestures { } }, contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 620.dp).fillMaxSize().padding(horizontal = 14.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                MorphBox(c.accent, 28.dp, Modifier.size(60.dp, 56.dp), { close() }) { Icon(Icons.Rounded.ArrowBack, L.t("Back"), tint = accentInk(c), modifier = Modifier.size(27.dp).turning(it, -20f)) }
                Words(L.t("Time gained and lost"), 23.sp, c.text, Modifier.weight(1f).padding(horizontal = 13.dp))
            }
            // (the picture stays where it is while the rest scrolls under it)
            RowsCard(null, pad = false) {
                Column(Modifier.padding(start = 13.dp, end = 13.dp, top = 13.dp, bottom = 13.dp)) {
                    Row(Modifier.fillMaxWidth().background(c.tile, RoundedCornerShape(21.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for ((k, t) in listOf("hud" to L.t("HUD"), "drives" to L.t("Drives"), "line" to L.t("Course"))) {
                            val on = tab == k; val ground by animateColorAsState(if (on) c.accent else c.accent.copy(alpha = 0f), tween(if (AppLook.anim) 180 else 0), label = "tab")
                            Box(Modifier.weight(1f).height(38.dp).clip(RoundedCornerShape(17.dp)).background(ground).clickable { tab = k }, contentAlignment = Alignment.Center) { Words(t, 14.sp, if (on) accentInk(c) else lerp(c.sub, c.text, 0.7f)) }
                        }
                    }
                    CompositionLocalProvider(LocalGainInk provides ink) {
                        Stage(216, 383, Modifier.padding(top = 12.dp)) { when (tab) { "drives" -> DrivesPicture(); "line" -> LinePicture(); else -> HudPicture(engine) } }
                    }
                }
            }
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()).padding(top = 10.dp, bottom = 18.dp)) {
                RowsCard(L.t("Colour pair"), pad = false) {
                    for (row in GainColours.all.chunked(4)) Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (p in row) {
                            val on = p.id == pair.id
                            Column(Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(if (on) c.tile else Color.Transparent).then(if (on) Modifier.border(2.2.dp, c.accent, RoundedCornerShape(20.dp)) else Modifier)
                                .clickable { prefs.put(PreferenceKeys.GAIN_PAIR, p.id) }.padding(top = 11.dp, bottom = 9.dp, start = 3.dp, end = 3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                GainDiscs(if (p.gain == GainColours.ACCENT) c.accent else Color(p.gain), Color(p.loss), 30, if (on) c.tile else c.surface2)
                                Text(L.t(p.name), color = if (on) c.text else c.sub, textAlign = TextAlign.Center, minLines = 2, maxLines = 2, modifier = Modifier.padding(top = 7.dp),
                                    style = TextStyle(fontFamily = AppFont, fontSize = 11.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                    Box(Modifier.height(10.dp))
                }
                Row(Modifier.padding(top = 10.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.surface2).border(if (own) 2.2.dp else 1.dp, if (own) c.accent else c.text.copy(alpha = 0.09f), RoundedCornerShape(28.dp))
                    .clickable {
                        more = !more
                        if (more && !own) {
                            // (never picked any yet: they begin as the pair in use)
                            if (!prefs.has(PreferenceKeys.GAIN_OWN)) { gain = hsv(ink.gain); loss = hsv(ink.loss); GainColours.put(prefs, false, gain); GainColours.put(prefs, true, loss) }
                            prefs.put(PreferenceKeys.GAIN_PAIR, "own")
                        }
                    }.padding(horizontal = 16.dp).height(58.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Palette, null, tint = c.accent.read(), modifier = Modifier.size(24.dp))
                    Words(L.t("Own colours"), 16.sp, c.text, Modifier.weight(1f).padding(horizontal = 12.dp), FontWeight.Bold)
                    Icon(if (more) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore, null, tint = c.sub, modifier = Modifier.size(26.dp))
                }
                AnimatedVisibility(more && own) {
                    Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Mix(L.t("Gained"), gain, { gain = it }) { GainColours.put(prefs, false, gain) }
                        Mix(L.t("Lost"), loss, { loss = it }) { GainColours.put(prefs, true, loss) }
                    }
                }
            }
        }
    }
}

private fun hsv(c: Color): FloatArray {
    val v = FloatArray(3); android.graphics.Color.RGBToHSV((c.red * 255).roundToInt(), (c.green * 255).roundToInt(), (c.blue * 255).roundToInt(), v)
    return floatArrayOf(v[0], v[1] * 100f, v[2] * 100f)
}
private fun shade(h: Float, s: Float, v: Float) = Color(GainColours.colour(floatArrayOf(h, s, v)))

/** One colour mixed by hue, saturation and brightness. */
@Composable
private fun Mix(title: String, v: FloatArray, onChange: (FloatArray) -> Unit, done: () -> Unit) {
    val c = LocalVw.current
    RowsCard(null, pad = false) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(24.dp).background(shade(v[0], v[1], v[2]), CircleShape))
                Words(title, 17.sp, c.text, Modifier.weight(1f).padding(start = 10.dp))
                Words(String.format("#%06X", GainColours.colour(v) and 0xFFFFFF), 13.sp, c.sub, weight = FontWeight.Bold)
            }
            @Composable fun bar(i: Int, name: String, most: Float, unit: String, brush: Brush) {
                val src = remember { MutableInteractionSource() }
                Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) { Words(name, 14.sp, c.sub, Modifier.weight(1f), FontWeight.Bold); SliderFigure("${v[i].roundToInt()}$unit", src.held()) }
                ThickSlider(v[i].coerceIn(0f, most), 0f..most, 0, src, { x -> onChange(v.copyOf().also { it[i] = x }) }, brush = brush) { done() }
            }
            bar(0, L.t("Hue"), 360f, "°", remember { Brush.horizontalGradient((0..12).map { shade(it * 30f % 360f, 68f, 100f) }) })
            bar(1, L.t("Saturation"), 100f, " %", remember(v[0], v[2]) { Brush.horizontalGradient(listOf(shade(v[0], 0f, maxOf(v[2], 45f)), shade(v[0], 100f, maxOf(v[2], 45f)))) })
            bar(2, L.t("Brightness"), 100f, " %", remember(v[0], v[1]) { Brush.horizontalGradient(listOf(shade(v[0], v[1], 8f), shade(v[0], v[1], 100f))) })
        }
    }
}

@Composable
private fun BoxScope.HudPicture(engine: NavEngine) {
    val d = LocalDensity.current
    @Composable fun at(k: Float, m: Modifier, body: @Composable () -> Unit) = Box(m) { CompositionLocalProvider(LocalDensity provides Density(d.density * k, 1f), content = body) }
    Column(Modifier.align(Alignment.CenterStart).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
        at(0.9f, Modifier) { TripHudSample(engine, "arc") }
        at(0.9f, Modifier) { TripHudSample(engine, "seg", late = true) }
    }
    at(0.56f, Modifier.align(Alignment.CenterEnd).padding(end = 14.dp)) { TripOpenSample() }
}

private val Sampled = listOf(0, 6, 14, 10, 22, 35, 48, 40, 28, 12, -6, -22, -38, -30, -12, 4, 18, 30, 26, 20, 28).map { it.toFloat() }

@Composable
private fun BoxScope.DrivesPicture() {
    val c = LocalVw.current; val g = gainLoss(); val surface = c.surface.copy(alpha = 1f)
    Column(Modifier.align(Alignment.Center).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        for ((i, t) in listOf(L.t("Home") to "+0:24", L.t("Work") to "−1:32").withIndex()) Row(Modifier.fillMaxWidth().background(surface, RoundedCornerShape(if (i == 0) 22.dp else 9.dp, if (i == 0) 22.dp else 9.dp, if (i == 1) 22.dp else 9.dp, if (i == 1) 22.dp else 9.dp)).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(c.tile, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Route, null, tint = c.accent, modifier = Modifier.size(23.dp)) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) { Words(t.first, 16.sp, c.text); Words(L.t("{0} min", if (i == 0) 24 else 41), 13.sp, c.sub, weight = FontWeight.Bold) }
            Words(t.second, 19.sp, (if (i == 0) g.gain else g.loss).read())
        }
    }
}

/** The balance as a line, and the stretches under it in the four strengths of the look back at a drive. */
@Composable
private fun BoxScope.LinePicture() {
    val c = LocalVw.current; val g = gainLoss(); val surface = c.surface.copy(alpha = 1f)
    Column(Modifier.align(Alignment.Center).padding(horizontal = 14.dp).background(surface, RoundedCornerShape(24.dp)).padding(16.dp)) {
        BalanceLine(Sampled, 24, Modifier.fillMaxWidth().padding(end = 6.dp).height(92.dp))
        Row(Modifier.fillMaxWidth().padding(top = 15.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (v in listOf(0.3f, 0.52f, 1f, 0.76f, -0.3f, -0.76f, -1f, -0.52f, 0.3f, 1f, 0.76f, 0.52f)) Box(Modifier.weight(1f).height(16.dp).background(lerp(Color(0xFF17181E), if (v > 0) g.gain else g.loss, Math.abs(v)), RoundedCornerShape(5.dp)))
        }
        Row(Modifier.fillMaxWidth().padding(top = 13.dp)) {
            Words(L.t("Gained"), 14.sp, c.sub, weight = FontWeight.Bold); Words("2:32", 14.sp, g.gain.read(), Modifier.weight(1f).padding(start = 7.dp))
            Words(L.t("Lost"), 14.sp, c.sub, weight = FontWeight.Bold); Words("2:08", 14.sp, g.loss.read(), Modifier.padding(start = 7.dp))
        }
    }
}
