package com.headunit.launcher

/** The weather along the routes offered: what it's like at points on the way when you'd be there, and which route is the better one for it. */
class RouteWeather(val points: List<Point>) {
    /** One point: how far along (0 to 1), when you'd be there, the weather then, and how likely (%) each thing that matters for driving is. */
    class Point(val frac: Double, val pos: LL, val atMs: Long, val temp: Double, val code: Int, val day: Boolean, val chances: Map<String, Int>) {
        fun chance(kind: String) = chances[kind] ?: 0
        val cell: String get() = "${Math.round(pos.lat * 50)},${Math.round(pos.lon * 35)}"
    }

    fun chance(kind: String) = points.maxOfOrNull { it.chance(kind) } ?: 0
    fun worst(kind: String): Point? = points.maxByOrNull { it.chance(kind) }

    /** Four points to show: the start, the end, and between them where it's worst for each of [kinds], else evenly spread. */
    fun shown(kinds: List<String>): List<Point> {
        if (points.size <= 4) return points
        val inner = points.subList(1, points.size - 1)
        val pick = LinkedHashSet<Point>()
        for (k in kinds) { if (pick.size < 2) inner.maxByOrNull { it.chance(k) }?.takeIf { it.chance(k) >= 10 }?.let { pick += it } }
        for (f in listOf(1 / 3.0, 2 / 3.0)) if (pick.size < 2) inner.filter { it !in pick }.minByOrNull { Math.abs(it.frac - f) }?.let { pick += it }
        return listOf(points.first()) + pick.sortedBy { it.frac } + points.last()
    }

    companion object {
        val KINDS = listOf("ice", "rain", "snow", "thunder", "wind")
        /** These are worked out here, not the weather service's own figures. */
        fun guess(kind: String) = kind == "ice" || kind == "thunder" || kind == "wind"

        /** What to compare the routes by, the most important first: slippery roads and rain always, the others only when they're likely enough. */
        fun kinds(all: Collection<RouteWeather>): List<String> {
            val weight = mapOf("thunder" to 1.6, "ice" to 1.6, "snow" to 1.4, "wind" to 1.1, "rain" to 1.0)
            fun most(k: String) = all.maxOfOrNull { it.chance(k) } ?: 0
            return KINDS.filter { k -> k == "ice" || k == "rain" || most(k) >= (if (k == "wind") 50 else 20) }.sortedByDescending { most(it) * (weight[it] ?: 1.0) }
        }

        /** The route clearly better than the [fastest] for [kind] (by at least ten points), or -1. */
        fun better(all: List<RouteWeather?>, fastest: Int, kind: String): Int {
            val f = all.getOrNull(fastest)?.chance(kind) ?: return -1
            val i = all.indices.filter { it != fastest && all[it] != null }.minByOrNull { all[it]!!.chance(kind) } ?: return -1
            return if (all[i]!!.chance(kind) <= f - 10) i else -1
        }

        /** How far along to look: every 15 km or so, four times at least and nine at most. */
        fun fracs(lenM: Double): List<Double> { val n = (lenM / 15_000.0).toInt().coerceIn(3, 8); return (0..n).map { it / n.toDouble() } }

        /** The hour of [hours] that [ms] falls in (they go back a few hours, for what has fallen already). */
        fun at(hours: List<WeatherHints.Hour>, ms: Long): Int = hours.indexOfLast { it.ms <= ms }.coerceAtLeast(0)

        /**
         * Where each route's time goes on the map: the point along it that's furthest from the other routes, away from its ends. The
         * route's own middle when there's nothing to keep clear of.
         */
        fun spots(routes: List<List<LL>>): List<LL?> {
            fun thin(l: List<LL>, n: Int) = if (l.size <= n) l else (0 until n).map { l[it * (l.size - 1) / (n - 1)] }
            val others = routes.map { thin(it, 90) }
            return routes.mapIndexed { i, r ->
                if (r.isEmpty()) return@mapIndexed null
                val l = thin(r, 41)
                val inner = if (l.size > 10) l.subList(l.size / 5, l.size - l.size / 5) else l
                val rest = others.indices.filter { it != i && others[it].isNotEmpty() }
                if (rest.isEmpty()) return@mapIndexed inner[inner.size / 2]
                val k = Math.cos(Math.toRadians(r[0].lat))
                fun d(a: LL, b: LL): Double { val x = (a.lon - b.lon) * k; val y = a.lat - b.lat; return x * x + y * y }
                val far = inner.map { p -> rest.minOf { o -> others[o].minOf { d(p, it) } } }
                // (the middle of the stretch that's nearly as far off as it gets, not just its first point)
                val best = far.max()
                val good = inner.indices.filter { far[it] >= best * 0.8 }
                inner[good[good.size / 2]]
            }
        }
    }
}
