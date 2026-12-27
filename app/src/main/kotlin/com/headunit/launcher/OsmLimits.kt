package com.headunit.launcher

/**
 * The posted limits along a route from OpenStreetMap (Settings, HUD, "Speed limit source"): every road beside the route is laid onto
 * it, and each ten metres take the limit of the road that lies closest and runs the same way.
 */
object OsmLimits {
    private const val CELL = 10.0

    /** The request for the roads along [line]. */
    fun query(line: List<LL>): String {
        val l = line.joinToString(",") { String.format(java.util.Locale.US, "%.5f,%.5f", it.lat, it.lon) }
        return "[out:json][timeout:20];way(around:14,$l)[highway~\"^(motorway|trunk|primary|secondary|tertiary|unclassified|residential|living_street|road|busway)(_link)?$\"];out tags geom qt 1500;"
    }

    /** [ways] laid onto the route between [from] and [to]; [speed] reads the limit of a road's tags (true: against the way it's drawn). */
    fun sections(ways: List<OsmLanes.Way>, pts: List<LL>, cum: DoubleArray, from: Double, to: Double, speed: (Map<String, String>, Boolean) -> Double?): List<LimitSec> {
        val a = cum.indexOfFirst { it >= from - 50 }.coerceAtLeast(0); val b = cum.indexOfLast { it <= to + 50 }
        if (b - a < 1) return emptyList()
        val n = ((to - from) / CELL).toInt() + 1
        val far = DoubleArray(n) { 1e9 }; val ms = DoubleArray(n)
        val hit = DoubleArray(2)
        /** Where on the route [p] is (hit[0]) and how far from it (hit[1]), nearest to [near] where the route passes twice; false when it's off it. */
        fun at(p: LL, near: Double): Boolean {
            val k = Math.cos(Math.toRadians(p.lat)); var best = 1e9; var found = false
            for (i in a until b) {
                val y0 = (pts[i].lat - p.lat) * 110_540; val y1 = (pts[i + 1].lat - p.lat) * 110_540
                if ((y0 > 16 && y1 > 16) || (y0 < -16 && y1 < -16)) continue
                val x0 = (pts[i].lon - p.lon) * k * 111_320; val x1 = (pts[i + 1].lon - p.lon) * k * 111_320
                val dx = x1 - x0; val dy = y1 - y0; val l = dx * dx + dy * dy
                val t = if (l > 0) (-(x0 * dx + y0 * dy) / l).coerceIn(0.0, 1.0) else 0.0
                val d = Math.hypot(x0 + t * dx, y0 + t * dy)
                if (d > 14.0) continue
                val off = cum[i] + (cum[i + 1] - cum[i]) * t
                val rank = d + (if (near >= 0) Math.abs(off - near) / 20.0 else 0.0)
                if (rank < best) { best = rank; hit[0] = off; hit[1] = d; found = true }
            }
            return found
        }
        for (w in ways) {
            val oneway = w.tags["oneway"].let { it == "yes" || it == "1" } || w.tags["highway"].orEmpty().startsWith("motorway") || w.tags["junction"] == "roundabout"
            val ahead = speed(w.tags, false) ?: 0.0; val back = if (oneway) 0.0 else speed(w.tags, true) ?: 0.0
            var last = -1.0; var lastD = 0.0
            for (i in w.pts.indices) {
                if (!at(w.pts[i], last)) { last = -1.0; continue }
                val off = hit[0]; val d = hit[1]
                if (last >= 0) {
                    val run = off - last; val real = Geo.dist(w.pts[i - 1], w.pts[i])
                    // (a road that only crosses moves hardly at all along the route)
                    if (Math.abs(run) > real * 0.6 && Math.abs(run) < real * 1.5 + 10 && !(oneway && run < 0)) {
                        val v = if (run > 0) ahead else back; val near = (d + lastD) / 2
                        val i0 = ((minOf(last, off) - from) / CELL).toInt().coerceAtLeast(0); val i1 = Math.ceil((maxOf(last, off) - from) / CELL).toInt().coerceAtMost(n)
                        // (on the same line the one with a limit counts)
                        for (c in i0 until i1) if (near < far[c] - 0.5 || (v > 0 && ms[c] == 0.0 && near < far[c] + 3)) { far[c] = near; ms[c] = v }
                    }
                }
                last = off; lastD = d
            }
        }
        val out = ArrayList<LimitSec>(); var i = 0
        while (i < n) {
            var j = i; while (j + 1 < n && ms[j + 1] == ms[i]) j++
            if (ms[i] > 0) out += LimitSec(from + i * CELL, minOf(to, from + (j + 1) * CELL), ms[i])
            i = j + 1
        }
        return join(out)
    }

    /** Small holes (up to 40 m) between two stretches are closed, and the same limit going on is one stretch. */
    private fun join(l: List<LimitSec>): List<LimitSec> {
        val out = ArrayList<LimitSec>()
        for (s in l) {
            val p = out.lastOrNull()
            if (p != null && s.off - p.end <= 40.0 && Math.abs(p.ms - s.ms) < 0.3) out[out.size - 1] = LimitSec(p.off, s.end, p.ms)
            else if (p != null && s.off > p.end && s.off - p.end <= 40.0) { out[out.size - 1] = LimitSec(p.off, s.off, p.ms); out += s }
            else out += s
        }
        return out
    }

    /** [old] with [new], which was asked for from [from] on. */
    fun add(old: List<LimitSec>, new: List<LimitSec>, from: Double): List<LimitSec> =
        join(old.mapNotNull { if (it.off >= from) null else if (it.end > from) LimitSec(it.off, from, it.ms) else it } + new)
}
