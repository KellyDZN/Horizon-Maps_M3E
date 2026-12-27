package com.headunit.launcher

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** A stretch of a route by the kind of road: [LAND] (open country road), [TOWN] or [MOTORWAY]; [small]: narrower than a main road; [slow]: a 30 zone. */
class RoadPart(val from: Double, val to: Double, val kind: Int, val small: Boolean = false, val slow: Boolean = false) {
    val len: Double get() = to - from
    companion object { const val LAND = 0; const val TOWN = 1; const val MOTORWAY = 2 }
}

/** What the driver likes: how much towns count against a route ("little", "medium", "strong"), and whether small winding roads count more. */
class FunTaste(val towns: String = "strong", val small: Boolean = true, val long: Boolean = true)

/**
 * Scenic country roads: how much fun a route is to drive (0 to 10), and the search for one that keeps out of long towns. A route
 * loses points for its metres in towns (a long way through one far more than a short village, a 30 zone most) and gains them for
 * open country road, bends and small roads. The search leaves out the middle of each long town on the quickest route and asks for
 * the way round, so motorways stay as they are and only the part with the towns changes.
 */
object FunRoutes {
    /** One junction of the route: where along it, the road's class after it, a motorway, in a built-up area (null = not said). */
    class Node(val at: Double, val cls: String, val motorway: Boolean, val urban: Boolean?)

    private fun smallRoad(cls: String) = cls.startsWith("tertiary") || cls == "street" || cls == "street_limited" || cls == "service" || cls == "track"

    private val big = Regex("^(B|N|RN|SS|DN|DK|A|E|I|US|M)[ -]?\\d", RegexOption.IGNORE_CASE)
    private val small = Regex("^(K|C|D|CR|SP|GC|VC)[ -]?\\d", RegexOption.IGNORE_CASE)

    /** The class of a road from its number and name, for a route that comes without one. */
    fun guess(ref: String, name: String): String {
        val r = ref.substringBefore(';').trim()
        return if (big.containsMatchIn(r)) "primary" else if (small.containsMatchIn(r)) "tertiary" else if (r.isNotEmpty()) "secondary"
            else if (name.isNotBlank()) "street" else "tertiary"
    }

    /** The stretches of a route [len] metres long, from its junctions and its speed limits. Empty when the kind of road isn't known. */
    fun parts(len: Double, nodes: List<Node>, limits: List<LimitSec>): List<RoadPart> {
        if (len <= 0.0 || nodes.none { it.cls.isNotEmpty() || it.motorway }) return emptyList()
        val ns = nodes.sortedBy { it.at }
        // cut wherever the road or the limit changes
        val cuts = java.util.TreeSet<Double>()
        cuts += 0.0; cuts += len
        for (n in ns) if (n.at > 0.0 && n.at < len) cuts += n.at
        for (l in limits) { if (l.off > 0.0 && l.off < len) cuts += l.off; if (l.end > 0.0 && l.end < len) cuts += l.end }
        val at = cuts.toList()
        val raw = ArrayList<RoadPart>(at.size)
        var ni = 0; var li = 0
        for (i in 0 until at.size - 1) {
            val a = at[i]; val b = at[i + 1]
            if (b - a < 0.5) continue
            val m = (a + b) / 2
            while (ni + 1 < ns.size && ns[ni + 1].at <= m) ni++
            while (li < limits.size && limits[li].end <= m) li++
            val n = ns[ni]
            val lim = limits.getOrNull(li)?.takeIf { it.off <= m }?.ms ?: 0.0
            val small = smallRoad(n.cls)
            val kind = when {
                n.motorway -> RoadPart.MOTORWAY
                lim > 0.0 -> if (lim <= 14.2) RoadPart.TOWN else RoadPart.LAND
                n.urban != null -> if (n.urban) RoadPart.TOWN else RoadPart.LAND
                // (nothing said: a residential street is in a town, anything bigger is taken as open road)
                else -> if (n.cls == "street" || n.cls == "street_limited" || n.cls == "service") RoadPart.TOWN else RoadPart.LAND
            }
            raw += RoadPart(a, b, kind, small, lim > 0.0 && lim <= 9.0)
        }
        // a gap of open road under 150 m inside a town is still the town; a town under 80 m (a roundabout, a crossing with a limit) isn't one
        val kinds = IntArray(raw.size) { raw[it].kind }
        fun smooth(kind: Int, under: Double, into: Int, ends: Boolean) {
            var i = 0
            while (i < raw.size) {
                if (kinds[i] != kind) { i++; continue }
                var j = i
                while (j + 1 < raw.size && kinds[j + 1] == kind) j++
                val inside = i > 0 && j < raw.size - 1 && kinds[i - 1] == into && kinds[j + 1] == into
                if (raw[j].to - raw[i].from < under && (inside || ends)) for (k in i..j) kinds[k] = into
                i = j + 1
            }
        }
        smooth(RoadPart.LAND, 150.0, RoadPart.TOWN, false)
        smooth(RoadPart.TOWN, 80.0, RoadPart.LAND, true)
        val out = ArrayList<RoadPart>()
        for (i in raw.indices) {
            val r = raw[i]; val p = out.lastOrNull()
            if (p != null && p.kind == kinds[i] && p.small == r.small && p.slow == r.slow) out[out.size - 1] = RoadPart(p.from, r.to, p.kind, p.small, p.slow)
            else out += RoadPart(r.from, r.to, kinds[i], r.small, r.slow)
        }
        return out
    }

