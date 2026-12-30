package com.headunit.launcher

/**
 * The settings by themselves, to send to someone or put on the net: how the app looks and behaves, and nothing that says who uses it,
 * where they live or where they have been. Left out by name, and besides that anything that looks like a place, a link or a number to call.
 */
internal object SettingsOnly {
    private val names = setOf("etanum", "etaname", "trips", "journey_history", "peek", "parkedspot", "habits", "lastlat", "lastlon", "countrydetected", "packregion", "packinstalled", "packnag",
        "mbhomekm", "mbregions", "reports", "sharedinstall", "sharedsend", "resume", "open_trip", "tkkey", "nswkey", "gkey", "apikey", "mbtoken", "metofficekey", "ffid", "updlast", "forknews",
        "lastdriving", "settingscat", "backupkeys", "startpos", "car_trip_stop_added", "cartapsseen", "cambanseen", "sysdarkseen", "ttmapfix", "looks14", "setupdone", "mbprompt", "wazeheard", "setupnudge")
    private val starts = listOf("place_", "places_", "autobackup", "link", "live", "whatsnew", "play", "donate", "forcesetup", "carscreen", "cardpi")
    // (how live sharing is set up is a setting; its key and what is under way are not)
    private val fine = setOf("liveevery", "livespeed", "liveroute", "livebutton", "livecard", "livealts", "livefuel")
    private val place = Regex("\"la\"\\s*:|\"lat\"\\s*:|-?\\d{1,3}\\.\\d{4,}\\s*[,;]\\s*-?\\d{1,3}\\.\\d{4,}")
    private val other = Regex("content:|file:|https?:|\\b(sk|pk)\\.|gh[pousr]_|github_pat|\\+\\d{6,}|@[\\w-]+\\.")

    fun keep(name: String, value: String): Boolean = (name in fine || name !in names && starts.none { name.startsWith(it) }) && !place.containsMatchIn(value) && !other.containsMatchIn(value)
}
