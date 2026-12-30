package com.headunit.launcher.ui

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.headunit.launcher.AppLook
import com.headunit.launcher.KeyCheck
import com.headunit.launcher.L
import com.headunit.launcher.LiveShare
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.setApiKey
import com.headunit.launcher.setMapboxToken
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import kotlinx.coroutines.launch

/*
 * The guides: where to get a key and what to tap on the way, one thing at a time, and the list of what is still to be set up
 * (Settings, System, Setup). A guide lies over whatever was open and goes back to it.
 */

internal object GuideUi {
    /** The guide that's open: "github", "mapbox", "tomtom" or "waze"; null: none. */
    var now by mutableStateOf<String?>(null)
        private set
    private var after: (() -> Unit)? = null
    /** Opens one; [then] once it's been gone through to its end. */
    fun open(which: String, then: (() -> Unit)? = null) { after = then; now = which }
    fun close(done: Boolean) { now = null; val a = after; after = null; if (done) a?.invoke() }
}

private class GuideStep(val title: String, val text: String = "", val marks: List<String> = emptyList(), val art: String? = null, val site: Pair<String, String>? = null, val paste: Boolean = false, val waze: Boolean = false)

private fun nameOf(which: String) = when (which) { "github" -> "GitHub"; "mapbox" -> "Mapbox"; "tomtom" -> "TomTom"; else -> "DeWaze" }
private const val WAZE_APP = "app:com.waze"

private fun stepsOf(which: String): List<GuideStep> = when (which) {
    "github" -> listOf(
        GuideStep(L.t("Sign in to {0}", "GitHub"), L.t("A free account is enough"), site = "GitHub" to "https://github.com/login"),
        GuideStep(L.t("Get a key"), L.t("The page opens filled in."), listOf(L.t("Set Expiration to No expiration"), L.t("Tap the green button at the bottom"),
            L.t("It starts with {0}. Tap the copy sign beside it", "ghp_") + ". " + L.t("GitHub shows it only once")), "github", "GitHub" to LiveShare.KEY_PAGE),
        GuideStep(L.t("Paste a key"), paste = true))
    "mapbox" -> listOf(
        GuideStep(L.t("Sign in to {0}", "Mapbox"), L.t("A free account is enough") + ". " + L.t("Mapbox may ask for a payment card. The free allowance is enough for normal driving"), site = "Mapbox" to "https://account.mapbox.com"),
        GuideStep(L.t("Copy the key"), marks = listOf(L.t("It starts with {0}. Tap the copy sign beside it", "pk.")), art = "mapbox", site = "Mapbox" to "https://account.mapbox.com/access-tokens"),
        GuideStep(L.t("Paste a key"), paste = true))
    "tomtom" -> listOf(
        GuideStep(L.t("Sign in to {0}", "TomTom"), L.t("A free account is enough"), site = "TomTom" to "https://developer.tomtom.com"),
        GuideStep(L.t("Copy the key"), marks = listOf(L.t("Your key is on the dashboard, under Keys")), art = "tomtom", site = "TomTom" to "https://developer.tomtom.com"),
        GuideStep(L.t("Paste a key"), paste = true))
    else -> listOf(
        GuideStep("DeWaze", L.t("Waze needs the patch Share alerts with Maps. Without it nothing arrives here"), site = "GitHub" to "https://github.com/bearinmindcat/morphe-patches"),
        GuideStep(L.t("Start Waze once and leave it running"), site = "Waze" to WAZE_APP),
        GuideStep("Waze", waze = true))
}

internal fun keyOf(prefs: Prefs, which: String): String = prefs.s(when (which) { "github" -> PreferenceKeys.LIVE_KEY; "mapbox" -> PreferenceKeys.MAPBOX_TOKEN; else -> PreferenceKeys.API_KEY }, "").trim()
private fun keep(prefs: Prefs, which: String, key: String) { when (which) { "github" -> prefs.put(PreferenceKeys.LIVE_KEY, key); "mapbox" -> prefs.setMapboxToken(key); else -> prefs.setApiKey(key) } }

private fun go(ctx: Context, to: String): Boolean = try {
    val i = if (to == WAZE_APP) ctx.packageManager.getLaunchIntentForPackage("com.waze") else Intent(Intent.ACTION_VIEW, Uri.parse(to))
    if (i == null) false else { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); true }
} catch (e: Exception) { false }

