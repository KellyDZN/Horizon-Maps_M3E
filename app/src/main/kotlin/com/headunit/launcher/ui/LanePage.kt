package com.headunit.launcher.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.LaneRules
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.laneFrom
import com.headunit.launcher.laneKinds
import com.headunit.launcher.laneLeast
import com.headunit.launcher.laneLevel
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween

/** Which junctions have their lanes shown when you go straight on, for each kind of road by itself. */
@Composable
internal fun LanePage(prefs: Prefs, engine: NavEngine) = CompositionLocalProvider(LocalFork provides true) {
    val on = prefs.b(PreferenceKeys.LANE_STRIP, true)
    SGroup(L.t("Lanes")) { SToggle(prefs, L.t("Lanes on the turn card"), PreferenceKeys.LANE_STRIP, true) }
    if (!on) return@CompositionLocalProvider
    var key by rememberSaveable { mutableStateOf("m") }
    val road = LaneRules.Road.entries.first { it.key == key }
    val level = prefs.laneLevel()
    val set = when (level) { "all" -> LaneRules.kinds(road).toSet(); "turns" -> emptySet(); "own" -> prefs.laneKinds(road); else -> LaneRules.usual(road) }
    val least = if (level == "own") prefs.laneLeast(road) else if (level == "all") 2 else LaneRules.USUAL_LANES
    // (anything changed by hand starts from what's shown now, on every road)
    fun own() { if (level == "own") return
        for (r in LaneRules.Road.entries) { prefs.put(PreferenceKeys.LANE_KINDS + r.key, (when (level) { "all" -> LaneRules.kinds(r); "turns" -> listOf("none"); else -> LaneRules.usual(r).toList() }).joinToString(","))
            prefs.put(PreferenceKeys.LANE_LEAST + r.key, if (level == "all") 2 else LaneRules.USUAL_LANES) }
        prefs.put(PreferenceKeys.LANE_LEVEL, "own") }
    SGroup(L.t("Going straight on")) {
        Segment { Column(Modifier.padding(top = 12.dp)) { Joined(listOf("all" to L.t("Everything"), "main" to L.t("Important"), "turns" to L.t("Turns only"), "own" to L.t("Own")), level) { if (it == "own") own() else prefs.put(PreferenceKeys.LANE_LEVEL, it) } } }
        Segment { Column(Modifier.padding(top = 12.dp)) { Joined(listOf("m" to L.t("Motorway"), "b" to L.t("Main road"), "c" to L.t("Country road"), "t" to L.t("Town")), key) { key = it } } }
        Segment { Example(road, set, least) }
    }
    SGroup(null) {
        for (k in LaneRules.kinds(road)) {
            val (t, s) = words(k); val lit = k in set
            fun flip(v: Boolean) { own(); prefs.put(PreferenceKeys.LANE_KINDS + road.key, (if (v) set + k else set - k).filter { it != "none" }.ifEmpty { listOf("none") }.joinToString(",")) }
            SItem(t, s, onClick = { flip(!lit) }) { Switch(lit) { flip(it) } }
            if (k == LaneRules.BIG && lit) SChoice(L.t("From how many lanes"), listOf("2", "3", "4", "5").map { it to it }, "$least") { own(); prefs.put(PreferenceKeys.LANE_LEAST + road.key, it) }
        }
        SSlider(L.t("Show lanes from"), prefs.laneFrom(road).toFloat(), 300f..road.farthest.toFloat(), " m", steps = (road.farthest - 300) / 100 - 1, reset = road.from.toFloat()) { prefs.put(PreferenceKeys.LANE_FROM + road.key, Math.round(it / 100f) * 100) }
    }
}

private fun words(k: String): Pair<String, String> = when (k) {
    LaneRules.CROSS -> L.t("Motorway interchanges") to L.t("Motorway meets motorway, like A6 and A81")
    LaneRules.FORK -> L.t("Motorway forks") to L.t("The motorway splits, like A39 and A7")
    LaneRules.BIG_EXIT -> L.t("Big exits") to L.t("Several lanes leave, to main roads")
    LaneRules.EXIT -> L.t("Ordinary exits") to L.t("The ones you only drive past")
    LaneRules.REST -> L.t("Rest areas") to L.t("Lanes to parking and services")
    LaneRules.SLIP -> L.t("Slip roads to a motorway") to L.t("Where lanes lead onto one")
    LaneRules.BIG -> L.t("Big junctions") to L.t("Smaller ones are left out")
    else -> L.t("Just before your turn") to L.t("So you're in the right lane early")
}

/** What it comes to on the road: junctions one after another, those left out in grey. */
@Composable
private fun Example(road: LaneRules.Road, set: Set<String>, least: Int) {
    val c = LocalVw.current
    val list = when (road) {
        LaneRules.Road.MOTORWAY -> listOf("Kreuz Weinsberg · A 81" to LaneRules.CROSS, "Kirchberg an der Jagst" to LaneRules.EXIT, "Kreuz Feuchtwangen · A 7" to LaneRules.CROSS)
        else -> listOf("4" to LaneRules.BIG, "2" to "few")
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp).background(c.bg.copy(alpha = 1f), RoundedCornerShape(26.dp)).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Words(L.t("Example"), 12.8.sp, c.sub)
        for ((name, k) in list) {
            val lit = when (k) { LaneRules.BIG -> LaneRules.BIG in set && least <= 4; "few" -> LaneRules.BIG in set && least <= 2; else -> k in set }
            val dot by animateColorAsState(if (lit) c.accent else c.sub.copy(alpha = 0.4f), tween(220), label = "dot"); val ink by animateColorAsState(if (lit) c.text else c.sub, tween(220), label = "ink")
            Row(Modifier.fillMaxWidth().padding(top = 9.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(11.dp).background(dot, CircleShape))
                Words(if (road == LaneRules.Road.MOTORWAY) name else L.t("Big junctions").takeIf { k == LaneRules.BIG }?.let { "$it · 4" } ?: (L.t("Junctions") + " · 2"), 15.sp, ink, Modifier.weight(1f).padding(horizontal = 9.dp))
                Words(L.t(if (lit) "Lanes" else "Off"), 13.sp, ink)
            }
            AnimatedVisibility(lit, enter = if (AppLook.anim) expandVertically(spring(0.8f, 400f)) + fadeIn(tween(220)) else fadeIn(tween(0)), exit = if (AppLook.anim) shrinkVertically(tween(200)) + fadeOut(tween(140)) else fadeOut(tween(0))) { LanesSample(true) }
        }
    }
}
