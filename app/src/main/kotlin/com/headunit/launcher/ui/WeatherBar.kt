package com.headunit.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springStart as spring
import com.headunit.launcher.ui.tweenStart as tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Clock
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.WeatherHints

/*
 * The bar across the top of the upright home screen: the weather where the map is (where you are, or the place you've moved it
 * to) and Settings. A tap opens the next hours, and under them what they mean for driving, one pill at a time.
 */

internal class Look3(val icon: ImageVector, val tint: Color, val name: String)

internal fun hintLook(kind: String): Look3 = when (kind) {
    "thunder" -> Look3(Icons.Rounded.Bolt, Color(0xFFC9B8FF), L.t("Thunderstorm"))
    "ice" -> Look3(Icons.Rounded.AcUnit, Color(0xFFA9D6FF), L.t("Slippery roads possible"))
    "snow" -> Look3(Icons.Rounded.AcUnit, Color(0xFFE8EEFF), L.t("Snow"))
    "wind" -> Look3(Icons.Rounded.Air, Color(0xFFFFB74D), L.t("Strong wind"))
    "rain" -> Look3(Icons.Rounded.WaterDrop, Color(0xFF5BB8FF), L.t("Rain"))
    else -> Look3(Icons.Rounded.WbSunny, Color(0xFFFFC53D), L.t("Stays dry"))
}

internal fun skyIcon(code: Int, day: Boolean) = if (code <= 1 && !day) Icons.Rounded.NightsStay else wxIcon(code)
internal fun skyTint(code: Int, day: Boolean) = if (code <= 1 && !day) Color(0xFF8AB4F8) else wxTint(code)

/** A light colour made darker on a light card, so it can be read there. */
@Composable
internal fun Color.read(): Color = if (LocalVw.current.surface.luminance() > 0.5f) lerp(this, Color.Black, 0.45f) else this

internal fun degrees(c: Double, f: Boolean) = "${Math.round(if (f) c * 9 / 5 + 32 else c)}°"

/** When a hint holds: "Now until 03:00", "01:00 to 03:00", "From 01:00". */
private fun whenOf(h: WeatherHints.Hint, hours: List<WeatherHints.Hour>): String {
    val end = Clock.hm(hours[h.to].ms + 3_600_000L)
    val last = h.to >= minOf(12, hours.size) - 1
    return when {
        h.kind == "dry" || (h.from == 0 && last) -> L.t("The next {0} hours", minOf(12, hours.size))
        h.from == 0 -> L.t("Now until {0}", end)
        last -> L.t("From {0}", Clock.hm(hours[h.from].ms))
        else -> L.t("{0} to {1}", Clock.hm(hours[h.from].ms), end)
    }
}

/** The first hint in one line, with how much falls: "Rain until 19:00 · 0.8 mm/h". */
private fun inShort(h: WeatherHints.Hint, hours: List<WeatherHints.Hour>, f: Boolean): String {
    val name = hintLook(h.kind).name
    if (h.kind == "dry") return name
    val snow = h.kind == "snow"
    val most = if (h.amount < 0.1) 0.0 else (h.from..h.to).maxOf { if (snow) hours[it].snowCm else hours[it].mm }
    if (most < 0.1) return name + " · " + whenOf(h, hours)
    val time = if (h.from > 0) L.t("{0} from {1}", name, Clock.hm(hours[h.from].ms)) else if (h.to >= minOf(12, hours.size) - 1) name else L.t("{0} until {1}", name, Clock.hm(hours[h.to].ms + 3_600_000L))
    return time + " · " + fallen(most, snow, f) + "/h"
}

