package com.headunit.launcher.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.headunit.launcher.AppLook
import com.headunit.launcher.Clock
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar

/*
 * When to leave, or when to be there: two wheels to spin for the time, the day, and one quiet bar that says how the roads are around it.
 * The travel times are only asked for once the wheels have come to rest, in steps of 20 minutes, and kept.
 */

private const val SLOT = 20 * 60_000L

/** Free, busy or packed, by how much longer the drive takes than at the best time shown. */
private fun roadLevel(secs: Double, best: Double): Int { val more = secs - best; return if (more < maxOf(120.0, best * 0.08)) 0 else if (more < maxOf(420.0, best * 0.25)) 1 else 2 }

@Composable
internal fun BoxScope.DepartSheet(engine: NavEngine, gone: () -> Unit) {
    val scope = rememberCoroutineScope()
    val shown = remember { Animatable(if (AppLook.anim) 0f else 1f) }
    var leaving by remember { mutableStateOf(false) }
    fun close(then: () -> Unit = {}) { if (leaving) return; leaving = true; scope.launch { if (AppLook.anim) shown.animateTo(0f, tween(200)); gone(); then() } }
    LaunchedEffect(Unit) { shown.animateTo(1f, spring(0.8f, 380f)) }
    androidx.activity.compose.BackHandler(!leaving) { close() }

    // (it begins at the time picked before, or the next five minutes)
    val from = remember { val now = System.currentTimeMillis(); val at = if (engine.departAtMs > now) engine.departAtMs else now + 60_000L
        Calendar.getInstance().apply { timeInMillis = at; val m = get(Calendar.MINUTE); add(Calendar.MINUTE, (5 - m % 5) % 5); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) } }
    var arrive by remember { mutableStateOf(false) }
    var day by remember { mutableIntStateOf(daysFromToday(from)) }
    var hour by remember { mutableIntStateOf(from.get(Calendar.HOUR_OF_DAY)) }
    var minute by remember { mutableIntStateOf(from.get(Calendar.MINUTE)) }
    var days by remember { mutableStateOf(false) }
    // (a time already past today is meant for tomorrow)
    fun at(d: Int) = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, d); set(Calendar.HOUR_OF_DAY, hour); set(Calendar.MINUTE, minute); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
    val realDay = if (day == 0 && at(0) < System.currentTimeMillis() - 60_000L) 1 else day
    val picked = at(realDay)

    val secs = engine.departSecs
    val usual = engine.route?.time ?: 0.0
    // for "arriving" the bar is about when to set off for it
    val leaveSlot = picked - (if (arrive) (usual * 1000).toLong() else 0L)
    val mid = Math.floorDiv(leaveSlot, SLOT)
    val slots = remember(mid) { (mid - 4..mid + 5).map { it * SLOT } }
    var asking by remember { mutableStateOf(true) }
    LaunchedEffect(mid) {
        asking = true
        delay(650)
        val now = System.currentTimeMillis()
        engine.loadDepartSecs(slots.filter { it > now + 60_000L }.sortedBy { Math.abs(it - mid * SLOT) })
        asking = false
    }
    val mine = secs[mid * SLOT]?.takeIf { it > 0 } ?: secs[(mid + 1) * SLOT]?.takeIf { it > 0 }
    val drive = mine ?: usual

    CompositionLocalProvider(LocalVw provides deepVw(LocalVw.current)) {
        val c = LocalVw.current; val ground = c.surface.copy(alpha = 1f)
        Box(Modifier.matchParentSize().zIndex(20f).graphicsLayer { alpha = shown.value.coerceIn(0f, 1f) }.background(Color.Black.copy(alpha = 0.55f)).clickable(remember { MutableInteractionSource() }, null) { close() })
        SheetCard(Modifier.align(Alignment.BottomCenter).zIndex(21f).widthIn(max = 560.dp).fillMaxWidth().graphicsLayer { translationY = (1f - shown.value) * size.height }, up = {}, down = { close() }) {
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                Words(L.t("When do you leave?"), 23.sp, c.text, Modifier.weight(1f).padding(end = 8.dp))
                MorphBox(if (days) c.accent.copy(alpha = 0.26f).compositeOver(ground) else c.tile.compositeOver(ground), 23.dp, Modifier.height(46.dp), { days = !days }) { p ->
                    Row(Modifier.padding(start = 17.dp, end = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                        Words(dayName(realDay), 15.5.sp, c.text)
                        Icon(BoldGlyphs.down, null, tint = c.accent, modifier = Modifier.padding(start = 7.dp).size(17.dp).turning(p, 180f))
                    }
                }
            }
            Reveal(days) {
                Row(Modifier.fillMaxWidth().padding(bottom = 9.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    for (d in 0..6) { val on = d == realDay
                        MorphBox(if (on) c.accent else c.tile.compositeOver(ground), 20.dp, Modifier.height(42.dp), { day = d; days = false }) { Words(dayName(d), 14.5.sp, if (on) accentInk(c) else c.text, Modifier.padding(horizontal = 16.dp)) } }
                }
            }
            Joined(listOf("go" to L.t("Leave at"), "be" to L.t("Arrive at")), if (arrive) "be" else "go") { arrive = it == "be" }
            // the wheels
            Box(Modifier.fillMaxWidth().height((ROW * 5).dp), Alignment.Center) {
                Box(Modifier.fillMaxWidth().height((ROW + 12).dp).background(c.accent.copy(alpha = 0.2f).compositeOver(ground), RoundedCornerShape(26.dp)))
                Row(Modifier.fillMaxSize().padding(horizontal = 30.dp), verticalAlignment = Alignment.CenterVertically) {
                    Wheel(24, 1, hour, Modifier.weight(1f)) { hour = it }
                    Words(":", 44.sp, c.accent, Modifier.padding(bottom = 7.dp))
                    Wheel(12, 5, minute / 5, Modifier.weight(1f)) { minute = it * 5 }
                }
            }
            Roads(slots, mid * SLOT, secs, asking)
            // (what it comes to: when you're there, or when to set off)
            val ink = accentInk(c); val lightInk = ink.luminance() > 0.5f
            MorphBox(c.accent, 30.dp, Modifier.padding(top = 15.dp).fillMaxWidth().height(60.dp), {
                close {
                    if (arrive) engine.planArriveBy(picked, if (mine != null) picked - (mine * 1000).toLong() - 2 * 60_000L else null)
                    else if (picked <= System.currentTimeMillis() + 60_000L) engine.setDeparture(0) else engine.setDepartureAt(picked)
                }
            }) { p ->
                Row(Modifier.fillMaxSize().padding(start = 24.dp, end = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Words(L.t("Apply"), 19.sp, ink, Modifier.weight(1f))
                    Row(Modifier.height(43.dp).background(ink, CircleShape).padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                        val on = if (lightInk) Color(0xFF14162A) else Color.White
                        Icon(if (arrive) BoldGlyphs.clock else BoldGlyphs.flag, null, tint = if (lightInk) on else c.accent, modifier = Modifier.size(18.dp).turning(p))
                        Words(Clock.hm(if (arrive) picked - (drive * 1000).toLong() else picked + (drive * 1000).toLong()), 17.sp, on, Modifier.padding(start = 8.dp))
                    }
                }
            }
            // (back to leaving straight away)
            if (engine.departAtMs > 0) Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(44.dp).clickable(remember { MutableInteractionSource() }, null) { close { engine.setDeparture(0) } }, Alignment.Center) { Words(L.t("Now"), 15.5.sp, c.accent) }
        }
    }
}

