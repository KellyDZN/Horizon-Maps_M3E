package com.headunit.launcher.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import kotlinx.coroutines.delay

/*
 * The map buttons above the trip values while navigating on an upright screen (Settings, HUD): a "dock" of round buttons with
 * their names, or connected "tiles". Folded, both show just the compass and More. They follow Settings > Map buttons.
 */

/** One button of the opened panel. [compass]: draws the live compass instead of [icon]. */
private class MapKey(val label: String, val icon: ImageVector?, val tint: Color? = null, val active: Boolean = false,
                     val compass: Boolean = false, val act: () -> Unit)

@Composable
internal fun MapKeys(engine: NavEngine, tiles: Boolean, open: Boolean, setOpen: (Boolean) -> Unit, maxHeightPx: Float, away: Boolean,
                     optionsOpen: Boolean, cleanView: Int, onClean: () -> Unit, onOptions: () -> Unit, onReport: () -> Unit, modifier: Modifier) {
    val c = LocalVw.current
    val hidden = engine.prefs.s(PreferenceKeys.RAIL_HIDDEN, "overview").split(",")
    val maxH = with(LocalDensity.current) { maxHeightPx.toDp() }.coerceAtLeast(140.dp)
    // (folds again by itself after a while)
    var touched by remember { mutableStateOf(0) }
    LaunchedEffect(open, touched) { if (open) { delay(10_000L); setOpen(false) } }
    Box(modifier) {
        if (!open) {
            val compass = "compass" !in hidden
            if (tiles) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                if (compass) {
                    val left = RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp, topEnd = 8.dp, bottomEnd = 8.dp)
                    Box(Modifier.size(width = 66.dp, height = 56.dp).panel(6.dp, left, c.surface), contentAlignment = Alignment.Center) { Needle(engine) }
                }
                val right = if (compass) RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp, topEnd = 28.dp, bottomEnd = 28.dp) else RoundedCornerShape(28.dp)
                Box(Modifier.size(width = 50.dp, height = 56.dp).panel(6.dp, right, c.surface).clickable { setOpen(true) }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.MoreHoriz, L.t("More"), tint = c.text, modifier = Modifier.size(28.dp))
                }
            } else {
                val pill = RoundedCornerShape(36.dp)
                Row(Modifier.panel(6.dp, pill, c.surface).border(3.dp, c.tile, pill).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (compass) Box(Modifier.size(52.dp).clip(CircleShape).background(c.tile), contentAlignment = Alignment.Center) { Needle(engine) }
                    Box(Modifier.size(52.dp).clip(CircleShape).background(c.tile).clickable { setOpen(true) }, contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.MoreHoriz, L.t("More"), tint = c.text, modifier = Modifier.size(28.dp))
                    }
                }
            }
        } else {
        // the buttons of the opened panel, in the same order as the usual ones
        val keys = ArrayList<MapKey>()
        fun shut(act: () -> Unit): () -> Unit = { setOpen(false); act() }
        if ("compass" !in hidden) keys.add(MapKey(L.t("North up"), null, compass = true) { engine.toggleNorthUp() })
        keys.add(MapKey(L.t("Layers"), Icons.Rounded.Layers, active = optionsOpen, act = shut(onOptions)))
        if ("sound" !in hidden) keys.add(MapKey(L.t("Sound"), soundIcon(engine.soundMode), tint = if (engine.soundMode == 2) Bad else null) { engine.cycleSound() })
        if ("routes" !in hidden) keys.add(MapKey(L.t("Routes"), Icons.Rounded.AltRoute, act = shut { engine.findAlternatives() }))
        if ("clean" !in hidden) keys.add(MapKey(if (cleanView == 0) L.t("Full view") else L.t("Map only"),
            if (cleanView == 0) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, active = cleanView != 0, act = onClean))
        if ("overview" !in hidden) keys.add(MapKey(L.t("Overview"), Icons.Rounded.Route, act = shut { engine.overview() }))
        if (engine.simMode != 0) {
            keys.add(MapKey(L.t("Demo") + " ${engine.simMode}×", Icons.Rounded.PlayArrow, active = true) { engine.cycleSimSpeed() })
            keys.add(MapKey(L.t("Demo"), Icons.Rounded.SkipNext) { engine.skipTurn() })
            keys.add(MapKey(L.t("End demo"), Icons.Rounded.Stop) { engine.stopSim() })
        } else if (engine.prefs.b(PreferenceKeys.DEMO, false) && !(engine.driving && engine.prefs.b(PreferenceKeys.DRIVESIMPLE, true)))
            keys.add(MapKey(L.t("Demo"), Icons.Rounded.PlayArrow) { engine.cycleSim() })
        if (away) keys.add(MapKey(L.t("Re-centre"), Icons.Rounded.MyLocation, tint = c.accent) { engine.recenter(byUser = true) })
        if ("report" !in hidden) keys.add(MapKey(L.t("Report"), Icons.Rounded.Warning, tint = Warn, act = shut(onReport)))
        Box(Modifier.heightIn(max = maxH)) {
            if (tiles) TileKeys(engine, keys, { touched++ }) { setOpen(false) } else DockKeys(engine, keys, { touched++ }) { setOpen(false) }
        }
        }
    }
}

