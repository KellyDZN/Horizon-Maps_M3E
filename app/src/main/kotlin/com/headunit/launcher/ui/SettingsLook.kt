package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import kotlin.math.abs
import kotlin.math.roundToInt

/*
 * How the settings look and move: their colours, the sign beside each setting, the switch and the thick slider, tiles for plain
 * on/off settings, and the way a page grows out of its row in the list.
 */

/**
 * The settings added in the version being made, by their English titles: they carry a "NEW" badge, and so does their page in the list.
 * Only ever the newest version's: empty this and start again with each new version.
 */
internal val NEW_SETTINGS = setOf("App icon", "Footpaths and tracks")

private val newShown: Set<String> get() = NEW_SETTINGS + NEW_SETTINGS.map { L.t(it) }
internal fun isNewSetting(title: String) = NEW_SETTINGS.isNotEmpty() && title in newShown
/** The pages (by number) that have something new on them. */
internal fun newSections(): Set<Int> = if (NEW_SETTINGS.isEmpty()) emptySet() else settingsIndex.filter { it.title in NEW_SETTINGS }.map { it.section }.toSet()

/** The settings' colours: the page like the cards on the map, its cards darker, and the controls on those lighter again. */
internal fun settingsVw(c: Vw): Vw {
    val s = c.surface.copy(alpha = 1f)
    if (!c.dark) return c.copy(surface2 = Color.White, panel = Color.White)
    if (c.low) return c.copy(bg = s, panel = c.tile, surface2 = c.tile, tile = c.sub.copy(alpha = 0.15f).compositeOver(c.tile))
    if (s.luminance() < 0.004f) return c.copy(bg = s, panel = c.surface2.copy(alpha = 1f))
    val card = lerp(s, Color.Black, 0.34f)
    return c.copy(bg = s, panel = card, surface2 = card, tile = c.sub.copy(alpha = 0.17f).compositeOver(card))
}

/** The page a setting is on: its colour and sign. */
internal class PageLook(val tint: Color, val icon: ImageVector)
internal val LocalPageLook = compositionLocalOf<PageLook?> { null }

/** Small word badges beside a setting's name. */
@Composable
internal fun Badge(text: String, back: Color, ink: Color, modifier: Modifier = Modifier) {
    Text(text, color = ink, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(7.dp)).background(back).padding(horizontal = 6.dp, vertical = 1.dp))
}

@Composable
internal fun NewBadge(modifier: Modifier = Modifier) = Badge(L.t("NEW"), Color(0xFF5FE0A0), Color(0xFF07351F), modifier)

/** A setting's sign in a soft square of its page's colour. */
@Composable
internal fun SettingSign(icon: ImageVector, tint: Color, size: Int = 42) {
    Box(Modifier.size(size.dp).background(tint.copy(alpha = 0.17f), RoundedCornerShape((size * 0.38f).dp)), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint.read(), modifier = Modifier.size((size * 0.57f).dp))
    }
}

