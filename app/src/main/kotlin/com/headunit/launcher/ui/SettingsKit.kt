package com.headunit.launcher.ui

import com.headunit.launcher.L

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.rounded.Check
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.Prefs
import kotlin.math.roundToInt

// Building blocks for the settings screen: rounded groups of rows, in the same soft style as the map screen.

/** True inside a group in M3E Extended: each setting then sits in its own container. */
private val LocalSegmented = androidx.compose.runtime.compositionLocalOf { false }

/** True round settings that only this version of the app has: they are tinted and carry an "M3E" mark. */
internal val LocalFork = androidx.compose.runtime.compositionLocalOf { false }
/** Settings still being tried out: they carry an "Experimental" mark. */
internal val LocalTrial = androidx.compose.runtime.compositionLocalOf { false }

@Composable
internal fun Segment(content: @Composable () -> Unit) {
    if (!LocalSegmented.current) { content(); return }
    // (the group rounds the outer corners; between its settings they're nearly square, as in one connected card)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp)).background(LocalVw.current.surface2).padding(horizontal = 14.dp, vertical = 2.dp)) {
        androidx.compose.runtime.CompositionLocalProvider(LocalSegmented provides false) { content() }
    }
}

/** A connected button group's corners: the chosen one fully round, the others square between each other. */
@Composable
private fun connectedShape(selected: Boolean, first: Boolean, last: Boolean): RoundedCornerShape {
    val spec: androidx.compose.animation.core.AnimationSpec<Dp> = if (com.headunit.launcher.AppLook.anim) springMenu(0.55f, 500f) else androidx.compose.animation.core.snap()
    val start by androidx.compose.animation.core.animateDpAsState(if (selected || first) 20.dp else 6.dp, spec, label = "segStart")
    val end by androidx.compose.animation.core.animateDpAsState(if (selected || last) 20.dp else 6.dp, spec, label = "segEnd")
    val a = start.coerceAtLeast(0.dp); val b = end.coerceAtLeast(0.dp)
    return RoundedCornerShape(topStart = a, bottomStart = a, topEnd = b, bottomEnd = b)
}

/** A titled card holding a few related settings. */
@Composable
internal fun SGroup(title: String? = null, footer: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = LocalVw.current
    val look = LocalPageLook.current
    Column(Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
        if (title != null) Text(title, color = look?.tint?.read() ?: c.sub, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 10.dp, bottom = 7.dp))
        androidx.compose.runtime.CompositionLocalProvider(LocalSegmented provides true) {
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .animateContentSize(if (com.headunit.launcher.AppLook.anim) springMenu(0.9f, 420f) else androidx.compose.animation.core.snap()),
                verticalArrangement = Arrangement.spacedBy(3.dp), content = content)
        }
        if (footer != null) Text(footer, color = c.sub, fontSize = 13.sp, modifier = Modifier.padding(start = 8.dp, end = 8.dp, top = 6.dp))
    }
}

/** The setting picked from the settings search: it scrolls into view and glows for a moment. */
internal val LocalSettingHighlight = androidx.compose.runtime.compositionLocalOf<String?> { null }

