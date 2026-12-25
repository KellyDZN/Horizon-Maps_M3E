package com.headunit.launcher.ui

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BeachAccess
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Park
import androidx.compose.material.icons.rounded.PedalBike
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.AppLook
import com.headunit.launcher.Geo
import com.headunit.launcher.L
import com.headunit.launcher.NavEngine
import com.headunit.launcher.Place
import com.headunit.launcher.PlaceContact
import com.headunit.launcher.PreferenceKeys
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * What the stops page (StopsSheet) is built from: buttons that change shape when pressed, bold signs, and your own places and the
 * people you visit with the form for adding and changing them.
 */

internal val PlaceTint = Color(0xFFB58CFF)
internal val ContactTint = Color(0xFFFF8FB8)

internal fun inkOn(fill: Color) = if (fill.luminance() > 0.35f) Color(0xFF0C1C38) else Color.White
internal fun accentInk(c: Vw) = if (c.m3e) c.onAccent else inkOn(c.accent)

/**
 * A button that changes shape: pressed, its corners go fully round and it gives a little, and springs back when let go. [content]
 * is told how far it's pressed (0 to 1, a little past either end as it springs), for turning its icon along ([turning]).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MorphBox(color: Color, corner: Dp, modifier: Modifier, onClick: () -> Unit, onLong: (() -> Unit)? = null, content: @Composable (State<Float>) -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val press = animateFloatAsState(if (pressed && AppLook.anim) 1f else 0f, spring(0.42f, 480f), label = "morph")
    val haptic = LocalHapticFeedback.current
    fun tick(k: HapticFeedbackType) { try { haptic.performHapticFeedback(k) } catch (_: Exception) { } }
    Box(modifier.graphicsLayer {
            val p = press.value
            scaleX = 1f - 0.06f * p; scaleY = 1f - 0.06f * p
            val from = corner.toPx().coerceAtMost(size.minDimension / 2)
            shape = RoundedCornerShape((from + (size.minDimension / 2 - from) * p).coerceIn(0f, size.minDimension / 2))
            clip = true
        }.background(color).combinedClickable(interactionSource = src, indication = null,
            onLongClick = onLong?.let { l -> { tick(HapticFeedbackType.LongPress); l() } }, onClick = { tick(HapticFeedbackType.TextHandleMove); onClick() }),
        contentAlignment = Alignment.Center) { content(press) }
}

/** An icon turning along as its button is pressed. */
internal fun Modifier.turning(press: State<Float>, degrees: Float = 16f) = graphicsLayer {
    rotationZ = degrees * press.value
    scaleX = 1f + 0.1f * press.value; scaleY = 1f + 0.1f * press.value
}

internal enum class BoldSign { SEARCH, MIC, DOWN }

/** Search, voice and "down", drawn with thicker lines than the icon set has. */
@Composable
internal fun BoldIcon(sign: BoldSign, color: Color, size: Dp, label: String? = null, modifier: Modifier = Modifier) {
    val path = remember { Path() }
    Canvas(modifier.size(size).then(if (label != null) Modifier.semantics { contentDescription = label } else Modifier)) {
        val u = this.size.width / 24f
        val line = Stroke((if (sign == BoldSign.MIC) 2.7f else 3.2f) * u, cap = StrokeCap.Round, join = StrokeJoin.Round)
        path.reset()
        when (sign) {
            BoldSign.SEARCH -> {
                drawCircle(color, 6.3f * u, Offset(10.2f * u, 10.2f * u), style = line)
                drawLine(color, Offset(15.2f * u, 15.2f * u), Offset(20.6f * u, 20.6f * u), line.width, StrokeCap.Round)
            }
            BoldSign.DOWN -> { path.moveTo(5f * u, 9f * u); path.lineTo(12f * u, 16f * u); path.lineTo(19f * u, 9f * u); drawPath(path, color, style = line) }
            BoldSign.MIC -> {
                drawRoundRect(color, Offset(8.6f * u, 2.4f * u), Size(6.8f * u, 11.6f * u), CornerRadius(3.4f * u))
                drawArc(color, 0f, 180f, false, Offset(5f * u, 4.2f * u), Size(14f * u, 14f * u), style = line)
                drawLine(color, Offset(12f * u, 18.4f * u), Offset(12f * u, 21.2f * u), line.width, StrokeCap.Round)
            }
        }
    }
}

// ---- your places ----

