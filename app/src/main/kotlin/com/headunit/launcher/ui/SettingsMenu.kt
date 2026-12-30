package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.L
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween

/** A line of the settings list: a page with one or more tabs, each of them one of SettingsScreen's sections. [tone]: which of the four main groups it's in. */
internal class SettingsCat(val title: String, val icon: ImageVector, val tone: Int, val heading: String?, val tabs: List<Int>)

internal val settingsCats: List<SettingsCat> get() = listOf(
    SettingsCat(L.t("Map"), MenuGlyphs.layers, 0, L.t("Map"), listOf(0, 1, 3, 2)),
    SettingsCat(L.t("Arrow & route"), SetGlyphs.arrow, 0, null, listOf(4)),
    SettingsCat(L.t("Route planning"), BoldGlyphs.route, 1, L.t("Driving"), listOf(5, 23, 24)),
    SettingsCat(L.t("Navigation"), SetGlyphs.turn, 1, null, listOf(6, 21, 19, 9)),
    SettingsCat(L.t("Alerts & sound"), SetGlyphs.bell, 1, null, listOf(7, 8)),
    SettingsCat(L.t("Places & drives"), BoldGlyphs.star, 2, L.t("You"), listOf(10, 25, 26)),
    SettingsCat(L.t("Fuel"), BoldGlyphs.fuel, 2, null, listOf(11)),
    SettingsCat(L.t("Design"), SetGlyphs.palette, 3, "App", listOf(22, 13)),
    SettingsCat(L.t("System"), BoldGlyphs.gear, 3, null, listOf(27, 16, 12, 20, 18, 15, 17)),
)
internal fun catOf(section: Int): Int = settingsCats.indexOfFirst { section in it.tabs }.coerceAtLeast(0)

/** The app's colour in the four steps of the main groups, light at the top of the list, deep at the bottom. */
@Composable
internal fun groupTone(tone: Int): Color {
    val a = LocalVw.current.accent
    return when (tone) { 0 -> lerp(a, Color.White, 0.44f); 1 -> lerp(a, Color.White, 0.14f); 2 -> lerp(a, Color.Black, 0.17f); else -> lerp(a, Color.Black, 0.34f) }
}

/** A category's sign: filled in its colour with a black drawing ("strong"), or the drawing in its colour on a dark square ("soft"). */
@Composable
internal fun CatSign(icon: ImageVector, tone: Int, look: String, size: Dp) {
    val c = LocalVw.current; val ink = groupTone(tone)
    Box(Modifier.size(size).background(if (look == "soft") lerp(c.panel.copy(alpha = 1f), ink, 0.2f) else ink, RoundedCornerShape(size * 0.36f)), Alignment.Center) {
        Icon(icon, null, tint = if (look == "soft") ink.read() else Color(0xFF07090D), modifier = Modifier.size(size * 0.58f))
    }
}

@Composable
internal fun SettingsMenu(prefs: Prefs, now: Int, fresh: Set<Int>, name: (Int) -> String, sub: (Int) -> String, place: (Int, Rect) -> Unit, open: (Int) -> Unit) {
    val c = LocalVw.current; val look = prefs.s(PreferenceKeys.MENU_LOOK, "strong"); val cats = settingsCats
    // (the rows come in one after another, once, as the settings open)
    val come = remember { Animatable(if (AppLook.anim) 0f else 1f) }
    LaunchedEffect(Unit) { if (AppLook.anim) come.animateTo(1f, tween(520)) }
    cats.forEachIndexed { i, cat ->
        if (cat.heading != null) Words(cat.heading, 14.sp, groupTone(cat.tone).read(), Modifier.padding(start = 10.dp, top = if (i == 0) 8.dp else 9.dp, bottom = 1.dp))
        val top = cat.heading != null; val end = cats.getOrNull(i + 1)?.heading != null || i == cats.lastIndex
        val src = remember { MutableInteractionSource() }; val held = src.held()
        val press = animateFloatAsState(if (held && AppLook.anim) 1f else 0f, spring(0.5f, 600f), label = "row")
        val a = if (top) 26.dp else 8.dp; val b = if (end) 26.dp else 8.dp
        Row(Modifier.fillMaxWidth().onGloballyPositioned { place(i, it.boundsInRoot()) }.graphicsLayer {
                val k = 1f - 0.025f * press.value; scaleX = k; scaleY = k
                val p = ((come.value * 1.6f) - i * 0.066f).coerceIn(0f, 1f).let { 1f - (1f - it) * (1f - it) * (1f - it) }; alpha = p; translationY = (1f - p) * 34.dp.toPx()
            }.clip(RoundedCornerShape(a, a, b, b)).background(if (i == now) lerp(c.panel, groupTone(cat.tone), 0.2f) else c.panel).clickable(src, null) { open(i) }.heightIn(min = 62.dp).padding(start = 12.dp, end = 11.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.graphicsLayer { val k = 1f + 0.12f * press.value; scaleX = k; scaleY = k; rotationZ = -7f * press.value }) { CatSign(cat.icon, cat.tone, look, 43.dp) }
            Column(Modifier.weight(1f).padding(start = 13.dp, end = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) { Words(cat.title, 16.8.sp, c.text); if (cat.tabs.any { it in fresh }) NewBadge(Modifier.padding(start = 8.dp)) }
                Words(if (cat.tabs.size > 1) cat.tabs.joinToString(", ") { name(it) } else sub(cat.tabs[0]), 12.8.sp, c.sub)
            }
            Icon(Icons.Rounded.ChevronRight, null, tint = c.sub.copy(alpha = 0.7f), modifier = Modifier.size(23.dp))
        }
    }
}

