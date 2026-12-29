package com.headunit.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.BarEvent
import com.headunit.launcher.EtaInfo
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.LL
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.Route
import com.headunit.launcher.WazeLink
import com.headunit.launcher.fmtFuelPrice
import kotlinx.coroutines.launch

private val CARD_STYLES = listOf("n1", "n2", "n3", "n4", "n5")

/** The card along the bottom while navigating: one of [CARD_STYLES], "compact" or "original". (The earlier route bands count as Design 2.) */
internal fun tripCardStyle(prefs: Prefs): String =
    prefs.s(PreferenceKeys.TRIP_BAR, "n2").let { if (it in CARD_STYLES || it == "compact" || it == "original") it else "n2" }

/** Laid out to fit exactly, so a bigger text size in Android would push the figures out of it. */
@Composable
private fun FixedText(content: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, 1f), content = content)
}

/** Something that gives way to its neighbour when swiped sideways: it follows the finger, and the next one comes in from the other side. */
@Composable
private fun Swiped(modifier: Modifier, onNext: (Int) -> Unit, content: @Composable () -> Unit) {
    val slide = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val next by rememberUpdatedState(onNext)
    Box(modifier.clipToBounds().pointerInput(Unit) {
        var dragged = 0f
        detectHorizontalDragGestures(onDragStart = { dragged = 0f },
            onDragCancel = { scope.launch { slide.animateTo(0f, spring(0.8f, 400f)) } },
            onDragEnd = {
                val width = size.width.toFloat()
                val dir = if (dragged > 0f) 1 else -1
                val far = kotlin.math.abs(dragged) > width * 0.18f
                scope.launch {
                    if (far) {
                        try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}
                        if (AppLook.anim) slide.animateTo(dir * width, tween(120))
                        // (left: the next one, right: the one before)
                        next(-dir)
                        if (AppLook.anim) slide.snapTo(-dir * width)
                    }
                    slide.animateTo(0f, if (AppLook.anim) spring(0.85f, 420f) else snap())
                }
            }) { change, dx ->
            change.consume()
            dragged += dx
            val x = dragged.coerceIn(-size.width.toFloat(), size.width.toFloat())
            scope.launch { slide.snapTo(x) }
        }
    }) {
        // (only the layer reads the slide: nothing is rebuilt while it moves)
        Box(Modifier.graphicsLayer { translationX = slide.value }) { content() }
    }
}

// ---------------------------------------------------------------- the top of the card, all there is of it when folded

/** The card's top: your top speed, time left, arrival, distance, End and the route bar. Swiped sideways, the next design. */
@Composable
internal fun TripTop(engine: NavEngine, style: String, e: EtaInfo, timeColor: Color, onSwipe: () -> Unit) {
    val now by rememberUpdatedState(style)
    val swiped by rememberUpdatedState(onSwipe)
    FixedText {
        Swiped(Modifier.fillMaxWidth(), { step ->
            val i = CARD_STYLES.indexOf(now).coerceAtLeast(0)
            engine.prefs.put(PreferenceKeys.TRIP_BAR, CARD_STYLES[(i + step + CARD_STYLES.size) % CARD_STYLES.size])
            swiped()
        }) {
            val v = Figures(tripTime(e.secs), e.arrive, Geo.fmtDist(e.dist, engine.imperial), timeColor)
            Box(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = 2.dp, bottom = 14.dp)) {
                when (style) {
                    "n1" -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        MaxRing(engine, 78.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) { FigureRow(v, 17f, Modifier.weight(1f).padding(end = 10.dp)); End(engine, 42.dp) }
                            CardBar(engine)
                        }
                    }
                    "n3" -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        MaxRing(engine, 82.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) { FigureTiles(v, Modifier.weight(1f).padding(end = 8.dp)); End(engine, 42.dp) }
                            CardBar(engine)
                        }
                    }
                    "n4" -> Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { MaxPill(engine); FigureRow(v, 18f, Modifier.weight(1f).padding(horizontal = 11.dp)); End(engine, 46.dp) }
                        CardBar(engine)
                    }
                    "n5" -> Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                        MaxRing(engine, 78.dp)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) { FigureRow(v, 17f, Modifier.fillMaxWidth()); CardBar(engine) }
                        End(engine, 56.dp)
                    }
                    else -> Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) { MaxRing(engine, 66.dp); FigureRow(v, 19f, Modifier.weight(1f).padding(horizontal = 14.dp)); End(engine, 48.dp) }
                        CardBar(engine)
                    }
                }
            }
        }
    }
}

