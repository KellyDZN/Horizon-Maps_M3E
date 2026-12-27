package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.WarnArt
import com.headunit.launcher.WazeLink

/** As wide as the speedometer together with the limit sign on its corner. */
internal const val WAZE_PILL_DP = 134

/** Green while Waze is answering, red while it isn't: on the speedometer, like the trip display's dot. */
@Composable
internal fun WazeDot(engine: NavEngine, modifier: Modifier) {
    val c = LocalVw.current
    Box(modifier.padding(8.dp).size(13.dp).background(c.surface, CircleShape)
        .padding(2.5.dp).background(if (engine.waze.connected) Good else Bad, CircleShape))
}

/** A warning's sign (see [WarnArt]) with the index of who it comes from at its upper right, which may reach out of its [size]. [ground]: what it stands on. */
@Composable
internal fun WarnSign(engine: NavEngine, kind: Int, limit: Int, src: String, size: Dp, ground: Color, modifier: Modifier = Modifier, look: String? = null, index: String? = null, small: Float = 0.4f) {
    val p = engine.prefs
    val l = look ?: p.s(PreferenceKeys.CAM_LOOK, "1"); val x = index ?: p.s(PreferenceKeys.INDEX_LOOK, "pill")
    val shown = if (index != null || p.b(PreferenceKeys.SHOW_SOURCE, true)) src else ""
    val edge = ground.copy(alpha = 1f).toArgb()
    androidx.compose.foundation.Canvas(modifier.size(size)) {
        val c = drawContext.canvas.nativeCanvas; val d = this.size.width
        WarnArt.sign(c, d / 2, d / 2, d, kind, l, limit, edge)
        val s = d * small
        WarnArt.index(c, shown, d * 0.68f, d * 0.36f - WarnArt.indexHeight(s, x), s, x, edge)
    }
}

/** Only the index, for a sign that has its own drawing: put over it, at its size. */
@Composable
internal fun SourceIndex(engine: NavEngine, src: String, size: Dp, ground: Color, modifier: Modifier = Modifier, small: Float = 0.4f) {
    if (src.isEmpty() || !engine.prefs.b(PreferenceKeys.SHOW_SOURCE, true)) return
    val x = engine.prefs.s(PreferenceKeys.INDEX_LOOK, "pill"); val edge = ground.copy(alpha = 1f).toArgb()
    androidx.compose.foundation.Canvas(modifier.size(size)) { val d = this.size.width; val s = d * small; WarnArt.index(drawContext.canvas.nativeCanvas, src, d * 0.68f, d * 0.36f - WarnArt.indexHeight(s, x), s, x, edge) }
}

/** The room a sign [size] wide needs to its right for its index. */
internal fun indexRoom(engine: NavEngine, src: String, size: Dp, small: Float = 0.4f): Dp =
    if (src.isEmpty() || !engine.prefs.b(PreferenceKeys.SHOW_SOURCE, true)) 0.dp
    else size * (WarnArt.indexWidth(src.length, small, engine.prefs.s(PreferenceKeys.INDEX_LOOK, "pill")) - 0.32f).coerceAtLeast(0f)

/**
 * The warning for the alert ahead: design "1" fills the whole pill as it comes closer, design "2" has a bar. It gets wider with more
 * sources: to the right, or [left]wards where the speedometer is on the right.
 */
@Composable
internal fun WazePill(engine: NavEngine, modifier: Modifier, left: Boolean = false) {
    // (read here, so only the pill redraws as the distance counts down)
    val w = engine.waze.warning ?: return
    val pct = engine.prefs.i(PreferenceKeys.SPEED_SIZE, 100).coerceIn(50, 200) / 100f
    WazeFace(engine, w, engine.prefs.s(PreferenceKeys.WAZE_ALERTS, "off"), pct, modifier.layout { m, c ->
        val p = m.measure(c.copy(minWidth = 0)); val more = p.width - (WAZE_PILL_DP * pct).dp.roundToPx()
        layout(p.width, p.height) { p.place(if (left) -more else 0, 0) }
    })
}

@Composable
internal fun WazeFace(engine: NavEngine, w: WazeLink.Warning, design: String, pct: Float, modifier: Modifier = Modifier) {
    val c = LocalVw.current
    val colour = Color(WarnArt.colour(w.kind))
    val dist = Geo.fmtDist(w.dist.toDouble(), engine.imperial)
    val style = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum")
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density * pct, 1f)) {
        if (design == "2") {
            val more = indexRoom(engine, w.src, 44.dp, 0.34f)
            Row(modifier.width(WAZE_PILL_DP.dp + more).height(58.dp).panel(8.dp, RoundedCornerShape(29.dp), c.surface).padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                WarnSign(engine, w.kind, w.limit, w.src, 44.dp, c.surface, small = 0.34f)
                Column(Modifier.padding(start = 9.dp + more).width(66.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(dist, color = c.text, fontSize = 18.sp, maxLines = 1, softWrap = false, style = style)
                    Box(Modifier.width(60.dp).height(7.dp).clip(CircleShape).background(c.tile)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(w.frac).background(colour, CircleShape))
                    }
                }
            }
        } else {
            val more = indexRoom(engine, w.src, 38.dp, 0.34f)
            Box(modifier.width(WAZE_PILL_DP.dp + more).height(50.dp).panel(8.dp, RoundedCornerShape(25.dp), c.surface).clip(RoundedCornerShape(25.dp))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(w.frac).background(colour.copy(alpha = 0.42f)))
                Row(Modifier.align(Alignment.CenterStart).padding(start = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                    WarnSign(engine, w.kind, w.limit, w.src, 38.dp, c.surface, small = 0.34f)
                    Text(dist, color = c.text, fontSize = 20.sp, maxLines = 1, softWrap = false, style = style, modifier = Modifier.padding(start = 9.dp + more))
                }
            }
        }
    }
}

internal fun wazeColour(kind: Int): Color = when (kind) {
    WazeLink.CAMERA -> Bad
    WazeLink.WORKS -> Color(0xFFE8771A)
    WazeLink.HAZARD -> Color(0xFFC79500)
    else -> Color(0xFF8E5BD8)
}

internal fun wazeIcon(kind: Int) = when (kind) {
    WazeLink.CAMERA -> Icons.Rounded.PhotoCamera
    WazeLink.WORKS -> Icons.Rounded.Construction
    WazeLink.HAZARD -> Icons.Rounded.Warning
    else -> Icons.Rounded.Traffic
}
