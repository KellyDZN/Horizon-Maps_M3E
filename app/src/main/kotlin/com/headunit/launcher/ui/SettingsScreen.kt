
package com.headunit.launcher.ui

import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.rounded.DriveEta
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Shop
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.BuildConfig
import com.headunit.launcher.FuelFinder
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.OfflinePlaces
import com.headunit.launcher.Place
import com.headunit.launcher.Trip
import com.headunit.launcher.Prefs
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.carSpeedSpot
import com.headunit.launcher.setCarSpeedSpot
import com.headunit.launcher.locatorStyle
import com.headunit.launcher.mapSource
import com.headunit.launcher.setMapboxToken
import com.headunit.launcher.mapDetail
import com.headunit.launcher.setApiKey
import com.headunit.launcher.Zones
import com.headunit.launcher.Vehicle
import kotlinx.coroutines.Dispatchers
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A settings section; [heading] puts a small group heading (Map, Driving, You, Device) above it in the list. */
private class Section(val title: String, val sub: String)

/** A page's own colour, or the one the whole app is in. */

// (the order here is the order in the list; SettingsIndex refers to them by number)
// (made each time it's read, so the names follow a change of language straight away)
private val sections: List<Section> get() = listOf(
    Section(L.t("Colours"), ""),
    Section(L.t("Font"), ""),
    Section(L.t("Zoom"), ""),
    Section(L.t("Places"), L.t("Traffic, lights, cameras, signs, lamps")),
    Section(L.t("Arrow & route"), L.t("Arrow or car, colours, route look")),
    Section(L.t("Route planning"), L.t("Vehicle, avoid, choosing, starting")),
    Section(L.t("Turn card"), ""),
    Section(L.t("Alerts"), L.t("Speed, cameras, hazards, reports")),
    Section(L.t("Sound & voice"), L.t("Spoken directions and volume")),
    Section(L.t("While driving"), ""),
    Section(L.t("Places & drives"), L.t("Home, work, favourites, sharing, trip log")),
    Section(L.t("Fuel"), L.t("Your fuel, prices, electric car")),
    Section(L.t("Offline maps"), ""),
    Section(L.t("Screen"), ""),
    Section(L.t("Android Auto"), ""),
    Section(L.t("Performance"), ""),
    Section(L.t("Keys & accounts"), ""),
    Section(L.t("Version"), ""),
    Section(L.t("Basics"), ""),
    Section("HUD", ""),
    Section(L.t("Backup"), ""),
    Section(L.t("Lanes"), ""),
    Section(L.t("App colours"), ""),
)

/** Lets a row in one page open another page (and light up the setting there): the page number, and the setting's title. */
internal val LocalSettingsGo = androidx.compose.runtime.compositionLocalOf<(Int, String?) -> Unit> { { _, _ -> } }

/** Every setting in one screen: sections on the left, the chosen section on the right, in the map screen's soft style. */
@Composable
fun SettingsScreen(prefs: Prefs, engine: NavEngine, onClose: () -> Unit) {
    val base = LocalVw.current
    val v = remember(base) { settingsVw(navVw(base)) }
    CompositionLocalProvider(LocalVw provides v, LocalMapVw provides remember(base) { navVw(base) }) {
        Box(Modifier.fillMaxSize()) { SettingsBody(prefs, engine, onClose); PresetEditor.open?.let { from -> androidx.compose.runtime.key(from) { PresetCreator(prefs, from) } }; if (GainPage.open) GainSettings(prefs, engine); if (PacePage.open) PaceSettings(prefs, engine) }
    }
}

@Composable
private fun SettingsBody(prefs: Prefs, engine: NavEngine, onClose: () -> Unit) {
    val c = LocalVw.current
    // opens on the page you were last on (kept between visits)
    var cat by rememberSaveable { mutableIntStateOf(prefs.i("settingscat", 0).let { v -> if (settingsCats.any { v in it.tabs }) v else 0 }) }
    androidx.compose.runtime.LaunchedEffect(cat) { prefs.put("settingscat", cat) }
    // portrait / narrow: one pane at a time (the section list, or the open section with a back arrow)
    val narrowS = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 720
    var showList by rememberSaveable { mutableStateOf(true) }
    val pageBack = rememberBackProgress(narrowS && !showList) { showList = true }
    // (kept here: the list leaves the screen while a page is open)
    val listScroll = rememberScrollState()
    // Horizon Maps Plus (Play edition, once its key server is set up)
    var plusOpen by remember { mutableStateOf(false) }
    if (plusOpen) PlusDialog { plusOpen = false }
    var query by remember { mutableStateOf("") }
    var highlight by remember { mutableStateOf<String?>(null) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
    val matches = remember(query) {
        if (words.isEmpty()) emptyList() else settingsIndex.filter { r ->
            // (English and the chosen language both match, so "Sprache" and "language" find the same setting)
            val hay = (r.title + " " + L.t(r.title) + " " + r.sub + " " + r.group + " " + L.t(r.group) + " " + sections[r.section].title).lowercase()
            words.all { hay.contains(it) }
        }.sortedBy { val t = it.title.lowercase() + " " + L.t(it.title).lowercase(); if (t.startsWith(words[0]) || L.t(it.title).lowercase().startsWith(words[0])) 0 else if (t.contains(words[0])) 1 else 2 }.take(40)
    }
    CompositionLocalProvider(LocalSettingsGo provides { to: Int, find: String? -> cat = to; highlight = find; showList = false }) {
    // where each row of the list is, for its page to open out of and close back into
    val rows = remember { HashMap<Int, androidx.compose.ui.geometry.Rect>() }
    var origin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    fun openPage(i: Int, find: String?) {
        cat = i; highlight = find; showList = false
    }
    val fresh = remember { newSections() }
    Row(Modifier.fillMaxSize().background(c.bg).onGloballyPositioned { origin = it.positionInRoot() }.padding(if (narrowS) 0.dp else 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        // the list of sections
        val listPane: @Composable () -> Unit = { Column(
            Modifier.then(if (narrowS) Modifier.fillMaxWidth() else Modifier.width(330.dp)).fillMaxHeight().verticalScroll(listScroll).padding(horizontal = if (narrowS) 14.dp else 0.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            // back to the map, and the search for every setting by name, the same bar as on the start page
            Row(Modifier.fillMaxWidth().padding(bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                MorphBox(c.accent, 28.dp, Modifier.size(60.dp, 56.dp), onClose) { Icon(Icons.Rounded.ArrowBack, L.t("Back to the map"), tint = accentInk(c), modifier = Modifier.size(27.dp).turning(it, -20f)) }
                Words(L.t("Settings"), 26.sp, c.text, Modifier.weight(1f).padding(horizontal = 13.dp))
            }
            val field = remember { androidx.compose.ui.focus.FocusRequester() }
            val speak = rememberVoiceInput(L.t("Search settings")) { said -> query = said; highlight = null }
            StopSearch(query, { query = it; highlight = null }, L.t("Search settings"), false, false, field, c.bg, speak, onSearch = { focus.clearFocus() }, onDown = { if (query.isNotEmpty()) { query = ""; focus.clearFocus() } else onClose() })
            if (words.isNotEmpty()) {
                if (matches.isEmpty()) Text(L.t("Nothing matches \"{0}\"", query.trim()), color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(10.dp))
                matches.forEach { r ->
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
                            query = ""; focus.clearFocus(); openPage(r.section, r.title)
                        }.padding(horizontal = 12.dp, vertical = 9.dp),
                    ) {
                        Text(L.t(r.title), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(sections[r.section].title + (if (r.group.isNotBlank()) " · " + L.t(r.group) else ""), color = c.sub, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            } else {
            if (com.headunit.launcher.Plus.offered) PlusBanner { plusOpen = true }
            SettingsMenu(prefs, if (narrowS) -1 else catOf(cat), fresh, { sections[it].title }, { sections[it].sub }, { i, r -> rows[i] = r }) { i -> openPage(settingsCats[i].tabs.let { t -> if (cat in t) cat else t[0] }, null) }
            }
        } }
        // the chosen section (each opens at the top), sliding up gently into place
        val pagePane: @Composable (Modifier) -> Unit = { paneModifier -> Column(paneModifier.fillMaxHeight()) {
          val here = settingsCats[catOf(cat)]
          Column(Modifier.padding(horizontal = if (narrowS) 14.dp else 0.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (narrowS) MorphBox(c.accent, 28.dp, Modifier.size(60.dp, 56.dp), { showList = true }) { Icon(Icons.Rounded.ArrowBack, L.t("All settings"), tint = accentInk(c), modifier = Modifier.size(27.dp).turning(it, -20f)) }
                Words(here.title, 25.sp, c.text, Modifier.weight(1f).padding(horizontal = 13.dp))
                CatSign(here.icon, here.tone, prefs.s(PreferenceKeys.MENU_LOOK, "strong"), 52.dp)
            }
            if (here.tabs.size > 1) PageTabs(here.tabs.map { it to sections[it].title }, cat, here.tone) { cat = it; highlight = null }
          }
          // (one real map for all the map's tabs: it stays while they change, instead of being built anew for each)
          val pinMap = !narrowS || androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp >= 600
          if (cat in 0..3 && pinMap) Box(Modifier.padding(start = if (narrowS) 14.dp else 0.dp, end = if (narrowS) 14.dp else 0.dp, top = 8.dp)) { SettingsMapPreview(engine, if (narrowS) 170 else 210) }
          androidx.compose.animation.AnimatedContent(
            targetState = cat,
            modifier = Modifier.fillMaxWidth().weight(1f),
            transitionSpec = {
                if (!com.headunit.launcher.AppLook.anim) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                else {
                    // (the page comes in from the side its tab is on)
                    val t = settingsCats[catOf(targetState)].tabs; val way = if (initialState in t) (if (t.indexOf(targetState) > t.indexOf(initialState)) 1 else -1) else 0
                    (androidx.compose.animation.fadeIn(tweenMenu(200, 60)) + androidx.compose.animation.slideInHorizontally(springMenu(0.85f, 420f)) { it / 5 * way }) togetherWith
                        (androidx.compose.animation.fadeOut(tweenMenu(100)) + androidx.compose.animation.slideOutHorizontally(tweenMenu(160)) { -it / 8 * way })
                }
            },
            label = "section",
        ) { cat ->
          CompositionLocalProvider(LocalSettingHighlight provides highlight, LocalPageLook provides settingsCats[catOf(cat)].let { PageLook(groupTone(it.tone), it.icon) }) {
           // the map pages show the real map at the top, so every change can be seen as it's made
           val withPreview = cat in 0..3
           val cardsPreview = cat == 6 || cat == 13 || cat == 14
           // (the card preview stays put at the top while the settings scroll under it, so each change can be seen without scrolling
           // back up. In landscape it always does, kept to under two fifths of the height on a short screen (a phone on its side) so the
           // settings keep room; upright it's taller, and only a really short upright screen scrolls it away with the settings)
           val confS = androidx.compose.ui.platform.LocalConfiguration.current
           val pinCards = !narrowS || confS.screenHeightDp >= 560
           val cardsMaxH = if (narrowS) minOf(360f, confS.screenHeightDp * 0.45f) else minOf(260f, confS.screenHeightDp * 0.38f)
           // (in portrait too the preview now stays at the top while the settings scroll under it, as in landscape, so a change
           // can be seen as it's made, GitHub #124. Only a really short screen still scrolls it away, to leave room for the settings)
           val pinPreview = !narrowS || androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp >= 600
           val scroll = rememberScrollState()
           Column(Modifier.fillMaxSize().padding(horizontal = if (narrowS) 14.dp else 0.dp)) {
            // portrait: the back arrow and the page name sit in a bar that stays put above everything, so going back never
            // means scrolling up first (the whole bar is the tap target)
            // the card pages show the real turn card with an example turn, and the trip card and speed sign, at the chosen sizes and
            // places, so each change can be seen as it's made, without a demo drive (ole1993)
            if (cardsPreview && pinCards) SettingsCardsPreview(engine, car = cat == 14, maxHeightDp = cardsMaxH)
            // (the on-screen keyboard takes the bottom of the screen: the settings scroll in the space above it, so the box being
            // typed in can be seen, smikkelvriend #200)
            // (Text and button size and Text size make this page bigger or smaller too, and it jumped, losing the place: the
            // page is moved back so the spot last touched, the slider being moved, stays where it was on the screen)
            val sizeKey = LocalDensity.current.let { it.density to it.fontScale }
            val touchY = remember { floatArrayOf(0f) }
            val pageH = remember { intArrayOf(0) }
            val keepAt = remember { floatArrayOf(-1f) }
            val lastSize = remember { arrayOf(sizeKey) }
            if (lastSize[0] != sizeKey) {
                if (pageH[0] > 0) keepAt[0] = (scroll.value + touchY[0]) / pageH[0]
                lastSize[0] = sizeKey
            }
            val keepScope = rememberCoroutineScope()
            Box(Modifier.fillMaxSize().imePadding().pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val e = awaitPointerEvent(androidx.compose.ui.input.pointer.PointerEventPass.Initial)
                        e.changes.firstOrNull()?.let { if (it.pressed) touchY[0] = it.position.y }
                    }
                }
            }) {
             Column(Modifier.fillMaxSize().verticalScroll(scroll).onSizeChanged { sz ->
                 val f = keepAt[0]
                 if (f >= 0f && pageH[0] > 0 && sz.height != pageH[0]) {
                     keepAt[0] = -1f
                     val to = (f * sz.height - touchY[0]).toInt().coerceAtLeast(0)
                     keepScope.launch { scroll.scrollTo(to) }
                 }
                 pageH[0] = sz.height
             }.padding(top = 4.dp, bottom = 18.dp)) {
                if (withPreview && !pinPreview) SettingsMapPreview(engine, 170)
                if (cardsPreview && !pinCards) SettingsCardsPreview(engine, car = cat == 14, maxHeightDp = cardsMaxH)
                Column(Modifier.widthIn(max = 820.dp)) {
                    when (cat) {
                        0 -> MapColoursPage(prefs, engine)
                        1 -> MapFontPage(prefs, engine)
                        2 -> MapZoomPage(prefs)
                        3 -> MapPlacesPage(prefs, engine)
                        4 -> ArrowSection(prefs, engine)
                        5 -> RoutesSection(prefs, engine)
                        6 -> GuidanceSection(prefs, engine)
                        7 -> AlertsSection(prefs, engine)
                        8 -> SoundSection(prefs, engine)
                        9 -> WhileDrivingSection(prefs)
                        10 -> { PlacesSection(engine); MyRoutesGroup(engine, onShown = onClose); GpxGroup(engine, onShown = onClose); PhoneLinkGroup(prefs); SharingGroups(prefs) }
                        11 -> FuelSection(prefs, engine)
                        12 -> { OfflineMapsContent(prefs, engine); OfflinePlacesGroup(engine) }
                        13 -> ScreenSection(prefs, engine)
                        15 -> PerformanceSection(prefs)
                        16 -> KeysSection(prefs, engine)
                        17 -> AboutSection(prefs, engine)
                        19 -> ForkHud(prefs, engine)
                        21 -> LanePage(prefs, engine)
                        22 -> DesignPage(prefs)
                        20 -> BackupSection(prefs, engine)
                        else -> BasicsSection(prefs, engine)
                    }
                }
             }
             // soft edges: the settings fade out under whatever is pinned above them (and into the bottom of the screen) instead
             // of being cut off by a hard line. Each edge only shows while there is more to scroll that way
             val topFade by androidx.compose.animation.core.animateFloatAsState(if (scroll.value > 0) 1f else 0f, label = "topFade")
             val bottomFade by androidx.compose.animation.core.animateFloatAsState(if (scroll.value < scroll.maxValue) 1f else 0f, label = "bottomFade")
             Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(28.dp).graphicsLayer { alpha = topFade }
                 .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(c.bg, c.bg.copy(alpha = 0.7f), Color.Transparent))))
             Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(28.dp).graphicsLayer { alpha = bottomFade }
                 .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color.Transparent, c.bg.copy(alpha = 0.7f), c.bg))))
            }
           }
          }
        } } }
        if (!narrowS) { listPane(); pagePane(Modifier.weight(1f)) }
        // one pane at a time: a page opens out of its row in the list, and closes back into it
        else GrowPane(open = !showList, from = rows[catOf(cat)]?.takeIf { it.height > 20f }?.translate(-origin.x, -origin.y), card = c.panel, list = listPane) { Box(Modifier.fillMaxSize().backShrink(pageBack).background(c.bg)) { pagePane(Modifier.fillMaxWidth()) } }

    }
    }
}

// ------------------------------------------------------------------ Map

/** The map's colours by day and by night, how much is on it, and your own colours. */
@Composable
private fun MapColoursPage(prefs: Prefs, engine: NavEngine) {
    CompositionLocalProvider(LocalFork provides true) {
        SGroup(null) {
            DayPresets(prefs); MapPresets(prefs)
            SDesigns(L.t("Map detail"), null, listOf("lite" to L.t("Lite"), "labels" to L.t("Lite with labels")), prefs.mapDetail(), SampleSize(176, 100, 176, 100), { prefs.put(PreferenceKeys.MAP_DETAIL, it) }) { DetailSample(prefs, it == "labels") }
        }
        MapLooks(prefs, engine, 0)
    }
    SGroup(L.t("Day and night")) {
        SChoice(L.t("Day and night"), listOf("auto" to L.t("Auto"), "phone" to L.t("Phone's dark mode"), "day" to L.t("Day"), "night" to L.t("Night")),
            prefs.s(PreferenceKeys.THEME, "auto").let { if (it in setOf("phone", "day", "night")) it else "auto" }) { prefs.put(PreferenceKeys.THEME, it) }
        SPercent(L.t("Night brightness"), "", prefs, PreferenceKeys.NIGHT_BRIGHT, 30, 200, 80, scale = 80)
        SToggle(prefs, L.t("Satellite"), "satellite", false)
    }
    var own by rememberSaveable { mutableStateOf(false) }
    if (prefs.s(PreferenceKeys.MAP_COLOURS, "horizon") == "custom") {
        SGroup(L.t("Your own colours")) { SItem(L.t("Custom colours"), null, onClick = { own = !own }) { SButton(if (own) L.t("Hide") else L.t("Show")) { own = !own } } }
        if (own) CustomThemeGroup(prefs, engine)
    }
    SavedThemesGroup(prefs)
}

@Composable
private fun MapFontPage(prefs: Prefs, engine: NavEngine) = MapLooks(prefs, engine, 1)

@Composable
private fun MapZoomPage(prefs: Prefs) {
    SGroup(null) { DefaultZoomRow(prefs) }
    SGroup(L.t("Junctions")) {
        SToggle(prefs, L.t("Junction close-up"), "junctionview", true)
        if (prefs.b(PreferenceKeys.JUNCTION_VIEW, true))
            SChoice(L.t("Junction zoom"), listOf("-1" to L.t("Further"), "0" to L.t("Usual"), "1" to L.t("Closer"), "2" to L.t("Closest")), prefs.s(PreferenceKeys.JUNCTION_ZOOM, "0")) { prefs.put(PreferenceKeys.JUNCTION_ZOOM, it) }
    }
}

