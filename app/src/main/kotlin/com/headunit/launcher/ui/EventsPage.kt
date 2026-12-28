package com.headunit.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys

/*
 * The trip card's page of what's ahead: everything on the route bar, with what's known about it. Three designs (Settings > HUD):
 * "a" a list under a summary, "b" the next one big, "c" along a drawn road.
 */

internal fun eventsLook(engine: NavEngine): String = engine.prefs.s(PreferenceKeys.EVENTS_LOOK, "b")

/** One thing ahead as shown: [dist] metres and [secs] seconds away, [note] what else is known, [delay] minutes lost. */
internal class Coming(val id: String, val icon: ImageVector, val color: Color, val title: String, val note: String, val delay: Int, val dist: Double, val secs: Double, val kind: String, val waze: Boolean, val off: Double = 0.0, val span: Double = 0.0, val src: String = "", val limit: Int = 0) {
    /** [note], and who says so. */
    fun says(engine: NavEngine) = (listOf(note) + if (engine.prefs.b(com.headunit.launcher.PreferenceKeys.SHOW_SOURCE, true)) src.map { com.headunit.launcher.WarnArt.name(it).replace("OpenStreetMap", if (src.length > 1) "OSM" else "OpenStreetMap") } else emptyList()).filter { it.isNotEmpty() }.joinToString(" · ")
}

/** The page's colours are for white signs on dark: brighter here, where the sign itself has the colour. */
private fun Color.bright() = lerp(this, Color.White, 0.22f)

@Composable
internal fun EventsPage(engine: NavEngine, list: List<Coming>, look: String, height: Dp, onTouch: () -> Unit, show: (Coming) -> Unit = {}) {
    val state = rememberLazyListState()
    val drag by state.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(drag) { if (drag) onTouch() }
    val row = if (LocalSampleDesign.current == null) 53.dp else 0.dp
    if (list.isEmpty()) {
        Column(Modifier.fillMaxWidth().height(height)) { Clear(height - row); if (row > 0.dp) RestAreas(engine, onTouch) }
        return
    }
    Column(Modifier.fillMaxWidth().height(height)) {
    EventsList(engine, list, look, height - row, state, show)
    if (row > 0.dp) RestAreas(engine, onTouch)
    }
}

/** Rest areas along the way, looked for only while this is on (until the end of the route). */
@Composable
private fun RestAreas(engine: NavEngine, onTouch: () -> Unit) {
    val c = LocalVw.current; val on = engine.servicesOn
    val fill by androidx.compose.animation.animateColorAsState(if (on) lerp(c.tile, c.accent, 0.2f).copy(alpha = 1f) else c.tile, androidx.compose.animation.core.tween(220), label = "rest")
    Row(Modifier.padding(top = 3.dp).fillMaxWidth().height(50.dp).background(fill, RoundedCornerShape(25.dp)).padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(BoldGlyphs.cafe, null, tint = if (on) c.accent else c.sub, modifier = Modifier.size(23.dp))
        Words(L.t("Look for rest areas"), 15.sp, c.text, Modifier.weight(1f).padding(horizontal = 11.dp))
        SpringSwitch(on) { onTouch(); engine.showServices(it) }
    }
}

@Composable
private fun EventsList(engine: NavEngine, list: List<Coming>, look: String, height: Dp, state: androidx.compose.foundation.lazy.LazyListState, show: (Coming) -> Unit) {
    val sum = list.sumOf { it.delay }
    LazyColumn(Modifier.fillMaxWidth().height(height).clip(RoundedCornerShape(if (look == "b") 32.dp else 26.dp)), state, verticalArrangement = Arrangement.spacedBy(if (look == "c") 0.dp else 3.dp)) {
        when (look) {
            "a" -> {
                item("sum") { Summary(list, sum, Modifier.rise(0).padding(bottom = 5.dp)) }
                itemsIndexed(list, key = { _, e -> e.id }) { i, e -> EventRow(engine, e, i, list.size, { show(e) }, Modifier.animateItem().then(if (i < 6) Modifier.rise(i + 1) else Modifier)) }
            }
            "c" -> {
                itemsIndexed(list, key = { _, e -> e.id }) { i, e -> RoadRow(engine, e, i, list.size, { show(e) }, Modifier.animateItem()) }
                if (sum > 0) item("sum") { Lost(sum, Modifier.rise(5).padding(top = 5.dp)) }
            }
            else -> {
                item("next") { key(list[0].id) { Next(engine, list[0], { show(list[0]) }, Modifier.rise(0).padding(bottom = 5.dp)) } }
                val rest = list.drop(1)
                itemsIndexed(rest, key = { _, e -> e.id }) { i, e -> EventRow(engine, e, i, rest.size, { show(e) }, Modifier.animateItem().then(if (i < 6) Modifier.rise(i + 1) else Modifier)) }
            }
        }
    }
}