/** The guide that's open, over everything. */
@Composable
internal fun GuideLayer(engine: NavEngine) {
    val which = GuideUi.now ?: return
    val base = LocalVw.current; val v = remember(base) { settingsVw(navVw(base)) }
    androidx.compose.runtime.key(which) { CompositionLocalProvider(LocalVw provides v) { GuidePage(engine, which) } }
}

@Composable
private fun GuidePage(engine: NavEngine, which: String) {
    val c = LocalVw.current; val ctx = LocalContext.current; val steps = remember { stepsOf(which) }
    var at by remember { mutableIntStateOf(0) }
    // (sent off to a page or another app: back from there, the next step is on)
    var went by remember { mutableStateOf(false) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val eye = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME && went) { went = false; if (at < steps.lastIndex) at++ } }
        owner.lifecycle.addObserver(eye); onDispose { owner.lifecycle.removeObserver(eye) }
    }
    LaunchedEffect(Unit) { if (which == "waze" && engine.prefs.s(PreferenceKeys.WAZE_ALERTS, "2") == "off") engine.prefs.put(PreferenceKeys.WAZE_ALERTS, "2") }
    fun back() { if (at > 0) at-- else GuideUi.close(false) }
    androidx.activity.compose.BackHandler { back() }
    Box(Modifier.fillMaxSize().background(c.bg.copy(alpha = 1f)).pointerInput(Unit) { detectTapGestures { } }, Alignment.TopCenter) {
        Column(Modifier.popIn(0.94f, 40.dp).widthIn(max = 560.dp).fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding().padding(horizontal = 14.dp, vertical = 12.dp), Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SignDisc(when (which) { "github" -> BoldGlyphs.live; "mapbox" -> MenuGlyphs.layers; "tomtom" -> BoldGlyphs.route; else -> BoldGlyphs.camera }, c.accent, 48.dp, solid = true)
                Column(Modifier.weight(1f).padding(horizontal = 13.dp)) {
                    Words(if (which == "github") L.t("Share live") else nameOf(which), 22.sp, c.text)
                    Words("${at + 1} / ${steps.size}", 13.5.sp, c.sub, weight = FontWeight.Bold)
                }
                MorphBox(c.surface2, 23.dp, Modifier.size(46.dp), { GuideUi.close(false) }) { p -> Icon(Icons.Rounded.Close, L.t("Close"), tint = c.text, modifier = Modifier.size(23.dp).turning(p, 90f)) }
            }
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(5.dp)) {
                for (i in steps.indices) { val h by animateDpAsState(if (i == at) 11.dp else 7.dp, spring(0.6f, 400f), label = "bar")
                    Box(Modifier.weight(if (i == at) 2f else 1f).height(11.dp), Alignment.Center) { Box(Modifier.fillMaxWidth().height(h.coerceAtLeast(4.dp)).clip(CircleShape).filled(if (i <= at) c.accent else c.surface2)) } }
            }
            AnimatedContent(at, Modifier.weight(1f).fillMaxWidth(), transitionSpec = {
                val d = if (targetState > initialState) 1 else -1
                if (!AppLook.anim) androidx.compose.animation.EnterTransition.None togetherWith androidx.compose.animation.ExitTransition.None
                else (fadeIn(tween(200, 40)) + slideInHorizontally(spring(0.78f, 320f)) { d * it / 2 }) togetherWith (fadeOut(tween(120)) + slideOutHorizontally(tween(200)) { -d * it / 3 })
            }, label = "step") { n ->
                val s = steps[n]
                if (s.paste) PasteStep(engine, which, { at-- }) { GuideUi.close(true) }
                else if (s.waze) WazeStep(engine, { at-- }) { GuideUi.close(true) }
                else Column(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 6.dp), Arrangement.spacedBy(12.dp)) {
                        Heading(s.title, s.text)
                        if (s.art != null) SiteArt(s.art)
                        s.marks.forEachIndexed { i, m -> Row(Modifier.padding(horizontal = 6.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) { Num(i + 1); Text(m, color = c.text, fontSize = 15.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).padding(top = 3.dp)) } }
                    }
                    val site = s.site
                    if (site != null) NoticeButton(NoticeAct(L.t("Open {0}", site.first), Icons.Rounded.OpenInNew) { if (go(ctx, site.second)) went = true else engine.toast(L.t("Try again"), 2500) }, true, Modifier.fillMaxWidth().height(60.dp), 30.dp, 30.dp)
                    Feet({ back() }) { at++ }
                }
            }
        }
    }
}

