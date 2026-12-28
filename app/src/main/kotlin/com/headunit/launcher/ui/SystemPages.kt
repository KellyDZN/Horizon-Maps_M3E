package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.res.painterResource
import com.headunit.launcher.BuildConfig
import com.headunit.launcher.ForkNews
import com.headunit.launcher.R
import com.headunit.launcher.setApiKey
import com.headunit.launcher.setMapboxToken

/** How large everything is, shown on the turn card, the road's name and the speedometer as it's set. */
@Composable
internal fun SizesPage(prefs: Prefs) {
    SGroup(null) {
        SSlider(L.t("Text size"), prefs.i(PreferenceKeys.MAIN_TEXT_SIZE, 95).toFloat(), 70f..150f, "%", steps = 15, reset = 95f) { prefs.put(PreferenceKeys.MAIN_TEXT_SIZE, it) }
        SSlider(L.t("Card size"), prefs.i(PreferenceKeys.MAIN_CARD_SIZE, 100).toFloat(), 70f..150f, "%", steps = 15, reset = 100f) { prefs.put(PreferenceKeys.MAIN_CARD_SIZE, it) }
        SSlider(L.t("Speed limit and speedometer size"), prefs.i(PreferenceKeys.SPEED_SIZE, 100).toFloat(), 50f..200f, "%", steps = 29, reset = 100f) { prefs.put(PreferenceKeys.SPEED_SIZE, it) }
        SSlider(L.t("Road name size"), prefs.i(PreferenceKeys.ROAD_NAME_SIZE, 100).toFloat(), 70f..200f, "%", steps = 12, reset = 100f) { prefs.put(PreferenceKeys.ROAD_NAME_SIZE, it) }
    }
    Tiles(prefs.tile(L.t("Full turn card when the turn is far off"), SetGlyphs.turn, PreferenceKeys.TURN_FULL_FAR, false, null, "Full turn card when the turn is far off"),
        prefs.tile(L.t("Speedometer ring"), DriveGlyphs.limit, PreferenceKeys.SPEEDRING, true, null, "Speedometer ring"),
        prefs.tile(L.t("Full screen"), MenuGlyphs.overview, PreferenceKeys.FULLSCREEN, true, null, "Full screen"),
        prefs.tile(L.t("Keep the screen on without a route"), BoldGlyphs.sun, PreferenceKeys.KEEPON_NOROUTE, false, null, "Keep the screen on without a route"))
}

@Composable
internal fun SpeedyPage(prefs: Prefs) = SGroup(null, footer = L.t("Lower these if the map feels slow or the head unit gets warm. Sharpness and fast drawing apply after restarting the app.")) {
    Pick(L.t("Map sharpness"), listOf("100" to L.t("Full"), "80" to L.t("Balanced"), "65" to L.t("Light"), "50" to L.t("Lowest")), prefs.s(PreferenceKeys.MAP_RESOLUTION, "80")) { prefs.put(PreferenceKeys.MAP_RESOLUTION, it) }
    Pick(L.t("Frame rate"), listOf("auto" to L.t("Auto"), "20" to "20", "30" to "30", "45" to "45", "60" to "60"), prefs.s(PreferenceKeys.MAP_FPS, "auto")) { prefs.put(PreferenceKeys.MAP_FPS, it) }
}

@Composable
internal fun LanguagePage(prefs: Prefs, engine: NavEngine) = SGroup(null) {
    Pick(L.t("Distance and speed"), listOf("km" to L.t("Kilometres"), "mi" to L.t("Miles")), if (engine.imperial) "mi" else "km") { prefs.put(PreferenceKeys.DISTANCE_UNIT, it) }
    SChoice(L.t("Language"), listOf("auto" to L.t("Phone's language")) + L.supported, prefs.s(PreferenceKeys.APP_LANG, "auto")) { prefs.put(PreferenceKeys.APP_LANG, it); engine.setLanguage(it) }
}

