package com.headunit.launcher

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/** A time the car stood on a drive: at point [at], [from] seconds after setting off, for [secs]. A break: over two minutes, by choice. */
class DriveHalt(val at: Int, val from: Int, val secs: Int, val rest: Boolean)

/**
 * A drive as it was recorded: the road, and at each point the seconds since setting off (breaks included), the speed (km/h) and the
 * balance against the plan so far (tenths of a second, above 0: gained; [NONE] while there was no route).
 */
class DriveData(val start: Long, val pts: List<LL>, val t: IntArray, val v: IntArray, val b: IntArray, val halts: List<DriveHalt>,
                /** The average speed the route was planned at (m/s, 0: driven without a route), and the time planned (s). */
                val plan: Double, val planned: Double, val metres: Double, val moving: Double, val top: Double,
                /** What the display said at the end while driving: how far the arrival had moved (s), traffic included; null when it wasn't kept. */
                val live: Int? = null) {
    val secs: Int get() = t.lastOrNull() ?: 0
    val rest: Int get() = halts.filter { it.rest }.sumOf { it.secs }
    val stood: Int get() = halts.filter { !it.rest }.sumOf { it.secs }
    /** The time spent driving: breaks left out, waiting at lights not. */
    val drive: Int get() = max(0, secs - rest)
    val avg: Double get() = if (moving > 0) metres / moving else 0.0
    val hasPlan: Boolean get() = b.any { it != NONE }
    companion object { const val NONE = Int.MIN_VALUE }
}

/** What a drive's page shows, worked out from its points. */
object DriveMath {
    const val PIECES = 12

    /** Metres from the start to each point. */
    fun along(d: DriveData): DoubleArray {
        val o = DoubleArray(d.pts.size)
        for (i in 1 until o.size) o[i] = o[i - 1] + Geo.dist(d.pts[i - 1], d.pts[i])
        return o
    }

    /** The speed on the way from point [i] to the next (km/h). */
    fun speed(d: DriveData, i: Int): Double = (d.v[i] + d.v[min(i + 1, d.v.size - 1)]) / 2.0

    /** How far (m) and how long (s) in each step of ten km/h or mph ([k]: from km/h). The last step takes everything faster. */
    fun steps(d: DriveData, along: DoubleArray, k: Double, n: Int = 26): Pair<DoubleArray, DoubleArray> {
        val m = DoubleArray(n); val s = DoubleArray(n)
        val rests = HashMap<Int, Int>(); for (h in d.halts) if (h.rest) rests[h.at] = (rests[h.at] ?: 0) + h.secs
        for (i in 0 until d.pts.size - 1) {
            val q = (speed(d, i) * k / 10.0).toInt().coerceIn(0, n - 1)
            m[q] += along[i + 1] - along[i]
            s[q] += max(0, d.t[i + 1] - d.t[i] - (rests[i] ?: 0)).toDouble()
        }
        return m to s
    }

    /** The minutes gained (above 0) or lost in each of the twelve equal pieces of the drive (s), or empty without a route. */
    fun pieces(d: DriveData, along: DoubleArray): DoubleArray {
        if (!d.hasPlan || along.isEmpty() || along.last() < 100.0) return DoubleArray(0)
        val out = DoubleArray(PIECES)
        val first = d.b.first { it != DriveData.NONE }
        var last = first; var i = 0
        for (p in 0 until PIECES) {
            val end = along.last() * (p + 1) / PIECES
            var now = last
            while (i < along.size && (along[i] <= end || p == PIECES - 1)) { if (d.b[i] != DriveData.NONE) now = d.b[i]; i++ }
            out[p] = (now - last) / 10.0
            last = now
        }
        return out
    }

    /** The time each of the twelve pieces took (s), breaks left out. */
    fun took(d: DriveData, along: DoubleArray): DoubleArray {
        val out = DoubleArray(PIECES)
        if (along.isEmpty() || along.last() <= 0.0) return out
        val rests = HashMap<Int, Int>(); for (h in d.halts) if (h.rest) rests[h.at] = (rests[h.at] ?: 0) + h.secs
        val each = along.last() / PIECES
        for (i in 0 until along.size - 1) {
            val s = max(0, d.t[i + 1] - d.t[i] - (rests[i] ?: 0)).toDouble()
            val a = along[i]; val b = along[i + 1]
            if (b - a <= 0.0) { out[pieceAt(a, along.last())] += s; continue }
            // (a step over the end of a piece is shared between the two)
            var x = a
            while (x < b - 1e-6) {
                val p = pieceAt(x + 1e-6, along.last()); val to = if (p == PIECES - 1) b else min(b, each * (p + 1)).coerceAtLeast(x + 1e-3)
                out[p] += s * (to - x) / (b - a); x = to
            }
        }
        return out
    }

