package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.relocation.bringIntoViewRequester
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.PanTool
import androidx.compose.material.icons.rounded.Pause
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
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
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
import com.headunit.launcher.MapBinding
import com.headunit.launcher.NavEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * The drives you've made: the last ones (one can still be saved afterwards) and the saved ones, and a page for each with its road on
 * the map: how fast, where minutes were gained and lost, where you were at any minute, and all its figures. The map is the app's own,
 * seen through a frame in the page, so it can be moved and zoomed as ever.
 */

private val Rest = Color(0xFFC9B6FF)
private val Stand = Color(0xFFFFB547)

// (the colours for time gained and lost are picked in the settings, GainPage.kt)
@Composable private fun won() = gainLoss().gain.read()
@Composable private fun lost() = gainLoss().loss.read()

/** 151 seconds: "2:31". */
private fun ms(s: Double): String { val n = Math.round(Math.abs(s)).toInt(); return "%d:%02d".format(n / 60, n % 60) }
private fun plus(s: Double) = (if (s < 0) "−" else "+") + ms(s)
/** A length of time: "24:01 min", from an hour on "1:24 h". */
private fun long(s: Int): String = if (s < 3600) "%d:%02d min".format(s / 60, s % 60) else "%d:%02d h".format(s / 3600, s % 3600 / 60)
private fun corners(i: Int, n: Int, out: Dp = 24.dp, inner: Dp = 7.dp) = RoundedCornerShape(if (i == 0) out else inner, if (i == 0) out else inner, if (i == n - 1) out else inner, if (i == n - 1) out else inner)

private fun name(h: DriveHead): String = if (h.from.isBlank() && h.to.isBlank()) L.t("Drive") else if (h.from.isBlank()) h.to else if (h.to.isBlank()) h.from else "${h.from} → ${h.to}"
internal fun driveTitle(h: DriveHead) = name(h)
internal fun driveDay(id: Long) = day(id).trimEnd().trimEnd(',')
private fun day(id: Long) = Clock.format("EEE d MMM, ").format(java.util.Date(id))

@Composable
internal fun DrivesPage(engine: NavEngine) {
    gainLoss().let { DriveMath.paint(it.gain.toArgb(), it.loss.toArgb()) }
    val d = engine.drives
    // (a route picked somewhere else, by voice or from another app: the map is needed)
    LaunchedEffect(engine.route != null, engine.previewing) { if (engine.route != null) d.close() }
    val fixed = Density(LocalDensity.current.density, 1f)
    CompositionLocalProvider(LocalVw provides navVw(LocalVw.current), LocalDensity provides fixed) {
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
        Canvas(Modifier.size(66.dp).clip(RoundedCornerShape(18.dp))) {
            // (looked up as it's drawn: the page is put together before the map knows whether it's dark)
            drawRect(Color(android.graphics.Color.parseColor(engine.map.landInk())))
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

/** The look back beside the start page: how much was driven, day by day, and every drive. */
@Composable
internal fun HistoryPage(engine: NavEngine, bottom: Dp) {
    gainLoss().let { DriveMath.paint(it.gain.toArgb(), it.loss.toArgb()) }
    val c = LocalVw.current; val d = engine.drives
    val list by produceState<List<DriveHead>?>(null, d.version) { value = withContext(Dispatchers.IO) { d.store.all() } }
    var span by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) }
    val all = list.orEmpty()
    val today = remember(all) { java.util.Calendar.getInstance().apply { set(java.util.Calendar.HOUR_OF_DAY, 0); set(java.util.Calendar.MINUTE, 0); set(java.util.Calendar.SECOND, 0); set(java.util.Calendar.MILLISECOND, 0) }.timeInMillis }
    // the last seven days, the last four weeks, or the last six months: each column's start, and its name
    val bars = remember(span, today, L.locale) {
        fun back(field: Int, n: Int) = java.util.Calendar.getInstance().apply { timeInMillis = today; if (field == java.util.Calendar.MONTH) set(java.util.Calendar.DAY_OF_MONTH, 1); add(field, -n) }.timeInMillis
        when (span) {
            0 -> (6 downTo 0).map { val a = back(java.util.Calendar.DAY_OF_YEAR, it); a to java.text.SimpleDateFormat("EEE", L.locale).format(java.util.Date(a)).trimEnd('.').take(3) }
            1 -> (3 downTo 0).map { val a = back(java.util.Calendar.DAY_OF_YEAR, it * 7 + 6); a to java.text.SimpleDateFormat("d.M.", L.locale).format(java.util.Date(a)) }
            else -> (5 downTo 0).map { val a = back(java.util.Calendar.MONTH, it); a to java.text.SimpleDateFormat("MMM", L.locale).format(java.util.Date(a)).trimEnd('.').take(3) }
        }
    }
    val mine = remember(all, span, bars) { if (span == 2) all else all.filter { it.id >= bars[0].first } }
    val each = remember(all, bars) { bars.indices.map { i -> all.filter { it.id >= bars[i].first && (i == bars.size - 1 || it.id < bars[i + 1].first) }.sumOf { it.metres } } }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Words(L.t("History"), 32.sp, c.text, Modifier.padding(start = 8.dp, top = 14.dp, bottom = 10.dp))
        Tabs(listOf(null to L.t("Week"), null to L.t("Month"), null to L.t("All")), span, 48.dp) { span = it }
        LazyColumn(Modifier.fillMaxWidth().weight(1f).padding(top = 9.dp), contentPadding = PaddingValues(bottom = bottom), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            item("sum") {
                Column(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(30.dp)).background(c.tile).padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 12.dp)) {
                    val far = mine.sumOf { it.metres }; val secs = mine.sumOf { it.drive }; val k = if (engine.imperial) 2.23694 else 3.6
                    Row { for ((v, n) in listOf(Geo.fmtDist(far, engine.imperial) to L.t("driven"), (if (secs < 3600) "${secs / 60} min" else "%d:%02d h".format(secs / 3600, secs % 3600 / 60)) to L.t("at the wheel"),
                            (if (secs > 0) "${Math.round(far / secs * k)}" else "–") + (if (engine.imperial) " mph" else " km/h") to L.t("average"))) Column(Modifier.weight(1f)) { Words(v, 21.sp, c.text); Words(n, 13.sp, c.sub, weight = FontWeight.Bold) } }
                    val most = each.maxOrNull()?.takeIf { it > 0.0 } ?: 1.0
                    Row(Modifier.fillMaxWidth().height(112.dp).padding(top = 12.dp), verticalAlignment = Alignment.Bottom) {
                        each.forEachIndexed { i, v ->
                            val tall by androidx.compose.animation.core.animateFloatAsState((v / most).toFloat(), if (AppLook.anim) spring(0.7f, 260f) else snap(), label = "bar")
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(Modifier.size(30.dp, (6f + 66f * tall.coerceIn(0f, 1.1f)).dp).background(if (v <= 0.0) c.sub.copy(alpha = 0.25f) else if (v == each.maxOrNull()) c.accent else c.accent.copy(alpha = 0.5f), RoundedCornerShape(minOf(10f, 3f + 33f * tall.coerceAtLeast(0f)).dp)))
                                Words(bars[i].second, 12.sp, c.sub, Modifier.padding(top = 5.dp), FontWeight.Bold)
                            }
                        }
                    }
                }
            }
            if (list != null && mine.isEmpty()) item("none") {
                Column(Modifier.fillMaxWidth().padding(top = 44.dp, start = 30.dp, end = 30.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(BoldGlyphs.route, null, tint = c.accent, modifier = Modifier.size(48.dp))
                    Text(L.t("Your drives appear here by themselves"), color = c.sub, fontSize = 16.sp, fontFamily = AppFont, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                }
            }
            itemsIndexed(mine, key = { _, h -> h.id }) { i, h -> SavedRow(engine, h, corners(i, mine.size, 27.dp)) }
        }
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
    /** Shorter ones too, for a single stretch; and in which stretch each was. */
    val waits = d.halts.filter { it.rest || it.secs >= 15 }.groupBy { DriveMath.pieceAt(along[it.at], along.last()) }
    val took = DriveMath.took(d, along)
    /** The balance after each stretch. */
    val after = DoubleArray(pieces.size).also { o -> var n = 0.0; for (i in o.indices) { n += pieces[i]; o[i] = n } }
    fun points(p: Int): List<LL> { val each = along.last() / DriveMath.PIECES; val a = d.pts.filterIndexed { i, _ -> along[i] >= each * p && along[i] <= each * (p + 1) }; return if (a.size > 1) a else listOf(d.pts[mid(p)], d.pts[(mid(p) + 1).coerceAtMost(d.pts.size - 1)]) }
    fun mid(p: Int): Int { val m = along.last() / DriveMath.PIECES * (p + 0.5); val i = along.indexOfFirst { it >= m }; return if (i < 0) along.size - 1 else i }
}

