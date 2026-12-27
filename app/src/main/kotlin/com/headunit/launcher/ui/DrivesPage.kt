package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.TripOrigin
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Clock
import com.headunit.launcher.DriveData
import com.headunit.launcher.DriveHead
import com.headunit.launcher.DriveMath
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.LL
import com.headunit.launcher.NavEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * The drives you've made: the last five (one can still be saved afterwards) and the saved ones, and a page for each with its road on
 * the map: how fast, where minutes were gained and lost, where you were at any minute, and all its figures. The map is the app's own,
 * seen through a frame in the page, so it can be moved and zoomed as ever.
 */

private val Won = Color(0xFF4FD18B)
private val Lost = Color(0xFFFF5D5D)
private val Rest = Color(0xFFC9B6FF)
private val Stand = Color(0xFFFFB14A)

@Composable private fun won() = Won.read()
@Composable private fun lost() = Lost.read()

/** 151 seconds: "2:31". */
private fun ms(s: Double): String { val n = Math.round(Math.abs(s)).toInt(); return "%d:%02d".format(n / 60, n % 60) }
private fun plus(s: Double) = (if (s < 0) "−" else "+") + ms(s)
/** A length of time: "24:01 min", from an hour on "1:24 h". */
private fun long(s: Int): String = if (s < 3600) "%d:%02d min".format(s / 60, s % 60) else "%d:%02d h".format(s / 3600, s % 3600 / 60)
private fun corners(i: Int, n: Int, out: Dp = 24.dp, inner: Dp = 7.dp) = RoundedCornerShape(if (i == 0) out else inner, if (i == 0) out else inner, if (i == n - 1) out else inner, if (i == n - 1) out else inner)

private fun name(h: DriveHead): String = if (h.from.isBlank() && h.to.isBlank()) L.t("Drive") else if (h.from.isBlank()) h.to else if (h.to.isBlank()) h.from else "${h.from} → ${h.to}"
private fun day(id: Long) = Clock.format("EEE d MMM, ").format(java.util.Date(id))

@Composable
internal fun DrivesPage(engine: NavEngine) {
    val d = engine.drives
    // (a route picked somewhere else, by voice or from another app: the map is needed)
    LaunchedEffect(engine.route != null, engine.previewing) { if (engine.route != null) d.close() }
    val fixed = Density(LocalDensity.current.density, 1f)
    CompositionLocalProvider(LocalVw provides deepVw(navVw(LocalVw.current)), LocalDensity provides fixed) {
        val list by produceState<List<DriveHead>?>(null, d.version) { value = withContext(Dispatchers.IO) { d.store.all() } }
        val id = d.shown
        if (id == null) DriveList(engine, list) else {
            val head = list?.firstOrNull { it.id == id }
            DrivePage(engine, id, head)
        }
    }
}

// ---------------------------------------------------------------- the list

@Composable
private fun DriveList(engine: NavEngine, list: List<DriveHead>?) {
    val c = LocalVw.current
    val d = engine.drives
    val back = rememberBackProgress(true) { d.close() }
    Column(Modifier.fillMaxSize().backShrink(back).background(c.surface.copy(alpha = 1f)).pointerInput(Unit) { detectTapGestures { } }, horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 620.dp).fillMaxSize()) {
            Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 14.dp, top = 16.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Words(L.t("Drives"), 28.sp, c.text, Modifier.weight(1f))
                MorphBox(quietTile(), 24.dp, Modifier.size(56.dp, 48.dp), { d.close() }) { Icon(BoldGlyphs.cross, L.t("Close"), tint = c.text, modifier = Modifier.size(23.dp).turning(it, 90f)) }
            }
            val all = list ?: return@Column
            if (all.isEmpty()) {
                Column(Modifier.fillMaxWidth().padding(top = 70.dp, start = 30.dp, end = 30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(BoldGlyphs.route, null, tint = c.accent, modifier = Modifier.size(52.dp))
                    Text(L.t("Your drives appear here by themselves"), color = c.sub, fontSize = 16.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
                return@Column
            }
            val recent = all.take(5); val saved = all.filter { it.saved }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                item { Words(L.t("Last 5 drives"), 14.sp, c.sub, Modifier.padding(start = 10.dp, top = 6.dp, bottom = 5.dp)) }
                itemsIndexed(recent, key = { _, h -> h.id }) { i, h -> RecentRow(engine, h, corners(i, recent.size)) }
                if (saved.isNotEmpty()) item { Words(L.t("{0} saved", saved.size), 14.sp, c.sub, Modifier.padding(start = 10.dp, top = 15.dp, bottom = 5.dp)) }
                itemsIndexed(saved, key = { _, h -> -h.id }) { i, h -> SavedRow(engine, h, corners(i, saved.size, 27.dp)) }
            }
        }
    }
}

@Composable
private fun quietTile(): Color { val c = LocalVw.current; return c.sub.copy(alpha = 0.16f).compositeOver(c.surface.copy(alpha = 1f)) }

