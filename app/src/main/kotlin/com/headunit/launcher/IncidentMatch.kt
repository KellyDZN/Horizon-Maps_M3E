package com.headunit.launcher

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** Finds where incidents (roadworks, closures, accidents, jams) from TomTom, Mapbox and others lie along a route. */
internal object IncidentMatch {
    /**
     * How far along [r] the incident drawn as [line] begins, or null when it isn't on the route between [from] and [to] metres.
     *
     * Measured to the road's line, not to its corner points: those can be hundreds of metres apart on a straight road, so
     * roadworks in between were missed. A line must also run the way the route does for a stretch, so a parallel road, the
     * other carriageway or a road that's only crossed doesn't count. A single point must lie right on the route.
     */
    fun offset(r: Route, line: List<LL>, from: Double, to: Double): Double? {
        if (line.isEmpty() || r.pts.size < 2) return null
        val single = line.size < 2
        val reach = if (single) 15.0 else 32.0
        val ky = 110_540.0
        val kx = 111_320.0 * cos(Math.toRadians(line[0].lat))
        val padLat = reach / ky; val padLon = reach / max(1.0, kx)
        val south = line.minOf { it.lat } - padLat; val north = line.maxOf { it.lat } + padLat
        val west = line.minOf { it.lon } - padLon; val east = line.maxOf { it.lon } + padLon
        // only the pieces of the route near the incident are looked at
        val near = ArrayList<Int>()
        for (i in 0 until r.pts.size - 1) {
            if (r.cum[i + 1] < from || r.cum[i] > to) continue
            val a = r.pts[i]; val b = r.pts[i + 1]
            if (max(a.lat, b.lat) < south || min(a.lat, b.lat) > north || max(a.lon, b.lon) < west || min(a.lon, b.lon) > east) continue
            near += i
        }
        if (near.isEmpty()) return null
        /** The nearest place on the route to [q], going roughly towards [heading] (any way when null); below 0: none. */
        fun place(q: LL, heading: Double?): Double {
            var best = reach; var off = -1.0
            for (i in near) {
                val ax = (r.pts[i].lon - q.lon) * kx; val ay = (r.pts[i].lat - q.lat) * ky
                val dx = (r.pts[i + 1].lon - r.pts[i].lon) * kx; val dy = (r.pts[i + 1].lat - r.pts[i].lat) * ky
                val l2 = dx * dx + dy * dy
                if (l2 < 0.01) continue
                val t = (-(ax * dx + ay * dy) / l2).coerceIn(0.0, 1.0)
                val d = hypot(ax + dx * t, ay + dy * t)
                if (d >= best) continue
                if (heading != null && turn(heading, Math.toDegrees(Math.atan2(dx, dy))) > 65.0) continue
                best = d; off = r.cum[i] + (r.cum[i + 1] - r.cum[i]) * t
            }
            return if (off < from || off > to) -1.0 else off
        }
        if (single) return place(line[0], null).takeIf { it >= 0.0 }
        // a place every 25 m along the incident (further apart on a very long one)
        var length = 0.0
        for (j in 0 until line.size - 1) length += hypot((line[j + 1].lon - line[j].lon) * kx, (line[j + 1].lat - line[j].lat) * ky)
        val step = max(25.0, length / 300.0)
        var asked = 0; var hits = 0; var first = Double.MAX_VALUE
        for (j in 0 until line.size - 1) {
            val a = line[j]; val b = line[j + 1]
            val dx = (b.lon - a.lon) * kx; val dy = (b.lat - a.lat) * ky
            val seg = hypot(dx, dy)
            if (seg < 0.1) continue
            val heading = Math.toDegrees(Math.atan2(dx, dy))
            val n = max(1, Math.ceil(seg / step).toInt())
            for (m in 0..n) {
                if (m == n && j < line.size - 2) break
                val f = m.toDouble() / n
                val off = place(LL(a.lat + (b.lat - a.lat) * f, a.lon + (b.lon - a.lon) * f), heading)
                asked++
                if (off >= 0.0) { hits++; first = min(first, off) }
            }
        }
        return if (hits > 0 && hits >= min(3, (asked + 1) / 2)) first else null
    }

    private fun turn(a: Double, b: Double): Double { val d = abs(a - b) % 360.0; return if (d > 180.0) 360.0 - d else d }

    /** The kind of marker an incident gets on the route bar. */
    fun kind(cat: String): String = when (cat.lowercase()) {
        "roadworks", "laneclosed" -> "works"; "roadclosed" -> "closed"; "jam" -> "jam"; "accident" -> "accident"
        else -> if (cat.contains("work", true)) "works" else "incident"
    }

    /** [more] without the ones that [first] already has: the same kind within 300 m along the route. */
    fun merge(first: List<Triple<Incident, Double, String>>, more: List<Triple<Incident, Double, String>>): List<Triple<Incident, Double, String>> =
        first + more.filter { m -> first.none { kind(it.first.cat) == kind(m.first.cat) && abs(it.second - m.second) < 300.0 } }
}
