package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/** Colours from hue (0 to 360), saturation and lightness (0 to 1), as 0xFFRRGGBB. */
internal object Hsl {
    fun of(h: Double, s: Double, l: Double): Int {
        val hue = ((h % 360) + 360) % 360; val sat = s.coerceIn(0.0, 1.0); val li = l.coerceIn(0.0, 1.0)
        val c = (1 - abs(2 * li - 1)) * sat
        val x = c * (1 - abs((hue / 60) % 2 - 1))
        val m = li - c / 2
        val (r, g, b) = when ((hue / 60).toInt()) { 0 -> Triple(c, x, 0.0); 1 -> Triple(x, c, 0.0); 2 -> Triple(0.0, c, x); 3 -> Triple(0.0, x, c); 4 -> Triple(x, 0.0, c); else -> Triple(c, 0.0, x) }
        fun ch(v: Double) = Math.round((v + m) * 255).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
    }
    fun luminance(c: Int): Double {
        fun f(v: Int): Double { val x = v / 255.0; return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4) }
        return 0.2126 * f(c shr 16 and 255) + 0.7152 * f(c shr 8 and 255) + 0.0722 * f(c and 255)
    }
    fun hex(c: Int): String = String.format("#%06X", c and 0xFFFFFF)
}

/**
 * One colour for the whole app and the map (ui/PresetCreator.kt): a [hue] in degrees, how strong ([sat]) and how light ([light]) it is,
 * both 0 to 100, and whether it's the nearly black kind ([dark]). Everything else is worked out from these; the ones that come with the
 * app have a few colours of their own on top ([accentOwn], [mapOwn]).
 */
