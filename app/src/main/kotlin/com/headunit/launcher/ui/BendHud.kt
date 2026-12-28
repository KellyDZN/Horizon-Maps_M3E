package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.tweenHud as tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Curves
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/*
 * The curve display: on country roads the next curve in its exact shape with how far it is and a comfortable speed ("next"), or the
 * next 500 m of road with each curve in its colour ("road"). With no curve near, in towns and on
 * motorways, the road ahead in grey. Swiped, it changes to the other; held, it's moved like the others.
 */

internal fun bendStyle(prefs: Prefs): String = prefs.s(PreferenceKeys.BEND_HUD, "next").let { if (it == "road" || it == "off") it else "next" }

private val Inks = listOf(Color(0xFF6FE08F), Color(0xFFFFD24A), Color(0xFFFF9A3D), Color(0xFFFF5A5A))

@Composable
internal fun BendHud(engine: NavEngine, style: String, size: Float, modifier: Modifier, lift: Modifier) {
    val d = LocalDensity.current; val c = LocalVw.current
    val slide = remember { Animatable(0f) }
    val up = swipesUp(engine.prefs, PreferenceKeys.SWIPE_BEND)
    CompositionLocalProvider(LocalDensity provides Density(d.density * size, 1f)) {
        Box(modifier.then(lift).swipeOn(up, slide) { engine.prefs.put(PreferenceKeys.BEND_HUD, if (style == "road") "next" else "road") }
            .pointerInput(Unit) { detectTapGestures(onLongPress = {}, onTap = {}) }
            .graphicsLayer {
                if (up) translationY = slide.value else translationX = slide.value
                compositingStrategy = CompositingStrategy.ModulateAlpha
                alpha = 1f - 0.7f * (kotlin.math.abs(slide.value) / this.size.width.coerceAtLeast(1f)).coerceIn(0f, 1f)
            }) {
            val solid = c.surface.alpha >= 0.99f
            val edge = presetEdge(c.surface) ?: if (AppLook.amoled && c.surface == Color.Black) AmoledEdge else lerp(c.surface.copy(alpha = 1f), c.text, 0.1f)
            Box(Modifier.size(104.dp).graphicsLayer { shape = CircleShape; clip = true; shadowElevation = if (solid) 10.dp.toPx() else 0f }.background(c.surface)
                .drawBehind { drawCircle(edge, (this.size.width - 1.4.dp.toPx()) / 2, style = Stroke(1.4.dp.toPx())) })
            Live(engine, style)
        }
    }
}

/** The figures are read here, so only this is redrawn as they change. */
@Composable
private fun Live(engine: NavEngine, style: String) {
    val now = engine.curveAhead
    // (kept while the display fades out)
    val held = remember { arrayOfNulls<NavEngine.CurveAhead>(1) }
    if (now != null) held[0] = now
    val a = now ?: held[0] ?: return
    val course = engine.course
    if (style == "road" && course != null) RoadFace(a.curve, a.dist, course, a.at.toFloat(), engine.imperial)
    else NextFace(a.curve, a.shape, a.dist, if (!a.open) "–" else if (a.straight) L.t("straight") else L.t("gentle"), engine.imperial)
}

@Composable
internal fun BendSample(style: String) {
    val c = LocalVw.current; val surface = c.surface.copy(alpha = 1f)
    val course = remember {
        val n = 90; val x = FloatArray(n); val y = FloatArray(n); var h = 0f
        for (i in 1 until n) { h += (if (i in 13..20) 9f else if (i in 25..34) -13f else if (i in 41..48) 11f else 0f); x[i] = x[i - 1] + 10f * sin(h / 57.3f); y[i] = y[i - 1] + 10f * cos(h / 57.3f) }
        fun shape(a: Int, b: Int) = FloatArray((b - a) * 2) { val i = a + it / 2; if (it % 2 == 0) x[i] - x[a] else y[i] - y[a] }
        Curves.Course(listOf(Curves.Curve(130.0, 205.0, 19.0, Curves.MIDDLE, true, false, shape(9, 24)), Curves.Curve(250.0, 345.0, 10.0, Curves.HAIRPIN, false, false, shape(22, 38)),
            Curves.Curve(410.0, 485.0, 14.0, Curves.TIGHT, true, false, shape(38, 52))), x, y)
    }
    val tight = remember { val s = FloatArray(32); var h = 0f; for (i in 1 until 16) { if (i in 4..11) h -= 16f; s[i * 2] = s[i * 2 - 2] + 8f * sin(h / 57.3f); s[i * 2 + 1] = s[i * 2 - 1] + 8f * cos(h / 57.3f) }
        Curves.Curve(0.0, 90.0, 11.2, Curves.TIGHT, false, false, s) }
    Box(Modifier.size(104.dp).background(surface, CircleShape).drawBehind { drawCircle(lerp(surface, c.text, 0.1f), (size.width - 1.4.dp.toPx()) / 2, style = Stroke(1.4.dp.toPx())) }) {
        if (style == "road") RoadFace(course.curves[0], 120.0, course, 10f, false) else NextFace(tight, tight.shape, 120.0, "", false)
    }
}

