package com.headunit.launcher.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CarCrash
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.EvStation
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalParking
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Wc
import androidx.compose.material.icons.rounded.ZoomOutMap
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.CustomLook
import com.headunit.launcher.DeviceClass
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.ThemePresets

/*
 * Map options on an upright screen: half a screen high along the bottom, so the map above shows every change as it's made. A rail down
 * the side goes between the trip, the map's look, what's on it, reporting and finding. (Lying down, ImmersiveNav's OptionsSheet.)
 */

private class Tab(val id: String, val icon: ImageVector, val tint: Color, val title: String)
private class Act(val icon: ImageVector, val name: String, val tint: Color, val go: () -> Unit)

/** The part last looked at: opened there again until the app is closed. */
private var lastTab = "map"

private val satLook = CustomLook.Spec(mapOf("land" to "#26351F", "green" to "#44592F", "water" to "#2B4A52", "roads" to "#8D8467", "main" to "#A59B7C", "buildings" to "#5B5544"), "#01C5FF")

@Composable
internal fun OptionsDrawer(engine: NavEngine, modifier: Modifier, shareEta: () -> Unit, onSettings: () -> Unit, voice: () -> Unit, close: () -> Unit) {
    val routing = engine.route != null && !engine.previewing
    SheetCard(modifier, up = {}, down = close) { TextSides {
        val c = LocalVw.current
        val tabs = listOfNotNull(
            if (routing) Tab("trip", Icons.Rounded.Route, Color(0xFF5FE0A0), L.t("This trip")) else null,
            Tab("map", Icons.Rounded.Map, c.accent, L.t("Map")),
            Tab("layers", Icons.Rounded.Layers, Color(0xFF5BD0E0), L.t("On the map")),
            Tab("report", Icons.Rounded.Campaign, Color(0xFFFF7A7C), L.t("Report here")),
            Tab("find", Icons.Rounded.Explore, Color(0xFFFFB020), if (engine.route != null) L.t("Find along the route") else L.t("Find nearby")))
        var at by remember { mutableStateOf(lastTab) }
        val now = tabs.firstOrNull { it.id == at } ?: tabs.first { it.id == "map" }
        Row(Modifier.fillMaxWidth().height(minOf(392.dp, LocalConfiguration.current.screenHeightDp.dp * 0.5f)).padding(top = 3.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.width(64.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                tabs.forEachIndexed { i, t ->
                    val on = t.id == now.id
                    val wide by animateFloatAsState(if (on) 1.35f else 1f, if (AppLook.anim) spring(0.6f, 420f) else snap(), label = "wide")
                    val top by animateDpAsState(if (on || i == 0) 32.dp else 10.dp, if (AppLook.anim) spring(0.7f, 420f) else snap(), label = "top")
                    val low by animateDpAsState(if (on || i == tabs.lastIndex) 32.dp else 10.dp, if (AppLook.anim) spring(0.7f, 420f) else snap(), label = "low")
                    val back by animateColorAsState(if (on) c.accent else c.tile, tween(if (AppLook.anim) 200 else 0), label = "back")
                    val a = top.coerceAtLeast(0.dp); val b = low.coerceAtLeast(0.dp)
                    // (MorphBox rounds left and right; here it's top and bottom)
                    Box(Modifier.weight(wide.coerceAtLeast(0.5f)).fillMaxWidth().clip(RoundedCornerShape(a, a, b, b))) {
                        MorphBox(back, 10.dp, Modifier.fillMaxSize(), { at = t.id; lastTab = t.id }) { Icon(t.icon, t.title, tint = if (on) accentInk(c) else t.tint.read(), modifier = Modifier.size(29.dp).turning(it)) }
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(now.title, color = c.text, fontSize = 21.sp, lineHeight = 23.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 8.dp))
                    val back = c.sub.copy(alpha = 0.16f).compositeOver(c.surface.copy(alpha = 1f))
                    MorphBox(back, 23.dp, Modifier.size(50.dp, 46.dp), { close(); onSettings() }, endCorner = 8.dp) { Icon(BoldGlyphs.gear, L.t("Settings"), tint = c.text, modifier = Modifier.size(24.dp).turning(it, 60f)) }
                    Spacer(Modifier.width(3.dp))
                    MorphBox(back, 8.dp, Modifier.size(50.dp, 46.dp), close, endCorner = 23.dp) { Icon(BoldGlyphs.cross, L.t("Close"), tint = c.text, modifier = Modifier.size(22.dp).turning(it, 90f)) }
                }
                AnimatedContent(now.id, Modifier.weight(1f).fillMaxWidth(), transitionSpec = {
                    if (!AppLook.anim) EnterTransition.None togetherWith ExitTransition.None
                    else (fadeIn(tween(170, 60)) + slideInVertically(spring(0.75f, 420f)) { it / 9 }) togetherWith fadeOut(tween(80))
                }, label = "part") { id ->
                    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(22.dp)).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        when (id) {
                            "trip" -> TripPart(engine, shareEta, voice, close)
                            "layers" -> LayersPart(engine)
                            "report" -> Tiles(reports(engine, close))
                            "find" -> Tiles(finds(engine, close))
                            else -> MapPart(engine, routing, close)
                        }
                    }
                }
            }
        }
    } }
}

