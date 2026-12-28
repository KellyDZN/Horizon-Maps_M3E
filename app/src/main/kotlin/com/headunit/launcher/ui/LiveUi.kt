package com.headunit.launcher.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.LiveShare
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * Sharing the drive live (LiveShare.kt): its button on the trip card's page of stops, the sheet that starts it, the card that shows for
 * a moment under the turn card, and the green dot on the compass pill.
 */

internal object LiveUi { var sheet by mutableStateOf(false) }

internal val LiveInk = Color(0xFF4FD18B)

/** Where the button is on the page of stops: "over" the one for adding a stop, or "beside" it. */
internal fun liveButton(prefs: Prefs): String = if (prefs.s(PreferenceKeys.LIVE_BUTTON, "over") == "beside") "beside" else "over"

internal fun openKeyPage(ctx: Context) { try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(LiveShare.KEY_PAGE)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { } }

/** The link into another app, with a line about where to and when. */
internal fun sendLink(ctx: Context, engine: NavEngine) {
    val link = engine.live.link; if (link.isEmpty()) return
    val to = engine.dest?.name.orEmpty(); val at = engine.eta?.arrive.orEmpty()
    val text = if (to.isEmpty() || at.isEmpty()) link else L.t("On my way to {0}, arriving around {1}. Follow me live:", to, at) + "\n" + link
    val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    try { ctx.startActivity(Intent.createChooser(i, L.t("Share")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { }
}

/** "Last sent 40 s ago", looked at again every few seconds. */
@Composable
private fun sentWords(live: LiveShare): String {
    val now by produceState(System.currentTimeMillis()) { while (true) { delay(5_000); value = System.currentTimeMillis() } }
    if (live.failing) return L.t("No signal, trying again")
    val s = ((maxOf(now, live.sentAt) - live.sentAt) / 1000L).coerceAtLeast(0L)
    return L.t("Last sent {0} ago", if (s < 90) "$s s" else "${s / 60} min")
}

/** A button of any shape with a sign and a name. */
@Composable
private fun Slab(shape: Shape, fill: Color, ink: Color, sign: ImageVector, name: String, modifier: Modifier, text: Color = ink, size: Float = 17f, tap: () -> Unit) =
    Box(modifier.pressClick(tap).clip(shape).background(fill), Alignment.Center) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(sign, null, tint = ink, modifier = Modifier.size(24.dp)); Words(name, size.sp, text, Modifier.padding(start = 9.dp)) }
    }

private fun round(topStart: Dp, topEnd: Dp, bottomEnd: Dp, bottomStart: Dp) = RoundedCornerShape(topStart, topEnd, bottomEnd, bottomStart)

/** The foot of the page of stops: adding one, by voice, and sharing live. [live] null: a picture for the settings. */
@Composable
internal fun StopsFoot(live: LiveShare?, look: String, able: Boolean, add: () -> Unit, speak: () -> Unit, send: () -> Unit) {
    val c = LocalVw.current; val solid = c.surface.copy(alpha = 1f); val out = 28.dp; val small = 9.dp
    val soft = c.accent.copy(alpha = 0.26f).compositeOver(solid); val on = live?.on == true
    val mic: @Composable (Shape) -> Unit = { s -> Box(Modifier.size(62.dp, 56.dp).pressClick(speak).clip(s).background(soft), Alignment.Center) { BoldIcon(BoldSign.MIC, c.accent.read(), 27.dp, L.t("Voice search"), Modifier) } }
    if (!able) Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Slab(round(out, small, small, out), c.accent, accentInk(c), BoldGlyphs.plus, L.t("Add stop"), Modifier.weight(1f).height(56.dp), tap = add); mic(round(small, out, out, small))
    }
    else if (look == "beside") Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        Slab(round(out, small, small, out), c.accent, accentInk(c), BoldGlyphs.plus, L.t("A stop"), Modifier.weight(1f).height(56.dp), size = 16f, tap = add)
        Slab(RoundedCornerShape(small), if (on) LiveInk.copy(alpha = 0.2f).compositeOver(solid) else soft, if (on) LiveInk.read() else c.accent.read(), BoldGlyphs.live, L.t(if (on) "Shared live" else "Share live"), Modifier.weight(1.25f).height(56.dp), size = 15f) { LiveUi.sheet = true }
        mic(round(small, out, out, small))
    }
    else Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        if (on) Status(live!!, round(out, out, small, small), Modifier.fillMaxWidth().height(60.dp), send)
        else Slab(round(out, out, small, small), c.tile.compositeOver(solid), c.accent.read(), BoldGlyphs.live, L.t("Share live"), Modifier.fillMaxWidth().height(54.dp), text = c.text) { LiveUi.sheet = true }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            Slab(round(small, small, small, out), c.accent, accentInk(c), BoldGlyphs.plus, L.t("Add stop"), Modifier.weight(1f).height(56.dp), tap = add); mic(round(small, small, out, small))
        }
    }
}

