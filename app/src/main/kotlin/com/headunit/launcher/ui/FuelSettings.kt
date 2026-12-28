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
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser

/** A car to pick: [use] is what it usually takes, in litres per 100 km (what its drivers report, not the maker's figure). */
private class Ride(val id: String, val name: String, val engine: String, val use: Double, val body: String, val glass: String, val a: Float, val b: Float)

private val rides = listOf(
    Ride("a6", "Audi A6 C6", "2.0 TDI · 136 PS", 7.0, "M4 33C3 28 6 25 13 24L30 21C39 13 47 10 60 10C74 10 82 14 90 21L108 23C114 24 116 27 116 33V36H4Z", "M37 20.500C43 15.500 49 13.500 58 13.500V20.500ZM61.500 13.500C70 13.500 76 15.500 82 20.500H61.500Z", 27f, 93f),
    Ride("e87", "BMW 118d", "E87 · 143 PS", 5.9, "M8 33C6 27 8 22 12 19L19 12C23 9 28 8 42 8C57 8 66 11 76 20L100 23C108 24 111 27 111 33V36H8Z", "M19 19L25 13C28 11.500 33 11.300 42 11.300V19ZM45.500 11.300C56 11.300 62 13.300 70 19.500H45.500Z", 28f, 91f),
    Ride("custom", "Ford Transit Custom", "L1 · Diesel", 7.4, "M6 36V12C6 8 8 6 12 6H72C81 6 86 8 92 16L98 24L110 27C115 28 117 30 117 34V36Z", "M69 10.500H74C80 10.500 83 12 87 17L90 22H69Z", 28f, 97f),
    Ride("own", "", "", 0.0, "", "", 0f, 0f),
)

/** From the side, nothing but its outline: two wheels under it. */
@Composable
private fun RideShape(r: Ride, ink: Color, ground: Color, modifier: Modifier) {
    val body = remember(r.id) { PathParser().parsePathString(r.body).toPath() }; val glass = remember(r.id) { PathParser().parsePathString(r.glass).toPath() }
    Canvas(modifier) {
        val k = size.width / 120f
        scale(k, k, Offset.Zero) {
            drawPath(body, ink); drawPath(glass, ground)
            for (x in listOf(r.a, r.b)) { drawCircle(ground, 9.6f, Offset(x, 35.5f)); drawCircle(ink, 7.2f, Offset(x, 35.5f)); drawCircle(ground, 2.8f, Offset(x, 35.5f)) }
        }
    }
}

private fun litres(v: Double) = String.format(L.locale, "%.1f", v)