@Composable
private fun RecentRow(engine: NavEngine, h: DriveHead, shape: RoundedCornerShape) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().clip(shape).background(c.tile).clickable { engine.drives.show(h.id) }.padding(start = 17.dp, end = 9.dp).height(62.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
            Words(name(h), 16.sp, c.text)
            Words(day(h.id) + " · " + Geo.fmtDist(h.metres, engine.imperial), 12.5.sp, c.sub, weight = FontWeight.Bold)
        }
        val green = won()
        Row(Modifier.height(42.dp).clip(CircleShape).background(if (h.saved) green.copy(alpha = 0.17f) else c.accent).clickable { engine.drives.save(h.id, !h.saved) }.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            val ink = if (h.saved) green else accentInk(c)
            Icon(if (h.saved) Icons.Rounded.Check else Icons.Rounded.Bookmark, null, tint = ink, modifier = Modifier.size(19.dp))
            Words(if (h.saved) L.t("Saved") else L.t("Save"), 14.sp, ink, Modifier.padding(start = 5.dp))
        }
    }
}

@Composable
private fun SavedRow(engine: NavEngine, h: DriveHead, shape: RoundedCornerShape) {
    val c = LocalVw.current
    val k = if (engine.imperial) 2.23694 else 3.6
    Row(Modifier.fillMaxWidth().clip(shape).background(c.tile).clickable { engine.drives.show(h.id) }.padding(start = 10.dp, end = 13.dp).height(86.dp), verticalAlignment = Alignment.CenterVertically) {
        val ground = remember { Color(android.graphics.Color.parseColor(engine.map.landInk())) }
        Canvas(Modifier.size(66.dp).clip(RoundedCornerShape(18.dp)).background(ground)) {
            val m = 11.dp.toPx(); val s = size.width - 2 * m
            fun at(i: Int) = Offset(m + h.road[2 * i] * s, m + h.road[2 * i + 1] * s)
            for (i in 0 until minOf(h.road.size / 2, h.pace.size) - 1) drawLine(Color(DriveMath.colour((h.pace[i] + h.pace[i + 1]) / 2.0)), at(i), at(i + 1), 5.dp.toPx(), StrokeCap.Round)
        }
        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy((-1).dp)) {
            Words(name(h), 17.sp, c.text)
            Words(day(h.id), 12.5.sp, c.sub, weight = FontWeight.Bold)
            Words(long(h.drive) + "   " + Geo.fmtDist(h.metres, engine.imperial) + "   Ø " + Math.round(h.avg * k), 13.5.sp, c.text)
        }
        h.net?.let { n -> val ink = if (n < 0) lost() else won(); Box(Modifier.height(34.dp).background(ink.copy(alpha = 0.17f), CircleShape).padding(horizontal = 11.dp), contentAlignment = Alignment.Center) { Words(plus(n), 14.5.sp, ink) } }
    }
}

// ---------------------------------------------------------------- one drive

private class Shown(val d: DriveData) {
    val along = DriveMath.along(d)
    val pieces = DriveMath.pieces(d, along)
    val won = pieces.filter { it > 0 }.sum()
    val lost = -pieces.filter { it < 0 }.sum()
    /** Stands long enough to say so. */
    val stops = d.halts.filter { it.rest || it.secs >= 25 }
}

/** The stretches of the road between points, each in the colour [of] gives it; neighbours of the same colour are one line. */
private fun lines(d: DriveData, of: (Int) -> Int): List<Pair<String, List<LL>>> {
    val out = ArrayList<Pair<String, List<LL>>>()
    var i = 0
    val n = d.pts.size - 1
    while (i < n) {
        val c = of(i); var j = i
        while (j + 1 < n && of(j + 1) == c) j++
        out += "#%06X".format(c and 0xFFFFFF) to d.pts.subList(i, j + 2).toList()
        i = j + 1
    }
    return out
}