/** The speeds' steps of ten on the scale: up to 250 km/h, or 160 mph. */
private fun stepsOf(imperial: Boolean) = if (imperial) 16 else 25

/** The stretches of the road between points, each in the colour [of] gives it; neighbours of the same colour are one line. */
private fun lines(d: DriveData, glow: (Int) -> Boolean = { false }, of: (Int) -> Int): List<MapBinding.DriveLine> {
    val out = ArrayList<MapBinding.DriveLine>()
    var i = 0
    val n = d.pts.size - 1
    while (i < n) {
        val c = of(i); var j = i
        while (j + 1 < n && of(j + 1) == c) j++
        out += MapBinding.DriveLine("#%06X".format(c and 0xFFFFFF), d.pts.subList(i, j + 2).toList(), glow(i))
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
    // the speeds picked, in steps of ten: from the first up to (not with) the second; all of them at first
    val every = stepsOf(engine.imperial)
    var lowest by remember { mutableIntStateOf(0) }
    var upTo by remember { mutableIntStateOf(every) }
    // the stretch picked on the minutes' page, -1: none
    var piece by remember(id) { mutableIntStateOf(-1) }
    val second = remember(id) { mutableIntStateOf(-1) }
    val fromList = remember { head != null && drives.ended != id }
    fun leave() { engine.map.setDrive(emptyList(), emptyList(), false); if (fromList && StartUi.side == 0f) drives.shown = null else drives.close() }
    val away = remember { Animatable(if (AppLook.anim) 1f else 0f) }
    LaunchedEffect(Unit) { away.animateTo(0f, tween(340, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f))) }
    val pulled = rememberBackProgress(true) { leave() }
    fun off() = maxOf(away.value, pulled.value * 0.3f)
    LaunchedEffect(sure) { if (sure) { delay(4000); sure = false } }

    var box by remember { mutableStateOf(Rect.Zero) }
    var hole by remember { mutableStateOf(Rect.Zero) }
    val dens = LocalDensity.current
    val s = data
    fun fit(part: Int = -1) {
        val road = (if (part >= 0) s?.points(part) else s?.d?.pts) ?: return
        if (box.height < 1f || hole.height < 1f) return
        val m = with(dens) { (if (part >= 0) 58.dp else 34.dp).toPx() }; val low = with(dens) { (if (part >= 0) 48.dp else 74.dp).toPx() }
        val few = if (road.size > 400) road.filterIndexed { i, _ -> i % (road.size / 300) == 0 } + road.last() else road
        engine.fitDrive(few, (hole.left - box.left + m) / box.width.toDouble(), (hole.top - box.top + m) / box.height.toDouble(), (box.right - hole.right + m * 1.6f) / box.width.toDouble(), (box.bottom - hole.bottom + low) / box.height.toDouble())
    }
    // (once the frame has settled, not each time the page under it is swapped)
    LaunchedEffect(s, box.width, hole.width) { if (s != null) { delay(140); fit() } }
    // (a stretch picked: the map goes there, and back to the whole road without one)
    val near = if (tab == 1) piece else -1
    var was by remember { mutableIntStateOf(-1) }
    LaunchedEffect(near) { if (near != was) { was = near; delay(if (near < 0) 120 else 30); fit(near) } }

    // ---- the road on the map
    val k = if (engine.imperial) 0.621371 else 1.0
    val dark = c.dark
    val accent = c.accent.toArgb()
    LaunchedEffect(s, tab, lowest, upTo, near, dark) {
        val x = s ?: return@LaunchedEffect
        val d = x.d
        val pale = if (dark) 0x3C3C44 else 0xB4BCCB
        val ends = listOf(d.pts.first() to "start", d.pts.last() to "end")
        val stops = x.stops.map { d.pts[it.at] to (if (it.rest) "rest" else "stand") }
        fun speeds(on: BooleanArray?) = lines(d) { i -> if (on != null && !on[i]) pale else DriveMath.colour((DriveMath.speed(d, i) / 5).toInt() * 5 + 2.5) }
        fun one(c: Int, p: List<LL>) = MapBinding.DriveLine("#%06X".format(c and 0xFFFFFF), p)
        when (tab) {
            0 -> {
                val all = lowest == 0 && upTo == every
                // (a finger on a handle runs over many steps: only where it rests is drawn)
                if (!all) delay(70)
                val l = withContext(Dispatchers.Default) {
                    speeds(if (all) null else DriveMath.calm(BooleanArray(d.pts.size - 1) { i -> val q = (DriveMath.speed(d, i) * k / 10).toInt(); q >= lowest && (q < upTo || upTo == every) }, x.along, 120.0))
                }
                engine.map.setDrive(l, if (all) ends.take(1) + stops + ends.drop(1) else ends)
            }
            1 -> {
                val whole = x.along.last()
                val l = withContext(Dispatchers.Default) {
                    fun mid(i: Int) = (x.along[i] + x.along[i + 1]) / 2
                    if (x.pieces.isEmpty()) lines(d) { accent }
                    else if (near >= 0) lines(d, { DriveMath.pieceAt(mid(it), whole) == near }) { i -> if (DriveMath.pieceAt(mid(i), whole) == near) DriveMath.gainColour(x.pieces[near], x.pieces) else pale }.sortedBy { it.glow }
                    else lines(d) { i -> DriveMath.gainAt(mid(i), whole, x.pieces) }
                }
                val marks = if (near < 0 || x.pieces.isEmpty()) ends.take(1) + stops + ends.drop(1)
                    else x.waits[near].orEmpty().map { d.pts[it.at] to (if (it.rest) "rest:" else "stand:") + ms(it.secs.toDouble()) } + (d.pts[x.mid(near)] to "gain:" + plus(x.pieces[near]) + ":#%06X".format(DriveMath.gainColour(x.pieces[near], x.pieces) and 0xFFFFFF))
                engine.map.setDrive(l, marks)
            }
            2 -> snapshotFlow { second.intValue }.conflate().collect { sec ->
                val at = DriveMath.at(d, if (sec < 0) 0 else sec)
                val road = if (sec < 0) listOf(one(accent, d.pts)) else listOf(one(pale, d.pts.subList(at, d.pts.size).toList()), one(accent, d.pts.subList(0, at + 1).toList()))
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
                if (tab == 0 || tab == 3) SpeedScale(engine, Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(end = 56.dp), if (tab == 0) lowest else 0, if (tab == 0) upTo else every)
                if (tab == 1 && s.pieces.isNotEmpty() && piece < 0) Strengths(Modifier.align(Alignment.BottomStart), fill)
                if (tab == 1 && piece >= 0) Box(Modifier.align(Alignment.TopEnd).height(38.dp).panel(4.dp, RoundedCornerShape(16.dp), fill).clickable { piece = -1 }.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) { Words(L.t("Whole drive"), 13.5.sp, c.text) }
                if (tab == 2 && second.intValue >= 0) Moment(engine, s, second.intValue, Modifier.align(Alignment.TopStart))
                if (tab != 1 || piece < 0) Column(Modifier.align(Alignment.BottomEnd), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    @Composable fun key(icon: ImageVector, text: String, a: Dp, b: Dp, act: () -> Unit) = Box(Modifier.size(44.dp).panel(4.dp, RoundedCornerShape(a, a, b, b), fill).clickable { act() }, contentAlignment = Alignment.Center) { Icon(icon, text, tint = c.text, modifier = Modifier.size(24.dp)) }
                    key(Icons.Rounded.Add, L.t("Zoom in"), 22.dp, 8.dp) { engine.map.zoomBy(1.0) }
                    key(Icons.Rounded.Remove, L.t("Zoom out"), 8.dp, 8.dp) { engine.map.zoomBy(-1.0) }
                    key(Icons.Rounded.Fullscreen, L.t("Whole drive"), 8.dp, 22.dp) { fit() }
                }
            }
        }
    }
    val tabs: @Composable () -> Unit = {
        if (menu) Row(Modifier.fillMaxWidth().padding(bottom = 9.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            val on = head?.saved == true
            Act(if (on) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, if (on) L.t("Saved") else L.t("Save"), if (on) won() else c.text, quietTile(), 24.dp, 8.dp) { drives.save(id, !on) }
            Act(Icons.Rounded.Delete, if (sure) L.t("Tap again to confirm") else L.t("Delete"), if (sure) Color.White else lost(), if (sure) Bad else quietTile(), 8.dp, 24.dp) { if (sure) { drives.delete(id); leave() } else sure = true }
        }
        Tabs(listOf(Icons.Rounded.Speed to L.t("Speed"), Icons.Rounded.Timer to L.t("Minutes"), Icons.Rounded.Timeline to L.t("Timeline"), Icons.Rounded.BarChart to L.t("Stats")), tab, 46.dp) { tab = it }
    }
    // (the tabs stay where they are while what's under them is scrolled)
    val body: @Composable (Modifier) -> Unit = { m ->
        Box(m) {
            val browse = tab == 1 && piece >= 0 && s != null && s.pieces.isNotEmpty()
            androidx.compose.runtime.key(tab) { Column(Modifier.calmScroll().padding(top = 9.dp, bottom = if (browse) 92.dp else 14.dp)) {
                if (s != null) when (tab) {
                    0 -> SpeedTab(engine, s, k, lowest, upTo) { a, b -> lowest = a; upTo = b }
                    1 -> MinutesTab(engine, s, piece) { piece = if (it == piece) -1 else it }
                    2 -> TimeTab(engine, s, head, second)
                    else -> StatsTab(engine, s)
                }
                // one that isn't saved yet can be from here
                if (head != null && !head.saved && !menu) Row(Modifier.fillMaxWidth().padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Act(Icons.Rounded.Bookmark, L.t("Save drive"), accentInk(c), c.accent, 27.dp, 27.dp) { drives.save(id, true) }
                }
            } }
            if (browse && s != null) Browse(s, piece, fill, Modifier.align(Alignment.BottomCenter)) { piece = it }
        }
    }
    val wide = LocalConfiguration.current.let { it.screenWidthDp > it.screenHeightDp }
    val screen = LocalConfiguration.current.screenHeightDp.dp
    Box(Modifier.fillMaxSize().onGloballyPositioned { box = Rect(it.positionInRoot(), Size(it.size.width.toFloat(), it.size.height.toFloat())) }) {
        if (wide) Row(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).fillMaxHeight()) { header(Modifier.fillMaxWidth().then(solid)); frame(Modifier.fillMaxWidth().weight(1f)); Box(Modifier.fillMaxWidth().height(14.dp).background(fill)) }
            Column(Modifier.width(430.dp).fillMaxHeight().then(solid).padding(top = 12.dp, end = 14.dp)) { tabs(); body(Modifier.fillMaxWidth().weight(1f)) }
        } else Column(Modifier.fillMaxSize()) {
            header(Modifier.graphicsLayer { translationY = -size.height * 1.15f * off() }.fillMaxWidth().then(solid))
            frame(Modifier.fillMaxWidth().weight(1f))
            Column(Modifier.graphicsLayer { translationY = size.height * off() }.fillMaxWidth().then(solid).heightIn(max = screen * 0.6f).navigationBarsPadding().padding(start = 14.dp, end = 14.dp, top = 9.dp)) { tabs(); body(Modifier.fillMaxWidth().weight(1f, fill = false)) }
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
internal fun Tabs(items: List<Pair<ImageVector?, String>>, on: Int, high: Dp, pick: (Int) -> Unit) {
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

/** What the colours of the minutes mean: lost on the left, gained on the right, the stronger the more. */
@Composable
private fun Strengths(modifier: Modifier, fill: Color) = Row(modifier.panel(4.dp, RoundedCornerShape(18.dp), fill).padding(horizontal = 13.dp, vertical = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
    val c = LocalVw.current
    Words("−", 14.sp, c.sub, Modifier.padding(end = 4.dp))
    for (i in -4..4) if (i != 0) Box(Modifier.size(20.dp, 10.dp).background(Color(DriveMath.gainColour(i * 20.0 - (if (i > 0) 5 else -5), doubleArrayOf(80.0, -80.0))), RoundedCornerShape(4.dp)))
    Words("+", 14.sp, c.sub, Modifier.padding(start = 4.dp))
}

/** The colours of the speeds as a brush from 0 to the top of the scale, [w] wide. */
private fun glow(imperial: Boolean, w: Float): Brush { val n = stepsOf(imperial); val k = if (imperial) 1.609344 else 1.0; return Brush.horizontalGradient((0..n).map { Color(DriveMath.colour(it * 10 * k)) }, 0f, w) }

/** The colours of the speeds, from standing to 250 km/h; the speeds picked stand out on it. */
@Composable
private fun SpeedScale(engine: NavEngine, modifier: Modifier, from: Int, to: Int) {
    val c = LocalVw.current
    val n = stepsOf(engine.imperial)
    Column(modifier.panel(4.dp, RoundedCornerShape(20.dp), c.surface.copy(alpha = 1f)).padding(start = 14.dp, end = 14.dp, top = 11.dp, bottom = 6.dp)) {
        Canvas(Modifier.fillMaxWidth().height(9.dp)) {
            val r = CornerRadius(size.height / 2); val b = glow(engine.imperial, size.width)
            val all = from == 0 && to == n
            drawRoundRect(b, cornerRadius = r, alpha = if (all) 1f else 0.22f)
            if (!all) clipRect(size.width * from / n, 0f, size.width * to / n, size.height) { drawRoundRect(b, cornerRadius = r) }
        }
        ScaleWords(engine, Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun ScaleWords(engine: NavEngine, modifier: Modifier) = Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
    for (v in (if (engine.imperial) 0..160 step 40 else 0..250 step 50)) Words("$v", 11.5.sp, LocalVw.current.sub, weight = FontWeight.Bold)
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) = Box(modifier.fillMaxWidth().clip(RoundedCornerShape(25.dp)).background(LocalVw.current.tile).padding(12.dp)) { content() }

/** A number with its unit smaller after it. */
@Composable
private fun Big(value: String, unit: String, size: androidx.compose.ui.unit.TextUnit, ink: Color, modifier: Modifier = Modifier) = Row(modifier, verticalAlignment = Alignment.Bottom) {
    Words(value, size, ink, Modifier.alignByBaseline()); Words(unit, size * 0.52f, LocalVw.current.sub, Modifier.alignByBaseline().padding(start = 4.dp), FontWeight.Bold)
}

private fun shade(c: Int, up: Boolean = true): Brush = Color(c).let { k -> if (up) Brush.verticalGradient(listOf(lerp(k, Color.White, 0.12f), lerp(k, Color.Black, 0.12f))) else Brush.horizontalGradient(listOf(lerp(k, Color.Black, 0.14f), lerp(k, Color.White, 0.10f))) }

/** The speeds' page: how much was driven at each speed as a hill, two handles to pick a part of it, and five ranges that set them. */
@Composable
private fun SpeedTab(engine: NavEngine, s: Shown, k: Double, from: Int, to: Int, pick: (Int, Int) -> Unit) {
    val c = LocalVw.current
    val n = stepsOf(engine.imperial)
    val (far, time) = remember(s, k) { DriveMath.steps(s.d, s.along, k, n + 1).let { (m, t) -> m[n - 1] += m[n]; t[n - 1] += t[n]; Pair(m.copyOf(n), t.copyOf(n)) } }
    val all = from == 0 && to == n
    val unit = if (engine.imperial) "mph" else "km/h"
    val sum = far.sum().coerceAtLeast(1.0)
    fun km(m: Double): String = (m / (if (engine.imperial) 1609.344 else 1000.0)).let { if (it >= 9.95) "${Math.round(it)}" else String.format(L.locale, "%.1f", it) }
    val part = (from until to).sumOf { far[it] }; val secs = (from until to).sumOf { time[it] }
    val zones = if (engine.imperial) listOf(0, 3, 5, 6, 8, n) else listOf(0, 5, 8, 10, 13, n)
    val names = listOf(L.t("Town"), L.t("Country road"), L.t("Swift"), L.t("Fast"), L.t("Very fast"))
    fun tint(q: Int) = DriveMath.colour((listOf(30, 66, 92, 117, 150)[q]).toDouble())
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Card { Column(Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
            Row(Modifier.height(36.dp), verticalAlignment = Alignment.CenterVertically) {
                Big(if (to == n) (if (from == 0) "0 – ${n * 10}" else "${from * 10} +") else "${from * 10} – ${to * 10}", unit, 24.sp, c.text, Modifier.weight(1f))
                if (!all) Box(Modifier.height(36.dp).clip(RoundedCornerShape(14.dp)).background(quietTile()).clickable { pick(0, n) }.padding(horizontal = 15.dp), contentAlignment = Alignment.Center) { Words(L.t("All"), 14.sp, c.text) }
            }
            Hill(engine, far, from, to, pick)
            ScaleWords(engine, Modifier.padding(top = 4.dp))
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Big(km(part), if (engine.imperial) "mi" else "km", 30.sp, c.text); long(secs.toInt()).split(' ').let { Big(it[0], it.getOrElse(1) { "" }, 30.sp, c.text) }; Big("${Math.round(part / sum * 100)}", "%", 30.sp, c.text)
            }
            val share by animateFloatAsState((part / sum).toFloat(), if (AppLook.anim) tween(260) else snap(), label = "share")
            val mid = DriveMath.colour((from + to) * 5.0 / k)
            Box(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp).height(8.dp).clip(CircleShape).background(quietTile())) { Box(Modifier.fillMaxWidth(share.coerceIn(0.001f, 1f)).fillMaxHeight().clip(CircleShape).background(if (all) solidAccent(c) else shade(mid, false))) }
        } }
        val km5 = (0..4).map { q -> (zones[q] until zones[q + 1]).sumOf { far[it] } }; val most = km5.max().coerceAtLeast(1.0)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { for (q in 0..4) {
            val on = !all && from == zones[q] && to == zones[q + 1]
            Row(Modifier.fillMaxWidth().clip(corners(q, 5, 22.dp, 8.dp)).background(if (on) lerp(c.tile, c.text, 0.10f) else c.tile).clickable { if (on) pick(0, n) else pick(zones[q], zones[q + 1]) }.padding(horizontal = 16.dp).height(46.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp, 23.dp).clip(CircleShape).background(shade(tint(q))))
                Row(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) { Words(names[q], 15.5.sp, c.text, Modifier.alignByBaseline().weight(1f, fill = false)); Words(if (q == 4) "${zones[4] * 10} +" else "${zones[q] * 10} – ${zones[q + 1] * 10}", 12.5.sp, c.sub, Modifier.alignByBaseline().padding(start = 7.dp), FontWeight.Bold) }
                Box(Modifier.width(92.dp).height(9.dp)) { Box(Modifier.fillMaxWidth((km5[q] / most).toFloat().coerceIn(0.02f, 1f)).fillMaxHeight().clip(CircleShape).background(shade(tint(q), false))) }
                Box(Modifier.width(62.dp), contentAlignment = Alignment.CenterEnd) { Words(km(km5[q]) + (if (engine.imperial) " mi" else " km"), 15.5.sp, c.text) }
            }
        } }
    }
}

private fun solidAccent(c: Vw): Brush = Brush.horizontalGradient(listOf(lerp(c.accent, Color.Black, 0.14f), c.accent))

/** The hill of the speeds and the two handles under it. */
@Composable
private fun Hill(engine: NavEngine, far: DoubleArray, from: Int, to: Int, pick: (Int, Int) -> Unit) {
    val c = LocalVw.current
    val n = far.size
    val now by rememberUpdatedState(Pair(from, to)); val act by rememberUpdatedState(pick)
    val grey = lerp(c.tile, c.text, 0.10f); val edge = lerp(c.tile, c.text, 0.26f)
    val most = remember(far) { far.max().coerceAtLeast(1.0) }
    Canvas(Modifier.fillMaxWidth().height(146.dp).pointerInput(n) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val w = size.width.toFloat()
            fun at(x: Float) = Math.round(x / w * n).coerceIn(0, n)
            // the nearer handle; between two on the same spot, the side the finger is on
            val a0 = w * now.first / n; val b0 = w * now.second / n
            val low = Math.abs(down.position.x - a0) < Math.abs(down.position.x - b0)
            fun set(x: Float) { val q = at(x); val (a, b) = now; val next = if (low) Pair(q.coerceAtMost(b - 1), b) else Pair(a, q.coerceAtLeast(a + 1)); if (next != now) act(next.first, next.second) }
            val drag = awaitHorizontalTouchSlopOrCancellation(down.id) { ch, _ -> ch.consume() } ?: return@awaitEachGesture
            set(drag.position.x)
            horizontalDrag(drag.id) { set(it.position.x); it.consume() }
        }
    }) {
        val w = size.width; val base = size.height - 34.dp.toPx(); val top = 6.dp.toPx()
        fun p(i: Int) = Offset(if (i < 0) 0f else if (i >= n) w else (i + 0.5f) * w / n, base - 3.dp.toPx() - (if (i in 0 until n) (far[i] / most).toFloat() else 0f) * (base - top - 3.dp.toPx()))
        val line = Path().apply {
            moveTo(0f, p(-1).y)
            for (i in -1 until n) { val a = p(i); val b = p(i + 1); val m = (a.x + b.x) / 2; cubicTo(m, a.y, m, b.y, b.x, b.y) }
        }
        val area = Path().apply { addPath(line); lineTo(w, base); lineTo(0f, base); close() }
        val x0 = w * from / n; val x1 = w * to / n; val b = glow(engine.imperial, w); val thick = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
        drawPath(area, grey.copy(alpha = 0.6f)); drawPath(line, edge, style = thick)
        clipRect(x0, 0f, x1, base) { drawPath(area, b, alpha = 0.55f); drawPath(line, b, style = thick) }
        val y = size.height - 15.dp.toPx(); val h = 13.dp.toPx(); val r = CornerRadius(h / 2)
        drawRoundRect(grey, Offset(0f, y - h / 2), Size(w, h), r)
        clipRect(x0, 0f, x1, size.height) { drawRoundRect(b, Offset(0f, y - h / 2), Size(w, h), r) }
        for (x in listOf(x0, x1)) { val q = 13.dp.toPx(); val cx = x.coerceIn(q, w - q); drawCircle(c.tile, q + 3.dp.toPx(), Offset(cx, y)); drawCircle(Color.White, q, Offset(cx, y)) }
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

/** The minutes' page: what was gained in all, the balance as a line along the drive, and every stretch with its stands. Tap one (in either) to see it on the map. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun MinutesTab(engine: NavEngine, s: Shown, piece: Int, pick: (Int) -> Unit) {
    val c = LocalVw.current
    if (s.pieces.isEmpty()) { Card { Text(L.t("Only with a route"), color = c.sub, fontSize = 15.sp, modifier = Modifier.padding(6.dp)) }; return }
    val net = s.won - s.lost
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Card { Column(Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
            val live = s.d.live
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) { Words(if (live != null) L.t("Gained by yourself") else L.t("In all"), 13.sp, c.sub, weight = FontWeight.Bold); Words(plus(net), 42.sp, if (net < 0) lost() else won()) }
                Column(Modifier.padding(bottom = 7.dp), horizontalAlignment = Alignment.End) {
                    Row { Words(ms(s.won), 14.sp, won()); Words(L.t("Gained"), 14.sp, c.sub, Modifier.padding(start = 6.dp), FontWeight.Bold) }
                    Row { Words(ms(s.lost), 14.sp, lost()); Words(L.t("Lost"), 14.sp, c.sub, Modifier.padding(start = 6.dp), FontWeight.Bold) }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 4.dp).height(9.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.weight(s.won.toFloat().coerceAtLeast(1f)).fillMaxHeight().clip(RoundedCornerShape(5.dp, 2.dp, 2.dp, 5.dp)).background(shade(gainLoss().gain.toArgb(), false)))
                Box(Modifier.weight(s.lost.toFloat().coerceAtLeast(1f)).fillMaxHeight().clip(RoundedCornerShape(2.dp, 5.dp, 5.dp, 2.dp)).background(shade(gainLoss().loss.toArgb(), false)))
            }
            // what the display said while driving counts the arrival time: traffic that cleared, a better route
            if (live != null) { val rest = live - net
                @Composable fun row(t: String, v: Double) = Row(Modifier.fillMaxWidth().padding(top = 5.dp)) { Words(t, 14.sp, c.sub, Modifier.weight(1f), FontWeight.Bold); Words(plus(v), 14.5.sp, if (v < 0) lost() else won()) }
                row(L.t("By traffic and route"), rest); row(L.t("Shown while driving"), live.toDouble())
            }
        } }
        Card { Column(Modifier.padding(horizontal = 6.dp, vertical = 2.dp)) {
            Row { Words(L.t("Your balance during the drive"), 13.sp, c.sub, Modifier.weight(1f), FontWeight.Bold); Words(plus(net), 14.sp, if (net < 0) lost() else won()) }
            Curve(s, piece, pick)
        } }
        Row(Modifier.fillMaxWidth().padding(top = 6.dp, end = 14.dp)) { Box(Modifier.width(54.dp), contentAlignment = Alignment.CenterEnd) { Words(L.t("Balance"), 12.sp, c.sub, weight = FontWeight.Bold) }; Words(L.t("Stretch"), 12.sp, c.sub, Modifier.weight(1f).padding(start = 52.dp), FontWeight.Bold); Words(L.t("Time"), 12.sp, c.sub, weight = FontWeight.Bold) }
        val whole = s.along.last(); val each = whole / s.pieces.size
        Column { s.pieces.forEachIndexed { i, p ->
            val on = i == piece; val ink = if (p < 0) lost() else won()
            val see = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
            val more = with(LocalDensity.current) { 96.dp.toPx() }
            // (picked on the line or with the arrows: its row comes into view, above the bar along the bottom)
            var tall by remember { mutableIntStateOf(0) }
            LaunchedEffect(on) { if (on) { delay(60); try { see.bringIntoView(Rect(0f, -24f, 1f, tall + more)) } catch (e: IllegalStateException) { } } }
            Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min).onGloballyPositioned { tall = it.size.height }.bringIntoViewRequester(see).clickable(remember { MutableInteractionSource() }, null) { pick(i) }) {
                Box(Modifier.width(54.dp).padding(top = 11.dp), contentAlignment = Alignment.TopEnd) { Words(plus(s.after[i]), 13.5.sp, if (s.after[i] < 0) lost() else won()) }
                Box(Modifier.width(40.dp).fillMaxHeight().padding(bottom = 3.dp), contentAlignment = Alignment.TopCenter) {
                    Box(Modifier.width(if (on) 16.dp else 12.dp).fillMaxHeight().graphicsLayer { alpha = if (piece < 0 || on) 1f else 0.55f }.clip(if (on) RoundedCornerShape(8.dp) else corners(i, s.pieces.size, 9.dp, 3.dp)).background(shade(DriveMath.gainColour(p, s.pieces))))
                }
                Column(Modifier.weight(1f).padding(bottom = 3.dp).clip(RoundedCornerShape(22.dp)).background(if (on) c.tile else Color.Transparent)) {
                    Row(Modifier.height(41.dp).padding(start = 12.dp, end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Words(stretch(each * i, each * (i + 1), engine.imperial), if (on) 13.5.sp else 15.5.sp, if (on) c.sub else c.text, Modifier.weight(1f))
                        if (!on) Words(plus(p), 16.5.sp, ink)
                    }
                    if (on) Column(Modifier.padding(start = 12.dp, end = 14.dp, bottom = 11.dp)) {
                        Words(plus(p), 36.sp, ink)
                        val took = s.took[i]; val plan = took + p
                        if (took > 1 && plan > 1) { val k = if (engine.imperial) 2.23694 else 3.6
                            Words(L.t("{0} instead of {1}", ms(took), ms(plan) + " min"), 14.5.sp, c.text, weight = FontWeight.Bold)
                            Words("Ø " + L.t("{0} instead of {1}", Math.round(each / took * k), "${Math.round(each / plan * k)} " + if (engine.imperial) "mph" else "km/h"), 14.5.sp, c.text, weight = FontWeight.Bold)
                        }
                    }
                    for (h in s.waits[i].orEmpty()) { val tint = if (h.rest) Rest else Stand
                        Row(Modifier.fillMaxWidth().padding(start = 7.dp, end = 7.dp, bottom = 7.dp).height(34.dp).clip(CircleShape).background(if (on) lerp(c.tile, c.text, 0.10f) else c.tile).padding(start = 5.dp, end = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(24.dp).background(tint, CircleShape), contentAlignment = Alignment.Center) { Icon(if (h.rest) Icons.Rounded.Pause else Icons.Rounded.Traffic, null, tint = Color(0xFF1A1005), modifier = Modifier.size(15.dp)) }
                            Words(if (h.rest) L.t("Break") else L.t("Stood still"), 13.5.sp, c.text, Modifier.weight(1f).padding(start = 8.dp))
                            Words(ms(h.secs.toDouble()) + (if (h.rest) " · " + L.t("doesn't count") else ""), 13.5.sp, tint.read())
                        }
                    }
                }
            }
        } }
    }
}

/** "3,4 – 6,8 km" */
private fun stretch(a: Double, b: Double, imperial: Boolean): String {
    val u = if (imperial) 1609.344 else 1000.0
    fun n(v: Double) = (v / u).let { if (it < 0.05) "0" else if (it < 9.95) String.format(L.locale, "%.1f", it) else "${Math.round(it)}" }
    // (a short drive's stretches would all have the same whole numbers from ten on)
    fun f(v: Double) = if (b - a < 1.5 * u && v / u >= 9.95) String.format(L.locale, "%.1f", v / u) else n(v)
    return f(a) + " – " + f(b) + (if (imperial) " mi" else " km")
}

/** The balance against the plan along the drive: rising where minutes were gained, falling where they were lost. */
@Composable
private fun Curve(s: Shown, piece: Int, pick: (Int) -> Unit) {
    val c = LocalVw.current
    val act by rememberUpdatedState(pick)
    val n = s.pieces.size
    val cols = remember(s) { s.pieces.map { Color(DriveMath.gainColour(it, s.pieces)) } }
    val hi = maxOf(10.0, s.after.max()); val lo = minOf(-5.0, s.after.min())
    BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 2.dp).height(172.dp)) {
        val each = maxWidth / n
        Canvas(Modifier.fillMaxSize().pointerInput(n) { detectTapGestures { act((it.x / size.width * n).toInt().coerceIn(0, n - 1)) } }) {
            val w = size.width / n; val top = 8.dp.toPx(); val room = size.height - top - 38.dp.toPx()
            fun y(b: Double) = top + ((hi - b) / (hi - lo)).toFloat() * room
            val zero = y(0.0); val g = 1.5.dp.toPx()
            if (piece >= 0) drawRoundRect(c.text.copy(alpha = 0.09f), Offset(w * piece, 0f), Size(w, size.height), CornerRadius(12.dp.toPx()))
            drawLine(c.text.copy(alpha = 0.20f), Offset(0f, zero), Offset(size.width, zero), 1.5.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 5.dp.toPx())))
            for (i in 0 until n) {
                val a = y(if (i == 0) 0.0 else s.after[i - 1]); val b = y(s.after[i]); val x0 = w * i + g; val x1 = w * (i + 1) - g; val on = piece < 0 || piece == i
                val far = if (Math.abs(minOf(a, b) - zero) > Math.abs(maxOf(a, b) - zero)) minOf(a, b) else maxOf(a, b)
                if (Math.abs(far - zero) > 1f) drawPath(Path().apply { moveTo(x0, zero); lineTo(x0, a); lineTo(x1, b); lineTo(x1, zero); close() },
                    Brush.verticalGradient(listOf(cols[i].copy(alpha = if (on) 0.62f else 0.22f), cols[i].copy(alpha = 0.03f)), far, zero))
                drawLine(cols[i].copy(alpha = if (on) 1f else 0.5f), Offset(x0 + g, a), Offset(x1 - g, b), (if (piece == i) 7.dp else 5.dp).toPx(), StrokeCap.Round)
            }
        }
        for (i in 0 until n) { val h = s.waits[i]?.maxByOrNull { (if (it.rest) 100_000 else 0) + it.secs } ?: continue
            if (!h.rest && h.secs < 25) continue
            Box(Modifier.align(Alignment.BottomStart).offset(x = each * i + each / 2 - 11.dp, y = (-3).dp).size(22.dp).background(if (h.rest) Rest else Stand, CircleShape), contentAlignment = Alignment.Center) { Icon(if (h.rest) Icons.Rounded.Pause else Icons.Rounded.Traffic, null, tint = Color(0xFF1A1005), modifier = Modifier.size(14.dp)) }
        }
    }
}