/** What's shown on the map, and how large. */
@Composable
private fun MapPlacesPage(prefs: Prefs, engine: NavEngine) {
    CompositionLocalProvider(LocalFork provides true) { MapLooks(prefs, engine, 2) }
    SGroup(L.t("Saved places")) {
        SToggle(prefs, L.t("Saved places on the map"), PreferenceKeys.FAVS_ON_MAP, true)
        if (prefs.b(PreferenceKeys.FAVS_ON_MAP, true))
            SSlider(L.t("Saved places icons"), prefs.i(PreferenceKeys.SAVED_ICON_SIZE, 100).coerceIn(50, 250).toFloat(), 50f..250f, "%", steps = 39, reset = 100f) { prefs.put(PreferenceKeys.SAVED_ICON_SIZE, it) }
    }
    SGroup(L.t("Places on the map")) { STiles {
        SToggle(prefs, L.t("Petrol stations"), PreferenceKeys.POI_FUEL, true)
        SToggle(prefs, L.t("Car parks"), PreferenceKeys.POI_PARK, false)
        SToggle(prefs, L.t("Traffic lights"), "signals", true)
        SToggle(prefs, L.t("Stop signs"), PreferenceKeys.STOP_SIGNS, true)
        SToggle(prefs, L.t("Speed cameras and roadworks"), "hazardicons", true)
    } }
    SGroup(L.t("Traffic")) {
        SToggle(prefs, L.t("Live traffic"), "traffic", true)
        if (prefs.b("traffic", true)) {
            SToggle(prefs, L.t("Only show traffic on your route while navigating"), "routetrafficonly", false)
            SToggle(prefs, L.t("Light traffic in green"), PreferenceKeys.TRAFFIC_GREEN, false, L.t("Free-flowing main roads shown green, as well as slow traffic in amber and red"))
            CompositionLocalProvider(LocalFork provides true) { SToggle(prefs, L.t("Traffic in your colours"), PreferenceKeys.TRAFFIC_OWN, false, L.t("The colours for time gained and lost")) }
        }
    }
    SGroup(L.t("Sizes")) {
        if (prefs.b(PreferenceKeys.SIGNALS, true)) SPercent(L.t("Traffic light size"), "", prefs, PreferenceKeys.LIGHT_SIZE, 40, 150)
        if (prefs.b("hazardicons", true)) { SPercent(L.t("Speed camera size"), "", prefs, PreferenceKeys.CAM_SIZE, 50, 350); SPercent(L.t("Hazard sign size"), "", prefs, PreferenceKeys.HAZ_SIZE, 50, 300) }
        if (prefs.b(PreferenceKeys.NEXT_LIMIT, true)) SPercent(L.t("Limit sign size on the route"), "", prefs, PreferenceKeys.ROUTE_LIMIT_SIZE, 50, 250)
    }
    SGroup(L.t("Map buttons"), footer = L.t("Map options is always there. Overview shows the whole route for a few seconds, then goes back to following you")) {
        val hidden = prefs.s(PreferenceKeys.RAIL_HIDDEN, "overview").split(",").filter { it.isNotBlank() }
        STiles { listOf("compass" to L.t("Compass"), "report" to L.t("Report"), "sound" to L.t("Sound (while navigating)"), "routes" to L.t("Other routes (while navigating)"),
            "clean" to L.t("Clean view (while navigating)"), "overview" to L.t("Overview (while navigating)")).forEach { (id, name) ->
            val on = id !in hidden
            val set = { v: Boolean -> prefs.put(PreferenceKeys.RAIL_HIDDEN, (if (v) hidden - id else (hidden + id).distinct()).joinToString(",").ifEmpty { "none" }) }
            STile(name, on, null, null, set)
        } }
    }
}

// ------------------------------------------------------------------ Your arrow & route line

/** Your arrow on a bit of map, in the colours the map has now. */
@Composable
private fun ArrowSample(engine: NavEngine, shape: String, edge: String) {
    val land = engine.map.landInk()
    val pic = remember(shape, edge, land) { com.headunit.launcher.ArrowArt.picture(shape, edge.toFloatOrNull() ?: 15f, land, 330).asImageBitmap() }
    val ground = androidx.compose.ui.graphics.Color(android.graphics.Color.parseColor(land))
    val route = LocalVw.current.accent
    val road = if (ground.luminance() < 0.4f) androidx.compose.ui.graphics.Color.White.copy(alpha = 0.13f) else androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.12f)
    Box(Modifier.fillMaxSize().background(ground), contentAlignment = Alignment.Center) {
        androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val u = 1.dp.toPx()
            fun line(color: androidx.compose.ui.graphics.Color, wide: Float, vararg p: Pair<Float, Float>) = drawPath(androidx.compose.ui.graphics.Path().apply { moveTo(p[0].first * w, p[0].second * h); for (q in p.drop(1)) lineTo(q.first * w, q.second * h) }, color,
                style = androidx.compose.ui.graphics.drawscope.Stroke(wide * u, cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            line(road, 9f, -0.05f to 0.42f, 1.05f to 0.36f); line(road, 9f, 0.5f to 0.78f, 1.05f to 0.8f)
            line(route, 17f, 0.5f to 1.1f, 0.5f to 0.36f, 0.8f to 0.18f, 0.82f to -0.1f)
        }
        androidx.compose.foundation.Image(pic, null, Modifier.size(118.dp))
    }
}

@Composable
private fun ArrowSection(prefs: Prefs, engine: NavEngine) {
    CompositionLocalProvider(LocalFork provides true) {
        SGroup("M3E Maps") {
            val on = prefs.locatorStyle() == "m3e"
            val shape = prefs.s(PreferenceKeys.ARROW_SHAPE, "a"); val edge = prefs.s(PreferenceKeys.ARROW_EDGE, "15")
            val room = SampleSize(126, 126, 150, 150)
            SDesigns(L.t("Arrow shape"), null, listOf("a" to L.t("Classic"), "b" to L.t("Round"), "c" to L.t("Two halves")), if (on) shape else "", room,
                { prefs.put(PreferenceKeys.ARROW_SHAPE, it); prefs.put(PreferenceKeys.LOCATOR, "m3e") }) { ArrowSample(engine, it, edge) }
            SDesigns(L.t("Line round the arrow"), null, listOf("8" to L.t("Thin"), "15" to L.t("Medium"), "23" to L.t("Thick")), if (on) edge else "", room,
                { prefs.put(PreferenceKeys.ARROW_EDGE, it); prefs.put(PreferenceKeys.LOCATOR, "m3e") }) { ArrowSample(engine, shape, it) }
        }
    }
    SGroup(L.t("Your arrow")) {
        SColours(L.t("Arrow colour"), listOf(
            "#F2F2F6" to L.t("White"), "#C2C6D0" to L.t("Silver"), "#8A909C" to L.t("Grey"), "#3E434D" to L.t("Graphite"), "#4C8DFF" to L.t("Blue"), "#6FD0FF" to L.t("Sky blue"),
            "#1FC7A6" to L.t("Teal"), "#3DDC84" to L.t("Green"), "#B5E34A" to L.t("Lime"), "#FFD54A" to L.t("Yellow"), "#FF9A3C" to L.t("Orange"), "#FF4D5E" to L.t("Red"),
            "#FF6FB5" to L.t("Pink"), "#A56BFF" to L.t("Purple"),
        ), prefs.s(PreferenceKeys.ARROW_COLOUR, "#F2F2F6")) { prefs.put(PreferenceKeys.ARROW_COLOUR, it) }
        SSlider(L.t("Arrow size"), prefs.s(PreferenceKeys.ARROW_PERCENT, PreferenceKeys.ARROW_PERCENT_DEFAULT.toString()).toFloatOrNull() ?: PreferenceKeys.ARROW_PERCENT_DEFAULT.toFloat(), 60f..500f, "%", reset = PreferenceKeys.ARROW_PERCENT_DEFAULT.toFloat()) { prefs.put(PreferenceKeys.ARROW_PERCENT, it.toString()) }
        SToggle(prefs, L.t("Headlight beam at night"), PreferenceKeys.BEAM, true, L.t("A soft cone of light on the road ahead of you after dark, while you're moving"))
    }
    SGroup(L.t("Route line")) {
        CompositionLocalProvider(LocalFork provides true) { SChoice(L.t("Route edge"), listOf("dark" to L.t("Darker"), "light" to L.t("Lighter")), prefs.s(PreferenceKeys.ROUTE_EDGE, "dark")) { prefs.put(PreferenceKeys.ROUTE_EDGE, it) } }
        SToggle(prefs, L.t("Turn arrow on the route"), "turnarrows", true, L.t("A white arrow through the next junction or roundabout"))
        SToggle(prefs, L.t("Chevrons along the route"), "routechevrons", true, L.t("Small arrows along the line when zoomed in"))
        SColours(L.t("Route line colour"), listOf(
            "#2A7BE4" to L.t("Blue (default)"), "#E91E8C" to L.t("Pink"), "#FF8A00" to L.t("Orange"), "#1DB954" to L.t("Green"),
            "#8E44AD" to L.t("Purple"), "#E53935" to L.t("Red"), "#F4C542" to L.t("Yellow"), "#FFFFFF" to L.t("White"),
        ), prefs.s(PreferenceKeys.ROUTE_COLOUR, "").ifBlank { "#2A7BE4" }) { prefs.put(PreferenceKeys.ROUTE_COLOUR, if (it == "#2A7BE4") "" else it) }
    }
}

// ------------------------------------------------------------------ Routes

@Composable
private fun RoutesSection(prefs: Prefs, engine: NavEngine) {
    VehicleGroup(prefs, engine.imperial)
    SGroup(L.t("Avoid"), footer = L.t("Changes apply to the next route you plan. \"Avoid this road\" on the map only lasts for that trip.")) {
        SToggle(prefs, L.t("Avoid toll roads"), "avoid_toll", false, if (prefs.b(PreferenceKeys.AVOID_TOLL, false)) L.t("Everywhere") else null)
        // ...or only in some countries: a route that would use a toll road in one of them is planned without toll roads
        if (!prefs.b(PreferenceKeys.AVOID_TOLL, false)) {
            SToggle(prefs, L.t("Offer a route without tolls"), PreferenceKeys.OFFER_NO_TOLL, true, L.t("When the fastest route uses toll roads, also show one without them, with how much longer it takes"))
            val chosen = prefs.s(PreferenceKeys.AVOID_TOLL_COUNTRIES, "").split(',').filter { it.isNotBlank() }.toSet()
            SItem(L.t("Avoid tolls only in"), if (chosen.isEmpty()) L.t("Pick countries: a route that would pay a toll in one of them is planned without toll roads") else L.t("A route that would pay a toll in one of these is planned without toll roads"))
            androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for ((cc, name) in listOf("FR" to L.t("France"), "IT" to L.t("Italy"), "ES" to L.t("Spain"), "PT" to L.t("Portugal"), "AT" to L.t("Austria"), "CH" to L.t("Switzerland"),
                    "SI" to L.t("Slovenia"), "HR" to L.t("Croatia"), "PL" to L.t("Poland"), "CZ" to L.t("Czechia"), "HU" to L.t("Hungary"), "GR" to L.t("Greece"), "IE" to L.t("Ireland"), "NO" to L.t("Norway"), "US" to L.t("USA"))) {
                    Pill(name, cc in chosen, { prefs.put(PreferenceKeys.AVOID_TOLL_COUNTRIES, (if (cc in chosen) chosen - cc else chosen + cc).joinToString(",")) })
                }
            }
        }
        // Never / Always / Short trips (kr-nn #413): "Always" is the old switch, so the car's settings and "avoid motorways" by voice
        // still work as before
        val mwMode = if (prefs.b(PreferenceKeys.AVOID_MOTORWAY, false)) "always" else if (prefs.b(PreferenceKeys.AVOID_MOTORWAY_SHORT, false)) "short" else "never"
        SChoice(L.t("Avoid motorways"), listOf("never" to L.t("Never"), "always" to L.t("Always"), "short" to L.t("Short trips")), mwMode,
            if (mwMode == "short") L.t("Motorways are avoided when where you're going is less than this far away") else null) {
            prefs.put(PreferenceKeys.AVOID_MOTORWAY, it == "always"); prefs.put(PreferenceKeys.AVOID_MOTORWAY_SHORT, it == "short")
        }
        if (mwMode == "short") {
            val steps = if (engine.imperial) listOf(10, 20, 30, 50).map { Math.round(it * 1609.344).toInt() to L.t("{0} miles", it) }
                else listOf(15, 30, 50, 80).map { it * 1000 to "$it km" }
            val now = prefs.i(PreferenceKeys.AVOID_MOTORWAY_UNDER, 32187)
            // (the nearest step, so switching between miles and km still shows one picked)
            val shown = steps.minByOrNull { kotlin.math.abs(it.first - now) }!!.first
            SChoice(L.t("Short trips: under"), steps.map { it.first.toString() to it.second }, shown.toString()) { prefs.put(PreferenceKeys.AVOID_MOTORWAY_UNDER, it.toInt()) }
        }
        SToggle(prefs, L.t("Avoid ferries"), "avoid_ferry", false)
        SToggle(prefs, L.t("Avoid car trains"), PreferenceKeys.AVOID_TRAIN, false, L.t("Trains that carry your car, like the Channel Tunnel shuttle or the Alpine tunnel trains"))
        SToggle(prefs, L.t("Avoid unpaved roads"), "avoid_unpaved", true)
        SToggle(prefs, L.t("Avoid Clean Air Zones and ULEZ"), "avoidzones", false, L.t("A zone you start or finish in can't be avoided"))
        ZonesItem()
    }
    RouteExtras(prefs)
    SGroup(L.t("Choosing a route")) {
        SToggle(prefs, L.t("Eco routes"), "route_eco", false, L.t("Fuel-efficient instead of fastest"))
        SToggle(prefs, L.t("Prefer simpler routes"), "prefer_simple", true, L.t("When a route is only a minute or so slower but has far fewer turns, it's picked first (labelled Simplest). Off always picks the fastest"))
        SToggle(prefs, L.t("Prefer main roads"), PreferenceKeys.PREFER_MAIN_ROADS, false,
            L.t("Keeps to main roads rather than residential streets and lanes, even if it takes a few minutes longer (labelled Main roads). Online, it picks from the routes Mapbox offers; offline car routes favour bigger roads"))
        SToggle(prefs, L.t("Offer faster routes"), "fasterroute", true)
        if (prefs.b(PreferenceKeys.FASTER_ROUTE, true)) SToggle(prefs, L.t("Keep other routes on the map"), "livealts", true, L.t("Grey lines with +/− minutes you can tap any time. Off shows a \"Faster route found\" card instead"))
        SToggle(prefs, L.t("Suggest where you're going"), "predict", true, L.t("With the live journey time, including home and work at your usual times"))
        SToggle(prefs, L.t("Arrive on your side of the road"), PreferenceKeys.ARRIVE_SIDE, true, L.t("The route brings you to the kerb side of where you're going, so you don't have to cross the traffic. Mapbox and offline routes"))
    }
    SGroup(L.t("Starting a route")) {
        SToggle(prefs, L.t("Auto-start route countdown"), PreferenceKeys.AUTO_START_ROUTE, true, L.t("Automatically start navigation when the countdown finishes"))
        if (prefs.b(PreferenceKeys.AUTO_START_ROUTE, true)) SSlider(L.t("Auto-start countdown"), prefs.i(PreferenceKeys.AUTO_START_SECONDS, 10).coerceIn(3, 30).toFloat(), 3f..30f, " s", sub = L.t("How long before navigation starts"), steps = 26, reset = 10f) { prefs.put(PreferenceKeys.AUTO_START_SECONDS, it.coerceIn(3, 30)) }
        SToggle(prefs, L.t("Fly along a new route"), "cinematic", true, L.t("A 3-second 3D fly-through before the overview. Tap the map to skip"))
        SToggle(prefs, L.t("Fly over route button"), "flyover", true, L.t("On the route options: a 3D flight along the whole drive before you set off"))
    }
}

