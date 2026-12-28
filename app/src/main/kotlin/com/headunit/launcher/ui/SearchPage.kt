package com.headunit.launcher.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.LL
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Place
import com.headunit.launcher.PlaceInfo
import com.headunit.launcher.PlaceKind
import com.headunit.launcher.PreferenceKeys
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Searching on the upright home screen: a page of its own. The search bar rises from the bottom to the top and its card grows with
 * it until it covers the map; what's on the page comes up one after another behind it. Closing it plays the same thing backwards.
 * Four designs for what was found (Settings > HUD): "1" a list with filters, "2" the best match big, "5" tiles, "6" by distance.
 */

internal fun searchLook(engine: NavEngine): String = engine.prefs.s(PreferenceKeys.SEARCH_LOOK, "2")

private const val BAR_TOP = 10

/** One result as shown. [mins]: the drive there, -1 while it isn't known. */
private class SHit(val id: String, val place: Place, val group: String, val icon: ImageVector, val tint: Color, val dist: Double?, val mins: Int) {
    val track: Boolean get() = place.web.startsWith("gpx:")
}

private class Acts(val open: (Place) -> Unit, val go: (Place) -> Unit)

private fun signOf(p: Place, group: String, mine: Boolean): Pair<ImageVector, Color> {
    if (p.web.startsWith("gpx:")) return BoldGlyphs.route to Color(0xFFE77BA6)
    if (mine) return BoldGlyphs.star to PlaceTint
    if (group == PlaceKind.ADDRESS) return BoldGlyphs.home to Color(0xFFFF7A7C)
    if (group == PlaceKind.TOWN) return BoldGlyphs.flag to Color(0xFF6AA5FF)
    return when (val s = PlaceKind.sign(p.cat)) {
        "" -> BoldGlyphs.shop to Color(0xFFFFB347)
        "doctor" -> BoldGlyphs.doctor to Color(0xFF5FE0A0); "school" -> BoldGlyphs.school to Color(0xFF6AA5FF)
        "sport" -> BoldGlyphs.sport to Color(0xFF5BD0E0); "beach" -> BoldGlyphs.beach to Color(0xFFFFC53D)
        "park" -> BoldGlyphs.park to Color(0xFF5FE0A0); "car" -> BoldGlyphs.car to Color(0xFFA9B2D0)
        else -> findSign(s)
    }
}

private fun hitsOf(engine: NavEngine, list: List<Place>, here: LL?, mine: List<LL>, times: Map<String, Int>): List<SHit> {
    val seen = HashSet<String>()
    return list.mapNotNull { p ->
        val id = p.name + "|" + engine.placeTimeKey(p.pos)
        if (!seen.add(id)) return@mapNotNull null
        val g = PlaceKind.group(p.cat, p.name, p.sub, p.addressKey, p.onStreet)
        val (icon, tint) = signOf(p, g, mine.any { Geo.dist(it, p.pos) < 60.0 })
        SHit(id, p, g, icon, tint, here?.let { Geo.dist(it, p.pos) }, times[engine.placeTimeKey(p.pos)] ?: -1)
    }
}

