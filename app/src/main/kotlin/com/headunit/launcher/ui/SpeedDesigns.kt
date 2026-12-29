package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import com.headunit.launcher.ui.tweenHud as tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys

/** The speedometers a swipe goes through: the arc, and the arc with the average inside. The earlier ones only among themselves. */
private val SPEED_STYLES = listOf("arc", "duo")
private val SPEED_OLD = listOf("sign")

/** The chosen speedometer: "stock" (the app's own) or one of these. */
internal fun speedStyle(engine: NavEngine): String = engine.prefs.s(PreferenceKeys.SPEED_STYLE, "arc")
/** Whether nothing sticks out over the dial (the limit is on it), so what stands above it can come close. */
internal fun speedFlush(engine: NavEngine): Boolean = speedStyle(engine).let { it == "arc" || it == "duo" || it == "sign" }

private class SpeedState(val text: String, val unit: String, val limit: Int?, val estimated: Boolean, val over: Boolean,
                         /** 0..1: how far towards the limit (with no limit, towards 120 km/h). */
                         val frac: Float, val color: Color,
                         /** The speed, the limit (0: none) in m/s, and the one as a share of the other (0 where the limit is only a guess). */
                         val speed: Double, val full: Double, val ratio: Float)

@Composable
private fun speedState(engine: NavEngine, k: Double): SpeedState {
    val c = LocalVw.current
    val lim = shownLimit(engine)
    val sp = shownSpeed(engine) ?: 0.0
    val estimated = shownEstimated(engine)
    val ratio = if (lim != null && lim > 0 && !estimated) (sp / lim).toFloat() else 0f
    val over = shownOver(engine) || ratio > 1.04f
    val color = when {
        over -> Bad
        ratio >= 0.9f -> lerp(Warn, Bad, ((ratio - 0.9f) / 0.14f).coerceIn(0f, 1f))
        else -> c.accent
    }
    val full = if (lim != null && lim > 0) lim else 33.3
    return SpeedState("${Math.round(sp * k)}", if (engine.imperial) "mph" else "km/h",
        lim?.let { (Math.round(it * k / 5.0) * 5).toInt() }, estimated, over, (sp / full).toFloat().coerceIn(0f, 1f), color, sp, lim ?: 0.0, ratio)
}

