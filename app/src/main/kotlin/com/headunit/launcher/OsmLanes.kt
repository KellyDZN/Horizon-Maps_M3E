package com.headunit.launcher

/**
 * Lanes from OpenStreetMap, for the junctions the route's own service has none for: the roads along the route that say which way
 * each of their lanes goes ("turn:lanes"), laid onto the route, with the lanes to use worked out from where the route goes.
 */
object OsmLanes {
    class Way(val pts: List<LL>, val tags: Map<String, String>)

    /** The stretch of route from [from] to [to] (m) in few enough points for a request: more of them in bends. */
    fun thin(pts: List<LL>, cum: DoubleArray, from: Double, to: Double): List<LL> {
        val out = ArrayList<LL>(); var last = -1; var head = 0.0
        for (i in pts.indices) {
            if (cum[i] < from || cum[i] > to) continue
            if (last < 0) { out += pts[i]; last = i; head = if (i + 1 < pts.size) Geo.bearing(pts[i], pts[i + 1]) else 0.0; continue }
            val far = cum[i] - cum[last]
            val h = Geo.bearing(pts[i - 1], pts[i])
            if (far >= 150.0 || (far >= 12.0 && turned(head, h) > 8.0)) { out += pts[i]; last = i; head = h }
        }
        return out
    }
    private fun turned(a: Double, b: Double): Double { val d = Math.abs(a - b) % 360.0; return if (d > 180.0) 360.0 - d else d }

    /** The request for the lanes, and the slip roads, along [line]. */
    fun query(line: List<LL>): String {
        val l = line.joinToString(",") { String.format(java.util.Locale.US, "%.5f,%.5f", it.lat, it.lon) }
        return "[out:json][timeout:20];(way(around:14,$l)[highway][~\"^turn:lanes\"~\".\"];way(around:14,$l)[highway~\"_link$\"];way(around:14,$l)[highway=motorway];);out tags geom qt 500;"
    }

    private fun dirs(s: String): List<String> = s.split(";").map { when (it.trim()) {
        "left" -> "LEFT"; "slight_left" -> "SLIGHT_LEFT"; "sharp_left" -> "SHARP_LEFT"
        "right" -> "RIGHT"; "slight_right" -> "SLIGHT_RIGHT"; "sharp_right" -> "SHARP_RIGHT"; "reverse" -> "LEFT_U_TURN"
        else -> "STRAIGHT"
    } }.distinct()

    /** The lanes to use of [lanes] for [side] ("LEFT", "RIGHT" or "STRAIGHT"): those that go there; null when that says nothing. */
    fun use(lanes: List<List<String>>, side: String): List<Lane>? {
        val out = lanes.map { d -> Lane(d, d.firstOrNull { if (side == "STRAIGHT") it == "STRAIGHT" else side in it && "U_TURN" !in it }) }
        val n = out.count { it.follow != null }
        return if (n == 0 || n == lanes.size) null else out
    }

    private fun side(maneuver: String): String? { val m = maneuver.uppercase()
        return if ("ROUNDABOUT" in m || "UTURN" in m || m.startsWith("ARRIVE") || m.startsWith("DEPART")) null else if ("LEFT" in m) "LEFT" else if ("RIGHT" in m) "RIGHT" else "STRAIGHT" }

    /** Tells where on the route between [from] and [to] a point is, or -1 when it's off it; null when there's no such stretch. */
    fun placer(pts: List<LL>, cum: DoubleArray, from: Double, to: Double): ((LL) -> Double)? {
        val a = cum.indexOfFirst { it >= from - 50 }.coerceAtLeast(0); val b = cum.indexOfLast { it <= to + 50 }
        if (b - a < 1) return null
        fun at(p: LL): Double {
            val k = Math.cos(Math.toRadians(p.lat)); var best = 13.0; var off = -1.0
            for (i in a until b) {
                val x0 = (pts[i].lon - p.lon) * k * 111_320; val y0 = (pts[i].lat - p.lat) * 110_540
                val x1 = (pts[i + 1].lon - p.lon) * k * 111_320; val y1 = (pts[i + 1].lat - p.lat) * 110_540
                val dx = x1 - x0; val dy = y1 - y0; val l = dx * dx + dy * dy
                val t = if (l > 0) (-(x0 * dx + y0 * dy) / l).coerceIn(0.0, 1.0) else 0.0
                val d = Math.hypot(x0 + t * dx, y0 + t * dy)
                if (d < best) { best = d; off = cum[i] + (cum[i + 1] - cum[i]) * t }
            }
            return off
        }
        return ::at
    }

