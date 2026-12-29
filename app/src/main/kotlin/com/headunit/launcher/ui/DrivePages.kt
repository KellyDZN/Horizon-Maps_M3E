package com.headunit.launcher.ui

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.Vehicle
import com.headunit.launcher.WarnArt
import com.headunit.launcher.WazeLink
import com.headunit.launcher.warnHow
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import kotlin.math.roundToInt

/*
 * The settings for driving: planning a route (what to avoid, country roads, suggestions), the turn card, warnings, the voice and the
 * rest. On/off things are tiles with a bold sign; what belongs to one of them opens under it.
 */

// ------------------------------------------------------------------ tiles

/** An on/off tile: [title] as it's called on it, [find] the setting's own name for the search. [sub] null: only the title. */
internal class RideTile(val title: String, val sign: ImageVector, val on: Boolean, val sub: String? = null, val find: String = title, val set: (Boolean) -> Unit)

internal fun Prefs.tile(title: String, sign: ImageVector, key: String, def: Boolean, sub: String? = null, find: String = title) = RideTile(title, sign, b(key, def), sub, find) { put(key, it) }

/** Tiles two beside each other as one card; the last one alone takes the whole width. */
@Composable
internal fun Tiles(vararg tiles: RideTile) {
    val rows = tiles.toList().chunked(2)
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(26.dp)), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        for (r in rows) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (t in r) TileFace(t, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TileFace(t: RideTile, modifier: Modifier) {
    val c = LocalVw.current; val anim = AppLook.anim
    val src = remember { MutableInteractionSource() }; val held by src.collectIsPressedAsState()
    val press = animateFloatAsState(if (held && anim) 1f else 0f, spring(0.45f, 600f), label = "tile")
    val pop = animateFloatAsState(if (t.on) 1f else 0f, if (anim) spring(0.4f, 380f) else snap(), label = "pop")
    val fill by animateColorAsState(if (t.on) c.accent.copy(alpha = 0.27f).compositeOver(c.surface2) else c.surface2, tween(if (anim) 220 else 0), label = "fill")
    val ink by animateColorAsState(if (t.on) c.accent.read() else c.sub, tween(if (anim) 220 else 0), label = "ink")
    // (picked from the search: into view, with a line round it for a moment)
    val hit = LocalSettingHighlight.current?.let { it == t.find || it == t.title || L.t(it) == t.title } == true
    val view = remember { BringIntoViewRequester() }; var lit by remember { mutableStateOf(false) }
    LaunchedEffect(hit) { if (hit) { kotlinx.coroutines.delay(380); try { view.bringIntoView() } catch (_: Exception) { }; lit = true; kotlinx.coroutines.delay(1400); lit = false } }
    val shape = RoundedCornerShape(9.dp)
    Column(modifier.bringIntoViewRequester(view).graphicsLayer { val s = 1f - 0.035f * press.value; scaleX = s; scaleY = s }.clip(shape).background(fill)
        .then(if (lit) Modifier.border(3.dp, c.accent, shape) else Modifier).toggleable(t.on, src, null, role = Role.Switch) { t.set(it) }.heightIn(min = 104.dp).padding(start = 15.dp, end = 11.dp, top = 11.dp, bottom = 13.dp)) {
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Icon(t.sign, null, tint = ink, modifier = Modifier.size(30.dp).graphicsLayer { val s = 0.9f + 0.1f * pop.value; scaleX = s; scaleY = s; rotationZ = -8f * press.value })
            SpringSwitch(t.on) { t.set(it) }
        }
        Spacer(Modifier.weight(1f).heightIn(min = 9.dp))
        Text(t.title, color = c.text, fontSize = 16.sp, lineHeight = 19.sp, fontWeight = FontWeight.ExtraBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
        if (t.sub != null) Text(t.sub, color = if (t.on) ink else c.sub, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.Bold, maxLines = 3, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
    }
}

/** A name with joined buttons under it, in one piece of a group. */
@Composable
internal fun Pick(title: String, options: List<Pair<String, String>>, value: String, sub: String? = null, pick: (String) -> Unit) = Segment {
    Column(Modifier.padding(top = 12.dp)) {
        Words(title, 16.sp, LocalVw.current.text)
        if (sub != null) Text(sub, color = LocalVw.current.sub, fontSize = 13.sp, lineHeight = 17.sp)
        Box(Modifier.padding(top = 7.dp)) { Joined(options, value, onPick = pick) }
    }
}

// ------------------------------------------------------------------ route planning

private val tollCountries = listOf("AT", "CH", "IT", "FR", "ES", "PT", "SI", "HR", "CZ", "SK", "HU", "PL", "GR", "IE", "NO", "RS", "BG", "RO")

@Composable
internal fun AvoidPage(prefs: Prefs) {
    val word = { on: Boolean -> L.t(if (on) "Avoided" else "Allowed") }
    val always = prefs.b(PreferenceKeys.AVOID_MOTORWAY, false); val short = !always && prefs.b(PreferenceKeys.AVOID_MOTORWAY_SHORT, false)
    val every = prefs.b(PreferenceKeys.AVOID_TOLL, false)
    val chosen = prefs.s(PreferenceKeys.AVOID_TOLL_COUNTRIES, "").split(',').filter { it.isNotBlank() }.toSet()
    // (countries asked for but none picked yet: the choice is open all the same)
    var picking by rememberSaveable { mutableStateOf(false) }
    val some = !every && (chosen.isNotEmpty() || picking)
    val ferry = prefs.b(PreferenceKeys.AVOID_FERRY, false); val rough = prefs.b(PreferenceKeys.AVOID_UNPAVED, true)
    Tiles(
        RideTile(L.t("Motorways"), DriveGlyphs.motorway, always || short, L.t(if (always) "Avoided" else if (short) "Short trips" else "Allowed"), "Avoid motorways") { prefs.put(PreferenceKeys.AVOID_MOTORWAY, it); prefs.put(PreferenceKeys.AVOID_MOTORWAY_SHORT, false) },
        RideTile(L.t("Tolls"), DriveGlyphs.toll, every || some, L.t(if (every) "Avoided" else if (some) "In some countries" else "Allowed"), "Avoid toll roads") {
            picking = false; prefs.put(PreferenceKeys.AVOID_TOLL, it); if (!it) prefs.put(PreferenceKeys.AVOID_TOLL_COUNTRIES, "") },
        RideTile(L.t("Ferries"), DriveGlyphs.ferry, ferry, word(ferry), "Avoid ferries") { prefs.put(PreferenceKeys.AVOID_FERRY, it) },
        RideTile(L.t("Unpaved roads"), DriveGlyphs.rough, rough, word(rough), "Avoid unpaved roads") { prefs.put(PreferenceKeys.AVOID_UNPAVED, it) },
    )
    Reveal(always || short) {
        SGroup(null) { Pick(L.t("Motorways"), listOf("always" to L.t("Always"), "short" to L.t("Short trips")), if (always) "always" else "short") { prefs.put(PreferenceKeys.AVOID_MOTORWAY, it == "always"); prefs.put(PreferenceKeys.AVOID_MOTORWAY_SHORT, it == "short") } }
    }
    Reveal(every || some) {
        SGroup(null) {
            Pick(L.t("Tolls"), listOf("all" to L.t("Everywhere"), "some" to L.t("In some countries")), if (every) "all" else "some") {
                prefs.put(PreferenceKeys.AVOID_TOLL, it == "all"); picking = it == "some" }
            if (some) Segment {
                // (all of them in sight, three beside each other)
                Column(Modifier.padding(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in tollCountries.chunked(3)) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (cc in r) Country(cc, cc in chosen, Modifier.weight(1f)) { picking = true; prefs.put(PreferenceKeys.AVOID_TOLL_COUNTRIES, (if (cc in chosen) chosen - cc else chosen + cc).joinToString(",")) }
                    }
                }
            }
        }
    }
    if (!every) SGroup(null) { SToggle(prefs, L.t("Offer a route without tolls"), PreferenceKeys.OFFER_NO_TOLL, true, L.t("When the fastest route uses toll roads, also show one without them, with how much longer it takes")) }
}

@Composable
private fun Country(cc: String, on: Boolean, modifier: Modifier, tap: () -> Unit) {
    val c = LocalVw.current; val anim = AppLook.anim
    val back by animateColorAsState(if (on) c.accent else c.tile, tween(if (anim) 200 else 0), label = "back")
    val corner by androidx.compose.animation.core.animateDpAsState(if (on) 23.dp else 12.dp, if (anim) spring(0.55f, 420f) else snap(), label = "corner")
    val name = remember(cc, L.locale) { java.util.Locale("", cc).getDisplayCountry(L.locale) }
    MorphBox(back, corner.coerceAtLeast(0.dp), modifier.height(46.dp), tap) { Words(name, 13.sp, if (on) accentInk(c) else c.text, Modifier.padding(horizontal = 6.dp)) }
}

@Composable
internal fun ScenicPage(prefs: Prefs) {
    val classic = prefs.b(PreferenceKeys.CLASSIC_ROUTES, false)
    Reveal(!classic) { Column {
        val fun_ = prefs.b(PreferenceKeys.FUN_ROUTES, false)
        Tiles(prefs.tile(L.t("Scenic country roads"), BoldGlyphs.hills, PreferenceKeys.FUN_ROUTES, false, L.t("The route with the most driving fun is picked first"), "Scenic country roads"))
        Reveal(fun_) { Column {
            Tiles(
                prefs.tile(L.t("Small country roads"), DriveGlyphs.bends, PreferenceKeys.FUN_SMALL, true, L.t("Narrow, winding roads count more"), "Small country roads"),
                prefs.tile(L.t("On long trips too"), BoldGlyphs.flag, PreferenceKeys.FUN_LONG, true, null, "On long trips too"),
                prefs.tile(L.t("Show points"), BoldGlyphs.star, PreferenceKeys.FUN_POINTS, true, L.t("Driving fun") + " 0–10", "Show points"),
            )
            SGroup(null) {
                val saved = prefs.i(PreferenceKeys.FUN_EXTRA, 15).coerceIn(2, 40).toFloat()
                Bar(L.t("May take longer"), saved, 2f..40f, { minutes(it) + " min" }) { prefs.put(PreferenceKeys.FUN_EXTRA, it) }
                Pick(L.t("Avoid towns"), listOf("little" to L.t("A little"), "medium" to L.t("Moderately"), "strong" to L.t("Strongly")), prefs.s(PreferenceKeys.FUN_TOWNS, "strong")) { prefs.put(PreferenceKeys.FUN_TOWNS, it) }
            }
        } }
        val pieces = prefs.b(PreferenceKeys.PIECES, true)
        Tiles(prefs.tile(L.t("Swap stretches"), BoldGlyphs.route, PreferenceKeys.PIECES, true, L.t("Offers another way for just a part of the route"), "Swap stretches"))
        Reveal(pieces) { Column {
            Tiles(prefs.tile(L.t("Only nicer ones"), BoldGlyphs.heart, PreferenceKeys.PIECES_NICER, false, null, "Only nicer ones"),
                prefs.tile(L.t("While driving too"), SetGlyphs.arrow, PreferenceKeys.PIECES_DRIVE, true, L.t("Asks shortly before the turn-off"), "While driving too"))
            SGroup(null) { Bar(L.t("Longer per stretch"), prefs.i(PreferenceKeys.PIECES_MORE, 3).toFloat(), 1f..10f, { "$it min" }) { prefs.put(PreferenceKeys.PIECES_MORE, it) } }
        } }
    } }
    Tiles(prefs.tile(L.t("Original route planning"), BoldGlyphs.clock, PreferenceKeys.CLASSIC_ROUTES, false, L.t("Routes and suggestions like in the original app"), "Original route planning"))
}

/** A slider with its figure in [say]'s words. */
@Composable
internal fun Bar(title: String, value: Float, range: ClosedFloatingPointRange<Float>, say: (Int) -> String, sub: String? = null, done: (Int) -> Unit) = Segment {
    var v by remember(value) { mutableFloatStateOf(value) }
    val src = remember { MutableInteractionSource() }; val held = src.held()
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        SItem(title, sub) { SliderFigure(say(v.roundToInt()), held) }
        ThickSlider(v, range, 0, src, { v = it.roundToInt().toFloat() }) { done(v.roundToInt()) }
    }
}