/** One of the new speedometers; swiped it gives way to the next. */
@Composable
internal fun SpeedDesign(engine: NavEngine, style: String, k: Double) {
    val slide = remember { Animatable(0f) }
    val up = swipesUp(engine.prefs, PreferenceKeys.SWIPE_SPEED)
    Box(Modifier.size(104.dp).swipeOn(up, slide) { d ->
        val l = if (style in SPEED_OLD) SPEED_OLD else SPEED_STYLES
        engine.prefs.put(PreferenceKeys.SPEED_STYLE, l[(l.indexOf(style).coerceAtLeast(0) + d + l.size) % l.size])
    }) {
        // (only the layer reads the slide; it fades without clipping, so the sign on the corner isn't cut off on the way)
        Box(Modifier.graphicsLayer {
            if (up) translationY = slide.value else translationX = slide.value
            alpha = 1f - 0.7f * (kotlin.math.abs(slide.value) / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }) {
            val s = speedState(engine, k)
            when (style) {
                "sign" -> SignDial(engine, s)
                "level" -> { LevelDial(engine, s); CornerSign(engine, s) }
                "round" -> { RoundDial(engine, s); CornerSign(engine, s) }
                else -> { ArcDial(engine, s, style == "duo", k); NextLimit(engine, k) }
            }
        }
    }
}

/**
 * The arc: a thick bar with a darker edge, light from above and a fine shine, in a groove; the limit on a plate in its gap. In your
 * colour, amber close to the limit, red over it, the plate too. [duo]: a thinner one inside it for the average, with a white dot.
 */
@Composable
private fun ArcDial(engine: NavEngine, s: SpeedState, duo: Boolean, k: Double) {
    val c = LocalVw.current
    val surface = c.surface.copy(alpha = 1f); val dark = c.dark
    val avg = if (!duo) null else if (LocalSpeedDemo.current != null) 38.0 / k else engine.tripValues.avg
    val top = if (s.full > 0) s.full * 1.25 else 150 / 3.6
    val frac by animateFloatAsState((s.speed / top).toFloat().coerceIn(0f, 1f), tween(350), label = "arc")
    val inner by animateFloatAsState(((avg ?: 0.0) / top).toFloat().coerceIn(0f, 1f), tween(700), label = "avg")
    val ink by animateColorAsState(if (s.over) Bad else if (s.ratio >= 0.95f) Warn else c.accent, tween(300), label = "arcCol")
    val face = remember(surface, dark) { Brush.verticalGradient(listOf(lerp(surface, c.text, if (dark) 0.055f else 0.0f), surface, lerp(surface, Color.Black, if (dark) 0.3f else 0.06f))) }
    val rim = remember(surface, dark) { Brush.verticalGradient(listOf(lerp(surface, c.text, 0.24f), lerp(surface, c.text, 0.11f), lerp(surface, c.text, 0.05f))) }
    val groove = lerp(surface, Color.Black, if (dark) 0.5f else 0.16f); val bed = lerp(surface, c.text, if (dark) 0.035f else 0.05f); val lip = lerp(surface, c.text, 0.13f)
    val r = if (duo) 44.5f else 43f; val w = if (duo) 8f else 10f
    val light = if (dark) Color(0xFFD9D9E2) else Color(0xFF6A6F7C)
    // (not cut to its round shape: the limit sign hangs a little over its lower edge)
    Box(Modifier.size(104.dp).shadow(10.dp, CircleShape, clip = false).background(face, CircleShape)) {
        Canvas(Modifier.fillMaxSize()) { val st = 1.7.dp.toPx(); drawCircle(rim, size.width / 2 - st / 2, style = Stroke(st)) }
        Canvas(Modifier.fillMaxSize()) {
            dialArc(lip, -135f, 135f, r, w + 1.6f); dialArc(groove, -135f, 135f, r, w); dialArc(bed, -135f, 135f, r - 0.6f, w - 3f)
            if (duo) dialArc(groove, -135f, 135f, 35.3f, 4f)
        }
        // (its brush is made again only when the colour changes, not as the bar moves)
        Box(Modifier.fillMaxSize().drawWithCache {
            val body = Brush.verticalGradient(0f to lerp(ink, Color.White, 0.2f), 0.55f to ink, 1f to lerp(ink, Color.Black, 0.22f)); val edge = lerp(Color.Black, ink, 0.42f); val shine = Color.White.copy(alpha = 0.34f)
            onDrawBehind {
                val a = -135f + 270f * frac
                if (frac > 0.004f) { dialArc(edge, -135f, a, r, w); dialArc(lavaRing(ink, size) ?: body, -135f, a, r, w - (if (duo) 2.8f else 3.2f)); dialArc(shine, -135f, a, r + w * 0.17f, 1.3f) }
                if (duo && avg != null) {
                    val b = -135f + 270f * inner
                    dialArc(groove, -135f, b, 35.3f, 4.6f); dialArc(light, -135f, b, 35.3f, 2.8f)
                    val t = Math.toRadians(b - 90.0); val u = size.width / 104f
                    val at = Offset((52f + 35.3f * kotlin.math.cos(t).toFloat()) * u, (52f + 35.3f * kotlin.math.sin(t).toFloat()) * u)
                    drawCircle(groove, 6.1f * u, at); drawCircle(if (dark) Color.White else Color(0xFF20242C), 3.8f * u, at)
                }
            }
        })
        val big = if (duo) 30f else 37f
        DialText(s.text, if (s.text.length >= 3) big * 0.84f else big, c.text, Modifier.centreAt(if (duo) 43f else 45f))
        if (duo && avg != null) DialText("Ø ${Math.round(avg * k)}", 12.5f, lerp(c.sub, c.text, 0.7f), Modifier.centreAt(64f))
        else DialText(s.unit, 10.5f, c.sub, Modifier.centreAt(if (duo) 64f else 67f))
        s.limit?.let { n -> LimitPlate(engine, (if (s.estimated) "~" else "") + n, s.over, groove, Modifier.centreAt(if (engine.limitSignStyle == "round") 90.5f else 89.5f)) }
    }
}

/** The limit in the dial's gap: the sign itself, or a plate where signs are square. */
@Composable
private fun LimitPlate(engine: NavEngine, text: String, hot: Boolean, round: Color, modifier: Modifier) {
    if (engine.limitSignStyle == "round") {
        Box(modifier.background(round, CircleShape).padding(2.6.dp)) { LimitFace(text, if (com.headunit.launcher.LimitArt.capsule(limitLook())) 30.dp else 29.dp, hot = hot) }
        return
    }
    val edge = if (hot) Color(0xFFFFC2C2) else Color(0xFF1B1B1F)
    val face = remember(hot) { Brush.verticalGradient(if (hot) listOf(Color(0xFFFF6D6D), Color(0xFFE83A3A)) else listOf(Color.White, Color(0xFFDCDCE2))) }
    Box(modifier.background(round, CircleShape).padding(2.6.dp).background(edge, CircleShape).padding(3.dp).background(face, CircleShape)
        .size(if (text.length >= 3) 36.dp else 28.dp, 17.dp), contentAlignment = Alignment.Center) { DialText(text, if (text.length >= 4) 12.5f else 14.5f, if (hot) Color.White else Color(0xFF141416)) }
}

/** The next limit on the way: a small sign on the dial's inner top corner, with how far it is under it. */
@Composable
private fun NextLimit(engine: NavEngine, k: Double) {
    if (!engine.prefs.b(PreferenceKeys.NEXT_LIMIT, true)) return
    val nx = shownNext(engine) ?: return
    val c = LocalVw.current
    var onLeft by remember { mutableStateOf(engine.mirrored) }
    Box(Modifier.size(104.dp).onGloballyPositioned { lc ->
        val w = lc.findRootCoordinates().size.width
        if (w > 0) { val l = lc.positionInRoot().x + lc.size.width / 2f < w / 2f; if (l != onLeft) onLeft = l }
    }) {
        val x = if (onLeft) 101f else 3f
        Box(Modifier.centreAt(13f, x)) { LimitSignFace((Math.round(nx.first * k / 5.0) * 5).toInt(), engine.limitSignStyle, 29.dp) }
        Box(Modifier.centreAt(35f, x)) { Box(Modifier.panel(3.dp, CircleShape, c.surface.copy(alpha = 1f)).padding(horizontal = 6.dp, vertical = 1.dp)) { DialText(com.headunit.launcher.Geo.fmtDist(nx.second, engine.imperial), 10.5f, c.text) } }
    }
}

@Composable
private fun Number(text: String, size: TextUnit, color: Color) {
    Text(text, color = color, maxLines = 1, softWrap = false,
        style = TextStyle(fontFamily = AppFont, fontSize = size, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"))
}

/** The speed with its unit under it, in the middle. */
@Composable
private fun Readout(s: SpeedState, size: TextUnit, color: Color, unit: Color) {
    androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy((-6).dp)) {
        Number(s.text, if (s.text.length >= 3) size * 0.82f else size, color)
        Text(s.unit, color = unit, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/** Design 1: a plain round dial with a bold arc up to the limit; over it, the whole dial turns reddish. */
@Composable
private fun RoundDial(engine: NavEngine, s: SpeedState) {
    val c = LocalVw.current
    val frac by animateFloatAsState(s.frac, tween(350), label = "dial")
    val arc by animateColorAsState(s.color, tween(400), label = "dialCol")
    val fill = if (s.over) lerp(c.surface.copy(alpha = 1f), Bad, 0.2f) else c.surface
    Box(Modifier.size(104.dp).panel(10.dp, CircleShape, fill), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 9.dp.toPx(); val inset = w / 2 + 6.dp.toPx()
            val at = Offset(inset, inset); val sz = Size(size.width - 2 * inset, size.height - 2 * inset)
            val st = Stroke(w, cap = StrokeCap.Round)
            drawArc(c.tile, 135f, 270f, false, at, sz, style = st)
            if (frac > 0.005f) drawArc(arc, 135f, 270f * frac, false, at, sz, style = st)
        }
        Readout(s, 36.sp, speedTint(engine) ?: c.text, c.sub)
    }
}

/** How far over the limit the ring of Design 2 is full and red: 21 km/h (13 mph). */
private const val FULL_OVER_KMH = 21
private const val FULL_OVER_MPH = 13

/**
 * Design 2: a ring that fills with your speed, the limit in a small plate along the bottom. Blue below the limit, orange from the
 * limit on (not quite full yet), and full and red at 21 km/h over it.
 */
@Composable
private fun SignDial(engine: NavEngine, s: SpeedState) {
    val c = LocalVw.current
    val surface = c.surface.copy(alpha = 1f)
    if (s.limit == null) {
        Box(Modifier.size(104.dp).panel(10.dp, CircleShape, surface), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 4.dp.toPx()
                drawCircle(c.tile, size.minDimension / 2 - 7.dp.toPx(), style = Stroke(w))
            }
            Readout(s, 34.sp, speedTint(engine) ?: c.text, c.sub)
        }
        return
    }
    // (by the figures shown, so the colour changes exactly when the number reaches the limit on the plate)
    val shown = s.text.toIntOrNull() ?: 0
    val full = s.limit + if (engine.imperial) FULL_OVER_MPH else FULL_OVER_KMH
    val far = shown >= full
    val frac by animateFloatAsState((shown.toFloat() / full).coerceIn(0f, 1f), tween(350), label = "sign")
    val ring by animateColorAsState(if (far) Color(0xFFE3262F) else if (shown >= s.limit) Color(0xFFFF9800) else c.accent, tween(300), label = "signCol")
    Box(Modifier.size(104.dp).panel(10.dp, CircleShape, if (far) lerp(surface, Bad, 0.28f) else surface), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 11.dp.toPx()
            val at = Offset(w / 2, w / 2); val sz = Size(size.width - w, size.height - w)
            drawArc(c.tile, 0f, 360f, false, at, sz, style = Stroke(w))
            // (from behind the plate at the bottom, round clockwise)
            if (frac > 0.005f) drawArc(ring, 90f, 360f * frac, false, at, sz, style = Stroke(w, cap = if (frac < 0.995f) StrokeCap.Round else StrokeCap.Butt))
        }
        Readout(s, 32.sp, c.text, c.sub)
    }
    // (a guessed limit is marked with ~)
    Box(Modifier.size(104.dp), contentAlignment = Alignment.BottomCenter) {
        Box(Modifier.widthIn(min = 40.dp).panel(4.dp, RoundedCornerShape(50), Color.White)
            .padding(horizontal = 9.dp, vertical = 1.dp), contentAlignment = Alignment.Center) {
            Number((if (s.estimated) "~" else "") + s.limit, 15.sp, Color(0xFF111111))
        }
    }
}

/** Design 4: the dial fills like a glass, up to the limit; red once over it. */
@Composable
private fun LevelDial(engine: NavEngine, s: SpeedState) {
    val c = LocalVw.current
    val surface = c.surface.copy(alpha = 1f)
    val level by animateFloatAsState(s.frac, tween(450), label = "level")
    val water by animateColorAsState(if (s.over) Bad else lerp(s.color, surface, 0.45f), tween(400), label = "levelCol")
    // (kept and reused: nothing new is made while driving)
    val round = remember { Path() }
    val wave = remember { Path() }
    Box(Modifier.size(104.dp).panel(10.dp, CircleShape, surface), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            if (level <= 0.005f) return@Canvas
            val w = size.width; val h = size.height
            round.rewind(); round.addOval(Rect(0f, 0f, w, h))
            val top = h - h * 0.82f * level
            val rise = 4.dp.toPx()
            wave.rewind()
            wave.moveTo(0f, top)
            for (i in 0..3) wave.quadraticTo(w * (i * 0.25f + 0.125f), top + if (i % 2 == 0) -rise else rise, w * (i + 1) * 0.25f, top)
            wave.lineTo(w, h); wave.lineTo(0f, h); wave.close()
            clipPath(round) { drawPath(wave, water) }
        }
        Readout(s, 36.sp, if (s.over) Color.White else speedTint(engine) ?: c.text, if (s.over) Color.White else c.text.copy(alpha = 0.75f))
    }
}

/** The limit sign on the dial's inner top corner, as on the app's own speedometer. */
@Composable
private fun CornerSign(engine: NavEngine, s: SpeedState) {
    if (s.limit == null) return
    var onLeftHalf by remember { mutableStateOf(engine.mirrored) }
    Box(Modifier.size(104.dp).onGloballyPositioned { lc ->
        val rootW = lc.findRootCoordinates().size.width
        if (rootW > 0) { val left = lc.positionInRoot().x + lc.size.width / 2f < rootW / 2f; if (left != onLeftHalf) onLeftHalf = left }
    }) {
        val right = LocalSpeedDemo.current?.onLeft ?: onLeftHalf
        val atTop = LocalSpeedAtTop.current
        Box(Modifier.align(if (atTop) (if (right) Alignment.BottomEnd else Alignment.BottomStart) else if (right) Alignment.TopEnd else Alignment.TopStart)
            .offset(x = if (right) 22.dp else (-22).dp, y = if (atTop) 14.dp else (-14).dp)) {
            SpeedLimitSign(engine, if (engine.limitSignStyle != "round") 56.dp else 48.dp)
        }
    }
}