/** It's on: since when the page knows where you are, the link once more ([send]), and ending it. */
@Composable
private fun Status(live: LiveShare, shape: Shape, modifier: Modifier, send: (() -> Unit)?) {
    val c = LocalVw.current; val ink = LiveInk.read(); val solid = c.surface.copy(alpha = 1f)
    Row(modifier.clip(shape).background(if (send != null) LiveInk.copy(alpha = 0.13f).compositeOver(solid) else solid).padding(start = 16.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(BoldGlyphs.live, null, tint = if (live.failing) Warn else ink, modifier = Modifier.size(26.dp))
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) { Words(L.t("Shared live"), 16.sp, c.text); Words(sentWords(live), 12.5.sp, c.sub) }
        if (send != null) Box(Modifier.padding(end = 6.dp).size(44.dp).pressClick(send).background(LiveInk.copy(alpha = 0.22f).compositeOver(solid), CircleShape), Alignment.Center) { Icon(BoldGlyphs.share, L.t("Share link"), tint = ink, modifier = Modifier.size(22.dp)) }
        Box(Modifier.height(44.dp).pressClick { live.stop() }.background(Bad.copy(alpha = 0.2f).compositeOver(solid), CircleShape).padding(horizontal = 16.dp), Alignment.Center) { Words(L.t("End"), 14.5.sp, Bad.read()) }
    }
}

/** For the settings: the button's two places. */
@Composable
internal fun BoxScope.LiveButtonSample(look: String) {
    val c = deepVw(LocalVw.current)
    CompositionLocalProvider(LocalVw provides c) {
        MapGround()
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(c.surface.copy(alpha = 1f), RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)).padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 16.dp)) { StopsFoot(null, look, true, {}, {}, {}) }
    }
}

/** The card under the turn card while it has just begun, and the sheet. [topPx]: under the turn card. */
@Composable
internal fun BoxScope.LiveLayer(engine: NavEngine, topPx: Float) {
    val live = engine.live; val anim = AppLook.anim
    val until = live.cardUntil
    var card by remember { mutableStateOf(false) }
    LaunchedEffect(until) { val left = until - System.currentTimeMillis(); card = left > 0; if (left > 0) { delay(left); card = false } }
    AnimatedVisibility(card && live.on && topPx > 0f, Modifier.align(Alignment.TopCenter).zIndex(8f).offset { IntOffset(0, topPx.toInt()) }.padding(horizontal = 14.dp, vertical = 6.dp).widthIn(max = 560.dp),
        enter = if (anim) fadeIn(tween(200)) + slideInVertically(spring(0.75f, 420f)) { -it / 2 } else EnterTransition.None, exit = if (anim) fadeOut(tween(160)) + slideOutVertically(tween(200)) { -it / 2 } else ExitTransition.None) {
        Status(live, RoundedCornerShape(24.dp), Modifier.fillMaxWidth().panel(10.dp, RoundedCornerShape(24.dp), LocalVw.current.surface.copy(alpha = 1f)).height(64.dp), null)
    }
    if (LiveUi.sheet) Box(Modifier.matchParentSize().zIndex(60f)) { LiveSheet(engine) { LiveUi.sheet = false } }
}