@Composable
private fun TripPart(engine: NavEngine, shareEta: () -> Unit, voice: () -> Unit, close: () -> Unit) {
    val c = LocalVw.current
    val list = listOf(
        Act(Icons.Rounded.Mic, L.t("Voice"), c.accent) { close(); voice() },
        Act(BoldGlyphs.plus, if (engine.via.isEmpty()) L.t("Add stop") else L.t("Stops"), c.accent) { engine.stopsEditor = true; close() },
        Act(Icons.Rounded.DoNotDisturbOn, L.t("Avoid road"), Warn) { engine.avoidRoadAhead(); close() },
        Act(Icons.Rounded.ZoomOutMap, L.t("Overview"), c.accent) { engine.overview(); close() },
        Act(Icons.Rounded.Share, L.t("Share ETA"), Good) { shareEta(); close() })
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        list.forEachIndexed { i, a ->
            val top = if (i == 0) 24.dp else 8.dp; val low = if (i == list.lastIndex) 24.dp else 8.dp
            Box(Modifier.rise(i).clip(RoundedCornerShape(top, top, low, low))) {
                MorphBox(c.tile, 8.dp, Modifier.fillMaxWidth().height(56.dp), a.go) { p ->
                    Row(Modifier.fillMaxSize().padding(start = 8.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(41.dp).background(a.tint.copy(alpha = 0.18f), RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) { Icon(a.icon, null, tint = a.tint.read(), modifier = Modifier.size(24.dp).turning(p)) }
                        Words(a.name, 16.sp, c.text, Modifier.padding(start = 12.dp))
                    }
                }
            }
        }
    }
    CloseApp(engine, close)
}

@Composable
private fun MapPart(engine: NavEngine, routing: Boolean, close: () -> Unit) {
    val c = LocalVw.current
    val p = engine.prefs
    val sat = p.b(PreferenceKeys.SATELLITE, false)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        val look = ThemePresets.currentMap(p) ?: ThemePresets.blue
        Picture(L.t("Standard"), look.map, !sat) { p.put(PreferenceKeys.SATELLITE, false) }
        Picture(L.t("Satellite"), satLook, sat) { p.put(PreferenceKeys.SATELLITE, true) }
    }
    // (Auto covers every automatic choice in Settings: tapping it while one of those is on leaves it as it is)
    val theme = p.s(PreferenceKeys.THEME, "auto").let { if (it in setOf("day", "night", "dusk")) it else "auto" }
    Column {
        Joined(listOf("auto" to L.t("Auto"), "day" to L.t("Day"), "night" to L.t("Night"), "dusk" to L.t("Dusk")), theme) { if (it != theme) p.put(PreferenceKeys.THEME, it) }
        if (!sat && engine.map.lightsAdjustable) Bright(engine, c.dark)
        Joined(listOf("2" to "2D", "3" to "3D"), if (engine.tilt3d) "3" else "2") { if ((it == "3") != engine.tilt3d) engine.toggleTilt() }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            val names = listOf(L.t("Voice"), L.t("Alerts only"), L.t("Mute"))
            for (i in 0..2) {
                val on = engine.soundMode == i
                val back by animateColorAsState(if (on) c.accent else c.tile, tween(if (AppLook.anim) 200 else 0), label = "sound")
                val wide by animateFloatAsState(if (on) 1.4f else 1f, if (AppLook.anim) spring(0.6f, 420f) else snap(), label = "wide")
                val a by animateDpAsState(if (on || i == 0) 23.dp else 8.dp, if (AppLook.anim) spring(0.7f, 420f) else snap(), label = "a")
                val b by animateDpAsState(if (on || i == 2) 23.dp else 8.dp, if (AppLook.anim) spring(0.7f, 420f) else snap(), label = "b")
                MorphBox(back, a.coerceAtLeast(0.dp), Modifier.weight(wide.coerceAtLeast(0.5f)).height(46.dp), { p.put(PreferenceKeys.SOUND_MODE, i) }, endCorner = b.coerceAtLeast(0.dp)) {
                    Icon(soundIcon(i), names[i], tint = if (on) accentInk(c) else c.text, modifier = Modifier.size(25.dp).turning(it))
                }
            }
        }
    }
    if (!routing) CloseApp(engine, close)
}

