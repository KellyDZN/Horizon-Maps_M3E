package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.ThemePresets
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween

/** Day, night (and now) along the edge of a preview: joined buttons, the chosen one round and filled. */
@Composable
internal fun LightTabs(options: List<Pair<String, String>>, value: String, modifier: Modifier, pick: (String) -> Unit) {
    val c = LocalVw.current; val anim = AppLook.anim
    Row(modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        options.forEachIndexed { i, (id, label) ->
            val sel = id == value
            val a by animateDpAsState(if (sel || i == 0) 20.dp else 8.dp, if (anim) spring(0.6f, 420f) else snap(), label = "left")
            val b by animateDpAsState(if (sel || i == options.lastIndex) 20.dp else 8.dp, if (anim) spring(0.6f, 420f) else snap(), label = "right")
            val back by animateColorAsState(if (sel) c.accent else c.bg.copy(alpha = 1f), tween(if (anim) 200 else 0), label = "tab")
            MorphBox(back, a.coerceAtLeast(0.dp), Modifier.weight(1f).height(40.dp), { pick(id) }, endCorner = b.coerceAtLeast(0.dp)) { Words(label, 14.sp, if (sel) accentInk(c) else c.text) }
        }
    }
}

/** [sized]: with the road's name and the speedometer instead of the switch, each as large as it's set. */
/** The turn card as it is on the road, over a bit of map in your own colours for day or night. Low, so the settings under it keep the room. */
@Composable
internal fun TurnCardPreview(prefs: Prefs, engine: NavEngine, sized: Boolean = false) {
    var light by rememberSaveable { mutableStateOf("night") }
    val map = LocalMapVw.current ?: LocalVw.current
    val now = (if (light == "night") ThemePresets.currentMap(prefs) else ThemePresets.currentDay(prefs))
    val ink = remember(light, now) { MapInk((now ?: ThemePresets.side(ThemePresets.current(prefs), light == "night")).map) }
    val anim = AppLook.anim
    val land by animateColorAsState(ink.land, tween(if (anim) 260 else 0), label = "land"); val road by animateColorAsState(ink.roads, tween(if (anim) 260 else 0), label = "road")
    val main by animateColorAsState(ink.main, tween(if (anim) 260 else 0), label = "main"); val route by animateColorAsState(ink.route, tween(if (anim) 260 else 0), label = "route")
    Box(Modifier.fillMaxWidth().padding(bottom = 10.dp).height(212.dp).clip(RoundedCornerShape(28.dp))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val u = 1.dp.toPx()
            fun line(color: Color, wide: Float, x0: Float, y0: Float, x1: Float, y1: Float) = drawLine(color, androidx.compose.ui.geometry.Offset(x0 * w, y0 * h), androidx.compose.ui.geometry.Offset(x1 * w, y1 * h), wide * u, StrokeCap.Round)
            drawRect(land)
            line(road, 9f, -0.05f, 0.3f, 1.05f, 0.2f); line(road, 9f, 0.14f, -0.05f, 0.2f, 1.05f); line(main, 13f, -0.05f, 0.74f, 1.05f, 0.68f); line(road, 9f, 0.84f, -0.05f, 0.8f, 1.05f)
            for ((color, wide) in listOf(lerp(route, Color.Black, 0.45f) to 15f, route to 10f)) { line(color, wide, 0.5f, 1.05f, 0.5f, 0.714f); line(color, wide, 0.5f, 0.714f, 1.05f, 0.68f) }
        }
        // (never larger than leaves the switch free under the card)
        BoxWithConstraints(Modifier.fillMaxSize().clearAndSetSemantics { }, Alignment.TopCenter) {
            val d = LocalDensity.current; val k = (maxWidth / 500.dp).coerceAtMost(0.8f)
            CompositionLocalProvider(LocalVw provides map, LocalPageLook provides null, LocalTiles provides false, LocalFork provides false, LocalDensity provides Density(d.density * k, 1f)) {
                if (sized) {
                    fun pct(key: String, least: Int, most: Int, usual: Int = 100) = prefs.i(key, usual).coerceIn(least, most) / 100f
                    val text = pct(PreferenceKeys.MAIN_TEXT_SIZE, 70, 150, 95); val card = pct(PreferenceKeys.MAIN_CARD_SIZE, 70, 150); val speed = pct(PreferenceKeys.SPEED_SIZE, 50, 200); val name = pct(PreferenceKeys.ROAD_NAME_SIZE, 70, 200)
                    val base = d.density * k * 0.86f
                    Box(Modifier.requiredSize(500.dp, 212.dp / k).padding(12.dp)) {
                        Box(Modifier.align(Alignment.TopCenter)) { CompositionLocalProvider(LocalDensity provides Density(base * card, text)) { TurnSample(engine, turnDesign(engine)) } }
                        Box(Modifier.align(Alignment.BottomStart)) { CompositionLocalProvider(LocalDensity provides Density(base * 0.86f * speed, 1f)) { SpeedSample(engine, speedStyle(engine)) } }
                        Box(Modifier.align(Alignment.BottomCenter)) { CompositionLocalProvider(LocalDensity provides Density(base * name, 1f)) {
                            Box(Modifier.background(map.surface.copy(alpha = 1f), RoundedCornerShape(18.dp)).padding(horizontal = 14.dp, vertical = 6.dp)) { Words("Hauptstraße", 16.sp, map.text) } } }
                    }
                } else Box(Modifier.requiredSize(500.dp, 212.dp / k).padding(top = 14.dp, start = 14.dp, end = 14.dp), Alignment.TopCenter) { TurnSample(engine, turnDesign(engine)) }
            }
        }
        if (!sized) LightTabs(listOf("day" to L.t("Day"), "night" to L.t("Night")), light, Modifier.align(Alignment.BottomCenter)) { light = it }
    }
}