@Composable
private fun DrivePage(engine: NavEngine, id: Long, head: DriveHead?) {
    val c = LocalVw.current
    val drives = engine.drives
    val fill = c.surface.copy(alpha = 1f)
    val data by produceState<Shown?>(null, id) { value = withContext(Dispatchers.IO) { drives.store.read(id)?.let { Shown(it) } }; if (value == null) drives.shown = null }
    var tab by remember { mutableIntStateOf(0) }
    var menu by remember { mutableStateOf(false) }
    var sure by remember { mutableStateOf(false) }
    // the speeds picked: 0 all, 1 just that step, 2 it and faster, 3 it and slower
    var mode by remember { mutableIntStateOf(0) }
    var step by remember { mutableIntStateOf(-1) }
    val second = remember(id) { mutableIntStateOf(-1) }
    val fromList = remember { head != null && drives.ended != id }
    fun leave() { engine.map.setDrive(emptyList(), emptyList()); if (fromList) drives.shown = null else drives.close() }
    val away = remember { Animatable(if (AppLook.anim) 1f else 0f) }
    LaunchedEffect(Unit) { away.animateTo(0f, tween(340, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f))) }
    val pulled = rememberBackProgress(true) { leave() }
    fun off() = maxOf(away.value, pulled.value * 0.3f)
    LaunchedEffect(sure) { if (sure) { delay(4000); sure = false } }

    var box by remember { mutableStateOf(Rect.Zero) }
    var hole by remember { mutableStateOf(Rect.Zero) }
    val dens = LocalDensity.current
    val s = data
    fun fit() {
        val road = s?.d?.pts ?: return
        if (box.height < 1f || hole.height < 1f) return
        val m = with(dens) { 34.dp.toPx() }; val low = with(dens) { 74.dp.toPx() }
        val few = if (road.size > 400) road.filterIndexed { i, _ -> i % (road.size / 300) == 0 } + road.last() else road
        engine.fitDrive(few, (hole.left - box.left + m) / box.width.toDouble(), (hole.top - box.top + m) / box.height.toDouble(), (box.right - hole.right + m * 1.6f) / box.width.toDouble(), (box.bottom - hole.bottom + low) / box.height.toDouble())
    }
    // (once the frame has settled, not each time the page under it is swapped)
    LaunchedEffect(s, box.width, hole.width) { if (s != null) { delay(140); fit() } }

    // ---- the road on the map
    val k = if (engine.imperial) 0.621371 else 1.0
    val dark = c.dark
    val accent = c.accent.toArgb()
    LaunchedEffect(s, tab, mode, step, dark) {
        val x = s ?: return@LaunchedEffect
        val d = x.d
        val pale = if (dark) 0x2A3148 else 0xB4BCCB
        val ends = listOf(d.pts.first() to "start", d.pts.last() to "end")
        val stops = x.stops.map { d.pts[it.at] to (if (it.rest) "rest" else "stand") }
        fun speeds(on: BooleanArray?) = lines(d) { i -> if (on != null && !on[i]) pale else DriveMath.colour((DriveMath.speed(d, i) / 5).toInt() * 5 + 2.5) }
        when (tab) {
            0 -> {
                val l = withContext(Dispatchers.Default) {
                    speeds(if (mode == 0) null else DriveMath.calm(BooleanArray(d.pts.size - 1) { i -> val q = (DriveMath.speed(d, i) * k / 10).toInt(); when (mode) { 1 -> q == step; 2 -> q >= step; else -> q <= step } }, x.along, 120.0))
                }
                engine.map.setDrive(l, if (mode == 0) ends.take(1) + stops + ends.drop(1) else ends)
            }
            1 -> {
                val whole = x.along.last()
                val l = withContext(Dispatchers.Default) { lines(d) { i -> if (x.pieces.isEmpty()) accent else x.pieces[DriveMath.pieceAt((x.along[i] + x.along[i + 1]) / 2, whole)].let { if (it > 5) 0x4FD18B else if (it < -5) 0xFF5D5D else 0x8B93B5 } } }
                engine.map.setDrive(l, ends.take(1) + stops + ends.drop(1))
            }
            2 -> snapshotFlow { second.intValue }.conflate().collect { sec ->
                val at = DriveMath.at(d, if (sec < 0) 0 else sec)
                val road = if (sec < 0) listOf("#%06X".format(accent and 0xFFFFFF) to d.pts) else listOf("#%06X".format(pale) to d.pts.subList(at, d.pts.size).toList(), "#%06X".format(accent and 0xFFFFFF) to d.pts.subList(0, at + 1).toList())
                engine.map.setDrive(road, ends.take(1) + stops + ends.drop(1) + (if (sec < 0) emptyList() else listOf(d.pts[at] to "dot")))
                // (the finger is faster than the map needs to be)
                delay(60)
            }
            else -> { val l = withContext(Dispatchers.Default) { speeds(null) }; engine.map.setDrive(l, ends.take(1) + stops + ends.drop(1)) }
        }
    }

    val solid = Modifier.pointerInput(Unit) { detectTapGestures { } }.background(fill)
    val header: @Composable (Modifier) -> Unit = { m ->
        Row(m.padding(start = 18.dp, end = 14.dp, top = 12.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Column(Modifier.weight(1f).padding(end = 6.dp), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                Words(if (drives.ended == id && !fromList) L.t("You've arrived") else head?.let { name(it) }.orEmpty(), 22.sp, c.text)
                Words(day(id) + (s?.let { " – " + Clock.hm(id + it.d.secs * 1000L) } ?: ""), 13.sp, c.sub, weight = FontWeight.Bold)
            }
            MorphBox(if (menu) c.accent else quietTile(), 24.dp, Modifier.size(54.dp, 48.dp), { menu = !menu; sure = false }, endCorner = 8.dp) { Icon(BoldGlyphs.dots, L.t("More"), tint = if (menu) accentInk(c) else c.text, modifier = Modifier.padding(start = 3.dp).size(24.dp).turning(it)) }
            MorphBox(quietTile(), 8.dp, Modifier.size(54.dp, 48.dp), { leave() }, endCorner = 24.dp) { Icon(BoldGlyphs.cross, L.t("Close"), tint = c.text, modifier = Modifier.padding(end = 3.dp).size(23.dp).turning(it, 90f)) }
        }
    }
    val frame: @Composable (Modifier) -> Unit = { m ->
        Box(m.drawBehind {
            val o = off(); if (o > 0.98f) return@drawBehind
            val still = (1f - o * 2.2f).coerceIn(0f, 1f)
            val g = 14.dp.toPx() * still; val r = CornerRadius(32.dp.toPx() * still)
            drawPath(Path().apply { fillType = PathFillType.EvenOdd; addRect(Rect(0f, 0f, size.width, size.height)); addRoundRect(RoundRect(Rect(g, 0f, size.width - g, size.height), r)) }, fill)
        }) {
            Box(Modifier.fillMaxSize().padding(horizontal = 14.dp).onGloballyPositioned { hole = Rect(it.positionInRoot(), Size(it.size.width.toFloat(), it.size.height.toFloat())) })
            if (s != null) Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - off() }.padding(horizontal = 26.dp, vertical = 12.dp)) {
                if (tab == 0 || tab == 3) SpeedScale(engine, Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(end = 56.dp), if (tab == 0) mode else 0, step)
                if (tab == 1 && s.pieces.isNotEmpty()) Row(Modifier.align(Alignment.BottomStart).panel(4.dp, CircleShape, fill).padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) { Key(Won, L.t("Faster")); Key(Color(0xFF8B93B5), L.t("As planned")); Key(Lost, L.t("Slower")) }
                if (tab == 2 && second.intValue >= 0) Moment(engine, s, second.intValue, Modifier.align(Alignment.TopStart))
                Column(Modifier.align(Alignment.BottomEnd), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    @Composable fun key(icon: ImageVector, text: String, a: Dp, b: Dp, act: () -> Unit) = Box(Modifier.size(44.dp).panel(4.dp, RoundedCornerShape(a, a, b, b), fill).clickable { act() }, contentAlignment = Alignment.Center) { Icon(icon, text, tint = c.text, modifier = Modifier.size(24.dp)) }
                    key(Icons.Rounded.Add, L.t("Zoom in"), 22.dp, 8.dp) { engine.map.zoomBy(1.0) }
                    key(Icons.Rounded.Remove, L.t("Zoom out"), 8.dp, 8.dp) { engine.map.zoomBy(-1.0) }
                    key(Icons.Rounded.Fullscreen, L.t("Whole drive"), 8.dp, 22.dp) { fit() }
                }
            }
        }
    }
    val panel: @Composable () -> Unit = {
        if (menu) Row(Modifier.fillMaxWidth().padding(bottom = 9.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            val on = head?.saved == true
            Act(if (on) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, if (on) L.t("Saved") else L.t("Save"), if (on) won() else c.text, quietTile(), 24.dp, 8.dp) { drives.save(id, !on) }
            Act(Icons.Rounded.Delete, if (sure) L.t("Tap again to confirm") else L.t("Delete"), if (sure) Color.White else lost(), if (sure) Bad else quietTile(), 8.dp, 24.dp) { if (sure) { drives.delete(id); leave() } else sure = true }
        }
        Tabs(listOf(Icons.Rounded.Speed to L.t("Speed"), Icons.Rounded.Timer to L.t("Minutes"), Icons.Rounded.Timeline to L.t("Timeline"), Icons.Rounded.BarChart to L.t("Stats")), tab, 46.dp) { tab = it }
        Box(Modifier.padding(top = 9.dp)) {
            if (s != null) when (tab) {
                0 -> SpeedTab(engine, s, k, mode, step) { m, q -> mode = m; step = q }
                1 -> MinutesTab(engine, s)
                2 -> TimeTab(engine, s, head, second)
                else -> StatsTab(engine, s)
            }
        }
        // one that isn't saved yet can be from here
        if (head != null && !head.saved && !menu) Row(Modifier.fillMaxWidth().padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Act(Icons.Rounded.Bookmark, L.t("Save drive"), accentInk(c), c.accent, 27.dp, 27.dp) { drives.save(id, true) }
        }
    }
    val wide = LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }
    val screen = LocalConfiguration.current.screenHeightDp.dp
    Box(Modifier.fillMaxSize().onGloballyPositioned { box = Rect(it.positionInRoot(), Size(it.size.width.toFloat(), it.size.height.toFloat())) }) {
        if (wide) Row(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).fillMaxHeight()) { header(Modifier.fillMaxWidth().then(solid)); frame(Modifier.fillMaxWidth().weight(1f)); Box(Modifier.fillMaxWidth().height(14.dp).background(fill)) }
            Column(Modifier.width(430.dp).fillMaxHeight().then(solid).calmScroll().padding(top = 12.dp, end = 14.dp, bottom = 14.dp)) { panel() }
        } else Column(Modifier.fillMaxSize()) {
            header(Modifier.graphicsLayer { translationY = -size.height * 1.15f * off() }.fillMaxWidth().then(solid))
            frame(Modifier.fillMaxWidth().weight(1f))
            Column(Modifier.graphicsLayer { translationY = size.height * off() }.fillMaxWidth().then(solid).heightIn(max = screen * 0.6f).navigationBarsPadding().calmScroll().padding(start = 14.dp, end = 14.dp, top = 9.dp, bottom = 14.dp)) { panel() }
        }
    }
}

