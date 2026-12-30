package com.headunit.launcher.ui

import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DirectionsBike
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.LL
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys

/**
 * Walk mode on the phone (the walk on from a car park, and back to your car): the next turn at the top, the minutes and distance
 * left with End at the bottom, and a card when you get there. Drawn over the map screen; the home cards step aside meanwhile.
 * (Only these small parts read the walk as it changes, never the whole screen.)
 */
@Composable
internal fun BoxScope.WalkLayer(engine: NavEngine) {
    if (engine.walk != null) {
        WalkTurnCard(engine, Modifier.align(Alignment.TopCenter))
        WalkBar(engine, Modifier.align(Alignment.BottomCenter))
    } else {
        val d = engine.walkDone
        if (d != null) WalkDoneCard(engine, d, Modifier.align(Alignment.BottomCenter))
        // (no walk and no arrival card: nothing for the Re-centre button to sit above)
        else androidx.compose.runtime.SideEffect { if (engine.walkBarPx != 0) engine.walkBarPx = 0 }
    }
}

/** The seconds left on a walk or ride: at your own pace once you have gone a little, otherwise an easy 4.7 km/h (15 km/h on a bike). */
private fun walkSecsLeft(engine: NavEngine, w: NavEngine.Walk): Double {
    val n = engine.walkNow
    return n?.secs?.takeIf { it > 0.0 } ?: ((n?.left ?: w.len) / engine.modeSpeed(w.bike))
}

/** The clock time you'll get there, [secs] from now. */
private fun walkArrive(secs: Double): String = com.headunit.launcher.Clock.hm(System.currentTimeMillis() + (secs * 1000.0).toLong())

/**
 * The picture-in-picture window on a walk or ride: the next turn along the top and the minutes left and arrival along the bottom,
 * as on a drive (it only opened for drives, so a walk was lost once you went to another app).
 */
