
package com.headunit.launcher.ui

import androidx.compose.material.icons.rounded.Check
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
import androidx.compose.ui.input.nestedscroll.nestedScroll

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
    Section(L.t("Avoid"), ""),
    Section(L.t("Turn card"), ""),
    Section(L.t("Alerts"), L.t("Speed, cameras, hazards, reports")),
    Section(L.t("Sound & voice"), L.t("Spoken directions and volume")),
    Section(L.t("While driving"), ""),
    Section(L.t("Places"), ""),
    Section(L.t("Fuel"), L.t("Consumption") + ", " + L.t("Fuel prices")),
    Section(L.t("Offline maps"), ""),
    Section(L.t("Sizes"), ""),
    Section(L.t("Android Auto"), ""),
    Section(L.t("Performance"), ""),
    Section(L.t("Keys & accounts"), ""),
    Section(L.t("Version"), ""),
    Section(L.t("Language"), ""),
    Section("HUD", ""),
    Section(L.t("Backup"), ""),
    Section(L.t("Lanes"), ""),
    Section(L.t("App colours"), ""),
    Section(L.t("Country roads"), ""),
    Section(L.t("Suggestions"), ""),
    Section(L.t("Routes"), ""),
    Section(L.t("Drives"), ""),
    Section(L.t("Setup"), ""),
)

/** Lets a row in one page open another page (and light up the setting there): the page number, and the setting's title. */
internal val LocalSettingsGo = androidx.compose.runtime.compositionLocalOf<(Int, String?) -> Unit> { { _, _ -> } }

/** Every setting in one screen: sections on the left, the chosen section on the right, in the map screen's soft style. */
@Composable
fun SettingsScreen(prefs: Prefs, engine: NavEngine, onClose: () -> Unit) {
    val base = LocalVw.current
    val v = remember(base) { settingsVw(navVw(base)) }
    CompositionLocalProvider(LocalVw provides v, LocalMapVw provides remember(base) { navVw(base) }) {
        Box(Modifier.fillMaxSize()) { SettingsBody(prefs, engine, onClose); PresetEditor.open?.let { from -> androidx.compose.runtime.key(from) { PresetCreator(prefs, from) } }; if (GainPage.open) GainSettings(prefs, engine); if (PacePage.open) PaceSettings(prefs, engine); PlaceSheetHost(engine) }
    }
}

/** Set as the settings are opened from a card on the map: straight to the page in "settingscat" instead of the list. */
internal object SettingsJump {
    private var on = false
    fun to(prefs: Prefs, page: Int) { prefs.put("settingscat", page); on = true }
    fun take(): Boolean = on.also { on = false }
}

