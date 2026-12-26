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
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Geo
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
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

/** The warning for the Waze alert ahead: design "1" fills the whole pill as it comes closer, design "2" has a bar. */
@Composable
internal fun WazePill(engine: NavEngine, modifier: Modifier) {
    // (read here, so only the pill redraws as the distance counts down)
    val w = engine.waze.warning ?: return
    WazeFace(engine, w, engine.prefs.s(PreferenceKeys.WAZE_ALERTS, "off"), engine.prefs.i(PreferenceKeys.SPEED_SIZE, 100).coerceIn(50, 200) / 100f, modifier)
}

@Composable
internal fun WazeFace(engine: NavEngine, w: WazeLink.Warning, design: String, pct: Float, modifier: Modifier = Modifier) {
    val c = LocalVw.current
    val colour = wazeColour(w.kind)
    val icon = wazeIcon(w.kind)
    val dist = Geo.fmtDist(w.dist.toDouble(), engine.imperial)
    val style = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum")
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density * pct, 1f)) {
        if (design == "2") {
            Row(modifier.width(WAZE_PILL_DP.dp).height(56.dp).panel(8.dp, RoundedCornerShape(28.dp), c.surface).padding(horizontal = 7.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).background(colour, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(icon, null, Modifier.size(24.dp), tint = Color.White)
                }
                Column(Modifier.padding(start = 9.dp).width(68.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(dist, color = c.text, fontSize = 18.sp, maxLines = 1, softWrap = false, style = style)
                    Box(Modifier.width(62.dp).height(7.dp).clip(CircleShape).background(c.tile)) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(w.frac).background(colour, CircleShape))
                    }
                }
            }
        } else {
            // on a light theme the fill is paler, so the dark writing still reads on it
            val dark = c.surface.luminance() < 0.5f
            val ink = if (dark) Color.White else c.text
            Box(modifier.width(WAZE_PILL_DP.dp).height(48.dp).panel(8.dp, RoundedCornerShape(24.dp), c.surface).clip(RoundedCornerShape(24.dp))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(w.frac).background(if (dark) colour else colour.copy(alpha = 0.45f)))
                Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, null, Modifier.size(24.dp), tint = ink)
                    Text(dist, color = ink, fontSize = 20.sp, maxLines = 1, softWrap = false, style = style, modifier = Modifier.padding(start = 8.dp))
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