@Composable
internal fun SuggestPage(prefs: Prefs, engine: NavEngine) {
    val faster = prefs.b(PreferenceKeys.FASTER_ROUTE, true)
    val all = listOfNotNull(
        prefs.tile(L.t("Simpler routes"), SetGlyphs.turn, PreferenceKeys.PREFER_SIMPLE, true, null, "Prefer simpler routes"),
        prefs.tile(L.t("Main roads"), DriveGlyphs.motorway, PreferenceKeys.PREFER_MAIN_ROADS, false, null, "Prefer main roads"),
        prefs.tile(L.t("Faster routes"), BoldGlyphs.bolt, PreferenceKeys.FASTER_ROUTE, true, null, "Offer faster routes"),
        if (faster) prefs.tile(L.t("Other routes on the map"), MenuGlyphs.routes, PreferenceKeys.LIVE_ALTERNATIVES, true, null, "Keep other routes on the map") else null,
    )
    Tiles(*all.toTypedArray())
    val mph = engine.imperial
    if (engine.hasKey && engine.hasMapbox) SGroup(null) {
        CompositionLocalProvider(LocalFork provides true) {
            Pick(L.t("Route service"), listOf("auto" to L.t("Auto"), "mapbox" to "Mapbox", "tomtom" to "TomTom"), prefs.s(PreferenceKeys.ROUTE_BY, "auto"), L.t("Auto asks both and gives every route Mapbox's time")) { prefs.put(PreferenceKeys.ROUTE_BY, it) }
        }
    }
    SGroup(L.t("Arrival time")) {
        SToggle(prefs, L.t("Realistic arrival times"), PreferenceKeys.REAL_TIMES, true, L.t("Adds time for roadworks and busy stretches, most on long motorway trips. Off shows the map service's own times"))
        if (prefs.b(PreferenceKeys.REAL_TIMES, true)) {
            fun pct(v: Int) = (if (v > 0) "+" else if (v < 0) "−" else "±") + kotlin.math.abs(v) + " %"
            // (each service's times on their own, for the one or two there's a key for)
            val near = L.t("Correction for short trips") + " · " + L.t("Up to about {0}", if (mph) "25 mi" else "40 km"); val far = L.t("Correction for long trips") + " · " + L.t("From about {0}", if (mph) "250 mi" else "400 km")
            @Composable fun own(name: String, key: String, like: String?, sub: String) =
                Bar(name, prefs.i(key, if (like == null) 0 else prefs.i(like, 0)).coerceIn(-20, 30).toFloat(), -20f..30f, ::pct, sub) { prefs.put(key, it); com.headunit.launcher.RealTimes.load(prefs) }
            if (engine.hasMapbox || !engine.hasKey) { own("Mapbox", PreferenceKeys.REAL_SHORT, null, near); own("Mapbox", PreferenceKeys.REAL_LONG, null, far) }
            if (engine.hasKey) { own("TomTom", PreferenceKeys.REAL_SHORT_TT, PreferenceKeys.REAL_SHORT, near); own("TomTom", PreferenceKeys.REAL_LONG_TT, PreferenceKeys.REAL_LONG, far) }
        }
        // the fastest you drive yourself: a step of the slider for each speed, no limit at the far end
        val steps = (if (mph) Vehicle.TOP_MPH else Vehicle.TOP_KMH).filter { it > 0 }
        val v = prefs.i(PreferenceKeys.TOP_SPEED, 0); val unit = (prefs.s(PreferenceKeys.TOP_SPEED_UNIT, "mph") == "mph")
        val here = if (v <= 0) 0.0 else if (unit == mph) v.toDouble() else if (mph) v / 1.609344 else v * 1.609344
        val at = if (v <= 0) steps.size else steps.indices.minByOrNull { kotlin.math.abs(steps[it] - here) } ?: steps.size
        Bar(L.t("Top speed for arrival times"), at.toFloat(), 0f..steps.size.toFloat(), { if (it >= steps.size) L.t("Off") else "${steps[it]} ${if (mph) "mph" else "km/h"}" }) {
            prefs.put(PreferenceKeys.TOP_SPEED_UNIT, if (mph) "mph" else "kmh"); prefs.put(PreferenceKeys.TOP_SPEED, if (it >= steps.size) 0 else steps[it]); Vehicle.load(prefs) }
    }
}