/** One setting: a title (and an optional line under it) on the left, its control on the right. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun SItem(title: String, sub: String? = null, onClick: (() -> Unit)? = null, lead: (@Composable () -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    Segment {
    val c = LocalVw.current
    // (the settings search names a setting in English: it matches here in whichever language the screen is in)
    val hl = LocalSettingHighlight.current?.let { it == title || L.t(it) == title } == true
    var hlMod: Modifier = Modifier
    if (hl) {
        val req = remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
        val glow = remember { androidx.compose.animation.core.Animatable(0f) }
        androidx.compose.runtime.LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(380)   // let the section finish sliding in first
            try { req.bringIntoView() } catch (e: Exception) { }
            glow.animateTo(1f, tweenMenu(250))
            kotlinx.coroutines.delay(900)
            glow.animateTo(0f, tweenMenu(900))
        }
        hlMod = Modifier.bringIntoViewRequester(req).clip(RoundedCornerShape(14.dp)).drawBehind { drawRect(c.accent.copy(alpha = 0.18f * glow.value)) }
    }
    // a long explanation waits behind a small i; a short line shows as it is
    val look = LocalPageLook.current
    val folded = !sub.isNullOrBlank() && sub.length > 46
    var told by androidx.compose.runtime.saveable.rememberSaveable(title) { mutableStateOf(false) }
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val nudge = src.held().let { h -> androidx.compose.animation.core.animateFloatAsState(if (h && com.headunit.launcher.AppLook.anim) 1f else 0f, springMenu(0.36f, 480f), label = "nudge") }
    // (fjanakovic: with long words, or buttons, the title was squeezed to one word or letter per line. The buttons now sit beside the
    // title only while it keeps at least half the width; otherwise they go on their own line under it, wrapping if they need to)
    androidx.compose.ui.layout.Layout(
        content = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val tip = Modifier.padding(end = 12.dp).graphicsLayer { val s = 1f + 0.12f * nudge.value; scaleX = s; scaleY = s; rotationZ = -9f * nudge.value }
                if (lead != null) Box(tip) { lead() }
                else if (look != null) Box(tip) { SettingSign(settingSign(title) ?: look.icon, look.tint) }
                Column(Modifier.weight(1f, fill = false)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(title, color = c.text, fontSize = 16.5.sp, lineHeight = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
                        if (folded) InfoSign(told, c.sub) { told = !told }
                    }
                    // (on a line of their own: beside the name they left it too little room)
                    if (LocalFork.current || LocalTrial.current || isNewSetting(title)) Row(Modifier.padding(top = 1.dp, bottom = 3.dp), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (LocalFork.current) Badge("M3E", Color(0xFFC9B6FF), Color(0xFF2A1A5E))
                        if (LocalTrial.current) Badge(L.t("Experimental"), Color(0xFFFFB020), Color(0xFF3A2500))
                        if (isNewSetting(title)) NewBadge()
                    }
                    if (!sub.isNullOrBlank() && (!folded || told)) Text(sub, color = c.sub, fontSize = 14.sp, lineHeight = 18.5.sp, modifier = Modifier.padding(top = 2.dp, bottom = 2.dp))
                }
            }
            androidx.compose.foundation.layout.FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) { trailing() }
        },
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).then(hlMod).then(if (onClick != null) Modifier.rowPress(src).clickable(src, null, onClick = onClick) else Modifier).padding(vertical = 8.dp),
    ) { ms, cons ->
        val w = cons.maxWidth
        val gap = 14.dp.roundToPx()
        val tr = ms[1].measure(androidx.compose.ui.unit.Constraints(maxWidth = w))
        val roomLeft = if (tr.width == 0) w else w - tr.width - gap
        val beside = roomLeft >= minOf(w, maxOf(150.dp.roundToPx(), w / 2))
        if (beside) {
            val tx = ms[0].measure(androidx.compose.ui.unit.Constraints(maxWidth = roomLeft.coerceAtLeast(0)))
            val h = maxOf(tx.height, tr.height, cons.minHeight)
            layout(w, h) {
                tx.placeRelative(0, (h - tx.height) / 2)
                tr.placeRelative(w - tr.width, (h - tr.height) / 2)
            }
        } else {
            val tx = ms[0].measure(androidx.compose.ui.unit.Constraints(maxWidth = w))
            val top = 8.dp.roundToPx()
            val h = maxOf(tx.height + top + tr.height, cons.minHeight)
            layout(w, h) {
                tx.placeRelative(0, 0)
                tr.placeRelative(0, tx.height + top)
            }
        }
    }
    }
}

/** A setting whose controls are too wide to sit beside its title (three buttons on a phone): the title on top, the controls on their own line under it, wrapping. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun SItemStacked(title: String, sub: String? = null, controls: @Composable () -> Unit) {
    Segment {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        SItem(title, sub)
        androidx.compose.foundation.layout.FlowRow(
            Modifier.padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) { controls() }
    }
    }
}

/** An on/off setting stored under [key]. The whole row can be tapped. */
@Composable
internal fun SToggle(prefs: Prefs, title: String, key: String, def: Boolean, sub: String? = null, sign: String? = null) {
    val on = prefs.b(key, def)
    // (the road sign the warning shows on screen, in place of the setting's own sign, #621)
    val lead: (@Composable () -> Unit)? = sign?.let { k -> { AlertSign(com.headunit.launcher.AlertInfo(k, ""), 36.dp) } }
    if (LocalTiles.current) STile(title, on, sub, lead) { prefs.put(key, it) }
    else SItem(title, sub, onClick = { prefs.put(key, !on) }, lead = lead) { Switch(on, { prefs.put(key, it) }) }
}

