package com.headunit.launcher.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Geo
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.RoadSigns
import com.headunit.launcher.SignArt
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * The turn arrows with some depth to them: the way gets brighter towards the head. Also the ring that says how
 * close the turn is, and the road-number signs. All drawn, in the app's colours.
 */

/** An arrow by its middle line: where it goes, its tip and which way that points (degrees from straight up). */
private class Way(val pts: List<Offset>, val tip: Offset, val deg: Float)

private fun bend(a: Offset, b: Offset, c: Offset, n: Int = 8): List<Offset> = (0..n).map { k ->
    val t = k / n.toFloat(); val u = 1 - t
    Offset(u * u * a.x + 2 * u * t * b.x + t * t * c.x, u * u * a.y + 2 * u * t * b.y + t * t * c.y)
}
private fun polar(deg: Float, r: Float): Offset { val t = deg * PI / 180.0; return Offset(50f + r * sin(t).toFloat(), 50f - r * cos(t).toFloat()) }

/** A turn of [angle] degrees (0 ahead, 90 right), in a square of 24. */
private fun turnWay(angle: Float): Way {
    val a = abs(angle); val left = angle < 0f
    fun o(x: Float, y: Float) = Offset(if (left) 24f - x else x, y)
    if (a < 8f) return Way(listOf(Offset(12f, 20.5f), Offset(12f, 10.5f)), Offset(12f, 2.5f), 0f)
    if (a >= 165f) {
        val round = (1..13).map { k -> val t = PI * k / 14; o((12 - 5.2 * cos(t)).toFloat(), (9.2 - 5.2 * sin(t)).toFloat()) }
        return Way(listOf(o(6.8f, 20.5f), o(6.8f, 9.2f)) + round + listOf(o(17.2f, 9.2f), o(17.2f, 12f)), o(17.2f, 20f), 180f)
    }
    if (a in 75f..105f) return Way(listOf(o(6.5f, 20.5f), o(6.5f, 13.5f)) + bend(o(6.5f, 13.5f), o(6.5f, 9f), o(11f, 9f)) + o(13.5f, 9f), o(21.5f, 9f), if (left) -90f else 90f)
    val rad = a * PI / 180.0; val dx = sin(rad).toFloat(); val dy = -cos(rad).toFloat()
    val sharp = a > 105f
    val bx = if (sharp) 5.4f else 12f - 5f * dx; val by = if (sharp) 4.8f else 14.6f; val len = if (sharp) 19.5f else 14f; val k = 1.9f
    val tx = bx + dx * len; val ty = by + dy * len
    return Way(listOf(o(bx, 20.5f), o(bx, by + k)) + bend(o(bx, by + k), o(bx, by), o(bx + dx * k, by + dy * k)) + o(tx - dx * 7.5f, ty - dy * 7.5f), o(tx, ty), angle)
}

/** Round a roundabout to the exit at [out] degrees, in a square of 100, driving on the right. */
private fun roundWay(out: Float): Way {
    val r = 25f
    if (abs(out) > 165f) {
        val a = polar(146f, r); val b = polar(214f, r)
        return Way(listOf(Offset(a.x, 96f)) + (0..40).map { polar(146f - 292f * it / 40, r) } + Offset(b.x, 82f), Offset(b.x, 98f), 180f)
    }
    val from = 167f; val to = out + 13f
    return Way(listOf(Offset(50f, 96f)) + bend(Offset(50f, 80f), polar(180f, r), polar(from, r), 6) + (0..40).map { polar(from + (to - from) * it / 40, r) } +
        bend(polar(to, r), polar(out, r), polar(out, r + 5), 6) + polar(out, r + 9), polar(out, 51f), out)
}

