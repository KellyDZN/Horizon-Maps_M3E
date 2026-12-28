package com.headunit.launcher.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.headunit.launcher.ArrowArt
import com.headunit.launcher.L
import com.headunit.launcher.MapFonts
import com.headunit.launcher.NavEngine
import com.headunit.launcher.PreferenceKeys
import com.headunit.launcher.Prefs
import com.headunit.launcher.R
import com.headunit.launcher.RoadSigns
import com.headunit.launcher.SignArt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * Settings > Map: the map's lettering with fonts of your own, how light the roads are, the towns' names, and the pill with the road
 * you're on. Each choice is shown as it looks on the map.
 */

/** A few streets on the ground of the map, the route through them. */
private fun DrawScope.streets(land: Color, road: Color, route: Color?) {
    val w = size.width; val h = size.height; val u = 1.dp.toPx()
    fun line(color: Color, wide: Float, vararg p: Pair<Float, Float>) = drawPath(Path().apply { moveTo(p[0].first * w, p[0].second * h); for (q in p.drop(1)) lineTo(q.first * w, q.second * h) }, color, style = Stroke(wide * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawRect(land)
    line(road, 7f, -0.05f to 0.24f, 0.5f to 0.2f, 1.05f to 0.32f); line(road, 7f, 0.2f to -0.05f, 0.26f to 0.55f, 0.12f to 1.05f); line(road, 7f, -0.05f to 0.66f, 0.5f to 0.56f, 1.05f to 0.62f); line(road, 6f, 0.8f to 0.28f, 0.86f to 1.05f)
    if (route != null) line(route, 11f, 0.5f to 1.1f, 0.5f to 0.56f, 0.74f to 0.5f, 0.84f to -0.05f)
}

private fun colour(hex: String, or: Color) = try { Color(android.graphics.Color.parseColor(hex)) } catch (e: Exception) { or }

/** The map's names and roads, and the pill under your arrow. */
/** [part]: 0 the roads' brightness, 1 the letters and signs, 2 the pins. */
@Composable
internal fun MapLooks(prefs: Prefs, engine: NavEngine, part: Int) {
    CompositionLocalProvider(LocalFork provides true) {
        if (part == 1) MapFontGroup(prefs, engine)
        SGroup(null) {
            val c = LocalMapVw.current ?: LocalVw.current
            val land = colour(engine.map.landInk(), Color(0xFF07080A))
            val themed = prefs.s(PreferenceKeys.SIGN_COLS, "road")
            val shape = prefs.s(PreferenceKeys.ROAD_PILL, "split")
            // (the map's night light takes about half of every colour: shown here as it comes out)
            val night = remember(prefs.s(PreferenceKeys.CUSTOM_NIGHT, "")) { com.headunit.launcher.CustomLook.parse(prefs.s(PreferenceKeys.CUSTOM_NIGHT, "")).colours["roads"] ?: "#232631" }
            if (part == 0) SDesigns(L.t("Roads on dark maps"), null, listOf("0" to L.t("Original"), "1" to L.t("A little lighter"), "2" to L.t("Lighter"), "3" to L.t("Strong")), prefs.s(PreferenceKeys.ROAD_LIGHT, "2"),
                SampleSize(116, 116, 132, 132), { prefs.put(PreferenceKeys.ROAD_LIGHT, it) }) { v ->
                val road = lerp(Color.Black, colour(night, Color(0xFF232631)), 0.52f).let { r -> val k = when (v) { "0" -> 1f; "1" -> 1.58f; "3" -> 2.85f; else -> 2.15f }; Color((r.red * k).coerceAtMost(1f), (r.green * k).coerceAtMost(1f), (r.blue * k).coerceAtMost(1f)) }
                val edge = prefs.s(PreferenceKeys.ARROW_EDGE, "15").toFloatOrNull() ?: 15f; val form = prefs.s(PreferenceKeys.ARROW_SHAPE, "a")
                val pic = remember(form, edge) { ArrowArt.picture(form, edge, "#040406", 240).asImageBitmap() }
                Canvas(Modifier.fillMaxSize()) { streets(Color(0xFF040406), road, c.accent) }
                Image(pic, null, Modifier.align(Alignment.Center).padding(top = 22.dp).size(70.dp))
            }
            if (part == 1) SDesigns(L.t("Place names"), null, listOf("stock" to L.t("Original"), "pill" to L.t("Pill"), "dot" to L.t("With dot")), prefs.s(PreferenceKeys.TOWN_LOOK, "pill"),
                SampleSize(150, 104, 170, 118), { prefs.put(PreferenceKeys.TOWN_LOOK, it) }) { v -> TownSample(v, land, c.accent) }
            if (part == 2) SDesigns(L.t("Pins on the map"), L.t("Home, work, saved places, stops and your destination"), listOf("shape" to L.t("Shapes"), "capsule" to L.t("On the name")), prefs.s(PreferenceKeys.MAP_PINS, "shape"),
                SampleSize(212, 124, 240, 140), { prefs.put(PreferenceKeys.MAP_PINS, it) }) { v ->
                val ctx = androidx.compose.ui.platform.LocalContext.current
                val face = remember { (try { androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.gsflex_rounded_bold) } catch (e: Throwable) { null }) ?: android.graphics.Typeface.DEFAULT_BOLD }
                val home = L.t("Home"); val goal = L.t("Destination"); val k = androidx.compose.ui.platform.LocalDensity.current.density
                val (one, two) = remember(v, home, c.accent, land) { com.headunit.launcher.PinArt.let { p -> p.draw(v, p.HOME, home, 0, c.accent.toArgb(), land.toArgb(), face, k).asImageBitmap() to p.draw(v, p.GOAL, goal, 0, c.accent.toArgb(), land.toArgb(), face, k).asImageBitmap() } }
                Canvas(Modifier.matchParentSize()) { streets(land, lerp(land, Color.White, 0.14f), null) }
                Row(verticalAlignment = Alignment.CenterVertically) { Image(one, null); Image(two, null) }
            }
            if (part == 1) SDesigns(L.t("Road you're on"), null, listOf("plain" to L.t("In one piece"), "split" to L.t("Two halves")), shape, SampleSize(212, 92, 240, 104), { prefs.put(PreferenceKeys.ROAD_PILL, it) }) { v ->
                Box(Modifier.matchParentSize().background(land)); RoadPill("Hauptstraße", "L 353", v == "split", themed == "theme", c.accent, land) }
            if (part == 1) SDesigns(L.t("Road number colours"), null, listOf("road" to L.t("As on the road"), "theme" to L.t("Like the app")), themed, SampleSize(212, 92, 240, 104), { prefs.put(PreferenceKeys.SIGN_COLS, it) }) { v ->
                Box(Modifier.matchParentSize().background(land))
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) { for (r in listOf("A 81", "B 28", "L 353")) SignCapsule(r, SignArt.cols(RoadSigns.kind(r), v == "theme", c.accent.toArgb()), 18.sp) }
            }
        }
    }
}