// ------------------------------------------------------------------ the turn card

@Composable
internal fun TurnCardPage(prefs: Prefs) {
    Tiles(
        prefs.tile(L.t("Route bar on the trip card"), BoldGlyphs.route, PreferenceKeys.ROUTEBAR, true, null, "Route bar on the trip card"),
        prefs.tile(L.t("Junction pictures"), DriveGlyphs.fork, PreferenceKeys.JUNCTION_PICS, false, null, "Junction pictures"),
        prefs.tile(L.t("Arrival moment"), BoldGlyphs.flag, PreferenceKeys.ARRIVALFX, true, null, "Arrival moment"),
        prefs.tile(L.t("Parking near your destination"), BoldGlyphs.parking, PreferenceKeys.PARKPROMPT, true, null, "Parking near your destination"),
    )
    SGroup(L.t("Other screens")) {
        SToggle(prefs, L.t("Next turn in the notification"), PreferenceKeys.TURN_NOTIF, true)
        if (android.os.Build.VERSION.SDK_INT >= 36) {
            val ctx = LocalContext.current
            // (looked at again every two seconds while this is on screen)
            val state by androidx.compose.runtime.produceState("") { while (true) { value = com.headunit.launcher.LiveNav.state(ctx); kotlinx.coroutines.delay(2000) } }
            SItem("Live Update", state, onClick = { com.headunit.launcher.LiveNav.openSettings(ctx) })
        }
    }
}