private class Sign(val key: String, val icon: ImageVector, val tint: Color)
private val signs = listOf(Sign("star", Icons.Rounded.Star, Color(0xFFFFC53D)), Sign("home", Icons.Rounded.Home, Color(0xFF6AA5FF)), Sign("work", Icons.Rounded.Work, Color(0xFFFFB74D)),
    Sign("bike", Icons.Rounded.PedalBike, PlaceTint), Sign("gym", Icons.Rounded.FitnessCenter, Color(0xFF34C759)), Sign("park", Icons.Rounded.Park, Color(0xFF34C759)),
    Sign("school", Icons.Rounded.School, Color(0xFF5BD0E0)), Sign("shop", Icons.Rounded.ShoppingCart, Color(0xFFFF8A5C)), Sign("food", Icons.Rounded.Restaurant, Color(0xFFFF8A5C)),
    Sign("cafe", Icons.Rounded.LocalCafe, PlaceTint), Sign("sport", Icons.Rounded.SportsSoccer, Color(0xFF5BD0E0)), Sign("beach", Icons.Rounded.BeachAccess, Color(0xFFFFC53D)),
    Sign("car", Icons.Rounded.DirectionsCar, Color(0xFF6AA5FF)), Sign("doctor", Icons.Rounded.LocalHospital, Color(0xFFFF6B6B)), Sign("heart", Icons.Rounded.Favorite, ContactTint))
private fun signOf(key: String) = signs.firstOrNull { it.key == key } ?: signs[0]

/** The colours a contact can have. */
private val faces = listOf(Color(0xFFFFB3CF), Color(0xFFA9D6FF), Color(0xFFC9F0B8), Color(0xFFFFE08A), Color(0xFFD6BCFF), Color(0xFFFFC2A1))
private fun face(n: Int) = faces[Math.floorMod(n, faces.size)]

/** What the form starts from. [kind]: "place", "contact", or "home" / "work". [was]: the name it's saved under now; [fav]: a favourite it replaces. */
internal class PlaceDraft(val kind: String, val name: String = "", val place: Place? = null, val was: String? = null, val icon: String = "star",
                          val fav: Place? = null, val contact: PlaceContact? = null)

/** One tile of your places: [place] as a stop (null: Home or Work, not set yet). */
internal class Spot(val label: String, val icon: String, val place: Place?, val draft: PlaceDraft)

private fun Place.under(label: String) = Place(label, listOf(name, sub).filter { it.isNotBlank() && it != label }.joinToString(", "), pos)
internal fun PlaceContact.stop() = place.under(name)

/** Home and Work, your own places (the starred ones first), then favourites. */
@Composable
internal fun savedSpots(engine: NavEngine): List<Spot> {
    val prefs = engine.prefs
    val home = prefs.s(PreferenceKeys.PLACE_HOME, ""); val work = prefs.s("place_work", "")
    val own = prefs.s(PreferenceKeys.PLACES_CUSTOM, ""); val favs = prefs.s(PreferenceKeys.PLACES_FAVOURITES, "")
    return remember(home, work, own, favs, L.t("Home")) {
        val out = ArrayList<Spot>()
        for ((slot, name) in listOf("home" to L.t("Home"), "work" to L.t("Work"))) {
            val p = engine.places.slot(slot)
            out += Spot(name, slot, p?.under(name), PlaceDraft(slot, name, p, icon = slot))
        }
        val mine = engine.places.customs().sortedBy { !it.pinned }
        for (m in mine) out += Spot(m.label, m.icon, m.place.under(m.label), PlaceDraft("place", m.label, m.place, m.label, m.icon.ifBlank { "star" }))
        for (f in engine.places.favourites()) if (mine.none { Geo.dist(it.place.pos, f.pos) < 60 }) out += Spot(f.name, "star", f, PlaceDraft("place", f.name.take(24), f, fav = f))
        out
    }
}

@Composable
internal fun savedContacts(engine: NavEngine): List<PlaceContact> {
    val raw = engine.prefs.s(PreferenceKeys.PLACES_CONTACTS, "")
    return remember(raw) { engine.places.contacts() }
}