@Composable
internal fun KeysPage(prefs: Prefs, engine: NavEngine) {
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).clip(RoundedCornerShape(26.dp)), Arrangement.spacedBy(3.dp)) {
        KeyRow(MenuGlyphs.layers, "Mapbox", L.t("Map accounts"), prefs.s(PreferenceKeys.MAPBOX_TOKEN, ""), "https://account.mapbox.com", "Mapbox access token") { prefs.setMapboxToken(it) }
        KeyRow(BoldGlyphs.route, "TomTom", L.t("Search"), prefs.s(PreferenceKeys.API_KEY, ""), "https://developer.tomtom.com", "TomTom API key") { prefs.setApiKey(it) }
        KeyRow(BoldGlyphs.live, "GitHub", L.t("Share live"), prefs.s(PreferenceKeys.LIVE_KEY, ""), com.headunit.launcher.LiveShare.KEY_PAGE, "GitHub key") { prefs.put(PreferenceKeys.LIVE_KEY, it.trim()) }
    }
    SGroup(null) {
        if (engine.hasKey && engine.hasMapbox) Pick(L.t("Routes, search and traffic"), listOf("auto" to L.t("Auto"), "mapbox" to "Mapbox", "tomtom" to "TomTom"), prefs.s(PreferenceKeys.DATAPROV, "auto")) { prefs.put(PreferenceKeys.DATAPROV, it) }
        Pick(L.t("Search results"), searchCountryOptions(engine), searchCountryValue(prefs)) { prefs.put(PreferenceKeys.COUNTRY, it) }
        SToggle(prefs, L.t("Search as I type"), PreferenceKeys.SEARCH_AS_TYPE, true)
    }
}

/** This version and what came with it, whose app it's built on, and what the phone lets it do. */
@Composable
internal fun VersionPage(engine: NavEngine) {
    val c = LocalVw.current; val ctx = LocalContext.current
    fun go(u: String) { try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(u)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { } }
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).background(c.surface2, RoundedCornerShape(28.dp)).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(76.dp).clip(RoundedCornerShape(26.dp))) {
                Image(painterResource(R.drawable.ic_launcher_background), null, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f }); Image(painterResource(R.drawable.ic_launcher_foreground), null, Modifier.fillMaxSize().graphicsLayer { scaleX = 1.5f; scaleY = 1.5f })
            }
            Column(Modifier.padding(start = 16.dp)) { Words(L.appName, 23.sp, c.text); Words(L.t("Version {0}", ForkNews.NUMBER), 17.sp, c.accent.read()); Words(BuildConfig.VERSION_NAME, 12.5.sp, c.sub, weight = FontWeight.Bold) }
        }
        val r = ForkNews.all.first()
        Column(Modifier.padding(top = 14.dp, bottom = 13.dp), Arrangement.spacedBy(5.dp)) { for (x in r.items.take(4)) Row(verticalAlignment = Alignment.CenterVertically) { Box(Modifier.size(7.dp).background(c.accent, CircleShape)); Words(x.title, 14.5.sp, c.text.copy(alpha = 0.85f), Modifier.padding(start = 10.dp), FontWeight.Bold) } }
        MorphBox(c.accent, 26.dp, Modifier.fillMaxWidth().height(52.dp), { WhatsNewCard.reopen = true }) { Words(L.t("What's new"), 16.5.sp, accentInk(c)) }
    }
    PageTitle(L.t("Based on"))
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp).pressClick { go("https://github.com/benbishop028-arch/Horizon-Maps") }.background(c.surface2, RoundedCornerShape(26.dp)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
        SignBox(BoldGlyphs.heart, Color(0xFFFF8FB8), 52)
        Column(Modifier.weight(1f).padding(start = 14.dp)) { Words("Horizon Nav", 17.sp, c.text); Words("benbishop028-arch · GPL-3.0", 13.sp, c.sub, weight = FontWeight.Bold)
            Text(L.t("The app this one is built on. Thank you!"), color = c.sub, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp)) }
    }
    SGroup(L.t("Permissions")) {
        val ok = ctx.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        SItem(L.t("Location"), if (ok) L.t("Allowed") else L.t("Not allowed: navigation needs it")) { SButton(L.t("Open"), primary = !ok) { openSystemSettings(ctx, android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + ctx.packageName)) } }
        SItem(L.t("Location services")) { SButton(L.t("Open")) { openSystemSettings(ctx, android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS) } }
    }
    val file = remember { java.io.File(ctx.filesDir, "lastcrash.txt") }; var rep by remember { mutableStateOf(try { if (file.exists()) file.readText() else "" } catch (_: Exception) { "" }) }
    if (rep.isNotBlank()) SGroup(L.t("Problem report")) {
        Segment { Text(rep.take(700), color = c.sub, fontSize = 10.sp, lineHeight = 13.sp, modifier = Modifier.padding(vertical = 10.dp)) }
        SItem(L.t("This crash")) {
            SButton(L.t("Copy"), primary = true) { try { (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText("M3E Maps", rep)) } catch (_: Exception) { } }
            SButton(L.t("Clear")) { file.delete(); rep = "" }
        }
    }
    // (the licence's own words, so they stay in English in every language)
    Text("© OpenStreetMap contributors. " + com.headunit.launcher.OfflinePostcodes.attribution() + " US ZIP codes: U.S. Census Bureau.", color = c.sub, fontSize = 11.5.sp, lineHeight = 15.sp, modifier = Modifier.padding(horizontal = 10.dp))
}
