package com.headunit.launcher.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import com.headunit.launcher.ui.springMenu as spring
import com.headunit.launcher.ui.tweenMenu as tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.headunit.launcher.AppLook
import com.headunit.launcher.Clock
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Place
import com.headunit.launcher.PreferenceKeys
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val MAX_STOPS = 8

/** Within a list, a row's corners: big at the very top and bottom, small in between. */
private fun corners(first: Boolean, last: Boolean) = RoundedCornerShape(if (first) 24.dp else 8.dp, if (first) 24.dp else 8.dp, if (last) 24.dp else 8.dp, if (last) 24.dp else 8.dp)

@Composable
internal fun Words(text: String, size: TextUnit, color: Color, modifier: Modifier = Modifier, weight: FontWeight = FontWeight.ExtraBold) {
    Text(text, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = modifier,
        style = TextStyle(fontFamily = AppFont, fontSize = size, fontWeight = weight, fontFeatureSettings = "tnum"))
}

@Composable
internal fun Dot(color: Color, content: @Composable () -> Unit) {
    Box(Modifier.size(40.dp).background(color, CircleShape), contentAlignment = Alignment.Center) { content() }
}

/** A stop swiped away, with where it was, for bringing it back. */
private class Gone(val place: Place, val at: Int)

/**
 * The stops on the way, on a phone held upright: search (typed or spoken) with the button that closes the page beside it, your
 * places and the people you visit, kinds of place along the route, and the stops with what each adds to the trip. The handle on
 * the right moves a stop up or down, a swipe to the right takes it out, a tap opens what can be done with it. Nothing changes
 * until "Update route" is tapped, which says beforehand how much longer the trip gets.
 */
