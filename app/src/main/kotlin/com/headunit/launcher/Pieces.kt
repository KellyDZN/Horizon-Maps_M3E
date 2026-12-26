package com.headunit.launcher

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/**
 * One stretch of a route that can be driven another way: [route] is the whole trip with only that stretch changed. It leaves the
 * route at [from] and joins it again at [to] (metres along it), which is [altFrom] to [altTo] on its own line. [skip]: the points it
 * was found by keeping off, [secs] how much longer it takes, [joy] its points for driving fun, [where] 0 near the start, 1 in the middle, 2 near the end.
 */
class Piece(val route: Route, val from: Double, val to: Double, val altFrom: Double, val altTo: Double, val skip: List<LL>, val secs: Double, val joy: Double, val where: Int) {
    @Volatile var name: String = ""
    val minutes: Int get() = Math.round(secs / 60.0).toInt()
}

/** The stretches offered for [base], and the ones of them in use now. */
class PieceSet(val base: Route, val list: List<Piece>, val on: Set<Piece> = emptySet())

/**
 * Swapping a stretch: other ways for just a part of the route, near its start, in its middle and near its end. The trip is asked for
 * again keeping off one spot out in the open there, so the way round is a proper other road and not the next street; what comes back
 * is held against the route to see where the two part and meet.
 */
object Pieces {
    /** The spots to keep off, up to [count], on [r] from [start] metres on: out on the open road, never on a motorway or near an end or a stop. */
    fun spots(r: Route, count: Int, start: Double = 0.0, stops: List<LL> = emptyList()): List<Pair<Int, LL>> {
        val left = r.len - start
        if (left < 5_000.0 || r.parts.isEmpty()) return emptyList()
        val zone = min(left / 3.0, 25_000.0)
        val all = listOf(0 to start, 1 to start + (left - zone) / 2, 2 to r.len - zone)
        val zones = when (count) { 1 -> listOf(all[2]); 2 -> listOf(all[0], all[2]); else -> all }
        return zones.mapNotNull { (n, a) ->
            val lo = max(a, start + 800.0); val hi = min(a + zone, r.len - 800.0); val mid = (lo + hi) / 2
            r.parts.filter { it.kind == RoadPart.LAND }.mapNotNull { p ->
                val x = max(p.from, lo); val y = min(p.to, hi)
                if (y - x < 300.0) null else (x + y) / 2 to min(y - x, 3_000.0) - 0.25 * abs((x + y) / 2 - mid)
            }.sortedByDescending { it.second }.map { FunRoutes.point(r, it.first) }.firstOrNull { p -> stops.none { Geo.dist(it, p) < 900.0 } }?.let { n to it }
        }
    }

    /** Where points lie along a route: a grid of its line, so a long one is looked up at once rather than searched through. */
    class Line(val r: Route) {
        private val kx = 111_195.0 * cos(Geo.rad(r.pts[0].lat)); private val ky = 111_195.0
        private val step = 25.0
        private val n = (r.len / step).toInt().coerceIn(1, 60_000)
        private val xs = DoubleArray(n + 1); private val ys = DoubleArray(n + 1)
        private val cells = HashMap<Long, IntArray>(n * 2)
        private fun key(a: Long, b: Long) = a * 10_000_019L + b
        init {
            var i = 0
            for (q in 0..n) {
                val d = r.len * q / n
                while (i < r.cum.size - 2 && r.cum[i + 1] < d) i++
                val s = r.cum[i + 1] - r.cum[i]; val f = if (s > 0) ((d - r.cum[i]) / s).coerceIn(0.0, 1.0) else 0.0
                val a = r.pts[i]; val b = r.pts[i + 1]
                xs[q] = (a.lon + (b.lon - a.lon) * f) * kx; ys[q] = (a.lat + (b.lat - a.lat) * f) * ky
                val k = key(floor(xs[q] / CELL).toLong(), floor(ys[q] / CELL).toLong())
                cells[k] = (cells[k] ?: IntArray(0)) + q
            }
        }
        /** Metres along the route of the spot nearest [p], from [after] on; -1 when the route isn't within [NEAR] metres. */
        fun at(p: LL, after: Double): Double {
            val x = p.lon * kx; val y = p.lat * ky
            val cx = floor(x / CELL).toLong(); val cy = floor(y / CELL).toLong()
            var best = NEAR * NEAR; var hit = -1.0
            for (i in -1..1) for (j in -1..1) for (q in cells[key(cx + i, cy + j)] ?: continue) {
                val d = r.len * q / n
                if (d < after - 150.0) continue
                val e = (xs[q] - x) * (xs[q] - x) + (ys[q] - y) * (ys[q] - y)
                if (e < best) { best = e; hit = d }
            }
            return hit
        }
        private companion object { const val CELL = 60.0; const val NEAR = 45.0 }
    }