/** Car or lorry; for a lorry its size and weight, which every route is then planned for (see Vehicle). */
@Composable
private fun VehicleGroup(prefs: Prefs, imperial: Boolean) {
    val lorry = prefs.s(PreferenceKeys.VEHICLE, "car") == "lorry"
    SGroup(L.t("Vehicle"), footer = if (lorry) L.t("Used by TomTom and offline routes, and by Mapbox for height, width and weight. Limits come from the map data, so some may be missing: always follow the road signs.") else null) {
        SChoice(L.t("Vehicle"), listOf("car" to L.t("Car"), "lorry" to L.t("Lorry")), if (lorry) "lorry" else "car",
            if (lorry) L.t("Routes avoid low bridges, weight limits and lorry bans for your size") else null) { prefs.put(PreferenceKeys.VEHICLE, it) }
        SToggle(prefs, L.t("Realistic arrival times"), PreferenceKeys.REAL_TIMES, true, L.t("Adds time for roadworks and busy stretches, most on long motorway trips. Off shows the map service's own times"))
        if (prefs.b(PreferenceKeys.REAL_TIMES, true)) {
            fun pct(v: Int) = (if (v > 0) "+" else if (v < 0) "−" else "±") + kotlin.math.abs(v) + " %"
            SStep(L.t("Correction for short trips"), L.t("Up to about {0}", if (imperial) "25 mi" else "40 km"), prefs, PreferenceKeys.REAL_SHORT, 0, -20, 30, 1) { pct(it) }
            SStep(L.t("Correction for long trips"), L.t("From about {0}", if (imperial) "250 mi" else "400 km"), prefs, PreferenceKeys.REAL_LONG, 0, -20, 30, 1) { pct(it) }
        }
        // your top speed for arrival times (vans, lorries, towing), in the units you drive in (GitHub #134)
        run {
            val c = LocalVw.current
            val mph = imperial
            val steps = if (mph) Vehicle.TOP_MPH else Vehicle.TOP_KMH
            val savedUnit = prefs.s(PreferenceKeys.TOP_SPEED_UNIT, "mph")
            val savedV = prefs.i(PreferenceKeys.TOP_SPEED, 0)
            // a value saved in the other unit is shown at the nearest step of this one
            val cur = if (savedV <= 0) 0 else {
                val inUnit = if ((savedUnit == "mph") == mph) savedV.toDouble() else if (mph) savedV / 1.609344 else savedV * 1.609344
                steps.filter { it > 0 }.minByOrNull { kotlin.math.abs(it - inUnit) } ?: 0
            }
            val idx = steps.indexOf(cur).coerceAtLeast(0)
            fun save(v: Int) { prefs.put(PreferenceKeys.TOP_SPEED_UNIT, if (mph) "mph" else "kmh"); prefs.put(PreferenceKeys.TOP_SPEED, v); Vehicle.load(prefs) }
            SItem(L.t("Top speed for arrival times"), L.t("Routes are timed no faster than this: for vans, lorries or towing. Off uses normal road speeds")) {
                SButton("−") { save(steps[(idx - 1).coerceAtLeast(0)]) }
                Text(if (cur == 0) L.t("Off") else "$cur ${if (mph) "mph" else "km/h"}", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.widthIn(min = 92.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                SButton("+") { save(steps[(idx + 1).coerceAtMost(steps.size - 1)]) }
            }
        }
        if (lorry) {
            SStep(L.t("Height"), L.t("Including the load. Low bridges are checked against this"), prefs, PreferenceKeys.LORRY_HEIGHT, 400, 200, 500, 5) { Vehicle.heightText(it, imperial) }
            SStep(L.t("Width"), L.t("Without mirrors"), prefs, PreferenceKeys.LORRY_WIDTH, 255, 180, 300, 5) { String.format(java.util.Locale.US, "%.2f m", it / 100.0) }
            SStep(L.t("Length"), L.t("Tractor and trailer"), prefs, PreferenceKeys.LORRY_LENGTH, 1650, 500, 2500, 50) { String.format(java.util.Locale.US, "%.1f m", it / 100.0) }
            SStep(L.t("Weight"), L.t("Fully loaded"), prefs, PreferenceKeys.LORRY_WEIGHT, 440, 35, 600, 5) { tonnes(it) }
            SStep(L.t("Axle weight"), L.t("Heaviest axle"), prefs, PreferenceKeys.LORRY_AXLE, 115, 50, 200, 5) { tonnes(it) }
            SToggle(prefs, L.t("Hazardous goods"), PreferenceKeys.LORRY_HAZMAT, false, L.t("Avoids tunnels and roads closed to hazardous loads"))
        }
    }
}

private fun tonnes(t10: Int): String = if (t10 % 10 == 0) "${t10 / 10} t" else String.format(java.util.Locale.US, "%.1f t", t10 / 10.0)

/** A percentage with a slider ([min] to [max], in steps of 10), and Reset back to [def]. Saved when you let go. */
@Composable
internal fun SPercent(title: String, sub: String, prefs: Prefs, key: String, min: Int, max: Int, def: Int = 100, scale: Int = 100) {
    val c = LocalVw.current
    val saved = prefs.i(key, def).coerceIn(min, max)
    // ([scale]: the stored number that is shown as 100%: Night brightness stores 80 for 100%, so the figures shown and the slider
    // are in those percentages and the stored value is worked back from them)
    val dMin = if (scale == 100) min else kotlin.math.ceil(min * 100.0 / scale / 10.0).toInt() * 10
    val dMax = if (scale == 100) max else kotlin.math.floor(max * 100.0 / scale / 10.0).toInt() * 10
    val shown = if (scale == 100) saved.toFloat() else (saved * 100f / scale).coerceIn(dMin.toFloat(), dMax.toFloat())
    var v by remember(key, saved) { mutableStateOf(shown) }
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val held = src.held()
    Segment { Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        SItem(title, sub.ifBlank { null }) {
            if (saved != def) SButton(L.t("Reset")) { prefs.put(key, def) }
            SliderFigure("${v.roundToInt()}%", held)
        }
        ThickSlider(v, dMin.toFloat()..dMax.toFloat(), ((dMax - dMin) / 10 - 1).coerceAtLeast(0), src, { v = (it / 10f).roundToInt() * 10f }) {
            prefs.put(key, (if (scale == 100) v.roundToInt() else (v * scale / 100f).roundToInt()).coerceIn(min, max))
        }
    } }
}

/** A number set with − and + (a lorry's measurements): [show] turns the stored value into what's shown. */
@Composable
private fun SStep(title: String, sub: String, prefs: Prefs, key: String, def: Int, min: Int, max: Int, by: Int, show: (Int) -> String) {
    val c = LocalVw.current
    val v = prefs.i(key, def).coerceIn(min, max)
    SItem(title, sub) {
        SButton("−") { prefs.put(key, (v - by).coerceAtLeast(min)) }
        Text(show(v), color = c.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.widthIn(min = 92.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        SButton("+") { prefs.put(key, (v + by).coerceAtMost(max)) }
    }
}

// ------------------------------------------------------------------ Turn card & lanes

@Composable
private fun GuidanceSection(prefs: Prefs, engine: NavEngine) {
    val mi = engine.imperial
    SGroup(L.t("Turn card")) {
        SChoice(L.t("Turn card colour"), listOf("blue" to L.t("Blue"), "green" to L.t("Green"), "black" to L.t("Black"), "grey" to L.t("Dark grey"), "navy" to L.t("Navy"), "purple" to L.t("Purple"), "signs" to L.t("Match road signs")),
            prefs.turnCardColour(),
            if (prefs.turnCardColour() == "signs") L.t("The card takes the colour of the road signs where you're driving: motorway colour on motorways, the usual colour elsewhere")
            else L.t("The colour behind the next turn. The writing stays white"), wrap = true) { prefs.put(PreferenceKeys.TURN_CARD_COLOUR, it) }
        SToggle(prefs, L.t("Road signs on the turn card"), "uksigns", true)
        SToggle(prefs, L.t("Living turn card"), "livecard", true, L.t("Grows and glows as the turn gets close"))
        SChoice(L.t("Next turn on the turn card"), listOf("close" to L.t("When close"), "always" to L.t("Always"), "off" to L.t("Off")), prefs.s(PreferenceKeys.THEN_MODE, "close"),
            when (prefs.s(PreferenceKeys.THEN_MODE, "close")) { "close" -> L.t("Only when the turn after comes straight after (within about 15 seconds)"); "always" -> L.t("The turn after the next one, all the time"); else -> null }) { prefs.put(PreferenceKeys.THEN_MODE, it) }
        if (prefs.s(PreferenceKeys.THEN_MODE, "close") != "off") SChoice(L.t("Shown as"), listOf("row" to L.t("A line under the card"), "icon" to L.t("A small arrow")), prefs.s(PreferenceKeys.THEN_STYLE, "row")) { prefs.put(PreferenceKeys.THEN_STYLE, it) }
    }
    SGroup(L.t("Junctions")) {
        SToggle(prefs, L.t("Junction pictures"), PreferenceKeys.JUNCTION_PICS, false, L.t("Mapbox's pictures of motorway junctions, with the lanes to use, in the last kilometre. Only where Mapbox has them, and only for Mapbox accounts it offers them to: if none ever show, yours doesn't have them"))
        SToggle(prefs, L.t("Close road view"), PreferenceKeys.CLOSE_VIEW, false, L.t("Keeps the map close behind you with the lane markings showing, not just near junctions. It eases back out a little at motorway speeds so you can still see ahead"))
    }
    SGroup(L.t("Trip card")) {
        SToggle(prefs, L.t("Route bar on the trip card"), "routebar", true, L.t("Traffic, cameras, services and stops, with your progress"))
        SToggle(prefs, L.t("Next services card"), "servicescard", true)
        SToggle(prefs, L.t("Hazard radar"), "hazardradar", false, (if (mi) L.t("The next 2 miles") else L.t("The next 3 km")) + L.t(": bends, crossings, schools, bumps, cameras and checks"))
    }
    // (the upright screen: a phone held upright, a tablet, a foldable opened out)
    SGroup(L.t("On an upright screen"), footer = L.t("The trip sheet is kept slim to leave the map clear: pull it up for the rest. These keep parts of it showing all the time.")) {
        if (prefs.s(PreferenceKeys.TRIP_BAR, "compact") == "original") CompositionLocalProvider(LocalFork provides true) { SToggle(prefs, L.t("Full-size route bar"), PreferenceKeys.SHEET_BAR_FULL, false) }
        SToggle(prefs, L.t("Always show the next stop"), PreferenceKeys.SHEET_NEXT_STOP, false)
        SToggle(prefs, L.t("Always show services and weather"), PreferenceKeys.SHEET_CHIPS, false)
        SToggle(prefs, L.t("Always show fuel cost"), PreferenceKeys.SHEET_FUEL, false)
        SToggle(prefs, L.t("Map buttons within reach"), PreferenceKeys.RAIL_REACH, false, L.t("At the bottom right, above the speed. Off keeps them at the top. Short screens fold the less used ones under a More button"))
        SToggle(prefs, L.t("Show every notice"), PreferenceKeys.SHEET_ALL_NOTICES, false, L.t("On the folded home sheet: the planned trip, parked car, when to leave, weather and fuel, offline map and updates, instead of the two most important and a line saying how many more"))
        SToggle(prefs, L.t("Search bar at the bottom"), PreferenceKeys.SEARCH_BOTTOM, true, L.t("Just above the home sheet, within reach, with the results above it and the keyboard under it. Off keeps it at the top"))
    }
    SGroup(L.t("Arriving")) {
        SToggle(prefs, L.t("Arrival moment"), "arrivalfx", true, L.t("The camera swoops to your destination and shows the nearest parking"))
        SToggle(prefs, L.t("Light up your destination"), PreferenceKeys.ARRIVAL_PLACE, true, L.t("On arrival the building glows, its entrance is marked and a dotted line shows the walk from the parking"))
        SToggle(prefs, L.t("Parking near your destination"), "parkprompt", true, (if (mi) L.t("About a mile") else L.t("About 1.5 km")) + L.t(" before you arrive, car parks close by with the walk from each"))
        SToggle(prefs, L.t("Route back"), "routeback", true, L.t("On the arrival card: one tap for the way back to where you started"))
    }
    SGroup(L.t("Other screens")) {
        SToggle(prefs, L.t("Next turn in the notification"), PreferenceKeys.TURN_NOTIF, true, L.t("The arrow, distance and road in Horizon Nav's notification while you navigate, for car launchers, watches and other screens that show navigation notifications"))
        if (android.os.Build.VERSION.SDK_INT >= 36) CompositionLocalProvider(LocalFork provides true) {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            // (looked at again every two seconds while this is on screen)
            val state by androidx.compose.runtime.produceState("") { while (true) { value = com.headunit.launcher.LiveNav.state(ctx); kotlinx.coroutines.delay(2000) } }
            SItem("Live Update", state, onClick = { com.headunit.launcher.LiveNav.openSettings(ctx) })
        }
    }
}


/** What the app knows about clean air zones, with a button to download them again. */
@Composable
private fun ZonesItem() {
    val ctx = LocalContext.current
    val sc = rememberCoroutineScope()
    var st by remember { mutableStateOf(Zones.all(ctx).let { z -> if (z.isEmpty()) L.t("Not downloaded yet") else "${z.size} zones: " + z.joinToString(", ") { it.name }.take(140) }) }
    var busy by remember { mutableStateOf(false) }
    SItem(L.t("Clean air zones on this unit"), st) {
        SButton(if (busy) L.t("Updating…") else L.t("Update")) {
            if (!busy) { busy = true; sc.launch { withContext(Dispatchers.IO) { Zones.fetch(ctx) }; st = Zones.status; busy = false } }
        }
    }
}

// ------------------------------------------------------------------ Alerts

@Composable
private fun AlertsSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("Speed")) {
        SToggle(prefs, L.t("Weather advice"), PreferenceKeys.WXADVICE, true)
        SToggle(prefs, L.t("Warn when over the limit"), "speedwarn", true)
        if (prefs.b(PreferenceKeys.SPEEDWARN, true)) SChoice(L.t("Warn when over by"), listOf("0", "5", "10").map { it to it + if (engine.imperial) " mph" else " km/h" }, prefs.s(PreferenceKeys.TRAFFIC_WARNING, "5")) { prefs.put(PreferenceKeys.TRAFFIC_WARNING, it) }
        SToggle(prefs, L.t("Flash the sign when over"), PreferenceKeys.FLASH_OVER, true, L.t("The speed limit sign flashes while you're over by more than this"))
        if (prefs.b(PreferenceKeys.FLASH_OVER, true)) {
            val pct = prefs.b(PreferenceKeys.FLASH_PCT, false)
            val unit = if (pct) "%" else if (engine.imperial) " mph" else " km/h"
            SChoice(L.t("Measure as"), listOf("speed" to (if (engine.imperial) "mph" else "km/h"), "pct" to L.t("% of the limit")), if (pct) "pct" else "speed") { prefs.put(PreferenceKeys.FLASH_PCT, it == "pct") }
            SChoice(L.t("In towns"), listOf("5", "10", "15", "20").map { it to it + unit }, prefs.s(PreferenceKeys.FLASH_TOWN, "10"),
                L.t("Limits up to 60 km/h (40 mph)")) { prefs.put(PreferenceKeys.FLASH_TOWN, it) }
            SChoice(L.t("Outside towns"), listOf("5", "10", "15", "20").map { it to it + unit }, prefs.s(PreferenceKeys.FLASH_OUT, "15")) { prefs.put(PreferenceKeys.FLASH_OUT, it) }
        }
        SToggle(prefs, L.t("Speed limit sounds"), PreferenceKeys.LIMIT_SOUNDS, true, L.t("The beep when you go over the limit and the beep or voice when it changes. Off keeps them quiet while cameras, hazards and other alerts still sound"))
        SToggle(prefs, L.t("Say \"Slow down\""), PreferenceKeys.SAY_SLOW_DOWN, false, L.t("The words \"Slow down\" after the beep when you go over the limit, instead of a beep alone"))
        SChoice(L.t("Speed alert sound"), listOf("double" to L.t("Double beep"), "siren" to L.t("Siren"), "buzz" to L.t("Low buzz")), prefs.s(PreferenceKeys.SPEED_ALERT_SOUND, "double"),
            L.t("The sound for going over the limit or the top speed, so it can't be mistaken for the camera and hazard beeps")) { prefs.put(PreferenceKeys.SPEED_ALERT_SOUND, it); engine.testSpeedAlert(it) }
        SToggle(prefs, L.t("Speed alert in the background"), PreferenceKeys.BG_SPEED_ALERT, false, L.t("Keeps the speed alert going while another app is in front, even with no route. Uses more battery and shows a notification"))
        SChoice(L.t("Top speed alert"), (if (engine.imperial) listOf("0", "60", "70", "80", "90") else listOf("0", "90", "100", "110", "120", "130", "140")).map { it to (if (it == "0") L.t("Off") else it + if (engine.imperial) " mph" else " km/h") },
            prefs.s(PreferenceKeys.ALERT_TOP_SPEED, "0"), L.t("A beep when you reach this speed, whatever the limit is")) { prefs.put(PreferenceKeys.ALERT_TOP_SPEED, it) }
        if (prefs.s(PreferenceKeys.ALERT_TOP_SPEED, "0") != "0") SToggle(prefs, L.t("Say \"Slow down\" at top speed"), PreferenceKeys.SAY_TOP_SPEED, true,
            L.t("Speak \"Slow down\" only when you reach your chosen top speed, not whenever you go over a road's speed limit"))
        SToggle(prefs, L.t("Say when the limit changes"), "limitchange", true, L.t("Not said in Warnings only mode, and not again when the limit goes back to the one you just left within a short stretch"))
        if (prefs.b(PreferenceKeys.LIMITCHANGE, true)) SToggle(prefs, L.t("Also when it goes up"), PreferenceKeys.LIMIT_UP_TOO, false, L.t("Off, a new limit is only said when it's lower than the one before"))
        if (prefs.b(PreferenceKeys.LIMITCHANGE, true)) SChoice(L.t("How"), listOf("both" to L.t("Chime and voice"), "voice" to L.t("Voice only"), "chime" to L.t("Chime only")),
            prefs.s(PreferenceKeys.LIMITCHANGE_HOW, "voice")) { prefs.put(PreferenceKeys.LIMITCHANGE_HOW, it) }
        if (prefs.b(PreferenceKeys.LIMITCHANGE, true)) SToggle(prefs, L.t("Pop-up when the limit changes"), PreferenceKeys.LIMIT_POPUP, false, L.t("The banner with the new limit. Off leaves just the sign by your speedometer, which pulses, and the sign on the route ahead"))
        SToggle(prefs, L.t("Upcoming speed limits"), PreferenceKeys.NEXT_LIMIT, true, L.t("The next limit on your route, as a sign on the map where it changes and a small one by your limit sign with how far it is, from about half a mile away"))
        SToggle(prefs, L.t("Show estimated limits"), "limitest", false, L.t("Where no limit is mapped, show the usual one for that kind of road (greyed out). Off shows no sign instead of a guess"))
    }
    SGroup(L.t("Cameras")) {
        SToggle(prefs, L.t("Speed cameras"), "cameras", true, L.t("Spoken and on-screen warnings as you come up to one"), sign = "camera")
        // (how they're warned about: jvetsuypens, #436)
        if (prefs.b(PreferenceKeys.CAMERA_WARNINGS, true)) SChoice(L.t("How"), listOf("both" to L.t("Chime and voice"), "voice" to L.t("Voice only"), "chime" to L.t("Chime only"), "silent" to L.t("Screen only")),
            prefs.s(PreferenceKeys.CAM_HOW, "both")) { prefs.put(PreferenceKeys.CAM_HOW, it) }
        if (prefs.b(PreferenceKeys.CAMERA_WARNINGS, true)) SToggle(prefs, L.t("Camera pop-up"), PreferenceKeys.CAM_POPUP, true, L.t("The banner on screen as you come up to one. The camera badge on the map shows either way"))
        if (prefs.b(PreferenceKeys.CAMERA_WARNINGS, true)) SToggle(prefs, L.t("Off where they're banned"), "cambanobey", true, L.t("France, Germany and Switzerland don't allow camera warnings, so they switch off there by themselves"))
        SToggle(prefs, L.t("Average speed checks"), "avgzones", true, L.t("Shows your average against the limit"), sign = "avg")
    }
    SGroup(L.t("Hazards"), footer = L.t("Speed bumps, schools, level crossings and fords come from OpenStreetMap, so some may be missing.")) {
        STiles {
SToggle(prefs, L.t("Other warnings as pop-ups"), PreferenceKeys.ALL_POPUPS, false, L.t("Schools, speed bumps, average speed checks, weather and the rest. Off, only speed cameras, sharp bends and traffic jams pop up"))
        SToggle(prefs, L.t("Roadworks and incidents"), "incidents", true)
        if (prefs.b("incidents", true)) SToggle(prefs, L.t("Roadworks warnings"), "roadworkswarn", true, L.t("Turn off to stop the warning line and voice for roadworks. Accidents and closures still warn"))
        if (prefs.b("incidents", true)) SToggle(prefs, L.t("Police warnings"), PreferenceKeys.POLICE_WARN, true, L.t("Turn off to stop the warning line and voice for police directing traffic. They stay on the map"))
        SToggle(prefs, L.t("Wrong-way warning"), "wrongway", true, L.t("If you turn the wrong way into a one-way street"), sign = "wrongway")
        SToggle(prefs, L.t("Speed bumps"), "bumps", true, sign = "bump")
        SToggle(prefs, L.t("Sharp bends"), PreferenceKeys.BEND_WARN, true, L.t("Bends that need slowing for are striped yellow on the route, with a warning and a comfortable speed before each"), sign = "bend")
        SToggle(prefs, L.t("Schools at school-run times"), "schools", true, sign = "school")
        SToggle(prefs, L.t("Level crossings and fords"), "railford", true, L.t("A warning sign and a spoken warning for level crossings and fords on your route"), sign = "rail")
        }
    }
    SGroup(L.t("Zones and reminders")) {
        STiles {
SToggle(prefs, L.t("Clean Air Zones and ULEZ"), "zonewarn", true)
        SToggle(prefs, L.t("Break reminder after 2 hours"), "breakremind", true)
        }
    }
    SharedReportsSettings(prefs, engine)
    SGroup(L.t("Your reports"), footer = L.t(if (com.headunit.launcher.SharedReportSync.available) "Make a report with the orange Report button on the map. Reports fade after a few hours." else "Make a report with the orange Report button on the map. Reports stay on this unit and fade after a few hours.")) {
        SToggle(prefs, L.t("Warn about reports ahead"), "policealerts", true)
        SItem(L.t("Reports still active"), "${engine.reportsActive().size}") { SButton(L.t("Clear"), danger = true) { engine.clearReports() } }
    }
}

// ------------------------------------------------------------------ Sound & voice

@Composable
private fun SoundSection(prefs: Prefs, engine: NavEngine) {
    val ctx = LocalContext.current
    SGroup(L.t("Directions")) {
        SChoice(L.t("Spoken guidance"), listOf("0" to L.t("All"), "1" to L.t("Alerts only"), "2" to L.t("Off")), engine.soundMode.toString(),
            L.t("Alerts only skips turn-by-turn but still speaks cameras, limits and hazards")) { prefs.put(PreferenceKeys.SOUND_MODE, it.toInt()) }
        if (!engine.isCar) SToggle(prefs, L.t("Walking and cycling directions"), PreferenceKeys.WALK_VOICE, true, L.t("The voice says each turn as you come to it on a walk or a ride"))
        SToggle(prefs, L.t("Say road names"), PreferenceKeys.VOICE_ROADS, true, L.t("Off gives just the direction: \"In 200 metres, turn left\", without the road or the places on the signs"))
        SToggle(prefs, L.t("Landmarks in directions"), PreferenceKeys.LANDMARK_DIRS, true, L.t("\"At the traffic lights, turn right\" in place of the distance when the turn is at the lights or a stop sign, on the turn card and in the voice"))
        SToggle(prefs, L.t("Smarter directions"), "smartvoice", true, L.t("Junction numbers and sign destinations, the next move when it comes straight after, and fewer early prompts on roads you drive a lot"))
    }
    SGroup(L.t("Voice and volume")) {
        SSlider(L.t("Chime volume"), prefs.i(PreferenceKeys.CHIME_VOL, 70).coerceIn(5, 100).toFloat(), 5f..100f, "%",
            sub = L.t("The beeps for speeding, limit changes and cameras, compared with the voice. Your head unit's volume, turned while it speaks, changes both"),
            reset = 70f) { prefs.put(PreferenceKeys.CHIME_VOL, it.toInt()); engine.testChime() }
        SSlider(L.t("Voice boost"), prefs.i(PreferenceKeys.VOICE_GAIN, 0).coerceIn(0, 18).toFloat(), 0f..18f, " dB",
            sub = L.t("Makes the spoken directions louder than the music. Very high settings can sound distorted, so turn it up a little at a time. It plays the voice like the chimes, so moving it up turns that switch on"),
            steps = 17, reset = 0f) {
            prefs.put(PreferenceKeys.VOICE_GAIN, it)
            if (it > 0) prefs.put(PreferenceKeys.VOICE_VIA_APP, true)
            engine.testVoice()
        }
        SItem(L.t("Voice and language"), L.t("Uses the system text-to-speech voice")) { SButton(L.t("Open")) { openSystemSettings(ctx, "com.android.settings.TTS_SETTINGS") } }
        SItem(L.t("Volume")) { SButton(L.t("Open")) { openSystemSettings(ctx, Settings.ACTION_SOUND_SETTINGS) } }
    }
    SGroup(L.t("Voice not working?")) {
        SChoice(L.t("Voice channel"), listOf("nav" to L.t("Navigation"), "media" to L.t("Media"), "notif" to L.t("Notification"), "alarm" to L.t("Alarm"), "ring" to L.t("Ringtone")), prefs.s(PreferenceKeys.VOICE_CHANNEL, "nav"),
            L.t("If you hear the beeps but not the spoken directions, choose Media: some head units don't play the navigation channel. If the voice shares the music's volume, try Notification, Alarm or Ringtone (some units call one of these Broadcast)"), wrap = true) { prefs.put(PreferenceKeys.VOICE_CHANNEL, it) }
        if (android.os.Build.VERSION.SDK_INT >= 28 && !engine.isCar) SChoice(L.t("Voice comes out of"), listOf("auto" to L.t("Automatic"), "phone" to L.t("Phone speaker")), prefs.s(PreferenceKeys.VOICE_OUT, "auto"),
            L.t("Phone speaker keeps the directions and chimes on the phone while music plays over Bluetooth. Not for Android Auto, which uses the car's speakers")) { prefs.put(PreferenceKeys.VOICE_OUT, it) }
        SToggle(prefs, L.t("Pause the music for the voice"), PreferenceKeys.VOICE_PAUSES_MUSIC, false, L.t("Stops the music while the directions are spoken and carries on after, instead of just lowering it. For when lowering isn't enough: how far the music drops is up to your music app"))
        SToggle(prefs, L.t("Play the voice like the chimes"), PreferenceKeys.VOICE_VIA_APP, false, L.t("Turn on if the music is lowered for the beeps but not for the spoken directions: some head units only lower it for sound the app plays itself"))
    }
}


// ------------------------------------------------------------------ Places & trips

@Composable
private fun PlaceItem(label: String, p: Place?, onChange: () -> Unit, onClear: () -> Unit) {
    SItem(label, p?.let { it.name + (if (it.sub.isNotBlank()) ", " + it.sub else "") } ?: L.t("Not set")) {
        SButton(if (p != null) L.t("Change") else L.t("Set"), primary = true, onClick = onChange)
        if (p != null) SButton(L.t("Clear"), danger = true, onClick = onClear)
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun PlacesSection(engine: NavEngine) {
    val pl = engine.places
    val importContext = LocalContext.current
    var settingSlot by remember { mutableStateOf<String?>(null) }
    // (read again whenever the saved places change, so a change shows straight away)
    val slotsRaw = engine.prefs.s(PreferenceKeys.PLACE_HOME, "") + engine.prefs.s("place_work", "")
    SGroup(L.t("Saved places"), footer = L.t("Home and Work can also be set from the pills under the search bar, or the house or briefcase on the route options.")) {
        PlaceItem(L.t("Home"), remember(slotsRaw) { pl.slot("home") }, { settingSlot = "home" }) { pl.clearSlot("home") }
        PlaceItem(L.t("Work"), remember(slotsRaw) { pl.slot("work") }, { settingSlot = "work" }) { pl.clearSlot("work") }
    }
    settingSlot?.let { s -> AddPlaceDialog(engine, null, slot = s) { settingSlot = null } }
    // your own labelled places: rename, reorder or remove
    val raw = engine.prefs.s(PreferenceKeys.PLACES_CUSTOM, "")
    val mine = remember(raw) { pl.customs() }
    var renaming by remember { mutableStateOf<String?>(null) }
    var adding by remember { mutableStateOf(false) }
    // (filed in groups if you like, GitHub #138: a group folds open to its places; each place has a Group button)
    var grouping by remember { mutableStateOf<String?>(null) }
    var openGroups by remember { mutableStateOf(setOf<String>()) }
    var renamingGroup by remember { mutableStateOf<String?>(null) }
    val groups = remember(raw) { pl.groups() }
    var importingGoogle by remember { mutableStateOf(false) }
    // where imported places go: "none" (straight into Your places), "google" (a Google Maps folder) or "named" (a folder of your choice)
    var importInto by rememberSaveable { mutableStateOf("google") }
    var importFolder by rememberSaveable { mutableStateOf("") }
    val googleMapsPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) {
            importingGoogle = false
        } else {
            val folder = when (importInto) { "none" -> ""; "named" -> importFolder.trim(); else -> L.t("Google Maps") }
            Thread {
                val outcome = try {
                    val json = importContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                    val places = com.headunit.launcher.GoogleMapsImport.parse(json)
                    // (not starred, so 50 imported places don't fill the row next to Home and Work: GitHub #261)
                    if (places.isEmpty()) null else pl.importToPlaces(places, folder)
                } catch (_: Throwable) { null }
                android.os.Handler(android.os.Looper.getMainLooper()).post {
                    importingGoogle = false
                    if (outcome == null) engine.toast(L.t("No saved places found in that file"), 3500)
                    else engine.toast(L.t("Imported {0} into Your places · already saved {1}", outcome.first, outcome.second), 5000)
                }
            }.start()
        }
    }
    SGroup(L.t("Your places"), footer = L.t("The starred ones show next to Home and Work under the search bar; tap a star to change it. All of them are in search and the Your places shortcut.")) {
        if (mine.isEmpty()) SNote(L.t("No places of your own yet."))
        @Composable
        fun placeRow(i: Int, lp: com.headunit.launcher.LabeledPlace, indent: Boolean) {
            val ind = if (indent) Modifier.padding(start = 18.dp) else Modifier
            Column(ind) {
                if (renaming == lp.label) {
                    var t by remember(lp.label) { mutableStateOf(lp.label) }
                    SItem(L.t("Rename {0}", lp.label)) {
                        SField(t, { t = it.take(24) }, width = 220.dp)
                        SButton(L.t("Save"), primary = true) { pl.renameCustom(lp.label, t); renaming = null }
                    }
                } else Row(verticalAlignment = Alignment.CenterVertically) {
                    // the star: shown next to Home and Work (yellow) or not (grey)
                    Icon(if (lp.pinned) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        if (lp.pinned) L.t("Shown next to Home and Work") else L.t("Not shown next to Home and Work"),
                        tint = if (lp.pinned) Color(0xFFFFC928) else LocalVw.current.sub,
                        modifier = Modifier.size(40.dp).clip(CircleShape).clickable { pl.setPinned(lp.label, !lp.pinned) }.padding(8.dp))
                    Box(Modifier.weight(1f)) { SItem(lp.label, lp.place.name + if (lp.place.sub.isNotBlank()) ", " + lp.place.sub else "") {
                    if (i > 0) SButton("↑") { pl.moveCustom(lp.label, -1) }
                    SButton(L.t("Group")) { grouping = if (grouping == lp.label) null else lp.label }
                    SButton(L.t("Rename")) { renaming = lp.label }
                    SButton(L.t("Remove"), danger = true) { pl.removeCustom(lp.label) }
                } }
                }
                if (grouping == lp.label) {
                    var newName by remember(lp.label) { mutableStateOf("") }
                    androidx.compose.foundation.layout.FlowRow(
                        Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        for (g in groups) if (g != lp.group) SButton(g) { pl.setGroup(lp.label, g); grouping = null; openGroups = openGroups + g }
                        SField(newName, { newName = it.take(24) }, placeholder = L.t("New group"), width = 180.dp)
                        if (newName.isNotBlank()) SButton(L.t("Add"), primary = true) { pl.setGroup(lp.label, newName); openGroups = openGroups + newName.trim(); grouping = null }
                        if (lp.group.isNotBlank()) SButton(L.t("No group")) { pl.setGroup(lp.label, ""); grouping = null }
                        SButton(L.t("Cancel")) { grouping = null }
                    }
                }
            }
        }
        // the groups first, each folding open; then the places in no group
        for (g in groups) {
            val inG = mine.withIndex().filter { it.value.group == g }
            val open = g in openGroups
            if (renamingGroup == g) {
                var t by remember(g) { mutableStateOf(g) }
                SItem(L.t("Rename {0}", g)) {
                    SField(t, { t = it.take(24) }, width = 220.dp)
                    SButton(L.t("Save"), primary = true) { pl.renameGroup(g, t); if (open) openGroups = openGroups - g + t.trim(); renamingGroup = null }
                }
            } else SItem((if (open) "▾ " else "▸ ") + g, if (inG.size == 1) L.t("1 place") else L.t("{0} places", inG.size),
                onClick = { openGroups = if (open) openGroups - g else openGroups + g }) {
                SButton(L.t("Ungroup")) { pl.ungroup(g); openGroups = openGroups - g }
                SButton(L.t("Rename")) { renamingGroup = g }
            }
            if (open) for ((i, lp) in inG) placeRow(i, lp, true)
        }
        mine.forEachIndexed { i, lp -> if (lp.group.isBlank()) placeRow(i, lp, false) }
        SItem(L.t("Add a place")) { SButton(L.t("Add"), primary = true) { adding = true } }
        SChoice(L.t("Import Google Maps into"), listOf("none" to L.t("Your places"), "google" to L.t("Google Maps folder"), "named" to L.t("A folder I name")), importInto) { importInto = it }
        if (importInto == "named") SItem(L.t("New group")) { SField(importFolder, { importFolder = it.take(24) }, placeholder = L.t("New group"), width = 220.dp) }
        SItem(L.t("Import Google Maps"), L.t("Choose a Saved Places.json file from Google Takeout. The places go where you chose above")) {
            SButton(if (importingGoogle) L.t("Importing…") else L.t("Choose"), primary = true) {
                if (!importingGoogle) {
                    importingGoogle = true
                    try { googleMapsPicker.launch(arrayOf("application/json", "text/plain", "*/*")) }
                    catch (_: Exception) { importingGoogle = false; engine.toast(L.t("No saved places found in that file"), 3500) }
                }
            }
        }
    }
    if (adding) AddPlaceDialog(engine, null) { adding = false }
    val favRaw = engine.prefs.s(PreferenceKeys.PLACES_FAVOURITES, "")
    val storedFavs = remember(favRaw) { pl.favourites() }
    var favSortNearest by rememberSaveable { mutableStateOf(engine.prefs.b("favsortnearest", false)) }
    val hereForFavs = engine.fix?.pos
    val favs = remember(storedFavs, favSortNearest, hereForFavs, L.lang) {
        if (favSortNearest && hereForFavs != null) storedFavs.sortedBy { Geo.dist(hereForFavs, it.pos) }
        else {
            val collator = java.text.Collator.getInstance(L.locale)
            storedFavs.sortedWith { a, b -> collator.compare(a.name, b.name) }
        }
    }
    var renamingFav by remember { mutableStateOf<Place?>(null) }
    var slotFor by remember { mutableStateOf<Place?>(null) }
    SGroup(L.t("Favourites")) {

        if (favs.size > 1) SItem(L.t("Sort favourites")) {
            SButton(L.t("A–Z"), primary = !favSortNearest) { favSortNearest = false; engine.prefs.put("favsortnearest", false) }
            SButton(L.t("Nearest"), primary = favSortNearest) { favSortNearest = true; engine.prefs.put("favsortnearest", true) }
        }
        if (favs.isEmpty()) SNote(L.t("No favourites yet. Tap the star on a destination to add one."))
        favs.forEach { f ->
            when {
                renamingFav == f -> {
                    var t by remember(f) { mutableStateOf(f.name) }
                    SItemStacked(L.t("Rename {0}", f.name)) {
                        SField(t, { t = it.take(40) }, width = 220.dp)
                        SButton(L.t("Save"), primary = true) { pl.renameFavourite(f, t); renamingFav = null }
                    }
                }
                slotFor == f -> SItemStacked(L.t("Make {0}…", f.name)) {
                    SButton(L.t("Home"), primary = true) { pl.setSlot("home", f); slotFor = null; engine.toast(L.t("{0} is now Home", f.name), 2500) }
                    SButton(L.t("Work"), primary = true) { pl.setSlot("work", f); slotFor = null; engine.toast(L.t("{0} is now Work", f.name), 2500) }
                    SButton(L.t("Cancel")) { slotFor = null }
                }
                else -> SItemStacked(f.name, f.sub) {
                    SButton(L.t("Rename")) { renamingFav = f }
                    SButton(L.t("Make Home / Work")) { slotFor = f }
                    SButton(L.t("Move to Your places")) { pl.moveFavouriteToPlaces(f); engine.toast(L.t("{0} moved to Your places", f.name), 2500) }
                    SButton(L.t("Remove"), danger = true) { pl.toggleFavourite(f) }
                }
            }
        }
        // (favourites are best kept short, as they all show next to Home and Work: the rest can go to Your places in one go, GitHub #261)
        if (favs.size > 1) SItem(L.t("Move every favourite to Your places"), L.t("In a Favourites group there, so they leave the row next to Home and Work")) {
            SButton(L.t("Move all")) { val n = pl.moveAllFavouritesToPlaces(L.t("Favourites")); engine.toast(L.t("{0} moved to Your places", n), 2500) }
        }
        if (favs.size > 1) SItem(L.t("Remove every favourite")) { SButton(L.t("Remove all"), danger = true) { pl.clearFavourites() } }
    }
    // (the Home and Work buttons under the search bar, in the app and on Android Auto: each can be left off)
    // everything about the area under the search bar in one place (it was spread over four groups)
    SGroup(L.t("Under the search bar"), footer = L.t("On this screen and on Android Auto. Your Home and Work places are kept either way.")) {
        SToggle(engine.prefs, L.t("Search as a button"), PreferenceKeys.SEARCH_BUTTON, false,
            L.t("With no route, a round search button in the corner instead of the search bar and its buttons, so the arrow sits in the middle. Tap it to search"))
        SToggle(engine.prefs, L.t("Home button"), PreferenceKeys.HOME_BTN, true)
        SToggle(engine.prefs, L.t("Work button"), PreferenceKeys.WORK_BTN, true)
        SToggle(engine.prefs, L.t("Your places next to Home and Work"), PreferenceKeys.ROW_PLACES, true, L.t("Only the starred ones show there"))
        SToggle(engine.prefs, L.t("Recent places under the search bar"), "quicklist", true, L.t("Your saved places are in the row of tiles under the search bar, which ends with Add a place"))
    }
    ShortcutsGroup(engine)
    SGroup(L.t("History"), footer = L.t("Swipe a place sideways on the Saved & recent list to take it off.")) {
        SItem(L.t("Recent destinations"), L.t("{0} recent, plus places remembered for searching without signal", pl.recents().size)) {
            SButton(L.t("Clear"), danger = true) { pl.clearHistory(); engine.habits.clear(); engine.toast(L.t("History cleared"), 2000) }
        }
    }
    TripsGroup(engine)
}

@Composable
private fun TripsGroup(engine: NavEngine) {
    var shown by remember { mutableStateOf(engine.trips.all()) }
    val fmt = com.headunit.launcher.Clock.format("EEE d MMM, ")
    val k = if (engine.imperial) 2.23694 else 3.6
    val unit = if (engine.imperial) "mph" else "km/h"
    // the road of each of the last 8 trips is kept: 1 = can be saved as one of your routes, 2 = has been (#468)
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val uiScope = androidx.compose.runtime.rememberCoroutineScope()
    var roads by remember { mutableStateOf<Map<Long, Int>>(emptyMap()) }
    var naming by remember { mutableStateOf<Pair<Trip, String>?>(null) }
    var refresh by remember { mutableStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(shown, refresh) {
        roads = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.headunit.launcher.TripRoutes.state(ctx, shown.take(com.headunit.launcher.TripRoutes.KEEP).map { it.start }) }
    }
    naming?.let { (t, suggested) ->
        SaveMyRouteDialog(suggested, onSave = { n -> naming = null; engine.saveTripRoute(t, n) { refresh++ } }, onClose = { naming = null })
    }
    CompositionLocalProvider(LocalFork provides true) { SGroup("M3E Maps") {
        SItem(L.t("Drives"), L.t("Speed") + " · " + L.t("Minutes") + " · " + L.t("Timeline") + " · " + L.t("Stats")) { SButton(L.t("Open"), primary = true) { engine.drives.show(null) } }
    } }
    SGroup(L.t("Trip log")) {
        if (shown.isEmpty()) SNote(L.t("No trips yet. Every drive is recorded here when you park."))
        else SItem("${shown.size} trips", Geo.fmtDist(shown.sumOf { it.dist }, engine.imperial) + L.t(" in all")) { SButton(L.t("Clear"), danger = true) { engine.trips.clear(); shown = emptyList() } }
        shown.take(50).forEach { t ->
            val mins = ((t.end - t.start) / 60000L).toInt()
            SItem(
                fmt.format(java.util.Date(t.start)) + (if (t.to.isNotBlank()) " → ${t.to}" else ""),
                L.t("{0} · moving {1} · top {2} {3}", Geo.fmtDur(mins * 60.0), Geo.fmtDur(t.moving.toDouble()), Math.round(t.maxSpeed * k), unit),
            ) { Text(Geo.fmtDist(t.dist, engine.imperial), color = LocalVw.current.text, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
            when (roads[t.start]) {
                1 -> Row(Modifier.padding(bottom = 6.dp)) { SButton(L.t("Save as my route"), primary = true) { uiScope.launch { naming = t to engine.tripRouteName(t) } } }
                2 -> Text(L.t("Saved") + " ✓", color = LocalVw.current.accent, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
            }
        }
    }
}


/** Share your ETA and places sent from other apps (part of Places & trips). */
/** Your own normal zoom when not on a route: a slider from further out to closer, and Reset. */
@Composable
private fun DefaultZoomRow(prefs: Prefs) {
    val c = LocalVw.current
    val saved = (prefs.s(PreferenceKeys.DEFAULT_ZOOM, "-1").toFloatOrNull() ?: -1f).coerceIn(-2f, 2f)
    var v by remember(saved) { mutableStateOf(saved) }
    fun save(x: Float) = prefs.put(PreferenceKeys.DEFAULT_ZOOM, String.format(java.util.Locale.US, "%.2f", x))
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    Segment { Column(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        SItem(L.t("Default zoom"), L.t("When you're not on a route. Auto zoom still pulls out at speed and moves in at junctions, round your setting. Or zoom with + and − on the map and tap \"Make this my default\"")) {
            if (kotlin.math.abs(v + 1f) > 0.01f) SButton(L.t("Reset")) { v = -1f; save(-1f) }
        }
        ThickSlider(v, -2f..2f, 15, src, { v = Math.round(it * 4f) / 4f }) { save(v) }
        Row(Modifier.fillMaxWidth()) {
            Text(L.t("Further out"), color = c.sub, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(L.t("Closer"), color = c.sub, fontSize = 13.sp)
        }
    } }
    SToggle(prefs, L.t("Auto zoom"), PreferenceKeys.AUTO_ZOOM, true, L.t("Zooms out at speed and in at junctions. Off keeps one steady zoom, which + and − still change"))
    SToggle(prefs, L.t("Keep my zoom while driving"), PreferenceKeys.KEEP_ZOOM, false, L.t("Off: the map zooms by itself and goes back after a few seconds. On: the zoom you choose with pinch, + or − stays until you change it. Re-centre only centres the car"))
}

/**
 * Sending places from the phone to the head unit (through a free relay, encrypted with the pairing code). The head unit makes the
 * code; you type it on the phone.
 */
@Composable
private fun PhoneLinkGroup(prefs: Prefs) {
    val code = prefs.s(PreferenceKeys.LINK_CODE, "")
    val role = prefs.s(PreferenceKeys.LINK_ROLE, "")
    var typing by remember { mutableStateOf(false) }
    SGroup(L.t("Send places from your phone"), footer = L.t("Pair once: on the head unit, tap Pair a phone and type its code into Horizon Nav on your phone (in this same place). Then \"Send to car\" on the phone's route screen sends the place to the head unit, which starts it the next time it's on (within 12 hours). Places go through ntfy.sh, a free message relay, scrambled with your code so only your phone and car can read them.")) {
        when {
            code.isNotBlank() && role == "car" -> {
                SItem(L.t("This is the car"), L.t("Paired. Code {0}: type it on another phone to add it too", com.headunit.launcher.CarLink.pretty(code))) {
                    SButton(L.t("Unpair"), danger = true) { prefs.put(PreferenceKeys.LINK_CODE, ""); prefs.put(PreferenceKeys.LINK_ROLE, ""); prefs.put(PreferenceKeys.LINK_LAST, "") }
                }
                val qr = remember(code) { donateQr(com.headunit.launcher.CarLink.pretty(code), 300) }
                if (qr != null) Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Box(Modifier.size(110.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(6.dp)) {
                        androidx.compose.foundation.Image(qr, L.t("The pairing code as a QR code"), Modifier.size(98.dp), filterQuality = androidx.compose.ui.graphics.FilterQuality.None)
                    }
                    Text(com.headunit.launcher.CarLink.pretty(code), color = LocalVw.current.text, fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
            }
            code.isNotBlank() && role == "phone" -> SItem(L.t("This is your phone"), L.t("Paired with your car ({0}). \"Send to car\" is on the route screen, next to Save", com.headunit.launcher.CarLink.pretty(code))) {
                SButton(L.t("Unpair"), danger = true) { prefs.put(PreferenceKeys.LINK_CODE, ""); prefs.put(PreferenceKeys.LINK_ROLE, "") }
            }
            else -> {
                SItem(L.t("On the head unit"), L.t("Makes a code to type on your phone")) {
                    SButton(L.t("Pair a phone"), primary = true) { prefs.put(PreferenceKeys.LINK_CODE, com.headunit.launcher.CarLink.newCode()); prefs.put(PreferenceKeys.LINK_ROLE, "car"); prefs.put(PreferenceKeys.LINK_LAST, "") }
                }
                SItem(L.t("On your phone"), L.t("Type the code the head unit shows")) { SButton(L.t("Enter code")) { typing = true } }
                if (typing) SFieldItem(L.t("Car's code"), "", L.t("Like K7P-4QX-M2D"), placeholder = L.t("K7P-4QX-M2D")) { t ->
                    val ok = com.headunit.launcher.CarLink.clean(t)
                    if (ok != null) { prefs.put(PreferenceKeys.LINK_CODE, ok); prefs.put(PreferenceKeys.LINK_ROLE, "phone"); typing = false }
                }
            }
        }
    }
}

@Composable
private fun SharingGroups(prefs: Prefs) {
    val ctx = LocalContext.current
    val pkg = android.net.Uri.parse("package:" + ctx.packageName)
    SGroup(L.t("Share your ETA"), footer = L.t("The share button on the trip card texts your arrival time and a map link. On a head unit without a SIM it opens your messaging app instead.")) {
        val pickEta = rememberEtaContactPicker(prefs)
        SItem(L.t("Send it to"), prefs.s(PreferenceKeys.ETA_NAME, "").ifBlank { L.t("No one chosen yet") }) {
            SButton(if (prefs.s(PreferenceKeys.ETA_NUMBER, "").isBlank()) L.t("Choose") else L.t("Change")) { pickEta() }
            if (prefs.s(PreferenceKeys.ETA_NUMBER, "").isNotBlank()) SButton(L.t("Clear"), danger = true) { prefs.put(PreferenceKeys.ETA_NUMBER, ""); prefs.put(PreferenceKeys.ETA_NAME, "") }
        }
    }
    SGroup(L.t("Places from other apps"), footer = L.t("Share a place to Horizon Nav from Google Maps, WhatsApp, Contacts or a web page and it plans the route. To open Google Maps links here straight away, tap Open by default and add the links.")) {
        SItem(L.t("Google Maps links")) {
            SButton(L.t("Open by default")) {
                if (android.os.Build.VERSION.SDK_INT >= 31) openSystemSettings(ctx, Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS, pkg)
                else openSystemSettings(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
            }
        }
    }
}

// ------------------------------------------------------------------ Fuel & charging

@Composable
private fun FuelSection(prefs: Prefs, engine: NavEngine) {
    // (kept in the same units inside whichever are shown, miles per kWh and UK miles per gallon, so saved figures don't change)
    val mi = engine.imperial
    fun num(t: String) = t.filter { it.isDigit() || it == '.' }
    fun fmt1(v: Double) = if (v == Math.floor(v)) v.toLong().toString() else String.format(java.util.Locale.US, "%.1f", v)
    val ctx = LocalContext.current
    val sc = rememberCoroutineScope()
    SGroup(L.t("Fuel prices"), footer = L.t("Live prices come from the government's Fuel Finder scheme. It's free: on gov.uk search \"Fuel Finder\", register as an information recipient with a GOV.UK One Login, then paste the client ID and secret here. Without them the fuel list still works, just without prices.")) {
        SChoice(L.t("Your fuel"), listOf("E10" to L.t("Unleaded"), "E5" to L.t("Super"), "B7" to L.t("Diesel"), "E85" to L.t("Bioethanol (E85)"), "LPG" to L.t("LPG (Autogas)"), "EV" to L.t("Electric")), prefs.s(PreferenceKeys.FUEL_TYPE, "E10")) { prefs.put(PreferenceKeys.FUEL_TYPE, it) }
        SToggle(prefs, L.t("Suggest a fuel stop on long trips"), "smartfuel", true, if (prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV") (if (mi) L.t("Over about 95 miles") else L.t("Over about 150 km")) + L.t(", a charging point along the way with the shortest detour") else (if (mi) L.t("Over about 95 miles") else L.t("Over about 150 km")) + L.t(", the best-value station along the way"))
        SFieldItem(L.t("Client ID"), prefs.s(PreferenceKeys.FFID, "")) { prefs.put(PreferenceKeys.FFID, it.trim()) }
        SFieldItem(L.t("Client secret"), prefs.s(PreferenceKeys.FFSECRET, ""), password = true) { prefs.put(PreferenceKeys.FFSECRET, it.trim()) }
        var st by remember { mutableStateOf(FuelFinder.status) }
        // (what's kept on the device, read off the main thread, when nothing has happened yet this session)
        androidx.compose.runtime.LaunchedEffect(Unit) { if (st.isBlank()) st = withContext(Dispatchers.IO) { FuelFinder.savedStatus(ctx) } }
        var busy by remember { mutableStateOf(false) }
        SItem(L.t("Prices"), st.ifBlank { if (FuelFinder.configured(prefs)) L.t("Not downloaded yet") else L.t("Add your details first") }) {
            SButton(if (busy) L.t("Updating…") else L.t("Update now"), primary = true) {
                if (!busy && FuelFinder.configured(prefs)) {
                    busy = true; st = L.t("Downloading stations and prices (the first time takes a minute)…")
                    sc.launch {
                        try { withContext(Dispatchers.IO) { FuelFinder.refresh(ctx, prefs, force = true) } } catch (e: Exception) { }
                        st = FuelFinder.status; busy = false
                    }
                }
            }
        }
        SItem(L.t("Spotted a wrong price?")) { SButton(L.t("Report it")) { openSystemSettings(ctx, android.content.Intent.ACTION_VIEW, android.net.Uri.parse(FuelFinder.REPORT_URL)) } }
    }
    SGroup(L.t("Fuel prices outside the UK"), footer = L.t("France and Austria work by themselves, from their governments' own price services. Germany needs a free key from creativecommons.tankerkoenig.de (Tankerkönig). Australia (NSW and Tasmania) needs a free API key and secret from api.nsw.gov.au (Fuel API). Prices show in cents a litre, e.g. 189.9c. Elsewhere the fuel list still works, without prices.") + " " + L.t("Italy works by itself too, with the government's prices from each morning, updated once a day.")) {
        SFieldItem(L.t("Tankerkönig key (Germany)"), prefs.s(PreferenceKeys.TANKERKOENIG_KEY, ""), placeholder = L.t("Paste the key"), password = true) { prefs.put(PreferenceKeys.TANKERKOENIG_KEY, it.trim()) }
        SFieldItem(L.t("FuelCheck API key (Australia)"), prefs.s(PreferenceKeys.NSW_FUEL_KEY, ""), sub = L.t("New South Wales and Tasmania"), placeholder = L.t("Paste the API key"), password = true) { prefs.put(PreferenceKeys.NSW_FUEL_KEY, it.trim()) }
        SFieldItem(L.t("FuelCheck API secret"), prefs.s(PreferenceKeys.NSW_FUEL_SECRET, ""), placeholder = L.t("Paste the API secret"), password = true) { prefs.put(PreferenceKeys.NSW_FUEL_SECRET, it.trim()) }
    }
    if (prefs.s(PreferenceKeys.FUEL_TYPE, "E10") == "EV") SGroup(L.t("Your electric car"), footer = L.t("With the efficiency and price filled in, each route shows roughly what it will cost to charge for. The efficiency and battery size also give the battery estimate on the trip card and the charging stop suggestions (set your battery level on the route options).")) {
        SToggle(prefs, L.t("Battery estimate on the trip card"), PreferenceKeys.EV_PCT_CARD, true, L.t("Roughly how much battery you'll arrive with, on the phone and Android Auto. It's worked out from your settings, not read from the car"))
        SToggle(prefs, L.t("Show petrol stations too"), PreferenceKeys.EV_SHOW_FUEL, false, L.t("The Fuel button on the map page (on the phone and Android Auto). Off: Charging takes its place"))
        // the charger list: only fast enough ones, and only the providers you use (Seali7Aut, #343)
        SChoice(L.t("Charger speed"), listOf("0" to L.t("Any"), "22" to "22 kW+", "50" to "50 kW+", "150" to "150 kW+"), prefs.i(PreferenceKeys.EV_MIN_KW, 0).toString(),
            L.t("Hide chargers slower than this. Chargers whose speed isn't known are still shown")) { prefs.put(PreferenceKeys.EV_MIN_KW, it.toIntOrNull() ?: 0) }
        SChoice(L.t("Charger detour"), listOf("0" to L.t("Usual"), "5" to L.t("{0} min", 5), "10" to L.t("{0} min", 10), "15" to L.t("{0} min", 15)), prefs.i(PreferenceKeys.EV_DETOUR_MIN, 0).toString(),
            L.t("On a route, how many minutes off it a charger can be and still be listed. Bigger finds chargers further from the road")) { prefs.put(PreferenceKeys.EV_DETOUR_MIN, it.toIntOrNull() ?: 0) }
        SFieldItem(L.t("Only these providers"), prefs.s(PreferenceKeys.EV_PROVIDERS, ""), L.t("Names separated by commas. Blank shows all"), placeholder = "Ionity, Tesla, Fastned") { prefs.put(PreferenceKeys.EV_PROVIDERS, it.take(120)) }
        if (mi) SFieldItem(L.t("Efficiency (miles per kWh)"), prefs.s(PreferenceKeys.EVMPK, ""), placeholder = L.t("e.g. 3.5"), number = true) { s -> prefs.put(PreferenceKeys.EVMPK, num(s).take(5)) }
        else SFieldItem(L.t("Efficiency (km per kWh)"), prefs.s(PreferenceKeys.EVMPK, "").toDoubleOrNull()?.let { fmt1(it * 1.609344) } ?: "", placeholder = L.t("e.g. 5.6"), number = true) { s ->
            prefs.put(PreferenceKeys.EVMPK, num(s).toDoubleOrNull()?.takeIf { it > 0 }?.let { String.format(java.util.Locale.US, "%.3f", it / 1.609344) } ?: "")
        }
        SFieldItem(L.t("Usable battery (kWh)"), prefs.s(PreferenceKeys.EV_BATTERY_KWH, ""), L.t("For the battery estimate and charging stops (60 if left blank)"), placeholder = L.t("e.g. 64"), number = true) { s -> prefs.put(PreferenceKeys.EV_BATTERY_KWH, s.filter { it.isDigit() || it == '.' }.take(5)) }
        // (in currencies where a kWh or a litre costs more than a few of the main unit, rupees or kroner say, the price is asked for
        // as it's normally written, in that currency: bijindas)
        val cur = moneyCurrency(prefs)
        val small = smallUnitPrices(cur)
        val sym = try { cur.getSymbol(java.util.Locale.getDefault()) } catch (e: Exception) { cur.currencyCode }
        SFieldItem(if (!small) L.t("Electricity price per kWh ({0})", sym) else if (mi) L.t("Electricity price (pence per kWh)") else L.t("Electricity price (cents per kWh)"), prefs.s(PreferenceKeys.EVPPK, ""), placeholder = if (small) L.t("e.g. 28") else "", number = true) { s -> prefs.put(PreferenceKeys.EVPPK, s.filter { it.isDigit() || it == '.' || it == ',' }.take(6)) }
    } else SGroup(L.t("Fuel cost on the route options"), footer = L.t("With both filled in, each route shows roughly what it will cost in fuel.")) {
        if (mi) SFieldItem(L.t("Fuel economy (miles per gallon)"), prefs.s(PreferenceKeys.FUELMPG, ""), placeholder = L.t("e.g. 45"), number = true) { s -> prefs.put(PreferenceKeys.FUELMPG, num(s).take(5)) }
        // litres per 100 km: 282.48 / UK miles per gallon
        else SFieldItem(L.t("Fuel use (litres per 100 km)"), prefs.s(PreferenceKeys.FUELMPG, "").toDoubleOrNull()?.takeIf { it > 0 }?.let { fmt1(282.481 / it) } ?: "", placeholder = L.t("e.g. 6.3"), number = true) { s ->
            prefs.put(PreferenceKeys.FUELMPG, num(s).toDoubleOrNull()?.takeIf { it > 0 }?.let { String.format(java.util.Locale.US, "%.2f", 282.481 / it) } ?: "")
        }
        val cur = moneyCurrency(prefs)
        val small = smallUnitPrices(cur)
        val sym = try { cur.getSymbol(java.util.Locale.getDefault()) } catch (e: Exception) { cur.currencyCode }
        SFieldItem(if (!small) L.t("Fuel price per litre ({0})", sym) else if (mi) L.t("Fuel price (pence per litre)") else L.t("Fuel price (cents per litre)"), prefs.s(PreferenceKeys.FUELPPL, ""), placeholder = if (small) L.t("e.g. 139.9") else "", number = true) { s -> prefs.put(PreferenceKeys.FUELPPL, s.filter { it.isDigit() || it == '.' || it == ',' }.take(6)) }
    }
    // (ZarulOfficial #316)
    SGroup(L.t("Live fuel cost")) {
        SToggle(prefs, L.t("Live fuel cost"), PreferenceKeys.LIVE_FUEL, false, L.t("What the trip has cost so far, from the distance you've really driven, under the trip card's figures, and the total when you arrive. Uses the economy and price above"))
    }
}


/** Town and village names for your country, so search works with no signal even without the full pack. */
@Composable
private fun OfflinePlacesGroup(engine: NavEngine) {
    val ctx = LocalContext.current
    val sc = rememberCoroutineScope()
    // the country of the chosen pack, else the one you're in
    val cc = engine.chosenPack().country.ifBlank { engine.detectedCountry }.ifBlank { "GB" }
    val where = countryName(cc)
    var state by remember { mutableStateOf(if (OfflinePlaces.installed(ctx)) L.t("Installed (%.1f MB)").format(OfflinePlaces.sizeMb(ctx)) else L.t("Not downloaded")) }
    var busy by remember { mutableStateOf(false) }
    SGroup(L.t("Place names"), footer = L.t("A small download of towns and villages in {0}, so you can search for them without signal even without the full pack.", where)) {
        SItem(L.t("Towns and villages"), state) {
            SButton(if (busy) L.t("Downloading…") else if (OfflinePlaces.installed(ctx)) L.t("Update") else L.t("Download"), primary = !OfflinePlaces.installed(ctx)) {
                if (!busy) {
                    busy = true; state = L.t("Downloading (needs signal)…")
                    sc.launch {
                        try {
                            val n = withContext(Dispatchers.IO) { OfflinePlaces.download(ctx, cc) }
                            state = L.t("Installed: {0} places", n); engine.toast(L.t("Offline places ready"), 3000)
                        } catch (e: Exception) { state = L.t("Failed: {0}", e.message) } finally { busy = false }
                    }
                }
            }
            if (OfflinePlaces.installed(ctx) && !busy) SButton(L.t("Remove"), danger = true) { OfflinePlaces.delete(ctx); state = L.t("Not downloaded") }
        }
    }
}

// ------------------------------------------------------------------ Screen & sizes

@Composable
private fun ScreenSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("Screen")) {
        SToggle(prefs, L.t("Full screen"), PreferenceKeys.FULLSCREEN, true, L.t("Hides the status and navigation bars. Turn off if your head unit has its own bar (climate, home button) that the map covers"))
        SSlider(L.t("Brightness"), prefs.i(PreferenceKeys.BRIGHT, 100).toFloat(), 10f..100f, "%", sub = L.t("100% leaves it to the system"), live = true) { prefs.put(PreferenceKeys.BRIGHT, it) }
        SToggle(prefs, L.t("Dim the screen at night"), "dimnight", false)
        SToggle(prefs, L.t("Dim the screen in tunnels"), PreferenceKeys.DIMTUNNEL, false, L.t("While your route goes through a tunnel, day or night, so the screen doesn't dazzle"))
        SToggle(prefs, L.t("Keep the screen on"), "keepon", true)
        SToggle(prefs, L.t("Keep the screen on without a route"), PreferenceKeys.KEEPON_NOROUTE, false, L.t("On a phone the screen stays on only while you navigate. Turn this on to keep it on while you just watch the map and traffic. Uses more battery"))
        SToggle(prefs, L.t("Glass panels"), "glass", false, L.t("See-through cards tinted by the map. Off gives solid cards"))
        SToggle(prefs, L.t("New portrait layout"), PreferenceKeys.PORTRAIT_SHEET, true, L.t("On an upright screen with no route: just the search bar at the top, and your places, music and notices in a sheet along the bottom"))
        SChoice(L.t("Mapbox logo position"), listOf("tl" to L.t("Top left"), "tr" to L.t("Top right"), "bl" to L.t("Bottom left"), "br" to L.t("Bottom right")), prefs.s(PreferenceKeys.MAPBOX_LOGO, "tr"),
            L.t("Mapbox requires their logo on the map; pick the corner that suits your layout")) { prefs.put(PreferenceKeys.MAPBOX_LOGO, it) }
    }
    SGroup(L.t("Sizes")) {
        val screenConfig = androidx.compose.ui.platform.LocalConfiguration.current
        val autoPercent = recommendedMainUiScale(screenConfig.screenWidthDp, screenConfig.screenHeightDp)
        val autoScale = prefs.b(PreferenceKeys.UI_AUTO_SCALE, prefs.s(PreferenceKeys.UI_SCALE, "").isBlank())
        SItem(
            L.t("Automatically scale UI"),
            if (autoScale) L.t("Uses screen size and shape (currently {0}%)", autoPercent) else L.t("Manual text and button size is enabled")
        ) {
            Switch(checked = autoScale, onChange = { enabled ->
                if (!enabled) prefs.put(PreferenceKeys.UI_SCALE, 100)
                prefs.put(PreferenceKeys.UI_AUTO_SCALE, enabled)
            })
        }
        SSlider(
            L.t("Text and button size"),
            (if (autoScale) autoPercent else prefs.i(PreferenceKeys.UI_SCALE, 100)).toFloat(),
            60f..140f, "%", sub = if (autoScale) L.t("Move the slider to switch to a manual size") else L.t("Adjust manually, or turn automatic scaling back on"), steps = 15, reset = 100f
        ) {
            prefs.put(PreferenceKeys.UI_AUTO_SCALE, false)
            prefs.put(PreferenceKeys.UI_SCALE, it)
        }
        var mainAdvanced by rememberSaveable { mutableStateOf(false) }
        SToggle(prefs, L.t("Full turn card when the turn is far off"), PreferenceKeys.TURN_FULL_FAR, false, L.t("Off: one slim line while the turn is still far off, so more map shows"))
        SItem(if (mainAdvanced) L.t("Advanced display sizes") else L.t("Advanced display sizes"), L.t("Adjust individual elements without changing the overall scale")) {
            SButton(if (mainAdvanced) L.t("Hide") else L.t("Show")) { mainAdvanced = !mainAdvanced }
        }
        if (mainAdvanced) {
            SSlider(L.t("Card size"), prefs.i(PreferenceKeys.MAIN_CARD_SIZE, 100).toFloat(), 70f..150f, "%", sub = L.t("Turn, trip and route cards"), steps = 15, reset = 100f) { prefs.put(PreferenceKeys.MAIN_CARD_SIZE, it) }
            SSlider(L.t("Turn arrow size"), prefs.i(PreferenceKeys.TURN_ARROW, 100).toFloat(), 80f..200f, "%", sub = L.t("The arrow on the turn card, on its own"), steps = 11, reset = 100f) { prefs.put(PreferenceKeys.TURN_ARROW, it) }
            SSlider(L.t("Turn card width"), prefs.i(PreferenceKeys.TURN_WIDTH, 100).toFloat(), 60f..130f, "%", sub = L.t("How far the turn card reaches across the map"), steps = 13, reset = 100f) { prefs.put(PreferenceKeys.TURN_WIDTH, it) }
            SSlider(L.t("Turn card height"), prefs.i(PreferenceKeys.TURN_HEIGHT, 100).toFloat(), 70f..130f, "%", sub = L.t("The room above and below the writing"), steps = 11, reset = 100f) { prefs.put(PreferenceKeys.TURN_HEIGHT, it) }
            SSlider(L.t("Button size"), prefs.i(PreferenceKeys.MAIN_BUTTON_SIZE, buttonSizeDefault(LocalContext.current)).toFloat(), 70f..150f, "%", sub = L.t("On-screen controls"), steps = 15, reset = buttonSizeDefault(LocalContext.current).toFloat()) { prefs.put(PreferenceKeys.MAIN_BUTTON_SIZE, it) }
            SSlider(L.t("Text size"), prefs.i(PreferenceKeys.MAIN_TEXT_SIZE, 100).toFloat(), 70f..150f, "%", sub = L.t("Independent text scaling"), steps = 15, reset = 100f) { prefs.put(PreferenceKeys.MAIN_TEXT_SIZE, it) }
            SSlider(L.t("Road name size"), prefs.i(PreferenceKeys.ROAD_NAME_SIZE, 100).toFloat(), 70f..200f, "%", sub = L.t("The name of the road you're on, under your arrow"), steps = 12, reset = 100f) { prefs.put(PreferenceKeys.ROAD_NAME_SIZE, it) }
        }

    }
    SGroup(L.t("Speed display")) {
        SToggle(prefs, L.t("Show speed limits"), PreferenceKeys.SHOW_LIMITS, true, L.t("Off hides the speed limit sign, the warnings for going over it and the limit signs on the map"))
        SToggle(prefs, L.t("Your speed next to the limit"), "mapspeed", true)
        SToggle(prefs, L.t("Speedometer ring"), "speedring", true, L.t("Fills towards the limit, turning amber then red"))
        SToggle(prefs, L.t("Big speed limit sign"), PreferenceKeys.SPEED_SWAP, false, L.t("Swaps them round: the limit sign big, your speed small beside it"))
        SSlider(L.t("Speed limit and speedometer size"), prefs.i(PreferenceKeys.SPEED_SIZE, 100).toFloat(), 50f..200f, "%", sub = L.t("On this screen (Android Auto has its own size, under Android Auto)"), steps = 29, reset = 100f) { prefs.put(PreferenceKeys.SPEED_SIZE, it) }
        SPictureChoice(L.t("Speed position"), L.t("On the side away from the cards, so it never covers them. Move it up if your hand covers it"),
            listOf("bottom" to L.t("Bottom"), "middle" to L.t("Middle"), "top" to L.t("Top")), prefs.s(PreferenceKeys.SPEED_POS, "bottom"), { id, c -> speedPicture(id, c) },
        ) { prefs.put(PreferenceKeys.SPEED_POS, it) }
    }
    SGroup(L.t("Card positions"), L.t("Where the turn card, trip card and speedometer sit on a wide screen (portrait screens keep the cards across the top and bottom)")) {
        SChoice(L.t("Turn card"), listOf("auto" to L.t("By steering wheel"), "left" to L.t("Top left"), "right" to L.t("Top right")), prefs.s(PreferenceKeys.CARDS_SIDE, "auto")) { prefs.put(PreferenceKeys.CARDS_SIDE, it) }
        SChoice(L.t("Trip card"), listOf("auto" to L.t("Under the turn card"), "left" to L.t("Bottom left"), "centre" to L.t("Bottom centre"), "right" to L.t("Bottom right")), prefs.s(PreferenceKeys.TRIP_POS, "auto")) { prefs.put(PreferenceKeys.TRIP_POS, it) }
        SChoice(L.t("Speedometer"), listOf("auto" to L.t("Away from the cards"), "left" to L.t("Bottom left"), "right" to L.t("Bottom right")), prefs.s(PreferenceKeys.SPEED_SIDE, "auto")) { prefs.put(PreferenceKeys.SPEED_SIDE, it); prefs.put(PreferenceKeys.HUD_SPOTS, "") }
    }
}

// ------------------------------------------------------------------ Only in this version (M3E)

/** The app theme and the animation switch. */
@Composable
private fun ForkTheme(prefs: Prefs) {
    CompositionLocalProvider(LocalFork provides true) {
        AppPresets(prefs)
        SToggle(prefs, L.t("Map matches the app"), PreferenceKeys.MAP_FOLLOWS, true, L.t("Picking the app's colours gives the map the same ones at night"))
        SToggle(prefs, L.t("Card outlines"), PreferenceKeys.CARD_EDGES, true, L.t("The fine light line round the cards with the dark app colours"))
        SChoice(L.t("Bottom card"), listOf("round" to L.t("Rounded"), "square" to L.t("Square"), "off" to L.t("No line")), prefs.s(PreferenceKeys.BOTTOM_CARD, "square"),
            L.t("Rounded: its lower corners like its upper ones. No line: only this card goes without its outline")) { prefs.put(PreferenceKeys.BOTTOM_CARD, it) }
        SToggle(prefs, L.t("Map waits at junctions"), PreferenceKeys.CORNER_WAIT, true, L.t("The map and your arrow turn when you do. Off: they turn towards the next road just before the junction"))
        SToggle(prefs, L.t("Animations"), PreferenceKeys.ANIMATIONS, true, L.t("Springy Material 3 Expressive movement"))
    }
}

/** The app's colours and how the settings list looks. */
@Composable
private fun DesignPage(prefs: Prefs) = CompositionLocalProvider(LocalFork provides true) {
    SGroup(null) {
        ForkTheme(prefs)
        SDesigns(L.t("Settings menu"), L.t("The main groups in shades of the app's colour"), listOf("strong" to L.t("Strong"), "soft" to L.t("Soft")), prefs.s(PreferenceKeys.MENU_LOOK, "strong"), SampleSize(196, 196, 196, 196),
            { prefs.put(PreferenceKeys.MENU_LOOK, it) }) { MenuLookSample(it) }
    }
}

/** A camera 300 m ahead, to show the Waze designs with. */
private val wazeSample = com.headunit.launcher.WazeLink.Warning(com.headunit.launcher.WazeLink.CAMERA, 300, 0.62f, "wo", 70)

/** The settings of the screen while navigating that this version added. */
@Composable
private fun ForkHud(prefs: Prefs, engine: NavEngine) {
    CompositionLocalProvider(LocalFork provides true) {
        HudCards(prefs, engine)
        SGroup(L.t("HUD")) {
            SDesigns(L.t("Bottom bar while navigating"), L.t("Compact: one slim row, swipe up for Fuel, Add stop and Sound (upright screen)"),
                listOf("n1" to "Design 1", "n2" to "Design 2", "n3" to "Design 3", "n4" to "Design 4", "n5" to "Design 5", "compact" to L.t("Compact"), "original" to L.t("Original")),
                tripCardStyle(prefs), SampleSize(290, 150, 400, 207), { prefs.put(PreferenceKeys.TRIP_BAR, it) }) { MapGround(); Box(Modifier.align(Alignment.BottomCenter)) { TripCardSample(engine, it) } }
            SDesigns(L.t("Map menu, opened"), L.t("Folded it's always the slim pill with the compass"),
                listOf("grid" to "Design 1", "list" to "Design 2", "stock" to L.t("Original")),
                if (prefs.s(PreferenceKeys.MAP_KEYS, "pillar") == "stock") "stock" else prefs.s(PreferenceKeys.KEYS_MENU, "grid"), SampleSize(238, 262, 415, 457),
                { if (it == "stock") prefs.put(PreferenceKeys.MAP_KEYS, "stock") else { prefs.put(PreferenceKeys.MAP_KEYS, "pillar"); prefs.put(PreferenceKeys.KEYS_MENU, it) } }) { MapGround(); MapKeysSample(engine, it) }
            SDesigns(L.t("Mapbox logo"), L.t("Mapbox's terms ask for it to be seen, so Off is at your own risk (upright screen)"),
                listOf("pill" to L.t("Under the pill"), "bottom" to L.t("Bottom centre"), "top" to L.t("Under the turn card"), "off" to L.t("Off")),
                logoPlace(prefs), SampleSize(176, 372, 440, 930), { prefs.put(PreferenceKeys.LOGO_PLACE, it) }) { LogoSample(engine, it) }
            SDesigns(L.t("Trip values"), null,
                listOf("arc" to L.t("Arc"), "seg" to L.t("Segments"), "time" to L.t("Time large"), "r" to L.t("Race"), "off" to L.t("Off")),
                tripStyle(prefs), SampleSize(140, 126, 150, 135), { prefs.put(PreferenceKeys.TRIP_HUD, it) }) { if (it == "off") OffSample() else { MapGround(); TripHudSample(engine, it) } }
            SDesigns(L.t("Speedometer"), null,
                listOf("arc" to L.t("Arc"), "duo" to L.t("With average"), "round" to "Design 1", "sign" to "Design 2", "level" to "Design 4", "stock" to L.t("Original")),
                speedStyle(engine), SampleSize(158, 134, 190, 161), { prefs.put(PreferenceKeys.SPEED_STYLE, it) }) { MapGround(); SpeedSample(engine, it) }
            SDesigns(L.t("Turn card design"), L.t("The next turn, its lanes and the turn list"),
                listOf("1" to "Design 1", "3" to "Design 3", "4" to "Design 4", "5" to "Design 5", "stock" to L.t("Original")),
                turnDesign(engine), SampleSize(290, 160, 400, 220), { prefs.put(PreferenceKeys.TURN_DESIGN, it) }) { MapGround(); Box(Modifier.align(Alignment.TopCenter).padding(10.dp)) { TurnSample(engine, it) } }
            SDesigns(L.t("Choosing a route"), L.t("The routes with the weather on the way (upright phone)"),
                listOf("1" to "Design 1", "3" to "Design 3", "5" to "Design 5", "6" to "Design 6", "stock" to L.t("Original")),
                routeLook(engine), SampleSize(238, 386, 400, 649), { prefs.put(PreferenceKeys.ROUTE_LOOK, it) }) { RouteSample(engine, it) }
            SDesigns(L.t("Start page"), L.t("The map in a window, with your places and contacts under it (upright screen)"),
                listOf("a1" to "Design 1", "a2" to "Design 2", "a3" to "Design 3", "stock" to L.t("Original")),
                startLook(engine), SampleSize(238, 460, 411, 794), { if (it != "stock" && searchLook(engine) == "stock") prefs.put(PreferenceKeys.SEARCH_LOOK, "1"); prefs.put(PreferenceKeys.START_LOOK, it) }) { StartSample(engine, it) }
            SDesigns(L.t("Search page"), L.t("Opens over the whole screen when you tap the search bar (upright screen)"),
                listOf("1" to "Design 1", "2" to "Design 2", "5" to "Design 5", "6" to "Design 6", "stock" to L.t("Original")),
                searchLook(engine), SampleSize(238, 386, 400, 649), { prefs.put(PreferenceKeys.SEARCH_LOOK, it) }) { SearchSample(engine, it) }
            SDesigns(L.t("Fuel, parking and toilets"), L.t("How the places found look, in the list and as pins on the map"),
                listOf("1" to "Design 1", "2" to "Design 2", "3" to "Design 3", "4" to "Design 4", "5" to "Design 5", "stock" to L.t("Original")),
                findLook(engine), SampleSize(238, 330, 400, 555), { prefs.put(PreferenceKeys.FIND_LOOK, it) }) { MapGround(); Box(Modifier.align(Alignment.BottomCenter).padding(10.dp)) { FindSample(it) } }
            SDesigns(L.t("What's ahead on the trip card"), L.t("The last page when you swipe the card up: roadworks, jams, cameras and more, with details"),
                listOf("a" to "Design A", "b" to "Design B", "c" to "Design C"),
                eventsLook(engine), SampleSize(270, 208, 400, 308), { prefs.put(PreferenceKeys.EVENTS_LOOK, it) }) { EventsSample(engine, it) }
            SDesigns(L.t("Music player"), L.t("A cover button under the turn card while navigating. Tap it for back, pause, next and volume (upright screen)"),
                listOf("off" to L.t("Off"), "7" to "Design 7", "1" to "Design 1", "2" to "Design 2", "4" to "Design 4", "5" to "Design 5", "5b" to "Design 5B", "6" to "Design 6"),
                prefs.s(PreferenceKeys.MUSIC_HUD, "7"), SampleSize(150, 282, 225, 423), { prefs.put(PreferenceKeys.MUSIC_HUD, it) }) { if (it == "off") OffSample() else { MapGround(); MusicSample(prefs, it) } }
            if (prefs.s(PreferenceKeys.MUSIC_HUD, "7") != "off") SongAccessRow()
            val at = if (!prefs.b(PreferenceKeys.WX_HUD, true)) "off" else if (prefs.s(PreferenceKeys.WX_HUD_SIDE, "speed") == "other") "other" else "speed"
            SDesigns(L.t("Weather while navigating"), L.t("The weather, rain and ice ahead in a circle. Swipe up or down: change, tap: more, hold: move (upright screen)"),
                listOf("speed" to L.t("Over the speedometer"), "other" to L.t("Other side"), "off" to L.t("Off")), at, SampleSize(186, 178, 250, 240),
                { prefs.put(PreferenceKeys.WX_HUD, it != "off"); if (it != "off") { prefs.put(PreferenceKeys.WX_HUD_SIDE, it); prefs.put(PreferenceKeys.HUD_SPOTS, "") } }) { if (it == "off") OffSample() else { MapGround(); WeatherHudSample(engine, it == "speed") } }
            if (at != "off") {
                SSlider(L.t("Size of the weather circle"), prefs.i(PreferenceKeys.WX_HUD_SIZE, 100).coerceIn(50, 150).toFloat(), 50f..150f, " %", sub = L.t("100 % is as large as the speedometer"), reset = 100f) { prefs.put(PreferenceKeys.WX_HUD_SIZE, it) }
                SSlider(L.t("Position of the weather circle"), prefs.i(PreferenceKeys.WX_HUD_Y, 0) / 10f, 0f..100f, " %", reset = 0f) { prefs.put(PreferenceKeys.WX_HUD_Y, it * 10) }
            }
            SDesigns(L.t("Waze alerts"), L.t("Shows warnings from a patched Waze on this phone. Speed camera warnings are not allowed in every country"),
                listOf("off" to L.t("Off"), "1" to "Design 1", "2" to "Design 2"),
                prefs.s(PreferenceKeys.WAZE_ALERTS, "off"), SampleSize(186, 104, 186, 104), { prefs.put(PreferenceKeys.WAZE_ALERTS, it) }) { if (it == "off") OffSample() else { MapGround(); WazeFace(engine, wazeSample, it, 1f) } }
            val sign = prefs.s(PreferenceKeys.CAM_LOOK, "1"); val index = prefs.s(PreferenceKeys.INDEX_LOOK, "pill")
            SDesigns(L.t("Warning signs"), null,
                listOf("1" to "Design 1", "3" to "Design 3", "6" to "Design 6"), sign, SampleSize(126, 116, 126, 116), { prefs.put(PreferenceKeys.CAM_LOOK, it) }) { MapGround(false); WarnSign(engine, com.headunit.launcher.WazeLink.CAMERA, 70, "", 66.dp, LocalVw.current.bg, look = it) }
            SToggle(prefs, L.t("Show who a warning comes from"), PreferenceKeys.SHOW_SOURCE, true)
            if (prefs.b(PreferenceKeys.SHOW_SOURCE, true)) SDesigns(L.t("Source"), null, listOf("pill" to L.t("Dark"), "coins" to L.t("Coins")), index, SampleSize(172, 116, 172, 116), { prefs.put(PreferenceKeys.INDEX_LOOK, it) }) {
                MapGround(false); WarnSign(engine, com.headunit.launcher.WazeLink.CAMERA, 70, "woc", 58.dp, LocalVw.current.bg, Modifier.padding(top = 14.dp).offset(x = (-24).dp), look = sign, index = it) }
            if (prefs.s(PreferenceKeys.WAZE_ALERTS, "off") != "off") {
                val waze = engine.waze
                if (waze.lastAt > 0L) SItem(L.t("Last from Waze"), waze.lastTitle + " · " + com.headunit.launcher.Clock.hm(waze.lastAt))
                SItem(if (engine.waze.connected) L.t("Waze is connected") else L.t("Nothing from Waze yet"),
                    if (engine.waze.connected) L.t("Warnings nearby: {0}", engine.waze.received) else null)
                SItem(L.t("Show a test warning"), L.t("A camera 300 m ahead, for 20 seconds. Go back to the map to see it"), onClick = { engine.waze.test() })
                STiles {
                SToggle(prefs, L.t("Speed camera") + " / " + L.t("Police"), PreferenceKeys.WAZE_CAM, true)
                SToggle(prefs, L.t("Roadworks"), PreferenceKeys.WAZE_WORKS, true)
                SToggle(prefs, L.t("Hazard"), PreferenceKeys.WAZE_HAZARD, true)
                SToggle(prefs, L.t("Traffic jam"), PreferenceKeys.WAZE_JAM, false)
                }
            }
        }
    }
}

// ------------------------------------------------------------------ While driving

/** What the screen does while you drive (it used to be a group at the end of Screen & sizes, which had grown very long). */
@Composable
private fun WhileDrivingSection(prefs: Prefs) {
    SGroup(L.t("While driving")) {
        // (under your arrow, a steady pill at the bottom, or none: the switch below only ever covered the bottom one, marcpapi-dotcom #582)
        val nameAt = prefs.s(PreferenceKeys.ROAD_NAME_AT, "arrow")
        SChoice(L.t("Where the road name goes"), listOf("arrow" to L.t("Under the arrow"), "bottom" to L.t("At the bottom"), "off" to L.t("Off")), nameAt,
            if (nameAt == "bottom") L.t("A steady pill at the bottom of the screen") else null) { prefs.put(PreferenceKeys.ROAD_NAME_AT, it) }
        if (nameAt == "arrow") SToggle(prefs, L.t("Road name when driving without a route"), "cruise", true)
        if (nameAt != "off") SToggle(prefs, L.t("Town or district after the road name"), PreferenceKeys.ROAD_AREA, false, L.t("Shows where the street is, for streets that run through more than one town. Looked up online with your Mapbox key, about every 250 m"))
        if (nameAt != "off" && (nameAt == "bottom" || prefs.b("cruise", true))) SToggle(prefs, L.t("Heading next to the road name"), PreferenceKeys.CRUISE_HEADING, true, L.t("\"Heading E\" after the road. Off shows just the road"))
        SToggle(prefs, L.t("Dim the map in tunnels"), "tunneldim", true)
        SToggle(prefs, L.t("Fewer buttons while driving"), "drivesimple", true)
        if (android.os.Build.VERSION.SDK_INT >= 26) SToggle(prefs, L.t("Picture in picture"), PreferenceKeys.PIP, true, L.t("On a phone, on a route: going to the home screen or another app keeps the map, the next turn and the time left in a small window"))
        SToggle(prefs, L.t("Clock on the map"), PreferenceKeys.CLOCK_MAP, false, L.t("The time, with the speedometer. Handy when the head unit's status bar is covered"))
        SToggle(prefs, L.t("Lock typing while driving"), "drivelock", false, L.t("Voice search still works"))
        SToggle(prefs, L.t("Media controls"), PreferenceKeys.MEDIA_BAR, false, L.t("Back, play / pause and next at the bottom of the screen while music or radio plays on this device, from any app"))
        if (prefs.b(PreferenceKeys.MEDIA_BAR, false)) SongAccessRow()
    }
}

// ------------------------------------------------------------------ Performance

@Composable
private fun PerformanceSection(prefs: Prefs) {
    SGroup(L.t("Smoothness"), footer = L.t("Lower these if the map feels slow or the head unit gets warm. Sharpness and fast drawing apply after restarting the app.")) {
        SChoice(L.t("Map sharpness"), listOf("100" to L.t("Full"), "80" to L.t("Balanced"), "65" to L.t("Light"), "50" to L.t("Lowest")), prefs.s(PreferenceKeys.MAP_RESOLUTION, "80")) { prefs.put(PreferenceKeys.MAP_RESOLUTION, it) }
        SChoice(L.t("Frame rate"), listOf("auto" to L.t("Auto"), "20" to "20", "30" to "30", "45" to "45", "60" to "60"), prefs.s(PreferenceKeys.MAP_FPS, "auto"),
            if (prefs.s(PreferenceKeys.MAP_FPS, "auto") == "auto") L.t("Starts at 30 and steps down when the head unit can't keep up, so the map moves evenly") else L.t("Lower is lighter on the head unit")) { prefs.put(PreferenceKeys.MAP_FPS, it) }
        SToggle(prefs, L.t("Fast map drawing"), "mapfast", true)
        // (the old "Light map" switch is now Settings > Map > Map detail)
        SToggle(prefs, L.t("Performance meter"), "perfmeter", false, L.t("A line at the top of the map: frames drawn, camera moves and pauses. Handy for finding what slows the map"))
    }
    SGroup(L.t("Diagnostics")) {
        SToggle(prefs, L.t("Show lane data diagnostics"), PreferenceKeys.HD_LANE_DIAGNOSTICS, false,
            L.t("Only shown in Demo mode; does not affect lane guidance."))
    }
}

// ------------------------------------------------------------------ Basics

/** The things most people look for first: the language and the units, and a way to the other pages they usually want. */
@Composable
private fun BasicsSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("Language")) {
        SChoice(L.t("Language"), listOf("auto" to L.t("Phone's language")) + L.supported, prefs.s(PreferenceKeys.APP_LANG, "auto"),
            L.t("The whole app: directions, screens and Android Auto. Phone's language uses English when the phone's isn't one of these")) {
            prefs.put(PreferenceKeys.APP_LANG, it); engine.setLanguage(it)
        }
        // a language that isn't there yet: asked for on GitHub (an issue, filled in, sent from the browser)
        var langReq by remember { mutableStateOf(false) }
        SItem(L.t("Missing your language?"), L.t("Ask for it: the request goes to GitHub, where you can see when it's added")) {
            SButton(L.t("Request a language")) { langReq = true }
        }
        if (langReq) LanguageRequestDialog(engine) { langReq = false }
    }
    SGroup(L.t("Units")) {
        SChoice(L.t("Distance and speed"), listOf("mi" to L.t("Miles"), "km" to L.t("Kilometres")), if (engine.imperial) "mi" else "km") { prefs.put(PreferenceKeys.DISTANCE_UNIT, it) }
        SChoice(L.t("Clock"), listOf("auto" to L.t("Automatic"), "24" to "24-hour", "12" to "12-hour"), prefs.s(PreferenceKeys.CLOCK, "auto"),
            L.t("Automatic follows the phone's or head unit's own 12 / 24-hour setting")) { prefs.put(PreferenceKeys.CLOCK, it) }
        SChoice(L.t("Temperature"), listOf("C" to "°C", "F" to "°F"), if (isImperial(prefs)) "F" else "C") { prefs.put(PreferenceKeys.TEMPERATURE_UNIT, it) }
        SChoice(L.t("Driving side"), listOf("" to L.t("Automatic"), "rhd" to L.t("Right-hand drive"), "lhd" to L.t("Left-hand drive")), prefs.s(PreferenceKeys.DRIVE, ""),
            when (prefs.s(PreferenceKeys.DRIVE, "")) {
                "rhd" -> L.t("Driver on the right (UK): cards on the left, buttons on the right")
                "lhd" -> L.t("Driver on the left (US, Europe): the screen is mirrored, cards on the right")
                else -> L.t("Follows the country you're in") + (if (engine.mirrored) L.t(": left-hand drive, screen mirrored") else L.t(": right-hand drive"))
            }) { prefs.put(PreferenceKeys.DRIVE, it) }
    }

}

// ------------------------------------------------------------------ Keys & accounts

@Composable
private fun KeysSection(prefs: Prefs, engine: NavEngine) {
    SGroup(L.t("Search")) {
        SChoice(L.t("Search results"), searchCountryOptions(engine), searchCountryValue(prefs)) { prefs.put(PreferenceKeys.COUNTRY, it) }
        SToggle(prefs, L.t("Search as I type"), PreferenceKeys.SEARCH_AS_TYPE, true, L.t("Shows results while you type. Off waits until you press the search key on the keyboard, so you can type the whole address first"))
        if (!engine.hasKey) SNote(L.t("For the most accurate address search, add a free TomTom key below."))
    }
    // Weather (shown in every edition, Plus included: the Met Office key is always your own)
    SGroup(L.t("Weather"), footer = L.t("Live weather (Settings > Weather) comes from Open-Meteo. In the UK, a free Met Office key is usually more accurate: datahub.metoffice.gov.uk, subscribe to Site-Specific Forecast (Global spot), then paste the API key. If the Met Office fails, Open-Meteo is used.")) {
        SFieldItem(L.t("Met Office API key"), prefs.s(PreferenceKeys.METOFFICE_KEY, ""), L.t("Optional, UK. Free plan: 360 requests a day (the app asks every 10 minutes at most)"),
            placeholder = L.t("Paste a key")) { prefs.put(PreferenceKeys.METOFFICE_KEY, it.trim()) }
        if (prefs.s(PreferenceKeys.METOFFICE_KEY, "").isNotBlank()) {
            SItem(L.t("Test Met Office"), if (engine.fix == null) L.t("Waiting for your location") else L.t("Fetches the weather where you are now")) {
                SButton(L.t("Test"), primary = true) { engine.refreshWeather() }
            }
            val st = com.headunit.launcher.MetOffice.status
            if (st.isNotBlank()) SNote(st)
        }
    }
    // Horizon Maps on Play: the keys are the app's own (Plus) or not needed (the free OpenStreetMap version), so there's nothing to paste
    if (com.headunit.launcher.Plus.offered) {
        SGroup(L.t("Map accounts")) {
            SNote(if (com.headunit.launcher.Plus.active) L.t("Plus is on: the map, search, routes and traffic use Horizon Maps' own accounts, so there are no keys to add.")
                else L.t("The free version uses OpenStreetMap, with routes from your downloaded country pack. Horizon Maps Plus adds detailed 3D buildings and landmarks, satellite and live traffic, with no keys to set up."))
        }
        return
    }
    SGroup(L.t("Map accounts"), footer = L.t("Search also finds places you saved or went to before. With no signal, routes, the map and search come from the offline pack.")) {
        SFieldItem(L.t("TomTom API key"), prefs.s(PreferenceKeys.API_KEY, ""), if (BuildConfig.TOMTOM_API_KEY.isNotBlank() && prefs.s(PreferenceKeys.API_KEY, "").isBlank()) L.t("Using the key built into this app unless you paste another") else L.t("Optional: gives the most accurate address search, and a backup for routes and traffic. Free from developer.tomtom.com"),
            placeholder = L.t("Paste a key")) { prefs.setApiKey(it) }
        SFieldItem(L.t("Mapbox access token"), prefs.s(PreferenceKeys.MAPBOX_TOKEN, ""), L.t("Use an active public token starting pk. (never sk.). If the map reports 401, open account.mapbox.com > Tokens, copy an active token, and check it has styles:read and fonts:read permissions."),
            placeholder = L.t("Paste a token")) { prefs.setMapboxToken(it) }
    }
    if (engine.hasKey && engine.hasMapbox) SGroup(L.t("Routes, search and traffic"), footer = L.t("Auto uses Mapbox while the Mapbox map is showing, and TomTom otherwise. If the one in use stops working (its daily limit, a refused key, an outage), the other takes over by itself for a while.")) {
        SChoice(L.t("Use"), listOf("auto" to L.t("Auto"), "tomtom" to L.t("TomTom"), "mapbox" to L.t("Mapbox")), prefs.s(PreferenceKeys.DATAPROV, "auto")) { prefs.put(PreferenceKeys.DATAPROV, it) }
    }
}

// ------------------------------------------------------------------ Backup

/** Backup: everything into one file on the phone and back, by hand or once a day; and the standard design. */
@Composable
private fun BackupSection(prefs: Prefs, engine: NavEngine) {
    val ctx = LocalContext.current
    val c = LocalVw.current
    var back by remember { mutableIntStateOf(0) }
    // (with the GPX tracks in it a backup can be a couple of megabytes: written and read off the main thread, so a slow unit
    // doesn't stall; bijindas)
    val mainH = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val exporter = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) Thread {
            val ok = try {
                val text = com.headunit.launcher.Backup.export(ctx, prefs)
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } != null
            } catch (e: Throwable) { false }
            mainH.post { android.widget.Toast.makeText(ctx, if (ok) L.t("Backup saved") else L.t("Could not save the backup"), android.widget.Toast.LENGTH_SHORT).show() }
        }.start()
    }
    val restoreFrom: (android.net.Uri?) -> Unit = { uri ->
        if (uri != null) Thread {
            val msg = try {
                val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                val (n, t) = com.headunit.launcher.Backup.restore(ctx, prefs, text)
                back++
                L.t("Restored {0} settings", n) + (if (t > 0) " · " + L.t("{0} GPX tracks", t) else "")
            } catch (e: Throwable) { L.t("That file is not a valid backup") }
            mainH.post { android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_LONG).show() }
        }.start()
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> restoreFrom(uri) }
    // (the older kind of file picker, for a phone or unit where nothing answers the newer one: franciscoserranoadt's Xiaomi
    // crashed on Restore)
    val importer2 = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res -> restoreFrom(res.data?.data) }
    // automatic backup: a folder picked once (its permission kept), then a backup there once a day when the app opens
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try { ctx.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } catch (e: Exception) { }
            prefs.put(PreferenceKeys.AUTO_BACKUP_DIR, uri.toString())
            com.headunit.launcher.Backup.maybeRun(ctx, prefs, force = true)
        }
    }
    val inside by androidx.compose.runtime.produceState<com.headunit.launcher.Backup.Contents?>(null, back) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { try { com.headunit.launcher.Backup.contents(ctx) } catch (e: Exception) { null } }
    }
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        BackupButton(L.t("Back up"), Icons.Rounded.Download, true, Modifier.weight(1f)) {
                try { exporter.launch("m3e-maps-backup.json") }
                catch (e: Exception) { android.widget.Toast.makeText(ctx, L.t("No app on this unit can pick a file (try installing a file manager)"), android.widget.Toast.LENGTH_LONG).show() }
        }
        BackupButton(L.t("Restore"), Icons.Rounded.Upload, false, Modifier.weight(1f)) {
                try { importer.launch(arrayOf("application/json", "text/plain", "*/*")) }
                catch (e: Exception) {
                    try { importer2.launch(android.content.Intent(android.content.Intent.ACTION_GET_CONTENT).setType("*/*").addCategory(android.content.Intent.CATEGORY_OPENABLE)) }
                    catch (e2: Exception) { android.widget.Toast.makeText(ctx, L.t("No app on this unit can pick a file (try installing a file manager)"), android.widget.Toast.LENGTH_LONG).show() }
                }
        }
    }
    SGroup(L.t("In the backup")) {
        val n = inside
        BackupRow(L.t("Settings and designs"), "${remember(back) { prefs.count() }}")
        BackupRow(L.t("Your themes"), "${com.headunit.launcher.ThemePresets.own(prefs).size + com.headunit.launcher.CustomLook.saved(prefs).size}")
        BackupRow(L.t("Places"), "${engine.places.favourites().size}")
        BackupRow(L.t("Contacts with pictures"), "${engine.places.contacts().size}")
        BackupRow(L.t("Drives"), "${n?.drives ?: "…"}")
        BackupRow(L.t("GPX tracks") + " · " + L.t("Your route"), "${n?.tracks ?: "…"}")
        BackupRow(L.t("Own arrow and 3D model"), "${n?.arrow ?: "…"}")
    }
    SGroup {
        SToggle(prefs, L.t("Include API keys"), PreferenceKeys.BACKUP_KEYS, false, L.t("Puts your TomTom, Mapbox and Met Office keys in the backup file, so Restore brings them back. The file is plain text: keep it somewhere safe"))
        val autoDir = prefs.s(PreferenceKeys.AUTO_BACKUP_DIR, "")
        val lastAt = prefs.s(PreferenceKeys.AUTO_BACKUP_AT, "0").toLongOrNull() ?: 0L
        val failAt = prefs.s(PreferenceKeys.AUTO_BACKUP_AT + "fail", "0").toLongOrNull() ?: 0L
        SItem(L.t("Automatic backup"),
            if (autoDir.isBlank()) L.t("Once a day, to a folder you choose")
            else L.t("Once a day, to {0}", com.headunit.launcher.Backup.folderName(autoDir)) +
                (if (failAt > lastAt) " · " + L.t("the last one couldn't be saved: choose the folder again") else if (lastAt > 0) " · " + L.t("last {0}", com.headunit.launcher.Clock.format("EEE d MMM, ").format(java.util.Date(lastAt))) else "")) {
            if (autoDir.isBlank()) SButton(L.t("Choose folder")) {
                try { folderPicker.launch(null) } catch (e: Exception) { android.widget.Toast.makeText(ctx, L.t("This unit can't pick a folder"), android.widget.Toast.LENGTH_LONG).show() }
            } else {
                SButton(L.t("Change")) { try { folderPicker.launch(null) } catch (e: Exception) { } }
                SButton(L.t("Turn off"), danger = true) {
                    try { ctx.contentResolver.releasePersistableUriPermission(android.net.Uri.parse(autoDir), android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION) } catch (e: Exception) { }
                    prefs.put(PreferenceKeys.AUTO_BACKUP_DIR, "")
                }
            }
        }
        if (autoDir.isNotBlank()) SChoice(L.t("Backup files"), listOf("one" to L.t("Replace the last one"), "week" to L.t("Keep the last 7")), prefs.s(PreferenceKeys.AUTO_BACKUP_KEEP, "one"),
            L.t("Replace the last one keeps a single file, overwritten each day. Keep the last 7 adds one a day and removes the oldest")) { prefs.put(PreferenceKeys.AUTO_BACKUP_KEEP, it) }
    }
    var sure by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(sure) { if (sure) { kotlinx.coroutines.delay(5000); sure = false } }
    SGroup {
        CompositionLocalProvider(LocalFork provides true) {
            SItem(L.t("Load the standard design"), if (sure) L.t("Tap again to confirm") else L.t("Places and contacts stay")) {
                SButton(L.t("Reset"), danger = sure) { if (sure) { sure = false; com.headunit.launcher.ForkDefaults.reset(prefs) } else sure = true }
            }
        }
    }
}