@Composable
internal fun WeatherBar(engine: NavEngine, more: Boolean = false, shut: Int = 0, onOpen: (Boolean) -> Unit, onSettings: () -> Unit) {
    // ([more]: on the start page, which has the cards a shade lighter itself; [shut] going up folds it)
    val dark = LocalVw.current.let { if (more) it else deepVw(it) }
    androidx.compose.runtime.CompositionLocalProvider(LocalVw provides dark) {
        val c = LocalVw.current
        LaunchedEffect(Unit) { engine.watchPlaceWeather() }
        val w = engine.placeWx
        val f = isImperial(engine.prefs)
        var open by remember { mutableStateOf(false) }
        BackHandler(enabled = open) { open = false }
        LaunchedEffect(shut) { open = false }
        // (the map buttons below move down out of its way)
        LaunchedEffect(open) { onOpen(open) }
        androidx.compose.runtime.DisposableEffect(Unit) { onDispose { onOpen(false) } }
        val hints = remember(w) { w?.let { WeatherHints.of(it.hours) }.orEmpty() }
        val grown by animateFloatAsState(if (open) 1f else 0f, if (AppLook.anim) spring(0.8f, 420f) else snap(), label = "bar")
        val g = grown.coerceIn(0f, 1f)
        Column(Modifier.fillMaxWidth().panel(if (more) 0.dp else 8.dp, RoundedCornerShape(30.dp), c.surface.copy(alpha = 1f))
            .clickable(remember { MutableInteractionSource() }, null) { if (w != null) open = !open }.padding((5 + 7 * g).dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (w == null) Icons.Rounded.Cloud else skyIcon(w.code, w.day), null, tint = (if (w == null) c.sub else skyTint(w.code, w.day)).read(), modifier = Modifier.padding(start = (13 - 9 * g).dp).size((28 + 14 * g).dp))
                Words(if (w == null) "–°" else degrees(w.temp, f), (19 + 13 * g).sp, c.text, Modifier.padding(start = 11.dp))
                Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy((-3).dp)) {
                    Words(w?.name?.ifBlank { null } ?: L.t("Weather"), 16.sp, c.text)
                    val top = hints.firstOrNull()
                    if (w != null) {
                        if (open) Words(L.t("Feels like {0}", degrees(w.feels, f)) + " · " + L.t("Wind {0}", speed(engine, w.wind)), 13.sp, c.sub, weight = FontWeight.Bold)
                        else if (top != null) Words(inShort(top, w.hours, f), 12.5.sp, if (top.kind == "dry") c.sub else hintLook(top.kind).tint.read())
                    }
                }
                MorphBox(c.sub.copy(alpha = 0.16f).compositeOver(c.surface.copy(alpha = 1f)), 23.dp, Modifier.size(46.dp), onSettings) { p -> Icon(BoldGlyphs.gear, L.t("Settings"), tint = c.text, modifier = Modifier.size(27.dp).turning(p, 60f)) }
            }
            AnimatedVisibility(open && w != null, enter = if (AppLook.anim) expandVertically(spring(0.85f, 420f)) + fadeIn(tween(200, 60)) else EnterTransition.None,
                exit = if (AppLook.anim) shrinkVertically(spring(0.9f, 480f)) + fadeOut(tween(110)) else ExitTransition.None) {
                if (w != null) Column((if (more) Modifier.heightIn(max = 640.dp).calmScroll() else Modifier).padding(top = 11.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    LazyRow(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        itemsIndexed(w.hours) { i, h ->
                            Column(Modifier.width(58.dp).height(146.dp).background(c.tile, RoundedCornerShape(8.dp)), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Words(if (i == 0) L.t("Now") else Clock.hm(h.ms), 12.sp, c.sub)
                                Icon(skyIcon(h.code, h.day), null, tint = skyTint(h.code, h.day).read(), modifier = Modifier.padding(vertical = 3.dp).size(24.dp))
                                Words(degrees(if (i == 0) w.temp else h.temp, f), 15.sp, c.text)
                                // how much falls, as a column and in figures, and how likely that is
                                val snow = h.snowCm >= 0.05; val v = if (snow) h.snowCm else h.mm; val wet = v >= 0.05
                                val blue = (if (snow) Color(0xFFDCE6FF) else Color(0xFF5BB8FF)).read(); val tall = Math.sqrt((v / (if (snow) 3.0 else 5.0)).coerceIn(0.0, 1.0)).toFloat()
                                Box(Modifier.padding(top = 4.dp).size(22.dp, 24.dp).drawBehind { val high = if (wet) maxOf(size.height * tall, 5.dp.toPx()) else 3.dp.toPx()
                                    drawRoundRect(if (wet) blue else c.sub.copy(alpha = 0.3f), Offset(0f, size.height - high), Size(size.width, high), CornerRadius(minOf(high / 2, 6.dp.toPx()))) })
                                Words(if (wet) fallen(v, snow, f) else "–", 11.sp, if (wet) blue else c.sub)
                                Words(if (h.chance >= 10) "${h.chance} %" else "", 11.sp, c.sub, weight = FontWeight.Bold)
                            }
                        }
                    }
                    if (hints.isNotEmpty()) key(hints.map { it.kind }) { HintPills(engine, hints, w.hours, f) }
                    if (more) MoreWeather(engine, w, hints, f)
                }
            }
        }
    }
}