    fun pieceAt(m: Double, whole: Double): Int = if (whole <= 0) 0 else (m / whole * PIECES).toInt().coerceIn(0, PIECES - 1)

    /** The point reached [sec] seconds after setting off. */
    fun at(d: DriveData, sec: Int): Int {
        val i = java.util.Arrays.binarySearch(d.t, sec)
        return (if (i >= 0) i else -i - 2).coerceIn(0, d.t.size - 1)
    }

    /** The speed in each of [n] equal stretches of time (km/h; -1: a break). */
    fun overTime(d: DriveData, n: Int): DoubleArray = DoubleArray(n) { q ->
        val s = ((q + 0.5) * d.secs / n).toInt()
        val h = d.halts.firstOrNull { s >= it.from && s < it.from + it.secs }
        if (h != null) (if (h.rest) -1.0 else 0.0) else speed(d, at(d, s))
    }

    /** Stretches shorter than [least] metres between two of the other kind go with them, so a map isn't chopped into dashes. */
    fun calm(on: BooleanArray, along: DoubleArray, least: Double): BooleanArray {
        val o = on.copyOf()
        for (kind in listOf(false, true)) {
            var i = 0
            while (i < o.size) {
                if (o[i] != kind) { i++; continue }
                var j = i
                while (j + 1 < o.size && o[j + 1] == kind) j++
                if (i > 0 && j < o.size - 1 && along[min(j + 1, along.size - 1)] - along[i] < least) for (q in i..j) o[q] = !kind
                i = j + 1
            }
        }
        return o
    }

    /** Up to which speed the colours go (km/h). */
    const val TOP = 250
    // dusk to glowing: one for each ten km/h, mixed evenly for the eye (in OKLCH), so nothing in between turns grey
    private val glow = intArrayOf(0x483E90, 0x53419F, 0x5F43AD, 0x6C45BC, 0x7946CA, 0x8747D7, 0x9C44D5, 0xB141D0, 0xC53EC8, 0xD93BBD, 0xEB37B0, 0xF74198, 0xFE5082,
        0xFE6570, 0xFF7360, 0xFE825C, 0xFD9059, 0xFE9C57, 0xFEA754, 0xFFB24F, 0xFEBE5C, 0xFEC866, 0xFED370, 0xFFDD78, 0xFEE888, 0xFDF299)
    fun mix(a: Int, b: Int, f: Double): Int {
        fun ch(s: Int) = (((a shr s) and 255) + (((b shr s) and 255) - ((a shr s) and 255)) * f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }
    /** A speed's colour (km/h): violet when slow, pink at 100, orange at 150, light yellow at 250. */
    fun colour(kmh: Double): Int {
        val k = kmh.coerceIn(0.0, TOP.toDouble()) / 10.0
        val i = k.toInt().coerceAtMost(glow.size - 2)
        return mix(glow[i], glow[i + 1], k - i)
    }

    @Volatile private var greens = intArrayOf(0x1D4A38, 0x23805A, 0x22B878, 0x4FD18B)
    @Volatile private var reds = intArrayOf(0x571F2B, 0x93293A, 0xD63A48, 0xFF5A5A)
    /** The colours for time gained and lost, each in four strengths from dark to full. */
    fun paint(gain: Int, loss: Int) {
        fun four(c: Int) = IntArray(4) { mix(0x17181E, c, doubleArrayOf(0.30, 0.52, 0.76, 1.0)[it]) and 0xFFFFFF }
        if (greens[3] != (gain and 0xFFFFFF)) greens = four(gain)
        if (reds[3] != (loss and 0xFFFFFF)) reds = four(loss)
    }
    /** How strong a piece's colour is, 0 to 3: against the most gained (or lost) in one piece of this drive, but never less than 20 s. */
    fun strength(p: Double, pieces: DoubleArray): Int {
        val most = if (p >= 0) max(20.0, pieces.max()) else max(20.0, -pieces.min())
        return (abs(p) / most * 3.999).toInt().coerceIn(0, 3)
    }
    fun gainColour(p: Double, pieces: DoubleArray): Int = (0xFF shl 24) or (if (p >= 0) greens else reds)[strength(p, pieces)]
    /** The colour at [m] metres: its piece's, running softly into the next one's near the end. */
    fun gainAt(m: Double, whole: Double, pieces: DoubleArray): Int {
        val x = (m / whole * PIECES).coerceIn(0.0, PIECES - 1e-6); val i = x.toInt(); val t = x - i; val e = 0.16
        val own = gainColour(pieces[i], pieces)
        // (in steps, so the road stays a few lines rather than hundreds)
        fun step(v: Double) = Math.round(v * 5) / 5.0 * 0.5
        return if (t > 1 - e && i < PIECES - 1) mix(own, gainColour(pieces[i + 1], pieces), step((t - 1 + e) / e))
        else if (t < e && i > 0) mix(own, gainColour(pieces[i - 1], pieces), step(1 - t / e)) else own
    }
}

/**
 * Records a drive from the positions as they come. It starts above 20 km/h; standing over two minutes is a break, whose time counts
 * neither as driven nor as lost. With a route, each metre's time is held against the time planned for that very metre, so it's known
 * where minutes were gained and lost; a new route counts for what it saves or costs against the one before.
 */
class DriveRecorder {
    private val pts = ArrayList<LL>()
    private var t = IntArray(256); private var v = IntArray(256); private var b = IntArray(256)
    private val halts = ArrayList<DriveHalt>()
    private var gap = 10.0
    private var quick = 0
    private var metres = 0.0
    private var moving = 0.0
    private var top = 0.0
    private var last: LL? = null
    private var lastAt = 0L
    private var lastV = 0.0
    private var stillAt = 0L
    private var stillBalance = 0.0
    private var resting = false
    private var balance = 0.0
    private var planLeft = -1.0
    private var planSecs = 0.0
    private var planAt = 0L
    private var plan = 0.0
    private var planned = 0.0
    private var hasPlan = false
    var start = 0L
        private set
    /** What the display says now (s), see [DriveData.live]. */
    var live: Int? = null
    /** The pause button is on: nothing is held against the plan, and a stop is a break however short it is. */
    var paused = false
        private set
    fun pause(on: Boolean) {
        if (on == paused) return
        paused = on
        if (on && stillAt != 0L && !resting) { resting = true; balance = stillBalance }
        planLeft = -1.0
    }
    val running: Boolean get() = start != 0L
    val length: Double get() = metres
    /** How long it has been standing (s), 0 while it moves. */
    fun still(now: Long): Long = if (stillAt == 0L) 0L else (now - stillAt) / 1000