@Composable
private fun Clear(height: Dp) {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().height(height).background(c.tile, RoundedCornerShape(32.dp)), Arrangement.spacedBy(12.dp, Alignment.CenterVertically), Alignment.CenterHorizontally) {
        Box(Modifier.rise(0).size(86.dp).background(Good.copy(alpha = 0.2f), RoundedCornerShape(32.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.CheckCircle, null, tint = Good, modifier = Modifier.size(50.dp)) }
        Words(L.t("No warnings ahead"), 19.sp, c.text, Modifier.rise(1))
    }
}

@Composable
private fun room(engine: NavEngine, e: Coming) = (indexRoom(engine, e.src, 45.dp, 0.38f) - 4.dp).coerceAtLeast(0.dp)

@Composable
private fun late(): Color = if (LocalVw.current.surface.luminance() > 0.5f) Color(0xFFB26A00) else Color(0xFFFFB74D)

private fun soon(secs: Double): String = if (secs < 0) "" else L.t("in {0}", Geo.fmtDur(maxOf(60.0, secs)))

/** What there is ahead, counted. */
@Composable
private fun Summary(list: List<Coming>, sum: Int, modifier: Modifier) {
    val c = LocalVw.current
    val kinds = remember(list) { list.groupBy { it.icon }.map { (i, l) -> Triple(i, l[0].color, l.size) }.take(if (sum > 0) 4 else 5) }
    Row(modifier.fillMaxWidth().height(46.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        val n = kinds.size + if (sum > 0) 1 else 0
        @Composable fun RowScope.chip(i: Int, wide: Float, icon: ImageVector, tint: Color, text: String) {
            val a = if (i == 0) 23.dp else 8.dp; val b = if (i == n - 1) 23.dp else 8.dp
            Row(Modifier.weight(wide).fillMaxHeight().background(c.tile, RoundedCornerShape(a, b, b, a)), Arrangement.Center, Alignment.CenterVertically) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(22.dp)); Words(text, 16.sp, c.text, Modifier.padding(start = 6.dp))
            }
        }
        if (sum > 0) chip(0, 2f, BoldGlyphs.clock, late(), L.t("+{0} min", sum))
        kinds.forEachIndexed { i, (icon, tint, count) -> chip(i + if (sum > 0) 1 else 0, 1f, icon, tint.bright().read(), "$count") }
    }
}

@Composable
private fun Lost(sum: Int, modifier: Modifier) {
    val c = LocalVw.current
    Row(modifier.fillMaxWidth().height(50.dp).background(c.tile, RoundedCornerShape(25.dp)).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(BoldGlyphs.clock, null, tint = late(), modifier = Modifier.size(24.dp))
        Words(L.t("Time lost on the way"), 15.sp, c.text, Modifier.weight(1f).padding(horizontal = 10.dp))
        Words(L.t("+{0} min", sum), 18.sp, late())
    }
}

/** A row that shows its place on the map when tapped: it gives a little while it's held. */
@Composable
private fun Modifier.tapped(tap: () -> Unit): Modifier {
    if (LocalSampleDesign.current != null) return this
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val held by src.collectIsPressedAsState()
    val press = animateFloatAsState(if (held && AppLook.anim) 1f else 0f, spring(0.5f, 600f), label = "row")
    return graphicsLayer { val k = 1f - 0.035f * press.value; scaleX = k; scaleY = k }.clickable(src, null, onClickLabel = L.t("Map"), onClick = tap)
}