@Composable
private fun Heading(title: String, text: String) {
    val c = LocalVw.current
    Column(Modifier.padding(horizontal = 6.dp), Arrangement.spacedBy(5.dp)) {
        Text(title, color = c.text, fontSize = 27.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold)
        if (text.isNotEmpty()) Text(text, color = c.sub, fontSize = 15.5.sp, lineHeight = 21.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun Feet(back: () -> Unit, next: (() -> Unit)?) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) {
        NoticeButton(NoticeAct(L.t("Back"), act = back), false, Modifier.weight(1f).height(52.dp), 26.dp, if (next == null) 26.dp else 10.dp, fill = c.surface2)
        if (next != null) NoticeButton(NoticeAct(L.t("Next"), act = next), false, Modifier.weight(1f).height(52.dp), 10.dp, 26.dp, fill = c.surface2)
    }
}

@Composable
private fun Num(n: Int, modifier: Modifier = Modifier) {
    val c = LocalVw.current
    Box(modifier.size(28.dp).clip(CircleShape).filled(c.accent), Alignment.Center) { Words("$n", 15.sp, accentInk(c)) }
}

/** The service's own page in small, with what to tap ringed and numbered. (Its words are in English there too.) */
@Composable
private fun SiteArt(which: String) {
    val c = LocalVw.current; val paper = Color(0xFF0D1117); val edge = Color(0xFF30363D); val ink = Color(0xFFE6EDF3); val grey = Color(0xFF9198A1)
    val beat = rememberPulse(AppLook.anim, 900)
    @Composable fun ring(on: Boolean, shape: RoundedCornerShape, modifier: Modifier = Modifier, content: @Composable () -> Unit) =
        Box(modifier.border(if (on) 3.dp else 1.dp, if (on) c.accent.copy(alpha = 0.6f + 0.4f * beat.value) else edge, shape).padding(if (on) 3.dp else 0.dp)) { content() }
    @Composable fun token(start: String, n: Int) = Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
        Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp)).background(Color(0xFF12261E)).padding(horizontal = 12.dp, vertical = 10.dp)) { Words("$start•••••••••", 14.sp, ink) }
        ring(true, RoundedCornerShape(11.dp)) { Box(Modifier.size(34.dp), Alignment.Center) { Icon(Icons.Rounded.ContentCopy, null, tint = ink, modifier = Modifier.size(19.dp)) } }
        Num(n)
    }
    Column(Modifier.fillMaxWidth().popIn(0.92f).clip(RoundedCornerShape(26.dp)).background(paper).border(1.5.dp, edge, RoundedCornerShape(26.dp)).padding(16.dp), Arrangement.spacedBy(9.dp)) {
        if (which == "github") {
            Words("New personal access token", 16.sp, ink)
            Words("Expiration", 12.5.sp, grey, weight = FontWeight.Bold)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ring(true, RoundedCornerShape(11.dp)) { Row(Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) { Words("No expiration", 14.sp, ink); Icon(Icons.Rounded.ArrowDropDown, null, tint = grey, modifier = Modifier.size(22.dp)) } }
                Num(1)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                Box(Modifier.size(19.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xFF1F6FEB)), Alignment.Center) { Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(15.dp)) }
                Words("gist", 14.sp, ink); Words("Create gists", 12.5.sp, grey, weight = FontWeight.Bold)
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ring(true, RoundedCornerShape(12.dp)) { Box(Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF238636)).padding(horizontal = 14.dp, vertical = 8.dp)) { Words("Generate token", 14.sp, Color.White) } }
                Num(2)
            }
            token("ghp_", 3)
        } else {
            Words(if (which == "mapbox") "Access tokens" else "Keys", 16.sp, ink)
            Words(if (which == "mapbox") "Default public token" else "My first API key", 13.sp, grey, weight = FontWeight.Bold)
            token(if (which == "mapbox") "pk.eyJ1" else "", 1)
        }
    }
}