@Composable
private fun BackupButton(text: String, icon: ImageVector, main: Boolean, modifier: Modifier, act: () -> Unit) {
    val c = LocalVw.current
    val ink = if (main) accentInk(c) else c.text
    MorphBox(if (main) c.accent else c.tile, if (main) 32.dp else 11.dp, modifier.height(98.dp), act, endCorner = if (main) 11.dp else 32.dp) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            androidx.compose.material3.Icon(icon, null, tint = ink, modifier = Modifier.size(32.dp))
            Words(text, 17.sp, ink)
        }
    }
}

@Composable
private fun BackupRow(text: String, count: String) = Segment {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().height(46.dp), verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Icon(Icons.Rounded.CheckCircle, null, tint = c.accent, modifier = Modifier.size(24.dp))
        Text(text, color = c.text, fontSize = 15.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(horizontal = 12.dp))
        Text(count, color = c.sub, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

// ------------------------------------------------------------------ About & backup

@Composable
private fun AboutSection(prefs: Prefs, engine: NavEngine) {
    val ctx = LocalContext.current
    val pkg = android.net.Uri.parse("package:" + ctx.packageName)
    var donating by remember { mutableStateOf(false) }
    if (donating) DonateDialog(LocalVw.current.dark) { donating = false }
    // (here so the crash report further down can open it too)
    var feedback by remember { mutableStateOf(false) }
    if (feedback) FeedbackDialog(engine) { feedback = false }
    SGroup(L.t("Feedback"), footer = L.t("Ideas and bug reports are very welcome, here or on GitHub and Reddit.")) {
        SItem(L.t("Feedback or a problem"), L.t("Sends a report with the app version, your unit and the last crash, so it's quick to fix")) { SButton(L.t("Report"), primary = true) { feedback = true } }
    }
    if (BuildConfig.STORE != "play") SGroup(L.t("Support Horizon Nav")) {
        SItem(L.t("Donate"), L.t("Free, no ads. Donations help keep it going (PayPal)")) { SButton(L.t("Donate"), primary = true) { donating = true } }
    }
    SGroup(L.t("Horizon Nav")) {
        SItem(L.t("Version"), BuildConfig.VERSION_NAME) { SButton(L.t("What's new")) { WhatsNewCard.reopen = true } }
        if (com.headunit.launcher.Updater.enabled) {
            SItem(L.t("Check for updates"), engine.updateStatus.ifBlank { null }) {
                val u = engine.appUpdate
                if (u != null && !engine.updateBusy) SButton(L.t("Update to {0}", u.version), primary = true) { engine.installAppUpdate() }
                else SButton(if (engine.updateBusy) L.t("Updating…") else L.t("Check now")) { engine.checkForUpdate(manual = true) }
            }
            SToggle(prefs, L.t("Look for updates by itself"), "updcheck", true, L.t("When the app opens and there's a connection (at most every half hour)"))
        }
        SItem(L.t("Setup"), L.t("Go through the first-run steps again: map key, home and work, offline maps, permissions")) { SButton(L.t("Run setup")) { prefs.put(PreferenceKeys.SETUP_DONE, false); prefs.put(PreferenceKeys.FORCESETUP, true) } }
        // (the licence's own words, so they stay in English in every language)
        SItem(L.t("Map and postcode data"), "© OpenStreetMap contributors. " + com.headunit.launcher.OfflinePostcodes.attribution() + " US ZIP codes: U.S. Census Bureau.")
    }
    SGroup(L.t("Based on")) { SItem("Horizon Nav", "benbishop028-arch · github.com/benbishop028-arch/Horizon-Maps · GPL-3.0") }
    SGroup(L.t("Permissions"), footer = L.t("While a route is running, guidance carries on when you switch apps and a notification shows. Allow notifications so it can appear.")) {
        val hasLoc = ctx.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED
        SItem(L.t("Location"), if (hasLoc) L.t("Allowed") else L.t("Not allowed: navigation needs it")) {
            SButton(L.t("App permissions"), primary = !hasLoc) { openSystemSettings(ctx, Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg) }
        }
        SItem(L.t("Location services")) { SButton(L.t("Open")) { openSystemSettings(ctx, Settings.ACTION_LOCATION_SOURCE_SETTINGS) } }
    }
    val cf = java.io.File(ctx.filesDir, "lastcrash.txt")
    var rep by remember { mutableStateOf(if (cf.exists()) cf.readText() else "") }
    // a report from before the last update (older reports have no version line, or another version's): it may well be fixed already
    val oldRep = rep.isNotBlank() && !rep.startsWith("Horizon Nav ${BuildConfig.VERSION_NAME} ")
    if (rep.isNotBlank()) SGroup(L.t("Problem report"), footer = if (oldRep) L.t("This is from an older version of the app, before your last update, so it may already be fixed. Clear it, and send a photo if it comes back.") else L.t("The app closed unexpectedly last time. Send a photo of this so it can be fixed.")) {
        Text(rep.take(900), color = LocalVw.current.text, fontSize = 10.sp, modifier = Modifier.padding(vertical = 6.dp))
        // sent the same way as Feedback (the report includes this crash and the unit's details)
        SItem(L.t("This crash"), L.t("Sends it with your unit's details, the same as Feedback")) {
            SButton(L.t("Send report"), primary = true) { feedback = true }
            SButton(L.t("Clear")) { cf.delete(); rep = "" }
        }
    }
}

/** Readable name of a country code ("UK", "Norway"...). */
internal fun countryName(cc: String): String = when (cc.uppercase()) {
    "GB" -> "UK"; "US" -> "US"; "" -> ""
    else -> java.util.Locale("", cc).getDisplayCountry(java.util.Locale.UK).ifBlank { cc }
}

/** Search limited to the country you're in (followed as you travel) or anywhere. */
internal fun searchCountryOptions(engine: NavEngine): List<Pair<String, String>> {
    val here = engine.detectedCountry
    return listOf("auto" to (if (here.isNotBlank()) "${countryName(here)} only" else L.t("My country only")), "" to L.t("Anywhere"))
}

internal fun searchCountryValue(prefs: Prefs): String = if (prefs.s(PreferenceKeys.COUNTRY, "auto").isBlank()) "" else "auto"

/**
 * Feedback: say what happened in a line or two, then send it as a GitHub issue (the browser opens with it filled in) or copy it to
 * paste anywhere (Reddit, a message). Either way the app version, unit, main settings and the last crash go with it.
 */
@Composable
private fun FeedbackDialog(engine: NavEngine, onClose: () -> Unit) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    var note by remember { mutableStateOf("") }
    // a newer version than this one? Reports from old versions are often about things already fixed, so it's offered first. The GitHub
    // build can look (the Play edition can't tell, so it only reminds)
    var newer by remember { mutableStateOf(engine.appUpdate) }
    var checked by remember { mutableStateOf(engine.appUpdate != null || !com.headunit.launcher.Updater.enabled) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (!checked) {
            newer = try { withContext(Dispatchers.IO) { com.headunit.launcher.Updater.check() } } catch (e: Exception) { null }
            checked = true
        }
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        // (scrolls: on a short, wide head unit screen the buttons were below the bottom of the screen and couldn't be reached, bluelions25 #329)
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LookDialogTitle(L.t("Feedback or a problem"), Icons.Rounded.Info)
            val nv = newer
            if (nv != null) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Warn.copy(alpha = 0.16f)).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(L.t("A newer version ({0}) is available", nv.version), color = c.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text(L.t("Please update first and see if the problem is still there before sending a report. It may already be fixed."), color = c.text, fontSize = 14.sp)
                if (engine.updateStatus.isNotBlank()) Text(engine.updateStatus, color = c.sub, fontSize = 13.sp)
                else Row { SButton(L.t("Update now"), primary = true) { if (engine.appUpdate == null) engine.appUpdate = nv; engine.installAppUpdate() } }
            } else if (!com.headunit.launcher.Updater.enabled) Text(
                L.t("Before sending, check Google Play for a newer version and see if the problem is still there."), color = c.sub, fontSize = 13.sp)
            Text(L.t("What happened, or what would you like? Where you were and what you tapped helps."), color = c.sub, fontSize = 14.sp)
            SField(note, { note = it.take(600) }, placeholder = L.t("e.g. Rerouted the wrong way near Southampton"), width = 516.dp, fill = true)
            Text(L.t("Sent with it: the app version, your head unit, the main settings, your downloaded areas and the last crash (no places or API keys)."), color = c.sub, fontSize = 13.sp)
            // (the buttons every pop-up has: the main one full width, the others under it)
            LookDialogButtons(if (newer != null) L.t("Send anyway") else L.t("Send on GitHub"), {
                    val title = note.lineSequence().firstOrNull()?.take(80)?.ifBlank { null } ?: L.t("Report from Horizon Nav {0}", com.headunit.launcher.BuildConfig.VERSION_NAME)
                    // a link has a length limit, so a very long report is cut down (Copy always has all of it)
                    val body = engine.feedbackReport(note).take(5000)
                    val url = "https://github.com/${BuildConfig.UPDATE_REPO}/issues/new?title=" + android.net.Uri.encode(title) + "&body=" + android.net.Uri.encode(body)
                    try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (e: Exception) { engine.toast(L.t("No browser on this unit: use Copy instead"), 3500) }
                    onClose()
                }, others = listOf(
                    L.t("Copy") to {
                        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                        cm?.setPrimaryClip(android.content.ClipData.newPlainText(L.t("Horizon Nav report"), engine.feedbackReport(note)))
                        engine.toast(L.t("Report copied: paste it into a message or a Reddit comment"), 3500)
                    },
                    L.t("Close") to onClose,
                ))
        }
    }
}