private class Figures(val time: String, val arrive: String, val dist: String, val timeColor: Color)

/** "13 min", and from an hour on "1:25 h", which is short enough for the row. */
private fun tripTime(secs: Double): String {
    val m = Math.round(secs / 60.0).toInt().coerceAtLeast(0)
    return if (m < 60) "$m min" else "%d:%02d h".format(m / 60, m % 60)
}

@Composable
private fun Num(text: String, size: TextUnit, color: Color, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.ExtraBold) {
    Text(text, color = color, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis, modifier = modifier,
        style = TextStyle(fontFamily = AppFont, fontSize = size, fontWeight = weight, fontFeatureSettings = "tnum"))
}

/** Time left, arrival and distance in a row, as large as there's room for. */
@Composable
private fun FigureRow(v: Figures, largest: Float, modifier: Modifier) {
    val c = LocalVw.current
    BoxWithConstraints(modifier) {
        val chars = v.time.length + v.arrive.length + v.dist.length
        val fs = ((maxWidth.value - 3 * 20f - 2 * 8f) / (chars * 0.58f)).coerceIn(10f, largest)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconFigure(Icons.Rounded.Schedule, v.time, fs, v.timeColor, v.timeColor)
            IconFigure(Icons.Rounded.Flag, v.arrive, fs, c.text, c.accent)
            IconFigure(Icons.Rounded.Route, v.dist, fs, c.text, c.accent)
        }
    }
}

@Composable
private fun IconFigure(icon: ImageVector, text: String, size: Float, color: Color, tint: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        Num(text, size.sp, color, Modifier.padding(start = 4.dp))
    }
}

/** The same three, each on a tile of its own (Design 3). */
@Composable
private fun FigureTiles(v: Figures, modifier: Modifier) {
    val c = LocalVw.current
    BoxWithConstraints(modifier) {
        val each = (maxWidth - 6.dp) / 3
        val longest = maxOf(v.time.length, v.arrive.length, v.dist.length)
        val fs = ((each.value - 27f) / (longest * 0.58f)).coerceIn(9f, 16f)
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            @Composable fun tile(shape: RoundedCornerShape, fill: Color, icon: ImageVector, text: String, ink: Color, tint: Color) {
                Row(Modifier.width(each).height(42.dp).clip(shape).background(fill), Arrangement.Center, Alignment.CenterVertically) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(15.dp))
                    Num(text, fs.sp, ink, Modifier.padding(start = 4.dp))
                }
            }
            tile(RoundedCornerShape(21.dp, 8.dp, 8.dp, 21.dp), v.timeColor.copy(alpha = 0.18f).compositeOver(c.surface), Icons.Rounded.Schedule, v.time, v.timeColor, v.timeColor)
            tile(RoundedCornerShape(8.dp), c.tile, Icons.Rounded.Flag, v.arrive, c.text, c.accent)
            tile(RoundedCornerShape(8.dp, 21.dp, 21.dp, 8.dp), c.tile, Icons.Rounded.Route, v.dist, c.text, c.accent)
        }
    }
}

@Composable
private fun End(engine: NavEngine, size: Dp) {
    Box(Modifier.size(size).pressClick { engine.endRoute() }.clip(CircleShape).background(Bad), contentAlignment = Alignment.Center) {
        Icon(Icons.Rounded.Close, L.t("End route"), tint = Color.White, modifier = Modifier.size(size * 0.55f))
    }
}

/** The top speed's orange, deep enough to read on a light card. */
@Composable
private fun maxInk(): Color = if (LocalVw.current.surface.luminance() > 0.5f) Color(0xFFB26A00) else Color(0xFFFFB74D)

/** Your top speed on this trip (m/s), read on its own so nothing else is redrawn with every position. */
@Composable
private fun topSpeed(engine: NavEngine): Double? {
    if (LocalSampleDesign.current != null) return 36.7
    val top by remember(engine) { derivedStateOf { engine.tripValues.max } }
    return top
}

