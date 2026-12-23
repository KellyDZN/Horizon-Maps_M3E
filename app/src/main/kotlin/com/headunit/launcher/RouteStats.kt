package com.headunit.launcher

/** What the trip display shows. Speeds are in m/s; [plan] is the average speed the route was planned at; [gained] is in minutes (lost: below 0). */
data class TripValues(val avg: Double? = null, val max: Double? = null, val plan: Double? = null, val gained: Int = 0)

/**
 * The figures of one route: the moving average (stops at lights don't count), the top speed, and how many minutes the arrival
 * has moved since setting off. A new destination starts again from zero; re-routing keeps everything.
 */
class RouteStats {
    private var dest: LL? = null
    private var last: LL? = null
    private var lastNanos = 0L
    private var lastMoving = false
    private var lastSpeed = 0.0
    private var metres = 0.0
    private var seconds = 0.0
    private var top = 0.0
    // the arrival time the minutes are counted from (ms), and the speed the route was planned at
    private var baseArrival = 0L
    private var baseAt = 0L
    private var plan: Double? = null
    private var gainedMs = 0L
    private var rebase = false
    var values = TripValues()
        private set

    fun reset() {
        dest = null; last = null; lastMoving = false; lastSpeed = 0.0; metres = 0.0; seconds = 0.0; top = 0.0
        baseArrival = 0L; baseAt = 0L; plan = null; gainedMs = 0L; rebase = false; values = TripValues()
    }

    private fun sameTrip(to: LL) {
        val old = dest
        if (old == null || Geo.dist(old, to) > 150.0) { reset(); dest = to }
    }

    /** Takes one GPS position. */
    fun add(to: LL?, driving: Boolean, pos: LL, speed: Double, accuracy: Double, nanos: Long): TripValues {
        if (to == null) { reset(); return values }
        sameTrip(to)
        val good = accuracy <= 50.0
        val moving = speed > MOVING && good
        val from = last
        if (driving && from != null) {
            val dt = (nanos - lastNanos) / 1e9
            // (the top speed only counts when two positions in a row agree: a single GPS jump doesn't set it)
            val held = minOf(speed, lastSpeed)
            if (moving && accuracy <= 25.0 && dt > 0.0 && dt <= 3.0 && held < 90.0 && held > top) top = held
            // (after a long gap, only if you were already moving before it: a tunnel counts, a break doesn't)
            if (moving && dt > 0.0 && dt <= 120.0 && (dt <= 10.0 || lastMoving)) {
                val d = Geo.dist(from, pos)
                if (d / dt < 90.0) { metres += d; seconds += dt }
            }
        }
        // (a rough position isn't kept as the place to measure from)
        if (!driving) { last = null; lastMoving = false; lastSpeed = 0.0 }
        else if (good) { last = pos; lastNanos = nanos; lastMoving = moving; lastSpeed = speed }
        val enough = seconds >= 10.0 && metres >= 100.0
        values = values.copy(avg = if (enough) metres / seconds else null, max = if (top > 0.0) top else null)
        return values
    }

    /** A stop was added or taken out: the next new route starts the minutes from where they are, so the detour isn't "lost". */
    fun stopsChanged() { rebase = true }

    /** A stop was reached: nothing to start again. */
    fun stopReached() { rebase = false }

    /**
     * Takes the time and distance left, each time they're worked out while driving. [newRoute]: this is the first figure for
     * a new route.
     */
    fun eta(to: LL, nowMs: Long, secsLeft: Double, metresLeft: Double, newRoute: Boolean): TripValues {
        sameTrip(to)
        if (secsLeft <= 0.0) return values
        val arrival = nowMs + (secsLeft * 1000).toLong()
        // (the first seconds of a trip still settle, as traffic and incidents arrive: they don't count as time lost)
        if (baseArrival == 0L || nowMs - baseAt < SETTLE_MS) {
            if (baseAt == 0L) baseAt = nowMs
            baseArrival = arrival
            rebase = false
            if (metresLeft > 0.0) plan = metresLeft / secsLeft
        } else if (rebase && newRoute) { baseArrival = arrival + gainedMs; rebase = false }
        gainedMs = baseArrival - arrival
        values = values.copy(plan = plan, gained = Math.round(gainedMs / 60_000.0).toInt())
        return values
    }

    private companion object { const val MOVING = 0.8; const val SETTLE_MS = 30_000L }
}
