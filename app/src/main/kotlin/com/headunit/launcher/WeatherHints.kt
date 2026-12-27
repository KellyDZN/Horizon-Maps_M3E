package com.headunit.launcher

/** What the next hours' weather means for driving, for the little pills under the forecast. */
object WeatherHints {
    /** One hour: when it starts, degrees, the weather code, the chance of rain or snow (%), how much of it (mm; cm of snow), gusts (km/h), humidity (%). */
    class Hour(val ms: Long, val temp: Double, val code: Int, val chance: Int, val mm: Double = 0.0, val snowCm: Double = 0.0, val gust: Double = 0.0, val humid: Int = 0, val day: Boolean = true)
    /** [kind]: "thunder", "ice", "snow", "wind", "rain" or "dry"; from the [from]th hour to the end of the [to]th. [guess]: worked out here, not the weather service's own figure. */
    data class Hint(val kind: String, val percent: Int, val from: Int, val to: Int, val guess: Boolean, val gust: Int = 0,
        /** What falls in all of it: mm of rain, or cm of snow for "snow". */
        val amount: Double = 0.0)

    private fun snowy(h: Hour) = h.snowCm > 0.0 || h.code in 71..77 || h.code in 85..86
    /** How likely each thing is in the [i]th of [l], whose hours before it say what has fallen already. */
    fun chances(l: List<Hour>, i: Int): Map<String, Int> {
        val h = l[i]
        fun near(v: Double) = (Math.round(v / 5.0) * 5).toInt().coerceIn(0, 95)
        return mapOf("ice" to near(ice(l, i)), "rain" to (if (snowy(h)) 0 else h.chance), "snow" to (if (snowy(h)) h.chance else 0),
            "wind" to near(wind(h.gust)), "thunder" to (if (stormy(h)) near(h.chance * 0.8) else 0))
    }

    private fun stormy(h: Hour) = h.code in 95..99
    private fun five(v: Double) = (Math.round(v / 5.0) * 5).toInt().coerceIn(5, 95)

    /** The chance of a slippery road in one hour: near or under zero, and wet (rain or snow in the last three hours, or air damp enough for frost). */
    private fun ice(l: List<Hour>, i: Int): Double {
        val cold = ((3.0 - l[i].temp) / 4.0).coerceIn(0.0, 1.0)
        val fallen = (maxOf(0, i - 3)..i).maxOf { l[it].chance / 100.0 * (if (l[it].mm > 0.0 || l[it].snowCm > 0.0) 1.0 else 0.4) }
        val damp = when { l[i].humid >= 92 -> 0.5; l[i].humid >= 82 -> 0.3; else -> 0.0 }
        return 100.0 * cold * maxOf(fallen, damp)
    }

    /** Strong wind counts from gusts of 50 km/h; surer the further above it the forecast is. */
    private fun wind(gust: Double) = if (gust < 50.0) 0.0 else (50.0 + (gust - 50.0) * 1.5).coerceAtMost(95.0)

    /** The most important first; "dry" only when nothing is likely to fall. How slippery it may get is always among them, last when it hardly is. */
    fun of(hours: List<Hour>): List<Hint> {
        val l = hours.take(12)
        if (l.isEmpty()) return emptyList()
        // the hours round the likeliest one that are at least half as likely
        fun span(kind: String, guess: Boolean, least: Double, of: (Int) -> Double): Hint? {
            val top = l.indices.maxByOrNull(of) ?: return null
            val best = of(top)
            if (best < least) return null
            var a = top; var b = top
            while (a > 0 && of(a - 1) >= best / 2) a--
            while (b < l.size - 1 && of(b + 1) >= best / 2) b++
            return Hint(kind, if (guess) five(best) else Math.round(best).toInt(), a, b, guess, if (kind == "wind") Math.round((a..b).maxOf { l[it].gust }).toInt() else 0,
                if (kind == "rain" || kind == "thunder") (a..b).sumOf { l[it].mm } else if (kind == "snow") (a..b).sumOf { l[it].snowCm } else 0.0)
        }
        val out = listOfNotNull(
            span("thunder", true, 15.0) { if (stormy(l[it])) l[it].chance * 0.8 else 0.0 },
            span("ice", true, 20.0) { ice(l, it) },
            span("snow", false, 20.0) { if (snowy(l[it])) l[it].chance.toDouble() else 0.0 },
            span("wind", true, 50.0) { wind(l[it].gust) },
            span("rain", false, 25.0) { if (snowy(l[it])) 0.0 else l[it].chance.toDouble() },
        )
        val weight = mapOf("thunder" to 1.6, "ice" to 1.6, "snow" to 1.4, "wind" to 1.1, "rain" to 1.0)
        val sorted = out.sortedByDescending { it.percent * (weight[it.kind] ?: 1.0) }
        val all = if (out.any { it.kind == "rain" || it.kind == "snow" || it.kind == "thunder" }) sorted
            else sorted + Hint("dry", 100 - l.maxOf { it.chance }, 0, l.size - 1, false)
        return if (out.any { it.kind == "ice" }) all
            else all + Hint("ice", (Math.round(l.indices.maxOf { ice(l, it) } / 5.0) * 5).toInt(), 0, l.size - 1, true)
    }
}