/** The drawn map or the photos, as a small map with its name on it. */
@Composable
private fun RowScope.Picture(name: String, look: CustomLook.Spec, on: Boolean, pick: () -> Unit) {
    val c = LocalVw.current
    val corner by animateDpAsState(if (on) 30.dp else 18.dp, if (AppLook.anim) spring(0.55f, 380f) else snap(), label = "corner")
    val edge by animateColorAsState(if (on) c.accent else Color.Transparent, tween(if (AppLook.anim) 200 else 0), label = "edge")
    val ink = remember(look) { MapInk(look) }
    val r = corner.coerceAtLeast(0.dp)
    Box(Modifier.weight(1f).height(100.dp).background(edge, RoundedCornerShape(r + 3.dp)).padding(3.5.dp).clip(RoundedCornerShape(r))) {
        TownGround(ink)
        MorphBox(Color.Transparent, r, Modifier.fillMaxSize(), pick) { }
        Row(Modifier.align(Alignment.BottomStart).padding(8.dp).height(29.dp).background(if (on) c.accent else c.surface.copy(alpha = 1f), CircleShape).padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            if (on) Icon(Icons.Rounded.Check, null, tint = accentInk(c), modifier = Modifier.padding(end = 4.dp).size(16.dp))
            Words(name, 13.sp, if (on) accentInk(c) else c.text)
        }
    }
}

/** The map's brightness by day or by night, whichever shows (the same settings as in Light & 3D). */
@Composable
private fun Bright(engine: NavEngine, night: Boolean) {
    val c = LocalVw.current
    val p = engine.prefs
    val key = if (night) PreferenceKeys.NIGHT_BRIGHT else PreferenceKeys.DAY_BRIGHT
    // (by night the stored 80 is shown as 100 %)
    val ref = if (night) 80f else 100f
    val lo = if (night) 40f else 50f; val hi = if (night) 250f else 150f
    val kept = p.i(key, if (night) 80 else 100)
    var v by remember(key, kept) { mutableStateOf((kept * 100f / ref).coerceIn(lo, hi)) }
    val src = remember { MutableInteractionSource() }
    Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Words(L.t("Brightness"), 14.sp, c.sub, Modifier.weight(1f)); SliderFigure("${Math.round(v / 5f) * 5} %", src.held())
    }
    ThickSlider(v, lo..hi, 0, src, { v = it }) { p.put(key, Math.round((Math.round(v / 5f) * 5) * ref / 100f).coerceIn(if (night) 30 else 50, if (night) 200 else 150)) }
    Spacer(Modifier.height(8.dp))
}

@Composable
private fun LayersPart(engine: NavEngine) {
    val p = engine.prefs
    val strong = DeviceClass.strong()
    class Layer(val icon: ImageVector, val name: String, val key: String, val def: Boolean)
    val list = listOf(
        Layer(Icons.Rounded.Traffic, L.t("Traffic"), PreferenceKeys.TRAFFIC, true), Layer(Icons.Rounded.Apartment, L.t("3D buildings"), PreferenceKeys.BUILDINGS_3D, true),
        Layer(Icons.Rounded.Traffic, L.t("Traffic lights"), PreferenceKeys.SIGNALS, true), Layer(Icons.Rounded.CameraAlt, L.t("Cameras"), PreferenceKeys.HAZARD_ICONS, true),
        Layer(Icons.Rounded.Lightbulb, L.t("Street lamps"), PreferenceKeys.LAMPS, strong), Layer(Icons.Rounded.Park, L.t("Trees"), PreferenceKeys.TREES, strong),
        Layer(Icons.Rounded.DirectionsWalk, L.t("Footpaths"), PreferenceKeys.PATHS, false), Layer(Icons.Rounded.WaterDrop, L.t("Rain radar"), PreferenceKeys.RAIN_RADAR, false),
        Layer(Icons.Rounded.AcUnit, L.t("Weather"), PreferenceKeys.RAIN_EFFECTS, strong))
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        list.chunked(3).forEachIndexed { n, row ->
            Row(Modifier.rise(n), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (l in row) {
                    val on = p.b(l.key, l.def)
                    val c = LocalVw.current
                    val back by animateColorAsState(if (on) c.accent else c.tile, tween(if (AppLook.anim) 200 else 0), label = "layer")
                    val corner by animateDpAsState(if (on) 20.dp else 38.dp, if (AppLook.anim) spring(0.55f, 400f) else snap(), label = "corner")
                    MorphBox(back, corner.coerceAtLeast(0.dp), Modifier.weight(1f).height(84.dp), { p.put(l.key, !on) }) { q ->
                        Named(l.icon, l.name, if (on) accentInk(c) else c.sub, if (on) accentInk(c) else c.text, Modifier.turning(q))
                    }
                }
            }
        }
    }
}