    /** The towns: joined-up stretches of town, as (from, to). */
    fun towns(parts: List<RoadPart>): List<Pair<Double, Double>> {
        val out = ArrayList<Pair<Double, Double>>()
        for (p in parts) {
            if (p.kind != RoadPart.TOWN) continue
            val l = out.lastOrNull()
            if (l != null && p.from - l.second < 1.0) out[out.size - 1] = l.first to p.to else out += p.from to p.to
        }
        return out
    }

    /** Points for driving fun, 0 to 10; -1 when the kinds of road aren't known. */
    fun score(r: Route, taste: FunTaste): Double {
        val parts = r.parts
        if (parts.isEmpty() || r.len < 100.0) return -1.0
        val bends = bendiness(r)
        var good = 0.0; var land = 0.0; var moto = 0.0
        for (p in parts) when (p.kind) {
            RoadPart.LAND -> {
                land += p.len
                val per = bends(p.from, p.to)
                good += p.len * (0.58 + (if (p.small) (if (taste.small) 0.2 else 0.06) else 0.0) + 0.32 * min(1.0, per / 260.0))
            }
            RoadPart.MOTORWAY -> moto += p.len
        }
        var bad = 0.0; var town = 0.0
        val k = when (taste.towns) { "little" -> 0.2; "medium" -> 0.38; else -> 0.6 }
        for ((a, b) in towns(parts)) {
            val l = b - a
            town += l
            val slow = parts.sumOf { p -> if (p.kind == RoadPart.TOWN && p.slow) max(0.0, min(p.to, b) - max(p.from, a)) else 0.0 }
            bad += (l + 0.5 * slow) * k * (if (l <= 400.0) 0.4 else if (l <= 1000.0) 0.8 else if (l <= 2000.0) 1.2 else 1.6)
        }
        // (a long motorway would hide everything else: it counts as at most half as long as the rest)
        val m = min(moto, max(1000.0, (land + town) * 0.5))
        val all = land + town + m
        if (all <= 0.0) return -1.0
        return (10.0 * (good + m * 0.3 - bad) / all).coerceIn(0.0, 10.0)
    }