/** The top speed in a ring that's full at 200 km/h. */
@Composable
private fun MaxRing(engine: NavEngine, size: Dp) {
    val c = LocalVw.current
    val top = topSpeed(engine)
    val ink = maxInk()
    val frac by animateFloatAsState(((top ?: 0.0) * 3.6 / 200.0).toFloat().coerceIn(0f, 1f), if (AppLook.anim) spring(0.8f, 120f) else snap(), label = "max")
    val text = if (top == null) "–" else "${Math.round(top * if (engine.imperial) 2.23694 else 3.6)}"
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 8.dp.toPx()
            val at = Offset(w / 2, w / 2); val sz = Size(this.size.width - w, this.size.height - w)
            drawArc(c.tile, 135f, 270f, false, at, sz, style = Stroke(w, cap = StrokeCap.Round))
            if (frac > 0.005f) drawArc(ink, 135f, 270f * frac, false, at, sz, style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((-6).dp)) {
            Num(text, (size.value * (if (text.length > 2) 0.30f else 0.36f)).sp, ink)
            Num("max", 10.sp, c.sub, weight = FontWeight.Bold)
        }
    }
}

/** The same without the ring (Design 4). */
@Composable
private fun MaxPill(engine: NavEngine) {
    val c = LocalVw.current
    val top = topSpeed(engine)
    val ink = maxInk()
    Row(Modifier.height(46.dp).clip(CircleShape).background(ink.copy(alpha = 0.2f).compositeOver(c.surface)).padding(horizontal = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Speed, "max", tint = ink, modifier = Modifier.size(20.dp))
        Num(if (top == null) "–" else "${Math.round(top * if (engine.imperial) 2.23694 else 3.6)}", 21.sp, ink, Modifier.padding(start = 5.dp))
    }
}

// ---------------------------------------------------------------- what's ahead: shared by the bar, the road and the list

private class Ahead(val off: Double, val kind: String, val waze: Int?, val name: String, val delayMin: Int, val limit: Double?, val span: Double = 0.0, var src: String = "") {
    val icon: ImageVector get() = if (waze != null) wazeIcon(waze) else barIcon(kind)
    val color: Color get() = if (waze != null) wazeColour(waze) else when (kind) {
        // (like the plain route bar's colours, but deep enough for a white symbol)
        "works" -> wazeColour(WazeLink.WORKS)
        "incident" -> wazeColour(WazeLink.HAZARD)
        "jam" -> wazeColour(WazeLink.JAM)
        "rail", "ford" -> Color(0xFF5B6B8C)
        else -> barColor(kind)
    }
    fun title(): String = when (kind) {
        "camera" -> if (name == "mobile") L.t("Mobile camera") else L.t("Speed camera"); "avg" -> L.t("Average speed check"); "works" -> L.t("Roadworks"); "closed" -> L.t("Road closed")
        "accident" -> L.t("Accident"); "jam" -> L.t("Traffic jam"); "rail" -> L.t("Level crossing"); "ford" -> L.t("Ford")
        "services" -> name.ifBlank { L.t("Services") }; "stop" -> name.ifBlank { L.t("Stops") }
        "incident" -> if (name.isBlank()) L.t("Hazard") else L.t(name)
        else -> name
    }
}

/** Every warning on the route, the most important first and each once: Waze's first, then those of the app's own sources. */
private fun aheadOf(r: Route, waze: List<BarEvent>, own: List<BarEvent>): List<Ahead> {
    val out = ArrayList<Ahead>()
    for (e in waze.sortedBy { it.kind } + own) {
        val w = if (e.kind.startsWith("waze")) e.kind.removePrefix("waze").toIntOrNull() else null
        val kind = when (w) { null -> e.kind; WazeLink.CAMERA -> "camera"; WazeLink.WORKS -> "works"; WazeLink.HAZARD -> "incident"; else -> "jam" }
        // (the same thing from two sources is shown once)
        val src = e.src.ifEmpty { if (w != null) "w" else "" }
        val same = out.firstOrNull { it.kind == kind && kotlin.math.abs(it.off - e.off) < (if (kind == "camera") 150.0 else 300.0) }
        if (same != null) { same.src = com.headunit.launcher.WarnArt.join(same.src, src); continue }
        val limit = e.limit ?: if (kind == "camera" || kind == "works") r.limits.firstOrNull { e.off >= it.off && e.off < it.end }?.ms else null
        out += Ahead(e.off, kind, w, e.name, e.delayMin, limit, e.span, src)
    }
    return out
}