/**
 * "Request a language": the language wanted (and anything else) goes to GitHub as an issue, filled in, from the browser. The
 * title and the details stay in English so they can be read there; only what the person typed is theirs.
 */
@Composable
private fun LanguageRequestDialog(engine: NavEngine, onClose: () -> Unit) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    var lang by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var helper by remember { mutableStateOf(false) }
    androidx.compose.ui.window.Dialog(onDismissRequest = onClose) {
        // (scrolls: on a short, wide head unit screen the buttons were below the bottom of the screen and couldn't be reached, bluelions25 #329)
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().clip(Look.PanelShape).background(c.panel).verticalScroll(rememberScrollState()).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            LookDialogTitle(L.t("Request a language"), Icons.Rounded.VolumeUp)
            Text(L.t("Which language would you like Horizon Nav in? If you can speak it, say so: you could help check the wording."), color = c.sub, fontSize = 14.sp)
            SField(lang, { lang = it.take(40) }, placeholder = L.t("e.g. Swedish"), width = 516.dp, fill = true)
            SField(note, { note = it.take(400) }, placeholder = L.t("Anything else (optional)"), width = 516.dp, fill = true)
            Row(Modifier.fillMaxWidth().pressClick { helper = !helper }, verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.Checkbox(helper, { helper = it })
                Text(L.t("I can help check the wording"), color = c.text, fontSize = 15.sp)
            }
            Text(L.t("Opens GitHub with the request filled in: tap Submit there to send it."), color = c.sub, fontSize = 13.sp)
            LookDialogButtons(L.t("Send on GitHub"), send@{
                    val want = lang.trim()
                    if (want.isEmpty()) { engine.toast(L.t("Type the language first"), 2500); return@send }
                    val phone = java.util.Locale.getDefault()
                    val body = buildString {
                        append("**Language requested:** ").append(want).append("\n\n")
                        append("**Can help check the wording:** ").append(if (helper) "yes" else "no").append("\n\n")
                        if (note.isNotBlank()) append("**Notes:** ").append(note.trim()).append("\n\n")
                        append("---\n")
                        append("Phone language: ").append(phone.getDisplayName(java.util.Locale.ENGLISH)).append(" (").append(phone.toLanguageTag()).append(")\n")
                        append("App language: ").append(L.lang).append("\n")
                        append("Horizon Nav ").append(BuildConfig.VERSION_NAME).append("\n")
                        append("_Sent from Settings › Sound & voice › Request a language_")
                    }
                    val title = "Language request: " + want
                    val url = "https://github.com/${BuildConfig.UPDATE_REPO}/issues/new?title=" + android.net.Uri.encode(title) + "&body=" + android.net.Uri.encode(body)
                    try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) }
                    catch (e: Exception) { engine.toast(L.t("No browser on this unit: use Copy instead"), 3500) }
                    onClose()
                }, others = listOf(L.t("Close") to onClose))
        }
    }
}