    /** How much the road turns (degrees per km) between two distances along [r]. */
    private fun bendiness(r: Route): (Double, Double) -> Double {
        val n = min(40_000, (r.len / 30.0).toInt())
        if (n < 3 || r.pts.size < 3) return { _, _ -> 0.0 }
        val step = r.len / n
        val sum = DoubleArray(n + 1)
        var i = 0
        fun at(d: Double): LL {
            while (i < r.cum.size - 2 && r.cum[i + 1] < d) i++
            val a = r.pts[i]; val b = r.pts[i + 1]
            val s = r.cum[i + 1] - r.cum[i]
            val f = if (s > 0) ((d - r.cum[i]) / s).coerceIn(0.0, 1.0) else 0.0
            return LL(a.lat + (b.lat - a.lat) * f, a.lon + (b.lon - a.lon) * f)
        }
        var p = at(0.0); var h = Double.NaN
        for (q in 1..n) {
            val x = at(q * step)
            val g = Geo.bearing(p, x)
            // (a turn at a junction isn't a bend: at most 45 degrees in one go)
            val t = if (h.isNaN()) 0.0 else abs(((g - h + 540.0) % 360.0) - 180.0)
            sum[q] = sum[q - 1] + (if (t < 3.0) 0.0 else min(45.0, t))
            p = x; h = g
        }
        return { a, b ->
            val x = (a / step).toInt().coerceIn(0, n); val y = (b / step).toInt().coerceIn(x, n)
            if (b - a < 100.0) 0.0 else (sum[y] - sum[x]) / ((b - a) / 1000.0)
        }
    }

    /** Point on [r] at [m] metres. */
    internal fun point(r: Route, m: Double): LL {
        var i = java.util.Arrays.binarySearch(r.cum, m)
        if (i < 0) i = -i - 1
        return r.pts[i.coerceIn(0, r.pts.size - 1)]
    }

    /**
     * Where to keep off: points in the middle of each long town on [r], the longest first, one list for each town. Not the town you
     * set off from or go to, nor one with a stop in it ([stops]).
     */
    fun keepOff(r: Route, taste: FunTaste, stops: List<LL> = emptyList()): List<List<LL>> {
        val least = when (taste.towns) { "little" -> 1800.0; "medium" -> 1100.0; else -> 650.0 }
        return towns(r.parts).filter { (a, b) -> b - a >= least && a > 300.0 && b < r.len - 300.0 }.sortedByDescending { it.second - it.first }.mapNotNull { (a, b) ->
            val n = ((b - a) / 900.0).toInt().coerceIn(1, 3)
            val pts = (1..n).map { point(r, a + (b - a) * it / (n + 1)) }
            pts.takeIf { l -> l.none { p -> stops.any { Geo.dist(it, p) < 900.0 } } }
        }
    }

    /** Whether [r] goes past one of [points] (within 60 m). */
    fun passes(r: Route, points: List<LL>): Boolean = points.any { near(r, it, 60.0) }

    /** Whether the line of [r] comes within [m] metres of [p] (measured on the flat, which is plenty for so short a way). */
    fun near(r: Route, p: LL, m: Double): Boolean {
        val ky = 111_195.0; val kx = ky * cos(Geo.rad(p.lat)); val mm = m * m
        for (i in 0 until r.pts.size - 1) {
            val ax = (r.pts[i].lon - p.lon) * kx; val ay = (r.pts[i].lat - p.lat) * ky
            val bx = (r.pts[i + 1].lon - p.lon) * kx; val by = (r.pts[i + 1].lat - p.lat) * ky
            val dx = bx - ax; val dy = by - ay; val l = dx * dx + dy * dy
            val f = if (l > 0) (-(ax * dx + ay * dy) / l).coerceIn(0.0, 1.0) else 0.0
            val x = ax + f * dx; val y = ay + f * dy
            if (x * x + y * y < mm) return true
        }
        return false
    }

    /** Metres of [r] driven over road it has been on before (up a road and back down it to get round somewhere). */
    fun retraced(r: Route): Double {
        val n = min(20_000, (r.len / 40.0).toInt())
        if (n < 10) return 0.0
        val step = r.len / n
        val kx = 111_195.0 * cos(Geo.rad(r.pts[0].lat))
        val seen = HashMap<Long, Int>(n * 2)
        var back = 0
        for (q in 0..n) {
            val p = point(r, q * step)
            val key = floor(p.lon * kx / 45.0).toLong() * 10_000_019L + floor(p.lat * 111_195.0 / 45.0).toLong()
            val was = seen[key]
            if (was == null) seen[key] = q else if ((q - was) * step > 500.0) back++
        }
        return back * step
    }