// what each setting's sign is, by words in its English name: the first that fits
private val signs: List<Pair<Regex, ImageVector>> by lazy {
    fun w(s: String) = Regex("\\b($s)", RegexOption.IGNORE_CASE)
    listOf(
        w("scenic|small country") to Icons.Rounded.Landscape, w("may take longer") to Icons.Rounded.Schedule, w("avoid towns") to Icons.Rounded.LocationCity, w("on long trips") to Icons.Rounded.Flag, w("show points|nicer") to Icons.Rounded.Star, w("swap stretches|original route") to Icons.Rounded.AltRoute, w("longer per stretch") to Icons.Rounded.Schedule, w("how many") to Icons.Rounded.Route, w("while driving too") to Icons.Rounded.Navigation,
        w("day and night|night (starts|looks|bright)|dim the|dark") to Icons.Rounded.DarkMode, w("day starts|sun |brightness|glow|overcast|light$") to Icons.Rounded.LightMode,
        w("moon|night sky") to Icons.Rounded.NightsStay, w("shadow") to Icons.Rounded.Contrast, w("font|lettering|text size|text and") to Icons.Rounded.TextFields,
        w("satellite") to Icons.Rounded.SatelliteAlt, w("mapbox logo") to Icons.Rounded.Copyright, w("footpath|walking") to Icons.Rounded.DirectionsWalk,
        w("chargers?|ev |electric|battery|efficiency|usable") to Icons.Rounded.EvStation, w("petrol|fuel|tankerk|pump") to Icons.Rounded.LocalGasStation, w("prices?|donate|toll") to Icons.Rounded.Payments,
        w("car parks|parking|parked") to Icons.Rounded.LocalParking, w("speed cameras?|camera|number-plate|average speed") to Icons.Rounded.PhotoCamera, w("police") to Icons.Rounded.LocalPolice,
        w("roadworks|incidents") to Icons.Rounded.Construction, w("hazard|warning|lorry check|wrong-way") to Icons.Rounded.Warning, w("traffic light") to Icons.Rounded.Traffic, w("traffic") to Icons.Rounded.Timeline,
        w("stop signs?") to Icons.Rounded.PanTool, w("zebra|beacon") to Icons.Rounded.DirectionsWalk, w("lamp|street") to Icons.Rounded.Lightbulb, w("school") to Icons.Rounded.School,
        w("bumps?|bends?|fords|level crossing") to Icons.Rounded.Terrain, w("break reminder|clock|countdown|time|24-hour") to Icons.Rounded.Schedule, w("clean air|eco") to Icons.Rounded.Eco,
        w("motorway|main roads|simpler|avoid|ferr|unpaved|short trip") to Icons.Rounded.AltRoute, w("lanes?") to Icons.Rounded.CallSplit, w("junction") to Icons.Rounded.ZoomIn,
        w("choosing a route|routes?\\b") to Icons.Rounded.Route, w("turn card|turn arrow|next turn|turns") to Icons.Rounded.TurnRight, w("trip card|trip values|bottom bar|route bar") to Icons.Rounded.ViewAgenda,
        w("speedometer|speed limit|speed display|speed|limit") to Icons.Rounded.Speed, w("voice|say |spoken|volume|sound|chime") to Icons.Rounded.VolumeUp, w("music|song|media") to Icons.Rounded.MusicNote,
        w("waze") to Icons.Rounded.Campaign, w("report") to Icons.Rounded.Campaign, w("compass|heading") to Icons.Rounded.Explore, w("overview") to Icons.Rounded.ZoomOutMap,
        w("zoom") to Icons.Rounded.ZoomIn, w("map buttons|button") to Icons.Rounded.TouchApp, w("rain") to Icons.Rounded.WaterDrop, w("snow") to Icons.Rounded.AcUnit, w("fog|haze|weather|met office") to Icons.Rounded.Cloud,
        w("building|landmark|front|3d") to Icons.Rounded.LocationCity, w("hill|valley") to Icons.Rounded.Terrain, w("tree") to Icons.Rounded.Park, w("tilt|flatten") to Icons.Rounded.ViewInAr,
        w("colours?|theme|ribbon|tint|appearance") to Icons.Rounded.Palette, w("animation") to Icons.Rounded.AutoAwesome, w("glass") to Icons.Rounded.BlurOn, w("locator|arrow|chevron") to Icons.Rounded.Navigation,
        w("vehicle|car |car$|model shape") to Icons.Rounded.DirectionsCar, w("home") to Icons.Rounded.Home, w("work") to Icons.Rounded.Work, w("favourite|places|what's here|saved") to Icons.Rounded.Star,
        w("recent|log") to Icons.Rounded.History, w("search") to Icons.Rounded.Search, w("share|send") to Icons.Rounded.Share, w("pair|phone|picture in picture") to Icons.Rounded.Smartphone,
        w("key|token|client|account") to Icons.Rounded.VpnKey, w("language") to Icons.Rounded.Translate, w("distance|units|temperature") to Icons.Rounded.Straighten, w("keep the screen|full screen|screen") to Icons.Rounded.Fullscreen,
        w("size|width|height|scale|spacing") to Icons.Rounded.OpenInFull, w("backup|settings, places") to Icons.Rounded.Backup, w("update|version|download|area|offline|pack") to Icons.Rounded.CloudDownload,
        w("performance|frame|sharpness|fast") to Icons.Rounded.Speed, w("map") to Icons.Rounded.Map, w("lock") to Icons.Rounded.Lock, w("location|gps") to Icons.Rounded.MyLocation, w("notification|pop-up|alert") to Icons.Rounded.NotificationsActive,
        w("road name|town") to Icons.Rounded.Signpost, w("side|position|layout|corner") to Icons.Rounded.Dashboard,
    )
}
private var signLang = ""
private val signOf = HashMap<String, ImageVector?>()
// (settings are named in the language shown: the search index has the English name behind each)
private val english = HashMap<String, String>()