/**
 * The page. [go]: how far it's open (0 to 1); [up]: it's open or opening; [fade]: it's going because something else takes the screen, so it
 * fades where it is instead of sinking. [fromY]: where the search bar is on the home screen. [type]: with the keyboard.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoxScope.SearchPage(engine: NavEngine, look: String, q: String, set: (String) -> Unit, up: Boolean, fade: Boolean, go: Animatable<Float, AnimationVector1D>, type: Boolean, locked: Boolean,
                                 field: FocusRequester, fromY: () -> Float, voice: () -> Unit, onFocus: (Boolean) -> Unit, close: () -> Unit, picked: () -> Unit) {
    val base = LocalVw.current
    val deep = remember(base) { deepVw(base) }
    CompositionLocalProvider(LocalVw provides deep) {
        val c = deep
        val solid = c.surface.copy(alpha = 1f)
        val dens = LocalDensity.current
        val kb = LocalSoftwareKeyboardController.current
        val focus = LocalFocusManager.current
        val scope = rememberCoroutineScope()
        val fading by rememberUpdatedState(fade)
        val back = rememberPageBack(up) { v -> scope.launch { go.snapTo(v(go.value)); close() } }
        // (read only while drawing)
        val v: () -> Float = { if (fading) 1f else minOf(go.value, 1f - 0.35f * back.value) }
        var pageY by remember { mutableFloatStateOf(0f) }
        // the bar's way: from where it is at home to the top
        val drop: () -> Float = { ((fromY() - pageY) - with(dens) { BAR_TOP.dp.toPx() }).coerceAtLeast(0f) * (1f - v()) }

        LaunchedEffect(up) {
            if (up) { if (type && !locked) { androidx.compose.runtime.withFrameNanos { }; try { field.requestFocus(); kb?.show() } catch (_: Exception) { } } }
            else { kb?.hide(); focus.clearFocus() }
        }
        // the keyboard put away with nothing typed: that was Android's back gesture, which the keyboard keeps for itself, so the page goes
        // too. (Not when the page put it away, or another window, like the voice one, is in front.)
        val keys = WindowInsets.isImeVisible
        var hadKeys by remember { mutableStateOf(false) }
        var ours by remember { mutableStateOf(false) }
        val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
        val empty by rememberUpdatedState(q.isEmpty())
        LaunchedEffect(keys, up) {
            if (keys) { hadKeys = true; ours = false }
            else if (hadKeys && up) {
                hadKeys = false
                if (ours) return@LaunchedEffect
                delay(60)
                if (empty && owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) close()
            }
        }
        val putAway = { ours = true; kb?.hide(); Unit }

        // what's found, kept as it was while the page leaves
        val live = engine.results
        var kept by remember { mutableStateOf(live) }
        if (up && kept !== live) kept = live
        val places = if (up) live else kept
        val herePos by remember(engine) { androidx.compose.runtime.derivedStateOf { engine.fix?.pos?.let { LL(Math.round(it.lat * 2000) / 2000.0, Math.round(it.lon * 2000) / 2000.0) } } }
        // (to about 50 m, so driving along doesn't rebuild the list with every position)
        val here = herePos
        val rawOwn = engine.prefs.s(PreferenceKeys.PLACES_CUSTOM, "") + engine.prefs.s(PreferenceKeys.PLACES_FAVOURITES, "") + engine.prefs.s(PreferenceKeys.PLACES_CONTACTS, "")
        val mine = remember(rawOwn) { listOfNotNull(engine.places.slot("home"), engine.places.slot("work")).map { it.pos } + engine.places.customs().map { it.place.pos } + engine.places.favourites().map { it.pos } + engine.places.contacts().map { it.place.pos } }
        val times = engine.searchMins.toMap()
        val hits = remember(places, here, mine, times) { hitsOf(engine, places, here, mine, times) }
        val rawRecent = engine.prefs.s(PreferenceKeys.PLACES_RECENT, "")
        val recents = remember(rawRecent, here, times) { hitsOf(engine, engine.places.recents().take(9), here, emptyList(), times).map { SHit(it.id, it.place, it.group, Icons.Rounded.History, Color(0xFFA9B2D0), it.dist, it.mins) } }
        val asking = q.isEmpty() && places.isEmpty()
        LaunchedEffect(places, asking, up) { if (up) engine.timeResults(if (asking) engine.places.recents().take(9) else places) }
        val acts = Acts({ p -> putAway(); picked(); engine.openPlace(p) }, { p -> putAway(); picked(); if (engine.pendingSave != null) engine.pickPlace(p) else engine.startRoute(p) })
        val chain = remember(places, q) { if (q.trim().length >= 2 && places.isNotEmpty()) engine.chainCount(q.trim()) else 0 }

        Box(Modifier.matchParentSize().onGloballyPositioned { pageY = it.positionInRoot().y }.graphicsLayer { alpha = if (fading) go.value.coerceIn(0f, 1f) else 1f }
            .drawBehind {
                // the home screen's card, growing until it fills the screen
                val x = v()
                val top = ((fromY() - pageY - 22.dp.toPx()).coerceAtLeast(0f)) * (1f - x)
                val r = 36.dp.toPx() * (1f - x)
                drawRoundRect(solid, Offset(0f, top), Size(size.width, size.height - top + r), CornerRadius(r), alpha = (x * 7f).coerceIn(0f, 1f))
            }.pointerInput(Unit) { detectTapGestures { } }, contentAlignment = Alignment.TopCenter) {
            Column(Modifier.widthIn(max = com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W.dp).fillMaxSize().padding(horizontal = 13.dp).padding(top = (BAR_TOP + 70).dp).graphicsLayer { translationY = drop() }) {
                val pad = PaddingValues(bottom = 18.dp)
                // (sits above the keyboard; the last rows scroll clear of the gesture bar)
                val room = Modifier.fillMaxWidth().weight(1f).navigationBarsPadding().imePadding()
                when {
                    asking -> Start(engine, recents, v, room, pad, acts, putAway) { picked(); engine.loadNearby(it, false) }
                    hits.isEmpty() -> if (q.trim().length >= 2 && !engine.searching && engine.searchedFor == q) NoneFound(v, voice) else if (q.trim().length >= 2) Waiting(v)
                    else -> Results(engine, look, q, hits, chain, v, room, pad, acts, putAway) { putAway(); engine.openChain(q.trim()) }
                }
            }
            Box(Modifier.widthIn(max = com.headunit.launcher.ScreenFit.UPRIGHT_CARD_W.dp).fillMaxWidth().padding(horizontal = 13.dp).padding(top = BAR_TOP.dp).graphicsLayer { translationY = drop() }) {
                Bar(engine, q, set, locked, field, v, voice, onFocus, { putAway(); engine.search(q) }, close)
            }
        }
    }
}

/** Android's back gesture pulls the page part of the way down with the finger; let go, [done] gets how to work out where it was. */
@Composable
private fun rememberPageBack(enabled: Boolean, done: ((Float) -> Float) -> Unit): Animatable<Float, AnimationVector1D> {
    val far = remember { arrayOfNulls<Animatable<Float, AnimationVector1D>>(1) }
    val a = rememberBackProgress(enabled) { val at = far[0]?.value ?: 0f; done { x -> minOf(x, 1f - 0.35f * at) } }
    far[0] = a
    return a
}