private const val ROW = 45

private fun daysFromToday(c: Calendar): Int {
    val a = Calendar.getInstance(); for (n in 0..6) { if (a.get(Calendar.DAY_OF_YEAR) == c.get(Calendar.DAY_OF_YEAR)) return n; a.add(Calendar.DAY_OF_YEAR, 1) }
    return 0
}

private fun dayName(d: Int): String = when (d) {
    0 -> L.t("Today"); 1 -> L.t("Tomorrow")
    else -> java.text.SimpleDateFormat("EEE d.", L.locale).format(Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, d) }.time)
}

/** A wheel of [n] numbers in steps of [step] that goes round without an end: it runs on after a flick and always stops on a number. */
@Composable
private fun Wheel(n: Int, step: Int, start: Int, modifier: Modifier, set: (Int) -> Unit) {
    val c = LocalVw.current
    val haptic = LocalHapticFeedback.current; val told by rememberUpdatedState(set)
    val state = rememberLazyListState(n * 200 + start - 2)
    val scope = rememberCoroutineScope()
    val rowPx = with(LocalDensity.current) { ROW.dp.toPx() }
    val at by remember { derivedStateOf { state.firstVisibleItemIndex + 2 + (if (state.firstVisibleItemScrollOffset > rowPx / 2) 1 else 0) } }
    LaunchedEffect(state) {
        var first = true
        snapshotFlow { at }.collect { i -> if (first) first = false else { try { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) } catch (_: Exception) { }; told(i % n) } }
    }
    LazyColumn(modifier.height((ROW * 5).dp), state, horizontalAlignment = Alignment.CenterHorizontally, flingBehavior = rememberSnapFlingBehavior(state, SnapPosition.Center)) {
        items(n * 400) { i ->
            Box(Modifier.fillMaxWidth().height(ROW.dp).clickable(remember { MutableInteractionSource() }, null) { scope.launch { state.animateScrollToItem((i - 2).coerceAtLeast(0)) } }.graphicsLayer {
                // (read while drawing: turning the wheel recomposes nothing)
                val d = Math.abs((i - state.firstVisibleItemIndex - 2) * rowPx - state.firstVisibleItemScrollOffset) / rowPx
                val s = if (d < 1f) 1f - 0.42f * d else 0.58f - 0.14f * (d - 1f).coerceAtMost(1.5f)
                scaleX = s; scaleY = s
                alpha = (if (d < 1f) 1f - 0.56f * d else 0.44f - 0.27f * (d - 1f)).coerceIn(0f, 1f)
            }, Alignment.Center) { DialText("%02d".format(java.util.Locale.US, i % n * step), 46f, c.text) }
        }
    }
}