/** Along the bottom while a stretch is picked: to the one before or after, or straight to any. */
@Composable
private fun Browse(s: Shown, piece: Int, fill: Color, modifier: Modifier, pick: (Int) -> Unit) {
    val c = LocalVw.current
    val n = s.pieces.size; val quiet = c.tile.compositeOver(fill)
    Box(modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(fill.copy(alpha = 0f), fill, fill))).padding(top = 22.dp, bottom = 8.dp)) {
        Row(Modifier.fillMaxWidth().height(52.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            @Composable fun arrow(icon: ImageVector, text: String, a: Dp, b: Dp, goal: Int) = Box(Modifier.width(46.dp).fillMaxHeight().clip(RoundedCornerShape(a, b, b, a)).background(lerp(quiet, c.text, 0.10f)).clickable { pick((goal + n) % n) }, contentAlignment = Alignment.Center) { Icon(icon, text, tint = c.text, modifier = Modifier.size(25.dp)) }
            arrow(Icons.Rounded.ChevronLeft, L.t("Back"), 26.dp, 9.dp, piece - 1)
            for (i in 0 until n) { val col = DriveMath.gainColour(s.pieces[i], s.pieces); val on = i == piece
                Box(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(9.dp)).then(if (on) Modifier.background(shade(col)) else Modifier.background(quiet)).clickable { if (!on) pick(i) }, contentAlignment = Alignment.Center) { Box(Modifier.size(9.dp).background(if (on) inkOn(Color(col)) else Color(col), CircleShape)) }
            }
            arrow(Icons.Rounded.ChevronRight, L.t("Next"), 9.dp, 26.dp, piece + 1)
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
            Line(n - 1, n, Icons.Rounded.Flag, Color(0xFF4FD18B), L.t("Arrived"), head?.to?.ifBlank { null }, Clock.hm(d.start + d.secs * 1000L), c.text)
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
        if (s.pieces.isNotEmpty()) row { Tile(L.t("Gained"), ms(s.won), Icons.Rounded.TrendingUp, gainLoss().gain, won()); Tile(L.t("Lost"), ms(s.lost), Icons.Rounded.TrendingDown, gainLoss().loss, lost()); val n = s.won - s.lost; Tile(L.t("In all"), plus(n), Icons.Rounded.Balance, gainLoss().let { if (n < 0) it.loss else it.gain }, if (n < 0) lost() else won()) }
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