@Composable
private fun RowScope.Act(icon: ImageVector, text: String, ink: Color, back: Color, a: Dp, b: Dp, act: () -> Unit) {
    MorphBox(back, a, Modifier.weight(1f).height(54.dp), act, endCorner = b) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 10.dp)) { Icon(icon, null, tint = ink, modifier = Modifier.size(22.dp)); Words(text, 16.sp, ink, Modifier.padding(start = 7.dp)) }
    }
}

/** Joined buttons, the one that's on rounder than the rest. */
@Composable
private fun Tabs(items: List<Pair<ImageVector?, String>>, on: Int, high: Dp, pick: (Int) -> Unit) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        items.forEachIndexed { i, (icon, text) ->
            val mine = i == on
            val back by animateColorAsState(if (mine) c.accent else quietTile(), if (AppLook.anim) tween(220) else snap(), label = "tab")
            val a by animateDpAsState(if (mine || i == 0) high / 2 else 8.dp, if (AppLook.anim) spring(0.6f, 420f) else snap(), label = "a")
            val b by animateDpAsState(if (mine || i == items.size - 1) high / 2 else 8.dp, if (AppLook.anim) spring(0.6f, 420f) else snap(), label = "b")
            MorphBox(back, a.coerceAtLeast(0.dp), Modifier.weight(1f).height(high), { pick(i) }, endCorner = b.coerceAtLeast(0.dp)) { p ->
                val ink = if (mine) accentInk(c) else c.text
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                    if (icon != null) Icon(icon, null, tint = ink, modifier = Modifier.size(18.dp).turning(p))
                    Words(text, if (text.length > 8) 12.sp else 13.5.sp, ink, Modifier.padding(start = if (icon != null) 4.dp else 0.dp))
                }
            }
        }
    }
}