private fun DrawScope.way(w: Way, wide: Float, head: Float, half: Float, color: Color, cut: Color? = null) {
    val a = w.deg * PI / 180.0; val ux = sin(a).toFloat(); val uy = -cos(a).toFloat()
    val bx = w.tip.x - ux * head; val by = w.tip.y - uy * head
    val line = Path().apply { w.pts.forEachIndexed { i, p -> if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) } }
    val top = Path().apply { moveTo(w.tip.x, w.tip.y); lineTo(bx - uy * half, by + ux * half); lineTo(bx + uy * half, by - ux * half); close() }
    val soft = wide * 0.35f
    if (cut != null) {
        drawPath(line, cut, style = Stroke(wide * 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(top, cut); drawPath(top, cut, style = Stroke(wide * 0.9f, join = StrokeJoin.Round))
    }
    val base = Offset(bx, by)
    // (dark ones, on a coloured ground, are in one piece: shades in them would only look worn)
    val flat = color.luminance() < 0.12f
    drawPath(line, Brush.linearGradient(listOf(if (flat) color else lerp(color, Color.Black, 0.34f), if (flat) color else lerp(color, Color.Black, 0.10f)), w.pts.first(), base), style = Stroke(wide, cap = StrokeCap.Round, join = StrokeJoin.Round))
    val shine = if (flat) Brush.linearGradient(listOf(color, color), w.tip, base) else Brush.linearGradient(listOf(lerp(color, Color.White, 0.14f), color), w.tip, base)
    drawPath(top, shine); drawPath(top, shine, style = Stroke(soft, join = StrokeJoin.Round))
}

/** A plain turn, filling the drawing's square. */
internal fun DrawScope.depthTurn(angle: Float, color: Color) {
    val w = turnWay(angle); val s = size.minDimension / 24f
    scale(s, s, Offset.Zero) { way(w, 4.7f, 8f, if (abs(angle) in 105f..165f) 5.9f else 6.7f, color) }
}

internal fun DrawScope.depthFlag(color: Color) {
    val s = size.minDimension / 24f
    scale(s, s, Offset.Zero) {
        drawLine(Brush.linearGradient(listOf(if (color.luminance() < 0.12f) color else lerp(color, Color.Black, 0.34f), color), Offset(6f, 21f), Offset(6f, 8f)), Offset(6f, 21f), Offset(6f, 3.5f), 4.6f, StrokeCap.Round)
        val f = Path().apply { moveTo(7f, 4f); lineTo(19.5f, 4f); lineTo(16f, 8.5f); lineTo(19.5f, 13f); lineTo(7f, 13f); close() }
        val shine = Brush.linearGradient(listOf(color, if (color.luminance() < 0.12f) color else lerp(color, Color.White, 0.14f)), Offset(6f, 13f), Offset(20f, 4f))
        drawPath(f, shine); drawPath(f, shine, style = Stroke(1.8f, join = StrokeJoin.Round))
    }
}

/** What a manoeuvre is drawn from. [exit]: the roundabout's exit, 0 when not known. */
internal class Turn(val maneuver: String, val exit: Int = 0, val rbIn: Double = -1.0, val rbOut: Double = -1.0, val rbExits: List<Double> = emptyList()) {
    val round: Boolean = maneuver.uppercase().startsWith("ROUNDABOUT")
    /** The other roads off the roundabout, or null when the route data doesn't know them. */
    val arms: List<Double>? = if (round) roundaboutArms(rbIn, rbOut, rbExits) else null
}

/** The manoeuvre as a picture [size] wide. [ground]: what it stands on, to cut the way out of a roundabout's ring; [number]: the exit in its middle. */
@Composable
internal fun TurnArt(engine: NavEngine, t: Turn, size: Dp, color: Color, ground: Color, faint: Color, modifier: Modifier = Modifier, number: Boolean = true) {
    val u = t.maneuver.uppercase()
    if (!t.round) {
        val angle = if (u.contains("U_TURN") || u.contains("UTURN")) (if (u.contains("RIGHT") || engine.roundaboutClockwise && !u.contains("LEFT")) 180f else -180f) else Geo.maneuverAngle(t.maneuver)
        Canvas(modifier.size(size)) { if (u.startsWith("ARRIVE")) depthFlag(color) else depthTurn(angle, color) }
        return
    }
    val cw = engine.roundaboutClockwise
    val real = roundaboutTurn(t.rbIn, t.rbOut)
    val out = (if (real.isNaN()) Geo.maneuverAngle(t.maneuver) else real) * (if (cw) -1f else 1f)
    val way = remember(out) { roundWay(out) }
    val dots = remember(t, cw) { t.arms?.map { it.toFloat() * (if (cw) -1f else 1f) }.orEmpty() }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = this.size.minDimension / 104f
            withTransform({ if (cw) scale(-1f, 1f); scale(s, s, Offset.Zero); translate(2f, 3f) }) {
                val mid = Offset(50f, 50f); val mine = ((180f - out) % 360f + 360f) % 360f
                // (every exit driven past is a dot in the way's colour, the ones after yours are grey)
                for (a in dots) { val past = ((180f - a) % 360f + 360f) % 360f < (if (mine == 0f) 360f else mine); drawCircle(if (past) color.copy(alpha = 0.6f) else faint, 5.4f, polar(a, 44.5f)) }
                drawCircle(lerp(faint, Color.Black, 0.24f), 25f, mid, style = Stroke(9.5f))
                drawCircle(lerp(faint, Color.White, 0.06f), 27.4f, mid, style = Stroke(4.75f))
                way(way, 12f, 14.5f, if (abs(out) > 165f) 9f else 11.5f, color, ground)
                if (!number || t.exit <= 0) {
                    drawCircle(Brush.verticalGradient(listOf(lerp(faint, Color.White, 0.08f), lerp(faint, Color.Black, 0.3f)), 35f, 65f), 15f, mid)
                } else drawCircle(ground, 18.4f, mid)
            }
        }
        if (number && t.exit > 0) Text("${t.exit}", color = if (color.luminance() < 0.12f) color else lerp(color, Color.White, 0.75f).copy(alpha = 1f), fontSize = with(LocalDensity.current) { (size * 0.27f).toSp() }, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false,
            style = androidx.compose.ui.text.TextStyle(fontFamily = AppFont, platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)))
    }
}