@Composable
private fun Tile(name: String, content: @Composable () -> Unit) {
    Column(Modifier.width(60.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        content()
        Words(name, 12.sp, LocalVw.current.text)
    }
}

@Composable
internal fun SpotTile(s: Spot, onClick: () -> Unit, onLong: () -> Unit) {
    val c = LocalVw.current
    val sign = signOf(s.icon)
    val on = s.place != null
    Tile(s.label) {
        MorphBox(sign.tint.copy(alpha = if (on) 0.2f else 0.08f).compositeOver(c.tile.compositeOver(c.surface.copy(alpha = 1f))), 19.dp, Modifier.size(52.dp), onClick, onLong) { p ->
            Icon(sign.icon, s.label, tint = sign.tint.copy(alpha = if (on) 1f else 0.45f), modifier = Modifier.size(27.dp).turning(p))
        }
    }
}

@Composable
internal fun ContactTile(k: PlaceContact, onClick: () -> Unit, onLong: () -> Unit) {
    Tile(k.name) { MorphBox(face(k.color), 26.dp, Modifier.size(52.dp), onClick, onLong) { p -> Face(k.name, k.photo, 52.dp, Modifier.turning(p)) } }
}

@Composable
internal fun NewTile(round: Boolean, onClick: () -> Unit) {
    val c = LocalVw.current
    Tile(L.t("New")) {
        val r = if (round) 26.dp else 19.dp
        MorphBox(Color.Transparent, r, Modifier.size(52.dp), onClick) { p ->
            Box(Modifier.fillMaxSize().border(2.5.dp, c.sub.copy(alpha = 0.6f), RoundedCornerShape(r)), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, L.t("New"), tint = c.accent, modifier = Modifier.size(28.dp).turning(p, 90f)) }
        }
    }
}