/** One bar for the hours around the time picked, green, yellow and red, and what it means in a few words. */
@Composable
private fun Roads(slots: List<Long>, now: Long, secs: Map<Long, Double>, asking: Boolean) {
    val c = LocalVw.current
    val known = slots.mapNotNull { s -> secs[s]?.takeIf { it > 0 }?.let { s to it } }
    val best = known.minOfOrNull { it.second } ?: 0.0
    fun level(s: Long) = secs[s]?.takeIf { it > 0 }?.let { roadLevel(it, best) }
    val mine = level(now); val later = slots.filter { it > now }
    fun more(l: List<Long>) = l.mapNotNull { secs[it]?.takeIf { v -> v > 0 } }.maxOrNull()?.let { Math.round((it - best) / 60).toInt() } ?: 0
    var right = ""
    val left = if (mine == null) L.t(if (asking) "Checking the traffic…" else "No traffic data for this time")
        else if (mine == 0) {
            val end = later.firstOrNull { (level(it) ?: 0) > 0 }
            if (end == null) L.t("Clear roads") else { right = L.t("then up to +{0} min", more(later.dropWhile { it < end }.takeWhile { (level(it) ?: 1) > 0 })); L.t("Clear roads until {0}", Clock.hm(end)) }
        } else { right = "+${more(listOf(now))} min"; later.firstOrNull { level(it) == 0 }?.let { L.t("Busy until {0}", Clock.hm(it)) } ?: L.t("Busy roads") }
    fun tint(l: Int?) = when (l) { 0 -> Good; 1 -> Warn; 2 -> Bad; else -> null }
    Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Words(left, 16.sp, tint(mine)?.read() ?: c.sub, Modifier.weight(1f))
            if (right.isNotEmpty()) Words(right, 13.5.sp, c.sub, Modifier.padding(start = 8.dp), FontWeight.Bold)
        }
        Row(Modifier.fillMaxWidth().padding(top = 9.dp).height(34.dp), Arrangement.spacedBy(5.dp), Alignment.CenterVertically) {
            for (s in slots) { val on = s == now
                val fill by androidx.compose.animation.animateColorAsState(tint(level(s))?.copy(alpha = if (on) 1f else 0.6f) ?: c.text.copy(alpha = 0.1f), tween(if (AppLook.anim) 260 else 0), label = "road")
                Box(Modifier.weight(1f).height(if (on) 32.dp else 16.dp).then(if (on) Modifier.background(c.text, RoundedCornerShape(11.dp)).padding(2.5.dp).background(c.surface.copy(alpha = 1f), RoundedCornerShape(9.dp)).padding(2.dp) else Modifier).background(fill, RoundedCornerShape(8.dp)))
            }
        }
        Row(Modifier.fillMaxWidth().padding(top = 5.dp), Arrangement.SpaceBetween) { for (s in listOf(slots.first(), now, slots.last())) Words(Clock.hm(s), 12.5.sp, if (s == now) c.text else c.sub, weight = FontWeight.Bold) }
    }
}