/** What the page shows and how often it's told, then the link. The first time it also asks for the GitHub key. */
@Composable
private fun LiveSheet(engine: NavEngine, gone: () -> Unit) {
    val base = LocalVw.current; val v = remember(base) { settingsVw(navVw(base)) }
    CompositionLocalProvider(LocalVw provides v) {
        val c = LocalVw.current; val live = engine.live; val prefs = engine.prefs; val ctx = LocalContext.current; val scope = rememberCoroutineScope()
        val shown = remember { Animatable(if (AppLook.anim) 0f else 1f) }; val pull = remember { Animatable(0f) }
        var leaving by remember { mutableStateOf(false) }
        fun close() { if (leaving) return; leaving = true; scope.launch { if (AppLook.anim) shown.animateTo(0f, tween(210)); gone() } }
        LaunchedEffect(Unit) { shown.animateTo(1f, spring(0.82f, 360f)) }
        androidx.activity.compose.BackHandler(!leaving) { close() }
        var wrong by remember { mutableStateOf("") }
        // (asked for until a link has been made with it, not only until the first letter is there)
        val setup = remember { !live.hasKey }; var retry by remember { mutableStateOf(false) }
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = shown.value.coerceIn(0f, 1f) }.background(Color.Black.copy(alpha = 0.55f)).clickable(remember { MutableInteractionSource() }, null) { close() })
        Box(Modifier.fillMaxSize().imePadding(), Alignment.BottomCenter) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth().graphicsLayer { translationY = (1f - shown.value) * size.height + pull.value }
                .bottomCard(16.dp, c.bg.copy(alpha = 1f)).pointerInput(Unit) { detectTapGestures { } }
                .pointerInput(Unit) { detectVerticalDragGestures(onDragEnd = { if (pull.value > 70.dp.toPx()) close() else scope.launch { pull.animateTo(0f, spring(0.75f, 450f)) } }, onDragCancel = { scope.launch { pull.animateTo(0f, spring(0.75f, 450f)) } }) { ch, dy -> ch.consume(); scope.launch { pull.snapTo((pull.value + dy).coerceAtLeast(0f)) } } }
                .navigationBarsPadding().padding(start = 12.dp, end = 12.dp, top = 18.dp, bottom = 14.dp).calmScroll(), Arrangement.spacedBy(3.dp)) {
                Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, bottom = 13.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).background(if (live.on) LiveInk else c.accent, RoundedCornerShape(18.dp)), Alignment.Center) { Icon(BoldGlyphs.live, null, tint = Color(0xFF07090D), modifier = Modifier.size(29.dp)) }
                    Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                        Words(L.t(if (live.on) "Shared live" else "Share live"), 22.sp, c.text)
                        Words(if (live.on) sentWords(live) else L.t("Until you arrive"), 13.5.sp, c.sub)
                    }
                    Box(Modifier.size(46.dp).pressClick { close() }.background(c.surface2, CircleShape), Alignment.Center) { Icon(MenuGlyphs.close, L.t("Close"), tint = c.text, modifier = Modifier.size(21.dp)) }
                }
                if (setup || retry) Column(Modifier.fillMaxWidth().padding(bottom = 9.dp).background(c.surface2, RoundedCornerShape(24.dp)).padding(15.dp)) {
                    Words(L.t("Set up once"), 16.sp, c.text)
                    Text(L.t("The link runs over your own GitHub account. This key may only write gists, and stays on this phone"), color = c.sub, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
                    MorphBox(c.accent.copy(alpha = 0.26f).compositeOver(c.surface2), 23.dp, Modifier.fillMaxWidth().height(46.dp), { openKeyPage(ctx) }) { Words(L.t("Get a key"), 15.sp, c.accent.read()) }
                    var key by remember { mutableStateOf(prefs.s(PreferenceKeys.LIVE_KEY, "")) }
                    Box(Modifier.padding(top = 9.dp)) { SField(key, { key = it; wrong = ""; prefs.put(PreferenceKeys.LIVE_KEY, it.trim()) }, L.t("Paste a key"), true, false, width = 460.dp, fill = true) }
                }
                Switched(DriveGlyphs.limit, L.t("Show speed"), L.t("Your top speed too"), prefs.b(PreferenceKeys.LIVE_SPEED, true), round(24.dp, 24.dp, 9.dp, 9.dp)) { prefs.put(PreferenceKeys.LIVE_SPEED, it) }
                Switched(BoldGlyphs.route, L.t("Show the whole route"), L.t("Otherwise only position and arrival"), prefs.b(PreferenceKeys.LIVE_ROUTE, true), RoundedCornerShape(9.dp)) { prefs.put(PreferenceKeys.LIVE_ROUTE, it) }
                Column(Modifier.fillMaxWidth().background(c.surface2, round(9.dp, 9.dp, 24.dp, 24.dp)).padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 3.dp)) {
                    Words(L.t("New position every"), 16.sp, c.text, Modifier.padding(start = 3.dp, bottom = 6.dp))
                    Joined(LiveShare.EVERY.map { "$it" to "$it min" }, live.minutes().toString()) { prefs.put(PreferenceKeys.LIVE_EVERY, it) }
                }
                if (wrong.isNotEmpty()) Words(wrong, 14.sp, Bad.read(), Modifier.padding(start = 9.dp, top = 9.dp))
                val ready = !live.busy && (live.on || live.hasKey)
                Row(Modifier.fillMaxWidth().padding(top = 11.dp), Arrangement.spacedBy(4.dp)) {
                    MorphBox(if (ready || live.busy) c.accent else c.accent.copy(alpha = 0.35f).compositeOver(c.bg), 30.dp, Modifier.weight(1f).height(60.dp), {
                        if (live.on) { sendLink(ctx, engine); close() }
                        else if (ready) { wrong = ""; live.start { w -> if (w == null) { live.cardUntil = System.currentTimeMillis() + 10_000L; sendLink(ctx, engine); close() } else { wrong = w; if (w == L.t("GitHub doesn't accept this key")) retry = true } } }
                    }, endCorner = if (live.on) 10.dp else 30.dp) {
                        if (live.busy) CircularProgressIndicator(Modifier.size(26.dp), color = accentInk(c), strokeWidth = 3.dp)
                        else Row(verticalAlignment = Alignment.CenterVertically) { Icon(BoldGlyphs.share, null, tint = accentInk(c), modifier = Modifier.size(24.dp)); Words(L.t("Share link"), 18.sp, accentInk(c), Modifier.padding(start = 10.dp)) }
                    }
                    if (live.on) MorphBox(Bad.copy(alpha = 0.2f).compositeOver(c.bg), 10.dp, Modifier.height(60.dp).widthIn(min = 110.dp), { live.stop(); close() }, endCorner = 30.dp) { Words(L.t("End"), 17.sp, Bad.read(), Modifier.padding(horizontal = 14.dp)) }
                }
            }
        }
    }
}

@Composable
private fun Switched(sign: ImageVector, title: String, sub: String, on: Boolean, shape: Shape, set: (Boolean) -> Unit) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().clip(shape).background(c.surface2).clickable { set(!on) }.heightIn(min = 68.dp).padding(start = 13.dp, end = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).background(c.accent.copy(alpha = 0.2f).compositeOver(c.surface2), RoundedCornerShape(15.dp)), Alignment.Center) { Icon(sign, null, tint = c.accent.read(), modifier = Modifier.size(25.dp)) }
        Column(Modifier.weight(1f).padding(horizontal = 13.dp)) { Words(title, 16.5.sp, c.text); Words(sub, 13.sp, c.sub) }
        SpringSwitch(on) { set(it) }
    }
}
