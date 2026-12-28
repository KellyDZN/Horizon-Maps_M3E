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
import com.headunit.launcher.DriveHead
import com.headunit.launcher.MyRoute
import com.headunit.launcher.MyRoutes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * The settings for your places, your own routes and your drives: what's saved stands there as it looks on the start page, a tap opens it.
 */

/** A place or contact being changed over the settings. */
internal object PlaceSheet { var draft by mutableStateOf<PlaceDraft?>(null) }

/** A card that rises from the bottom over the page; it can be pulled down again. */
@Composable
internal fun RiseSheet(gone: () -> Unit, content: @Composable ColumnScope.(() -> Unit) -> Unit) {
    val c = LocalVw.current; val scope = rememberCoroutineScope()
    val shown = remember { Animatable(if (AppLook.anim) 0f else 1f) }
    var leaving by remember { mutableStateOf(false) }
    fun close() { if (leaving) return; leaving = true; scope.launch { if (AppLook.anim) shown.animateTo(0f, tween(210)); gone() } }
    LaunchedEffect(Unit) { shown.animateTo(1f, spring(0.82f, 360f)) }
    androidx.activity.compose.BackHandler(!leaving) { close() }
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = shown.value.coerceIn(0f, 1f) }.background(Color.Black.copy(alpha = 0.55f)).clickable(remember { MutableInteractionSource() }, null) { close() })
    Box(Modifier.fillMaxSize().imePadding(), Alignment.BottomCenter) {
        Column(Modifier.widthIn(max = 620.dp).fillMaxWidth().graphicsLayer { translationY = (1f - shown.value) * size.height }.background(c.bg.copy(alpha = 1f), RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
            .pointerInput(Unit) { detectTapGestures { } }.navigationBarsPadding().padding(start = 14.dp, end = 14.dp, top = 18.dp, bottom = 14.dp)) { content { close() } }
    }
}

@Composable
internal fun PlaceSheetHost(engine: NavEngine) {
    val d = PlaceSheet.draft ?: return
    key(d) { RiseSheet({ if (PlaceSheet.draft === d) PlaceSheet.draft = null }) { close -> PlaceEditor(engine, d, map = false) { close() } } }
}

private fun ends(i: Int, n: Int) = RoundedCornerShape(if (i == 0) 26.dp else 9.dp, if (i == 0) 26.dp else 9.dp, if (i == n - 1) 26.dp else 9.dp, if (i == n - 1) 26.dp else 9.dp)

/** A sign on a ground of its own colour. */
@Composable
internal fun SignBox(icon: ImageVector, tint: Color, size: Int = 46) {
    val c = LocalVw.current
    Box(Modifier.size(size.dp).background(tint.copy(alpha = 0.2f).compositeOver(c.surface2), RoundedCornerShape((size * 0.36f).dp)), Alignment.Center) { Icon(icon, null, tint = tint.read(), modifier = Modifier.size((size * 0.56f).dp)) }
}

/** Something that can't be taken back: the first tap asks, the second does it. */
@Composable
internal fun Twice(text: String, act: () -> Unit) {
    var sure by remember { mutableStateOf(false) }
    LaunchedEffect(sure) { if (sure) { kotlinx.coroutines.delay(4000); sure = false } }
    SButton(if (sure) L.t("Tap again to confirm") else text, danger = true) { if (sure) { sure = false; act() } else sure = true }
}