data class ThemePreset(val id: String, val name: String, val hue: Int, val sat: Int, val light: Int, val dark: Boolean,
                       val accentOwn: Int? = null, val mapOwn: Map<String, String>? = null,
                       /** The map colours it had before they became neutral, to find maps still saved with them. */
                       val mapBefore: List<Map<String, String>>? = null) {
    val own: Boolean get() = id.startsWith("own:")
    /** The one with a run of colours in place of a single one (ui/LavaLook.kt). */
    val lava: Boolean get() = id == "lava" || id == "dark_lava"
    /** The app as it always was: none of its colours are touched. */
    val plain: Boolean get() = id == "blue"
    private val k = sat / 70.0
    private val v = (light - 50) / 50.0
    private fun c(h: Double, s: Double, l: Double) = Hsl.of(h, s * k, l)
    private val h = hue.toDouble()

    // (cards, tiles and edges are nearly grey: the colour belongs to the route, the arrows and the buttons)
    val surface: Int = if (dark) c(h, 0.05, 0.050 + 0.016 * v) else c(h, 0.07, 0.092 + 0.022 * v)
    // (deep blue is darker to the eye than any other hue at the same lightness: raised until it can be read on the cards)
    val accent: Int = accentOwn ?: (0..30).map { Hsl.of(h, 0.88 * minOf(1.1, k), minOf(0.95, 0.76 + 0.09 * v - (if (dark) 0.05 else 0.0) + it / 100.0)) }
        .let { l -> l.firstOrNull { (Hsl.luminance(it) + 0.05) / (Hsl.luminance(surface) + 0.05) >= 5.5 } ?: l.last() }
    /** Writing on the accent colour. */
    val ink: Int = c(h, 0.6, 0.085)
    val back: Int = if (dark) c(h, 0.05, 0.028 + 0.010 * v) else c(h, 0.07, 0.056 + 0.012 * v)
    val panel: Int = if (dark) surface else c(h, 0.07, 0.080 + 0.018 * v)
    val raised: Int = if (dark) c(h, 0.05, 0.080 + 0.015 * v) else c(h, 0.07, 0.128 + 0.022 * v)
    val tile: Int = if (dark) c(h, 0.05, 0.105 + 0.018 * v) else c(h, 0.07, 0.148 + 0.024 * v)
    val sub: Int = if (dark) c(h, 0.05, 0.64) else c(h, 0.07, 0.68)
    /** The fine line round the cards of the dark ones, which would melt into a dark map without it. */
    val edge: Int = c(h, 0.05, 0.155)
    /** The coloured turn card (its writing is white), and the road name under the arrow. */
    val turnTop: Int = c(h, 0.45, if (dark) 0.20 else 0.30)
    val turnDeep: Int = c(h, 0.45, if (dark) 0.13 else 0.21)
    val roadTop: Int = if (dark) c(h, 0.45, 0.27) else c(h, 0.50, 0.42)
    val roadDeep: Int = if (dark) c(h, 0.45, 0.20) else c(h, 0.50, 0.33)
    // by day
    // (as light as white writing on it allows: green and yellow have to be darker for that than blue)
    val dayAccent: Int = (46 downTo 20).map { Hsl.of(h, 0.70 * minOf(1.1, k), it / 100.0) }.let { l -> l.firstOrNull { 1.05 / (Hsl.luminance(it) + 0.05) >= 4.3 } ?: l.last() }
    val dayBack: Int = c(h, 0.32, 0.95)
    val dayTile: Int = c(h, 0.36, 0.95)
    val daySub: Int = c(h, 0.13, 0.42)

    /** The map's night colours: the parts of [CustomLook], and the route line. */
    val map: CustomLook.Spec get() {
        val m = mapOwn ?: made()
        // (the route in the app's own colour, the same one its buttons have)
        return CustomLook.Spec(m - "route", Hsl.hex(accent))
    }
    /** The light map by day of version 19, to find maps still saved with it. */
    internal val lightDay: CustomLook.Spec get() = CustomLook.Spec(mapOf("land" to c(h, 0.30, 0.945), "green" to c(h, 0.26, 0.885), "buildings" to c(h, 0.22, 0.905), "water" to c(h, 0.48, 0.800),
        "roads" to 0xFFFFFFFF.toInt(), "main" to c(h, 0.34, 0.760)).mapValues { Hsl.hex(it.value) }, Hsl.hex(dayAccent))
    /** The route's colour in the map colours before that, to find maps still saved with it. */
    internal val oldRoute: String? get() = (mapOwn ?: made())["route"]

    /** Every set of map colours it had before. */
    internal val befores: List<Map<String, String>> get() = mapBefore ?: listOf(made(true))

    private fun made(before: Boolean = false): Map<String, String> {
        // (a route in the colours of slow and standing traffic would look like a queue: lighter then)
        val near = listOf(0, 40).any { val d = ((hue - it) % 360 + 360) % 360; minOf(d, 360 - d) < 24 }
        val route = Hsl.of(h + if (near) 0 else 14, minOf(1.0, maxOf(0.05, k)), (if (near) 0.82 else 0.60) + 0.05 * v)
        val parts = if (dark) mapOf("land" to c(h, 0.16, 0.034 + 0.012 * v), "green" to c(h, 0.15, 0.062 + 0.012 * v), "buildings" to c(h, 0.14, 0.078 + 0.012 * v), "water" to c(h, 0.30, 0.150 + 0.03 * v), "roads" to c(h, 0.17, 0.165 + 0.03 * v))
            else mapOf("land" to c(h, 0.12, 0.062 + 0.02 * v), "green" to c(h, 0.12, 0.105 + 0.02 * v), "buildings" to c(h, 0.12, 0.092 + 0.02 * v), "water" to c(h, 0.22, 0.200 + 0.04 * v), "roads" to c(h, 0.12, 0.205 + 0.03 * v))
        return (parts + mapOf("main" to (if (before) c(h, 0.62, 0.62 + 0.05 * v) else ThemePresets.way(hue, sat, dark, v)), "route" to route)).mapValues { Hsl.hex(it.value) }
    }

    fun toJson(): JSONObject = JSONObject().put("id", id).put("name", name).put("h", hue).put("s", sat).put("b", light).put("d", dark)
}

/** The colours of the Lava theme, from its deep end to its light one: those of the speeds in the drives. */
object LavaTone {
    const val ACCENT: Int = 0xFFFF5F96.toInt()
    const val HEX = "#FF5F96"
    val stops: List<Int> = listOf(0x5F43AD, 0x6C45BC, 0x7946CA, 0x8747D7, 0x9C44D5, 0xB141D0, 0xC53EC8, 0xD93BBD, 0xEB37B0, 0xF74198, 0xFE5082, 0xFE6570, 0xFF7360, 0xFE825C, 0xFD9059, 0xFE9C57,
        0xFEA754, 0xFFB24F, 0xFEBE5C, 0xFEC866, 0xFED370, 0xFFDD78, 0xFEE888, 0xFDF299).map { it or (0xFF shl 24) }
}

object ThemePresets {
    private fun m(land: String, water: String, green: String, roads: String, main: String, buildings: String, route: String) =
        mapOf("land" to "#$land", "water" to "#$water", "green" to "#$green", "roads" to "#$roads", "main" to "#$main", "buildings" to "#$buildings", "route" to "#$route")

