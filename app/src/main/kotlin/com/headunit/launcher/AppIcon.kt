package com.headunit.launcher

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/**
 * The app's icon on the home screen: one of three pictures, always in the colours of the theme the app is in. Android only takes icons
 * that are in the manifest, so there's an alias for each picture in each colour there, and exactly one of them is switched on.
 */
object AppIcon {
    val shapes = listOf("road", "route", "map")
    /** Every 20 degrees of hue, then grey and Lava. */
    private val tints = (0 until 360 step 20).map { "$it" } + listOf("white", "lava")
    private val pictures = mapOf(
        "road" to intArrayOf(R.drawable.ic_road_0, R.drawable.ic_road_20, R.drawable.ic_road_40, R.drawable.ic_road_60, R.drawable.ic_road_80, R.drawable.ic_road_100, R.drawable.ic_road_120, R.drawable.ic_road_140, R.drawable.ic_road_160, R.drawable.ic_road_180, R.drawable.ic_road_200, R.drawable.ic_road_220, R.drawable.ic_road_240, R.drawable.ic_road_260, R.drawable.ic_road_280, R.drawable.ic_road_300, R.drawable.ic_road_320, R.drawable.ic_road_340, R.drawable.ic_road_white, R.drawable.ic_road_lava),
        "route" to intArrayOf(R.drawable.ic_route_0, R.drawable.ic_route_20, R.drawable.ic_route_40, R.drawable.ic_route_60, R.drawable.ic_route_80, R.drawable.ic_route_100, R.drawable.ic_route_120, R.drawable.ic_route_140, R.drawable.ic_route_160, R.drawable.ic_route_180, R.drawable.ic_route_200, R.drawable.ic_route_220, R.drawable.ic_route_240, R.drawable.ic_route_260, R.drawable.ic_route_280, R.drawable.ic_route_300, R.drawable.ic_route_320, R.drawable.ic_route_340, R.drawable.ic_route_white, R.drawable.ic_route_lava),
        "map" to intArrayOf(R.drawable.ic_map_0, R.drawable.ic_map_20, R.drawable.ic_map_40, R.drawable.ic_map_60, R.drawable.ic_map_80, R.drawable.ic_map_100, R.drawable.ic_map_120, R.drawable.ic_map_140, R.drawable.ic_map_160, R.drawable.ic_map_180, R.drawable.ic_map_200, R.drawable.ic_map_220, R.drawable.ic_map_240, R.drawable.ic_map_260, R.drawable.ic_map_280, R.drawable.ic_map_300, R.drawable.ic_map_320, R.drawable.ic_map_340, R.drawable.ic_map_white, R.drawable.ic_map_lava)
    )

    private fun tint(p: ThemePreset): Int = if (p.lava) tints.size - 1 else if (p.sat < 15) tints.size - 2 else Math.round(p.hue / 20f) % 18
    fun shape(prefs: Prefs) = prefs.s(PreferenceKeys.APP_ICON, "road").takeIf { it in shapes } ?: "road"

    /** The picture itself, and what's behind it. */
    fun front(shape: String, p: ThemePreset): Int = pictures.getValue(shape)[tint(p)]
    fun back(shape: String): Int = if (shape == "map") R.drawable.ic_back_map else R.drawable.ic_back_plain

    private fun name(shape: String, tint: Int) = "com.headunit.launcher.Icon" + shape.replaceFirstChar { it.uppercase() } + tints[tint].replaceFirstChar { it.uppercase() }

    /** Puts the icon wanted now on the home screen. Only with the app put away: Android may close what's open while it changes. */
    fun apply(ctx: Context, prefs: Prefs) {
        val want = name(shape(prefs), tint(ThemePresets.current(prefs))); val standard = name("road", 11)
        val app = ctx.applicationContext
        Thread {
            try {
                val pm = app.packageManager
                fun on(n: String): Boolean = when (pm.getComponentEnabledSetting(ComponentName(app.packageName, n))) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true; PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> n == standard; else -> false }
                fun set(n: String, to: Boolean) = pm.setComponentEnabledSetting(ComponentName(app.packageName, n),
                    if (to) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
                val all = shapes.flatMap { s -> tints.indices.map { name(s, it) } }
                // (the new one first, so there's never none)
                if (!on(want)) set(want, true)
                for (n in all) if (n != want && on(n)) set(n, false)
            } catch (e: Throwable) { }
        }.start()
    }
}