    /** What a route is worth: its points, less a little for each minute it takes longer than [quickest]. */
    private fun worth(r: Route, quickest: Double) = r.joy - 0.08 * max(0.0, (r.time - quickest) / 60.0)

    /**
     * The best route for driving fun among [rs]: at most [extra] seconds longer than the quickest, and clearly nicer than it.
     * Null when the quickest is as nice as any.
     */
    fun pick(rs: List<Route>, extra: Double): Route? {
        val known = rs.filter { it.joy >= 0.0 }
        val fast = known.minByOrNull { it.time } ?: return null
        val spare = retraced(fast) + 300.0
        val best = known.filter { it !== fast && it.time <= fast.time + extra && retraced(it) <= spare }.maxByOrNull { worth(it, fast.time) } ?: return null
        return best.takeIf { worth(it, fast.time) >= fast.joy + 0.6 }
    }

    /**
     * Looks for nicer routes than [base] (the ones already found): [ask] plans the trip again keeping off the points given. At most
     * three requests. Returns everything found, [base] first, all with their points.
     */
    fun search(base: List<Route>, taste: FunTaste, extra: Double, stops: List<LL>, more: () -> Boolean = { true }, ask: (List<LL>) -> List<Route>): List<Route> {
        val fast = base.filter { it.joy >= 0.0 }.minByOrNull { it.time } ?: return base
        if (fast.len > 80_000.0 && !taste.long) return base
        val all = ArrayList(base)
        var off = keepOff(fast, taste, stops).take(8)
        if (off.isEmpty()) return base
        val tried = HashSet<List<LL>>()
        var best = pick(all, extra)
        var full = off
        var turn = 0
        while (turn < 3 && more()) {
            val pts = off.flatten().take(20)
            if (pts.isEmpty() || !tried.add(pts)) break
            turn++
            val got = ask(pts)
            for (r in got) r.joy = score(r, taste)
            all += got
            val now = pick(all, extra)
            val better = now != null && now !== best && got.any { it === now }
            best = now ?: best
            if (better) {
                // nicer: the towns the new way still has go too
                val add = keepOff(now!!, taste, stops).filter { t -> t.any { p -> pts.none { Geo.dist(it, p) < 400.0 } } }
                if (add.isEmpty()) break
                full = (off + add).take(10); off = full
            } else {
                // too long a way round: only the towns near the start, then only those near the end, or on a short trip only the longest
                val left = if (fast.len > 80_000.0) full.partition { Geo.dist(it[0], fast.pts.first()) < Geo.dist(it[0], fast.pts.last()) }.let { (a, b) -> listOf(a, b) }
                    else listOf(full.take(1), full.drop(1).take(1))
                off = left.firstOrNull { it.isNotEmpty() && it.flatten().take(20) !in tried } ?: break
            }
        }
        return all
    }

    /** The route as [n] equal pieces joined into runs of one kind, for the coloured strip: (kind, share of the length). A short village still shows. */
    fun strip(parts: List<RoadPart>, len: Double, n: Int = 48): List<Pair<Int, Float>> {
        if (parts.isEmpty() || len <= 0.0) return emptyList()
        val step = len / n
        val out = ArrayList<Pair<Int, Float>>()
        var first = 0
        for (i in 0 until n) {
            val a = i * step; val b = a + step
            val sum = DoubleArray(3)
            while (first < parts.size - 1 && parts[first].to <= a) first++
            var j = first
            while (j < parts.size && parts[j].from < b) { val p = parts[j]; sum[p.kind] += max(0.0, min(p.to, b) - max(p.from, a)) * (if (p.kind == RoadPart.TOWN) 1.6 else 1.0); j++ }
            val k = sum.indices.maxByOrNull { sum[it] } ?: 0
            val l = out.lastOrNull()
            if (l != null && l.first == k) out[out.size - 1] = k to l.second + 1f / n else out += k to 1f / n
        }
        return out
    }
}