@Composable
private fun Key(color: Color, text: String) = Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(17.dp, 7.dp).background(color, CircleShape)); Words(text, 12.sp, LocalVw.current.text, Modifier.padding(start = 5.dp)) }

/** The colours of the speeds, from standing to 200 km/h; the speeds picked stand out on it. */
@Composable
private fun SpeedScale(engine: NavEngine, modifier: Modifier, mode: Int, step: Int) {
    val c = LocalVw.current
    val top = if (engine.imperial) 125 else 200
    Column(modifier.panel(4.dp, RoundedCornerShape(20.dp), c.surface.copy(alpha = 1f)).padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 6.dp)) {
        val shades = remember { (0..20).map { Color(DriveMath.colour(it * 10.0)) } }
        Canvas(Modifier.fillMaxWidth().height(10.dp)) {
            val r = CornerRadius(size.height / 2)
            drawRoundRect(Brush.horizontalGradient(shades), cornerRadius = r)
            if (mode != 0) {
                val a = (step * 10f / top).coerceIn(0f, 1f) * size.width; val b = ((step + 1) * 10f / top).coerceIn(0f, 1f) * size.width
                val veil = c.surface.copy(alpha = 0.8f)
                if (mode != 3) drawRect(veil, Offset(-1f, -1f), Size(a + 1f, size.height + 2f))
                if (mode != 2) drawRect(veil, Offset(b, -1f), Size(size.width - b + 1f, size.height + 2f))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            for (i in 0..4) Words("${if (engine.imperial) i * 30 else i * 50}" + if (i == 4) (if (engine.imperial) " mph" else " km/h") else "", 11.5.sp, c.sub, weight = FontWeight.Bold)
        }
    }
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) = Box(modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)).background(LocalVw.current.tile).padding(12.dp)) { content() }