    /** Motorways and main roads: grey, so that only the route has a colour. (The map's night light takes about a third of it; darker where the route itself is nearly white.) */
    internal fun way(hue: Int, sat: Int, dark: Boolean, v: Double = 0.0): Int = Hsl.of(hue.toDouble(), 0.06 * sat / 70.0, (if (sat < 15) 0.37 else if (dark) 0.48 else 0.50) + 0.04 * v)

    /** The normal night map in the preset's hue, but nearly grey; the route keeps its colour. */
    private fun calm(hue: Int, sat: Int, map: Map<String, String>): Map<String, String> {
        val k = sat / 70.0; val h = hue.toDouble()
        fun c(s: Double, l: Double) = Hsl.hex(Hsl.of(h, s * k, l))
        return map + mapOf("land" to c(0.12, 0.062), "green" to c(0.12, 0.105), "buildings" to c(0.12, 0.092), "water" to c(0.22, 0.200), "roads" to c(0.12, 0.205))
    }

    private fun two(id: String, name: String, hue: Int, sat: Int, accent: Long, darkAccent: Long, map: Map<String, String>, darkMap: Map<String, String>) = listOf(
        ThemePreset(id, name, hue, sat, 50, false, accent.toInt(), calm(hue, sat, map) + ("main" to Hsl.hex(way(hue, sat, false))), listOf(map, calm(hue, sat, map))), ThemePreset("dark_$id", name, hue, sat, 50, true, darkAccent.toInt(), darkMap + ("main" to Hsl.hex(way(hue, sat, true))), listOf(darkMap)))

    /** The ones that come with the app: seven colours, then the same seven dark. [ThemePreset.name] is in English. */
    val builtIn: List<ThemePreset> = listOf(
        two("blue", "Blue", 228, 70, 0xFF8AB4F8, 0xFF72A5F7, m("0F1424", "5D6A86", "1F2840", "2C364F", "81A8FF", "0D1220", "01C5FF"), m("07080A", "1B1F32", "0D0E12", "232631", "6F93E6", "111217", "01C5FF")),
        two("purple", "Purple", 262, 70, 0xFFB9A0FF, 0xFFA686FF, m("181023", "6F5E85", "2D203F", "3B2D4E", "8F7BE0", "150D20", "DE7DFF"), m("08070A", "251B32", "0F0D12", "292331", "8F7BE0", "141117", "DE7DFF")),
        two("pink", "Pink", 326, 70, 0xFFFF9CCB, 0xFFFF82BE, m("23101A", "855E73", "3F2031", "4E2D3F", "D184AE", "200D17", "FF4FB3"), m("0A0709", "321B27", "120D10", "31232B", "D184AE", "171114", "FF4FB3")),
        two("orange", "Orange", 24, 70, 0xFFFFB37A, 0xFFFFA460, m("221811", "836F60", "3E2E21", "4C3C2F", "D98645", "1F150E", "FFC08A"), m("0A0807", "32251B", "120F0D", "312923", "D98645", "171411", "FFC08A")),
        two("red", "Red", 356, 70, 0xFFFF9191, 0xFFFF7777, m("221112", "836062", "3E2123", "4C2F31", "CF5C66", "1F0E10", "FF9DA8"), m("0A0707", "321B1C", "120D0E", "312324", "CF5C66", "171111", "FF9DA8")),
        two("white", "White", 228, 8, 0xFFE9ECF4, 0xFFE9ECF4, m("19191A", "6E7075", "2E2F31", "3C3D3F", "9EA2AD", "161617", "FFFFFF"), m("080909", "252627", "0F1010", "292A2B", "9EA2AD", "131414", "FFFFFF")),
        two("green", "Green", 152, 70, 0xFF8CE0AA, 0xFF78DB9B, m("102318", "5E856F", "203F2D", "2D4E3B", "6FB88C", "0D2015", "2BF5A5"), m("070A08", "1B3225", "0D120F", "233129", "6FB88C", "111714", "2BF5A5")),
        listOf(ThemePreset("lava", "Lava", 330, 45, 50, false, LavaTone.ACCENT, m("0E0E10", "262C48", "17181A", "313238", "7A7B85", "151517", "FF5F96")),
            ThemePreset("dark_lava", "Lava", 330, 45, 50, true, LavaTone.ACCENT, m("050506", "1A1F38", "0C0D0F", "202126", "5A5B66", "101013", "FF5F96"))),
    ).let { l -> l.map { it[0] } + l.map { it[1] } }