    /** Where [alt] leaves the line and joins it again: (left at, joined at) on it, then the same on [alt]. Null unless that's just once. */
    fun apart(line: Line, alt: Route, start: Double = 0.0): DoubleArray? {
        val n = (alt.len / 40.0).toInt()
        if (n < 10) return null
        var after = start; var lastAlt = 0.0
        val runs = ArrayList<DoubleArray>()
        var cur: DoubleArray? = null
        for (q in 0..n) {
            val d = alt.len * q / n
            val m = line.at(FunRoutes.point(alt, d), after)
            if (m < 0) { if (cur == null) cur = doubleArrayOf(after, after, lastAlt, d) else cur[3] = d; continue }
            cur?.let { c -> c[1] = m; c[3] = d; runs += c; cur = null }
            after = max(after, m); lastAlt = d
        }
        // (it never joins again: another way in to the destination)
        cur?.let { c -> c[1] = line.r.len; c[3] = alt.len; runs += c }
        // ways apart for a moment (the two sides of a dual carriageway) don't count, and ones close together are one
        val real = ArrayList<DoubleArray>()
        for (c in runs) {
            if (c[3] - c[2] < 250.0 && c[1] - c[0] < 400.0) continue
            val l = real.lastOrNull()
            if (l != null && c[2] - l[3] < 900.0) { l[1] = c[1]; l[3] = c[3] } else real += c
        }
        return real.singleOrNull()
    }

    /** [r] from [a] to [b] metres as a route of its own, for its points. */
    fun cut(r: Route, a: Double, b: Double): Route {
        val i = r.cum.indexOfFirst { it >= a }.coerceAtLeast(0); val j = r.cum.indexOfLast { it <= b }.coerceIn(i, r.pts.size - 1)
        val o = r.cum[i]
        val c = Route(r.pts.subList(i, j + 1).toList(), DoubleArray(j - i + 1) { r.cum[i + it] - o }, emptyList(), r.cum[j] - o, 0.0, 0.0)
        c.parts = r.parts.mapNotNull { p -> val x = max(p.from - o, 0.0); val y = min(p.to - o, c.len); if (y > x) RoadPart(x, y, p.kind, p.small, p.slow) else null }
        return c
    }

    /** [alt] as a stretch of [line]'s route, or null when it isn't one worth offering. [left]: the seconds the route itself still takes from [start]. */
    fun of(line: Line, alt: Route, skip: List<LL>, where: Int, left: Double, most: Double, taste: FunTaste, nicer: Boolean, start: Double = 0.0): Piece? {
        val c = apart(line, alt, start) ?: return null
        val own = c[1] - c[0]; val other = c[3] - c[2]
        if (other < 900.0 || own < 500.0 || own > 0.7 * (line.r.len - start)) return null
        val secs = alt.time - left
        if (secs > most) return null
        if (FunRoutes.retraced(alt) > FunRoutes.retraced(line.r) + 200.0) return null
        val joy = FunRoutes.score(cut(alt, c[2], c[3]), taste)
        if (nicer && joy < FunRoutes.score(cut(line.r, c[0], c[1]), taste) + 0.5) return null
        val m = ((c[0] + c[1]) / 2 - start) / (line.r.len - start)
        return Piece(alt, c[0], c[1], c[2], c[3], skip, secs, joy, if (m < 0.34) 0 else if (m > 0.66) 2 else 1)
    }

    /** Without the ones that change the same stretch as another (the quicker of the two stays), in the order they come. */
    fun tidy(l: List<Piece>): List<Piece> {
        val out = ArrayList<Piece>()
        for (p in l.sortedBy { it.secs - 20 * it.joy }) if (out.none { min(it.to, p.to) - max(it.from, p.from) > 0.0 }) out += p
        return out.sortedBy { it.from }
    }
}