/** The live compass at a given size (it turns North up on and off when tapped). */
@Composable
private fun Needle(engine: NavEngine, scale: Float = 1f) {
    Box(Modifier.size((52 * scale).dp), contentAlignment = Alignment.Center) {
        CompositionLocalProvider(LocalInRail provides true) {
            Box(Modifier.requiredSize(52.dp).scale(scale)) { ImmCompass(engine) }
        }
    }
}

/** Round buttons with their names, two across (three when there are many), and Zoom and Close among them. */
@Composable
private fun DockKeys(engine: NavEngine, keys: List<MapKey>, onTap: () -> Unit, close: () -> Unit) {
    val c = LocalVw.current
    val all = keys + listOf(
        MapKey(L.t("Close"), Icons.Rounded.Close, active = true, act = close),
        MapKey(L.t("Further"), Icons.Rounded.Remove) { engine.zoom(-1.0) },
        MapKey(L.t("Closer"), Icons.Rounded.Add) { engine.zoom(1.0) },
    )
    val across = if (all.size > 6) 3 else 2
    val shape = RoundedCornerShape(36.dp)
    Column(Modifier.panel(8.dp, shape, c.surface).border(3.dp, c.tile, shape).verticalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for (row in all.chunked(across)) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            for (k in row) Column(Modifier.width(70.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(if (k.active) c.accent else c.tile).clickable { onTap(); k.act() },
                    contentAlignment = Alignment.Center) {
                    if (k.compass) Needle(engine) else Icon(k.icon!!, k.label, tint = if (k.active) c.onAccent else k.tint ?: c.text, modifier = Modifier.size(26.dp))
                }
                Text(k.label, color = c.sub, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Zoom as a tall tile on the left, the other buttons as connected tiles beside it, Close as a bar underneath. */
@Composable
private fun TileKeys(engine: NavEngine, keys: List<MapKey>, onTap: () -> Unit, close: () -> Unit) {
    val c = LocalVw.current
    val outer = 24.dp
    val inner = 8.dp
    val across = if (keys.size > 4) 2 else 1
    val rows = keys.chunked(across)
    Column(Modifier.panel(8.dp, RoundedCornerShape(30.dp), c.surface).width(IntrinsicSize.Max).verticalScroll(rememberScrollState()).padding(6.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.heightIn(min = 112.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Column(Modifier.width(52.dp).fillMaxHeight().clip(RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)).background(c.tile),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.weight(1f).fillMaxWidth().clickable { onTap(); engine.zoom(1.0) }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, L.t("Zoom in"), tint = c.text, modifier = Modifier.size(30.dp))
                }
                Box(Modifier.width(28.dp).height(1.dp).background(c.line))
                Box(Modifier.weight(1f).fillMaxWidth().clickable { onTap(); engine.zoom(-1.0) }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Remove, L.t("Zoom out"), tint = c.text, modifier = Modifier.size(30.dp))
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                rows.forEachIndexed { r, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        row.forEachIndexed { i, k ->
                            val shape = RoundedCornerShape(topStart = inner, bottomStart = inner, bottomEnd = inner,
                                topEnd = if (r == 0 && i == across - 1) outer else inner)
                            Column(Modifier.width(72.dp).heightIn(min = 66.dp).clip(shape).background(if (k.active) c.accent else c.tile)
                                .clickable { onTap(); k.act() }.padding(horizontal = 3.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                if (k.compass) Needle(engine, 0.75f)
                                else Box(Modifier.size(39.dp), contentAlignment = Alignment.Center) {
                                    Icon(k.icon!!, null, tint = if (k.active) c.onAccent else k.tint ?: c.text, modifier = Modifier.size(28.dp))
                                }
                                Text(k.label, color = if (k.active) c.onAccent else c.sub, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().height(46.dp).clip(RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)).background(c.accent)
            .clickable { close() }, horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Close, null, tint = c.onAccent, modifier = Modifier.size(22.dp))
            Text(L.t("Close"), color = c.onAccent, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 8.dp))
        }
    }
}