@Composable
internal fun FuelPage(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current; val mi = engine.imperial
    val now = prefs.s(PreferenceKeys.FUEL_CAR, "own"); val per = prefs.s(PreferenceKeys.FUELMPG, "").toDoubleOrNull()?.takeIf { it > 0 }?.let { 282.481 / it }
    fun use(l: Double) = prefs.put(PreferenceKeys.FUELMPG, String.format(java.util.Locale.US, "%.2f", 282.481 / l))
    PageTitle(L.t("Your car"))
    Column(Modifier.fillMaxWidth().padding(bottom = 3.dp).clip(RoundedCornerShape(26.dp)), Arrangement.spacedBy(3.dp)) {
        for (pair in rides.chunked(2)) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { for (r in pair) {
            val on = r.id == now; val anim = AppLook.anim
            val fill by animateColorAsState(if (on) c.accent.copy(alpha = 0.27f).compositeOver(c.surface2) else c.surface2, tween(if (anim) 220 else 0), label = "fill")
            val ink by animateColorAsState(if (on) c.accent.read() else c.sub, tween(if (anim) 220 else 0), label = "ink")
            Column(Modifier.weight(1f).height(142.dp).pressClick { prefs.put(PreferenceKeys.FUEL_CAR, r.id); if (r.use > 0) { use(r.use); prefs.put(PreferenceKeys.FUEL_TYPE, "B7") } }.clip(RoundedCornerShape(9.dp)).background(fill).padding(14.dp), Arrangement.SpaceBetween) {
                // (picked, it drives in and comes to a stop)
                val roll = remember { androidx.compose.animation.core.Animatable(0f) }; var known by remember { mutableStateOf(on) }
                LaunchedEffect(on) { if (on && !known && anim) { roll.snapTo(-1f); roll.animateTo(0f, spring(0.55f, 130f)) }; known = on }
                if (r.use > 0) RideShape(r, ink, fill, Modifier.fillMaxWidth(0.86f).height(48.dp).graphicsLayer { translationX = roll.value * size.width * 1.25f; rotationZ = 0f }) else Icon(BoldGlyphs.gear, null, tint = ink, modifier = Modifier.size(38.dp))
                Column {
                    Words(r.name.ifEmpty { L.t("Own car") }, 15.5.sp, c.text)
                    Words(if (r.use > 0) r.engine else per?.takeIf { on }?.let { litres(it) + " l" } ?: "–", 12.5.sp, c.sub, weight = FontWeight.Bold)
                }
            }
        } }
    }
    val cur = moneyCurrency(prefs); val small = smallUnitPrices(cur)
    SGroup(null, footer = L.t("Typical figures of its drivers; the slider sets your own")) {
        // what 100 km come to
        Segment { Row(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Words(L.t("Per 100 km"), 16.sp, c.text); Words(per?.let { litres(it) + " l" } ?: "–", 13.sp, c.sub, weight = FontWeight.Bold) }
            val cost = engine.fuelCostOf(100_000.0); val runs by animateFloatAsState((cost ?: 0.0).toFloat(), if (AppLook.anim) spring(0.9f, 160f) else snap(), label = "cost")
            Words(if (cost != null) formatMoney(prefs, runs.toDouble()) else "–", 30.sp, c.accent.read())
        } }
        Bar(L.t("Consumption"), ((per ?: 7.0) * 10).toFloat().coerceIn(30f, 160f), 30f..160f, { v -> if (mi) "${Math.round(2824.81 / v)} mpg" else litres(v / 10.0) + " l" }) { use(it / 10.0) }
        Pick(L.t("Your fuel"), listOf("B7" to L.t("Diesel"), "E10" to "E10", "E5" to L.t("Super")), prefs.s(PreferenceKeys.FUEL_TYPE, "B7")) { prefs.put(PreferenceKeys.FUEL_TYPE, it) }
        val price = prefs.s(PreferenceKeys.FUELPPL, "")
        if (small) { val v = price.replace(',', '.').toDoubleOrNull()?.takeIf { it > 0 }
            Bar(L.t("Fuel price"), (v ?: 165.0).toFloat().coerceIn(100f, 260f), 100f..260f, { x -> if (v == null && x == 165) "–" else formatMoney(prefs, x / 100.0) + " / l" }) { prefs.put(PreferenceKeys.FUELPPL, it.toString()) } }
        else SFieldItem(L.t("Fuel price") + " (${cur.currencyCode})", price, number = true) { s -> prefs.put(PreferenceKeys.FUELPPL, s.filter { it.isDigit() || it == '.' || it == ',' }.take(7)) }
    }
    Tiles(prefs.tile(L.t("Fuel stop on the way"), BoldGlyphs.fuel, PreferenceKeys.SMARTFUEL, true, L.t(if (mi) "Over about 95 miles" else "Over about 150 km"), "Fuel stop on the way"),
        prefs.tile(L.t("Live fuel cost"), DriveGlyphs.toll, PreferenceKeys.LIVE_FUEL, false, L.t("On the trip card and when you arrive"), "Live fuel cost"))
    PageTitle(L.t("Fuel prices"))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))) {
        KeyRow(BoldGlyphs.fuel, "Tankerkönig", L.t("Live prices in Germany"), prefs.s(PreferenceKeys.TANKERKOENIG_KEY, ""), "https://creativecommons.tankerkoenig.de", "Tankerkönig key (Germany)") { prefs.put(PreferenceKeys.TANKERKOENIG_KEY, it.trim()) }
    }
}

/** A key for a service: whether it's there at a glance, and opened, the field for it and where to get one. */
@Composable
internal fun KeyRow(sign: ImageVector, name: String, sub: String, value: String, page: String, find: String = name, set: (String) -> Unit) {
    val c = LocalVw.current; val ctx = LocalContext.current; val hit = LocalSettingHighlight.current == find
    var open by rememberSaveable(name) { mutableStateOf(false) }
    LaunchedEffect(hit) { if (hit) open = true }
    var text by remember(name) { mutableStateOf(value) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(c.surface2)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.heightIn(min = 72.dp).padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
            SignBox(sign, if (value.isBlank()) c.sub else LiveInk)
            Column(Modifier.weight(1f).padding(horizontal = 13.dp)) { Words(name, 16.5.sp, c.text); Words(if (value.isBlank()) sub else L.t("Key entered"), 13.sp, if (value.isBlank()) c.sub else LiveInk.read(), weight = FontWeight.Bold) }
            val turn = animateFloatAsState(if (open) 180f else 0f, if (AppLook.anim) spring(0.6f, 420f) else snap(), label = "turn")
            Icon(BoldGlyphs.down, null, tint = c.sub, modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = turn.value })
        }
        Reveal(open) { Column(Modifier.padding(start = 13.dp, end = 13.dp, bottom = 13.dp), Arrangement.spacedBy(9.dp)) {
            SField(text, { text = it; set(it) }, L.t("Paste a key"), true, false, width = 620.dp, fill = true)
            MorphBox(c.accent.copy(alpha = 0.24f).compositeOver(c.surface2), 23.dp, Modifier.fillMaxWidth().height(46.dp), {
                try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(page)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
            }) { Words(L.t("Get a key"), 15.sp, c.accent.read()) }
        } }
    }
}