@Composable
internal fun BoxScope.WalkPip(engine: NavEngine) {
    val w = engine.walk ?: return
    val n = engine.walkNow
    if (n != null) Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(GmGreen).padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(walkArrow(n.turn), color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Column(Modifier.padding(start = 6.dp)) {
            Text(Geo.fmtDist(n.toTurn, engine.imperial), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            if (n.text.isNotBlank()) Text(n.text, color = Color.White, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
    val secs = walkSecsLeft(engine, w)
    Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color(0xE61F2328)).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(Geo.fmtDur(secs), color = Color(0xFF4CD384), fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.weight(1f))
        Text(walkArrive(secs), color = Color.White, fontSize = 12.sp, maxLines = 1)
    }
}

/** The arrow for a turn ("left", "slight right", "uturn", "arrive"...). */
private fun walkArrow(turn: String): String = when (turn) {
    "left", "sharp left" -> "↰"; "right", "sharp right" -> "↱"; "slight left" -> "↖"; "slight right" -> "↗"
    "uturn" -> "↶"; "arrive" -> "●"; else -> "↑"
}

@Composable
private fun WalkTurnCard(engine: NavEngine, modifier: Modifier) {
    val n = engine.walkNow ?: return
    val c = LocalVw.current
    // (as the turn card while driving: the arrow in a ring that fills up on the way to it)
    val near = androidx.compose.animation.core.animateFloatAsState((1f - n.toTurn.toFloat() / 150f).coerceIn(0f, 1f), springTurn(0.9f, 120f), label = "near")
    val ring = remember(c.accent) { lavaRing(c.accent) ?: androidx.compose.ui.graphics.SolidColor(c.accent) }
    Row(modifier.statusBarsPadding().padding(12.dp).widthIn(max = 520.dp).fillMaxWidth().popIn(0.9f, (-20).dp).panel(10.dp, RoundedCornerShape(36.dp), c.surface.copy(alpha = 1f))
        .padding(start = 11.dp, end = 18.dp, top = 11.dp, bottom = 11.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(Modifier.size(70.dp).drawBehind {
            val w = 6.dp.toPx(); val o = Offset(w / 2, w / 2); val s = Size(size.width - w, size.height - w)
            drawArc(c.tile, 0f, 360f, false, o, s, style = Stroke(w))
            if (near.value > 0.01f) drawArc(ring, -90f, 360f * near.value, false, o, s, style = Stroke(w, cap = StrokeCap.Round))
        }, contentAlignment = Alignment.Center) {
            AnimatedContent(n.turn, transitionSpec = { (scaleIn(springTurn(0.55f, 380f), 0.4f) + fadeIn(tweenTurn(140))) togetherWith (scaleOut(tweenTurn(130), 0.5f) + fadeOut(tweenTurn(110))) }, label = "walkTurn") { t -> WalkArrow(t, 40.dp, c.accent) }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy((-1).dp)) {
            Words(Geo.fmtDist(n.toTurn, engine.imperial), 27.sp, c.text)
            if (n.text.isNotBlank()) Text(n.text, color = c.text, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            // the turn after this one, when it comes soon after: "Then ↰ in 80 ft"
            if (n.thenTurn.isNotBlank()) Words(L.t("Then {0} in {1}", walkArrow(n.thenTurn), Geo.fmtDist(n.thenDist, engine.imperial)), 13.sp, c.sub, weight = FontWeight.Bold)
        }
    }
}

/** The turn drawn as the driving cards draw theirs. */
@Composable
private fun WalkArrow(turn: String, size: Dp, tint: Color) {
    val (name, angle) = when (turn) {
        "left" -> "TURN_LEFT" to -90f; "right" -> "TURN_RIGHT" to 90f; "sharp left" -> "SHARP_LEFT" to -135f; "sharp right" -> "SHARP_RIGHT" to 135f
        "slight left" -> "BEAR_LEFT" to -45f; "slight right" -> "BEAR_RIGHT" to 45f; "uturn" -> "MAKE_UTURN" to 180f; "arrive" -> "ARRIVE" to 0f; else -> "STRAIGHT" to 0f
    }
    ManeuverArrow(name, angle, Modifier.size(size), color = tint)
}

@Composable
private fun WalkBar(engine: NavEngine, modifier: Modifier) {
    val w = engine.walk ?: return
    val n = engine.walkNow
    val c = LocalVw.current
    val left = n?.left ?: w.len
    val secs = walkSecsLeft(engine, w)
    val mins = Math.round(secs / 60.0).toInt().coerceAtLeast(1)
    // (the card's height, so the Re-centre button sits above it; the outer 12 dp above it is its margin)
    val topMarginPx = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.roundToPx() }
    Column(modifier.onSizeChanged { engine.walkBarPx = (it.height - topMarginPx).coerceAtLeast(0) }.navigationBarsPadding().padding(12.dp).widthIn(max = 520.dp).fillMaxWidth().popIn().panel(10.dp, RoundedCornerShape(36.dp), c.surface.copy(alpha = 1f))
        .padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(Modifier.padding(start = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SignDisc(if (w.bike) Icons.Rounded.DirectionsBike else Icons.Rounded.DirectionsWalk, c.accent, 46.dp, solid = true)
            Words(L.t(if (w.bike) "Cycling to {0}" else "Walking to {0}", if (w.car) L.t("Your car") else w.name), 17.sp, c.text, Modifier.weight(1f))
            MorphBox(Bad, 23.dp, Modifier.size(46.dp), { engine.endWalk() }) { p -> Icon(Icons.Rounded.Close, L.t("End"), tint = Color.White, modifier = Modifier.size(25.dp).turning(p, 90f)) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            WalkFact(BoldGlyphs.clock, L.t("{0} min", mins), Good, 23.dp, 9.dp, Modifier.weight(1f))
            WalkFact(BoldGlyphs.flag, walkArrive(secs), c.accent, 9.dp, 9.dp, Modifier.weight(1f), plain = true)
            WalkFact(BoldGlyphs.route, Geo.fmtDist(left, engine.imperial), c.accent, 9.dp, 23.dp, Modifier.weight(1f), plain = true)
        }
    }
}

@Composable
private fun WalkFact(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, tint: Color, start: Dp, end: Dp, modifier: Modifier, plain: Boolean = false) {
    val c = LocalVw.current
    Row(modifier.height(46.dp).clip(RoundedCornerShape(start, end, end, start)).background(if (plain) c.tile else tint.copy(alpha = 0.2f).compositeOver(c.surface.copy(alpha = 1f))),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally)) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp))
        RollText(value, if (plain) c.text else tint, 16.5.sp, fontWeight = FontWeight.ExtraBold)
    }
}

/** Where you parked, if it's known (the saved spot, for two days), for "Walk back" once you've got there. */
private fun carSpot(engine: NavEngine): LL? {
    val q = engine.prefs.s(PreferenceKeys.PARKED_SPOT, "").split(',')
    val la = q.getOrNull(0)?.toDoubleOrNull(); val lo = q.getOrNull(1)?.toDoubleOrNull(); val at = q.getOrNull(2)?.toLongOrNull()
    if (la != null && lo != null && at != null && System.currentTimeMillis() - at < 48 * 3600_000L) return LL(la, lo)
    return engine.walkOnPark
}

@Composable
private fun WalkDoneCard(engine: NavEngine, d: NavEngine.WalkDone, modifier: Modifier) {
    val c = LocalVw.current
    val back = if (d.car) null else carSpot(engine)
    val topMarginPx = with(androidx.compose.ui.platform.LocalDensity.current) { 12.dp.roundToPx() }
    val done = NoticeAct(L.t("Done"), Icons.Rounded.Check) { engine.walkDone = null }
    NoticeCard(BoldGlyphs.flag, Good, if (d.car) L.t("You've reached your car") else L.t("You've reached {0}", d.name), if (d.mins > 0) L.t(if (d.bike) "{0} min ride" else "{0} min walk", d.mins) else "",
        modifier.onSizeChanged { engine.walkBarPx = (it.height - topMarginPx).coerceAtLeast(0) }.navigationBarsPadding().padding(12.dp).widthIn(max = 460.dp), hot = true, go = done,
        other = if (back != null && !d.bike) NoticeAct(L.t("Walk back"), Icons.Rounded.DirectionsWalk) { engine.walkDone = null; engine.walkTo(back, L.t("Your car"), car = true) } else null)
}