// ------------------------------------------------------------------ warnings

/** A kind of warning: its sign, whether it's on at all, and while it is, how it makes itself heard. */
@Composable
private fun Warning(prefs: Prefs, title: String, sign: Int, how: String, key: String? = null, extra: (@Composable () -> Unit)? = null) {
    val on = key == null || prefs.b(key, true); val ground = LocalVw.current.surface2
    val face = remember(sign, ground) { (if (sign == 11) WarnArt.place(11, ground.toArgb(), 150) else WarnArt.bitmap(sign, prefs.s(PreferenceKeys.CAM_LOOK, "1").let { if (it == "6") "1" else it }, 0, "", "pill", ground.toArgb(), 150)).asImageBitmap() }
    Segment { Column(Modifier.fillMaxWidth()) {
        SItem(title, onClick = key?.let { k -> { prefs.put(k, !on) } }, lead = { androidx.compose.foundation.Image(face, null, Modifier.size(48.dp)) }) { if (key != null) SpringSwitch(on) { prefs.put(key, it) } }
        Reveal(on) { Joined(listOf("silent" to L.t("Screen only"), "chime" to L.t("Chime only"), "both" to L.t("Chime and voice")), prefs.warnHow(how).let { if (it == "voice") "both" else it }) { prefs.put(how, it) } }
    } }
    if (on) extra?.invoke()
}