@Composable
private fun Named(icon: ImageVector, name: String, tint: Color, ink: Color, sign: Modifier) {
    Column(Modifier.padding(horizontal = 5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(icon, null, tint = tint, modifier = sign.size(28.dp))
        Text(name, color = ink, fontSize = 12.5.sp, lineHeight = 14.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

private fun reports(engine: NavEngine, close: () -> Unit): List<Act> {
    fun a(icon: ImageVector, name: String, tint: Long, kind: String) = Act(icon, L.t(name), Color(tint)) { engine.report(kind); close() }
    return listOf(a(Icons.Rounded.LocalPolice, "Police", 0xFF6AA5FF, "police"), a(Icons.Rounded.CarCrash, "Crash", 0xFFFF7A7C, "accident"), a(Icons.Rounded.PriorityHigh, "Hazard", 0xFFFFB020, "hazard"),
        a(Icons.Rounded.Build, "Broken down", 0xFFFFB347, "breakdown"), a(Icons.Rounded.CameraAlt, "Mobile camera", 0xFF6AA5FF, "mobilecam"), a(Icons.Rounded.Traffic, "Traffic jam", 0xFFFF7A7C, "traffic"),
        a(Icons.Rounded.Construction, "Roadworks", 0xFFFF9A3D, "roadworks"), a(Icons.Rounded.Block, "Road closed", 0xFFFF7A7C, "closed"))
}

private fun finds(engine: NavEngine, close: () -> Unit): List<Act> {
    val r = engine.route != null
    fun a(icon: ImageVector, name: String, tint: Long, kind: String) = Act(icon, L.t(name), Color(tint)) { engine.loadNearby(kind, false); close() }
    return listOfNotNull(
        if (!engine.hideFuel) a(Icons.Rounded.LocalGasStation, "Fuel", 0xFFFFB020, "fuel") else null, a(Icons.Rounded.EvStation, "Charging", 0xFF5FE0A0, "charging"),
        a(Icons.Rounded.Restaurant, "Food", 0xFFFF8A5C, "food"), a(Icons.Rounded.LocalCafe, "Coffee", 0xFFB58CFF, "coffee"), a(Icons.Rounded.Wc, "Toilets", 0xFF5BD0E0, "toilets"),
        a(Icons.Rounded.LocalParking, "Parking", 0xFF6AA5FF, "parking"), if (r) a(Icons.Rounded.Apartment, "Services", 0xFF5BD0E0, "services") else null,
        if (engine.dest != null) Act(Icons.Rounded.Place, L.t("Park at end"), Color(0xFFFF7A7C)) { engine.loadNearby("parking", true); close() } else null)
}

/** Things to tap, three to a row, in their own colours. */
@Composable
private fun Tiles(list: List<Act>) {
    val c = LocalVw.current
    val rows = list.chunked(3)
    val base = c.surface.copy(alpha = 1f)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rows.forEachIndexed { n, row ->
            Row(Modifier.rise(n), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEachIndexed { i, a ->
                    val big = 28.dp; val small = 9.dp
                    fun k(r: Boolean, e: Boolean): Dp = if (r && e) big else small
                    val shape = RoundedCornerShape(k(n == 0, i == 0), k(n == 0, i == row.lastIndex), k(n == rows.lastIndex, i == row.lastIndex), k(n == rows.lastIndex, i == 0))
                    Box(Modifier.weight(1f).clip(shape)) {
                        MorphBox(a.tint.copy(alpha = 0.17f).compositeOver(base), small, Modifier.fillMaxWidth().height(90.dp), a.go) { q -> Named(a.icon, a.name, a.tint.read(), c.text, Modifier.turning(q)) }
                    }
                }
            }
        }
    }
}

/** Closes the app properly: ends any route and stops the GPS, so nothing keeps running in the background. */
@Composable
private fun CloseApp(engine: NavEngine, close: () -> Unit) {
    val c = LocalVw.current
    val act = androidx.compose.ui.platform.LocalContext.current as? android.app.Activity
    MorphBox(Bad.copy(alpha = 0.16f).compositeOver(c.surface.copy(alpha = 1f)), 26.dp, Modifier.fillMaxWidth().height(52.dp), {
        close()
        try { if (engine.route != null || engine.previewing) engine.endRoute() } catch (e: Exception) { }
        try { engine.stopLocation() } catch (e: Exception) { }
        try { if (!com.headunit.launcher.RouteSync.carConnected()) act?.let { com.headunit.launcher.NavService.stop(it.applicationContext) } } catch (e: Exception) { }
        try { act?.finishAndRemoveTask() } catch (e: Exception) { }
    }) { p ->
        Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.PowerSettingsNew, null, tint = Bad, modifier = Modifier.size(21.dp).turning(p))
            Words(L.t("Close Horizon Nav"), 15.sp, Bad, Modifier.padding(start = 8.dp))
        }
    }
}
