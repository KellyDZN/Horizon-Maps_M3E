package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween

/** The compass menu as it opens while driving, to pick its buttons in: tapped, one goes out (an outline with a plus) or comes back. Map, Demo and Options always stay. */
@Composable
internal fun KeysEditor(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current; val surface = c.surface.copy(alpha = 1f)
    val hidden = prefs.s(PreferenceKeys.RAIL_HIDDEN, "overview").split(",").filter { it.isNotBlank() && it != "none" }
    fun flip(id: String) = prefs.put(PreferenceKeys.RAIL_HIDDEN, (if (id in hidden) hidden - id else hidden + id).joinToString(",").ifEmpty { "none" })
    val out = 23.dp; val small = 9.dp
    Segment { Column(Modifier.fillMaxWidth().padding(top = 13.dp, bottom = 14.dp)) {
        Words(L.t("Compass menu"), 16.sp, c.text)
        Words(L.t("Tap a button to show or hide it"), 13.sp, c.sub, Modifier.padding(top = 1.dp, bottom = 11.dp))
        Box(Modifier.fillMaxWidth().background(surface, RoundedCornerShape(29.dp)).border(1.4.dp, lerp(surface, c.text, 0.12f), RoundedCornerShape(29.dp)).padding(5.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Pick(L.t("Map"), MenuGlyphs.layers, true, RoundedCornerShape(out, small, small, small), Modifier.weight(1f), flip = null)
                        Pick(L.t("Sound"), MenuGlyphs.sound, "sound" !in hidden, RoundedCornerShape(small), Modifier.weight(1f)) { flip("sound") }
                        Pick(L.t("Routes"), MenuGlyphs.routes, "routes" !in hidden, RoundedCornerShape(small), Modifier.weight(1f)) { flip("routes") }
                        Pick(L.t("View"), MenuGlyphs.eye, "clean" !in hidden, RoundedCornerShape(small), Modifier.weight(1f)) { flip("clean") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Pick(L.t("Overview"), MenuGlyphs.overview, "overview" !in hidden, RoundedCornerShape(small), Modifier.weight(1f)) { flip("overview") }
                        Pick(L.t("Demo"), MenuGlyphs.demo, true, RoundedCornerShape(small), Modifier.weight(1f), flip = null)
                        Pick(L.t("Options"), BoldGlyphs.gear, true, RoundedCornerShape(small), Modifier.weight(1f), flip = null)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val ground = c.tile.compositeOver(surface); val key = c.sub.copy(alpha = 0.17f).compositeOver(ground)
                        Row(Modifier.weight(1f).height(52.dp).background(ground, RoundedCornerShape(small, small, small, out)).padding(5.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                            for (g in listOf(MenuGlyphs.minus, MenuGlyphs.plus)) Box(Modifier.size(46.dp, 42.dp).background(key, RoundedCornerShape(21.dp)), Alignment.Center) { Icon(g, null, tint = c.text, modifier = Modifier.size(22.dp)) }
                        }
                        Pick(L.t("Report"), MenuGlyphs.report, "report" !in hidden, RoundedCornerShape(small), Modifier.weight(1f), 52.dp, Warn) { flip("report") }
                    }
                }
                Column(Modifier.width(56.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val on = "compass" !in hidden; val a by animateFloatAsState(if (on) 1f else 0.3f, if (AppLook.anim) tween(180) else snap(), label = "needle")
                    Box(Modifier.size(56.dp, 66.dp).said(on).pressClick { flip("compass") }, Alignment.Center) {
                        Box(Modifier.graphicsLayer { alpha = a }) { CompassNeedle(engine, c.text, 40.dp) }
                        Plus(!on, Modifier.align(Alignment.TopEnd))
                    }
                    Box(Modifier.size(52.dp).background(c.accent, CircleShape), Alignment.Center) { Icon(MenuGlyphs.close, null, tint = accentInk(c), modifier = Modifier.size(24.dp)) }
                }
            }
        }
    } }
}

private fun Modifier.said(on: Boolean) = semantics { stateDescription = L.t(if (on) "On" else "Off") }

/** One button of the menu: filled when it's in it, an outline with a plus when it isn't. [flip] null: it always stays. */
@Composable
private fun Pick(name: String, sign: ImageVector, on: Boolean, shape: RoundedCornerShape, modifier: Modifier, high: Dp = 70.dp, tint: Color? = null, flip: (() -> Unit)?) {
    val c = LocalVw.current; val surface = c.surface.copy(alpha = 1f); val anim = AppLook.anim
    val full = if (tint != null) tint.copy(alpha = 0.18f).compositeOver(surface) else c.tile.compositeOver(surface)
    val back by animateColorAsState(if (on) full else surface, tween(if (anim) 200 else 0), label = "back")
    val edge by animateColorAsState(if (on) full else lerp(surface, c.text, 0.2f), tween(if (anim) 200 else 0), label = "edge")
    val ink by animateColorAsState(if (on) tint ?: c.text else c.sub.copy(alpha = 0.55f), tween(if (anim) 200 else 0), label = "ink")
    Box((if (flip != null) modifier.said(on).pressClick(flip) else modifier).height(high)) {
        Box(Modifier.fillMaxSize().clip(shape).background(back).border(1.6.dp, edge, shape), Alignment.Center) {
            if (high < 60.dp) Row(verticalAlignment = Alignment.CenterVertically) { Icon(sign, null, tint = ink, modifier = Modifier.size(24.dp)); Words(name, 14.5.sp, ink, Modifier.padding(start = 8.dp)) }
            else Column(horizontalAlignment = Alignment.CenterHorizontally) { Icon(sign, null, tint = ink, modifier = Modifier.size(27.dp)); Words(name, 12.5.sp, ink, Modifier.padding(top = 4.dp, start = 2.dp, end = 2.dp)) }
        }
        Plus(!on, Modifier.align(Alignment.TopEnd))
    }
}

/** The little plus on a button that's out: it pops in and shrinks away. */
@Composable
private fun Plus(show: Boolean, modifier: Modifier) {
    val c = LocalVw.current
    val s by animateFloatAsState(if (show) 1f else 0f, if (AppLook.anim) spring(0.5f, 500f) else snap(), label = "plus")
    if (s > 0.02f) Box(modifier.offset(3.dp, (-4).dp).graphicsLayer { scaleX = s; scaleY = s }.size(21.dp).background(c.surface.copy(alpha = 1f), CircleShape).padding(2.dp).background(c.accent, CircleShape), Alignment.Center) {
        Icon(MenuGlyphs.plus, null, tint = accentInk(c), modifier = Modifier.size(11.dp))
    }
}