// ------------------------------------------------------------------ pictures for the choices, and the map preview

private fun androidx.compose.ui.graphics.drawscope.DrawScope.speedPicture(id: String, c: Vw) {
    val w = size.width; val h = size.height
    drawRect(Color(0xFF2A3042))
    // the cards on the left, the speed sign on the right at the chosen height
    drawRoundRect(Color(0xFF3A4256), androidx.compose.ui.geometry.Offset(w * 0.06f, h * 0.1f), androidx.compose.ui.geometry.Size(w * 0.36f, h * 0.3f), androidx.compose.ui.geometry.CornerRadius(6f))
    drawRoundRect(Color(0xFF3A4256), androidx.compose.ui.geometry.Offset(w * 0.06f, h * 0.7f), androidx.compose.ui.geometry.Size(w * 0.5f, h * 0.22f), androidx.compose.ui.geometry.CornerRadius(6f))
    val cy = when (id) { "top" -> h * 0.24f; "middle" -> h * 0.5f; else -> h * 0.76f }
    val ctr = androidx.compose.ui.geometry.Offset(w * 0.82f, cy)
    drawCircle(Color.White, h * 0.17f, ctr)
    drawCircle(Color(0xFFE0202A), h * 0.17f, ctr, style = androidx.compose.ui.graphics.drawscope.Stroke(h * 0.05f))
}

