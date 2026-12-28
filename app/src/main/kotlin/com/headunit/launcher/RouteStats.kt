package com.headunit.launcher

/**
 * What the trip display shows. Speeds are in m/s; [plan] is the average speed the route was planned at; [gained] is in minutes
 * (lost: below 0); [running] says whether it's counting now, [paused] that the pause button holds it; [seconds] is how long it has counted.
 */
data class TripValues(val avg: Double? = null, val max: Double? = null, val plan: Double? = null, val gained: Int = 0,
                      val running: Boolean = false, val paused: Boolean = false, val seconds: Long = 0L,
                      val metres: Double = 0.0, val standing: Long = 0L, val gainedSecs: Int = 0, val lostSecs: Int = 0,
                      /** How far along the route (0..1), where the plan would be by now, and each driven twelfth: 1 faster, 0 as planned, -1 slower. */
                      val progress: Float = 0f, val planProgress: Float = 0f, val sectors: List<Int> = emptyList(),
                      /** Counting has begun on this trip (not before 20 km/h), and how long the pause button has held it (s). */
                      val started: Boolean = false, val pausedFor: Long = 0L,
                      /** Time in stop-and-go traffic and on breaks (s), and the seconds gained or lost as the drive went on, evenly spread over it. */
                      val jam: Long = 0L, val breaks: Long = 0L, val history: List<Float> = emptyList())

/**
 * The route cut into twelve equal pieces: as each is driven, the time it took is held against the time planned for that very
 * piece. A new route divides what's left anew; the pieces already driven keep their colour.
 */
class Sectors {
    var done: List<Int> = emptyList()
        private set
    private var lastLeft = -1.0
    private var lastRan = 0L
    private var legDone = 0.0
    private var legReal = 0.0
    private var legPlan = 0.0

    fun keep(): String = listOf(done.joinToString("/"), legDone, legReal, legPlan).joinToString(",")
    fun take(s: String) {
        val p = s.split(",")
        done = p[0].split("/").mapNotNull { it.toIntOrNull() }; legDone = p[1].toDouble(); legReal = p[2].toDouble(); legPlan = p[3].toDouble()
        gap()
    }

    /** Nothing was counting: the next figures start a fresh step. */
    fun gap() { lastLeft = -1.0 }

    /** The standstill since [ranAtStill] turned out to be a break: its time is taken back out. */
    fun breakSince(ranAtStill: Long) {
        legReal = (legReal - ((lastRan - ranAtStill) / 1e9).coerceAtLeast(0.0)).coerceAtLeast(0.0)
        gap()
    }

    /**
     * [planAt] gives the planned seconds left with that many metres left. Both ends of a step are read from the same plan, so
     * fresh traffic figures ahead never colour the piece being driven.
     */
    fun add(metresLeft: Double, ranNanos: Long, newRoute: Boolean, planAt: (Double) -> Double) {
        if (lastLeft < 0.0 || newRoute) { lastLeft = metresLeft; lastRan = ranNanos; return }
        // (a position that falls back for a moment isn't driven a second time)
        val left = minOf(metresLeft, lastLeft)
        val planned = if (left < lastLeft) (planAt(lastLeft) - planAt(left)).coerceAtLeast(0.0) else 0.0
        legDone += lastLeft - left
        legReal += ((ranNanos - lastRan) / 1e9).coerceAtLeast(0.0)
        legPlan += planned
        lastLeft = left; lastRan = ranNanos
        while (done.size < COUNT) {
            val length = (legDone + left) / (COUNT - done.size)
            if (length <= 0.0 || legDone < length) break
            val share = length / legDone
            val diff = (legPlan - legReal) * share
            val slack = maxOf(2.0, legPlan * share * 0.08)
            done = done + if (diff > slack) 1 else if (diff < -slack) -1 else 0
            legDone -= length; legReal *= 1.0 - share; legPlan *= 1.0 - share
        }
    }

    companion object { const val COUNT = 12 }
}

/** One finished (or running) drive, as kept in the history. [id] is the time it started and [end] when it was last counting (ms). */
data class Ride(val id: Long, val to: String, val seconds: Long, val metres: Double, val avg: Double, val max: Double, val gained: Int,
                val plan: Double = 0.0, val end: Long = 0L)

