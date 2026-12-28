package com.headunit.launcher.ui

import com.headunit.launcher.NavEngine
import com.headunit.launcher.L
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import com.headunit.launcher.ui.springMenu as spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Material 3 Expressive pieces for the upright screen's trip sheet, built from stable Compose parts: tonal containers, a connected
 * button group and corners that change shape with a spring when pressed.
 */

/** The corners of the sheet itself. */
internal val ExpressiveSheetShape = RoundedCornerShape(topStart = 36.dp, topEnd = 36.dp)

/** One figure in its own tonal container: the number big, the word small under it. [tone] tints the container (time left). */
@Composable
internal fun ExpressiveStat(value: String, label: String, modifier: Modifier = Modifier, shape: RoundedCornerShape,
                            color: Color = LocalVw.current.text, tone: Color? = null, short: Boolean = false) {
    val c = LocalVw.current
    val fill = if (tone != null) tone.copy(alpha = 0.18f).compositeOver(c.surface) else c.tile
    Column(modifier.clip(shape).background(fill).padding(horizontal = 10.dp, vertical = if (short) 4.dp else 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        // (a long one, "1 h 25 min" or "12:45 PM", a little smaller so it fits)
        val size = if (value.length > 7) 19.sp else if (short) 22.sp else 27.sp
        Text(value, color = color, fontSize = size, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false,
            overflow = TextOverflow.Ellipsis, lineHeight = 31.sp, style = tabular())
        Text(label, color = if (tone != null) c.text else c.sub, fontSize = legible(12f), fontWeight = FontWeight.Medium, maxLines = 1,
            softWrap = false, overflow = TextOverflow.Ellipsis, lineHeight = 15.sp)
    }
}

/** Figures of one width each, so the time doesn't wobble as it counts down. */
@Composable
private fun tabular() = androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "tnum")

/**
 * A button of a connected group: icon over a word. [start] and [end] are its resting corners on each side (large on the group's
 * outer edge, small where it meets a neighbour). Pressed, all corners spring to [PRESSED].
 */
@Composable
internal fun ExpressiveAction(icon: ImageVector, label: String, modifier: Modifier = Modifier, start: Dp, end: Dp,
                              fill: Color, content: Color, iconTint: Color = content, short: Boolean = false, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val bouncy = spring<Dp>(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow)
    val l by animateDpAsState(if (pressed) PRESSED else start, bouncy, label = "cornerStart")
    val r by animateDpAsState(if (pressed) PRESSED else end, bouncy, label = "cornerEnd")
    val bg by animateColorAsState(fill, label = "actionFill")
    // (a bouncing spring can overshoot below zero, which a corner can't be)
    val a = l.coerceAtLeast(0.dp); val b = r.coerceAtLeast(0.dp)
    val haptic = LocalHapticFeedback.current
    Column(modifier.height(if (short) 54.dp else 74.dp)
        .clip(RoundedCornerShape(topStart = a, bottomStart = a, topEnd = b, bottomEnd = b))
        .background(bg)
        .clickable(interactionSource = src, indication = androidx.compose.material3.ripple(), role = Role.Button) {
            try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}
            onClick()
        },
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Icon(icon, null, tint = iconTint, modifier = Modifier.size(if (short) 22.dp else 28.dp))
        Text(label, color = content, fontSize = Look.T_MIN, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = if (short) 1.dp else 4.dp, start = 4.dp, end = 4.dp))
    }
}

private val PRESSED = 14.dp

/**
 * The upright screen's trip figures and buttons, used by both app themes: time left, arrival and distance in tonal containers,
 * then Fuel, Add stop and Sound as a connected button group with End beside it.
 */