/**
 * The real map at the top of the map settings pages, so every change shows as it's made. Day / Night show it in that light for a
 * moment (to check the night colours in daylight); Now, or leaving, goes back. It can't be dragged, so the map stays where it was.
 */
@Composable
private fun SettingsMapPreview(engine: NavEngine, heightDp: Int) {
    val c = LocalVw.current
    // (shared with the Custom theme's Day / Night tabs, so the preview shows the one being edited)
    var mode by PreviewLight::mode
    androidx.compose.runtime.DisposableEffect(mode) {
        engine.map.forceLight(when (mode) { "day" -> "day"; "night" -> "night"; else -> null })
        onDispose { }
    }
    androidx.compose.runtime.DisposableEffect(Unit) { engine.previewInSettings(true); onDispose { engine.map.forceLight(null); PreviewLight.mode = "now"; engine.previewInSettings(false) } }
    Box(Modifier.fillMaxWidth().widthIn(max = 820.dp).height(heightDp.dp).padding(bottom = 10.dp).clip(RoundedCornerShape(28.dp))) {
        MapHost(engine.map, Modifier.fillMaxSize(), cornerDp = 28)
        // (touches stop here: the preview only shows)
        Box(Modifier.fillMaxSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent().changes.forEach { it.consume() } } })
        // day, night or as it is now, along the bottom
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            val tabs = listOf("day" to L.t("Day"), "night" to L.t("Night"), "now" to L.t("Now"))
            tabs.forEachIndexed { i, (id, label) ->
                val sel = id == mode
                val spec: androidx.compose.animation.core.AnimationSpec<androidx.compose.ui.unit.Dp> = if (com.headunit.launcher.AppLook.anim) springMenu(0.6f, 420f) else androidx.compose.animation.core.snap()
                val a by androidx.compose.animation.core.animateDpAsState(if (sel || i == 0) 20.dp else 8.dp, spec, label = "left")
                val b by androidx.compose.animation.core.animateDpAsState(if (sel || i == 2) 20.dp else 8.dp, spec, label = "right")
                val back by androidx.compose.animation.animateColorAsState(if (sel) c.accent else c.bg.copy(alpha = 1f), label = "tab")
                MorphBox(back, a.coerceAtLeast(0.dp), Modifier.weight(1f).height(40.dp), { mode = id }, endCorner = b.coerceAtLeast(0.dp)) { Text(label, color = if (sel) accentInk(c) else c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
            }
        }
    }
}