    fun clear() {
        pts.clear(); halts.clear(); gap = 10.0; quick = 0; metres = 0.0; moving = 0.0; top = 0.0; last = null; lastAt = 0L; lastV = 0.0; stillAt = 0L; resting = false
        balance = 0.0; planLeft = -1.0; planSecs = 0.0; planAt = 0L; plan = 0.0; planned = 0.0; hasPlan = false; start = 0L; live = null; paused = false; joinedAt = 0L
    }

    private fun put(p: LL, now: Long, kmh: Int) {
        val n = pts.size
        if (n == t.size) { t = t.copyOf(n * 2); v = v.copyOf(n * 2); b = b.copyOf(n * 2) }
        pts.add(p); t[n] = ((now - start) / 1000).toInt(); v[n] = kmh; b[n] = if (hasPlan) Math.round(balance * 10).toInt() else DriveData.NONE
        // (a very long drive: every other point goes, and from then on they're kept further apart)
        if (pts.size >= MOST) {
            var j = 0
            for (i in pts.indices step 2) { pts[j] = pts[i]; t[j] = t[i]; v[j] = v[i]; b[j] = b[i]; j++ }
            while (pts.size > j) pts.removeAt(pts.size - 1)
            for (i in halts.indices) halts[i] = halts[i].let { DriveHalt(min(it.at / 2, j - 1), it.from, it.secs, it.rest) }
            gap *= 2.0
        }
    }

    /** A position: [speed] in m/s, [acc] in metres, [now] in ms (the clock's, or any other that only goes forward). */
    fun add(p: LL, speed: Double, acc: Double, now: Long) {
        if (acc > 50.0 || speed > 90.0) return
        if (start == 0L) {
            quick = if (speed > 20 / 3.6) quick + 1 else 0
            if (quick >= 2) { start = now; put(p, now, Math.round(speed * 3.6).toInt()); last = p; lastAt = now; lastV = speed }
            return
        }
        if (joinedAt != 0L) {
            // (cut short while driving, and going on a moment later further along: driven, not a break)
            val away = (now - joinedAt) / 1000.0; val far = Geo.dist(pts.last(), p)
            if (away in 1.0..900.0 && far > 300.0 && far / away < 90.0) { metres += far; moving += away; stillAt = 0L; resting = false }
            joinedAt = 0L; lastAt = now - 1000L
        }
        val from = last ?: p
        val dt = (now - lastAt) / 1000.0
        if (dt <= 0.0) return
        val slow = speed < 5 / 3.6
        if (slow) {
            if (stillAt == 0L) { stillAt = now; stillBalance = balance }
            else if (!resting && (paused || now - stillAt > REST_MS)) { resting = true; balance = stillBalance; planLeft = -1.0 }
        } else if (stillAt != 0L) {
            val s = ((now - stillAt) / 1000).toInt()
            if (s >= 3) halts.add(DriveHalt(pts.size - 1, ((stillAt - start) / 1000).toInt(), s, resting))
            stillAt = 0L; resting = false
        }
        val d = Geo.dist(from, p)
        // (a gap without positions, a tunnel say, counts too, but not a jump)
        if (d / dt > 90.0) { lastAt = now; return }
        if (!slow || d > 15.0) {
            metres += d; if (!slow) moving += min(dt, 600.0)
            val held = min(speed, lastV)
            if (acc <= 25.0 && dt <= 3.0 && held > top) top = held
            val kmh = Math.round(speed * 3.6).toInt()
            if (Geo.dist(pts.last(), p) >= gap || (abs(kmh - v[pts.size - 1]) >= 6 && Geo.dist(pts.last(), p) >= 3.0)) put(p, now, kmh)
            last = p
        }
        lastAt = now; lastV = speed
    }