@Composable
internal fun StopsSheet(engine: NavEngine, modifier: Modifier, onClose: () -> Unit) {
    val c = LocalVw.current
    val focus = LocalFocusManager.current
    // (picked up again when a stop is added from the list of places along the route, or one is reached)
    var stops by remember(engine.via) { mutableStateOf(engine.via) }
    // where the trip ends: the last row of the list, which can be moved like any other
    var goal by remember(engine.dest) { mutableStateOf(engine.dest) }
    val all = stops + listOfNotNull(goal)
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Place>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    /** The stop another place is being looked for ("Change"), by its number, or -1. */
    var swap by remember(engine.via, engine.dest) { mutableIntStateOf(-1) }
    var gone by remember(engine.via) { mutableStateOf<Gone?>(null) }
    var draft by remember { mutableStateOf<PlaceDraft?>(null) }
    LaunchedEffect(q) {
        if (q.trim().length < 3) { results = emptyList(); busy = false; return@LaunchedEffect }
        delay(500)
        busy = true
        results = try { engine.findPlaces(q) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { emptyList() }
        busy = false
    }
    // what the stops come to; kept on screen while a changed list is worked out, but not used for it
    var plan by remember { mutableStateOf<Pair<List<Place>, NavEngine.StopPlan>?>(null) }
    LaunchedEffect(all) {
        if (stops.isEmpty() && stops == engine.via && goal == engine.dest) { plan = null; return@LaunchedEffect }
        delay(600)
        // (a weak signal: tried again a few times; what did come back isn't asked for twice)
        for (n in 1..4) {
            val r = engine.planStops(stops, goal) { plan = all to it }
            if (r != null) { plan = all to r; if (stops.size > 4 || r.adds.none { it == null }) break }
            delay(5000L * n)
        }
    }
    val fits = plan?.takeIf { it.first == all }?.second
    val changed = stops != engine.via || goal != engine.dest
    val along = engine.route != null && engine.dest != null
    val field = remember { FocusRequester() }
    // opened while choosing a route with no stops yet: the search is what's wanted, so the keyboard comes with it
    val fresh = remember { engine.previewing && engine.via.isEmpty() }
    var near by remember { mutableStateOf<List<Place>>(emptyList()) }
    LaunchedEffect(Unit) { if (fresh) { delay(if (AppLook.anim) 330 else 60); try { field.requestFocus() } catch (_: Exception) { } }; if (engine.previewing) near = engine.placesOnWay() }

    fun take(p: Place) {
        val at = swap
        if (at == stops.size && goal != null) goal = p
        else stops = if (at in stops.indices) stops.toMutableList().also { it[at] = p } else (stops + p).take(MAX_STOPS)
        swap = -1; gone = null; q = ""; results = emptyList(); focus.clearFocus()
    }
    BackHandler(enabled = swap >= 0 || draft != null) { if (draft != null) draft = null else { swap = -1; q = ""; focus.clearFocus() } }

    fun undo() { stops = engine.via; goal = engine.dest; gone = null; swap = -1 }
    // swiped down it closes, as with its arrow: back to the drive
    SheetCard(modifier, up = {}, down = { if (draft == null) { focus.clearFocus(); onClose() } }, tap = { focus.clearFocus() }) {
        AnimatedContent(draft, transitionSpec = {
            if (AppLook.anim) (fadeIn(tween(200, 60)) + slideInVertically(spring(0.75f, 500f)) { it / 8 }) togetherWith fadeOut(tween(90)) using SizeTransform(true) { _, _ -> spring(0.85f, 450f) }
            else EnterTransition.None togetherWith ExitTransition.None using SizeTransform(true) { _, _ -> snap() }
        }, label = "stops") { d ->
            if (d != null) PlaceEditor(engine, d) { draft = null }
            else Column {
                val changing = all.getOrNull(swap)
                val speak = rememberVoiceInput(L.t("Search for a stop to add")) { said -> q = said }
                StopSearch(q, { q = it }, if (changing != null) L.t("New place for {0}", changing.name) else L.t("Add a stop"), busy, changing != null, field, LocalVw.current.surface.copy(alpha = 1f), speak,
                    // the keyboard's search key: everything matching along the route, on the map
                    onSearch = { if (q.trim().length >= 2 && along && swap < 0) engine.openStopSearch(q.trim()) },
                    onDown = { if (swap >= 0) { swap = -1; q = ""; focus.clearFocus() } else onClose() })
                if (q.trim().length >= 3) {
                    val rows = results.take(8)
                    val map = along && swap < 0
                    val lead = if (map) 1 else 0
                    Column(Modifier.weight(1f, fill = false).padding(top = 10.dp).calmScroll(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        if (map) Found(corners(true, rows.isEmpty()), Icons.Rounded.Map, L.t("See them along your route"), L.t("On the map, with the time each adds")) { engine.openStopSearch(q.trim()) }
                        rows.forEachIndexed { i, p -> Found(corners(i + lead == 0, i == rows.size - 1), if (swap >= 0) Icons.Rounded.Check else Icons.Rounded.Add, p.name, p.sub) { take(p) } }
                    }
                } else {
                    Box(Modifier.padding(top = 10.dp)) { Quick(engine, home = false, folded = false, kinds = along, edit = { draft = it }) { take(it) } }
                    if (stops.isEmpty() && !changed && near.isNotEmpty()) Column(Modifier.weight(1f, fill = false).padding(top = 12.dp).calmScroll(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Words(L.t("On the way"), 13.5.sp, c.sub, Modifier.padding(start = 8.dp, bottom = 4.dp))
                        near.forEachIndexed { i, p -> Found(corners(i == 0, i == near.size - 1), Icons.Rounded.Add, p.name, p.sub) { take(p) } }
                    }
                    else if (all.isNotEmpty() && !(fresh && stops.isEmpty() && !changed)) {
                        Column(Modifier.weight(1f, fill = false).padding(top = 10.dp).clip(RoundedCornerShape(24.dp)).calmScroll()) { StopRows(engine, all, goal != null, fits, !changed, swap,
                            change = { l -> if (goal != null && l.isNotEmpty()) { stops = l.dropLast(1); goal = l.last() } else stops = l; gone = null; swap = -1 },
                            remove = { i -> stops.getOrNull(i)?.let { p -> stops = stops.filterIndexed { n, _ -> n != i }; gone = Gone(p, i); swap = -1 } },
                            swapFor = { i ->
                                swap = i; gone = null
                                try { field.requestFocus() } catch (_: Exception) { }
                            },
                            save = { p, contact -> draft = if (contact) PlaceDraft("contact", place = p) else PlaceDraft("place", name = p.name.take(24), place = p) }) }
                    }
                }
                gone?.let { g ->
                    key(g) { Box(Modifier.padding(top = 10.dp)) { UndoBar(g.place.name, { if (gone === g) gone = null }) { stops = stops.toMutableList().also { it.add(g.at.coerceIn(0, it.size), g.place) }; gone = null } } }
                }
                if (changed) Box(Modifier.padding(top = 10.dp)) { UpdateRow(engine, fits, { undo() }) { goal?.let { engine.setTrip(stops, it) }; onClose() } }
            }
        }
    }
}

/**
 * The trip card's page of stops: the same rows as on the stops page, to be dragged into another order and swiped away; a tap shows
 * the stop on the map. Nothing changes until "Update route" is tapped, which takes the place of "Add stop" meanwhile.
 */
@Composable
internal fun HudStops(engine: NavEngine, height: androidx.compose.ui.unit.Dp, onTouch: () -> Unit, close: () -> Unit) {
    val c = LocalVw.current
    var stops by remember(engine.via) { mutableStateOf(engine.via) }
    var goal by remember(engine.dest) { mutableStateOf(engine.dest) }
    val all = stops + listOfNotNull(goal)
    var gone by remember(engine.via) { mutableStateOf<Gone?>(null) }
    var plan by remember { mutableStateOf<Pair<List<Place>, NavEngine.StopPlan>?>(null) }
    LaunchedEffect(all) {
        if (stops.isEmpty() && stops == engine.via && goal == engine.dest) { plan = null; return@LaunchedEffect }
        delay(600)
        for (n in 1..4) {
            val r = engine.planStops(stops, goal) { plan = all to it }
            if (r != null) { plan = all to r; if (stops.size > 4 || r.adds.none { it == null }) break }
            delay(5000L * n)
        }
    }
    val fits = plan?.takeIf { it.first == all }?.second
    val changed = stops != engine.via || goal != engine.dest
    // (a changed list isn't lost by the card folding away on its own)
    LaunchedEffect(changed) { while (changed) { onTouch(); delay(10_000) } }
    val speak = rememberVoiceInput(L.t("Search for a stop to add")) { said -> if (said.isNotBlank()) { close(); engine.openStopSearch(said.trim()) } }
    Column(Modifier.fillMaxWidth().height(height)) {
        Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(24.dp)).calmScroll()) {
            StopRows(engine, all, goal != null, fits, !changed, -1,
                change = { l -> onTouch(); if (goal != null && l.isNotEmpty()) { stops = l.dropLast(1); goal = l.last() } else stops = l; gone = null },
                remove = { i -> onTouch(); stops.getOrNull(i)?.let { p -> stops = stops.filterIndexed { n, _ -> n != i }; gone = Gone(p, i) } },
                swapFor = { }, save = { _, _ -> },
                tap = { i -> all.getOrNull(i)?.let { p ->
                    val there = if (changed) null else if (i < stops.size) engine.stopEtas.getOrNull(i)?.takeIf { Geo.dist(it.place.pos, p.pos) < 5.0 }?.arrive else engine.eta?.arrive
                    val name = if (p.name.length > 24) p.name.take(23) + "…" else p.name
                    close(); engine.showStop(p, listOfNotNull(name, there).joinToString(" · "))
                } }, rise = true)
        }
        gone?.let { g -> key(g) { Box(Modifier.padding(top = 8.dp)) { UndoBar(g.place.name, { if (gone === g) gone = null }) { stops = stops.toMutableList().also { it.add(g.at.coerceIn(0, it.size), g.place) }; gone = null } } } }
        Box(Modifier.padding(top = 8.dp).rise(4)) {
            AnimatedContent(changed, transitionSpec = {
                if (AppLook.anim) (fadeIn(tween(180, 50)) + slideInVertically(spring(0.7f, 450f)) { it / 2 }) togetherWith fadeOut(tween(90)) using SizeTransform(false) else EnterTransition.None togetherWith ExitTransition.None
            }, label = "foot") { ch ->
                if (ch) UpdateRow(engine, fits, { stops = engine.via; goal = engine.dest; gone = null }) { goal?.let { engine.setTrip(stops, it) }; close() }
                else { val ctx = androidx.compose.ui.platform.LocalContext.current
                    StopsFoot(engine.live, liveButton(engine.prefs), engine.route != null && engine.dest != null && !engine.isCar, { close(); engine.stopsEditor = true }, speak) { onTouch(); sendLink(ctx, engine) }
                }
            }
        }
    }
}

/** The colours inside the upright screen's sheets: what lies in them is as dark as the turn card's own fields, instead of the lighter grey of tiles. */
internal fun deepVw(c: Vw): Vw = if (!c.dark || c.low || c.surface.luminance() < 0.004f) c else c.copy(tile = lerp(c.surface.copy(alpha = 1f), Color.Black, 0.32f))

/** Scrolls only once there's more than fits, so that until then a swipe reaches the sheet. */
@Composable
internal fun Modifier.calmScroll(): Modifier { val s = rememberScrollState(); return verticalScroll(s, enabled = s.maxValue > 0) }

/** A sheet along the bottom of the upright screen: one card with a handle. A swipe down shows less of it ([down]), one up all of it ([up]). */
@Composable
internal fun SheetCard(modifier: Modifier, up: () -> Unit, down: () -> Unit, tap: () -> Unit = {}, dragged: ((Float) -> Unit)? = null, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    val c0 = LocalVw.current
    val c = remember(c0) { deepVw(c0) }
    val scope = rememberCoroutineScope()
    val pull = remember { Animatable(0f) }
    // (how far the finger has gone, down positive, for what fades along with the sheet; let go, it runs back to nothing)
    val told by rememberUpdatedState(dragged)
    val goUp by rememberUpdatedState(up)
    val goDown by rememberUpdatedState(down)
    val tapped by rememberUpdatedState(tap)
    Column(modifier.graphicsLayer { translationY = pull.value }.bottomCard(14.dp, c.surface.copy(alpha = 1f))
        // (taps and drags stay here: the map isn't moved by a near miss)
        .pointerInput(Unit) { detectTapGestures { tapped() } }
        .pointerInput(Unit) {
            var far = 0f
            fun settle() {
                scope.launch { pull.animateTo(0f, if (AppLook.anim) spring(0.7f, 450f) else snap()) }
                if (told != null) { val from = far; scope.launch { Animatable(from).animateTo(0f, if (AppLook.anim) spring(0.9f, 450f) else snap()) { told?.invoke(value) } } }
            }
            detectVerticalDragGestures(onDragStart = { far = 0f }, onDragEnd = {
                if (far > 44.dp.toPx()) goDown() else if (far < -36.dp.toPx()) goUp()
                settle()
            }, onDragCancel = { settle() }) { ch, dy ->
                ch.consume(); far += dy
                told?.invoke(far)
                val to = (far * 0.55f).coerceIn(0f, 80.dp.toPx())
                scope.launch { pull.snapTo(to) }
            }
        }
        .navigationBarsPadding().padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
        Box(Modifier.fillMaxWidth().height(20.dp), contentAlignment = Alignment.Center) { Box(Modifier.size(40.dp, 5.dp).background(c.sub.copy(alpha = 0.45f), CircleShape)) }
        androidx.compose.runtime.CompositionLocalProvider(LocalVw provides c) { content() }
    }
}

/** A card of its own on the map, in the sheets' colours: the search bar when it's kept at the top. */
@Composable
internal fun FloatCard(modifier: Modifier = Modifier, elevation: androidx.compose.ui.unit.Dp = 0.dp, content: @Composable () -> Unit) {
    val c = deepVw(LocalVw.current)
    Box(modifier.fillMaxWidth().panel(elevation, RoundedCornerShape(36.dp), c.surface.copy(alpha = 1f)).padding(10.dp)) { androidx.compose.runtime.CompositionLocalProvider(LocalVw provides c) { content() } }
}

private fun clockIn(secs: Double) = Clock.hm(System.currentTimeMillis() + (secs * 1000).toLong())

/** Search, voice and the button that closes the page, each a pill sliding over the one before it. The voice pill makes room while you type. */
@Composable
internal fun StopSearch(q: String, set: (String) -> Unit, hint: String, busy: Boolean, changing: Boolean, field: FocusRequester, solid: Color, speak: () -> Unit,
                        locked: Boolean = false, up: Boolean = false, downLabel: String = L.t("Close"), onFocus: (Boolean) -> Unit = {},
                        /** The field only opens something (the search page): nothing is typed here. */
                        open: (() -> Unit)? = null, onSearch: () -> Unit, onDown: () -> Unit) {
    val c = LocalVw.current
    var focused by remember { mutableStateOf(false) }
    var listening by remember { mutableStateOf(false) }
    // (listening until the phone's voice window has gone again; or straight away when it never came)
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    androidx.compose.runtime.DisposableEffect(owner) {
        val watch = androidx.lifecycle.LifecycleEventObserver { _, e -> if (e == androidx.lifecycle.Lifecycle.Event.ON_RESUME) listening = false }
        owner.lifecycle.addObserver(watch)
        onDispose { owner.lifecycle.removeObserver(watch) }
    }
    LaunchedEffect(listening) { if (listening) { delay(1500); if (owner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) listening = false } }
    val mic by animateFloatAsState(if (focused || q.isNotEmpty()) 0f else 1f, if (AppLook.anim) spring(0.75f, 420f) else snap(), label = "mic")
    val wide by animateFloatAsState(if (listening) 1f else 0f, if (AppLook.anim) spring(0.6f, 380f) else snap(), label = "wide")
    val edge by animateColorAsState(if (changing || focused) c.accent else Color.Transparent, if (AppLook.anim) tween(180) else snap(), label = "edge")
    val m = mic.coerceIn(0f, 1f); val w = wide.coerceIn(0f, 1.2f)
    val under = c.tile.compositeOver(solid)
    val middle = c.accent.copy(alpha = 0.26f).compositeOver(solid)
    // each pill has a gap round it in the colour of the page, where it lies over the next
    fun Modifier.gap() = drawBehind {
        val g = 5.dp.toPx()
        drawRoundRect(solid, Offset(-g, -g), Size(size.width + 2 * g, size.height + 2 * g), CornerRadius(size.height / 2 + g))
    }
    Box(Modifier.fillMaxWidth().height(60.dp)) {
        Row(Modifier.fillMaxSize().padding(end = (50 + 50 * m + 34 * w).dp).clip(CircleShape).background(under).drawBehind {
                if (edge.alpha > 0f) drawRoundRect(edge, Offset(1.5.dp.toPx(), 1.5.dp.toPx()), Size(size.width - 3.dp.toPx(), size.height - 3.dp.toPx()), CornerRadius(size.height / 2), style = Stroke(3.dp.toPx()))
            }.then(if (open != null) Modifier.clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null, onClickLabel = hint) { open() } else Modifier).padding(start = 18.dp, end = (28 + 6 * m).dp), verticalAlignment = Alignment.CenterVertically) {
            BoldIcon(BoldSign.SEARCH, c.accent, 27.dp)
            Box(Modifier.weight(1f).padding(start = 12.dp, end = 6.dp), contentAlignment = Alignment.CenterStart) {
                if (q.isEmpty()) Words(if (listening) L.t("Listening…") else hint, if (locked) 14.sp else 17.sp, c.text.copy(alpha = 0.85f))
                BasicTextField(q, set, Modifier.fillMaxWidth().focusRequester(field).onFocusChanged { focused = it.isFocused; onFocus(it.isFocused) }, enabled = !locked && open == null, singleLine = true,
                    textStyle = TextStyle(color = c.text, fontFamily = AppFont, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold), cursorBrush = SolidColor(c.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search), keyboardActions = KeyboardActions(onSearch = { onSearch() }))
            }
            if (busy) CircularProgressIndicator(Modifier.padding(end = 6.dp).size(22.dp), color = c.accent, strokeWidth = 3.dp)
            if (q.isNotEmpty()) MorphBox(c.sub.copy(alpha = 0.25f), 14.dp, Modifier.size(38.dp), { set("") }) { Icon(Icons.Rounded.Close, L.t("Clear"), tint = c.text, modifier = Modifier.size(22.dp).turning(it)) }
        }
        if (m > 0.02f) Box(Modifier.align(Alignment.CenterEnd).padding(end = 52.dp).graphicsLayer { translationX = 56.dp.toPx() * (1f - m); alpha = m }.gap()) {
            MorphBox(middle, 30.dp, Modifier.size((80 + 34 * w).dp, 60.dp), { listening = true; speak() }) { p ->
                Row(Modifier.padding(end = 16.dp).turning(p, 10f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    BoldIcon(BoldSign.MIC, inkOn(middle), 29.dp, L.t("Voice search"))
                    if (listening) Wave()
                }
            }
        }
        Box(Modifier.align(Alignment.CenterEnd).gap()) {
            // (the arrow turns over when it opens something instead of closing it)
            val over = animateFloatAsState(if (up) 180f else 0f, if (AppLook.anim) spring(0.65f, 380f) else snap(), label = "arrow")
            MorphBox(c.accent, 30.dp, Modifier.size(72.dp, 60.dp), onDown) { p -> BoldIcon(BoldSign.DOWN, accentInk(c), 31.dp, downLabel, Modifier.graphicsLayer { rotationZ = over.value; translationY = 5.dp.toPx() * p.value * (if (up) -1f else 1f) }) }
        }
    }
}

/** Small pills moving up and down while the phone listens. */
@Composable
private fun Wave() {
    val c = LocalVw.current
    val beat = rememberPulse(AppLook.anim, 420, 0.25f, 1f)
    for ((i, tint) in listOf(c.accent, PlaceTint, ContactTint, PlaceTint).withIndex())
        Box(Modifier.size(5.dp, 34.dp).graphicsLayer { scaleY = if (i % 2 == 0) beat.value else 1.25f - beat.value }.background(tint, CircleShape))
}

/**
 * Your places and your contacts (a tap on either opens its row, another folds it away), and the kinds of place to look for: along
 * the route, or near you on the [home] screen. [folded]: the row of places alone.
 */
@Composable
internal fun Quick(engine: NavEngine, home: Boolean, folded: Boolean, kinds: Boolean, edit: (PlaceDraft) -> Unit, take: (Place) -> Unit) {
    val picked = engine.prefs.s(PreferenceKeys.STOPS_TAB, "places")
    val tab = if (folded && picked.isEmpty()) "places" else picked
    val spots = savedSpots(engine, home)
    val people = savedContacts(engine)
    fun toggle(t: String) = engine.prefs.put(PreferenceKeys.STOPS_TAB, if (picked == t) "" else t)
    // the drive to each, looked up now and then while there's no route (the engine keeps count of when)
    if (home) LaunchedEffect(spots, people) {
        val pts = spots.filter { it.place != null && it.draft?.kind != "home" && it.draft?.kind != "work" }.take(6).mapNotNull { it.place?.pos } + people.take(4).map { it.place.pos }
        while (true) { engine.refreshSlotTimes(); engine.refreshPlaceTimes(pts); delay(if (engine.fix == null) 5_000 else 60_000) }
    }
    val fixed = androidx.compose.ui.unit.Density(LocalDensity.current.density, 1f)
    val grow = if (AppLook.anim) expandVertically(spring(0.85f, 450f)) + fadeIn(tween(180)) else EnterTransition.None
    val shrink = if (AppLook.anim) shrinkVertically(spring(0.9f, 500f)) + fadeOut(tween(110)) else ExitTransition.None
    androidx.compose.runtime.CompositionLocalProvider(LocalDensity provides fixed) {
        Column(Modifier.fillMaxWidth()) {
            AnimatedVisibility(!folded, enter = grow, exit = shrink) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Tab(BoldGlyphs.mark, L.t("Places"), L.t("{0} saved", spots.count { it.place != null }), picked == "places", Modifier.weight(1f)) { toggle("places") }
                    Tab(BoldGlyphs.people, L.t("Contacts"), L.t("{0} saved", people.size), picked == "contacts", Modifier.weight(1f)) { toggle("contacts") }
                    // the drives you've made: a page of their own
                    if (home) MorphBox(quiet(), 18.dp, Modifier.size(62.dp), { engine.drives.show(null) }) { p ->
                        val c = LocalVw.current
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy((-2).dp)) { Icon(BoldGlyphs.route, null, tint = c.accent, modifier = Modifier.size(26.dp).turning(p)); Words(L.t("Drives"), 11.5.sp, c.text) }
                    }
                }
            }
            AnimatedContent(tab, Modifier.fillMaxWidth(), transitionSpec = {
                if (AppLook.anim) (fadeIn(tween(200, 40)) + slideInVertically(spring(0.7f, 450f)) { -it / 3 }) togetherWith fadeOut(tween(110)) using SizeTransform(true) { _, _ -> spring(0.8f, 420f) }
                else EnterTransition.None togetherWith ExitTransition.None using SizeTransform(true) { _, _ -> snap() }
            }, label = "tab") { t ->
                if (t == "places" || t == "contacts") Box(Modifier.padding(top = if (folded) 0.dp else 9.dp)) {
                    val contacts = t == "contacts"
                    TileRow(if (contacts) people.size else spots.size, contacts, { edit(PlaceDraft(if (contacts) "contact" else "place")) }) { i, m, corner ->
                        if (contacts) people.getOrNull(i)?.let { k -> ContactTile(engine, k, m, corner, { take(k.stop()) }) { edit(PlaceDraft("contact", k.name, k.place, contact = k)) } }
                        else spots.getOrNull(i)?.let { s ->
                            SpotTile(engine, s, m, corner, { if (s.route != null) engine.startSavedRoute(s.route) else if (s.place != null) take(s.place) else s.draft?.let(edit) }, s.draft?.let { d -> { edit(d) } })
                        }
                    }
                } else Box(Modifier.fillMaxWidth())
            }
            AnimatedVisibility(kinds && !folded, enter = grow, exit = shrink) { Kinds(engine, home) }
        }
    }
}

