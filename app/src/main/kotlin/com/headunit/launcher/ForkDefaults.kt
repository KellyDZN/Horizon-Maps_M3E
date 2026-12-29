package com.headunit.launcher

/**
 * What this version starts with, where it differs from the original: used for every setting never changed, wherever it's read, so
 * the places that read one can't disagree. "Load the standard design" takes these settings back to it.
 */
internal object ForkDefaults {
    private val own = mapOf(
        PreferenceKeys.APP_PRESET to "dark_blue",
        PreferenceKeys.MAP_FOLLOWS to "true",
        PreferenceKeys.CARD_EDGES to "true",
        PreferenceKeys.BOTTOM_CARD to "off",
        PreferenceKeys.ANIMATIONS to "true",
        PreferenceKeys.TRIP_BAR to "n5",
        PreferenceKeys.MAP_KEYS to "pillar",
        PreferenceKeys.TRIP_HUD to "seg",
        PreferenceKeys.SPEED_STYLE to "arc",
        PreferenceKeys.TURN_DESIGN to "3",
        PreferenceKeys.ROUTE_LOOK to "1",
        PreferenceKeys.SEARCH_LOOK to "2",
        PreferenceKeys.FIND_LOOK to "3",
        PreferenceKeys.EVENTS_LOOK to "b",
        PreferenceKeys.MUSIC_HUD to "7",
        PreferenceKeys.WAZE_ALERTS to "2",
        PreferenceKeys.MAP_DETAIL to "lite",
        PreferenceKeys.KEEP_ZOOM to "true",
        PreferenceKeys.MAP_COLOURS to "custom",
        PreferenceKeys.FUN_ROUTES to "false",
        PreferenceKeys.ROUTE_EDGE to "dark",
        PreferenceKeys.LOCATOR to "m3e",
        PreferenceKeys.ARROW_SHAPE to "a",
        PreferenceKeys.LIMIT_LOOK to LimitArt.DEFAULT,
        PreferenceKeys.APP_ICON to "road",
        PreferenceKeys.PATHS to "false",
        PreferenceKeys.ROUTECHEVRONS to "false",
        PreferenceKeys.ARROW_EDGE to "15",
        PreferenceKeys.CAM_LOOK to "1",
        PreferenceKeys.SHOW_SOURCE to "true",
        PreferenceKeys.INDEX_LOOK to "pill",
        PreferenceKeys.MAP_FONT to MapFonts.BUNDLED,
        PreferenceKeys.ROAD_PILL to "split",
        PreferenceKeys.SIGN_COLS to "road",
        PreferenceKeys.STREET_CASE to "true",
        PreferenceKeys.TOWN_LOOK to "pill",
        PreferenceKeys.ROAD_LIGHT to "2",
        PreferenceKeys.MAP_PINS to "shape",
        PreferenceKeys.WX_HUD to "true",
        PreferenceKeys.WX_HUD_SIDE to "speed",
        PreferenceKeys.MAIN_TEXT_SIZE to "95",
        PreferenceKeys.FUEL_TYPE to "B7",
        PreferenceKeys.WARN_CARD to "dock",
        PreferenceKeys.WARN_EDGE to "glow",
        PreferenceKeys.CARD_SAME to "",
        PreferenceKeys.GAIN_PAIR to "classic",
        PreferenceKeys.SWIPE_SPEED to "v",
        PreferenceKeys.SWIPE_TRIP to "v",
        PreferenceKeys.SWIPE_WX to "v",
        PreferenceKeys.SWIPE_BEND to "v",
        PreferenceKeys.BEND_HUD to "next",
        PreferenceKeys.MUSIC_SIDE to "left",
        PreferenceKeys.KEYS_SIDE to "right",
        PreferenceKeys.START_LOOK to "a1",
        PreferenceKeys.KEYS_MENU to "grid",
        PreferenceKeys.LOGO_PLACE to "pill",
        PreferenceKeys.MENU_LOOK to "strong",
    )
    private val night by lazy { ThemePresets.builtIn.first { it.id == "dark_blue" }.map.toJson() }
    private val day by lazy { ThemePresets.blue.map.toJson() }

    fun of(prefs: Prefs, k: String): String? = when (k) {
        // (the map in the app's dark blue, by day in the lighter blue: only while no map colours were ever picked)
        PreferenceKeys.CUSTOM_NIGHT -> if (prefs.has(PreferenceKeys.MAP_COLOURS)) null else night
        PreferenceKeys.CUSTOM_DAY -> if (prefs.has(PreferenceKeys.MAP_COLOURS)) null else day
        PreferenceKeys.CUSTOM_BASE -> if (prefs.has(PreferenceKeys.MAP_COLOURS)) null else "horizon"
        else -> own[k]
    }

    /** Once: a new standard design is shown even where an older one had been picked, unless the thing was switched off or left as in the original. */
    fun renew(prefs: Prefs) {
        // (the older designs of the map menu are gone: it's always the pill now)
        if (prefs.s(PreferenceKeys.MAP_KEYS, "pillar") !in setOf("pillar", "stock")) prefs.clear(listOf(PreferenceKeys.MAP_KEYS))
        if (prefs.has(LOOKS)) return
        prefs.clear(listOfNotNull(PreferenceKeys.MUSIC_HUD.takeIf { prefs.s(it, "7") != "off" }, PreferenceKeys.MAP_KEYS.takeIf { prefs.s(it, "pillar") != "stock" }, PreferenceKeys.MUSIC_Y))
        prefs.put(LOOKS, "14")
    }
    private const val LOOKS = "looks14"

    /** Back to the standard design. Places, contacts, keys, trips and your own saved colours stay. */
    fun reset(prefs: Prefs) = prefs.clear(own.keys + listOf(PreferenceKeys.CUSTOM_NIGHT, PreferenceKeys.CUSTOM_DAY, PreferenceKeys.CUSTOM_BASE, PreferenceKeys.CUSTOM_ROUTE_W,
        PreferenceKeys.ROUTE_COLOUR, PreferenceKeys.ARROW_COLOUR, PreferenceKeys.MAP_KEYS_Y, PreferenceKeys.KEYS_PLACE, PreferenceKeys.KEYS_PLACE_HOME, PreferenceKeys.PACE_CARD, PreferenceKeys.PACE_TURN, PreferenceKeys.PACE_HUD, PreferenceKeys.PACE_START, PreferenceKeys.PACE_MENU, PreferenceKeys.MUSIC_Y, PreferenceKeys.WX_HUD_Y, PreferenceKeys.HUD_SPOTS, PreferenceKeys.GAIN_OWN, PreferenceKeys.LOSS_OWN, PreferenceKeys.WX_CARD, PreferenceKeys.WX_EDGE, PreferenceKeys.APP_STYLE,
        PreferenceKeys.MAIN_CARD_SIZE, PreferenceKeys.MAIN_BUTTON_SIZE, PreferenceKeys.TURN_ARROW, PreferenceKeys.TURN_WIDTH, PreferenceKeys.TURN_HEIGHT, PreferenceKeys.ROAD_NAME_SIZE, PreferenceKeys.SPEED_SIZE, PreferenceKeys.UI_SCALE, PreferenceKeys.UI_AUTO_SCALE))
}