@Composable
internal fun ExpressiveTrip(engine: NavEngine, time: String, timeLabel: String, timeColor: Color, arrive: String, dist: String,
                            short: Boolean, onTap: () -> Unit, close: () -> Unit) {
    val c = LocalVw.current
    val big = 28.dp
    val small = 8.dp
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, top = if (short) 2.dp else 8.dp, bottom = if (short) 4.dp else 8.dp).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        val cell = Modifier.weight(1f).fillMaxHeight()
        ExpressiveStat(time, timeLabel, cell, RoundedCornerShape(topStart = big, bottomStart = big, topEnd = small, bottomEnd = small),
            color = timeColor, tone = timeColor, short = short)
        ExpressiveStat(arrive, L.t("arrival"), cell, RoundedCornerShape(small), short = short)
        ExpressiveStat(dist, L.t("to go"), cell, RoundedCornerShape(topStart = small, bottomStart = small, topEnd = big, bottomEnd = big), short = short)
    }
    Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = if (short) 8.dp else 12.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        val cell = Modifier.weight(1f)
        if (!engine.hideFuel) ExpressiveAction(Icons.Rounded.LocalGasStation, L.t("Fuel"), cell, big, small, c.tile, c.text, iconTint = Warn, short = short) {
            onTap(); engine.nearbySort = "detour"; engine.loadNearby("fuel", false); close() }
        ExpressiveAction(Icons.Rounded.AddLocationAlt, if (engine.via.isEmpty()) L.t("Add stop") else L.t("Stops"), cell,
            if (engine.hideFuel) big else small, small, c.tile, c.text, iconTint = c.accent, short = short) { engine.stopsEditor = true; close() }
        val sm = engine.soundMode
        // (anything but Sound on shows as a switched button: fully round and tinted)
        val tint = if (sm == 2) Bad else c.accent
        val corner = if (sm == 0) small else big
        ExpressiveAction(soundIcon(sm), listOf(L.t("Sound on"), L.t("Alerts only"), L.t("Muted"))[sm], cell, corner, corner,
            if (sm == 0) c.tile else tint.copy(alpha = 0.22f).compositeOver(c.surface), c.text, iconTint = tint, short = short) { onTap(); engine.cycleSound() }
        ExpressiveAction(Icons.Rounded.Close, L.t("End"), cell.padding(start = 5.dp), big, big, Bad, Color.White, short = short) { engine.endRoute() }
    }
}

/**
 * The slim trip bar: time left, arrival and distance as one connected group, with a round End beside it, all in one row. Fuel,
 * Add stop and Sound are in [TripActions], shown once the sheet is pulled up.
 */
@Composable
internal fun CompactTrip(engine: NavEngine, time: String, timeLabel: String, timeColor: Color, arrive: String, dist: String) {
    val big = 26.dp
    val small = 8.dp
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp).height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        CompactStat(time, timeLabel, Modifier.weight(1.1f).fillMaxHeight(), RoundedCornerShape(topStart = big, bottomStart = big, topEnd = small, bottomEnd = small),
            color = timeColor, tone = timeColor)
        CompactStat(arrive, L.t("arrival"), Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(small))
        CompactStat(dist, L.t("to go"), Modifier.weight(1f).fillMaxHeight(), RoundedCornerShape(topStart = small, bottomStart = small, topEnd = big, bottomEnd = big))
        val haptic = LocalHapticFeedback.current
        Box(Modifier.padding(start = 5.dp).size(54.dp).clip(CircleShape).background(Bad)
            .clickable(role = Role.Button) {
                try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) {}
                engine.endRoute()
            }, contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.Close, L.t("End"), tint = Color.White, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun CompactStat(value: String, label: String, modifier: Modifier, shape: RoundedCornerShape,
                        color: Color = LocalVw.current.text, tone: Color? = null) {
    val c = LocalVw.current
    val fill = if (tone != null) tone.copy(alpha = 0.18f).compositeOver(c.surface) else c.tile
    Column(modifier.heightIn(min = 54.dp).clip(shape).background(fill).padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        // (smaller the longer it is, so "1 h 25 min" still fits a narrow phone)
        val size = if (value.length > 9) 16.sp else if (value.length > 7) 18.sp else 22.sp
        Text(value, color = color, fontSize = size, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false,
            overflow = TextOverflow.Ellipsis, lineHeight = 26.sp, style = tabular())
        Text(label, color = if (tone != null) c.text else c.sub, fontSize = legible(12f), fontWeight = FontWeight.Medium, maxLines = 1,
            softWrap = false, overflow = TextOverflow.Ellipsis, lineHeight = 14.sp)
    }
}

/** Fuel, Add stop and Sound as a connected button group (the pulled-up slim bar). */
@Composable
internal fun TripActions(engine: NavEngine, onTap: () -> Unit, close: () -> Unit) {
    val c = LocalVw.current
    val big = 28.dp
    val small = 8.dp
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        val cell = Modifier.weight(1f)
        if (!engine.hideFuel) ExpressiveAction(Icons.Rounded.LocalGasStation, L.t("Fuel"), cell, big, small, c.tile, c.text, iconTint = Warn) {
            onTap(); engine.nearbySort = "detour"; engine.loadNearby("fuel", false); close() }
        ExpressiveAction(Icons.Rounded.AddLocationAlt, if (engine.via.isEmpty()) L.t("Add stop") else L.t("Stops"), cell,
            if (engine.hideFuel) big else small, small, c.tile, c.text, iconTint = c.accent) { engine.stopsEditor = true; close() }
        val sm = engine.soundMode
        val tint = if (sm == 2) Bad else c.accent
        ExpressiveAction(soundIcon(sm), listOf(L.t("Sound on"), L.t("Alerts only"), L.t("Muted"))[sm], cell, if (sm == 0) small else big, big,
            if (sm == 0) c.tile else tint.copy(alpha = 0.22f).compositeOver(c.surface), c.text, iconTint = tint) { onTap(); engine.cycleSound() }
    }
}