internal fun settingSign(title: String): ImageVector? {
    val lang = L.t("Settings") + L.t("Map")
    if (lang != signLang) { signLang = lang; signOf.clear(); english.clear(); for (r in settingsIndex) english[L.t(r.title)] = r.title }
    return signOf.getOrPut(title) { val t = english[title] ?: title; signs.firstOrNull { it.first.containsMatchIn(t) }?.second }
}

// ------------------------------------------------------------------ switch

/** The switch: the knob springs across, stretching on its way and while it's held, and its tick draws itself. */
@Composable
internal fun SpringSwitch(on: Boolean, onChange: (Boolean) -> Unit) {
    val c = LocalVw.current
    val src = remember { MutableInteractionSource() }
    val held by src.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val at = animateFloatAsState(if (on) 1f else 0f, if (AppLook.anim) spring(0.58f, 420f) else snap(), label = "switch")
    val grip = animateFloatAsState(if (held && AppLook.anim) 1f else 0f, spring(0.6f, 700f), label = "grip")
    val tick = animateFloatAsState(if (on) 1f else 0f, if (AppLook.anim) tween(260, if (on) 90 else 0) else snap(), label = "tick")
    val track = animateColorAsState(if (on) c.accent else c.tile, tween(if (AppLook.anim) 220 else 0), label = "track")
    val knob = animateColorAsState(if (on) accentInk(c) else c.sub, tween(if (AppLook.anim) 220 else 0), label = "knob")
    val path = remember { Path() }
    Canvas(Modifier.size(58.dp, 34.dp).toggleable(on, src, null, role = Role.Switch) { try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) { }; onChange(it) }) {
        val h = size.height
        drawRoundRect(track.value, cornerRadius = CornerRadius(h / 2))
        if (!on && at.value < 0.5f) drawRoundRect(c.sub.copy(alpha = 0.35f), Offset(1.dp.toPx(), 1.dp.toPx()), Size(size.width - 2.dp.toPx(), h - 2.dp.toPx()), CornerRadius(h / 2), style = Stroke(2.dp.toPx()))
        val p = at.value
        val mid = p.coerceIn(0f, 1f).let { it * (1 - it) * 4f }
        val r = (8.dp.toPx() + 5.dp.toPx() * p.coerceIn(0f, 1f)) + 2.dp.toPx() * grip.value
        val wide = r * 2 + 12.dp.toPx() * mid + 4.dp.toPx() * grip.value
        val a = h / 2; val b = size.width - h / 2
        val x = (a + (b - a) * p).coerceIn(wide / 2 + 3.dp.toPx(), size.width - wide / 2 - 3.dp.toPx())
        drawRoundRect(knob.value, Offset(x - wide / 2, h / 2 - r), Size(wide, r * 2), CornerRadius(r))
        val t = tick.value
        if (t > 0.02f) {
            // the tick: its short stroke first, then the long one
            val u = 1.dp.toPx()
            val p0 = Offset(x - 5 * u, h / 2 + 0.3f * u); val p1 = Offset(x - 1.6f * u, h / 2 + 3.7f * u); val p2 = Offset(x + 5 * u, h / 2 - 3.6f * u)
            path.reset(); path.moveTo(p0.x, p0.y)
            val s = (t / 0.35f).coerceAtMost(1f); path.lineTo(p0.x + (p1.x - p0.x) * s, p0.y + (p1.y - p0.y) * s)
            if (t > 0.35f) { val l = (t - 0.35f) / 0.65f; path.lineTo(p1.x + (p2.x - p1.x) * l, p1.y + (p2.y - p1.y) * l) }
            drawPath(path, c.accent, style = Stroke(2.6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

// ------------------------------------------------------------------ slider

/** A thick slider: a filled bar with a gap round its handle, which grows while it's held; it ticks as it passes each step. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ThickSlider(value: Float, range: ClosedFloatingPointRange<Float>, steps: Int, source: MutableInteractionSource, onChange: (Float) -> Unit, brush: androidx.compose.ui.graphics.Brush? = null, onDone: () -> Unit) {
    val c = LocalVw.current
    val held = source.held()
    val grip = animateFloatAsState(if (held && AppLook.anim) 1f else 0f, spring(0.5f, 500f), label = "handle")
    val haptic = LocalHapticFeedback.current
    val span = (range.endInclusive - range.start).coerceAtLeast(0.001f)
    fun notch(v: Float) = ((v - range.start) / span * (if (steps > 0) steps + 1 else 20)).roundToInt()
    Slider(value = value, onValueChange = { if (notch(it) != notch(value)) try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) { }; onChange(it) },
        onValueChangeFinished = onDone, valueRange = range, steps = steps, interactionSource = source, modifier = Modifier.fillMaxWidth(),
        thumb = {
            // (nothing to see on a filled bar: its end is where it stands. A scale of colours has a round knob)
            Canvas(Modifier.size(8.dp, 60.dp)) {
                if (brush != null) { val r = (15f + 2f * grip.value).dp.toPx(); drawCircle(Color.Black.copy(alpha = 0.35f), r + 1.5.dp.toPx()); drawCircle(Color.White, r, style = Stroke(5.dp.toPx())) }
            }
        },
        track = {
            Canvas(Modifier.fillMaxWidth().height(40.dp)) {
                val h = size.height; val grow = 2.dp.toPx() * grip.value; val round = CornerRadius(h / 2)
                if (brush != null) drawRoundRect(brush, cornerRadius = round)
                else {
                    drawRoundRect(c.tile, cornerRadius = round)
                    // (from a circle at nothing to the whole bar)
                    val at = ((value - range.start) / span).coerceIn(0f, 1f)
                    drawRoundRect(c.accent, Offset(-grow / 2, -grow), Size(h + (size.width - h) * at + grow, h + 2 * grow), CornerRadius(h / 2 + grow))
                }
            }
        })
}

@Composable
internal fun MutableInteractionSource.held(): Boolean { val a by collectIsPressedAsState(); val b by collectIsDraggedAsState(); return a || b }

/** A slider's figure: it grows and leans on the accent colour while the slider is moved. */
@Composable
internal fun SliderFigure(text: String, held: Boolean) {
    val c = LocalVw.current
    val s = animateFloatAsState(if (held && AppLook.anim) 1f else 0f, spring(0.45f, 500f), label = "figure")
    Box(Modifier.graphicsLayer { val k = 1f + 0.22f * s.value; scaleX = k; scaleY = k; transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 0.6f) }) { Words(text, 19.sp, c.accent.read()) }
}

// ------------------------------------------------------------------ tiles

/** True among [STiles]: an on/off setting there is a tile. */
internal val LocalTiles = compositionLocalOf { false }

/** Plain on/off settings as tiles, two beside each other (the last one alone takes the whole width). Everything in it must be a toggle. */
@Composable
internal fun STiles(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalTiles provides true) {
        Layout(content, Modifier.fillMaxWidth()) { ms, cons ->
            val gap = 4.dp.roundToPx()
            val half = (cons.maxWidth - gap) / 2
            var y = 0
            val put = ArrayList<Triple<androidx.compose.ui.layout.Placeable, Int, Int>>()
            for (row in ms.chunked(2)) {
                val w = if (row.size == 1) cons.maxWidth else half
                val h = row.maxOf { it.minIntrinsicHeight(w) }
                row.forEachIndexed { i, m -> put += Triple(m.measure(Constraints.fixed(w, h)), i * (half + gap), y) }
                y += h + gap
            }
            layout(cons.maxWidth, (y - gap).coerceAtLeast(0)) { put.forEach { (p, x, py) -> p.placeRelative(x, py) } }
        }
    }
}

/** One of those tiles: the whole of it switches; it rounds and fills with the page's colour while on. [sub] opens with the small i. */
@Composable
internal fun STile(title: String, on: Boolean, sub: String?, lead: (@Composable () -> Unit)?, set: (Boolean) -> Unit) {
    val c = LocalVw.current
    val look = LocalPageLook.current
    val tint = look?.tint?.let { if (c.dark) it else lerp(it, Color.Black, 0.12f) } ?: c.accent
    val src = remember { MutableInteractionSource() }
    val held by src.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val press = animateFloatAsState(if (held && AppLook.anim) 1f else 0f, spring(0.45f, 600f), label = "tile")
    val corner by animateDpAsState(if (on) 28.dp else 16.dp, if (AppLook.anim) spring(0.55f, 380f) else snap(), label = "corner")
    val fill by animateColorAsState(if (on) tint else c.surface2, tween(if (AppLook.anim) 220 else 0), label = "fill")
    val ink by animateColorAsState(if (on) inkOn(tint) else c.text, tween(if (AppLook.anim) 220 else 0), label = "ink")
    val pop = animateFloatAsState(if (on) 1f else 0f, if (AppLook.anim) spring(0.4f, 380f) else snap(), label = "pop")
    var told by remember { mutableStateOf(false) }
    Column(Modifier.graphicsLayer { val s = 1f - 0.04f * press.value; scaleX = s; scaleY = s }.clip(RoundedCornerShape(corner.coerceAtLeast(0.dp))).background(fill)
        .toggleable(on, src, null, role = Role.Switch) { try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) { }; set(it) }
        .heightIn(min = 108.dp).padding(start = 15.dp, end = 12.dp, top = 12.dp, bottom = 11.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                Box(Modifier.graphicsLayer { val s = 1f + 0.08f * pop.value; scaleX = s; scaleY = s; rotationZ = 6f * press.value }) {
                    if (lead != null) lead() else Icon(settingSign(title) ?: look?.icon ?: Icons.Rounded.Tune, null, tint = if (on) ink else tint.read(), modifier = Modifier.size(30.dp))
                }
            }
            if (!sub.isNullOrBlank()) InfoSign(told, ink.copy(alpha = 0.6f)) { told = !told }
        }
        Column(Modifier.padding(top = 10.dp)) {
            Text(title, color = ink, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (on) L.t("On") else L.t("Off"), color = ink.copy(alpha = 0.72f), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                if (LocalFork.current) Badge("M3E", Color(0xFFC9B6FF), Color(0xFF2A1A5E), Modifier.padding(start = 7.dp))
                if (isNewSetting(title)) NewBadge(Modifier.padding(start = 6.dp))
            }
            if (told && sub != null) Text(sub, color = ink.copy(alpha = 0.85f), fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** The small i that opens a setting's explanation: it turns into the accent colour while that's open. */
@Composable
internal fun InfoSign(open: Boolean, color: Color, onClick: () -> Unit) {
    val turn = animateFloatAsState(if (open) 1f else 0f, if (AppLook.anim) spring(0.45f, 400f) else snap(), label = "info")
    Box(Modifier.size(34.dp).pressClick(onClick), contentAlignment = Alignment.Center) {
        Icon(if (open) Icons.Rounded.ExpandLess else Icons.Rounded.Info, L.t("What this does"), tint = color, modifier = Modifier.size(20.dp).graphicsLayer { val s = 1f + 0.15f * turn.value; scaleX = s; scaleY = s })
    }
}

// ------------------------------------------------------------------ movement that doesn't skip

/**
 * A value on a spring that counts drawn frames, not the clock: a frame that took long (a page being put together) makes it wait
 * instead of jump, so the movement is always seen whole.
 */
internal class Glide(start: Float) {
    var value by androidx.compose.runtime.mutableFloatStateOf(start)
    private var speed = 0f
    suspend fun to(target: Float, damping: Float, stiffness: Float) {
        val k = stiffness * Pace.menu * Pace.menu; val d = 2f * damping * kotlin.math.sqrt(k)
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = ((now - last) / 1e9f).coerceIn(0f, 0.02f) / 4f; last = now
            var x = value
            repeat(4) { speed += (-k * (x - target) - d * speed) * dt; x += speed * dt }
            if (abs(x - target) < 0.0012f && abs(speed) < 0.03f) break
            value = x
        }
        value = target; speed = 0f
    }
}

/**
 * The blocks of a page under each other. As it opens they rise one after another, the lower ones from further and with more of a
 * bounce ([rise], 0 to 1); swiped aside they trail each other ([off], pages from the middle). Moved while drawing only.
 */
@Composable
internal fun BlockColumn(modifier: Modifier, rise: () -> Float, off: () -> Float, content: @Composable () -> Unit) = Layout(content, modifier) { ms, cons ->
    val ps = ms.map { it.measure(Constraints(maxWidth = cons.maxWidth)) }
    layout((ps.maxOfOrNull { it.width } ?: 0).coerceIn(cons.minWidth, cons.maxWidth), ps.sumOf { it.height }.coerceAtLeast(cons.minHeight)) {
        var y = 0; var n = 0
        for (p in ps) {
            val i = n.coerceAtMost(6); if (p.height > 0) n++
            p.placeWithLayer(0, y) {
                val r = 1f - (1f - rise()) * (1f + 0.28f * i)
                translationY = (1f - r) * 74.dp.toPx(); translationX = off() * (10f + 20f * i).dp.toPx()
                alpha = (r * 1.5f).coerceIn(0f, 1f); compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
            }
            y += p.height
        }
    }
}

// ------------------------------------------------------------------ a page growing out of its row

private class GrowShape(private val from: Rect, private val p: Float, private val r0: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        fun mix(a: Float, b: Float) = a + (b - a) * p
        val r = mix(r0, 0f).coerceAtLeast(0f) + with(density) { 22.dp.toPx() } * (p * (1 - p) * 4f).coerceIn(0f, 1f)
        return Outline.Rounded(RoundRect(mix(from.left, 0f), mix(from.top, 0f), mix(from.right, size.width), mix(from.bottom, size.height), CornerRadius(r)))
    }
}

/** The list with a page over it that opens out of [from] (the row tapped, within this box) and closes back into it. Everything moves while drawing only. */
@Composable
internal fun GrowPane(open: Boolean, from: Rect?, card: Color, list: @Composable () -> Unit, page: @Composable () -> Unit) {
    val p = remember { Glide(if (open) 1f else 0f) }
    var there by remember { mutableStateOf(open) }
    LaunchedEffect(open) {
        if (!AppLook.anim) { there = open; p.value = if (open) 1f else 0f; return@LaunchedEffect }
        if (open) {
            there = true
            // (the page is put together first, under the row's own colour, and only then set moving: it stuttered at the start otherwise)
            withFrameNanos { }; withFrameNanos { }
            p.to(1f, 0.84f, 210f)
        } else {
            p.to(0f, 1f, 300f)
            there = false
        }
    }
    Box(Modifier.fillMaxSize()) {
        // (it stays put together underneath, so that closing has nothing to build)
        Box(Modifier.fillMaxSize().then(if (there) Modifier.clearAndSetSemantics { } else Modifier).graphicsLayer { val v = p.value; alpha = if (v > 0.995f) 0f else 1f - 0.6f * v; val s = 1f - 0.08f * v; scaleX = s; scaleY = s }) { list() }
        if (there) Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }.graphicsLayer {
            val v = p.value.coerceIn(0f, 1f)
            if (v < 0.999f) {
                clip = true
                shape = GrowShape(from ?: Rect(size.width * 0.06f, size.height * 0.42f, size.width * 0.94f, size.height * 0.5f), v, 22.dp.toPx())
                // (gone altogether at the very end, onto the row it came from)
                alpha = (v / 0.06f).coerceIn(0f, 1f)
            } else clip = false
        }.drawWithContent {
            drawContent()
            val veil = 1f - (p.value - 0.12f) / 0.5f
            if (veil > 0.01f) drawRect(card, alpha = veil.coerceIn(0f, 1f))
        }) {
            // (the page comes along with the card's upper edge)
            Box(Modifier.fillMaxSize().graphicsLayer { translationY = (from?.top ?: 0f) * (1f - p.value) }) { page() }
        }
    }
}