@Composable
internal fun PlacesPage(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current; val ctx = LocalContext.current; val pl = engine.places
    val spots = savedSpots(engine)
    // home and work, large
    Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.spacedBy(3.dp)) {
        spots.filter { it.icon == "home" || it.icon == "work" }.filter { it.draft?.kind == it.icon }.forEachIndexed { i, s ->
            val (icon, tint) = placeSign(s.icon)
            val hit = LocalSettingHighlight.current == (if (s.icon == "home") "Home" else "Work")
            MorphBox(if (s.place != null) tint.copy(alpha = 0.16f).compositeOver(c.surface2) else c.surface2, if (i == 0) 28.dp else 9.dp, Modifier.weight(1f).height(132.dp).then(if (hit) Modifier.border(3.dp, c.accent, RoundedCornerShape(24.dp)) else Modifier),
                { PlaceSheet.draft = s.draft }, endCorner = if (i == 0) 9.dp else 28.dp) { p ->
                Column(Modifier.fillMaxSize().padding(16.dp), Arrangement.SpaceBetween) {
                    Icon(icon, null, tint = tint.read(), modifier = Modifier.size(36.dp).turning(p, -8f))
                    Column { Words(s.label, 18.sp, c.text); Words(s.place?.sub?.ifBlank { null } ?: L.t(if (s.place != null) "Saved" else "Not set"), 13.sp, c.sub, weight = FontWeight.Bold) }
                }
            }
        }
    }
    // your own places, the starred ones first on the start page
    PageTitle(L.t("Your places"))
    val raw = prefs.s(PreferenceKeys.PLACES_CUSTOM, ""); val mine = remember(raw) { pl.customs() }
    val own = spots.filter { it.draft?.kind == "place" && it.draft?.fav == null }.associateBy { it.label }; val favs = spots.filter { it.draft?.fav != null }
    val rows = mine.size + favs.size
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.spacedBy(3.dp)) {
        mine.forEachIndexed { i, m -> key(m.label) {
            PlaceRow(m.icon.ifBlank { "star" }, m.label, m.place.name + (if (m.place.sub.isNotBlank()) ", " + m.place.sub else ""), ends(i, rows + 1), { PlaceSheet.draft = own[m.label]?.draft }, Modifier.glides()) {
                if (i > 0) Small(ArrowUp, L.t("Move up"), c.sub) { pl.moveCustom(m.label, -1) }
                Small(BoldGlyphs.star, L.t(if (m.pinned) "Shown next to Home and Work" else "Not shown next to Home and Work"), if (m.pinned) Color(0xFFFFC53D) else c.sub.copy(alpha = 0.45f)) { pl.setPinned(m.label, !m.pinned) }
            }
        } }
        favs.forEachIndexed { i, s -> key("f", s.label, i) { PlaceRow("heart", s.label, s.place?.sub.orEmpty(), ends(mine.size + i, rows + 1), { PlaceSheet.draft = s.draft }) { } } }
        val solid = c.accent.copy(alpha = 0.24f).compositeOver(c.surface2)
        Row(Modifier.fillMaxWidth().pressClick { PlaceSheet.draft = PlaceDraft("place") }.clip(ends(rows, rows + 1)).background(solid).height(60.dp), Arrangement.Center, Alignment.CenterVertically) {
            Icon(BoldGlyphs.plus, null, tint = c.accent.read(), modifier = Modifier.size(23.dp)); Words(L.t("Add a place"), 16.5.sp, c.accent.read(), Modifier.padding(start = 9.dp))
        }
    }
    PageTitle(L.t("Contacts"))
    val people = savedContacts(engine)
    Box(Modifier.padding(bottom = 16.dp)) { TileRow(people.size, contacts = true, onNew = { PlaceSheet.draft = PlaceDraft("contact") }) { i, m, corner ->
        val k = people[i]; val open = { PlaceSheet.draft = PlaceDraft("contact", k.name, k.place, contact = k) }
        ContactTile(engine, k, m, corner, open, open)
    } }
    SGroup(L.t("Start page")) { SToggle(prefs, L.t("Your places next to Home and Work"), PreferenceKeys.ROW_PLACES, true, L.t("Only the starred ones show there")) }
    SGroup(L.t("Places from other apps")) {
        SItem(L.t("Google Maps links")) { SButton(L.t("Open by default")) {
            val pkg = android.net.Uri.parse("package:" + ctx.packageName)
            openSystemSettings(ctx, if (android.os.Build.VERSION.SDK_INT >= 31) android.provider.Settings.ACTION_APP_OPEN_BY_DEFAULT_SETTINGS else android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
        } }
    }
    SGroup(L.t("Tidy up")) {
        val seen = prefs.s(PreferenceKeys.PLACES_RECENT, "")
        SItem(L.t("Recent destinations"), remember(seen) { pl.recents().size }.toString()) { Twice(L.t("Clear")) { pl.clearHistory(); engine.habits.clear() } }
        if (favs.isNotEmpty()) SItem(L.t("Remove every favourite"), favs.size.toString()) { Twice(L.t("Remove all")) { pl.clearFavourites() } }
    }
}

private val ArrowUp: ImageVector get() = SetGlyphs.arrow

@Composable
private fun PlaceRow(sign: String, name: String, sub: String, shape: RoundedCornerShape, open: () -> Unit, modifier: Modifier = Modifier, end: @Composable () -> Unit) {
    val c = LocalVw.current; val (icon, tint) = placeSign(sign)
    Row(modifier.fillMaxWidth().clip(shape).background(c.surface2).clickable { open() }.heightIn(min = 68.dp).padding(start = 12.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        SignBox(icon, tint)
        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) { Words(name, 16.5.sp, c.text); if (sub.isNotBlank()) Words(sub, 13.sp, c.sub, weight = FontWeight.Bold) }
        end()
    }
}