/** The day in four figures, and the next three days. */
@Composable
private fun MoreWeather(engine: NavEngine, w: com.headunit.launcher.Weather.Local, hints: List<WeatherHints.Hint>, f: Boolean) {
    val c = LocalVw.current
    fun shape(i: Int, n: Int, wide: Boolean): RoundedCornerShape { val a = if (i == 0) 20.dp else 8.dp; val b = if (i == n - 1) 20.dp else 8.dp; return if (wide) RoundedCornerShape(a, b, b, a) else RoundedCornerShape(a, a, b, b) }
    val rain = w.hours.maxOfOrNull { it.chance } ?: 0; val ice = hints.firstOrNull { it.kind == "ice" }?.percent ?: 0
    val four = listOf(Triple(BoldGlyphs.drop, "$rain %", L.t("Rain")) to Color(0xFF5BB8FF), Triple(BoldGlyphs.flake, "$ice %", L.t("Ice")) to Color(0xFF9FE0FF),
        Triple(BoldGlyphs.wind, speed(engine, w.wind), L.t("Wind")) to c.text) + (if (w.sunset > 0L) listOf(Triple(BoldGlyphs.sun, Clock.hm(w.sunset), L.t("Sunset")) to Color(0xFFFFB84D)) else emptyList())
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        four.forEachIndexed { i, (x, tint) -> Column(Modifier.weight(1f).height(70.dp).background(c.tile, shape(i, four.size, true)), Arrangement.Center, Alignment.CenterHorizontally) {
            Row(verticalAlignment = Alignment.CenterVertically) { Icon(x.first, null, tint = tint.read(), modifier = Modifier.size(20.dp)); Words(x.second, 15.sp, c.text, Modifier.padding(start = 5.dp)) }
            Words(x.third, 12.sp, c.sub, weight = FontWeight.Bold)
        } }
    }
    if (w.days.isNotEmpty()) Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        w.days.take(3).forEachIndexed { i, d -> Row(Modifier.fillMaxWidth().height(50.dp).background(c.tile, shape(i, minOf(3, w.days.size), false)).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Words(if (i == 0) L.t("Tomorrow") else java.text.SimpleDateFormat("EEEE", L.locale).format(java.util.Date(d.at)), 15.sp, c.text, Modifier.width(104.dp))
            Icon(skyIcon(d.code, true), null, tint = skyTint(d.code, true).read(), modifier = Modifier.size(24.dp))
            val snow = d.cm >= 0.1
            Words(if (snow || d.mm >= 0.1) fallen(if (snow) d.cm else d.mm, snow, f) else "", 14.sp, Color(0xFF5BB8FF).read(), Modifier.weight(1f).padding(start = 11.dp))
            Words(degrees(d.low, f), 15.sp, c.sub); Words(degrees(d.high, f), 15.sp, c.text, Modifier.padding(start = 11.dp))
        } }
    }
}

private fun speed(engine: NavEngine, kmh: Double) = if (engine.imperial) "${Math.round(kmh / 1.609344)} mph" else "${Math.round(kmh)} km/h"

/** One thing the weather may bring, how likely as a number and as how far it's filled, and [where] or when. */
@Composable
internal fun HintPill(kind: String, percent: Int, guess: Boolean, where: String, modifier: Modifier) {
    val c = LocalVw.current
    val look = hintLook(kind)
    val base = c.surface.copy(alpha = 1f)
    val light = base.luminance() > 0.5f
    val back = look.tint.copy(alpha = if (light) 0.35f else 0.13f).compositeOver(base)
    val full = look.tint.copy(alpha = if (light) 0.7f else 0.28f).compositeOver(base)
    Row(modifier.height(56.dp).clip(CircleShape).drawBehind { drawRect(back); drawRect(full, size = Size(size.width * percent / 100f, size.height)) }.padding(start = 16.dp, end = 7.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Icon(look.icon, null, tint = look.tint.read(), modifier = Modifier.size(26.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy((-3).dp)) {
            Words(look.name, 15.sp, c.text)
            Words(where, 12.5.sp, c.sub, weight = FontWeight.Bold)
        }
        Box(Modifier.height(42.dp).background(look.tint, CircleShape).padding(horizontal = 13.dp), contentAlignment = Alignment.Center) { Words((if (guess) "~" else "") + "$percent %", 17.sp, Color(0xFF14162A)) }
    }
}

/** One pill at a time, filled as far as it's likely; with several, a swipe sideways brings the next. "~": worked out by the app, not the weather service. */
@Composable
private fun HintPills(engine: NavEngine, hints: List<WeatherHints.Hint>, hours: List<WeatherHints.Hour>, f: Boolean) {
    val c = LocalVw.current
    val state = rememberPagerState { hints.size }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalPager(state, pageSpacing = 8.dp) { i ->
            val h = hints.getOrNull(i) ?: return@HorizontalPager
            HintPill(h.kind, h.percent, h.guess, whenOf(h, hours) + if (h.kind == "wind") " · " + speed(engine, h.gust.toDouble()) else if (h.amount >= 0.1) " · " + L.t("{0} in all", fallen(h.amount, h.kind == "snow", f)) else "", Modifier.fillMaxWidth())
        }
        if (hints.size > 1) Row(Modifier.fillMaxWidth(), Arrangement.Center) {
            for (i in hints.indices) {
                val wide by animateFloatAsState(if (i == state.currentPage) 22f else 8f, if (AppLook.anim) spring(0.6f, 400f) else snap(), label = "dot")
                Box(Modifier.padding(horizontal = 3.dp).size(wide.coerceAtLeast(4f).dp, 8.dp).background(if (i == state.currentPage) c.accent else c.sub.copy(alpha = 0.4f), CircleShape))
            }
        }
    }
}