@Composable
private fun rememberAhead(engine: NavEngine, r: Route): List<Ahead> {
    val waze = engine.waze.onRoute
    val own = engine.barEvents
    val limits = r.limits
    return remember(r, waze, own, limits) { aheadOf(r, waze, own) }
}

private class Slot(val x: Dp, val what: Ahead)

/** The slim route bar: driven, traffic, a round symbol for each warning and a green flag at the end. */
@Composable
private fun CardBar(engine: NavEngine) {
    if (LocalSampleDesign.current != null) { SampleBar(engine); return }
    val r = engine.route ?: return
    if (!engine.showRouteBar) return
    val c = LocalVw.current
    val len = maxOf(1.0, r.len)
    val all = rememberAhead(engine, r)
    val dot = 26.dp
    val high = 32.dp
    val sourced = engine.prefs.b(PreferenceKeys.SHOW_SOURCE, true)
    val bar = 16.dp
    BoxWithConstraints(Modifier.fillMaxWidth().height(high)) {
        val w = maxWidth
        val frac = (engine.barProgress / len).coerceIn(0.0, 1.0).toFloat()
        // (in steps of a third of a dp: the symbols aren't placed anew with every position)
        val step = (w.value * frac * 3).toInt()
        val slots = remember(all, w, step, sourced) {
            val out = ArrayList<Slot>()
            // (a sign with several sources needs room for them)
            val each = dot + 4.dp + (if (sourced && all.any { it.src.length > 1 }) 10.dp else 0.dp)
            val low = (w * frac).coerceAtLeast(0.dp)
            val last = maxOf(0.dp, w - dot - each)
            for (e in all) {
                val f = (e.off / len).toFloat()
                if (f <= frac || f > 1f) continue
                val at = (w * f - dot / 2).coerceIn(0.dp, last)
                fun free(x: Dp) = out.none { kotlin.math.abs((it.x - x).value) < each.value - 0.5f }
                // its own place, or right beside the one that's already there: on a long route two warnings can be a few pixels apart
                val x = if (free(at)) at else out.flatMap { listOf(it.x - each, it.x + each) }
                    .filter { it >= low && it <= last && kotlin.math.abs((it - at).value) <= each.value * 1.5f && free(it) }
                    .minByOrNull { kotlin.math.abs((it - at).value) } ?: continue
                out.add(Slot(x, e))
            }
            out
        }
        val driven = c.accent.copy(alpha = 0.3f).compositeOver(c.surface)
        val shape = remember { Path() }
        Canvas(Modifier.offset(y = (high - bar) / 2).fillMaxWidth().height(bar)) {
            shape.rewind()
            shape.addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(size.height / 2f)))
            clipPath(shape) {
                drawRect(lavaBar(c.accent))
                for (i in r.sev.indices) {
                    if (r.sev[i] <= 0 || i + 1 >= r.cum.size) continue
                    val a = (r.cum[i] / len * size.width).toFloat()
                    val b = (r.cum[i + 1] / len * size.width).toFloat()
                    drawRect(if (r.sev[i] == 1) Warn else Bad, Offset(a, 0f), Size(maxOf(b - a, 2f), size.height))
                }
                drawRect(driven, Offset.Zero, Size(size.width * frac, size.height))
            }
        }
        val solid = c.surface.copy(alpha = 1f)
        @Composable fun mark(x: Dp, color: Color, icon: ImageVector) {
            Box(Modifier.offset(x = x - 3.dp, y = 0.dp).size(dot + 6.dp).background(solid, CircleShape).padding(3.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        mark(w - dot, Good, Icons.Rounded.Flag)
        for (s in slots) if (s.what.kind != "camera") mark(s.x, s.what.color, s.what.icon)
        for (s in slots) if (s.what.kind == "camera") WarnSign(engine, WazeLink.CAMERA, engine.shownLimit(s.what.limit), s.what.src, 31.dp, solid, Modifier.offset(x = s.x - 2.5.dp, y = 0.5.dp), small = 0.42f)
            else SourceIndex(engine, s.what.src, 31.dp, solid, Modifier.offset(x = s.x - 2.5.dp, y = 0.5.dp), small = 0.42f)
        // you
        Box(Modifier.offset(x = (w * frac - 6.dp).coerceIn((-2).dp, maxOf(0.dp, w - 10.dp)), y = 1.dp).size(12.dp, high - 2.dp)
            .background(solid, CircleShape).padding(2.dp).background(if (c.dark) Color.White else c.text, CircleShape))
    }
}

// ---------------------------------------------------------------- opened: three pages to swipe through

private const val PAGES = 3

/** Below the card's top when it's pulled up: the music player, the stops, and what's ahead. */
@Composable
internal fun TripPages(engine: NavEngine, height: Dp, onTouch: () -> Unit, close: () -> Unit) {
    val c = LocalVw.current
    val page = engine.prefs.i(PreferenceKeys.TRIP_PAGE, 0).coerceIn(0, PAGES - 1)
    val now by rememberUpdatedState(page)
    val touch by rememberUpdatedState(onTouch)
    FixedText {
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 6.dp)) {
            Swiped(Modifier.fillMaxWidth().height(height), { step ->
                engine.prefs.put(PreferenceKeys.TRIP_PAGE, (now + step + PAGES) % PAGES)
                touch()
            }) {
                androidx.compose.runtime.key(page) {
                    when (page) {
                        0 -> MusicPage(height, onTouch)
                        1 -> HudStops(engine, height, onTouch, close)
                        else -> EventsPage(engine, rememberComing(engine), eventsLook(engine), height, onTouch) { e ->
                            close()
                            val text = listOf(e.title.let { if (it.length > 24) it.take(23) + "…" else it }, e.note).filter { it.isNotEmpty() }.joinToString(" · ")
                            engine.showAhead(e.off, e.span, text, e.kind, androidx.compose.ui.graphics.lerp(e.color, Color.White, 0.22f).toArgb(), 0xFF14162A.toInt())
                        }
                    }
                }
            }
            // which page this is; a tap on a dot goes there
            val names = listOf(L.t("Music player"), L.t("Stops"), L.t("What's ahead"))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Row(Modifier.fillMaxWidth().height(36.dp), Arrangement.Center, Alignment.CenterVertically) {
                for (i in 0 until PAGES) {
                    val w by animateDpAsState(if (i == page) 24.dp else 8.dp, if (AppLook.anim) spring(0.55f, 400f) else snap(), label = "dot")
                    val ink by androidx.compose.animation.animateColorAsState(if (i == page) c.accent else c.sub.copy(alpha = 0.45f), tween(if (AppLook.anim) 200 else 0), label = "ink")
                    Box(Modifier.height(30.dp).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClickLabel = names[i]) { engine.prefs.put(PreferenceKeys.TRIP_PAGE, i); onTouch() }
                        .padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(w.coerceAtLeast(1.dp), 8.dp).background(ink, CircleShape))
                    }
                }
            }
            KeepDrive(engine, Modifier.align(Alignment.CenterEnd)) }
        }
    }
}