/** The round field behind the arrow with a ring that fills over the last 450 m, getting brighter towards its end. */
@Composable
internal fun TurnField(size: Dp, near: Float, accent: Color, tile: Color, deep: Color, modifier: Modifier = Modifier, body: @Composable () -> Unit) {
    val f by animateFloatAsState(near.coerceIn(0f, 1f), if (AppLook.anim) tween(700) else snap(), label = "near")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.minDimension * 0.082f; val r = this.size.minDimension / 2 - w / 2
            drawCircle(Brush.radialGradient(listOf(lerp(deep, tile, 0.25f), deep), Offset(center.x, this.size.height * 0.25f), this.size.minDimension * 0.85f), r)
            drawCircle(tile, r, style = Stroke(w))
            if (f > 0.004f) {
                val lo = lerp(accent, Color.Black, 0.32f); val hi = lerp(accent, Color.White, 0.18f)
                val lava = lavaRing(accent, this.size)
                if (lava != null) drawArc(lava, -90f, 360f * f, false, Offset(center.x - r, center.y - r), Size(r * 2, r * 2), style = Stroke(w, cap = StrokeCap.Round))
                else rotate(-90f) {
                    // (behind the start the dark end again, so the round start doesn't show the bright one)
                    drawArc(Brush.sweepGradient(0f to lo, f.coerceAtMost(0.955f) to hi, (f + 0.03f).coerceAtMost(0.965f) to hi, 0.97f to lo, 1f to lo), 0f, 360f * f.coerceAtMost(0.96f), false,
                        Offset(center.x - r, center.y - r), Size(r * 2, r * 2), style = Stroke(w, cap = StrokeCap.Round))
                }
            }
        }
        body()
    }
}

/** A road number's sign: a capsule in two shades with a fine line. [f]: its letter size, as the text beside it. */
@Composable
internal fun RefSign(engine: NavEngine, ref: String, f: TextUnit, modifier: Modifier = Modifier) {
    val uk = engine.ukRoadBadges
    val kind = RoadSigns.kind(ref, if (!uk) "" else if (ref.startsWith("M")) "motorway" else "road")
    SignCapsule(RoadSigns.spaced(ref, uk), SignArt.cols(kind, engine.prefs.s(PreferenceKeys.SIGN_COLS, "road") == "theme", LocalVw.current.accent.toArgb()), f, modifier)
}

@Composable
internal fun SignCapsule(text: String, col: SignArt.Cols, f: TextUnit, modifier: Modifier = Modifier) {
    val d = LocalDensity.current; val em = with(d) { f.toDp() }
    Box(modifier.height(em * 1.62f).widthIn(min = em * 1.62f).drawBehind {
        val r = size.height / 2; val e = f.toPx()
        drawRoundRect(Color(col.hi), cornerRadius = CornerRadius(r))
        clipRect(top = r) { drawRoundRect(Color(col.lo), cornerRadius = CornerRadius(r)) }
        val i = e * 0.15f
        drawRoundRect(Color(col.ink).copy(alpha = 0.9f), Offset(i, i), Size(size.width - 2 * i, size.height - 2 * i), CornerRadius(r - i), style = Stroke(e * 0.095f))
    }.padding(horizontal = em * 0.68f), contentAlignment = Alignment.Center) {
        Text(text, color = Color(col.ink), fontSize = f * 0.92f, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, style = androidx.compose.ui.text.TextStyle(fontFamily = AppFont, platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)))
    }
}

/** The road a turn leads onto: its number's sign, then its name (on two lines if [lines] says so), which is cut short when there's no room; the sign never is. */
@Composable
internal fun RoadLine(engine: NavEngine, line: RoadSigns.Line, f: TextUnit, color: Color, modifier: Modifier = Modifier, lines: Int = 1) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (line.ref.isNotEmpty()) RefSign(engine, line.ref, f * 0.86f)
        if (line.name.isNotEmpty()) Text(line.name, color = color, fontSize = f, lineHeight = f * 1.18f, fontWeight = FontWeight.Bold, fontFamily = AppFont, maxLines = lines, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
    }
}
