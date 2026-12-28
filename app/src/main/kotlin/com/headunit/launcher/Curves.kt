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

    /** The road from [at] on for [metres], turned so that it leaves straight up: x, y, x, y... in metres. */
    fun ahead(c: Course, at: Double, metres: Double = 320.0): FloatArray {
        val last = c.x.size - 1; val a = (at / STEP).toInt().coerceIn(0, max(0, last)); val n = min((metres / STEP).toInt(), last - a)
        if (n < 4) return floatArrayOf(0f, 0f, 0f, 30f, 0f, 60f)
        val hx = c.x[a + 2] - c.x[a]; val hy = c.y[a + 2] - c.y[a]; val h = kotlin.math.hypot(hx, hy)
        if (h < 1f) return floatArrayOf(0f, 0f, 0f, 30f, 0f, 60f)
        val co = hy / h; val si = hx / h; val out = FloatArray((n + 1) * 2)
        for (i in 0..n) { val e = c.x[a + i] - c.x[a]; val u = c.y[a + i] - c.y[a]; out[i * 2] = e * co - u * si; out[i * 2 + 1] = e * si + u * co }
        return out
    }

    /** Whether the road of [ahead] is as good as straight: it never strays far from the line between its ends. */
    fun straight(s: FloatArray): Boolean {
        val n = s.size / 2; val ex = s[n * 2 - 2] - s[0]; val ey = s[n * 2 - 1] - s[1]; val l = kotlin.math.hypot(ex, ey).coerceAtLeast(1f); var off = 0f
        for (i in 0 until n) off = max(off, kotlin.math.abs((s[i * 2] - s[0]) * ey - (s[i * 2 + 1] - s[1]) * ex) / l)
        return off < l * 0.045f
    }

    /** Where a road's shape goes on the display (104 square): [k] units to the metre, its zero at [x], [y] (up is less). */
    class Fit(val k: Float, val x: Float, val y: Float)

    /**
     * As large as it can be drawn as an arrow with a line [lw] wide without touching the ring ([r] units from the middle at most) or
     * the figures under it ([floor]).
     */
    fun fit(s: FloatArray, lw: Float, r: Float = 37f, floor: Float = 58f): Fit {
        val n = s.size / 2; var x0 = 1e9f; var x1 = -1e9f; var y0 = 1e9f; var y1 = -1e9f
        for (i in 0 until n) { x0 = min(x0, s[i * 2]); x1 = max(x1, s[i * 2]); y0 = min(y0, s[i * 2 + 1]); y1 = max(y1, s[i * 2 + 1]) }
        val head = lw * 1.32f; val pad = lw / 2 + 1f
        var k = min(46f / max(x1 - x0, 1f), (floor - 52f + r - head - pad) / max(y1 - y0, 1f)); var best = Fit(k, 52f, floor)
        repeat(60) {
            // the way it leaves, over its last few units, as it's drawn
            var j = n - 2; while (j > 0 && kotlin.math.hypot(s[n * 2 - 2] - s[j * 2], s[n * 2 - 1] - s[j * 2 + 1]) * k < 5f) j--
            val dx = s[n * 2 - 2] - s[j * 2]; val dy = s[n * 2 - 1] - s[j * 2 + 1]; val dl = kotlin.math.hypot(dx, dy).coerceAtLeast(0.01f); val hx = dx / dl; val hy = -dy / dl
            val tx = s[n * 2 - 2] * k + hx * head; val ty = -s[n * 2 - 1] * k + hy * head
            // (the tip may be the lowest, highest or widest point)
            val low = max(-y0 * k, ty); val high = min(-y1 * k, ty); val left = min(x0 * k, tx); val right = max(x1 * k, tx)
            val cx = 52f - (left + right) / 2
            for (up in 0..6) {
                val cy = floor - pad - low - up * 1.5f
                if (cy + high - pad < 52f - r) break
                var ok = kotlin.math.hypot(cx + tx - 52f, cy + ty - 52f) + 1.5f <= r
                if (ok) for (side in intArrayOf(-1, 1)) { val px = s[n * 2 - 2] * k - side * hy * head; val py = -s[n * 2 - 1] * k + side * hx * head; if (kotlin.math.hypot(cx + px - 52f, cy + py - 52f) + 1.5f > r || cy + py + 1.5f > floor) ok = false }
                var i = 0
                while (ok && i < n) { if (kotlin.math.hypot(cx + s[i * 2] * k - 52f, cy - s[i * 2 + 1] * k - 52f) + pad > r) ok = false; i++ }
                if (ok) return Fit(k, cx, cy)
            }
            best = Fit(k, cx, floor - pad - low); k *= 0.95f
        }
        return best
    }

    private fun at(r: Route, d: Double): LL {
        val c = r.cum; var lo = 0; var hi = c.size - 1
        while (lo < hi - 1) { val m = (lo + hi) ushr 1; if (c[m] <= d) lo = m else hi = m }
        val seg = (c[hi] - c[lo]).takeIf { it > 0 } ?: 1.0; val t = ((d - c[lo]) / seg).coerceIn(0.0, 1.0)
        return LL(r.pts[lo].lat + (r.pts[hi].lat - r.pts[lo].lat) * t, r.pts[lo].lon + (r.pts[hi].lon - r.pts[lo].lon) * t)
    }
}
