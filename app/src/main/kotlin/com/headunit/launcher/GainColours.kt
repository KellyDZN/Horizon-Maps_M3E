package com.headunit.launcher

/**
 * The two colours for time gained and time lost, everywhere in the app (settings page "Time gained and lost"), and the one for
 * standing in traffic that goes with them. Warnings, cameras and speeding stay red whatever is picked here.
 */
internal object GainColours {
    class Pair(val id: String, val name: String, val gain: Int, val loss: Int, val jam: Int)

    /** Stands for the app's own colour in a pair. */
    const val ACCENT = 0
    private fun c(v: Long) = v.toInt()
    val all = listOf(
        Pair("classic", "Classic", c(0xFF4FD18B), c(0xFFFF5A5A), c(0xFFFFB547)),
        Pair("teal", "Teal & coral", c(0xFF2FD6C8), c(0xFFFF7F6B), c(0xFFFFC857)),
        Pair("blue", "Blue & orange", c(0xFF4DA3FF), c(0xFFFF8C32), c(0xFFB9B9C4)),
        Pair("mint", "Mint & pink", c(0xFF7FF0C0), c(0xFFFF5FA8), c(0xFFFFD27A)),
        Pair("lime", "Lime & magenta", c(0xFFB7EE3C), c(0xFFE645D9), c(0xFFFFB547)),
        Pair("ice", "Ice & ember", c(0xFF8FDCFF), c(0xFFFF5A2B), c(0xFFFFC23D)),
        Pair("gold", "Gold & violet", c(0xFFFFD24A), c(0xFFA06BFF), c(0xFF8F9BB3)),
        Pair("app", "App colour & grey", ACCENT, c(0xFF85858F), c(0xFFC9A46A)),
    )

    /** The pair in use; "own" is made of the two colours picked by hand. */
    fun now(prefs: Prefs?): Pair {
        val id = prefs?.s(PreferenceKeys.GAIN_PAIR, "classic") ?: "classic"
        if (id == "own" && prefs != null) return Pair("own", "", colour(own(prefs, false)), colour(own(prefs, true)), all[0].jam)
        return all.firstOrNull { it.id == id } ?: all[0]
    }

    /** One's own colour for gained (or [lost]): hue 0 to 360, saturation and brightness 0 to 100. */
    fun own(prefs: Prefs, lost: Boolean): FloatArray {
        val v = prefs.s(if (lost) PreferenceKeys.LOSS_OWN else PreferenceKeys.GAIN_OWN, "").split(",").mapNotNull { it.toFloatOrNull() }
        if (v.size == 3) return floatArrayOf(v[0].coerceIn(0f, 360f), v[1].coerceIn(0f, 100f), v[2].coerceIn(0f, 100f))
        return if (lost) floatArrayOf(0f, 65f, 100f) else floatArrayOf(148f, 62f, 82f)
    }
    fun put(prefs: Prefs, lost: Boolean, v: FloatArray) = prefs.put(if (lost) PreferenceKeys.LOSS_OWN else PreferenceKeys.GAIN_OWN, v.joinToString(",") { Math.round(it).toString() })

    /** The colour of a hue, saturation and brightness (HSV). */
    fun colour(v: FloatArray): Int {
        val s = v[1] / 100.0; val b = v[2] / 100.0
        val l = b * (1 - s / 2)
        return Hsl.of(v[0].toDouble(), if (l <= 0.0 || l >= 1.0) 0.0 else (b - l) / minOf(l, 1 - l), l)
    }
}
