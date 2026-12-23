package com.headunit.launcher

/**
 * What the trip display shows. Speeds are in m/s; [plan] is the average speed the route was planned at; [gained] is in minutes
 * (lost: below 0); [running] says whether it's counting now, [paused] that the pause button holds it; [seconds] is how long it has counted.
 */
data class TripValues(val avg: Double? = null, val max: Double? = null, val plan: Double? = null, val gained: Int = 0,
                      val running: Boolean = false, val paused: Boolean = false, val seconds: Long = 0L)

/** One finished (or running) drive, as kept in the history. [id] is the time it started and [end] when it was last counting (ms). */
data class Ride(val id: Long, val to: String, val seconds: Long, val metres: Double, val avg: Double, val max: Double, val gained: Int,
                val plan: Double = 0.0, val end: Long = 0L)

/**
 * The figures of one route: the moving average, the top speed, and how many minutes the arrival has moved.
 *
 * Counting starts above 10 km/h, so nothing runs in the car park. Standing for more than two minutes is a break: it stops
 * the counting and the whole standstill is left out again. The pause button does the same by hand. A new destination starts
 * from zero; re-routing keeps everything.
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
    private var running = false
    private var paused = false
    private var startedAt = 0L
    private var endedAt = 0L
    // how long it has counted; and since when it has been standing, with the figures as they were then
    private var ranNanos = 0L
    private var stillSince = 0L
    private var ranAtStill = 0L
    private var gainedAtStill = 0L
    // the start of a break, and all the time left out of the minutes since they were first counted (ms)
    private var breakSince = 0L
    private var leftOutMs = 0L
    // the arrival time the minutes are counted from (ms), and the speed the route was planned at
    private var baseArrival = 0L
    private var baseAt = 0L
    private var plan: Double? = null
    private var gainedMs = 0L
    private var rebase = false
    var values = TripValues()
        private set

    fun reset() {
        dest = null; last = null; lastNanos = 0L; lastMoving = false; lastSpeed = 0.0; metres = 0.0; seconds = 0.0; top = 0.0
        running = false; paused = false; startedAt = 0L; ranNanos = 0L; stillSince = 0L; ranAtStill = 0L; gainedAtStill = 0L
        breakSince = 0L; leftOutMs = 0L; endedAt = 0L
        baseArrival = 0L; baseAt = 0L; plan = null; gainedMs = 0L; rebase = false; values = TripValues()
    }

    private fun sameTrip(to: LL) {
        val old = dest
        if (old == null || Geo.dist(old, to) > 150.0) { reset(); dest = to }
    }

    private fun publish(): TripValues {
        val enough = seconds >= 10.0 && metres >= 100.0
        values = TripValues(if (enough) metres / seconds else null, if (top > 0.0) top else null, plan,
            Math.round(gainedMs / 60_000.0).toInt(), running, paused, ranNanos / 1_000_000_000L)
        return values
    }

    /** A break from [since]: what has been standing since then is taken back out. */
    private fun startBreak(since: Long) {
        if (stillSince != 0L) { ranNanos = ranAtStill; gainedMs = gainedAtStill }
        running = false; breakSince = since; stillSince = 0L; last = null; lastMoving = false; lastSpeed = 0.0
    }

    /** The pause button. */
    fun setPaused(on: Boolean, nanos: Long): TripValues {
        if (on && running) startBreak(if (stillSince != 0L) stillSince else nanos)
        paused = on
        return publish()
    }

    /** Takes one GPS position. */
    fun add(to: LL?, driving: Boolean, pos: LL, speed: Double, accuracy: Double, nanos: Long, wallMs: Long): TripValues {
        if (to == null) { reset(); return values }
        sameTrip(to)
        if (!driving || paused) { last = null; lastNanos = 0L; return publish() }
        val good = accuracy <= 50.0
        if (!running) {
            if (speed > START && good) {
                running = true
                if (startedAt == 0L) startedAt = wallMs
                if (breakSince != 0L) { leftOutMs += (nanos - breakSince) / 1_000_000L; breakSince = 0L }
                last = pos; lastNanos = nanos; lastMoving = true; lastSpeed = speed
            }
            return publish()
        }
        val step = if (lastNanos == 0L) 0L else (nanos - lastNanos).coerceAtLeast(0L)
        val dt = step / 1e9
        // (no positions for a long while after standing: that was a break too)
        if (dt > BREAK_S && !lastMoving) { startBreak(if (stillSince != 0L) stillSince else lastNanos); return publish() }
        if (speed < STILL) {
            if (stillSince == 0L) { stillSince = nanos; ranAtStill = ranNanos + step; gainedAtStill = gainedMs }
            else if ((nanos - stillSince) / 1e9 > BREAK_S) { startBreak(stillSince); return publish() }
        } else stillSince = 0L
        ranNanos += step
        if (speed >= STILL) endedAt = wallMs
        val moving = speed > MOVING && good
        val from = last
        if (from != null) {
            // (the top speed only counts when two positions in a row agree: a single GPS jump doesn't set it)
            val held = minOf(speed, lastSpeed)
            if (moving && accuracy <= 25.0 && dt > 0.0 && dt <= 3.0 && held < 90.0 && held > top) top = held
            // (after a long gap, only if you were already moving before it: a tunnel counts)
            if (moving && dt > 0.0 && dt <= BREAK_S && (dt <= 10.0 || lastMoving)) {
                val d = Geo.dist(from, pos)
                if (d / dt < 90.0) { metres += d; seconds += dt }
            }
        }
        // (a rough position isn't kept as the place to measure from)
        if (good) { last = pos; lastNanos = nanos; lastMoving = moving; lastSpeed = speed }
        return publish()
    }

    /** A stop was added or taken out: the next new route starts the minutes from where they are, so the detour isn't "lost". */
    fun stopsChanged() { rebase = true }

    /** A stop was reached: nothing to start again. */
    fun stopReached() { rebase = false }

    /**
     * Takes the time and distance left, each time they're worked out while driving. [newRoute]: this is the first figure for
     * a new route. While nothing is counting, the minutes stay as they were.
     */
    fun eta(to: LL, nowMs: Long, secsLeft: Double, metresLeft: Double, newRoute: Boolean): TripValues {
        sameTrip(to)
        if (!running || secsLeft <= 0.0) return values
        val arrival = nowMs + (secsLeft * 1000).toLong()
        // (the first seconds of a trip still settle, as traffic and incidents arrive: they don't count as time lost)
        if (baseArrival == 0L || nowMs - baseAt < SETTLE_MS) {
            if (baseAt == 0L) baseAt = nowMs
            baseArrival = arrival; leftOutMs = 0L
            rebase = false
            if (metresLeft > 0.0) plan = metresLeft / secsLeft
        } else if (rebase && newRoute) { baseArrival = arrival + gainedMs - leftOutMs; rebase = false }
        gainedMs = baseArrival + leftOutMs - arrival
        return publish()
    }

    /** This drive for the history, or null while it's too short to be worth keeping. */
    fun ride(to: String): Ride? {
        if (startedAt == 0L || metres < 500.0 || seconds <= 0.0) return null
        return Ride(startedAt, to, ranNanos / 1_000_000_000L, metres, metres / seconds, top, Math.round(gainedMs / 60_000.0).toInt(), plan ?: 0.0, endedAt)
    }

    private companion object {
        const val MOVING = 0.8
        const val START = 10.0 / 3.6
        const val STILL = 5.0 / 3.6
        const val BREAK_S = 120.0
        const val SETTLE_MS = 30_000L
    }
}