@Composable
private fun Small(icon: ImageVector, name: String, tint: Color, act: () -> Unit) = Box(Modifier.size(44.dp).pressClick(act), Alignment.Center) { Icon(icon, name, tint = tint, modifier = Modifier.size(23.dp)) }

/** The name over tiles and rows that stand without a group. */
@Composable
internal fun PageTitle(text: String) = Text(text, color = LocalPageLook.current?.tint?.read() ?: LocalVw.current.sub, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 10.dp, bottom = 7.dp))

// ------------------------------------------------------------------ your own routes

@Composable
internal fun RoutesPage(prefs: Prefs, engine: NavEngine, onShown: () -> Unit) {
    val c = LocalVw.current; val ctx = LocalContext.current
    LaunchedEffect(Unit) { withContext(Dispatchers.IO) { MyRoutes.all(ctx.applicationContext) } }
    val list = MyRoutes.list; var open by rememberSaveable { mutableStateOf("") }
    if (list.isEmpty()) Nothing(BoldGlyphs.route, L.t("Save a route on the arrival card and it appears here"))
    else Column(Modifier.fillMaxWidth().padding(bottom = 16.dp), Arrangement.spacedBy(3.dp)) {
        list.forEachIndexed { i, r -> key(r.id) { RouteRow(engine, r, ends(i, list.size), open == r.id, { open = if (open == r.id) "" else r.id }, onShown) } }
    }
    SGroup(null) { Pick(L.t("When a saved route fits"), listOf("offer" to L.t("Ask first"), "start" to L.t("Straight away"), "off" to L.t("Off")), prefs.s(PreferenceKeys.MY_ROUTES, "offer")) { prefs.put(PreferenceKeys.MY_ROUTES, it) } }
}

/** Nothing there yet: a sign and a line about how something gets here. */
@Composable
private fun Nothing(icon: ImageVector, text: String) {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).background(c.surface2, RoundedCornerShape(28.dp)).padding(horizontal = 26.dp, vertical = 30.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = c.accent.read(), modifier = Modifier.size(46.dp))
        Text(text, color = c.sub, fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
private fun RouteRow(engine: NavEngine, r: MyRoute, shape: RoundedCornerShape, open: Boolean, flip: () -> Unit, onShown: () -> Unit) {
    val c = LocalVw.current; val ctx = LocalContext.current
    var naming by remember(r.id) { mutableStateOf(false) }; var name by remember(r.id, r.name) { mutableStateOf(r.name) }
    Column(Modifier.fillMaxWidth().clip(shape).background(c.surface2)) {
        Row(Modifier.fillMaxWidth().clickable { flip() }.heightIn(min = 68.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            SignBox(BoldGlyphs.route, c.accent)
            Column(Modifier.weight(1f).padding(horizontal = 13.dp)) { Words(r.name, 16.5.sp, c.text)
                Words(Geo.fmtDist(r.len, engine.imperial) + " · " + remember(r.at) { java.text.SimpleDateFormat("d. MMM", L.locale).format(java.util.Date(r.at)) }, 13.sp, c.sub, weight = FontWeight.Bold) }
            val turn = animateFloatAsState(if (open) 180f else 0f, if (AppLook.anim) spring(0.6f, 420f) else snap(), label = "turn")
            Icon(BoldGlyphs.down, null, tint = c.sub, modifier = Modifier.size(22.dp).graphicsLayer { rotationZ = turn.value })
        }
        Reveal(open) { Column(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
            if (naming) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) { SField(name, { name = it.take(60) }, fill = true) }
                SButton(L.t("Save"), primary = true) { MyRoutes.rename(ctx, r.id, name); naming = false }
            } else Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SButton(L.t("Show"), primary = true) { engine.showMyRoute(r.id); onShown() }
                SButton(L.t("Rename")) { naming = true }
                Twice(L.t("Delete")) { MyRoutes.delete(ctx, r.id) }
            }
        } }
    }
}

// ------------------------------------------------------------------ your drives

private const val DAY = 86_400_000L