@Composable
private fun EventRow(engine: NavEngine, e: Coming, i: Int, n: Int, tap: () -> Unit, modifier: Modifier) {
    val c = LocalVw.current
    val top = if (i == 0) 26.dp else 8.dp; val low = if (i == n - 1) 26.dp else 8.dp
    Row(modifier.fillMaxWidth().height(62.dp).tapped(tap).background(c.tile, RoundedCornerShape(top, top, low, low)).padding(start = 9.dp, end = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        if (e.kind == "camera") WarnSign(engine, com.headunit.launcher.WazeLink.CAMERA, e.limit, e.src, 45.dp, c.tile.compositeOver(c.surface.copy(alpha = 1f)), small = 0.38f)
        else Box(contentAlignment = Alignment.Center) { Box(Modifier.size(45.dp).background(e.color.copy(alpha = 0.24f).compositeOver(c.tile.compositeOver(c.surface.copy(alpha = 1f))), RoundedCornerShape(17.dp)), contentAlignment = Alignment.Center) { Icon(e.icon, null, tint = e.color.bright().read(), modifier = Modifier.size(26.dp)) }
            SourceIndex(engine, e.src, 45.dp, c.tile.compositeOver(c.surface.copy(alpha = 1f)), small = 0.38f) }
        What(engine, e, 16.5f, Modifier.weight(1f).padding(start = 12.dp + room(engine, e), end = 12.dp))
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy((-3).dp)) {
            Words(Geo.fmtDist(e.dist, engine.imperial), 17.sp, c.text)
            val s = soon(e.secs); if (s.isNotEmpty()) Words(s, 12.5.sp, c.sub, weight = FontWeight.Bold)
        }
    }
}

@Composable
private fun What(engine: NavEngine, e: Coming, size: Float, modifier: Modifier) {
    val note = e.says(engine)
    val c = LocalVw.current
    Column(modifier, verticalArrangement = Arrangement.spacedBy((-3).dp)) {
        Row { Words(e.title, size.sp, c.text, Modifier.weight(1f, fill = false)); if (e.delay > 0) Words(L.t("+{0} min", e.delay), 13.sp, late(), Modifier.padding(start = 6.dp).align(Alignment.CenterVertically)) }
        if (note.isNotEmpty()) Words(note, 12.5.sp, c.sub, weight = FontWeight.Bold)
    }
}

/** Design B's first: big, in its own colour, with a bar that fills as you come up to it. */
@Composable
private fun Next(engine: NavEngine, e: Coming, tap: () -> Unit, modifier: Modifier) {
    val c = LocalVw.current
    val solid = c.surface.copy(alpha = 1f)
    // (from where it became the next one)
    var from by remember { mutableStateOf(maxOf(e.dist, 1.0)) }
    if (e.dist > from) from = e.dist
    val done = if (LocalSampleDesign.current != null) 0.58f else (1.0 - e.dist / from).toFloat().coerceIn(0f, 1f)
    val bar = animateFloatAsState(done, if (AppLook.anim) spring(0.9f, 60f) else snap(), label = "near")
    val beat = rememberPulse(AppLook.anim && e.dist < 1000 && LocalSampleDesign.current == null, 700, 1f, 1.1f)
    val tint = e.color.bright()
    Column(modifier.fillMaxWidth().tapped(tap).clip(RoundedCornerShape(32.dp)).background(Brush.linearGradient(listOf(e.color.copy(alpha = 0.46f).compositeOver(solid), e.color.copy(alpha = 0.18f).compositeOver(solid)))).padding(15.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (e.kind == "camera") WarnSign(engine, com.headunit.launcher.WazeLink.CAMERA, e.limit, e.src, 58.dp, solid, Modifier.graphicsLayer { val s = beat.value.coerceAtLeast(1f); scaleX = s; scaleY = s }, small = 0.38f)
            else Box(contentAlignment = Alignment.Center) { Box(Modifier.size(58.dp).graphicsLayer { val s = beat.value.coerceAtLeast(1f); scaleX = s; scaleY = s }.background(tint, CircleShape), contentAlignment = Alignment.Center) { Icon(e.icon, null, tint = Color(0xFF14162A), modifier = Modifier.size(34.dp)) }
                SourceIndex(engine, e.src, 58.dp, solid, small = 0.38f) }
            Column(Modifier.weight(1f).padding(start = 12.dp + room(engine, e), end = 12.dp), verticalArrangement = Arrangement.spacedBy((-3).dp)) {
                Words(L.t("Next up"), 12.5.sp, tint.read())
                Words(e.title, 21.sp, c.text)
                val note = e.says(engine)
                if (note.isNotEmpty()) Words(note, 13.sp, c.text.copy(alpha = 0.78f), weight = FontWeight.Bold)
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy((-3).dp)) {
                Words(Geo.fmtDist(e.dist, engine.imperial), 25.sp, c.text)
                val s = listOf(soon(e.secs), if (e.delay > 0) L.t("+{0} min", e.delay) else "").filter { it.isNotEmpty() }.joinToString(" · ")
                if (s.isNotEmpty()) Words(s, 13.sp, tint.read())
            }
        }
        val back = c.text.copy(alpha = 0.14f)
        Box(Modifier.fillMaxWidth().height(12.dp).drawBehind {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(back, cornerRadius = r)
            drawRoundRect(tint, size = Size(maxOf(size.height, size.width * bar.value), size.height), cornerRadius = r)
        })
    }
}