/** The tabs of a page: the one shown is round and filled. That goes along with the finger as the pages are swiped ([at], 0 for the first), on a spring; pressed, a tab makes itself wider. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun PageTabs(tabs: List<Pair<Int, String>>, at: () -> Float, tone: Int, pick: (Int) -> Unit) {
    val pos = at()
    // (names too long to stand beside each other scroll as well, instead of being cut)
    val c = LocalVw.current; val many = tabs.size > 4 || tabs.sumOf { it.second.length } > 34; val ground = groupTone(tone)
    Row((if (many) Modifier.horizontalScroll(rememberScrollState()) else Modifier).fillMaxWidth().padding(bottom = 10.dp), Arrangement.spacedBy(4.dp)) {
        tabs.forEachIndexed { i, (id, label) ->
            val near = (1f - kotlin.math.abs(pos - i)).coerceIn(0f, 1f); val on = near > 0.5f; val anim = AppLook.anim
            val src = remember { MutableInteractionSource() }; val held = src.held()
            val f by animateFloatAsState(near, if (anim) spring(0.5f, 900f) else snap(), label = "near"); val g = f.coerceIn(0f, 1f)
            val push by animateFloatAsState(if (held && anim) 1f else 0f, spring(0.42f, 520f), label = "push")
            val view = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
            if (many) LaunchedEffect(on) { if (on) try { view.bringIntoView() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (_: Exception) { } }
            val wide = (label.length + 5f) * (1f + 0.17f * f + 0.2f * push)
            val l = if (i == 0) 22.dp else 10.dp + 12.dp * g; val r = if (i == tabs.lastIndex) 22.dp else 10.dp + 12.dp * g
            val back = lerp(c.panel, ground, g); val ink = lerp(c.text.copy(alpha = 0.8f), Color(0xFF07090D), g)
            MorphBox(back, l.coerceAtLeast(0.dp), (if (many) Modifier.bringIntoViewRequester(view) else Modifier.weight(wide.coerceAtLeast(1f))).height(44.dp), { pick(i) }, endCorner = r, source = src) {
                Words(label, 14.sp, ink, Modifier.padding(horizontal = if (many) (17f + 3f * f + 4f * push).coerceAtLeast(8f).dp else 5.dp))
            }
        }
    }
}

/** For the choice of the list's look: four of its signs, one of each group. */
@Composable
internal fun MenuLookSample(look: String) {
    val c = LocalVw.current
    Column(Modifier.fillMaxSize().background(c.bg).padding(12.dp), Arrangement.spacedBy(3.dp)) {
        listOf(0, 2, 5, 7).map { settingsCats[it] }.forEachIndexed { i, cat ->
            val a = if (i == 0) 20.dp else 6.dp; val b = if (i == 3) 20.dp else 6.dp
            Row(Modifier.fillMaxWidth().weight(1f).background(c.panel, RoundedCornerShape(a, a, b, b)).padding(horizontal = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                CatSign(cat.icon, cat.tone, look, 34.dp); Words(cat.title, 14.sp, c.text, Modifier.padding(start = 10.dp))
            }
        }
    }
}