@Composable
internal fun DrivesSettings(engine: NavEngine) {
    val c = LocalVw.current; val d = engine.drives
    val list by produceState<List<DriveHead>?>(null, d.version) { value = withContext(Dispatchers.IO) { d.store.all() } }
    val all = list ?: return
    if (all.isEmpty()) { Nothing(BoldGlyphs.route, L.t("Your drives appear here by themselves")); return }
    val today = remember { java.util.Calendar.getInstance().apply { for (f in listOf(java.util.Calendar.HOUR_OF_DAY, java.util.Calendar.MINUTE, java.util.Calendar.SECOND, java.util.Calendar.MILLISECOND)) set(f, 0) }.timeInMillis }
    val month = remember(all) { all.filter { it.id >= today - 29 * DAY } }
    val days = remember(all) { (6 downTo 0).map { n -> val a = today - n * DAY; java.text.SimpleDateFormat("EEE", L.locale).format(java.util.Date(a + DAY / 2)).trimEnd('.').take(3) to all.filter { it.id >= a && it.id < a + DAY }.sumOf { it.metres } } }
    val far = month.sumOf { it.metres }; val secs = month.sumOf { it.drive }; val k = if (engine.imperial) 2.23694 else 3.6
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).background(c.surface2, RoundedCornerShape(28.dp)).padding(horizontal = 18.dp, vertical = 16.dp)) {
        Words(L.t("Last 30 days"), 14.sp, c.accent.read(), Modifier.padding(bottom = 8.dp))
        Row { for ((v, n) in listOf(Geo.fmtDist(far, engine.imperial) to L.t("driven"), (if (secs < 3600) "${secs / 60} min" else "%d:%02d h".format(secs / 3600, secs % 3600 / 60)) to L.t("at the wheel"),
                (if (secs > 0) "${Math.round(far / secs * k)}" else "–") + (if (engine.imperial) " mph" else " km/h") to L.t("average"))) Column(Modifier.weight(1f)) { Words(v, 21.sp, c.text); Words(n, 13.sp, c.sub, weight = FontWeight.Bold) } }
        val most = days.maxOf { it.second }; var grown by remember { mutableStateOf(!AppLook.anim) }; LaunchedEffect(Unit) { kotlinx.coroutines.delay(260); grown = true }
        Row(Modifier.fillMaxWidth().padding(top = 14.dp).height(100.dp), verticalAlignment = Alignment.Bottom) {
            for ((name, v) in days) {
                val tall by animateFloatAsState(if (grown && most > 0) (v / most).toFloat() else 0f, if (AppLook.anim) spring(0.7f, 260f) else snap(), label = "bar")
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(30.dp, (7f + 65f * tall.coerceIn(0f, 1.1f)).dp).background(if (v <= 0.0) c.sub.copy(alpha = 0.25f) else if (v == most) c.accent else c.accent.copy(alpha = 0.5f), RoundedCornerShape(10.dp)))
                    Words(name, 12.sp, c.sub, Modifier.padding(top = 5.dp), FontWeight.Bold)
                }
            }
        }
    }
    val last = all.take(5)
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(3.dp)) {
        last.forEachIndexed { i, h -> key(h.id) { DriveRow(engine, h, ends(i, last.size + 1)) } }
        Row(Modifier.fillMaxWidth().pressClick { d.show(null) }.clip(ends(last.size, last.size + 1)).background(c.accent.copy(alpha = 0.24f).compositeOver(c.surface2)).height(60.dp), Arrangement.Center, Alignment.CenterVertically) {
            Words(L.t("All drives") + " · ${all.size}", 16.5.sp, c.accent.read()) }
    }
}

@Composable
private fun DriveRow(engine: NavEngine, h: DriveHead, shape: RoundedCornerShape) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().clip(shape).background(c.surface2).clickable { engine.drives.show(h.id) }.heightIn(min = 70.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 10.dp)) { Words(driveTitle(h), 16.5.sp, c.text); Words(driveDay(h.id) + " · " + Geo.fmtDist(h.metres, engine.imperial) + " · " + Geo.fmtDur(h.drive.toDouble()), 13.sp, c.sub, weight = FontWeight.Bold) }
        h.net?.let { n -> val g = gainLoss(); val ink = (if (n < 0) g.loss else g.gain).read(); val s = Math.abs(Math.round(n)).toInt()
            Box(Modifier.height(32.dp).background(ink.copy(alpha = 0.17f), CircleShape).padding(horizontal = 11.dp), Alignment.Center) { Words((if (n < 0) "−" else "+") + "%d:%02d".format(s / 60, s % 60), 14.sp, ink) } }
    }
}