/**
 * Android Auto: the turn card keeps the size it was given with its own sliders (width, height, arrow): the Overall size at that
 * moment is kept, and the card is drawn at that whatever Overall size becomes later. All three back at 100% and it follows
 * Overall size again (changing Overall size undid the turn card's own sizes each time, by email).
 */
internal fun pinTurnCard(prefs: Prefs) {
    val plain = listOf(PreferenceKeys.CAR_TURN_ARROW, PreferenceKeys.CAR_TURN_WIDTH, PreferenceKeys.CAR_TURN_HEIGHT).all { prefs.i(it, 100) == 100 }
    prefs.put(PreferenceKeys.CAR_TURN_AT_SCALE, if (plain) 0 else prefs.i(PreferenceKeys.CARSCALE, 100).coerceIn(40, 300))
}

/** "Song and artwork": allow the notification access that lets the app see what's playing. */
@Composable
private fun SongAccessRow() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // (checked again every couple of seconds while this shows, so it changes when you come back from Android's page)
    var granted by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.headunit.launcher.MediaNow.accessGranted(ctx)) }
    androidx.compose.runtime.LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(2000); granted = com.headunit.launcher.MediaNow.accessGranted(ctx) } }
    SItem(L.t("Song and artwork"), L.t("Shows what's playing. Needs notification access, the same as home screen apps use for their media controls"),
        onClick = { com.headunit.launcher.MediaNow.openAccessSettings(ctx) }) {
        if (granted) Text(L.t("Allowed"), color = LocalVw.current.sub, fontSize = 14.sp) else SButton(L.t("Allow")) { com.headunit.launcher.MediaNow.openAccessSettings(ctx) }
    }
}