/** Everything ahead on the route, nearest first, with how far off and how long until then. Follows your position in steps of 25 m. */
@Composable
private fun rememberComing(engine: NavEngine): List<Coming> {
    val r = engine.route ?: return emptyList()
    val all = rememberAhead(engine, r)
    val at by remember(engine) { derivedStateOf { Math.floor(engine.barProgress / 25.0) * 25.0 } }
    val left by remember(engine) { derivedStateOf { engine.eta?.secs ?: -1.0 } }
    // the time from the start to each point, where the route says how long each piece takes
    val times = r.segmentTimes
    val sums = remember(times) { if (times.size != r.pts.size - 1) null else DoubleArray(times.size + 1).also { for (i in times.indices) it[i + 1] = it[i] + times[i] } }
    fun reach(m: Double): Double { val i = java.util.Arrays.binarySearch(r.cum, m).let { if (it < 0) -it - 1 else it }; return sums!![i.coerceIn(0, sums.size - 1)] }
    val imperial = engine.imperial
    return remember(all, at, left, sums, imperial, L.locale) {
        val rest = maxOf(1.0, r.len - at)
        val whole = if (sums == null) 0.0 else sums.last() - reach(at)
        all.filter { it.off > at }.sortedBy { it.off }.map { a ->
            // (the pieces' times give the share, the arrival time the total: both then say the same)
            val share = if (sums != null && whole > 1.0) (reach(a.off) - reach(at)) / whole else (a.off - at) / rest
            val limit = a.limit?.let { "${(Math.round(it * (if (imperial) 2.23694 else 3.6) / 5.0) * 5)}" + (if (imperial) " mph" else " km/h") }
            val note = listOfNotNull(if (a.span >= 150.0) L.t("{0} long", Geo.fmtDist(a.span, imperial)) else null, limit).joinToString(" · ")
            Coming("${a.kind}${Math.round(a.off)}", a.icon, a.color, a.title(), note, a.delayMin, a.off - at, if (left < 0) -1.0 else left * share.coerceIn(0.0, 1.0), a.kind, a.waze != null, a.off, a.span, a.src, engine.shownLimit(a.limit))
        }.distinctBy { it.id }
    }
}