@Composable
private fun SettingsBody(prefs: Prefs, engine: NavEngine, onClose: () -> Unit) {
    val c = LocalVw.current
    // opens on the page you were last on (kept between visits)
    var cat by rememberSaveable { mutableIntStateOf(prefs.i("settingscat", 0).let { v -> if (settingsCats.any { v in it.tabs }) v else 0 }) }
    androidx.compose.runtime.LaunchedEffect(cat) { prefs.put("settingscat", cat) }
    // portrait / narrow: one pane at a time (the section list, or the open section with a back arrow)
    val narrowS = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 720
    var showList by rememberSaveable { mutableStateOf(!SettingsJump.take()) }
    val pageBack = rememberBackProgress(narrowS && !showList) { showList = true }
    // (the blocks of a page rise as it opens)
    val rise = remember { Glide(1f) }
    androidx.compose.runtime.LaunchedEffect(showList) {
        if (showList || !narrowS || !com.headunit.launcher.AppLook.anim) { rise.value = 1f; return@LaunchedEffect }
        rise.value = 0f; repeat(5) { androidx.compose.runtime.withFrameNanos { } }
        rise.to(1f, 0.66f, 130f)
    }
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
    // (a row of designs or a slider at its end mustn't pull the page along)
    val stays = remember { object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
        // (one that didn't move at all passes the swipe on to the pages)
        var moved = false
        override fun onPostScroll(consumed: androidx.compose.ui.geometry.Offset, available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
            if (kotlin.math.abs(consumed.x) > 0.5f) moved = true
            return if (moved) androidx.compose.ui.geometry.Offset(available.x, 0f) else androidx.compose.ui.geometry.Offset.Zero
        }
        override suspend fun onPostFling(consumed: androidx.compose.ui.unit.Velocity, available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
            val was = moved; moved = false
            return if (was) androidx.compose.ui.unit.Velocity(available.x, 0f) else androidx.compose.ui.unit.Velocity.Zero
        }
    } }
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
                matches.forEachIndexed { n, r ->
                    Column(
                        Modifier.rise(n).fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable {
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
          // (the pages of a category lie beside each other: swiped, or picked with the pills)
          val pager = androidx.compose.runtime.key(catOf(cat)) { androidx.compose.foundation.pager.rememberPagerState(here.tabs.indexOf(cat).coerceAtLeast(0)) { here.tabs.size } }
          androidx.compose.runtime.LaunchedEffect(pager, cat) {
              val to = here.tabs.indexOf(cat)
              if (to >= 0 && to != pager.targetPage) { if (com.headunit.launcher.AppLook.anim) pager.animateScrollToPage(to, animationSpec = springMenu(0.9f, 380f)) else pager.scrollToPage(to) }
          }
          // (wherever it comes to rest is the page that's on, also when a swipe is taken back or a tap is interrupted)
          androidx.compose.runtime.LaunchedEffect(pager) {
              androidx.compose.runtime.snapshotFlow { if (pager.isScrollInProgress) -1 else pager.currentPage }.collect { p -> here.tabs.getOrNull(p)?.let { if (cat != it) { cat = it; highlight = null } } }
          }
          val tabScope = rememberCoroutineScope()
          // (the pages beside this one are put together once it has opened, so a swipe doesn't have to wait for them)
          var beside by remember(pager) { mutableStateOf(false) }
          androidx.compose.runtime.LaunchedEffect(pager) { kotlinx.coroutines.delay(900); beside = true }
          Column(Modifier.padding(horizontal = if (narrowS) 14.dp else 0.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                if (narrowS) MorphBox(c.accent, 28.dp, Modifier.size(60.dp, 56.dp), { showList = true }) { Icon(Icons.Rounded.ArrowBack, L.t("All settings"), tint = accentInk(c), modifier = Modifier.size(27.dp).turning(it, -20f)) }
                Words(here.title, 25.sp, c.text, Modifier.weight(1f).padding(horizontal = 13.dp))
                CatSign(here.icon, here.tone, prefs.s(PreferenceKeys.MENU_LOOK, "strong"), 52.dp)
            }
            if (here.tabs.size > 1) PageTabs(here.tabs.map { it to sections[it].title }, { pager.currentPage + pager.currentPageOffsetFraction }, here.tone) { i ->
                highlight = null; tabScope.launch { if (com.headunit.launcher.AppLook.anim) pager.animateScrollToPage(i, animationSpec = springMenu(0.86f, 330f)) else pager.scrollToPage(i) }
            }
          }
          // (one real map for all the map's tabs: it stays while they change, instead of being built anew for each)
          val pinMap = !narrowS || androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp >= 600
          if (cat in 0..3 && pinMap) Box(Modifier.padding(start = if (narrowS) 14.dp else 0.dp, end = if (narrowS) 14.dp else 0.dp, top = 8.dp)) { SettingsMapPreview(engine, if (narrowS) 170 else 210, tabs = cat != 0) }
          androidx.compose.foundation.pager.HorizontalPager(pager, Modifier.fillMaxWidth().weight(1f), pageSpacing = 10.dp, userScrollEnabled = here.tabs.size > 1, beyondViewportPageCount = if (beside && here.tabs.size > 1 && cat !in 0..3) 1 else 0,
              // (a fifth of the way is enough to go on to the next page, or a quick flick)
              flingBehavior = androidx.compose.foundation.pager.PagerDefaults.flingBehavior(pager, snapAnimationSpec = springMenu(0.86f, 330f), snapPositionalThreshold = 0.2f), key = { here.tabs.getOrElse(it) { 0 } }) { at ->
          val onNow = cat == here.tabs.getOrNull(at)
          val cat = here.tabs.getOrElse(at) { here.tabs[0] }
          val off = { if (com.headunit.launcher.AppLook.anim) pager.getOffsetDistanceInPages(at.coerceIn(0, here.tabs.lastIndex)).coerceIn(-1f, 1f) else 0f }
          CompositionLocalProvider(LocalSettingHighlight provides (if (onNow) highlight else null), LocalPageLook provides settingsCats[catOf(cat)].let { PageLook(groupTone(it.tone), it.icon) }) {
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
           Column(Modifier.fillMaxSize().graphicsLayer { val o = kotlin.math.abs(off()); val s = 1f - 0.07f * o; scaleX = s; scaleY = s; alpha = 1f - 0.45f * o }.nestedScroll(stays).padding(horizontal = if (narrowS) 14.dp else 0.dp)) {
            // portrait: the back arrow and the page name sit in a bar that stays put above everything, so going back never
            // means scrolling up first (the whole bar is the tap target)
            // the card pages show the real turn card with an example turn, and the trip card and speed sign, at the chosen sizes and
            // places, so each change can be seen as it's made, without a demo drive (ole1993)
            if ((cat == 6 || cat == 13) && narrowS && confS.screenHeightDp >= 560) TurnCardPreview(prefs, engine, sized = cat == 13)
            else if (cardsPreview && pinCards) SettingsCardsPreview(engine, car = cat == 14, maxHeightDp = cardsMaxH)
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
                if (withPreview && !pinPreview) SettingsMapPreview(engine, 170, tabs = cat != 0)
                if (cardsPreview && !pinCards) SettingsCardsPreview(engine, car = cat == 14, maxHeightDp = cardsMaxH)
                BlockColumn(Modifier.widthIn(max = 820.dp), { rise.value }, off) {
                    when (cat) {
                        0 -> MapColoursPage(prefs, engine)
                        1 -> MapFontPage(prefs, engine)
                        2 -> MapZoomPage(prefs)
                        3 -> MapPlacesPage(prefs, engine)
                        4 -> ArrowSection(prefs, engine)
                        5 -> AvoidPage(prefs)
                        6 -> TurnCardPage(prefs)
                        7 -> WarnPage(prefs)
                        8 -> VoicePage(prefs, engine)
                        9 -> WhileDrivingPage(prefs)
                        10 -> PlacesPage(prefs, engine)
                        25 -> RoutesPage(prefs, engine, onClose)
                        26 -> DrivesSettings(engine)
                        11 -> FuelPage(prefs, engine)
                        12 -> { OfflineMapsContent(prefs, engine); OfflinePlacesGroup(engine) }
                        13 -> SizesPage(prefs)
                        15 -> SpeedyPage(prefs)
                        16 -> KeysPage(prefs, engine)
                        17 -> VersionPage(engine)
                        19 -> ForkHud(prefs, engine)
                        21 -> LanePage(prefs, engine)
                        22 -> DesignPage(prefs)
                        23 -> ScenicPage(prefs)
                        24 -> SuggestPage(prefs, engine)
                        20 -> BackupSection(prefs, engine)
                        27 -> SetupPage(prefs, engine)
                        else -> LanguagePage(prefs, engine)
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
        else GrowPane(open = !showList, from = rows[catOf(cat)]?.takeIf { it.height > 20f }?.translate(-origin.x, -origin.y), card = androidx.compose.ui.graphics.lerp(c.panel, groupTone(settingsCats[catOf(cat)].tone), 0.34f), list = listPane) { Box(Modifier.fillMaxSize().backShrink(pageBack).background(c.bg)) { pagePane(Modifier.fillMaxWidth()) } }

    }
    }
}

// ------------------------------------------------------------------ Map

/** The map's colours by day and by night, how much is on it, and your own colours. */
@Composable
private fun MapColoursPage(prefs: Prefs, engine: NavEngine) {
    CompositionLocalProvider(LocalFork provides true) {
        SGroup(null) {
            DayNightRow(prefs, engine); DayPresets(prefs); MapPresets(prefs)
            SDesigns(L.t("Map detail"), null, listOf("lite" to L.t("Lite"), "labels" to L.t("Lite with labels")), prefs.mapDetail(), SampleSize(176, 100, 176, 100), { prefs.put(PreferenceKeys.MAP_DETAIL, it) }) { DetailSample(prefs, it == "labels") }
        }
        MapLooks(prefs, engine, 0)
    }
    SGroup(null) {
        SPercent(L.t("Night brightness"), "", prefs, PreferenceKeys.NIGHT_BRIGHT, 30, 200, 80, scale = 80)
        SToggle(prefs, L.t("Satellite"), "satellite", false)
    }
    SavedThemes(prefs)
    if (prefs.s(PreferenceKeys.MAP_COLOURS, "horizon") == "custom") OwnColours(prefs, engine)
}

/** Which of the two the map is in: by the sun, or always one of them; and which it is now. */
@Composable
private fun DayNightRow(prefs: Prefs, engine: NavEngine) {
    val now = prefs.s(PreferenceKeys.THEME, "auto").let { if (it == "day" || it == "night") it else "auto" }
    val dark by androidx.compose.runtime.produceState(engine.map.lightNow.let { it == "night" || it == "dusk" }, now) { while (true) { value = engine.map.lightNow.let { it == "night" || it == "dusk" }; kotlinx.coroutines.delay(700) } }
    Segment { Column(Modifier.padding(top = 13.dp)) {
        Row(Modifier.fillMaxWidth().padding(bottom = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Words(L.t("Day and night"), 16.sp, LocalVw.current.text, Modifier.weight(1f))
            ValuePill(L.t("Now") + ": " + L.t(if (dark) "Night" else "Day"))
        }
        Joined(listOf("auto" to L.t("Automatic"), "day" to L.t("Day"), "night" to L.t("Night")), now, mapOf("auto" to BoldGlyphs.clock, "day" to BoldGlyphs.sun, "night" to BoldGlyphs.moon)) { PreviewLight.mode = "now"; prefs.put(PreferenceKeys.THEME, it) }
    } }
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
        SToggle(prefs, L.t("Footpaths and tracks"), PreferenceKeys.PATHS, false)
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
        SSlider(L.t("Arrow size"), prefs.s(PreferenceKeys.ARROW_PERCENT, PreferenceKeys.ARROW_PERCENT_DEFAULT.toString()).toFloatOrNull() ?: PreferenceKeys.ARROW_PERCENT_DEFAULT.toFloat(), 60f..500f, "%", reset = PreferenceKeys.ARROW_PERCENT_DEFAULT.toFloat()) { prefs.put(PreferenceKeys.ARROW_PERCENT, it.toString()) }
    }
    SGroup(L.t("Route line")) {
        CompositionLocalProvider(LocalFork provides true) { SChoice(L.t("Route edge"), listOf("dark" to L.t("Darker"), "light" to L.t("Lighter")), prefs.s(PreferenceKeys.ROUTE_EDGE, "dark")) { prefs.put(PreferenceKeys.ROUTE_EDGE, it) } }
        SToggle(prefs, L.t("Turn arrow on the route"), "turnarrows", true, L.t("The route itself grows lighter into an arrow at the next turn"))
        SToggle(prefs, L.t("Chevrons along the route"), "routechevrons", false, L.t("Small arrows along the line when zoomed in"))
    }
}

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

// ------------------------------------------------------------------ Places & trips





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



// ------------------------------------------------------------------ Fuel & charging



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


// ------------------------------------------------------------------ Only in this version (M3E)

/** The app theme and the animation switch. */
@Composable
private fun ForkTheme(prefs: Prefs) {
    CompositionLocalProvider(LocalFork provides true) {
        AppPresets(prefs)
        SDesigns(L.t("App icon"), L.t("Always in the colours of your theme. It changes when you leave the app"),
            listOf("road" to L.t("Country road"), "route" to L.t("Start and finish"), "map" to L.t("Map view")),
            com.headunit.launcher.AppIcon.shape(prefs), SampleSize(150, 150, 200, 200), { prefs.put(PreferenceKeys.APP_ICON, it) }) { IconSample(it) }
        SToggle(prefs, L.t("Map matches the app"), PreferenceKeys.MAP_FOLLOWS, true, L.t("Picking the app's colours gives the map the same ones at night"))
        SToggle(prefs, L.t("Card outlines"), PreferenceKeys.CARD_EDGES, true, L.t("The fine light line round the cards with the dark app colours"))
        SChoice(L.t("Bottom card"), listOf("round" to L.t("Rounded"), "square" to L.t("Square"), "off" to L.t("No line")), prefs.s(PreferenceKeys.BOTTOM_CARD, "square"),
            L.t("Rounded: its lower corners like its upper ones. No line: only this card goes without its outline")) { prefs.put(PreferenceKeys.BOTTOM_CARD, it) }
        SToggle(prefs, L.t("Map waits at junctions"), PreferenceKeys.CORNER_WAIT, true, L.t("The map and your arrow turn when you do. Off: they turn towards the next road just before the junction"))
        SToggle(prefs, L.t("Animations"), PreferenceKeys.ANIMATIONS, true, L.t("Springy Material 3 Expressive movement"))
        SToggle(prefs, L.t("Vibrate on touch"), PreferenceKeys.HAPTICS, false)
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
        SGroup(null) { KeysEditor(prefs, engine) }
        SGroup(null) { PillsEditor(prefs, engine); SToggle(prefs, L.t("Weather while navigating"), PreferenceKeys.WX_HUD, true) }
        SGroup(L.t("HUD")) {
            SDesigns(L.t("Bottom bar while navigating"), null,
                listOf("n1" to "Design 1", "n2" to "Design 2", "n3" to "Design 3", "n4" to "Design 4", "n5" to "Design 5"),
                tripCardStyle(prefs), SampleSize(290, 150, 400, 207), { prefs.put(PreferenceKeys.TRIP_BAR, it) }) { MapGround(); Box(Modifier.align(Alignment.BottomCenter)) { TripCardSample(engine, it) } }
            SDesigns(L.t("Map menu, opened"), L.t("Folded it's always the slim pill with the compass"),
                listOf("grid" to "Design 1", "list" to "Design 2", "stock" to L.t("Original")),
                if (prefs.s(PreferenceKeys.MAP_KEYS, "pillar") == "stock") "stock" else prefs.s(PreferenceKeys.KEYS_MENU, "grid"), SampleSize(238, 262, 415, 457),
                { if (it == "stock") prefs.put(PreferenceKeys.MAP_KEYS, "stock") else { prefs.put(PreferenceKeys.MAP_KEYS, "pillar"); prefs.put(PreferenceKeys.KEYS_MENU, it) } }) { MapGround(); MapKeysSample(engine, it) }
            SDesigns(L.t("Mapbox logo"), L.t("Mapbox's terms ask for it to be seen, so Off is at your own risk (upright screen)"),
                listOf("pill" to L.t("Under the pill"), "bottom" to L.t("Bottom centre"), "top" to L.t("Under the turn card"), "off" to L.t("Off")),
                logoPlace(prefs), SampleSize(176, 372, 440, 930), { prefs.put(PreferenceKeys.LOGO_PLACE, it) }) { LogoSample(engine, it) }
            SDesigns(L.t("Trip values"), null,
                listOf("arc" to L.t("Arc"), "seg" to L.t("Segments"), "time" to L.t("Time large"), "off" to L.t("Off")),
                tripStyle(prefs), SampleSize(140, 126, 150, 135), { prefs.put(PreferenceKeys.TRIP_HUD, it) }) { if (it == "off") OffSample() else { MapGround(); TripHudSample(engine, it) } }
            SDesigns(L.t("Speedometer"), null,
                listOf("arc" to L.t("Arc"), "duo" to L.t("With average"), "sign" to "Design 2"),
                speedStyle(engine), SampleSize(158, 134, 190, 161), { prefs.put(PreferenceKeys.SPEED_STYLE, it) }) { MapGround(); SpeedSample(engine, it) }
            SDesigns(L.t("Speed limit signs"), null,
                listOf("u2a" to L.t("Dark line"), "u2b" to L.t("Dark line") + " · " + L.t("Capsule"), "u3a" to L.t("White edge"), "u3b" to L.t("White edge") + " · " + L.t("Capsule")),
                prefs.s(PreferenceKeys.LIMIT_LOOK, com.headunit.launcher.LimitArt.DEFAULT), SampleSize(176, 176, 220, 220), { prefs.put(PreferenceKeys.LIMIT_LOOK, it) }) { LimitSample(it) }
            SDesigns(L.t("Curves on country roads"), L.t("The speed is a comfortable one worked out from the road's shape. Signs and the road itself come first"),
                listOf("next" to L.t("Next curve"), "road" to L.t("Course of the road"), "off" to L.t("Off")),
                bendStyle(prefs), SampleSize(140, 126, 150, 135), { prefs.put(PreferenceKeys.BEND_HUD, it) }) { if (it == "off") OffSample() else { MapGround(); BendSample(it) } }
            SDesigns(L.t("Turn card design"), L.t("The next turn, its lanes and the turn list"),
                listOf("1" to "Design 1", "3" to "Design 3", "4" to "Design 4", "5" to "Design 5"),
                turnDesign(engine), SampleSize(290, 160, 400, 220), { prefs.put(PreferenceKeys.TURN_DESIGN, it) }) { MapGround(); Box(Modifier.align(Alignment.TopCenter).padding(10.dp)) { TurnSample(engine, it) } }
            SDesigns(L.t("Choosing a route"), L.t("The routes with the weather on the way (upright phone)"),
                listOf("1" to "Design 1", "3" to "Design 3", "5" to "Design 5", "6" to "Design 6"),
                routeLook(engine), SampleSize(238, 386, 400, 649), { prefs.put(PreferenceKeys.ROUTE_LOOK, it) }) { RouteSample(engine, it) }
            SDesigns(L.t("Start page"), L.t("The map in a window, with your places and contacts under it (upright screen)"),
                listOf("a1" to "Design 1", "a2" to "Design 2", "a3" to "Design 3"),
                startLook(engine), SampleSize(238, 460, 411, 794), { prefs.put(PreferenceKeys.START_LOOK, it) }) { StartSample(engine, it) }
            SDesigns(L.t("Search page"), L.t("Opens over the whole screen when you tap the search bar (upright screen)"),
                listOf("1" to "Design 1", "2" to "Design 2", "5" to "Design 5", "6" to "Design 6"),
                searchLook(engine), SampleSize(238, 386, 400, 649), { prefs.put(PreferenceKeys.SEARCH_LOOK, it) }) { SearchSample(engine, it) }
            SDesigns(L.t("Fuel, parking and toilets"), L.t("How the places found look, in the list and as pins on the map"),
                listOf("1" to "Design 1", "2" to "Design 2", "3" to "Design 3", "4" to "Design 4", "5" to "Design 5"),
                findLook(engine), SampleSize(238, 330, 400, 555), { prefs.put(PreferenceKeys.FIND_LOOK, it) }) { MapGround(); Box(Modifier.align(Alignment.BottomCenter).padding(10.dp)) { FindSample(it) } }
            SDesigns(L.t("Share live"), L.t("Where its button is on the trip card's page of stops"),
                listOf("over" to L.t("Above"), "beside" to L.t("Beside")),
                liveButton(prefs), SampleSize(270, 150, 400, 222), { prefs.put(PreferenceKeys.LIVE_BUTTON, it) }) { LiveButtonSample(it) }
            SDesigns(L.t("What's ahead on the trip card"), L.t("The last page when you swipe the card up: roadworks, jams, cameras and more, with details"),
                listOf("a" to "Design A", "b" to "Design B", "c" to "Design C"),
                eventsLook(engine), SampleSize(270, 208, 400, 308), { prefs.put(PreferenceKeys.EVENTS_LOOK, it) }) { EventsSample(engine, it) }
            SDesigns(L.t("Music player"), L.t("A cover button under the turn card while navigating. Tap it for back, pause, next and volume (upright screen)"),
                listOf("off" to L.t("Off"), "7" to "Design 7", "1" to "Design 1", "2" to "Design 2", "4" to "Design 4", "5" to "Design 5", "5b" to "Design 5B", "6" to "Design 6"),
                prefs.s(PreferenceKeys.MUSIC_HUD, "7"), SampleSize(150, 282, 225, 423), { prefs.put(PreferenceKeys.MUSIC_HUD, it) }) { if (it == "off") OffSample() else { MapGround(); MusicSample(prefs, it) } }
            if (prefs.s(PreferenceKeys.MUSIC_HUD, "7") != "off") SongAccessRow()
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


// ------------------------------------------------------------------ Performance


// ------------------------------------------------------------------ Basics


// ------------------------------------------------------------------ Keys & accounts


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
    val looks = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) Thread {
            val ok = try { ctx.contentResolver.openOutputStream(uri)?.use { it.write(com.headunit.launcher.Backup.settingsOnly(prefs).toByteArray()) } != null } catch (e: Throwable) { false }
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
    fun noPicker() = android.widget.Toast.makeText(ctx, L.t("No app on this unit can pick a file (try installing a file manager)"), android.widget.Toast.LENGTH_LONG).show()
    val n = inside; val withKeys = prefs.b(PreferenceKeys.BACKUP_KEYS, false)
    BackupCard(BoldGlyphs.heart, Color(0xFF35C8F5), L.t("Back up everything"), L.t("For a new phone or after reinstalling"), listOf(
        L.t("Settings") + " · ${remember(back) { prefs.count() }}" to true,
        L.t("Your themes") + " · ${com.headunit.launcher.ThemePresets.own(prefs).size + com.headunit.launcher.CustomLook.saved(prefs).size}" to true,
        L.t("Places") + " · ${engine.places.favourites().size + engine.places.customs().size}" to true, L.t("Contacts") + " · ${engine.places.contacts().size}" to true,
        L.t("Drives") + " · ${n?.drives ?: "…"}" to true, L.t("GPX tracks") + " · ${n?.tracks ?: "…"}" to true, L.t("Own arrow and 3D model") + " · ${n?.arrow ?: "…"}" to true, L.t("Keys & accounts") to withKeys), L.t("Back up")) {
        try { exporter.launch("m3e-maps-backup.json") } catch (e: Exception) { noPicker() }
    }
    BackupCard(BoldGlyphs.gear, c.accent, L.t("Settings only"), L.t("To send or pass on, with nothing private in it"), listOf(
        L.t("Settings") to true, L.t("App colours") to true, "HUD" to true, L.t("Your themes") to true, L.t("Places") to false, L.t("Contacts") to false, L.t("Drives") to false, L.t("Keys & accounts") to false), L.t("Save")) {
        try { looks.launch("m3e-maps-settings.json") } catch (e: Exception) { noPicker() }
    }
    NoticeButton(NoticeAct(L.t("Restore"), Icons.Rounded.Upload) {
        try { importer.launch(arrayOf("application/json", "text/plain", "*/*")) }
        catch (e: Exception) {
            try { importer2.launch(android.content.Intent(android.content.Intent.ACTION_GET_CONTENT).setType("*/*").addCategory(android.content.Intent.CATEGORY_OPENABLE)) } catch (e2: Exception) { noPicker() }
        }
    }, false, Modifier.fillMaxWidth().padding(bottom = 16.dp).height(58.dp), 29.dp, 29.dp, fill = c.surface2)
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

/** One kind of backup: what it's for, what's in it and what isn't, and its button. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun BackupCard(sign: ImageVector, tint: Color, title: String, sub: String, holds: List<Pair<String, Boolean>>, name: String, act: () -> Unit) {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().padding(bottom = 9.dp).clip(RoundedCornerShape(30.dp)).background(c.surface2).padding(15.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            SignDisc(sign, tint, 54.dp, solid = true)
            Column(Modifier.weight(1f).padding(start = 14.dp)) { Words(title, 20.sp, c.text); Text(sub, color = c.sub, fontSize = 13.5.sp, lineHeight = 17.sp, fontWeight = FontWeight.Bold) }
        }
        androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            for ((t, on) in holds) { val ink = if (on) Good else Bad
                Row(Modifier.clip(RoundedCornerShape(15.dp)).background(ink.copy(alpha = 0.16f)).padding(start = 8.dp, end = 11.dp, top = 5.dp, bottom = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    androidx.compose.material3.Icon(if (on) Icons.Rounded.Check else Icons.Rounded.Close, null, tint = ink.read(), modifier = Modifier.size(16.dp)); Words(t, 13.sp, ink.read(), Modifier.padding(start = 5.dp)) }
            }
        }
        NoticeButton(NoticeAct(name, Icons.Rounded.Download, act), true, Modifier.fillMaxWidth().height(54.dp), 27.dp, 27.dp)
    }
}

// ------------------------------------------------------------------ About & backup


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
private fun SettingsMapPreview(engine: NavEngine, heightDp: Int, tabs: Boolean = true) {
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
        // day, night or as it is now, along the bottom (the colours' page has the real switch right under it)
        if (tabs) LightTabs(listOf("day" to L.t("Day"), "night" to L.t("Night"), "now" to L.t("Now")), mode, Modifier.align(Alignment.BottomCenter)) { mode = it }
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
internal fun SongAccessRow() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    // (checked again every couple of seconds while this shows, so it changes when you come back from Android's page)
    var granted by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(com.headunit.launcher.MediaNow.accessGranted(ctx)) }
    androidx.compose.runtime.LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(2000); granted = com.headunit.launcher.MediaNow.accessGranted(ctx) } }
    SItem(L.t("Song and artwork"), L.t("Shows what's playing. Needs notification access, the same as home screen apps use for their media controls"),
        onClick = { com.headunit.launcher.MediaNow.openAccessSettings(ctx) }) {
        if (granted) Text(L.t("Allowed"), color = LocalVw.current.sub, fontSize = 14.sp) else SButton(L.t("Allow")) { com.headunit.launcher.MediaNow.openAccessSettings(ctx) }
    }
}