@Composable
private fun RowScope.Fact(label: String, value: String) {
    val c = LocalVw.current
    Column(Modifier.weight(1f).clip(RoundedCornerShape(15.dp)).background(quietTile()).padding(horizontal = 11.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy((-2).dp)) { Words(label, 12.sp, c.sub, weight = FontWeight.Bold); Words(value, 18.sp, c.text) }
}

@Composable
private fun SpeedTab(engine: NavEngine, s: Shown, k: Double, mode: Int, step: Int, pick: (Int, Int) -> Unit) {
    val c = LocalVw.current
    val (far, time) = remember(s, k) { DriveMath.steps(s.d, s.along, k) }
    val lo = far.indexOfFirst { it > 0.5 }.coerceAtLeast(0); val hi = far.indexOfLast { it > 0.5 }.coerceAtLeast(lo)
    fun on(q: Int) = when (mode) { 0 -> true; 1 -> q == step; 2 -> q >= step; else -> q <= step }
    val unit = if (engine.imperial) "mph" else "km/h"
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Card { Column {
            Tabs(listOf(L.t("All"), L.t("Exactly"), L.t("Faster"), L.t("Slower")).map { null to it }, mode, 40.dp) { m -> pick(m, if (m != 0 && step < 0) (lo..hi).maxByOrNull { far[it] } ?: lo else step) }
            val most = far.max().coerceAtLeast(1.0)
            val n = hi - lo + 1
            Row(Modifier.fillMaxWidth().height(142.dp).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(if (n > 13) 2.dp else 5.dp), verticalAlignment = Alignment.Bottom) {
                for (q in lo..hi) {
                    val ink = if (on(q)) c.text else c.sub.copy(alpha = 0.55f)
                    val high by animateFloatAsState((far[q] / most).toFloat(), if (AppLook.anim) spring(0.7f, 220f) else snap(), label = "bar")
                    val color by animateColorAsState(if (on(q)) Color(DriveMath.colour((q * 10 + 5) / k)) else c.sub.copy(alpha = 0.22f), tween(if (AppLook.anim) 200 else 0), label = "ink")
                    Column(Modifier.weight(1f).fillMaxHeight().clickable(remember { MutableInteractionSource() }, null) { if (mode == 1 && q == step) pick(0, step) else pick(if (mode == 0) 1 else mode, q) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                        if (n <= 13) Words(String.format(L.locale, "%.1f", far[q] / (if (engine.imperial) 1609.344 else 1000.0)), 11.sp, ink)
                        Box(Modifier.fillMaxWidth().padding(vertical = 3.dp).height((92 * high).coerceAtLeast(5f).dp).background(color, RoundedCornerShape(8.dp)))
                        Words("${q * 10}", if (n > 13) 9.5.sp else 12.sp, ink)
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) { Words(if (engine.imperial) "mi" else "km", 11.5.sp, c.sub); Words(unit, 11.5.sp, c.sub) }
        } }
        Card { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Words(when (mode) { 0 -> L.t("Whole drive"); 1 -> "${step * 10} – ${step * 10 + 10} $unit"; 2 -> "> ${step * 10} $unit"; else -> "< ${step * 10 + 10} $unit" }, 17.sp, c.text, Modifier.padding(start = 3.dp))
            val m = far.indices.filter { on(it) }.sumOf { far[it] }; val t = time.indices.filter { on(it) }.sumOf { time[it] }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { Fact(L.t("Distance"), Geo.fmtDist(m, engine.imperial)); Fact(L.t("Time"), long(t.toInt())); Fact(L.t("Part"), "${Math.round(m / far.sum().coerceAtLeast(1.0) * 100)} %") }
        } }
    }
}

@Composable
private fun Line(i: Int, n: Int, icon: ImageVector, tint: Color, title: String, sub: String?, value: String, ink: Color) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().clip(corners(i, n)).background(c.tile).padding(horizontal = 14.dp).height(if (sub != null) 54.dp else 47.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(33.dp).background(tint.copy(alpha = 0.2f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = tint.read(), modifier = Modifier.size(19.dp)) }
        Column(Modifier.weight(1f).padding(horizontal = 11.dp), verticalArrangement = Arrangement.spacedBy((-3).dp)) { Words(title, 15.sp, c.text); if (sub != null) Words(sub, 12.sp, c.sub, weight = FontWeight.Bold) }
        Words(value, 16.5.sp, ink)
    }
}

@Composable
private fun MinutesTab(engine: NavEngine, s: Shown) {
    val c = LocalVw.current
    if (s.pieces.isEmpty()) { Card { Text(L.t("Only with a route"), color = c.sub, fontSize = 15.sp, modifier = Modifier.padding(6.dp)) }; return }
    val whole = s.along.last()
    fun dist(m: Double) = Geo.fmtDist(m, engine.imperial)
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Card { Column {
            val most = s.pieces.maxOf { Math.abs(it) }.coerceAtLeast(10.0)
            val grow = remember { Animatable(if (AppLook.anim) 0f else 1f) }
            LaunchedEffect(Unit) { grow.animateTo(1f, spring(0.7f, 160f)) }
            val mid = c.sub.copy(alpha = 0.3f)
            Canvas(Modifier.fillMaxWidth().height(96.dp)) {
                val each = size.width / s.pieces.size; val gap = 4.dp.toPx(); val r = CornerRadius(6.dp.toPx()); val y = size.height / 2
                drawLine(mid, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx())
                s.pieces.forEachIndexed { i, p ->
                    val h = maxOf(3.dp.toPx(), (Math.abs(p) / most * (y - 2)).toFloat()) * grow.value.coerceAtLeast(0f)
                    drawRoundRect(if (p >= 0) Won else Lost, Offset(i * each + gap / 2, if (p >= 0) y - h else y), Size(each - gap, h), r)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) { Words(dist(0.0), 11.5.sp, c.sub); Words(dist(whole / 2), 11.5.sp, c.sub); Words(dist(whole), 11.5.sp, c.sub) }
        } }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { Tile(L.t("Gained"), ms(s.won), Icons.Rounded.TrendingUp, Won, won()); Tile(L.t("Lost"), ms(s.lost), Icons.Rounded.TrendingDown, Lost, lost()); val n = s.won - s.lost; Tile(L.t("In all"), plus(n), Icons.Rounded.Balance, if (n < 0) Lost else Won, if (n < 0) lost() else won()) }
        val order = s.pieces.indices.sortedByDescending { s.pieces[it] }
        val best = order.filter { s.pieces[it] > 5 }.take(2); val worst = order.reversed().filter { s.pieces[it] < -5 }.take(2)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val n = best.size + worst.size
            (best + worst).forEachIndexed { i, p ->
                val up = s.pieces[p] > 0
                Line(i, n, if (up) Icons.Rounded.TrendingUp else Icons.Rounded.TrendingDown, if (up) Won else Lost, if (up) L.t("Gained") else L.t("Lost"),
                    dist(whole * p / s.pieces.size) + " – " + dist(whole * (p + 1) / s.pieces.size), plus(s.pieces[p]), if (up) won() else lost())
            }
        }
    }
}