    /** [ways] laid onto the route between [from] and [to]. */
    fun sections(ways: List<Way>, pts: List<LL>, cum: DoubleArray, steps: List<Step>, from: Double, to: Double): List<LaneSec> {
        val at = placer(pts, cum, from, to) ?: return emptyList()
        val links = ArrayList<Double>(); val found = ArrayList<Triple<Double, Double, String>>()
        for (w in ways) {
            if (w.pts.size < 2) continue
            val s = at(w.pts.first()); val e = at(w.pts.last())
            val oneway = w.tags["oneway"].let { it == "yes" || it == "1" } || w.tags["highway"].orEmpty().startsWith("motorway")
            val ahead = e >= 0 && (if (s >= 0) e > s + 4 else at(w.pts[w.pts.size - 2]).let { it >= 0 && it < e })
            val back = !oneway && s >= 0 && (if (e >= 0) s > e + 4 else at(w.pts[1]).let { it >= 0 && it < s })
            if (ahead && w.tags["highway"].orEmpty().endsWith("_link") && s >= 0) links += s
            val lanes = (if (ahead) w.tags["turn:lanes:forward"] ?: w.tags["turn:lanes"]?.takeIf { oneway || "lanes:backward" !in w.tags }
                else if (back) w.tags["turn:lanes:backward"] else null) ?: continue
            found += if (ahead) Triple(if (s >= 0) s else e - 60, e, lanes) else Triple(if (e >= 0) e else s - 60, s, lanes)
        }
        found.sortBy { it.first }
        // (a road is cut into pieces wherever anything about it changes: the ones that go on with the same lanes are one)
        val runs = ArrayList<Triple<Double, Double, String>>()
        for (f in found) { val l = runs.lastOrNull(); if (l != null && l.third == f.third && f.first - l.second < 25) runs[runs.size - 1] = Triple(l.first, maxOf(l.second, f.second), l.third) else runs += f }
        // (where one ends and another begins right after, the junction is still to come unless lanes turn off there: only the last says what matters)
        return runs.mapIndexedNotNull { i, r ->
            val end = r.second; val lanes = r.third.split("|").map { dirs(it) }
            val next = runs.getOrNull(i + 1)
            if (lanes.size < 2 || (next != null && next.first - end < 25 && next.third.count { it == '|' } >= lanes.size - 1)) return@mapIndexedNotNull null
            val turn = steps.firstOrNull { it.off > end - 60 && side(it.maneuver) != "STRAIGHT" }
            val here = turn != null && turn.off - end < 60
            // (the route goes onto a slip road right where the lanes part: that's the start of its next turn, however far off that is given)
            val split = turn != null && turn.off - end < 1500 && links.any { Math.abs(it - end) < 40 }
            val to1 = if (here || split) side(turn!!.maneuver) ?: return@mapIndexedNotNull null else "STRAIGHT"
            use(lanes, to1)?.let { LaneSec(maxOf(r.first, end - 300), if (split && !here) end else if (here) maxOf(end, turn!!.off - 40) else end, it, way = !here, osm = true) }
        }
    }

    /** The service's own lanes with these where it has none within 150 m. */
    fun fill(own: List<LaneSec>, osm: List<LaneSec>): List<LaneSec> = (own + osm.filter { o -> own.none { Math.abs(it.end - o.end) < 150 } }).sortedBy { it.end }
}