/** A row gives a little while it's pressed. */
@Composable
private fun Modifier.rowPress(src: androidx.compose.foundation.interaction.MutableInteractionSource): Modifier {
    val held by src.collectIsPressedAsState()
    val s = androidx.compose.animation.core.animateFloatAsState(if (held && com.headunit.launcher.AppLook.anim) 1f else 0f, springMenu(0.5f, 600f), label = "row")
    return graphicsLayer { val k = 1f - 0.025f * s.value; scaleX = k; scaleY = k }
}

/** A row of choices in a rounded track, with the chosen one filled. */
@Composable
internal fun Segmented(options: List<Pair<String, String>>, value: String, onPick: (String) -> Unit) {
    val c = LocalVw.current
    Row(Modifier.clip(pillShape(c.rich, 40.dp)).background(if (c.m3e) Color.Transparent else c.tile).horizontalScroll(androidx.compose.foundation.rememberScrollState())
        .padding(if (c.m3e) 0.dp else 3.dp), horizontalArrangement = Arrangement.spacedBy(if (c.m3e) 2.dp else 0.dp)) {
        for ((k, label) in options) {
            val sel = k == value
            val bg by androidx.compose.animation.animateColorAsState(if (sel) c.accent else c.accent.copy(alpha = 0f), tweenMenu(180), label = "seg")
            val fg by androidx.compose.animation.animateColorAsState(if (sel) (if (c.m3e) c.onAccent else if (c.accent.luminance() > 0.6f) Color(0xFF10131C) else Color.White) else c.text, tweenMenu(180), label = "segT")
            val shape = if (c.m3e) connectedShape(sel, k == options.first().first, k == options.last().first) else pillShape(c.rich, 34.dp)
            Box(
                Modifier.clip(shape).background(if (c.m3e && !sel) c.tile else bg).clickable { onPick(k) }.padding(horizontal = 14.dp, vertical = if (c.m3e) 10.dp else 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, color = fg, fontSize = 14.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1)
            }
        }
    }
}

/** A choice between a few options. Short lists sit on the right; longer ones go under the title. */
@Composable
internal fun SChoice(title: String, options: List<Pair<String, String>>, value: String, sub: String? = null, wrap: Boolean = false, onPick: (String) -> Unit) {
    val narrow = androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp < 720
    val long = options.size > 3 || options.sumOf { it.second.length } > (if (narrow) 12 else 26)
    if (!long) { SItem(title, sub) { Segmented(options, value, onPick) }; return }
    // (they fit side by side: joined buttons across the whole width; otherwise the one chosen shows, and a tap opens the rest)
    val joined = options.size <= 5 && options.sumOf { it.second.length * 8 + 22 } <= (if (narrow) 330 else 700)
    val found = LocalSettingHighlight.current?.let { it == title || L.t(it) == title } == true
    var open by androidx.compose.runtime.saveable.rememberSaveable(title) { mutableStateOf(found) }
    Segment {
        Column(Modifier.fillMaxWidth()) {
            if (joined) { SItem(title, sub); Joined(options, value, onPick = onPick) }
            else {
                val c = LocalVw.current
                SItem(title, sub, onClick = { open = !open }) {
                    val turn = androidx.compose.animation.core.animateFloatAsState(if (open) 90f else 0f, if (com.headunit.launcher.AppLook.anim) springMenu(0.5f, 420f) else androidx.compose.animation.core.snap(), label = "chevron")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ValuePill(options.firstOrNull { it.first == value }?.second.orEmpty(), Modifier.widthIn(max = 150.dp))
                        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.ChevronRight, null, tint = c.sub, modifier = Modifier.size(26.dp).graphicsLayer { rotationZ = turn.value })
                    }
                }
                if (open) Box(Modifier.padding(top = 2.dp, bottom = 12.dp)) { WrappedChoices(options, value, onPick) }
            }
        }
    }
}