// ---------------------------------------------------------------- examples for the settings

/** The route bar of an example trip: a third driven, a queue, two warnings and the flag. */
@Composable
private fun SampleBar(engine: NavEngine) {
    val c = LocalVw.current
    val solid = c.surface.copy(alpha = 1f)
    BoxWithConstraints(Modifier.fillMaxWidth().height(32.dp)) {
        val w = maxWidth
        Canvas(Modifier.offset(y = 8.dp).fillMaxWidth().height(16.dp)) {
            val shape = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(size.height / 2f))) }
            clipPath(shape) {
                drawRect(lavaBar(c.accent))
                drawRect(Warn, Offset(size.width * 0.44f, 0f), Size(size.width * 0.07f, size.height))
                drawRect(Bad, Offset(size.width * 0.51f, 0f), Size(size.width * 0.06f, size.height))
                drawRect(c.accent.copy(alpha = 0.3f).compositeOver(solid), Offset.Zero, Size(size.width * 0.3f, size.height))
            }
        }
        @Composable fun mark(x: Dp, color: Color, icon: ImageVector) = Box(Modifier.offset(x = x - 3.dp).size(32.dp).background(solid, CircleShape).padding(3.dp).background(color, CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Color.White, modifier = Modifier.size(16.dp))
        }
        mark(w - 26.dp, Good, Icons.Rounded.Flag)
        WarnSign(engine, WazeLink.CAMERA, 70, "wo", 31.dp, solid, Modifier.offset(x = w * 0.66f - 2.5.dp, y = 0.5.dp), small = 0.42f)
        Box(Modifier.offset(x = w * 0.3f - 6.dp, y = 1.dp).size(12.dp, 30.dp).background(solid, CircleShape).padding(2.dp).background(if (c.dark) Color.White else c.text, CircleShape))
    }
}

/** The card along the bottom, in design [style]. */
@Composable
internal fun TripCardSample(engine: NavEngine, style: String) {
    val e = remember { EtaInfo("18:42", 21_000.0, 1140.0, 0) }
    CompositionLocalProvider(LocalSampleDesign provides style, LocalVw provides deepVw(LocalVw.current)) {
        val c = LocalVw.current
        androidx.compose.foundation.layout.Column(Modifier.fillMaxWidth().panel(10.dp, ExpressiveSheetShape, c.surface.copy(alpha = 1f)).padding(top = 12.dp)) {
            val tint = delayTint(0, c.surface)
            when (style) {
                "compact" -> CompactTrip(engine, Geo.fmtDur(e.secs), L.t("time left"), tint, e.arrive, Geo.fmtDist(e.dist, engine.imperial))
                "original" -> ExpressiveTrip(engine, Geo.fmtDur(e.secs), L.t("time left"), tint, e.arrive, Geo.fmtDist(e.dist, engine.imperial), false, onTap = {}, close = {})
                else -> TripTop(engine, style, e, tint) { }
            }
        }
    }
}