@Composable
private fun BoxScope.TownSample(kind: String, land: Color, accent: Color) {
    val dark = land.luminance() < 0.3f
    val road = if (dark) lerp(land, Color.White, 0.15f) else lerp(land, Color.Black, 0.12f)
    Canvas(Modifier.matchParentSize()) { streets(land, road, null) }
    if (kind == "stock") { Text("Nagold", color = if (dark) Color(0xFFB4BCD1) else Color(0xFF454C60), fontSize = 17.sp); return }
    Box(Modifier.background(land, CircleShape).padding(4.dp)) {
        Row(Modifier.clip(CircleShape).background(if (dark) lerp(land, accent, 0.11f) else Color.White).then(if (kind == "pill") Modifier.border(1.5.dp, if (dark) lerp(land, accent, 0.30f) else Color(0xFFCFD5E2), CircleShape) else Modifier)
            .padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            if (kind == "dot") Box(Modifier.size(8.dp).background(accent, CircleShape))
            Text("Nagold", color = if (dark) Color(0xFFF1F3FA) else Color(0xFF1C2130), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** The pill as the map draws it. */
@Composable
private fun RoadPill(name: String, ref: String, split: Boolean, themed: Boolean, accent: Color, land: Color) {
    val ctx = LocalContext.current
    val pic = remember(name, ref, split, themed, accent, land) {
        val tf = try { androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.gsflex_rounded_bold) } catch (e: Throwable) { null } ?: android.graphics.Typeface.DEFAULT_BOLD
        SignArt.road(name, "", ref, RoadSigns.kind(ref), split, themed, accent.toArgb(), land.toArgb(), tf).asImageBitmap()
    }
    Image(pic, null, Modifier.height(50.dp))
}

/** The map's lettering: this app's own, fonts you add, and Mapbox's. */
@Composable
private fun MapFontGroup(prefs: Prefs, engine: NavEngine) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var tick by remember { mutableStateOf(0) }
    val own = remember(tick) { MapFonts.own(ctx) }
    val picked = prefs.s(PreferenceKeys.MAP_FONT, "")
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val f = withContext(Dispatchers.IO) { MapFonts.add(ctx, uri) }
            if (f == null) engine.toast(L.t("That file isn't a font this phone can read"), 3500) else { tick++; prefs.put(PreferenceKeys.MAP_FONT, f.id) }
        }
    }
    SGroup(L.t("Font"), footer = L.t("A .ttf or .otf file. It stays on your phone and goes into the backup")) {
        FontRow(MapFonts.BUNDLED, L.t("Comes with the app"), picked == MapFonts.BUNDLED, AppFont) { prefs.put(PreferenceKeys.MAP_FONT, MapFonts.BUNDLED) }
        for (f in own) {
            val face = remember(f.file.path) { try { FontFamily(android.graphics.Typeface.createFromFile(f.file)) } catch (e: Throwable) { AppFont } }
            FontRow(f.name, L.t("Your own font"), picked == f.id, face, onDelete = {
                if (picked == f.id) prefs.put(PreferenceKeys.MAP_FONT, MapFonts.BUNDLED)
                f.file.delete(); tick++
            }) { prefs.put(PreferenceKeys.MAP_FONT, f.id) }
        }
        for (n in listOf("Montserrat")) FontRow(n, L.t("From Mapbox"), picked == n, null) { prefs.put(PreferenceKeys.MAP_FONT, n) }
        Segment {
            val c = LocalVw.current
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp).height(54.dp).clip(CircleShape).background(c.accent).clickable { try { pick.launch(arrayOf("*/*")) } catch (e: Exception) { } }, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                Icon(Icons.Rounded.UploadFile, null, tint = accentInk(c), modifier = Modifier.padding(end = 9.dp).size(23.dp))
                Text(L.t("Add a font"), color = accentInk(c), fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun FontRow(name: String, sub: String, on: Boolean, face: FontFamily?, onDelete: (() -> Unit)? = null, pick: () -> Unit) {
    val c = LocalVw.current
    Segment {
        Row(Modifier.fillMaxWidth().heightIn(min = 58.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = pick), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                Text(name, color = if (on) c.accent else c.text, fontSize = 18.sp, fontWeight = FontWeight.Medium, fontFamily = face ?: AppFont, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(sub, color = c.sub, fontSize = 12.5.sp, maxLines = 1)
            }
            if (onDelete != null) Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClickLabel = L.t("Delete"), onClick = onDelete), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Delete, L.t("Delete"), tint = Color(0xFFFF8D8D), modifier = Modifier.size(21.dp)) }
            if (on) Box(Modifier.padding(start = 6.dp).size(28.dp).background(c.accent, CircleShape), contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Check, null, tint = accentInk(c), modifier = Modifier.size(18.dp)) }
        }
    }
}

/** A bit of map with only the town's name, or with the shops and stops as well. */
@Composable
internal fun androidx.compose.foundation.layout.BoxScope.DetailSample(prefs: Prefs, labels: Boolean) {
    val c = LocalVw.current; val ink = remember(prefs.s(PreferenceKeys.CUSTOM_NIGHT, "")) { MapInk((com.headunit.launcher.ThemePresets.currentMap(prefs) ?: com.headunit.launcher.ThemePresets.current(prefs)).map) }
    Canvas(Modifier.fillMaxSize()) { streets(ink.land, lerp(ink.roads, Color.White, 0.1f), c.accent) }
    if (labels) { Words("Café", 10.sp, Color.White.copy(alpha = 0.75f), Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 12.dp)); Words("Markt", 10.sp, Color.White.copy(alpha = 0.75f), Modifier.align(Alignment.CenterEnd).padding(end = 12.dp)); Words("Bahnhof", 10.sp, Color.White.copy(alpha = 0.75f), Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 10.dp)) }
    Words("Nagold", 13.sp, Color.White, Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 12.dp))
}