@Composable
internal fun WarnPage(prefs: Prefs) {
    SGroup(L.t("In the card under the turn card")) {
        Warning(prefs, L.t("Speed cameras"), WazeLink.CAMERA, PreferenceKeys.CAM_HOW, PreferenceKeys.CAMERA_WARNINGS) {
            SToggle(prefs, L.t("Off where they're banned"), PreferenceKeys.CAMBANOBEY, true, L.t("France, Germany and Switzerland don't allow camera warnings, so they switch off there by themselves")) }
        Warning(prefs, L.t("Average speed checks"), 11, PreferenceKeys.AVG_HOW, PreferenceKeys.AVGZONES)
        Warning(prefs, L.t("Roadworks and hazards"), WazeLink.WORKS, PreferenceKeys.WORKS_HOW, PreferenceKeys.INCIDENTS)
        Warning(prefs, L.t("Traffic jam"), WazeLink.JAM, PreferenceKeys.JAM_HOW)
    }
    SGroupTitle(L.t("Only as a sign on the map"))
    Tiles(
        prefs.tile(L.t("Upcoming speed limits"), DriveGlyphs.limit, PreferenceKeys.NEXT_LIMIT, true, null, "Upcoming speed limits"),
        prefs.tile(L.t("Speed bumps"), DriveGlyphs.bump, PreferenceKeys.BUMPS, true, null, "Speed bumps"),
        prefs.tile(L.t("Schools"), BoldGlyphs.school, PreferenceKeys.SCHOOLS, true, null, "Schools at school-run times"),
        prefs.tile(L.t("Level crossings and fords"), DriveGlyphs.rail, PreferenceKeys.RAILFORD, true, null, "Level crossings and fords"),
    )
    SGroup(null) {
        SToggle(prefs, L.t("Sharp bends"), PreferenceKeys.BEND_WARN, true, L.t("Bends that need slowing for are striped yellow on the route, with a warning and a comfortable speed before each"))
        SToggle(prefs, L.t("Show estimated limits"), PreferenceKeys.LIMITEST, false, L.t("Where no limit is mapped, show the usual one for that kind of road (greyed out). Off shows no sign instead of a guess"))
        SToggle(prefs, L.t("Weather advice"), PreferenceKeys.WXADVICE, true)
    }
}

