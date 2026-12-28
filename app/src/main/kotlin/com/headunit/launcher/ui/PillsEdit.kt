package com.headunit.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.headunit.launcher.AppLook
import com.headunit.launcher.HudSpots
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.ui.springMenu as spring

/** The lower part of the screen while navigating, 411 wide: how tall a round display with its gap is, and the trip card's edge under them. */
private const val CELL = 112f; private const val WIDE = 411f; private const val FOOT = 58f

/** The four round displays where they stand while navigating. Held and dragged, one changes sides or swaps with another, just as there. */
@Composable
internal fun PillsEditor(prefs: Prefs, engine: NavEngine) = Segment {
    val c = LocalVw.current
    val saved = prefs.s(PreferenceKeys.HUD_SPOTS, "")
    // (the side the speedometer starts on, as the screen works it out)
    val wheelLeft = prefs.s(PreferenceKeys.DRIVE, "") == "lhd" || (prefs.s(PreferenceKeys.DRIVE, "") == "" && prefs.s(PreferenceKeys.COUNTRYDETECTED, "").let { it.isNotBlank() && it.uppercase() !in com.headunit.launcher.KEEP_LEFT })
    val mir = when (prefs.s(PreferenceKeys.CARDS_SIDE, "auto")) { "left" -> false; "right" -> true; else -> wheelLeft }
    val spots = HudSpots.of(saved, prefs.s(PreferenceKeys.SPEED_SIDE, "auto").let { if (it == "auto") mir else it == "left" }, prefs.s(PreferenceKeys.WX_HUD_SIDE, "speed") != "other")
    Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Words(L.t("Round displays"), 16.sp, c.text)
                Text(L.t("Hold a round display and drag it to move it to the other side or swap it with another"), color = c.sub, fontSize = 13.sp, lineHeight = 17.sp)
            }
            if (saved.isNotEmpty()) SButton(L.t("Reset")) { prefs.put(PreferenceKeys.WX_HUD_Y, 0); prefs.put(PreferenceKeys.HUD_SPOTS, "") }
        }
        Board(prefs, engine, spots)
    }
}

@Composable
private fun Board(prefs: Prefs, engine: NavEngine, spots: HudSpots) {
    val map = LocalMapVw.current ?: LocalVw.current
    val rows = maxOf(spots.left.size, spots.right.size, 2)
    val tall by animateFloatAsState(rows * CELL + FOOT + 26f, if (AppLook.anim) spring(0.85f, 380f) else snap(), label = "tall")
    BoxWithConstraints(Modifier.padding(top = 11.dp).fillMaxWidth()) {
        val d = LocalDensity.current; val k = maxWidth / WIDE.dp
        Box(Modifier.fillMaxWidth().height((tall * k).dp).clip(RoundedCornerShape(24.dp)).background(if (map.dark) Color(0xFF0B0C10) else Color(0xFFE9ECF2))) {
            CompositionLocalProvider(LocalVw provides map, LocalPageLook provides null, LocalTiles provides false, LocalFork provides false, LocalDensity provides Density(d.density * k, 1f)) {
                Box(Modifier.requiredSize(WIDE.dp, tall.dp)) { MapGround(); Displays(prefs, engine, spots) }
            }
        }
    }
}

@Composable
private fun BoxScope.Displays(prefs: Prefs, engine: NavEngine, spots: HudSpots) {
    val c = LocalVw.current; val u = LocalDensity.current.density
    val mover = remember { HudMover() }
    var box by remember { mutableStateOf(Rect.Zero) }
    val margin = 16f; val r = 52f
    fun targets(id: String): List<HudTarget> {
        val out = ArrayList<HudTarget>()
        for (o in HudSpots.ALL) if (o != id) mover.at[o]?.let { out += HudTarget(it.center, minOf(it.width, it.height) / 2, o, spots.isLeft(o)) }
        val toLeft = !spots.isLeft(id); val n = if (toLeft) spots.left.size else spots.right.size
        // (no room above a column that fills the picture yet: right at its top edge then)
        val y = (box.bottom - (FOOT + 8f + n * CELL + r) * u).coerceAtLeast(box.top + r * 0.6f * u)
        out += HudTarget(Offset(if (toLeft) box.left + (margin + r) * u else box.right - (margin + r) * u, y), r * u, null, toLeft)
        return out
    }
    fun drop(id: String, t: HudTarget?): Boolean {
        if (t == null) return false
        prefs.put(PreferenceKeys.WX_HUD_Y, 0)
        prefs.put(PreferenceKeys.HUD_SPOTS, (if (t.id != null) spots.swap(id, t.id) else spots.move(id, t.left)).toString())
        return true
    }
    // the trip card's edge, so it's clear where this is on the screen
    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(FOOT.dp).background(c.surface.copy(alpha = 1f), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)).padding(horizontal = 26.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(10.dp).background(c.accent, RoundedCornerShape(5.dp))) { Box(Modifier.align(Alignment.CenterStart).size(6.dp, 26.dp).background(c.text, RoundedCornerShape(3.dp))) }
    }
    Box(Modifier.fillMaxSize().onGloballyPositioned { val p = it.positionInRoot(); val q = Rect(p, Size(it.size.width.toFloat(), it.size.height.toFloat())); if (box != q) box = q }) {
        for (id in HudSpots.ALL) key(id) {
            val left = spots.isLeft(id); val to = spots.under(id).size * CELL
            val y = remember(mover.landed[id], left) { Animatable(to) }
            LaunchedEffect(y, to) { if (AppLook.anim) y.animateTo(to, spring(0.85f, 420f)) else y.snapTo(to) }
            Box(Modifier.align(if (left) AbsoluteAlignment.BottomLeft else AbsoluteAlignment.BottomRight).padding(start = margin.dp, end = margin.dp, bottom = (FOOT + 8f).dp)
                .absoluteOffset { IntOffset(0, -Math.round(y.value * density)) }.zIndex(if (mover.id == id || mover.other == id) 2f else 0f)
                .liftable(mover, id, true, { targets(id) }) { t, _ -> drop(id, t) }) {
                val speed = speedStyle(engine); val trip = tripStyle(prefs); val bend = bendStyle(prefs)
                // (one that's switched off is faint, but keeps its place)
                val lit = when (id) { "trip" -> trip != "off"; "bend" -> bend != "off"; "wx" -> prefs.b(PreferenceKeys.WX_HUD, true); else -> true }
                Box(Modifier.size(104.dp).graphicsLayer { alpha = if (lit) 1f else 0.28f }, Alignment.Center) {
                    when (id) {
                        "speed" -> SpeedSample(engine, speed)
                        "trip" -> TripHudSample(engine, if (trip == "off") "seg" else trip)
                        "bend" -> BendSample(if (bend == "off") "next" else bend)
                        else -> WeatherPill()
                    }
                    // (the examples take no touches of their own)
                    Box(Modifier.matchParentSize().pointerInput(Unit) { })
                }
            }
        }
        HudPlaces(mover, Modifier.zIndex(1f))
    }
}
