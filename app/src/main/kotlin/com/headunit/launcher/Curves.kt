package com.headunit.launcher

import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min

/**
 * The curves of a route for the curve display: how tight each one is, a comfortable speed through it and its exact shape, taken from
 * the route itself ([Bends], with gentler ones too). Two right after each other that swing the other way are one (an S).
 */
object Curves {
    const val EASY = 0; const val MIDDLE = 1; const val TIGHT = 2; const val HAIRPIN = 3
    /** The road's points for the course ahead are this far apart (m). */
    const val STEP = 10.0

    /** From [start] to [end] metres along the route; [mps] a comfortable speed; [shape]: x, y, x, y... in metres, coming from below. */
    class Curve(val start: Double, val end: Double, val mps: Double, val level: Int, val right: Boolean, val s: Boolean, val shape: FloatArray)
    /** A whole route: its curves, and its road as x and y (m) every [STEP] metres. */
    class Course(val curves: List<Curve>, val x: FloatArray, val y: FloatArray)

    fun level(mps: Double, turn: Double): Int { val k = mps * 3.6
        return if (turn >= 150.0 && k < 50.0 || k < 32.0) HAIRPIN else if (k < 57.0) TIGHT else if (k < 74.0) MIDDLE else EASY }

    fun of(r: Route): Course {
        val n = (r.len / STEP).toInt()
        if (r.pts.size < 3 || n < 10 || n > 200_000) return Course(emptyList(), FloatArray(0), FloatArray(0))
        val x = FloatArray(n + 1); val y = FloatArray(n + 1)
        var px = 0.0; var py = 0.0; var last = at(r, 0.0)
        for (i in 1..n) { val p = at(r, i * STEP); px += (p.lon - last.lon) * 111_320 * cos(Math.toRadians(p.lat)); py += (p.lat - last.lat) * 110_540; x[i] = px.toFloat(); y[i] = py.toFloat(); last = p }
        val bends = Bends.find(r, 210.0, 20.0)
        val out = ArrayList<Curve>(); var i = 0
        while (i < bends.size) {
            val a = bends[i]; val b = bends.getOrNull(i + 1)?.takeIf { it.right != a.right && it.start - a.end < 45.0 && it.end - a.start < 420.0 }
            val end = b?.end ?: a.end; val mps = min(a.mps, b?.mps ?: 99.0); val turn = max(a.turn, b?.turn ?: 0.0)
            out += Curve(a.start, end, mps, level(mps, turn), a.right, b != null, shape(r, a.start, end))
            i += if (b != null) 2 else 1
        }
        return Course(out, x, y)
    }

    /** The road through a curve with a little of it before and after, turned so that it comes from straight below. */
    private fun shape(r: Route, start: Double, end: Double): FloatArray {
        val lead = ((end - start) * 0.3).coerceIn(12.0, 45.0)
        val from = max(0.0, start - lead); val to = min(r.len, end + lead); val n = ((to - from) / 4.0).toInt().coerceIn(8, 60)
        val o = at(r, from); val h = Math.toRadians(Geo.bearing(o, at(r, min(r.len, from + lead * 0.8)))); val k = cos(Math.toRadians(o.lat))
        val out = FloatArray((n + 1) * 2)
        for (i in 0..n) { val p = at(r, from + (to - from) * i / n); val e = (p.lon - o.lon) * 111_320 * k; val u = (p.lat - o.lat) * 110_540
            out[i * 2] = (e * cos(h) - u * Math.sin(h)).toFloat(); out[i * 2 + 1] = (e * Math.sin(h) + u * cos(h)).toFloat() }
        return out
    }

    /** The one you're in or coming to. */
    fun next(l: List<Curve>, at: Double): Curve? { var lo = 0; var hi = l.size
        while (lo < hi) { val m = (lo + hi) ushr 1; if (l[m].end < at) lo = m + 1 else hi = m }
        return l.getOrNull(lo) }

    private fun at(r: Route, d: Double): LL {
        val c = r.cum; var lo = 0; var hi = c.size - 1
        while (lo < hi - 1) { val m = (lo + hi) ushr 1; if (c[m] <= d) lo = m else hi = m }
        val seg = (c[hi] - c[lo]).takeIf { it > 0 } ?: 1.0; val t = ((d - c[lo]) / seg).coerceIn(0.0, 1.0)
        return LL(r.pts[lo].lat + (r.pts[hi].lat - r.pts[lo].lat) * t, r.pts[lo].lon + (r.pts[hi].lon - r.pts[lo].lon) * t)
    }
}