/** The key is pasted in and tried at once. */
@Composable
private fun PasteStep(engine: NavEngine, which: String, back: () -> Unit, done: () -> Unit) {
    val c = LocalVw.current; val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var key by remember { mutableStateOf(keyOf(engine.prefs, which)) }
    var busy by remember { mutableStateOf(false) }
    // (0: not tried, 1: it works, 2: it's wrong, 3: couldn't be asked)
    var said by remember { mutableIntStateOf(0) }
    fun check() {
        val k = key.filterNot { it.isWhitespace() }; if (busy || k.isEmpty()) return
        key = k; busy = true; said = 0
        scope.launch {
            val ok = KeyCheck.ok(which, k); busy = false
            said = when (ok) { true -> 1; false -> 2; else -> 3 }
            if (ok != false) keep(engine.prefs, which, k)
        }
    }
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 6.dp), Arrangement.spacedBy(14.dp)) {
            Heading(L.t("Paste a key"), nameOf(which))
            SField(key, { key = it; said = 0 }, L.t("Paste a key"), false, false, width = 560.dp, fill = true)
            if (said != 0) androidx.compose.runtime.key(said) {
                NoticeCard(if (said == 1) Icons.Rounded.Check else BoldGlyphs.warn, if (said == 1) Good else if (said == 2) Bad else Warn,
                    if (said == 1) L.t("That works!") else if (said == 2) nameOf(which) else L.t("No connection. Try again"), "", hot = true)
                if (said == 2) Text(L.t("This key isn't right. Copy it again, all of it"), color = Bad.read(), fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp))
            }
        }
        if (busy) Box(Modifier.fillMaxWidth().height(60.dp), Alignment.Center) { Loader(44.dp, c.accent) }
        else NoticeButton(if (said == 1) NoticeAct(L.t("Done"), Icons.Rounded.Check, done) else if (key.isBlank() || said == 2) NoticeAct(L.t("Paste"), Icons.Rounded.ContentPaste) {
            val clip = try { (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString().orEmpty() } catch (e: Exception) { "" }
            // (a page of text isn't a key)
            if (clip.trim().length in 8..300) { key = clip.trim(); check() }
        } else NoticeAct(L.t("Next"), Icons.Rounded.Check) { check() }, true, Modifier.fillMaxWidth().height(60.dp), 30.dp, 30.dp)
        Feet(back, null)
    }
}

/** Listens for the first word from Waze. */
@Composable
private fun WazeStep(engine: NavEngine, back: () -> Unit, done: () -> Unit) {
    val c = LocalVw.current; val on = engine.waze.connected || engine.waze.lastAt > 0L
    LaunchedEffect(on) { if (on) engine.prefs.put(PreferenceKeys.WAZE_HEARD, true) }
    Column(Modifier.fillMaxSize(), Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f).padding(top = 30.dp), Arrangement.spacedBy(20.dp), Alignment.CenterHorizontally) {
            if (on) SignDisc(Icons.Rounded.Check, Good, 96.dp, solid = true) else Loader(96.dp, c.accent)
            Text(if (on) L.t("Waze is connected") else L.t("Nothing from Waze yet"), color = c.text, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold)
        }
        NoticeButton(NoticeAct(L.t("Done"), Icons.Rounded.Check, done), on, Modifier.fillMaxWidth().height(60.dp), 30.dp, 30.dp, fill = if (on) null else c.surface2)
        Feet(back, null)
    }
}

// ------------------------------------------------------------------ what's still to be set up

private class SetupItem(val name: String, val sub: String, val icon: ImageVector, val tint: Color, val done: Boolean, val act: () -> Unit)

private fun hasLocation(ctx: Context) = ctx.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) == android.content.pm.PackageManager.PERMISSION_GRANTED

/** How many of the five things the app wants set up are there. */
internal fun setupDone(ctx: Context, engine: NavEngine): Int = listOf(hasLocation(ctx), engine.hasMapbox, engine.hasKey, engine.places.slot("home") != null || engine.places.slot("work") != null, engine.live.hasKey).count { it }
internal const val SETUP_ALL = 5