/** The one colour of the buttons round your places. */
@Composable
private fun quiet(): Color { val c = LocalVw.current; return c.tile.compositeOver(c.surface.copy(alpha = 1f)) }

@Composable
private fun Tab(icon: ImageVector, name: String, sub: String, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalVw.current
    val fill by animateColorAsState(if (on) c.accent else quiet(), if (AppLook.anim) tween(220) else snap(), label = "fill")
    val corner by animateDpAsState(if (on) 31.dp else 18.dp, if (AppLook.anim) spring(0.6f, 400f) else snap(), label = "corner")
    val ink = if (on) accentInk(c) else c.text
    MorphBox(fill, corner.coerceAtLeast(0.dp), modifier.height(62.dp), onClick) { p ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (on) ink else c.accent, modifier = Modifier.size(28.dp).turning(p))
            Column(Modifier.padding(start = 10.dp), verticalArrangement = Arrangement.spacedBy((-3).dp)) {
                Words(name, 16.sp, ink)
                Words(sub, 12.sp, ink.copy(alpha = 0.72f), weight = FontWeight.Bold)
            }
        }
    }
}

private fun signFor(id: String): ImageVector? = when (id) {
    "fuel" -> BoldGlyphs.fuel; "charging" -> BoldGlyphs.charger; "food" -> BoldGlyphs.food; "coffee" -> BoldGlyphs.cafe; "parking" -> BoldGlyphs.parking
    "toilets" -> BoldGlyphs.toilets; "shops" -> BoldGlyphs.shop; "places" -> BoldGlyphs.star; "tracks" -> BoldGlyphs.route; else -> null
}