/** Design C: hanging on a drawn road, in order; the stretch of a hold-up in its colour. */
@Composable
private fun RoadRow(engine: NavEngine, e: Coming, i: Int, n: Int, tap: () -> Unit, modifier: Modifier) {
    val c = LocalVw.current
    val top = if (i == 0) 28.dp else 0.dp; val low = if (i == n - 1) 28.dp else 0.dp
    val road = if (e.kind == "jam" || e.kind == "accident" || e.kind == "closed") Bad else if (e.kind == "works") Color(0xFFFF9A3D) else c.accent
    Row(modifier.fillMaxWidth().height(63.dp).tapped(tap).background(c.tile, RoundedCornerShape(top, top, low, low)).padding(end = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Words(Geo.fmtDist(e.dist, engine.imperial), 14.sp, c.text, Modifier.width(66.dp).padding(start = 10.dp))
        Box(Modifier.width(44.dp).fillMaxHeight().drawBehind {
            val w = 8.dp.toPx(); val x = size.width / 2; val mid = size.height / 2
            if (i > 0) drawLine(c.accent, Offset(x, 0f), Offset(x, mid), w)
            if (i < n - 1) drawLine(road, Offset(x, mid), Offset(x, size.height), w)
        }, contentAlignment = Alignment.Center) {
            if (e.kind == "camera") WarnSign(engine, com.headunit.launcher.WazeLink.CAMERA, e.limit, e.src, 46.dp, c.tile.compositeOver(c.surface.copy(alpha = 1f)), Modifier.rise(i), small = 0.38f)
            else Box(contentAlignment = Alignment.Center) { Box(Modifier.rise(i).size(48.dp).background(c.tile.compositeOver(c.surface.copy(alpha = 1f)), CircleShape).padding(4.dp).background(e.color.bright(), CircleShape), contentAlignment = Alignment.Center) { Icon(e.icon, null, tint = Color(0xFF14162A), modifier = Modifier.size(23.dp)) }
                SourceIndex(engine, e.src, 46.dp, c.tile.compositeOver(c.surface.copy(alpha = 1f)), small = 0.38f) }
        }
        What(engine, e, 16.5f, Modifier.weight(1f).padding(start = 11.dp + room(engine, e), end = 11.dp).rise(i))
        if (e.secs >= 0) Words(Geo.fmtDur(maxOf(60.0, e.secs)), 13.sp, c.sub, weight = FontWeight.Bold)
    }
}

// ---------------------------------------------------------------- an example for the settings

@Composable
internal fun EventsSample(engine: NavEngine, look: String) {
    val list = remember(L.locale, engine.imperial) {
        val u = if (engine.imperial) "40 mph" else "60 km/h"
        listOf(Coming("1", Icons.Rounded.Construction, Color(0xFFE8771A), L.t("Roadworks"), Geo.fmtDist(1100.0, engine.imperial) + " · " + u, 2, 2400.0, 180.0, "works", false, src = "m"),
            Coming("2", Icons.Rounded.Traffic, Color(0xFFE5484D), L.t("Traffic jam"), Geo.fmtDist(1800.0, engine.imperial), 7, 6800.0, 480.0, "jam", false, src = "wt"),
            Coming("3", Icons.Rounded.PhotoCamera, Color(0xFFE5484D), L.t("Speed camera"), u, 0, 9100.0, 840.0, "camera", false, src = "wo", limit = 70),
            Coming("4", Icons.Rounded.LocalPolice, Color(0xFF4C8DFF), L.t("Police"), "", 0, 13_000.0, 1080.0, "incident", false))
    }
    androidx.compose.runtime.CompositionLocalProvider(LocalVw provides deepVw(LocalVw.current), LocalSampleDesign provides look) {
        Box(Modifier.fillMaxSize().background(LocalVw.current.surface.copy(alpha = 1f)).padding(12.dp)) { EventsPage(engine, list, look, 280.dp, { }) }
    }
}