/** Where the slider of the timeline stands: when, how fast, and how it stood with the plan. */
@Composable
private fun Moment(engine: NavEngine, s: Shown, sec: Int, modifier: Modifier) {
    val c = LocalVw.current
    val d = s.d
    val at = DriveMath.at(d, sec)
    val still = d.halts.firstOrNull { sec >= it.from && sec < it.from + it.secs }
    @Composable fun one(a: String, b: String, ink: Color = c.text) = Column(verticalArrangement = Arrangement.spacedBy((-3).dp)) { Words(a, 12.sp, c.sub, weight = FontWeight.Bold); Words(b, 18.5.sp, ink) }
    Row(modifier.panel(4.dp, RoundedCornerShape(20.dp), c.surface.copy(alpha = 1f)).padding(horizontal = 14.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(15.dp)) {
        one(L.t("{0} min", sec / 60), Clock.hm(d.start + sec * 1000L))
        one(L.t("Speed"), "${if (still != null) 0 else Math.round(DriveMath.speed(d, at) * (if (engine.imperial) 0.621371 else 1.0))} ${if (engine.imperial) "mph" else "km/h"}")
        if (d.b[at] != DriveData.NONE) { val b = d.b[at] / 10.0; one(L.t("In all"), plus(b), if (b < 0) lost() else won()) }
    }
}

@Composable
private fun TimeTab(engine: NavEngine, s: Shown, head: DriveHead?, second: androidx.compose.runtime.MutableIntState) {
    val c = LocalVw.current
    val d = s.d
    val bars = remember(s) { DriveMath.overTime(d, 60) }
    val top = remember(s) { bars.max().coerceAtLeast(60.0) }
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Card { Column {
            Canvas(Modifier.fillMaxWidth().height(84.dp).pointerInput(s) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    fun set(x: Float) { second.intValue = (x / size.width * d.secs).toInt().coerceIn(0, d.secs) }
                    set(down.position.x); down.consume()
                    horizontalDrag(down.id) { set(it.position.x); it.consume() }
                }
            }) {
                val each = size.width / bars.size; val low = 10.dp.toPx(); val sec = second.intValue
                bars.forEachIndexed { i, v ->
                    val h = if (v < 0) 4.dp.toPx() else maxOf(4.dp.toPx(), (v / top * (size.height - low)).toFloat())
                    val past = sec < 0 || (i + 0.5f) / bars.size * d.secs <= sec
                    drawRoundRect((if (v < 0) Rest else Color(DriveMath.colour(v))).copy(alpha = if (past) 1f else 0.32f), Offset(i * each + 1f, size.height - h), Size(maxOf(1f, each - 2.dp.toPx()), h), CornerRadius(2.dp.toPx()))
                }
                if (sec >= 0) { val x = (sec / d.secs.coerceAtLeast(1).toFloat() * size.width).coerceIn(2f, size.width - 2f); drawLine(c.text, Offset(x, 2f), Offset(x, size.height), 4.dp.toPx(), StrokeCap.Round) }
            }
            Row(Modifier.fillMaxWidth().padding(top = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) { Words(Clock.hm(d.start), 12.sp, c.sub); Words(Clock.hm(d.start + d.secs * 1000L), 12.sp, c.sub) }
        } }
        val n = s.stops.size + 2
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Line(0, n, Icons.Rounded.TripOrigin, c.text, L.t("Set off"), head?.from?.ifBlank { null }, Clock.hm(d.start), c.text)
            s.stops.forEachIndexed { i, h -> Box(Modifier.clickable(remember { MutableInteractionSource() }, null) { second.intValue = h.from }) { Line(i + 1, n, if (h.rest) Icons.Rounded.LocalCafe else Icons.Rounded.Traffic, if (h.rest) Rest else Stand, if (h.rest) L.t("Break") else L.t("Stood still"), long(h.secs), Clock.hm(d.start + h.from * 1000L), c.text) } }
            Line(n - 1, n, Icons.Rounded.Flag, Won, L.t("Arrived"), head?.to?.ifBlank { null }, Clock.hm(d.start + d.secs * 1000L), c.text)
        }
    }
}