/**
 * The kinds of place looked for: fuel (or a charger), parking and toilets. On the [home] screen near you, and the ones picked in
 * Settings › Places & trips once any have been; on a route along it (by these words: the search services know them in any country).
 */
@Composable
private fun Kinds(engine: NavEngine, home: Boolean) {
    val c = LocalVw.current
    class Kind(val name: String, val icon: ImageVector, val act: () -> Unit)
    val shorts = allShortcuts(engine)
    val usual = listOf(if (engine.hideFuel) "charging" else "fuel", "parking", "toilets").mapNotNull { id -> shorts.firstOrNull { it.id == id } }
    val list = if (home) (if (engine.prefs.s(PreferenceKeys.SHORTCUTS, "").isBlank()) usual else chosenShortcuts(engine))
            .map { s -> Kind(L.t(s.name), (if (s.kind == "lorrypark") null else signFor(s.id)) ?: s.icon) { engine.loadNearby(s.kind, false) } }
        else listOf(if (engine.hideFuel) Triple("EV charging station", L.t("Charger"), BoldGlyphs.charger) else Triple("petrol station", L.t("Fuel"), BoldGlyphs.fuel),
            Triple("cafe", L.t("Coffee"), BoldGlyphs.cafe), Triple("restaurant", L.t("Food"), BoldGlyphs.food),
            if (engine.hideFuel) Triple("petrol station", L.t("Fuel"), BoldGlyphs.fuel) else Triple("EV charging station", L.t("Charger"), BoldGlyphs.charger), Triple("parking", L.t("Parking"), BoldGlyphs.parking), Triple("public toilet", L.t("Toilets"), BoldGlyphs.toilets))
            .map { (term, name, icon) -> Kind(name, icon) { engine.openStopSearch(term, title = name, category = true) } }
    if (list.isEmpty()) return
    val fill = quiet()
    // (along a route: two rows of three, each sign in a colour of its own)
    if (!home) { Column(Modifier.fillMaxWidth().padding(top = 9.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { list.chunked(3).forEachIndexed { r, row -> Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { row.forEachIndexed { i, k ->
        val tint = when (k.icon) { BoldGlyphs.fuel -> Color(0xFFFFB547); BoldGlyphs.cafe -> Color(0xFFFF9A6B); BoldGlyphs.food -> Color(0xFFFF7EB6); BoldGlyphs.charger -> Color(0xFF4FD18B); BoldGlyphs.parking -> Color(0xFF6AA5FF); else -> Color(0xFFB98CFF) }
        MorphBox(tint.copy(alpha = 0.17f).compositeOver(c.surface.copy(alpha = 1f)), if (i == 0) 24.dp else 9.dp, Modifier.weight(1f).height(64.dp), k.act, endCorner = if (i == row.size - 1) 24.dp else 9.dp) { p ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(1.dp)) { Icon(k.icon, null, tint = tint.read(), modifier = Modifier.size(25.dp).turning(p)); Words(k.name, 13.sp, c.text, Modifier.padding(horizontal = 6.dp)) }
        }
    } } } }; return }
    Row(Modifier.fillMaxWidth().padding(top = 9.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        // (four or five: the signs alone, as the names no longer fit beside them)
        list.forEachIndexed { i, k -> MorphBox(fill, if (i == 0) 26.dp else 9.dp, Modifier.weight(1f).height(52.dp), k.act, endCorner = if (i == list.size - 1) 26.dp else 9.dp) { p ->
            Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(k.icon, k.name, tint = c.accent, modifier = Modifier.size(27.dp).turning(p))
                if (list.size <= 3) Words(k.name, (if (k.name.length <= 8) 14f else 11.5f).sp, c.text, Modifier.padding(start = 7.dp).weight(1f, fill = false))
            }
        } }
    }
}

@Composable
private fun Found(shape: RoundedCornerShape, icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    val c = LocalVw.current
    Row(Modifier.fillMaxWidth().height(60.dp).pressClick(onClick).clip(shape).background(c.tile).padding(start = 10.dp, end = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Dot(c.accent.copy(alpha = 0.22f).compositeOver(c.surface)) { Icon(icon, null, tint = c.accent, modifier = Modifier.size(23.dp)) }
        Column(Modifier.padding(start = 12.dp).weight(1f), verticalArrangement = Arrangement.spacedBy((-3).dp)) {
            Words(title, 16.sp, c.text)
            if (sub.isNotBlank()) Words(sub, 13.sp, c.sub, weight = FontWeight.Bold)
        }
    }
}

/** A stop just swiped away: five seconds to bring it back. */
@Composable
private fun UndoBar(name: String, done: () -> Unit, undo: () -> Unit) {
    val c = LocalVw.current
    val left = remember { Animatable(1f) }
    val over by rememberUpdatedState(done)
    LaunchedEffect(Unit) {
        // (the time is kept apart from the line, which ends at once with the system's animations turned off)
        launch { left.animateTo(0f, tween(5000, easing = LinearEasing)) }
        delay(5000)
        over()
    }
    Row(Modifier.fillMaxWidth().height(58.dp).clip(CircleShape).background(c.accent.copy(alpha = 0.26f).compositeOver(c.surface.copy(alpha = 1f)))
        .drawBehind { val h = 5.dp.toPx(); drawRect(c.accent, Offset(0f, size.height - h), Size(size.width * left.value, h)) }.padding(start = 18.dp, end = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Delete, null, tint = c.accent, modifier = Modifier.size(24.dp))
        Words(L.t("{0} removed", name), 15.sp, c.text, Modifier.weight(1f).padding(horizontal = 10.dp))
        MorphBox(c.accent, 15.dp, Modifier.height(44.dp), undo) { p ->
            Row(Modifier.padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Rounded.Undo, null, tint = accentInk(c), modifier = Modifier.size(20.dp).turning(p, -20f))
                Words(L.t("Undo"), 14.sp, accentInk(c), Modifier.padding(start = 6.dp))
            }
        }
    }
}

@Composable
private fun UpdateRow(engine: NavEngine, fits: NavEngine.StopPlan?, undo: () -> Unit, update: () -> Unit) {
    val c = LocalVw.current
    val ink = accentInk(c)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MorphBox(c.tile, 19.dp, Modifier.size(56.dp), undo) { Icon(Icons.AutoMirrored.Rounded.Undo, L.t("Undo changes"), tint = c.text, modifier = Modifier.size(25.dp).turning(it, -20f)) }
        MorphBox(c.accent, 19.dp, Modifier.weight(1f).height(56.dp), update) { p ->
            Row(Modifier.padding(horizontal = 14.dp), Arrangement.Center, Alignment.CenterVertically) {
                Icon(Icons.Rounded.Check, null, tint = ink, modifier = Modifier.size(24.dp).turning(p))
                Words(L.t("Update route"), 17.sp, ink, Modifier.padding(start = 8.dp).weight(1f, fill = false))
                // how much longer (or shorter) than the trip as it is now, and when you'd be there
                val now = engine.eta?.secs
                if (fits != null && now != null) {
                    val min = Math.round((fits.secs - now) / 60.0).toInt()
                    Words((if (min < 0) "−" else "+") + L.t("{0} min", Math.abs(min)) + " · " + clockIn(fits.secs), 13.sp, ink.copy(alpha = 0.75f), Modifier.padding(start = 9.dp))
                }
            }
        }
    }
}