/** One after another: up into place as the page opens ([v]) and back down as it closes; and once more by itself when it's new on the page. */
@Composable
private fun Modifier.come(i: Int, v: () -> Float): Modifier {
    val still = !AppLook.anim || LocalSampleDesign.current != null
    // (once each: a row scrolled away and back is simply there)
    var been by rememberSaveable { mutableStateOf(false) }
    val own = remember { Animatable(if (still || been) 1f else 0f) }
    LaunchedEffect(Unit) { if (own.value < 1f) { been = true; if (i < 8) delay(i * 34L); own.animateTo(1f, spring(0.68f, 340f)) } }
    val n = i.coerceAtMost(6)
    return graphicsLayer {
        val t = ((v() - 0.28f - n * 0.06f) / 0.36f).coerceIn(0f, 1f)
        val s = own.value
        alpha = (t * s).coerceIn(0f, 1f)
        translationY = 54.dp.toPx() * (1f - t) + 30.dp.toPx() * (1f - s)
        val k = 0.92f + 0.08f * minOf(t, s); scaleX = k; scaleY = k
    }
}

/** The search bar: the home screen's own at first, then back, the field and clear (or voice). */
@Composable
private fun Bar(engine: NavEngine, q: String, set: (String) -> Unit, locked: Boolean, field: FocusRequester, v: () -> Float, voice: () -> Unit, onFocus: (Boolean) -> Unit, search: () -> Unit, close: () -> Unit) {
    val c = LocalVw.current
    val solid = c.surface.copy(alpha = 1f)
    val under = c.tile.compositeOver(solid)
    val quiet = c.sub.copy(alpha = 0.2f).compositeOver(solid)
    var focused by remember { mutableStateOf(false) }
    val edge by animateColorAsState(if (focused) c.accent else Color.Transparent, if (AppLook.anim) tween(220) else snap(), label = "edge")
    Box(Modifier.fillMaxWidth().height(60.dp)) {
        // back, coming out from under the field
        MorphBox(quiet, 30.dp, Modifier.size(58.dp, 60.dp).graphicsLayer { val x = ((v() - 0.35f) / 0.5f).coerceIn(0f, 1f); alpha = x; translationX = 30.dp.toPx() * (1f - x) }, close, endCorner = 11.dp) { p ->
            BoldIcon(BoldSign.DOWN, c.text, 28.dp, L.t("Back"), Modifier.graphicsLayer { rotationZ = 90f; translationX = -4.dp.toPx() * p.value })
        }
        // (its edges move while drawing only, so nothing is laid out again as it opens)
        Box(Modifier.fillMaxSize().drawBehind {
            val x = v()
            val left = 63.dp.toPx() * x; val right = size.width - 100.dp.toPx() * (1f - x)
            val r = size.height / 2; val l = r + (11.dp.toPx() - r) * x
            val p = androidx.compose.ui.graphics.Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(androidx.compose.ui.geometry.Rect(left, 0f, right, size.height), CornerRadius(l), CornerRadius(r), CornerRadius(r), CornerRadius(l))) }
            drawPath(p, under)
            if (edge.alpha > 0f) {
                val h = 1.5.dp.toPx()
                val e = androidx.compose.ui.graphics.Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(androidx.compose.ui.geometry.Rect(left + h, h, right - h, size.height - h), CornerRadius((l - h).coerceAtLeast(0f)), CornerRadius(r - h), CornerRadius(r - h), CornerRadius((l - h).coerceAtLeast(0f)))) }
                drawPath(e, edge, style = Stroke(3.dp.toPx()))
            }
        })
        Row(Modifier.fillMaxSize().padding(start = 81.dp, end = 7.dp).graphicsLayer { translationX = -63.dp.toPx() * (1f - v()) }, verticalAlignment = Alignment.CenterVertically) {
            BoldIcon(BoldSign.SEARCH, c.accent, 27.dp)
            Box(Modifier.weight(1f).padding(start = 12.dp, end = 6.dp), contentAlignment = Alignment.CenterStart) {
                if (q.isEmpty()) Words(if (locked) L.t("Tap the mic to search while driving") else L.t("Where to?"), if (locked) 13.sp else 17.sp, c.text.copy(alpha = 0.85f))
                BasicTextField(q, set, Modifier.fillMaxWidth().focusRequester(field).onFocusChanged { focused = it.isFocused; onFocus(it.isFocused) }, enabled = !locked, singleLine = true,
                    textStyle = TextStyle(color = c.text, fontFamily = AppFont, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold), cursorBrush = SolidColor(c.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { search() }))
            }
            if (engine.searching && q.isNotEmpty()) CircularProgressIndicator(Modifier.padding(end = 8.dp).size(22.dp), color = c.accent, strokeWidth = 3.dp)
            Box(Modifier.graphicsLayer { alpha = ((v() - 0.5f) * 2f).coerceIn(0f, 1f) }) {
                androidx.compose.animation.AnimatedContent(q.isEmpty(), label = "end", transitionSpec = {
                    if (AppLook.anim) (androidx.compose.animation.fadeIn(tween(150)) + androidx.compose.animation.scaleIn(spring(0.5f, 420f), initialScale = 0.5f)).togetherWithOut() else androidx.compose.animation.EnterTransition.None.togetherWithNone()
                }) { none ->
                    if (none) MorphBox(c.accent, 23.dp, Modifier.size(46.dp), voice) { BoldIcon(BoldSign.MIC, accentInk(c), 26.dp, L.t("Voice search"), Modifier.turning(it, 10f)) }
                    else MorphBox(quiet, 23.dp, Modifier.size(46.dp), { set("") }) { Icon(BoldGlyphs.cross, L.t("Clear"), tint = c.text, modifier = Modifier.size(22.dp).turning(it, 90f)) }
                }
            }
        }
        // the home screen's voice and arrow, gone by a third of the way up
        val ghost = Modifier.graphicsLayer { alpha = (1f - v() * 3f).coerceIn(0f, 1f) }
        Row(Modifier.align(Alignment.CenterEnd).then(ghost)) {
            Box(Modifier.size(54.dp, 60.dp).background(c.accent.copy(alpha = 0.26f).compositeOver(solid), RoundedCornerShape(30.dp, 0.dp, 0.dp, 30.dp)))
            Box(Modifier.size(72.dp, 60.dp).background(c.accent, CircleShape))
        }
    }
}