/**
 * The figures of one route: the moving average, the top speed, and how many minutes the arrival has moved.
 *
 * Counting starts once you've gone over 20 km/h (two positions in a row), so a wandering GPS position can't set it off; after a
 * standstill it carries on above 10 km/h. Standing for more than two minutes is a break: it stops
 * the counting and the whole standstill is left out again. The pause button does the same by hand, until it's
 * tapped again or, once you've stopped, you're back over 20 km/h. A new destination starts from zero; re-routing keeps everything.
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
    // the pause: since when, up to now, and whether you've come (nearly) to a stop since: only then does driving on end it
    private var pausedAt = 0L
    private var pausedNow = 0L
    private var stoppedSince = false
    // positions in a row above 20 km/h
    private var quick = 0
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
    // standing time counted, time lost along the way, and what the trip display needs of the route
    private var stoodNanos = 0L
    private var stoodAtStill = 0L
    private var lostMs = 0L
    private var lostAnchor = 0L
    private var lostAtStill = 0L
    private var anchorAtStill = 0L
    private var secsAhead = 0.0
    private var shown = 0
    // when the time was last counted on (a rough position counts the time too, but isn't measured from)
    private var tickNanos = 0L
    private var leftMetres = 0.0
    private var sectors = Sectors()
    // slow traffic: since when (in counted time; below 0: not now) and what's behind us; the breaks behind us and the clock now
    private var slowSince = -1L
    private var jamNanos = 0L
    private var breakNanos = 0L
    private var nowNanos = 0L
    // the balance every [histStep] of counted time
    private var hist: List<Float> = emptyList()
    private var histStep = HIST_STEP
    var values = TripValues()
        private set
    // the trip was closed and carried on: up to when its new route's arrival time still settles (0: from the next one on, -1: not)
    private var carriedUntil = -1L

    /** Everything counted so far as one line of text, for a trip that's cut short. */
    fun keep(): String = listOf(VERSION, metres, seconds, top, if (paused) 1 else 0, startedAt, endedAt, ranNanos, leftOutMs, baseArrival, baseAt, plan ?: -1.0, gainedMs, stoodNanos, lostMs, lostAnchor,
        shown, leftMetres, secsAhead, jamNanos + slowRun(), breakNanos, histStep, hist.joinToString("/"), sectors.keep()).joinToString(";")

    /** Takes [kept] back up for the trip to [to], cut short [awayMs] ago: that time is a break. False when it can't be read. */
    fun take(kept: String, to: LL, nanos: Long, awayMs: Long): Boolean = try {
        val p = kept.split(";")
        require(p[0] == VERSION)
        reset()
        metres = p[1].toDouble(); seconds = p[2].toDouble(); top = p[3].toDouble(); paused = p[4] == "1"; startedAt = p[5].toLong(); endedAt = p[6].toLong(); ranNanos = p[7].toLong()
        leftOutMs = p[8].toLong(); baseArrival = p[9].toLong(); baseAt = p[10].toLong(); plan = p[11].toDouble().takeIf { it >= 0.0 }; gainedMs = p[12].toLong(); stoodNanos = p[13].toLong()
        lostMs = p[14].toLong(); lostAnchor = p[15].toLong(); shown = p[16].toInt(); leftMetres = p[17].toDouble(); secsAhead = p[18].toDouble(); jamNanos = p[19].toLong(); breakNanos = p[20].toLong()
        histStep = p[21].toLong().coerceAtLeast(HIST_STEP); hist = p[22].split("/").mapNotNull { it.toFloatOrNull() }; sectors.take(p[23])
        dest = to; nowNanos = nanos; pausedAt = nanos; pausedNow = nanos
        if (startedAt != 0L) breakSince = (nanos - awayMs.coerceAtLeast(0L) * 1_000_000L).let { if (it == 0L) 1L else it }
        publish(); true
    } catch (e: Exception) { reset(); false }

    /** The closed trip goes on with a new route: the minutes stay as they are, whatever that one takes. */
    fun carryOn() { carriedUntil = 0L }

    fun reset() {
        carriedUntil = -1L
        dest = null; last = null; lastNanos = 0L; lastMoving = false; lastSpeed = 0.0; metres = 0.0; seconds = 0.0; top = 0.0
        running = false; paused = false; pausedAt = 0L; pausedNow = 0L; stoppedSince = false; quick = 0; startedAt = 0L; ranNanos = 0L; stillSince = 0L; ranAtStill = 0L; gainedAtStill = 0L
        breakSince = 0L; leftOutMs = 0L; endedAt = 0L
        baseArrival = 0L; baseAt = 0L; plan = null; gainedMs = 0L; rebase = false; values = TripValues()
        stoodNanos = 0L; stoodAtStill = 0L; lostMs = 0L; lostAnchor = 0L; lostAtStill = 0L; anchorAtStill = 0L; secsAhead = 0.0; shown = 0; tickNanos = 0L
        leftMetres = 0.0; sectors = Sectors()
        slowSince = -1L; jamNanos = 0L; breakNanos = 0L; nowNanos = 0L; hist = emptyList(); histStep = HIST_STEP
    }

    private fun slowRun(): Long = if (slowSince < 0L) 0L else (ranNanos - slowSince).let { if (it >= JAM_AFTER) it else 0L }

    /** Keeps the balance for the line of the opened trip display: a point every so often, at most [HIST_MOST] of them. */
    private fun note() {
        val at = (ranNanos / histStep).toInt()
        // (a standstill turned out to be a break: what was noted in it goes again)
        if (hist.size > at + 1) hist = hist.take(at + 1)
        if (hist.size <= at) {
            val v = gainedMs / 1000f
            hist = hist + List((at + 1 - hist.size).coerceAtMost(HIST_MOST)) { v }
            if (hist.size > HIST_MOST) { hist = hist.filterIndexed { i, _ -> i % 2 == 0 }; histStep *= 2 }
        }
    }

    private fun sameTrip(to: LL) {
        val old = dest
        if (old == null || Geo.dist(old, to) > 150.0) { reset(); dest = to }
    }

    private fun publish(): TripValues {
        val enough = seconds >= 10.0 && metres >= 100.0
        // (steps of five seconds, and nothing under ten: the arrival time always wobbles a little, and the display shouldn't)
        val now = (gainedMs / 1000L).toInt()
        if (Math.abs(now - shown) >= 5) shown = if (Math.abs(now) < 10) 0 else Math.round(now / 5f) * 5
        // (caught up less lost always comes to the time shown)
        val lost = maxOf(Math.round(lostMs / 5000f) * 5, -shown, 0)
        // where the plan would be by now: ahead of you by the share of the planned time you're behind
        val planned = ranNanos / 1e9 + secsAhead + gainedMs / 1000.0
        val progress = if (metres + leftMetres > 0.0) (metres / (metres + leftMetres)).toFloat().coerceIn(0f, 1f) else 0f
        val planProgress = if (planned > 0.0) (progress - shown / planned).toFloat().coerceIn(0f, 1f) else 0f
        values = TripValues(if (enough) metres / seconds else null, if (top > 0.0) top else null, plan,
            Math.round(gainedMs / 60_000.0).toInt(), running, paused, ranNanos / 1_000_000_000L,
            metres, stoodNanos / 1_000_000_000L, shown + lost, lost, progress, planProgress, sectors.done,
            startedAt != 0L, if (paused) ((pausedNow - pausedAt) / 1_000_000_000L).coerceAtLeast(0L) else 0L,
            (jamNanos + slowRun()) / 1_000_000_000L, (breakNanos + (if (breakSince != 0L) (nowNanos - breakSince).coerceAtLeast(0L) else 0L)) / 1_000_000_000L, hist)
        return values
    }

    /** A break from [since]: what has been standing since then is taken back out. */
    private fun startBreak(since: Long) {
        if (stillSince != 0L) { ranNanos = ranAtStill; gainedMs = gainedAtStill; stoodNanos = stoodAtStill; lostMs = lostAtStill; lostAnchor = anchorAtStill; sectors.breakSince(ranAtStill) }
        else sectors.gap()
        jamNanos += slowRun(); slowSince = -1L; nowNanos = maxOf(nowNanos, since)
        running = false; breakSince = since; stillSince = 0L; last = null; lastMoving = false; lastSpeed = 0.0
        note()
    }

    /** The pause button. */
    fun setPaused(on: Boolean, nanos: Long): TripValues {
        if (on && running) startBreak(if (stillSince != 0L) stillSince else nanos)
        if (on && !paused) { pausedAt = nanos; pausedNow = nanos; stoppedSince = false; quick = 0 }
        paused = on
        return publish()
    }

    /** Takes one GPS position. */
    fun add(to: LL?, driving: Boolean, pos: LL, speed: Double, accuracy: Double, nanos: Long, wallMs: Long): TripValues {
        if (to == null) { reset(); return values }
        sameTrip(to)
        val good = accuracy <= 50.0
        nowNanos = nanos
        quick = if (good && speed > FIRST) quick + 1 else 0
        if (paused) {
            pausedNow = nanos
            if (speed < START) stoppedSince = true
            // (driving on from the services ends the pause; shuffling round the car park doesn't)
            if (driving && stoppedSince && quick >= 2) paused = false
        }
        if (!driving || paused) { last = null; lastNanos = 0L; tickNanos = 0L; return publish() }
        if (!running) {
            // (the very first time, and after the pause button: 20 km/h)
            if (good && (if (startedAt == 0L) quick >= 2 else speed > START)) {
                running = true
                if (startedAt == 0L) startedAt = wallMs
                if (breakSince != 0L) { leftOutMs += (nanos - breakSince) / 1_000_000L; breakNanos += (nanos - breakSince).coerceAtLeast(0L); breakSince = 0L }
                last = pos; lastNanos = nanos; tickNanos = nanos; lastMoving = true; lastSpeed = speed
            }
            return publish()
        }
        val step = if (tickNanos == 0L) 0L else (nanos - tickNanos).coerceAtLeast(0L)
        val dt = if (lastNanos == 0L) 0.0 else (nanos - lastNanos).coerceAtLeast(0L) / 1e9
        // (no positions for a long while after standing: that was a break too)
        if (dt > BREAK_S && !lastMoving) { startBreak(if (stillSince != 0L) stillSince else lastNanos); return publish() }
        if (speed < STILL) {
            if (stillSince == 0L) { stillSince = nanos; ranAtStill = ranNanos + step; gainedAtStill = gainedMs; stoodAtStill = stoodNanos; lostAtStill = lostMs; anchorAtStill = lostAnchor }
            else if ((nanos - stillSince) / 1e9 > BREAK_S) { startBreak(stillSince); return publish() }
        } else stillSince = 0L
        ranNanos += step; tickNanos = nanos
        if (speed < STILL) stoodNanos += step
        // (slow for over a minute is a jam, up to when it really flows again; a red light alone isn't)
        if (speed < SLOW) { if (slowSince < 0L) slowSince = ranNanos } else if (speed > FLOWS && slowSince >= 0L) { jamNanos += slowRun(); slowSince = -1L }
        note()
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
     * a new route; [planAt]: the planned seconds left with that many metres left. While nothing is counting, the minutes stay as they were.
     */
    fun eta(to: LL, nowMs: Long, secsLeft: Double, metresLeft: Double, newRoute: Boolean, planAt: ((Double) -> Double)? = null): TripValues {
        sameTrip(to)
        if (!running || secsLeft <= 0.0) { sectors.gap(); return values }
        secsAhead = secsLeft; leftMetres = metresLeft
        if (planAt != null) sectors.add(metresLeft, ranNanos, newRoute, planAt)
        val arrival = nowMs + (secsLeft * 1000).toLong()
        // (the first seconds of a trip still settle, as traffic and incidents arrive: they don't count as time lost)
        if (carriedUntil == 0L) carriedUntil = nowMs + SETTLE_MS
        if (carriedUntil > 0L && baseArrival != 0L) {
            baseArrival = arrival + gainedMs - leftOutMs; rebase = false
            if (nowMs >= carriedUntil) carriedUntil = -1L
        } else if (baseArrival == 0L || nowMs - baseAt < SETTLE_MS) {
            carriedUntil = -1L
            if (baseAt == 0L) baseAt = nowMs
            baseArrival = arrival; leftOutMs = 0L
            rebase = false
            if (metresLeft > 0.0) plan = metresLeft / secsLeft
            lostMs = 0L; lostAnchor = 0L
        } else if (rebase && newRoute) { baseArrival = arrival + gainedMs - leftOutMs; rebase = false }
        gainedMs = baseArrival + leftOutMs - arrival
        // (small wobbles of the arrival time don't count as time lost or caught up)
        if (kotlin.math.abs(gainedMs - lostAnchor) >= WOBBLE_MS) { if (gainedMs < lostAnchor) lostMs += lostAnchor - gainedMs; lostAnchor = gainedMs }
        return publish()
    }

    /** This drive for the history, or null while it's too short to be worth keeping. */
    fun ride(to: String): Ride? {
        if (startedAt == 0L || metres < 500.0 || seconds <= 0.0) return null
        return Ride(startedAt, to, ranNanos / 1_000_000_000L, metres, metres / seconds, top, Math.round(gainedMs / 60_000.0).toInt(), plan ?: 0.0, endedAt)
    }

    private companion object {
        const val VERSION = "1"
        const val SLOW = 4.2
        const val FLOWS = 7.0
        const val JAM_AFTER = 60_000_000_000L
        const val HIST_STEP = 10_000_000_000L
        const val HIST_MOST = 90
        const val MOVING = 0.8
        const val START = 10.0 / 3.6
        const val FIRST = 20.0 / 3.6
        const val STILL = 5.0 / 3.6
        const val BREAK_S = 120.0
        const val SETTLE_MS = 30_000L
        const val WOBBLE_MS = 20_000L
    }
}
