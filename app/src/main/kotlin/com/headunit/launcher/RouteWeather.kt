package com.headunit.launcher

/** The weather along the routes offered: what it's like at points on the way when you'd be there, and which route is the better one for it. */
class RouteWeather(val points: List<Point>) {
    /** One point: how far along (0 to 1), when you'd be there, the weather then, and how likely (%) each thing that matters for driving is. */
    class Point(val frac: Double, val pos: LL, val atMs: Long, val temp: Double, val code: Int, val day: Boolean, val chances: Map<String, Int>,
                /** What falls in that hour (mm; cm of snow), the gusts (km/h), and how far it is from there to the end (m). */
                val mm: Double = 0.0, val cm: Double = 0.0, val gust: Double = 0.0, val left: Double = 0.0) {
        fun chance(kind: String) = chances[kind] ?: 0
        val cell: String get() = "${Math.round(pos.lat * 50)},${Math.round(pos.lon * 35)}"
    }

    fun chance(kind: String) = points.maxOfOrNull { it.chance(kind) } ?: 0
    fun worst(kind: String): Point? = points.maxByOrNull { it.chance(kind) }

    /** [most] points to show (four as a rule): the start, the end, and between them where it's worst for each of [kinds], else evenly spread. */
    fun shown(kinds: List<String>, most: Int = 4): List<Point> {
        if (points.size <= most) return points
        val inner = points.subList(1, points.size - 1)
        val pick = LinkedHashSet<Point>()
        for (k in kinds) { if (pick.size < most - 2) inner.maxByOrNull { it.chance(k) }?.takeIf { it.chance(k) >= 10 }?.let { pick += it } }
        for (f in (1..most - 2).map { it / (most - 1.0) }) if (pick.size < most - 2) inner.filter { it !in pick }.minByOrNull { Math.abs(it.frac - f) }?.let { pick += it }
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

        /** How far ahead to look while driving (m): every few kilometres near you, further apart further on, and the end. */
        fun looks(lenM: Double): List<Double> {
            val out = ArrayList<Double>(); var at = 0.0
            while (at < lenM - 2500.0 && out.size < 15) { out += at; at += if (at < 30_000) 6_000.0 else if (at < 80_000) 12_500.0 else if (at < 200_000) 30_000.0 else 75_000.0 }
            return out + lenM
        }

        private fun holds(kind: String, p: Point) = when (kind) {
            "ice" -> p.chance("ice") >= 50
            "thunder" -> p.chance("thunder") >= 30
            "snow" -> p.chance("snow") >= 40 && p.cm >= 0.1
            else -> p.chance("rain") >= 50 && p.mm >= 0.3
        }
        /** Something coming up: how far off it begins (m, 0: here already), where it's worst, and for how long (minutes). */
        class Ahead(val kind: String, val far: Double, val first: Point, val worst: Point, val mins: Int)

        /** The nearest thing that matters on the way still [left] (m), within 80 km; the more serious of two that begin together. */
        fun next(points: List<Point>, left: Double): Ahead? {
            val l = points.filter { left - it.left > -7_000.0 }
            return listOf("ice", "thunder", "snow", "rain").mapNotNull { k ->
                val i = l.indexOfFirst { holds(k, it) }
                if (i < 0) return@mapNotNull null
                var j = i; while (j + 1 < l.size && holds(k, l[j + 1])) j++
                val far = (left - l[i].left).coerceAtLeast(0.0).let { if (it < 1500.0) 0.0 else it }
                if (far > 80_000.0) return@mapNotNull null
                val run = l.subList(i, j + 1)
                val end = if (j + 1 < l.size) l[j + 1].atMs else l[j].atMs
                Ahead(k, far, l[i], run.maxByOrNull { if (k == "rain") it.mm else if (k == "snow") it.cm else it.chance(k).toDouble() } ?: l[i], ((end - l[i].atMs) / 60_000L).toInt())
            }.minByOrNull { it.far }
        }

        /** The point you're at, or the last one passed. */
        fun here(points: List<Point>, left: Double): Point? = points.lastOrNull { it.left >= left - 1500.0 } ?: points.firstOrNull()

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