/** When a stop is reached: on the route as it is, or as worked out for a changed list. (On its own, as the times change all the while.) */
@Composable
private fun StopLine(engine: NavEngine, i: Int, p: Place, plan: NavEngine.StopPlan?, asDriven: Boolean) {
    val c = LocalVw.current
    val eta = if (asDriven) engine.stopEtas.getOrNull(i)?.takeIf { Geo.dist(it.place.pos, p.pos) < 5.0 } else null
    val r = plan?.reach?.getOrNull(i)
    val line = if (eta != null) eta.arrive + " · " + Geo.fmtDur(eta.secs) + " · " + Geo.fmtDist(eta.dist, engine.imperial)
        else if (r != null) clockIn(r.first) + " · " + Geo.fmtDur(r.first) + " · " + Geo.fmtDist(r.second, engine.imperial) else p.sub
    if (line.isNotBlank()) Words(line, 13.sp, c.sub, weight = FontWeight.Bold)
}

/** [list]: the stops in order, then ([hasGoal]) where you're going: whatever stands last is where the trip ends. Held by its handle, a stop is dragged to another place; swiped to the right, it's taken out. */
@Composable
private fun StopRows(engine: NavEngine, stops: List<Place>, hasGoal: Boolean, plan: NavEngine.StopPlan?, asDriven: Boolean, swap: Int,
                     change: (List<Place>) -> Unit, remove: (Int) -> Unit, swapFor: (Int) -> Unit, save: (Place, Boolean) -> Unit,
                     /** A tap does this instead of opening what can be done with a stop: its number, and the line under its name. */
                     tap: ((Int) -> Unit)? = null, rise: Boolean = false) {
    val c = LocalVw.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val step = with(LocalDensity.current) { 63.dp.toPx() }
    var held by remember { mutableIntStateOf(-1) }
    var moved by remember { mutableFloatStateOf(0f) }
    var settle by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    /** The stop whose actions are open. */
    var open by remember { mutableIntStateOf(-1) }
    val list by rememberUpdatedState(stops)
    val put by rememberUpdatedState(change)
    val drop by rememberUpdatedState(remove)
    val delayInk = if (c.surface.luminance() > 0.5f) Color(0xFFB26A00) else Color(0xFFFFB74D)
    val solid = c.surface.copy(alpha = 1f)
    val plain = c.tile.compositeOver(solid)
    val warn = Bad.copy(alpha = 0.32f).compositeOver(solid)
    val last = if (hasGoal) stops.size - 1 else -1
    val end by rememberUpdatedState(last)
    fun tick(kind: HapticFeedbackType) { try { haptic.performHapticFeedback(kind) } catch (_: Exception) { } }
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        // (the same place twice is told apart by which one it is)
        val seen = HashMap<Place, Int>()
        stops.forEachIndexed { i, p ->
            val nth = (seen[p] ?: 0).also { seen[p] = it + 1 }
            key(p, nth) {
                val at by rememberUpdatedState(i)
                val lift by animateFloatAsState(if (held == i) 1f else 0f, if (AppLook.anim) spring(0.6f, 500f) else snap(), label = "lift")
                // (where the row stands glides after its number, so rows make way for each other instead of jumping)
                val stand = animateFloatAsState(i * step, if (AppLook.anim) spring(0.75f, 420f) else snap(), label = "stand")
                val x = remember { Animatable(0f) }
                var width by remember { mutableIntStateOf(1) }
                val swiping by remember { derivedStateOf { x.value > 24f } }
                val far by remember { derivedStateOf { x.value > width * 0.3f } }
                LaunchedEffect(far) { if (far) tick(HapticFeedbackType.LongPress) }
                val shape = if (held == i || open == i || swiping || swap == i) RoundedCornerShape(26.dp) else corners(i == 0, i == stops.size - 1)
                Column(Modifier.zIndex(if (held == i) 1f else 0f).then(if (rise) Modifier.rise(i) else Modifier).graphicsLayer {
                        translationY = if (held == at) moved else stand.value - at * step
                        translationX = x.value
                        scaleX = 1f + 0.02f * lift; scaleY = 1f + 0.02f * lift
                        shadowElevation = 10.dp.toPx() * lift.coerceAtLeast(0f); this.shape = RoundedCornerShape(26.dp)
                    }.onSizeChanged { width = it.width.coerceAtLeast(1) }.fillMaxWidth().clip(shape).drawBehind {
                        val red = (x.value / (width * 0.3f)).coerceIn(0f, 1f)
                        drawRect(lerp(plain, warn, red))
                        val edge = if (red > 0f) Bad.copy(alpha = red) else if (swap == at) c.accent else null
                        if (edge != null) drawRoundRect(edge, Offset(1.5.dp.toPx(), 1.5.dp.toPx()), Size(size.width - 3.dp.toPx(), size.height - 3.dp.toPx()), CornerRadius(25.dp.toPx()), style = Stroke(3.dp.toPx()))
                    }) {
                    val outside by rememberUpdatedState(tap != null)
                    Row(Modifier.fillMaxWidth().height(60.dp).pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            // (only what this row can use is taken: to the left, or on the end of the trip, the swipe turns the card's page)
                            val go = awaitHorizontalTouchSlopOrCancellation(down.id) { ch, over -> if (!outside || (over > 0f && at != end)) ch.consume() } ?: return@awaitEachGesture
                            var to = 0f
                            val done = horizontalDrag(go.id) { ch ->
                                to += ch.positionChange().x
                                ch.consume()
                                // (the end of the trip can be moved or changed, not taken out)
                                if (at != end) { val v = to.coerceAtLeast(0f); scope.launch { x.snapTo(v) } }
                            }
                            scope.launch {
                                if (done && at != end && to > width * 0.3f) { x.animateTo(width * 1.15f, tween(if (AppLook.anim) 170 else 0)); open = -1; drop(at) }
                                else x.animateTo(0f, if (AppLook.anim) spring(0.55f, 420f) else snap())
                            }
                        }
                    }.clickable { if (tap != null) tap(i) else open = if (open == i) -1 else i }.padding(start = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        val dot by animateColorAsState(if (swiping) Bad else if (i == last) Good else c.accent, if (AppLook.anim) tween(140) else snap(), label = "dot")
                        Dot(dot) {
                            if (swiping) Icon(Icons.Rounded.Delete, L.t("Remove"), tint = Color.White, modifier = Modifier.size(24.dp).graphicsLayer {
                                val s = 0.7f + 0.45f * (x.value / (width * 0.3f)).coerceIn(0f, 1f); scaleX = s; scaleY = s
                            }) else if (i == last) Icon(BoldGlyphs.flag, null, tint = Color.White, modifier = Modifier.size(24.dp))
                            else Words("${i + 1}", 17.sp, accentInk(c))
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp, end = 6.dp), verticalArrangement = Arrangement.spacedBy((-3).dp)) {
                            Words(p.name, 16.sp, c.text)
                            if (i == last) GoalLine(engine, plan, asDriven) else StopLine(engine, i, p, plan, asDriven)
                        }
                        (if (i == last) null else plan?.adds?.getOrNull(i))?.let { Words(L.t("+{0} min", Math.round(it / 60.0)), 14.sp, delayInk) }
                        Box(Modifier.size(50.dp, 60.dp).pointerInput(Unit) {
                            fun letGo() {
                                settle = scope.launch {
                                    if (AppLook.anim) Animatable(moved).animateTo(0f, spring(0.7f, 500f)) { moved = value }
                                    held = -1; moved = 0f
                                }
                            }
                            detectVerticalDragGestures(onDragStart = {
                                settle?.cancel()
                                open = -1; held = at; moved = 0f
                                tick(HapticFeedbackType.LongPress)
                            }, onDragEnd = { letGo() }, onDragCancel = { letGo() }) { ch, dy ->
                                ch.consume()
                                moved += dy
                                val from = held
                                val to = if (moved > step / 2) from + 1 else if (moved < -step / 2) from - 1 else from
                                if (from >= 0 && to != from && to in list.indices) {
                                    put(list.toMutableList().also { l -> l.add(to, l.removeAt(from)) })
                                    moved -= (to - from) * step
                                    held = to
                                    tick(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }, contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.DragHandle, L.t("Earlier") + " / " + L.t("Later"), tint = c.sub, modifier = Modifier.size(26.dp))
                        }
                    }
                    AnimatedVisibility(open == i, enter = if (AppLook.anim) expandVertically(spring(0.75f, 450f)) + fadeIn(tween(160)) else EnterTransition.None,
                        exit = if (AppLook.anim) shrinkVertically(spring(0.9f, 500f)) + fadeOut(tween(100)) else ExitTransition.None) {
                        Row(Modifier.fillMaxWidth().padding(start = 9.dp, end = 9.dp, bottom = 9.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            val tone = c.sub.copy(alpha = 0.2f).compositeOver(plain)
                            Act(Icons.Rounded.EditLocationAlt, L.t("Change"), c.accent, c.accent.copy(alpha = 0.26f).compositeOver(plain), Modifier.weight(1f)) { open = -1; swapFor(i) }
                            Act(Icons.Rounded.BookmarkAdd, L.t("Place"), PlaceTint, tone, Modifier.weight(1f)) { open = -1; save(p, false) }
                            Act(Icons.Rounded.PersonAdd, L.t("Contact"), ContactTint, tone, Modifier.weight(1f)) { open = -1; save(p, true) }
                        }
                    }
                }
            }
        }
    }
}

/** When you get to the end of the trip. */
@Composable
private fun GoalLine(engine: NavEngine, plan: NavEngine.StopPlan?, asDriven: Boolean) {
    val there = if (asDriven) engine.eta?.arrive else plan?.let { clockIn(it.secs) }
    if (there != null) Words(L.t("Arrive {0}", there), 13.sp, LocalVw.current.sub, weight = FontWeight.Bold)
}

@Composable
private fun Act(icon: ImageVector, name: String, tint: Color, fill: Color, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalVw.current
    MorphBox(fill, 12.dp, modifier.height(44.dp), onClick) { p ->
        Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(20.dp).turning(p))
            Words(name, (if (name.length <= 10) 13f else 11f).sp, c.text, Modifier.padding(start = 6.dp).weight(1f, fill = false))
        }
    }
}