private fun speedOf(mps: Double, imperial: Boolean) = "~${(Math.round(mps * (if (imperial) 2.23694 else 3.6) / 5.0) * 5)}"

/** With no curve near: the arrow and the ring's figures in this grey. */
private val Calm = Color(0xFF83838E)

/**
 * The next curve: a ring that fills as it comes closer, its shape as an arrow, how far it is, and a comfortable speed. With no [curve]
 * near, the road just ahead ([shape]) in grey, with how far the next curve is and [word] for what the road does.
 */
@Composable
private fun NextFace(curve: Curves.Curve?, shape: FloatArray, dist: Double, word: String, imperial: Boolean) {
    val c = LocalVw.current; val anim = AppLook.anim
    val tint = curve?.let { Inks[it.level] } ?: Calm
    val color = animateColorAsState(tint, if (anim) tween(260) else snap(), label = "tint"); val ink = tint.read()
    val fill = animateFloatAsState(if (curve == null) 0f else (1f - dist.toFloat() / 500f).coerceIn(0.04f, 1f), if (anim) tween(400, easing = LinearEasing) else snap(), label = "near")
    val fit = remember(shape) { Curves.fit(shape, ARROW) }
    Box(Modifier.size(104.dp)) {
        Canvas(Modifier.size(104.dp)) {
            dialArc(c.tile, -135f, 135f, 43f, 9f)
            if (fill.value > 0.02f) {
                val to = -135f + 270f * fill.value
                dialArc(lerp(Color.Black, color.value, 0.5f), -135f, to, 43f, 9f); dialArc(color.value, -135f, to, 43f, 6.4f)
            }
        }
        Box(Modifier.size(104.dp).drawWithCache {
            // (as large as goes in without touching the ring, the arrow's head and its edge counted)
            val u = size.width / 104f; val lw = ARROW; val s = shape; val n = s.size / 2
            fun px(i: Int) = (fit.x + s[i * 2] * fit.k) * u
            fun py(i: Int) = (fit.y - s[i * 2 + 1] * fit.k) * u
            val line = Path().apply { moveTo(px(0), py(0)); for (i in 1 until n) lineTo(px(i), py(i)) }
            // the way it leaves, from its last few points
            var j = n - 2; while (j > 0 && hypot(px(n - 1) - px(j), py(n - 1) - py(j)) < 5 * u) j--
            val len = hypot(px(n - 1) - px(j), py(n - 1) - py(j)).coerceAtLeast(0.01f); val hx = (px(n - 1) - px(j)) / len; val hy = (py(n - 1) - py(j)) / len
            val a = lw * 1.32f * u; val ex = px(n - 1); val ey = py(n - 1)
            val head = Path().apply { moveTo(ex + hx * a, ey + hy * a); lineTo(ex - hy * a, ey + hx * a); lineTo(ex + hy * a, ey - hx * a); close() }
            fun st(w: Float) = Stroke(w * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val wide = st(lw + 2f); val thin = st(lw); val headWide = st(lw * 0.5f + 2f); val headThin = st(lw * 0.5f)
            onDrawBehind {
                val col = color.value; val dark = lerp(Color.Black, col, 0.5f)
                drawPath(line, dark, style = wide); drawPath(head, dark, style = headWide)
                drawPath(line, col, style = thin); drawPath(head, col); drawPath(head, col, style = headThin)
            }
        })
        // (nothing to count down to on the last stretch without a curve)
        if (dist < 1e8) DialText(if (dist <= 0.0) L.t("Now") else Geo.fmtDist(dist, imperial), 14.5f, if (curve == null) lerp(c.text, c.sub, 0.45f) else c.text, Modifier.centreAt(66f))
        if (curve != null) FootPill(speedOf(curve.mps, imperial), ink, 15f, 46f, 23f, Modifier.centreAt(87f))
        else FootPill(word, c.sub, 14.5f, 58f, 22f, Modifier.centreAt(87f))
    }
}
private const val ARROW = 6.4f

/** The next 500 m of road: you at the bottom of it, each curve in its colour. */
@Composable
private fun RoadFace(next: Curves.Curve?, dist: Double, course: Curves.Course, at: Float, imperial: Boolean) {
    val c = LocalVw.current
    val glide by animateFloatAsState(at, if (AppLook.anim) tween(450, easing = LinearEasing) else snap(), label = "along")
    // (redrawn every two metres and no more often)
    val here by remember { derivedStateOf { Math.round(glide / 2f) * 2f } }
    val road = remember { Path() }; val part = remember { Path() }; val xs = remember { FloatArray(POINTS) }; val ys = remember { FloatArray(POINTS) }
    val arrow = remember { Path() }
    val edge = lerp(c.surface.copy(alpha = 1f), Color.Black, 0.6f); val bed = lerp(c.tile, c.text, 0.16f).copy(alpha = 1f)
    Box(Modifier.size(104.dp)) {
        Canvas(Modifier.size(104.dp)) {
            if (course.x.size < 3) return@Canvas
            val u = size.width / 104f; val from = here / Curves.STEP.toFloat(); val last = course.x.size - 1
            fun of(a: FloatArray, f: Float): Float { val i = f.toInt().coerceIn(0, last); val j = min(i + 1, last); return a[i] + (a[j] - a[i]) * (f - i).coerceIn(0f, 1f) }
            // turned so that the road leaves straight up from you
            val ox = of(course.x, from); val oy = of(course.y, from); val hx = of(course.x, from + 2.5f) - ox; val hy = of(course.y, from + 2.5f) - oy; val hl = hypot(hx, hy)
            if (hl < 0.5f) return@Canvas
            val co = hy / hl; val si = hx / hl
            var n = 0; var x0 = 0f; var x1 = 0f; var y0 = 0f; var y1 = 0f
            while (n < POINTS && (n == 0 || from + n <= last)) {
                val e = of(course.x, from + n) - ox; val o = of(course.y, from + n) - oy; val x = e * co - o * si; val y = e * si + o * co
                xs[n] = x; ys[n] = y; x0 = min(x0, x); x1 = max(x1, x); y0 = min(y0, y); y1 = max(y1, y); n++
            }
            if (n < 2) return@Canvas
            var k = min(56f / max(x1 - x0, 1f), 58f / max(y1 - y0, 1f)).coerceAtMost(0.16f) * u
            // (and inside the display's round edge, its line's width counted)
            var far = 0f; for (i in 0 until n) far = max(far, hypot((xs[i] - (x0 + x1) / 2) * k, (ys[i] - (y0 + y1) / 2) * k + 10f * u))
            if (far > 43f * u) k *= 43f * u / far
            val cx = 52f * u - (x0 + x1) / 2 * k; val cy = 42f * u + (y0 + y1) / 2 * k
            fun px(i: Int) = cx + xs[i] * k
            fun py(i: Int) = cy - ys[i] * k
            road.rewind(); road.moveTo(px(0), py(0)); for (i in 1 until n) road.lineTo(px(i), py(i))
            drawPath(road, edge, style = Stroke(12.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(road, bed, style = Stroke(10.4f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(road, Inks[0], style = Stroke(6f * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
            for (cv in course.curves) {
                if (cv.end < here) continue
                if (cv.start > here + (n - 1) * Curves.STEP) break
                if (cv.level == 0) continue
                val a = ((cv.start - here) / Curves.STEP).toInt().coerceIn(0, n - 1); val b = Math.ceil((cv.end - here) / Curves.STEP).toInt().coerceIn(0, n - 1)
                if (b <= a) continue
                part.rewind(); part.moveTo(px(a), py(a)); for (i in a + 1..b) part.lineTo(px(i), py(i))
                drawPath(part, Inks[cv.level], style = Stroke(6f * u, cap = if (a == 0 || b == n - 1) StrokeCap.Round else StrokeCap.Butt, join = StrokeJoin.Round))
            }
            // you
            val ax = px(0); val ay = py(0)
            arrow.rewind(); arrow.moveTo(ax, ay - 11f * u); arrow.lineTo(ax + 8.5f * u, ay + 9f * u); arrow.quadraticTo(ax, ay + 5f * u, ax - 8.5f * u, ay + 9f * u); arrow.close()
            drawPath(arrow, Color.Black, style = Stroke(4f * u, join = StrokeJoin.Round)); drawPath(arrow, Color.White); drawPath(arrow, Color.White, style = Stroke(1.2f * u, join = StrokeJoin.Round))
        }
        FootPill(if (dist > 1e8) "–" else if (dist <= 0.0) L.t("Now") else Geo.fmtDist(dist, imperial), if (next != null) Inks[next.level].read() else c.sub, 14.5f, 52f, 23f, Modifier.centreAt(87f))
    }
}
private const val POINTS = 51