/** What a setting is on now, in a soft pill. */
@Composable
internal fun ValuePill(text: String, modifier: Modifier = Modifier) {
    if (text.isBlank()) return
    val c = LocalVw.current
    val tint = LocalPageLook.current?.tint ?: c.accent
    Box(modifier.background(tint.copy(alpha = 0.14f), androidx.compose.foundation.shape.CircleShape).padding(horizontal = 12.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
        // (a new value pushes the old one up and out)
        androidx.compose.animation.AnimatedContent(text, label = "value", transitionSpec = {
            if (!com.headunit.launcher.AppLook.anim) androidx.compose.animation.ContentTransform(androidx.compose.animation.EnterTransition.None, androidx.compose.animation.ExitTransition.None)
            else androidx.compose.animation.ContentTransform(androidx.compose.animation.slideInVertically(springMenu(0.55f, 420f)) { it } + androidx.compose.animation.fadeIn(tweenMenu(160)),
                androidx.compose.animation.slideOutVertically(tweenMenu(160)) { -it } + androidx.compose.animation.fadeOut(tweenMenu(120)))
        }) { t -> Text(t, color = tint.read(), fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) }
    }
}

/** Joined buttons across the width: the one chosen is round, filled and a little wider; it springs over to the next. */
@Composable
internal fun Joined(options: List<Pair<String, String>>, value: String, signs: Map<String, androidx.compose.ui.graphics.vector.ImageVector> = emptyMap(), onPick: (String) -> Unit) {
    val c = LocalVw.current
    val anim = com.headunit.launcher.AppLook.anim
    Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        options.forEachIndexed { i, (k, label) ->
            val sel = k == value
            // (pressed it pushes the ones beside it aside; picked, its sign gives a little jump)
            val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }; val held = src.held()
            val push by androidx.compose.animation.core.animateFloatAsState(if (held && anim) 1f else 0f, springMenu(0.42f, 520f), label = "push")
            val hop = androidx.compose.animation.core.animateFloatAsState(if (sel) 1f else 0f, if (anim) springMenu(0.35f, 420f) else androidx.compose.animation.core.snap(), label = "hop")
            val spec: androidx.compose.animation.core.AnimationSpec<Float> = if (anim) springMenu(0.6f, 420f) else androidx.compose.animation.core.snap()
            val dp: androidx.compose.animation.core.AnimationSpec<Dp> = if (anim) springMenu(0.6f, 420f) else androidx.compose.animation.core.snap()
            // (by the length of its name, so a long one isn't cut short beside short ones)
            val wide by androidx.compose.animation.core.animateFloatAsState((label.length + 4f) * (if (sel) 1.18f else 1f), spec, label = "wide")
            val a by androidx.compose.animation.core.animateDpAsState(if (sel || i == 0) 23.dp else 8.dp, dp, label = "left")
            val b by androidx.compose.animation.core.animateDpAsState(if (sel || i == options.size - 1) 23.dp else 8.dp, dp, label = "right")
            val back by androidx.compose.animation.animateColorAsState(if (sel) c.accent else c.tile, tweenMenu(if (anim) 200 else 0), label = "back")
            val ink by androidx.compose.animation.animateColorAsState(if (sel) accentInk(c) else c.text, tweenMenu(if (anim) 200 else 0), label = "ink")
            MorphBox(back, a.coerceAtLeast(0.dp), Modifier.weight((wide * (1f + 0.22f * push)).coerceAtLeast(0.1f)).height(46.dp), { onPick(k) }, endCorner = b.coerceAtLeast(0.dp), source = src) {
                Row(Modifier.padding(horizontal = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    signs[k]?.let { androidx.compose.material3.Icon(it, null, tint = ink, modifier = Modifier.padding(end = 7.dp).size(19.dp).graphicsLayer { val s = 0.86f + 0.14f * hop.value; scaleX = s; scaleY = s; rotationZ = -14f * (1f - hop.value) }) }
                    Text(label, color = ink, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/**
 * The choices as separate pills that wrap onto more lines ([SChoice] with wrap): several long names in one scrolling strip ran
 * off the side of a phone with nothing to say there were more (Top right, on Speed position on the car screen, went unseen).
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun WrappedChoices(options: List<Pair<String, String>>, value: String, onPick: (String) -> Unit) {
    val c = LocalVw.current
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEachIndexed { i, (k, label) ->
            val sel = k == value
            val anim = com.headunit.launcher.AppLook.anim
            // (they pop up one after another as the setting opens)
            val come = remember { androidx.compose.animation.core.Animatable(if (anim) 0f else 1f) }
            androidx.compose.runtime.LaunchedEffect(Unit) { if (anim) { kotlinx.coroutines.delay(i * 28L); come.animateTo(1f, springMenu(0.6f, 420f)) } }
            val corner by androidx.compose.animation.core.animateDpAsState(if (sel) 22.dp else 13.dp, if (anim) springMenu(0.55f, 420f) else androidx.compose.animation.core.snap(), label = "corner")
            val back by androidx.compose.animation.animateColorAsState(if (sel) c.accent else c.tile, tweenMenu(if (anim) 200 else 0), label = "back")
            MorphBox(back, corner.coerceAtLeast(0.dp), Modifier.graphicsLayer { val v = come.value; alpha = v.coerceIn(0f, 1f); val s = 0.7f + 0.3f * v; scaleX = s; scaleY = s }, { onPick(k) }) {
                Text(label, color = if (sel) accentInk(c) else c.text, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp))
            }
        }
    }
}

/** A slider with its value shown beside it; the value is saved when you let go. */
@Composable
internal fun SSlider(title: String, value: Float, range: ClosedFloatingPointRange<Float>, unit: String, sub: String? = null, steps: Int = 0, reset: Float? = null, live: Boolean = false, onDone: (Int) -> Unit) {
    Segment {
    val c = LocalVw.current
    var v by remember(title, value) { mutableStateOf(value) }
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val held = src.held()
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        SItem(title, sub) {
            if (reset != null && v.roundToInt() != reset.roundToInt()) SButton(L.t("Reset")) {
                // (it glides back, then is saved)
                scope.launch { if (com.headunit.launcher.AppLook.anim) androidx.compose.animation.core.animate(v, reset, animationSpec = tweenMenu(260)) { x, _ -> v = x } else v = reset; onDone(reset.roundToInt()) }
            }
            SliderFigure("${v.roundToInt()}$unit", held)
        }
        ThickSlider(v, range, steps, src, { v = it; if (live) onDone(it.roundToInt()) }) { onDone(v.roundToInt()) }
    }
    }
}

/** A rounded button: plain, filled (primary) or red (danger). */
@Composable
internal fun SButton(text: String, primary: Boolean = false, danger: Boolean = false, icon: androidx.compose.ui.graphics.vector.ImageVector? = null, onClick: () -> Unit) {
    val c = LocalVw.current
    val bg = if (danger) Bad.copy(alpha = 0.16f) else if (primary) c.accent else c.tile
    val fg = if (danger) Bad else if (primary) (if (c.m3e || c.look != null) c.onAccent else if (c.accent.luminance() > 0.6f) Color(0xFF10131C) else Color.White) else c.text
    Box(Modifier.clip(pillShape(c.rich, 38.dp)).background(bg)
        .pressClick(onClick).padding(horizontal = 16.dp, vertical = 9.dp), contentAlignment = Alignment.Center) {
        if (icon == null) Text(text, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        else androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
            Text(text, color = fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
        }
    }
}

/** A text box for a key, number or address. */
@Composable
internal fun SField(value: String, onChange: (String) -> Unit, placeholder: String = "", password: Boolean = false, number: Boolean = false, width: Dp = 360.dp, fill: Boolean = false) {
    val c = LocalVw.current
    TextField(
        value = value, onValueChange = onChange, singleLine = true,
        placeholder = { Text(placeholder, color = c.sub) },
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = if (number) KeyboardOptions(keyboardType = KeyboardType.Decimal) else KeyboardOptions.Default,
        shape = RoundedCornerShape(16.dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = c.tile, unfocusedContainerColor = c.tile,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
            focusedTextColor = c.text, unfocusedTextColor = c.text, cursorColor = c.accent,
        ),
        // [fill]: as wide as there is room for, up to [width] (so it fits a portrait screen too)
        modifier = if (fill) Modifier.widthIn(max = width).fillMaxWidth() else Modifier.width(width),
    )
}

/** A setting that is a text box under its title. */
@Composable
internal fun SFieldItem(title: String, value: String, sub: String? = null, placeholder: String = "", password: Boolean = false, number: Boolean = false, onChange: (String) -> Unit) {
    Segment {
    var v by remember(title, value) { mutableStateOf(value) }
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        SItem(title, sub)
        SField(v, { v = it; onChange(it) }, placeholder, password, number, width = 460.dp, fill = true)
    }
    }
}

/** A line of explanation inside a group. */
@Composable
internal fun SNote(text: String) {
    Segment {
    Text(text, color = LocalVw.current.sub, fontSize = 13.sp, modifier = Modifier.padding(vertical = 6.dp))
    }
}


/** A row of colour dots to pick from; the chosen one has a ring and a tick. */
@Composable
internal fun SColours(title: String, options: List<Pair<String, String>>, value: String, onPick: (String) -> Unit) {
    Segment {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        SItem(title, options.firstOrNull { it.first.equals(value, true) }?.second)
        Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for ((hex, name) in options) {
                val col = try { Color(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { Color.Gray }
                val sel = hex.equals(value, true)
                Box(
                    Modifier.size(44.dp).clip(androidx.compose.foundation.shape.CircleShape)
                        .border(if (sel) 3.dp else 1.dp, if (sel) c.accent else c.line, androidx.compose.foundation.shape.CircleShape)
                        .padding(if (sel) 5.dp else 3.dp).clip(androidx.compose.foundation.shape.CircleShape).background(col)
                        .clickable { onPick(hex) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (sel) androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Rounded.Check, name, tint = if (col.luminance() > 0.6f) Color(0xFF14171C) else Color.White, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
    }
}


/**
 * A choice shown as small pictures, for options that are hard to picture from words (lane styles, where the speed sits, the arrow).
 * [draw] paints option [id]'s picture.
 */
@Composable
internal fun SPictureChoice(
    title: String, sub: String?, options: List<Pair<String, String>>, value: String,
    draw: androidx.compose.ui.graphics.drawscope.DrawScope.(id: String, c: Vw) -> Unit, onPick: (String) -> Unit,
) {
    Segment {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        SItem(title, sub)
        Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            for ((id, label) in options) {
                val sel = id == value
                Column(
                    Modifier.clip(RoundedCornerShape(14.dp)).background(if (sel) c.accent.copy(alpha = 0.14f) else c.tile)
                        .border(2.dp, if (sel) c.accent else Color.Transparent, RoundedCornerShape(14.dp))
                        .pressClick { onPick(id) }.padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    androidx.compose.foundation.Canvas(Modifier.size(width = 96.dp, height = 64.dp).clip(RoundedCornerShape(8.dp))) { draw(id, c) }
                    Text(label, color = if (sel) c.accent else c.text, fontSize = 13.sp, fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, modifier = Modifier.padding(top = 6.dp))
                }
            }
        }
    }
    }
}