private fun androidx.compose.animation.EnterTransition.togetherWithOut() = androidx.compose.animation.ContentTransform(this, androidx.compose.animation.fadeOut(tween(90)) + androidx.compose.animation.scaleOut(tween(110), targetScale = 0.6f))
private fun androidx.compose.animation.EnterTransition.togetherWithNone() = androidx.compose.animation.ContentTransform(this, androidx.compose.animation.ExitTransition.None)

// ---------------------------------------------------------------- before anything is typed, while it looks, and nothing found

@Composable
private fun Start(engine: NavEngine, recents: List<SHit>, v: () -> Float, room: Modifier, pad: PaddingValues, acts: Acts, putAway: () -> Unit, find: (String) -> Unit) {
    val c = LocalVw.current
    val state = rememberLazyListState()
    val drag by state.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(drag) { if (drag) putAway() }
    val kinds = remember { chosenShortcuts(engine).ifEmpty { allShortcuts(engine).take(4) } }
    LazyColumn(room, state, contentPadding = pad, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        item("kinds") {
            Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                kinds.forEachIndexed { i, k ->
                    val (icon, tint) = if (k.kind == "lorrypark") k.icon to k.color else findSign(k.kind)
                    val solid = c.surface.copy(alpha = 1f)
                    Column(Modifier.weight(1f).come(i, v), horizontalAlignment = Alignment.CenterHorizontally) {
                        MorphBox(tint.copy(alpha = 0.18f).compositeOver(solid), if (i == 0) 26.dp else 9.dp, Modifier.fillMaxWidth().height(60.dp), { putAway(); find(k.kind) }, endCorner = if (i == kinds.size - 1) 26.dp else 9.dp) { p ->
                            Icon(if (icon === BoldGlyphs.mark) k.icon else icon, null, tint = tint.read(), modifier = Modifier.size(29.dp).turning(p))
                        }
                        Words(L.t(k.name), 12.5.sp, c.text, Modifier.padding(top = 5.dp))
                    }
                }
            }
        }
        if (recents.isNotEmpty()) {
            item("recent") { Words(L.t("Recent"), 15.sp, c.sub, Modifier.come(2, v).padding(start = 9.dp, bottom = 5.dp)) }
            itemsIndexed(recents, key = { _, h -> h.id }) { i, h -> OneHit(engine, h, "", corners(i, recents.size), false, acts, Modifier.animateItem().come(i + 3, v)) }
        }
    }
}

/** Soft bars where the results will be, a light running over them. */
@Composable
private fun Waiting(v: () -> Float) {
    val c = LocalVw.current
    val run = rememberPulse(AppLook.anim, 700, 0.35f, 1f)
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        for (i in 0 until 4) Row(Modifier.come(i, v).graphicsLayer { alpha = run.value }.fillMaxWidth().height(70.dp).background(c.tile, corners(i, 4)).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            val bar = c.sub.copy(alpha = 0.16f)
            Box(Modifier.size(46.dp).background(bar, RoundedCornerShape(17.dp)))
            Column(Modifier.padding(start = 13.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size((150 - 18 * (i % 3)).dp, 14.dp).background(bar, CircleShape)); Box(Modifier.size((96 + 14 * (i % 2)).dp, 11.dp).background(bar, CircleShape))
            }
        }
    }
}