/** The name over tiles that stand without a group. */
@Composable
private fun SGroupTitle(text: String) = Text(text, color = LocalPageLook.current?.tint?.read() ?: LocalVw.current.sub, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 10.dp, bottom = 7.dp))

// ------------------------------------------------------------------ voice

@Composable
internal fun VoicePage(prefs: Prefs, engine: NavEngine) {
    val ctx = LocalContext.current
    SGroup(null) {
        Segment { Column(Modifier.padding(top = 12.dp)) {
            Words(L.t("Spoken guidance"), 16.sp, LocalVw.current.text)
            Box(Modifier.padding(top = 7.dp)) { Joined(listOf("0" to L.t("All"), "1" to L.t("Alerts only"), "2" to L.t("Off")), engine.soundMode.toString(), mapOf("0" to MenuGlyphs.sound, "1" to MenuGlyphs.alerts, "2" to MenuGlyphs.mute)) { prefs.put(PreferenceKeys.SOUND_MODE, it.toInt()) } }
        } }
    }
    Tiles(prefs.tile(L.t("Say road names"), DriveGlyphs.motorway, PreferenceKeys.VOICE_ROADS, true, null, "Say road names"),
        prefs.tile(L.t("Landmarks in directions"), BoldGlyphs.mark, PreferenceKeys.LANDMARK_DIRS, true, null, "Landmarks in directions"))
    SGroup(L.t("Voice and volume")) {
        SSlider(L.t("Chime volume"), prefs.i(PreferenceKeys.CHIME_VOL, 70).coerceIn(5, 100).toFloat(), 5f..100f, " %", reset = 70f) { prefs.put(PreferenceKeys.CHIME_VOL, it); engine.testChime() }
        SSlider(L.t("Voice boost"), prefs.i(PreferenceKeys.VOICE_GAIN, 0).coerceIn(0, 18).toFloat(), 0f..18f, " dB", sub = L.t("Makes the spoken directions louder than the music. Very high settings can sound distorted, so turn it up a little at a time. It plays the voice like the chimes, so moving it up turns that switch on"), reset = 0f) {
            prefs.put(PreferenceKeys.VOICE_GAIN, it); if (it > 0) prefs.put(PreferenceKeys.VOICE_VIA_APP, true); engine.testVoice() }
        SItem(L.t("Voice and language"), L.t("Uses the system text-to-speech voice")) { SButton(L.t("Open")) { openSystemSettings(ctx, "com.android.settings.TTS_SETTINGS") } }
        SItem(L.t("Volume")) { SButton(L.t("Open")) { openSystemSettings(ctx, Settings.ACTION_SOUND_SETTINGS) } }
    }
    SGroup(null) {
        SChoice(L.t("Voice channel"), listOf("nav" to L.t("Navigation"), "media" to L.t("Media"), "notif" to L.t("Notification"), "alarm" to L.t("Alarm"), "ring" to L.t("Ringtone")), prefs.s(PreferenceKeys.VOICE_CHANNEL, "nav"), wrap = true) { prefs.put(PreferenceKeys.VOICE_CHANNEL, it) }
        if (android.os.Build.VERSION.SDK_INT >= 28 && !engine.isCar) SChoice(L.t("Voice comes out of"), listOf("auto" to L.t("Automatic"), "phone" to L.t("Phone speaker")), prefs.s(PreferenceKeys.VOICE_OUT, "auto"),
            L.t("Phone speaker keeps the directions and chimes on the phone while music plays over Bluetooth. Not for Android Auto, which uses the car's speakers")) { prefs.put(PreferenceKeys.VOICE_OUT, it) }
    }
}

// ------------------------------------------------------------------ while driving

@Composable
internal fun WhileDrivingPage(prefs: Prefs) {
    val at = prefs.s(PreferenceKeys.ROAD_NAME_AT, "arrow").let { if (it == "off") "off" else "arrow" }
    SGroup(null) {
        Pick(L.t("Where the road name goes"), listOf("arrow" to L.t("Under the arrow"), "off" to L.t("Off")), at) { prefs.put(PreferenceKeys.ROAD_NAME_AT, it) }
        if (at != "off") SToggle(prefs, L.t("Town or district after the road name"), PreferenceKeys.ROAD_AREA, false)
    }
    SGroup(null) {
        SToggle(prefs, L.t("Picture in picture"), PreferenceKeys.PIP, true, L.t("On a phone, on a route: going to the home screen or another app keeps the map, the next turn and the time left in a small window"))
        SongAccessRow()
    }
}