/** A contact's picture, or the first letter of the name. */
@Composable
private fun Face(name: String, photo: String, size: Dp, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val img by produceState<ImageBitmap?>(null, photo) {
        value = if (photo.isBlank()) null else withContext(Dispatchers.IO) { try { BitmapFactory.decodeFile(File(photoDir(ctx), photo).path)?.asImageBitmap() } catch (e: Throwable) { null } }
    }
    val i = img
    if (i != null) Image(i, name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    else Words(name.trim().take(1).uppercase().ifBlank { "?" }, (size.value * 0.42f).sp, Color(0xFF1A1530), modifier)
}

private fun photoDir(ctx: android.content.Context) = File(ctx.filesDir, "contacts")

/** The picked picture, made small and square, as a file of its own; its name, or null when it can't be read. */
private fun keepPhoto(ctx: android.content.Context, uri: android.net.Uri): String? = try {
    val cr = ctx.contentResolver
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
    if (o.outWidth <= 0 || o.outHeight <= 0) null else {
        var sample = 1
        while (minOf(o.outWidth, o.outHeight) / (sample * 2) >= 224) sample *= 2
        val raw = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
        if (raw == null) null else {
            // (a phone's camera says which way up the picture goes in the file, instead of turning it)
            val turn = try {
                cr.openInputStream(uri)?.use {
                    when (android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) { 3 -> 180f; 6 -> 90f; 8 -> 270f; else -> 0f }
                } ?: 0f
            } catch (e: Exception) { 0f }
            val side = minOf(raw.width, raw.height)
            val k = 224f / side
            val m = android.graphics.Matrix().apply { postScale(k, k); postRotate(turn) }
            val small = Bitmap.createBitmap(raw, (raw.width - side) / 2, (raw.height - side) / 2, side, side, m, true)
            val name = "${System.currentTimeMillis()}.jpg"
            val dir = photoDir(ctx).apply { mkdirs() }
            File(dir, name).outputStream().use { small.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            name
        }
    }
} catch (e: Throwable) { null }

private fun dropPhoto(ctx: android.content.Context, name: String) { if (name.isNotBlank()) try { File(photoDir(ctx), name).delete() } catch (_: Exception) { } }

/** Adding or changing one of your places or contacts: its picture, name and address (searched for, where you are, or held on the map). */
@Composable
internal fun PlaceEditor(engine: NavEngine, d: PlaceDraft, close: () -> Unit) {
    val c = LocalVw.current
    val ctx = LocalContext.current
    val focus = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val person = d.kind == "contact"
    val slot = d.kind == "home" || d.kind == "work"
    val exists = d.was != null || d.fav != null || d.contact != null || (slot && d.place != null)
    var name by remember { mutableStateOf(d.name) }
    var at by remember { mutableStateOf(d.place) }
    var icon by remember { mutableStateOf(d.icon) }
    var color by remember { mutableIntStateOf(d.contact?.color ?: engine.places.contacts().size) }
    var photo by remember { mutableStateOf(d.contact?.photo.orEmpty()) }
    var q by remember { mutableStateOf("") }
    var found by remember { mutableStateOf<List<Place>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    LaunchedEffect(q) {
        if (q.trim().length < 3) { found = emptyList(); busy = false; return@LaunchedEffect }
        delay(500)
        busy = true
        found = try { engine.findPlaces(q) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { emptyList() }
        busy = false
    }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val uri = res.data?.data ?: return@rememberLauncherForActivityResult
        scope.launch {
            val new = withContext(Dispatchers.IO) { keepPhoto(ctx, uri) }
            if (new != null) { if (photo != d.contact?.photo) dropPhoto(ctx, photo); photo = new }
        }
    }
    /** Leaves the form; a picture picked but not saved goes again. */
    fun leave() { if (photo != d.contact?.photo.orEmpty()) dropPhoto(ctx, photo); close() }
    fun use(p: Place) { at = p; q = ""; found = emptyList(); focus.clearFocus() }

    // a spot on the map: the form makes way until one is held (or a shop there tapped)
    DisposableEffect(picking) {
        if (picking) engine.pickSpot = { p ->
            engine.pickSpot = null
            scope.launch {
                val spot = L.t("Dropped pin")
                val there = try { engine.placeAt(p.pos, spot) } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { Place(spot, "", p.pos) }
                use(if (p.name.isNotBlank()) Place(p.name, listOf(there.name, there.sub).filter { it.isNotBlank() && it != spot }.joinToString(", "), p.pos) else there)
                picking = false
            }
        }
        onDispose { engine.pickSpot = null }
    }
    BackHandler { if (picking) picking = false else leave() }

    if (picking) {
        Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
            Dot(c.accent) { Icon(Icons.Rounded.Place, null, tint = accentInk(c), modifier = Modifier.size(24.dp)) }
            Words(L.t("Hold the spot on the map"), 17.sp, c.text, Modifier.weight(1f).padding(horizontal = 12.dp))
            MorphBox(c.tile, 18.dp, Modifier.size(52.dp), { picking = false }) { Icon(Icons.Rounded.Close, L.t("Cancel"), tint = c.text, modifier = Modifier.size(26.dp).turning(it)) }
        }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            // the picture
            if (person) Box {
                val pick = {
                    try { pickPhoto.launch(Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)) } catch (e: Exception) { }
                }
                MorphBox(face(color), 36.dp, Modifier.size(72.dp), pick) { Face(name, photo, 72.dp) }
                Box(Modifier.align(Alignment.BottomEnd).size(27.dp).background(c.accent, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.PhotoCamera, L.t("Picture"), tint = accentInk(c), modifier = Modifier.size(16.dp)) }
            } else {
                val s = signOf(icon)
                Box(Modifier.size(72.dp).background(s.tint.copy(alpha = 0.2f).compositeOver(c.surface), RoundedCornerShape(26.dp)), contentAlignment = Alignment.Center) { Icon(s.icon, null, tint = s.tint, modifier = Modifier.size(36.dp)) }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Words(if (slot || exists) d.name else if (person) L.t("New contact") else L.t("New place"), 20.sp, c.text)
                if (person) Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    faces.forEachIndexed { i, f ->
                        val on = Math.floorMod(color, faces.size) == i
                        MorphBox(f, if (on) 9.dp else 15.dp, Modifier.size(30.dp), { color = i }) { if (on) Icon(Icons.Rounded.Check, null, tint = Color(0xFF1A1530), modifier = Modifier.size(20.dp)) }
                    }
                } else if (!slot) LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(signs, key = { it.key }) { s ->
                        val on = s.key == icon
                        MorphBox(s.tint.copy(alpha = if (on) 1f else 0.2f).compositeOver(c.surface), if (on) 18.dp else 12.dp, Modifier.size(36.dp), { icon = s.key }) { p -> Icon(s.icon, null, tint = if (on) Color(0xFF1A1530) else s.tint, modifier = Modifier.size(20.dp).turning(p)) }
                    }
                }
            }
            MorphBox(c.tile, 17.dp, Modifier.size(48.dp), { leave() }) { Icon(Icons.Rounded.Close, L.t("Cancel"), tint = c.text, modifier = Modifier.size(25.dp).turning(it)) }
        }
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!slot) Field(name, { name = it.take(24) }, L.t("Name"), if (person) Icons.Rounded.Person else Icons.Rounded.Edit, ImeAction.Next)
            // (the address chosen shows in the box until another is typed)
            Field(q, { q = it }, at?.let { listOf(it.name, it.sub).filter { t -> t.isNotBlank() }.joinToString(", ") } ?: L.t("Search for the address or postcode"), Icons.Rounded.Place, ImeAction.Search, strong = at != null, busy = busy)
            for (p in found.take(5)) Row(Modifier.fillMaxWidth().height(54.dp).pressClick { use(p) }.clip(RoundedCornerShape(16.dp)).background(c.tile).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(verticalArrangement = Arrangement.spacedBy((-3).dp)) {
                    Words(p.name, 15.sp, c.text)
                    if (p.sub.isNotBlank()) Words(p.sub, 13.sp, c.sub, weight = FontWeight.Bold)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Choice(Icons.Rounded.MyLocation, L.t("Here"), Modifier.weight(1f)) {
                scope.launch {
                    val p = try { engine.placeHereNow() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { null }
                    if (p != null) use(p) else engine.toast(L.t("Waiting for your location"), 2500)
                }
            }
            Choice(Icons.Rounded.Map, L.t("On the map"), Modifier.weight(1.3f)) { focus.clearFocus(); picking = true }
            if (exists) MorphBox(Bad.copy(alpha = 0.2f).compositeOver(c.surface), 17.dp, Modifier.size(50.dp), {
                if (person) d.contact?.let { engine.places.removeContact(it.id); dropPhoto(ctx, it.photo) }
                else if (slot) engine.places.clearSlot(d.kind)
                else if (d.fav != null) { if (engine.places.isFavourite(d.fav)) engine.places.toggleFavourite(d.fav) }
                else d.was?.let { engine.places.removeCustom(it) }
                leave()
            }) { Icon(Icons.Rounded.Delete, L.t("Delete"), tint = Bad, modifier = Modifier.size(24.dp).turning(it)) }
        }
        val to = at
        val ready = to != null && (slot || !person || name.isNotBlank())
        MorphBox(if (ready) c.accent else c.tile, 19.dp, Modifier.fillMaxWidth().height(54.dp), {
            if (to != null && ready) {
                val label = name.trim().ifBlank { to.name }.take(24)
                if (person) {
                    engine.places.saveContact(PlaceContact(d.contact?.id ?: System.currentTimeMillis(), label, to, Math.floorMod(color, faces.size), photo))
                    if (photo != d.contact?.photo) dropPhoto(ctx, d.contact?.photo.orEmpty())
                } else if (slot) engine.places.setSlot(d.kind, to)
                else {
                    if (d.fav != null && engine.places.isFavourite(d.fav)) engine.places.toggleFavourite(d.fav)
                    engine.places.saveCustom(d.was, label, to, icon)
                }
                // (opens the list it went into)
                engine.prefs.put(PreferenceKeys.STOPS_TAB, if (person) "contacts" else "places")
                close()
            }
        }) { p ->
            val ink = if (ready) accentInk(c) else c.sub
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Check, null, tint = ink, modifier = Modifier.size(24.dp).turning(p))
                Words(L.t("Save"), 17.sp, ink, Modifier.padding(start = 8.dp))
            }
        }
    }
}