    /**
     * What's left of the route: [left] metres; [secs]: the time planned from a place with that many metres left. [fresh]: it's another
     * route than the last time; [stops]: because a stop was added or taken out, so its detour isn't lost time.
     */
    fun progress(left: Double, now: Long, fresh: Boolean, stops: Boolean, secs: (Double) -> Double) {
        if (start == 0L || resting || paused) return
        if (!hasPlan) { hasPlan = true; planned = (now - start) / 1000.0 + secs(left); val s = secs(left); plan = if (s > 0) left / s else 0.0; for (i in 0 until pts.size) if (b[i] == DriveData.NONE) b[i] = 0 }
        else if (planLeft >= 0.0) {
            val real = (now - planAt) / 1000.0
            if (fresh) { val d = planSecs - secs(left) - real; if (!stops && abs(d) < 1800.0) balance += d }
            else { val to = min(left, planLeft); balance += (secs(planLeft) - secs(to)).coerceAtLeast(0.0) - real; planLeft = to; planAt = now; planSecs = secs(to); return }
        }
        planLeft = left; planAt = now; planSecs = secs(left)
    }

    // a drive carried on: when what's known of it ended (0: not waiting for its next position)
    private var joinedAt = 0L

    /** This is the drive [o] going on: what was recorded since goes behind it, and the time in between is a break. */
    fun join(o: DriveData) {
        if (o.pts.isEmpty() || o.start == start) return
        val end = o.start + o.secs * 1000L
        if (start != 0L && start < end) return
        val n = o.pts.size; val more = if (start == 0L) 0 else pts.size
        val net = if (o.hasPlan) o.b.last { it != DriveData.NONE } else 0
        val size = maxOf(256, (n + more) * 5 / 4)
        val nt = o.t.copyOf(size); val nv = o.v.copyOf(size); val nb = o.b.copyOf(size)
        if (more == 0) {
            clear()
            pts.addAll(o.pts); halts.addAll(o.halts)
            joinedAt = end; stillAt = end; resting = true; lastAt = end
            metres = o.metres; moving = o.moving; top = o.top
        } else {
            val off = ((start - o.start) / 1000).toInt()
            for (i in 0 until more) { nt[n + i] = t[i] + off; nv[n + i] = v[i]; nb[n + i] = if (b[i] == DriveData.NONE) (if (o.hasPlan) net else DriveData.NONE) else b[i] + net }
            val was = halts.map { DriveHalt(it.at + n, it.from + off, it.secs, it.rest) }
            halts.clear(); halts.addAll(o.halts); if (off - o.secs >= 3) halts.add(DriveHalt(n - 1, o.secs, off - o.secs, true)); halts.addAll(was)
            metres += o.metres + Geo.dist(o.pts.last(), pts[0]); moving += o.moving; top = max(top, o.top)
            pts.addAll(0, o.pts)
        }
        balance += net / 10.0; stillBalance = if (more == 0) balance else stillBalance + net / 10.0
        if (o.hasPlan) { hasPlan = true; plan = o.plan; planned = o.planned }
        t = nt; v = nv; b = nb; start = o.start; planLeft = -1.0
        // (every point keeps its gap from the one before, as on a very long drive)
        gap = max(gap, if (pts.size > MOST / 2) 20.0 else 10.0)
    }

    /** The route is gone or being looked for: until the next one nothing is held against a plan. */
    fun noRoute() { planLeft = -1.0 }

    /** The drive so far, or null while it's too short to keep. Standing at its end is left out. */
    fun data(): DriveData? {
        if (start == 0L || metres < 500.0 || pts.size < 8) return null
        val n = pts.size
        val ts = t.copyOf(n); val vs = v.copyOf(n); val bs = b.copyOf(n)
        if (hasPlan) bs[n - 1] = Math.round((if (stillAt != 0L) stillBalance else balance) * 10).toInt()
        return DriveData(start, ArrayList(pts), ts, vs, bs, halts.filter { it.rest || it.secs >= 3 }.toList(), plan, planned, metres, moving, top, if (hasPlan) live else null)
    }

    private companion object { const val REST_MS = 120_000L; const val MOST = 12_000 }
}