@Composable
private fun RowScope.Tile(label: String, value: String, icon: ImageVector, tint: Color? = null, ink: Color? = null) {
    val c = LocalVw.current
    Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(c.tile).padding(horizontal = 11.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(0.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Icon(icon, null, tint = (tint ?: c.accent).read(), modifier = Modifier.size(15.dp)); Words(label, 12.sp, c.sub, Modifier.padding(start = 5.dp), FontWeight.Bold) }
        Words(value, 18.sp, ink ?: c.text)
    }
}

@Composable
private fun StatsTab(engine: NavEngine, s: Shown) {
    val d = s.d
    val k = if (engine.imperial) 2.23694 else 3.6; val unit = if (engine.imperial) " mph" else " km/h"
    Column(Modifier.clip(RoundedCornerShape(25.dp)), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        @Composable fun row(content: @Composable RowScope.() -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(4.dp), content = content)
        row { Tile(L.t("Driving time"), long(d.drive), Icons.Rounded.Schedule); Tile(L.t("Distance"), Geo.fmtDist(d.metres, engine.imperial), Icons.Rounded.Route); Tile(L.t("Arrived"), Clock.hm(d.start + d.secs * 1000L), Icons.Rounded.Flag) }
        if (s.pieces.isNotEmpty()) row { Tile(L.t("Gained"), ms(s.won), Icons.Rounded.TrendingUp, Won, won()); Tile(L.t("Lost"), ms(s.lost), Icons.Rounded.TrendingDown, Lost, lost()); val n = s.won - s.lost; Tile(L.t("In all"), plus(n), Icons.Rounded.Balance, if (n < 0) Lost else Won, if (n < 0) lost() else won()) }
        row { Tile(L.t("Average"), "${Math.round(d.avg * k)}$unit", Icons.Rounded.Speed); Tile(L.t("Top speed"), "${Math.round(d.top * k)}$unit", Icons.Rounded.Bolt); Tile(L.t("Planned"), if (d.plan > 0) "${Math.round(d.plan * k)}$unit" else "–", Icons.Rounded.Timeline) }
        row { Tile(L.t("Break"), ms(d.rest.toDouble()), Icons.Rounded.LocalCafe, Rest, Rest.read()); Tile(L.t("Stood still"), ms(d.stood.toDouble()), Icons.Rounded.Traffic, Stand, Stand.read()); Tile(L.t("Stops"), "${s.stops.size}", Icons.Rounded.PanTool) }
    }
}

// ---------------------------------------------------------------- on the trip card and the arrival card

/** Under the trip card's pages: this drive is to be saved. */
@Composable
internal fun KeepDrive(engine: NavEngine, modifier: Modifier = Modifier) {
    val d = engine.drives
    if (!d.running) return
    val c = LocalVw.current
    val on = d.keep
    val back by animateColorAsState(if (on) c.accent else quietTile(), tween(if (AppLook.anim) 200 else 0), label = "keep")
    Row(modifier.height(34.dp).clip(CircleShape).background(back).clickable { d.toggleKeep() }.padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically) {
        val ink = if (on) accentInk(c) else c.text
        Icon(if (on) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, L.t("Save drive"), tint = ink, modifier = Modifier.size(19.dp))
        Words(if (on) L.t("Saved") else L.t("Save"), 13.sp, ink, Modifier.padding(start = 4.dp))
    }
}

/** On the arrival card: save the drive just made, and look back at it. */
@Composable
internal fun EndedDrive(engine: NavEngine) {
    val d = engine.drives
    val id = d.ended ?: return
    val c = LocalVw.current
    val scope = rememberCoroutineScope()
    Row(Modifier.widthIn(max = 420.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        val on = d.endedSaved
        Act(if (on) Icons.Rounded.Check else Icons.Rounded.Bookmark, if (on) L.t("Saved") else L.t("Save drive"), if (on) c.text else accentInk(c), if (on) quietTile() else c.accent, 27.dp, 8.dp) { d.save(id, !on) }
        Act(Icons.Rounded.Timeline, L.t("Look back"), c.text, quietTile(), 8.dp, 27.dp) { scope.launch { engine.dismissArrival(); if (engine.route != null) engine.endRoute(); d.show(id) } }
    }
}