/** Settings, System, Setup: each thing with a tick, or a guide that leads there. */
@Composable
internal fun SetupPage(prefs: Prefs, engine: NavEngine) {
    val c = LocalVw.current; val ctx = LocalContext.current; val turn = LocalSettingsGo.current
    var seen by remember { mutableIntStateOf(0) }
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.none { it }) try { ctx.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + ctx.packageName)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
        seen++
    }
    val has = remember(seen, GuideUi.now) { hasLocation(ctx) }
    val home = engine.places.slot("home") != null || engine.places.slot("work") != null
    fun keyed(on: Boolean, sub: String) = if (on) L.t("Key entered") else sub
    val items = listOf(
        SetupItem(L.t("Location"), if (has) L.t("Allowed") else L.t("Not allowed: navigation needs it"), SetGlyphs.arrow, Color(0xFF6FA8FF), has) { ask.launch(arrayOf(android.Manifest.permission.ACCESS_FINE_LOCATION, android.Manifest.permission.ACCESS_COARSE_LOCATION)) },
        SetupItem("Mapbox", keyed(engine.hasMapbox, L.t("Map")), MenuGlyphs.layers, Color(0xFF4FD18B), engine.hasMapbox) { GuideUi.open("mapbox") },
        SetupItem("TomTom", keyed(engine.hasKey, L.t("Search")), BoldGlyphs.route, Color(0xFFFFB14A), engine.hasKey) { GuideUi.open("tomtom") },
        SetupItem(L.t("Home and work"), "", BoldGlyphs.home, Color(0xFF6FA8FF), home) { turn(10, "Home") },
        SetupItem(L.t("Share live"), keyed(engine.live.hasKey, "GitHub"), BoldGlyphs.live, Color(0xFFFF5F96), engine.live.hasKey) { GuideUi.open("github") })
    val n = items.count { it.done }
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(28.dp)).background(c.surface2).padding(17.dp), Arrangement.spacedBy(12.dp)) {
        Words(L.t("{0} of {1} done", n, items.size), 21.sp, c.text)
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(4.dp)) { for (i in items.indices) Box(Modifier.weight(1f).height(11.dp).clip(CircleShape).filled(if (i < n) c.accent else c.sub.copy(alpha = 0.2f))) }
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp).clip(RoundedCornerShape(26.dp)), Arrangement.spacedBy(3.dp)) {
        for (i in items) SetupRow(i)
        val heard = engine.waze.connected || engine.waze.lastAt > 0L || prefs.b(PreferenceKeys.WAZE_HEARD, false)
        SetupRow(SetupItem("DeWaze", if (heard) L.t("Waze is connected") else L.t("Nothing from Waze yet"), BoldGlyphs.camera, Color(0xFF35C8F5), heard) { GuideUi.open("waze") })
    }
}

@Composable
private fun SetupRow(i: SetupItem) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(c.surface2).rowClick(i.act).heightIn(min = 74.dp).padding(horizontal = 13.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        SignBox(i.icon, i.tint)
        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) { Words(i.name, 16.5.sp, c.text); if (i.sub.isNotEmpty()) Words(i.sub, 13.sp, c.sub, weight = FontWeight.Bold) }
        if (i.done) SignDisc(Icons.Rounded.Check, Good, 34.dp, solid = true) else NoticeButton(NoticeAct(L.t("Show me how"), act = i.act), true, Modifier.height(40.dp), 20.dp, 20.dp)
    }
}

/** On the start page until all is set up or it's put away: how far it is, and the way there. */
@Composable
internal fun SetupNudge(engine: NavEngine, open: () -> Unit) {
    val ctx = LocalContext.current; val prefs = engine.prefs; val c = LocalVw.current
    if (!prefs.b(PreferenceKeys.SETUP_NUDGE, true)) return
    val n = setupDone(ctx, engine); if (n >= SETUP_ALL) return
    NoticeCard(BoldGlyphs.gear, c.accent, L.t("Setup"), L.t("{0} of {1} done", n, SETUP_ALL), go = NoticeAct(L.t("Show me how"), act = open), tap = open, close = { prefs.put(PreferenceKeys.SETUP_NUDGE, false) })
}