@Composable
private fun NoneFound(v: () -> Float, voice: () -> Unit) {
    val c = LocalVw.current
    Column(Modifier.fillMaxWidth().padding(top = 26.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.come(0, v).size(92.dp).background(c.accent.copy(alpha = 0.17f), RoundedCornerShape(34.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.SearchOff, null, tint = c.accent.read(), modifier = Modifier.size(50.dp)) }
        Words(L.t("Nothing found"), 23.sp, c.text, Modifier.come(1, v))
        Text(L.t("Try other words, or add the town"), color = c.sub, fontSize = 15.sp, fontWeight = FontWeight.Bold, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.come(2, v))
        MorphBox(c.accent, 26.dp, Modifier.come(3, v).padding(top = 8.dp).height(52.dp), voice) { p ->
            Row(Modifier.padding(horizontal = 22.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) { BoldIcon(BoldSign.MIC, accentInk(c), 25.dp, null, Modifier.turning(p, 10f)); Words(L.t("Voice search"), 16.sp, accentInk(c)) }
        }
    }
}

// ---------------------------------------------------------------- what was found

private fun corners(i: Int, n: Int, out: Dp = 26.dp, inner: Dp = 8.dp) = RoundedCornerShape(if (i == 0) out else inner, if (i == 0) out else inner, if (i == n - 1) out else inner, if (i == n - 1) out else inner)

@Composable
private fun Results(engine: NavEngine, look: String, q: String, hits: List<SHit>, chain: Int, v: () -> Float, room: Modifier, pad: PaddingValues, acts: Acts, putAway: () -> Unit, all: () -> Unit) {
    var only by rememberSaveable { mutableStateOf("") }
    val groups = remember(hits) { listOf(PlaceKind.SHOP, PlaceKind.ADDRESS, PlaceKind.TOWN).filter { g -> hits.any { it.group == g } } }
    val shown = if ((look == "1" || look == "5") && only in groups) hits.filter { it.group == only } else hits
    val filters: (@Composable () -> Unit)? = if ((look == "1" || look == "5") && groups.size > 1) ({ Filters(groups, if (only in groups) only else "", Modifier.come(0, v)) { only = it } }) else null
    val branches: (@Composable (Modifier) -> Unit)? = if (chain >= 2) ({ m -> Branches(engine, chain, hits, q, m, all) }) else null
    if (look == "5") {
        val state = rememberLazyGridState()
        val drag by state.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(drag) { if (drag) putAway() }
        LaunchedEffect(q, shown.firstOrNull()?.id) { state.scrollToItem(0) }
        LazyVerticalGrid(GridCells.Fixed(2), room, state, contentPadding = pad, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (filters != null) item("filters", { GridItemSpan(2) }) { filters() }
            if (branches != null) item("all", { GridItemSpan(2) }) { branches(Modifier.come(1, v)) }
            gridItems(shown, key = { _, h -> h.id }) { i, h -> TileHit(engine, h, q, i == 0, acts, Modifier.animateItem().come(i + 1, v)) }
        }
        return
    }
    val state = rememberLazyListState()
    val drag by state.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(drag) { if (drag) putAway() }
    LaunchedEffect(q, shown.firstOrNull()?.id) { state.scrollToItem(0) }
    LazyColumn(room, state, contentPadding = pad, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        if (filters != null) item("filters") { Box(Modifier.padding(bottom = 6.dp)) { filters() } }
        when (look) {
            "2" -> {
                item("best") { Best(engine, hits[0], q, acts, Modifier.come(0, v).padding(bottom = 7.dp)) }
                if (branches != null) item("all") { branches(Modifier.come(1, v).padding(bottom = 7.dp)) }
                rows(engine, hits.drop(1), q, v, acts)
            }
            "6" -> {
                if (branches != null) item("all") { branches(Modifier.come(0, v).padding(bottom = 7.dp)) }
                near(engine, hits, q, v, acts)
            }
            else -> {
                if (branches != null) item("all") { branches(Modifier.come(1, v).padding(bottom = 7.dp)) }
                rows(engine, shown, q, v, acts)
            }
        }
    }
}

private fun LazyListScope.rows(engine: NavEngine, list: List<SHit>, q: String, v: () -> Float, acts: Acts) =
    itemsIndexed(list, key = { _, h -> h.id }) { i, h -> OneHit(engine, h, q, corners(i, list.size), false, acts, Modifier.animateItem().come(i + 1, v)) }

/** Design 6: by how far away they are, each stretch with a coloured band beside it. */
private fun LazyListScope.near(engine: NavEngine, hits: List<SHit>, q: String, v: () -> Float, acts: Acts) {
    val unit = if (engine.imperial) 1609.344 else 1000.0
    val steps = if (engine.imperial) listOf(5, 15) else listOf(10, 25)
    val word = if (engine.imperial) "mi" else "km"
    val far = hits.sortedBy { it.dist ?: 0.0 }
    val parts = listOf(Triple("< ${steps[0]} $word", Color(0xFF5FE0A0), far.filter { (it.dist ?: 0.0) < steps[0] * unit }),
        Triple("< ${steps[1]} $word", Color(0xFFFFB347), far.filter { (it.dist ?: 0.0).let { d -> d >= steps[0] * unit && d < steps[1] * unit } }),
        Triple("> ${steps[1]} $word", Color(0xFF6AA5FF), far.filter { (it.dist ?: 0.0) >= steps[1] * unit })).filter { it.third.isNotEmpty() }
    var before = 0
    for ((name, tint, list) in parts) {
        val from = before; before += list.size
        item(name) {
            Row(Modifier.animateItem().fillMaxWidth().padding(bottom = 6.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.come(from, v).width(42.dp).fillMaxHeight().background(tint.copy(alpha = 0.17f).compositeOver(LocalVw.current.surface.copy(alpha = 1f)), RoundedCornerShape(21.dp)), contentAlignment = Alignment.Center) {
                    Text(name, color = tint.read(), fontSize = 13.sp, fontFamily = AppFont, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false, modifier = Modifier.sideways())
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    list.forEachIndexed { i, h -> androidx.compose.runtime.key(h.id) { OneHit(engine, h, q, corners(i, list.size), false, acts, Modifier.come(from + i, v)) } }
                }
            }
        }
    }
}

/** Turned to read upwards: laid out as long as it is, taking only a line's height across. */
private fun Modifier.sideways() = layout { m, _ ->
    val p = m.measure(androidx.compose.ui.unit.Constraints())
    layout(p.height, p.width) { p.placeWithLayer((p.height - p.width) / 2, (p.width - p.height) / 2) { rotationZ = -90f } }
}

@Composable
private fun Filters(groups: List<String>, on: String, modifier: Modifier, pick: (String) -> Unit) {
    val c = LocalVw.current
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        for (g in listOf("") + groups) {
            val sel = g == on
            val fill by animateColorAsState(if (sel) c.accent else c.tile, if (AppLook.anim) tween(200) else snap(), label = "fill")
            val corner by animateDpAsState(if (sel) 21.dp else 12.dp, if (AppLook.anim) spring(0.5f, 420f) else snap(), label = "corner")
            MorphBox(fill, corner.coerceAtLeast(0.dp), Modifier.height(42.dp), { pick(g) }) {
                Words(when (g) { PlaceKind.SHOP -> L.t("Shops"); PlaceKind.ADDRESS -> L.t("Addresses"); PlaceKind.TOWN -> L.t("Towns"); else -> L.t("All") }, 14.sp, if (sel) accentInk(c) else c.text, Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

/** The part of the name that was typed, in the accent colour. */
@Composable
private fun Name(name: String, q: String, size: TextUnit) {
    val c = LocalVw.current
    val at = if (q.isBlank()) -1 else name.indexOf(q.trim(), ignoreCase = true)
    val lit = c.accent.read()
    val text = remember(name, q, lit) { buildAnnotatedString { append(name); if (at >= 0) addStyle(SpanStyle(color = lit), at, (at + q.trim().length).coerceAtMost(name.length)) } }
    Text(text, color = c.text, maxLines = 1, overflow = TextOverflow.Ellipsis, style = TextStyle(fontFamily = AppFont, fontSize = size, fontWeight = FontWeight.ExtraBold))
}

@Composable
private fun Sign(h: SHit, size: Dp, filled: Boolean) {
    val c = LocalVw.current
    val corner = size * 0.37f
    PlaceLogo(h.place, size) {
        Box(Modifier.size(size).background(if (filled) h.tint else h.tint.copy(alpha = 0.17f).compositeOver(c.tile.compositeOver(c.surface.copy(alpha = 1f))), RoundedCornerShape(corner)), contentAlignment = Alignment.Center) {
            Icon(h.icon, null, tint = if (filled) Color(0xFF14162A) else h.tint.read(), modifier = Modifier.size(size * 0.57f))
        }
    }
}

private fun minutes(h: SHit) = if (h.mins < 0) "" else if (h.mins < 60) L.t("{0} min", h.mins) else Geo.fmtDur(h.mins * 60.0)

@Composable
private fun GoKey(h: SHit, w: Dp, tall: Dp, strong: Boolean, acts: Acts) {
    if (h.track) return
    val c = LocalVw.current
    val fill = if (strong) c.accent else c.accent.copy(alpha = 0.24f).compositeOver(c.surface.copy(alpha = 1f))
    MorphBox(fill, tall / 2, Modifier.size(w, tall), { acts.go(h.place) }) { p -> Icon(Icons.Rounded.Navigation, L.t("Go"), tint = if (strong) accentInk(c) else c.accent.read(), modifier = Modifier.size(25.dp).turning(p)) }
}

/** A result as a row. */
@Composable
private fun OneHit(engine: NavEngine, h: SHit, q: String, shape: RoundedCornerShape, on: Boolean, acts: Acts, modifier: Modifier) {
    val c = LocalVw.current
    Row(modifier.fillMaxWidth().height(70.dp).clip(shape).background(if (on) c.accent.copy(alpha = 0.24f).compositeOver(c.surface.copy(alpha = 1f)) else c.tile).clickable { acts.open(h.place) }.padding(start = 11.dp, end = 9.dp), verticalAlignment = Alignment.CenterVertically) {
        Sign(h, 46.dp, false)
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
            Name(h.place.name, q, 17.sp)
            if (h.place.sub.isNotBlank()) Words(h.place.sub, 13.sp, c.sub, weight = FontWeight.Bold)
        }
        val min = minutes(h); val km = h.dist?.let { Geo.fmtDist(it, engine.imperial) }.orEmpty()
        Column(Modifier.padding(end = 9.dp), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy((-2).dp)) {
            if (min.isNotEmpty()) Words(min, 15.sp, c.text)
            if (km.isNotEmpty()) Words(km, if (min.isEmpty()) 14.sp else 12.5.sp, c.sub, weight = FontWeight.Bold)
        }
        GoKey(h, 52.dp, 48.dp, on, acts)
    }
}

/** Design 5: a result as a tile. */
@Composable
private fun TileHit(engine: NavEngine, h: SHit, q: String, on: Boolean, acts: Acts, modifier: Modifier) {
    val c = LocalVw.current
    Column(modifier.fillMaxWidth().height(146.dp).clip(RoundedCornerShape(28.dp)).background(if (on) c.accent.copy(alpha = 0.24f).compositeOver(c.surface.copy(alpha = 1f)) else c.tile).clickable { acts.open(h.place) }.padding(13.dp), verticalArrangement = Arrangement.SpaceBetween) {
        Row(verticalAlignment = Alignment.CenterVertically) { Sign(h, 46.dp, true); Box(Modifier.weight(1f)); GoKey(h, 52.dp, 44.dp, on, acts) }
        Column(verticalArrangement = Arrangement.spacedBy((-2).dp)) {
            Name(h.place.name, q, 16.5.sp)
            if (h.place.sub.isNotBlank()) Words(h.place.sub, 12.5.sp, c.sub, weight = FontWeight.Bold)
            Words(listOf(minutes(h), h.dist?.let { Geo.fmtDist(it, engine.imperial) }.orEmpty()).filter { it.isNotEmpty() }.joinToString(" · "), 14.sp, h.tint.read())
        }
    }
}

/** Design 2: the likeliest place big, with everything there is to do with it. */
@Composable
private fun Best(engine: NavEngine, h: SHit, q: String, acts: Acts, modifier: Modifier) {
    val c = LocalVw.current
    val live = LocalSampleDesign.current == null
    val ctx = LocalContext.current
    val solid = c.surface.copy(alpha = 1f)
    val fill = remember(c) { Brush.linearGradient(listOf(c.accent.copy(alpha = 0.40f).compositeOver(solid), c.accent.copy(alpha = 0.17f).compositeOver(solid))) }
    // its phone number, from OpenStreetMap, once the results have settled
    var phone by remember(h.id) { mutableStateOf("") }
    if (live) LaunchedEffect(h.id) {
        if (h.group != PlaceKind.SHOP || h.track) return@LaunchedEffect
        delay(1300)
        phone = withContext(Dispatchers.IO) { try { if (engine.hasOnline) PlaceInfo.lookup(h.place.pos, h.place.name)?.phone.orEmpty() else "" } catch (_: Exception) { "" } }
    }
    val rawFav = engine.prefs.s(PreferenceKeys.PLACES_FAVOURITES, "")
    val fav = remember(rawFav, h.id) { engine.places.isFavourite(h.place) }
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(34.dp)).background(fill).clickable { acts.open(h.place) }.padding(15.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Sign(h, 60.dp, true)
            Column(Modifier.weight(1f).padding(start = 13.dp), verticalArrangement = Arrangement.spacedBy((-1).dp)) {
                Words(L.t("Best match"), 12.5.sp, c.accent.read())
                Name(h.place.name, "", 21.sp)
                Words(listOf(h.dist?.let { Geo.fmtDist(it, engine.imperial) }.orEmpty(), h.place.sub).filter { it.isNotBlank() }.joinToString(" · "), 14.sp, c.text.copy(alpha = 0.75f), weight = FontWeight.Bold)
            }
        }
        if (!h.track) Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            val ink = accentInk(c)
            MorphBox(c.accent, 28.dp, Modifier.weight(1f).height(56.dp), { acts.go(h.place) }, endCorner = 10.dp) { p ->
                Row(Modifier.fillMaxSize().padding(start = 18.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Navigation, null, tint = ink, modifier = Modifier.size(26.dp).turning(p))
                    Words(L.t("Go"), 19.sp, ink, Modifier.weight(1f).padding(horizontal = 9.dp))
                    val min = minutes(h)
                    if (min.isNotEmpty()) Box(Modifier.height(40.dp).background(ink, RoundedCornerShape(20.dp, 8.dp, 8.dp, 20.dp)).padding(horizontal = 13.dp), contentAlignment = Alignment.Center) { Words(min, 15.sp, if (ink == Color.White) Color(0xFF14162A) else Color.White) }
                }
            }
            val soft = c.text.copy(alpha = 0.13f).compositeOver(c.accent.copy(alpha = 0.26f).compositeOver(solid))
            MorphBox(soft, 10.dp, Modifier.size(56.dp), { engine.places.toggleFavourite(h.place) }) { p -> Icon(if (fav) Icons.Rounded.Star else Icons.Rounded.StarBorder, L.t("Favourite"), tint = if (fav) Color(0xFFFFC53D).read() else c.text, modifier = Modifier.size(27.dp).turning(p, 72f)) }
            MorphBox(soft, 10.dp, Modifier.size(56.dp), {
                if (phone.isEmpty()) acts.open(h.place)
                else try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:" + phone.substringBefore(';').trim()))) } catch (_: Exception) { }
            }, endCorner = 28.dp) { p -> Icon(if (phone.isEmpty()) Icons.Rounded.Info else Icons.Rounded.Call, if (phone.isEmpty()) L.t("Details") else L.t("Call"), tint = c.text, modifier = Modifier.size(25.dp).turning(p)) }
        }
    }
}

/** "See all 6 locations", when several branches of what was typed are nearby. */
@Composable
private fun Branches(engine: NavEngine, count: Int, hits: List<SHit>, q: String, modifier: Modifier, all: () -> Unit) {
    val c = LocalVw.current
    val near = remember(hits, q) { hits.filter { it.place.name.startsWith(q.trim(), true) }.mapNotNull { it.dist }.minOrNull() }
    MorphBox(c.accent.copy(alpha = 0.2f).compositeOver(c.surface.copy(alpha = 1f)), 24.dp, modifier.fillMaxWidth().height(62.dp), all) { p ->
        Row(Modifier.fillMaxSize().padding(horizontal = 11.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).background(c.accent, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Map, null, tint = accentInk(c), modifier = Modifier.size(25.dp).turning(p)) }
            Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy((-2).dp)) {
                Words(L.t("See all {0} locations", count), 16.sp, c.text)
                Words(L.t(if (engine.imperial) "Within 10 miles" else "Within 15 km") + (near?.let { " · " + L.t("nearest {0}", Geo.fmtDist(it, engine.imperial)) } ?: ""), 13.sp, c.sub, weight = FontWeight.Bold)
            }
            BoldIcon(BoldSign.DOWN, c.accent.read(), 24.dp, null, Modifier.graphicsLayer { rotationZ = -90f; translationX = 4.dp.toPx() * p.value })
        }
    }
}