    val blue: ThemePreset get() = builtIn[0]

    // (read by every screen: worked out again only when the saved text changes)
    @Volatile private var ownRaw = ""
    @Volatile private var ownList: List<ThemePreset> = emptyList()
    fun own(prefs: Prefs): List<ThemePreset> {
        val raw = prefs.s(PreferenceKeys.PRESETS_OWN, "[]")
        if (raw != ownRaw) { ownList = parse(raw); ownRaw = raw }
        return ownList
    }

    internal fun parse(raw: String): List<ThemePreset> = try {
        val a = JSONArray(raw)
        (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { o ->
            val id = o.optString("id"); if (!id.startsWith("own:")) null
            else ThemePreset(id, o.optString("name"), o.optInt("h").coerceIn(0, 360), o.optInt("s", 70).coerceIn(0, 100), o.optInt("b", 50).coerceIn(0, 100), o.optBoolean("d"))
        } }
    } catch (e: Exception) { emptyList() }

    fun all(prefs: Prefs) = own(prefs) + builtIn
    /** [p] as the map has it by night (nearly black) or by day (the normal, lighter one): never a white map. */
    fun side(p: ThemePreset, night: Boolean): ThemePreset = if (p.dark == night) p else if (p.own || p.id.isEmpty()) p.copy(dark = night)
        else p.id.removePrefix("dark_").let { id -> builtIn.first { it.id == if (night) "dark_$id" else id } }
    /** What the map can have by night, or by day: your own first. */
    fun sides(prefs: Prefs, night: Boolean) = own(prefs).map { side(it, night) } + builtIn.filter { it.dark == night }

    /** Once: the day's colours of version 19 (a white map) become the normal ones, and the night's the nearly black ones. */
    fun split(prefs: Prefs) {
        if (prefs.has(SPLIT)) return
        prefs.put(SPLIT, "1")
        if (prefs.s(PreferenceKeys.THEME, "auto") == "phone") prefs.put(PreferenceKeys.THEME, "auto")
        if (!prefs.has(PreferenceKeys.MAP_COLOURS) || prefs.s(PreferenceKeys.MAP_COLOURS, "horizon") != "custom") return
        val night = currentMap(prefs); val raw = prefs.s(PreferenceKeys.CUSTOM_DAY, "")
        if (night != null && !night.dark) prefs.put(PreferenceKeys.CUSTOM_NIGHT, side(night, true).map.toJson())
        val day = norm(CustomLook.parse(raw))
        val was = if (raw.isBlank()) night ?: current(prefs) else (own(prefs).map { side(it, false) } + builtIn).firstOrNull { norm(it.lightDay) == day }
        if (was != null) prefs.put(PreferenceKeys.CUSTOM_DAY, side(was, false).map.toJson())
    }
    private const val SPLIT = "mapsplit"
    /** The one the app is in. */
    fun current(prefs: Prefs): ThemePreset { 
        // (whoever had the AMOLED theme, which these replaced, gets the nearly black one)
        val id = prefs.s(PreferenceKeys.APP_PRESET, "").ifEmpty { if (prefs.s(PreferenceKeys.APP_STYLE, "") == "amoled") "dark_blue" else "blue" }
        return if (id.startsWith("own:")) own(prefs).firstOrNull { it.id == id } ?: blue else builtIn.firstOrNull { it.id == id } ?: blue
    }

    private fun like(prefs: Prefs, s: CustomLook.Spec): ThemePreset? { val now = norm(s); return (sides(prefs, true) + sides(prefs, false)).firstOrNull { norm(it.map) == now } }
    /** A map picked before the route took the app's colour gets it now. */
    fun freshen(prefs: Prefs) {
        if (!prefs.has(PreferenceKeys.CUSTOM_NIGHT)) return
        val now = CustomLook.parse(prefs.s(PreferenceKeys.CUSTOM_NIGHT, ""))
        // (and one from before the colours became neutral is put into the new ones)
        all(prefs).firstOrNull { p -> p.befores.any { norm(CustomLook.Spec(it - "route", null)).first == norm(now).first } }?.let { prefs.put(PreferenceKeys.CUSTOM_NIGHT, it.map.toJson()); return }
        val p = all(prefs).firstOrNull { norm(it.map).first == norm(now).first && it.oldRoute.equals(now.route, true) && !it.map.route.equals(now.route, true) } ?: return
        prefs.put(PreferenceKeys.CUSTOM_NIGHT, p.map.toJson())
    }
    private fun norm(s: CustomLook.Spec) = s.colours.mapValues { it.value.uppercase() } to s.route?.uppercase()
    /** The one the map is in by night, or null for other colours. */
    fun currentMap(prefs: Prefs): ThemePreset? {
        if (prefs.s(PreferenceKeys.MAP_COLOURS, "horizon") != "custom") return null
        return like(prefs, CustomLook.parse(prefs.s(PreferenceKeys.CUSTOM_NIGHT, "")))
    }