@Composable
private fun Choice(icon: ImageVector, name: String, modifier: Modifier, onClick: () -> Unit) {
    val c = LocalVw.current
    MorphBox(c.tile, 17.dp, modifier.height(50.dp), onClick) { p ->
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = c.accent, modifier = Modifier.size(21.dp).turning(p))
            Words(name, 14.sp, c.text, Modifier.padding(start = 7.dp).weight(1f, fill = false))
        }
    }
}

@Composable
private fun Field(text: String, set: (String) -> Unit, hint: String, icon: ImageVector, ime: ImeAction, strong: Boolean = false, busy: Boolean = false) {
    val c = LocalVw.current
    val focus = LocalFocusManager.current
    Row(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(19.dp)).background(c.tile).padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = c.accent, modifier = Modifier.size(23.dp))
        Box(Modifier.weight(1f).padding(start = 11.dp), contentAlignment = Alignment.CenterStart) {
            if (text.isEmpty()) Words(hint, 16.sp, if (strong) c.text else c.sub, weight = FontWeight.Bold)
            BasicTextField(text, set, Modifier.fillMaxWidth(), singleLine = true, cursorBrush = SolidColor(c.accent),
                textStyle = TextStyle(color = c.text, fontFamily = AppFont, fontSize = 16.sp, fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(imeAction = ime), keyboardActions = KeyboardActions(onSearch = { focus.clearFocus() }))
        }
        if (busy) CircularProgressIndicator(Modifier.size(22.dp), color = c.accent, strokeWidth = 3.dp)
    }
}