// ---------------------------------------------------------------- an example for the settings

/** What was found in design [look], for "Sa". */
@Composable
internal fun SearchSample(engine: NavEngine, look: String) {
    val hits = remember(L.locale) {
        fun hit(i: Int, name: String, sub: String, group: String, cat: String, km: Double, min: Int): SHit {
            val p = Place(name, sub, LL(48.0 + i, 8.0)); p.cat = cat
            val (icon, tint) = signOf(p, group, false)
            return SHit("s$i", p, group, icon, tint, km * 1000, min)
        }
        listOf(hit(0, "Sanus", "Marktplatz 5", PlaceKind.SHOP, "poi:shop", 8.3, 11), hit(1, "Sandweg 12", "72202 Nagold", PlaceKind.ADDRESS, "", 9.1, 13), hit(2, "Safran", "Bahnhofstr. 18", PlaceKind.SHOP, "poi:restaurant", 12.0, 16),
            hit(3, "Salinenapotheke", "Hauptstr. 40", PlaceKind.SHOP, "poi:pharmacy", 19.0, 22), hit(4, "Sankenbachsee", "Baiersbronn", PlaceKind.SHOP, "poi:lake", 31.0, 36), hit(5, "Sasbach", "Ortenaukreis", PlaceKind.TOWN, "", 62.0, 58))
    }
    CompositionLocalProvider(LocalVw provides deepVw(LocalVw.current), LocalSampleDesign provides look) {
        val c = LocalVw.current
        if (look == "stock") {
            // (the app's own: a card of results over the map, the bar under it)
            Box(Modifier.fillMaxSize()) {
                MapGround()
                Column(Modifier.align(Alignment.BottomCenter)) {
                    Column(Modifier.padding(horizontal = 10.dp).padding(bottom = 8.dp).fillMaxWidth().background(c.surface.copy(alpha = 1f), RoundedCornerShape(26.dp)).padding(vertical = 8.dp)) {
                        for (h in hits.take(4)) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(42.dp).background(c.tile, CircleShape), contentAlignment = Alignment.Center) { Icon(BoldGlyphs.mark, null, tint = Color(0xFFEA4335), modifier = Modifier.size(22.dp)) }
                            Column(Modifier.weight(1f).padding(start = 13.dp)) { Words(h.place.name, 17.sp, c.text); Words(h.place.sub, 13.sp, c.sub, weight = FontWeight.Medium) }
                            Box(Modifier.size(58.dp, 42.dp).background(c.accent, CircleShape), contentAlignment = Alignment.Center) { Words(L.t("Go"), 15.sp, accentInk(c)) }
                        }
                    }
                    Box(Modifier.fillMaxWidth().background(c.surface.copy(alpha = 1f), RoundedCornerShape(34.dp, 34.dp, 0.dp, 0.dp)).padding(13.dp)) { SampleBar(false) }
                }
            }
            return@CompositionLocalProvider
        }
        Column(Modifier.fillMaxSize().background(c.surface.copy(alpha = 1f)).padding(horizontal = 13.dp).padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SampleBar(true)
            val acts = remember { Acts({}, {}) }
            val v = { 1f }
            Results(engine, look, "Sa", hits, 0, v, Modifier.fillMaxWidth().weight(1f), PaddingValues(0.dp), acts, {}) { }
        }
    }
}

@Composable
private fun SampleBar(back: Boolean) {
    val c = LocalVw.current
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        if (back) Box(Modifier.size(58.dp, 60.dp).background(c.sub.copy(alpha = 0.2f), RoundedCornerShape(30.dp, 11.dp, 11.dp, 30.dp)), contentAlignment = Alignment.Center) { BoldIcon(BoldSign.DOWN, c.text, 28.dp, null, Modifier.graphicsLayer { rotationZ = 90f }) }
        Row(Modifier.weight(1f).height(60.dp).background(c.tile, if (back) RoundedCornerShape(11.dp, 30.dp, 30.dp, 11.dp) else RoundedCornerShape(30.dp)).padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            BoldIcon(BoldSign.SEARCH, c.accent, 27.dp); Words("Sa", 19.sp, c.text, Modifier.padding(start = 12.dp))
        }
    }
}