    /** The one the map is in by day, or null for other colours. */
    fun currentDay(prefs: Prefs): ThemePreset? {
        if (prefs.s(PreferenceKeys.MAP_COLOURS, "horizon") != "custom") return null
        val now = norm(CustomLook.parse(prefs.s(PreferenceKeys.CUSTOM_DAY, "")))
        return sides(prefs, false).firstOrNull { norm(it.map) == now }
    }
    /** Puts the map's day into [p]'s colours. */
    fun pickDay(prefs: Prefs, p: ThemePreset) {
        if (prefs.s(PreferenceKeys.MAP_COLOURS, "horizon") != "custom") currentMap(prefs) ?: pickMap(prefs, current(prefs))
        prefs.put(PreferenceKeys.CUSTOM_DAY, side(p, false).map.toJson())
    }

    fun pickApp(prefs: Prefs, p: ThemePreset) {
        prefs.put(PreferenceKeys.APP_PRESET, p.id)
        if (prefs.b(PreferenceKeys.MAP_FOLLOWS, false)) { pickMap(prefs, p); pickDay(prefs, p) }
    }

    /** Puts the map's night into [p]'s colours. Colours of your own that aren't saved anywhere are first kept under Your themes, as [keepAs]. */
    fun pickMap(prefs: Prefs, p: ThemePreset, keepAs: String = L.t("My theme")) {
        // (the Lightest map is Mapbox's old one, which takes no colours: picking some would do nothing)
        if (prefs.mapDetail() == "lightest") prefs.put(PreferenceKeys.MAP_DETAIL, if (DeviceClass.strong()) "full" else "lite")
        val now = prefs.s(PreferenceKeys.MAP_COLOURS, "horizon")
        val night = prefs.s(PreferenceKeys.CUSTOM_NIGHT, "")
        val spec = CustomLook.parse(night)
        if (!spec.isEmpty && like(prefs, spec) == null) {
            val kept = CustomLook.saved(prefs)
            if (kept.none { norm(CustomLook.parse(it.night)) == norm(spec) }) {
                var name = keepAs; var n = 2
                while (kept.any { it.name.equals(name, true) }) name = "$keepAs ${n++}"
                CustomLook.saveCurrent(prefs, name)
            }
        }
        if (now != "custom") {
            prefs.put(PreferenceKeys.CUSTOM_BASE, now); prefs.put(PreferenceKeys.CUSTOM_ROUTE_W, 100)
            prefs.put(PreferenceKeys.CUSTOM_DAY, side(p, false).map.toJson())
        }
        prefs.put(PreferenceKeys.CUSTOM_NIGHT, side(p, true).map.toJson())
        if (now != "custom") prefs.put(PreferenceKeys.MAP_COLOURS, "custom")
    }

    /** Keeps [p] (a new one goes to the front) and, where the old one was in use, puts the changed one in its place. */
    fun save(prefs: Prefs, p: ThemePreset) {
        val list = own(prefs)
        val onMap = currentMap(prefs)?.id == p.id; val onDay = currentDay(prefs)?.id == p.id
        write(prefs, if (list.any { it.id == p.id }) list.map { if (it.id == p.id) p else it } else (listOf(p) + list).take(30))
        if (onMap) prefs.put(PreferenceKeys.CUSTOM_NIGHT, side(p, true).map.toJson())
        if (onDay) prefs.put(PreferenceKeys.CUSTOM_DAY, side(p, false).map.toJson())
    }

    fun delete(prefs: Prefs, id: String) {
        if (prefs.s(PreferenceKeys.APP_PRESET, "blue") == id) prefs.put(PreferenceKeys.APP_PRESET, "blue")
        write(prefs, own(prefs).filter { it.id != id })
    }

    private fun write(prefs: Prefs, list: List<ThemePreset>) = prefs.put(PreferenceKeys.PRESETS_OWN, JSONArray().also { a -> list.forEach { a.put(it.toJson()) } }.toString())
}
