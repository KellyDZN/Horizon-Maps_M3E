package com.headunit.launcher

/**
 * The moving average of one route: distance driven divided by the time spent moving, so stops at lights don't count.
 * A new destination starts again from zero; extra stops and re-routing keep it.
 */
class RouteAverage {
    private var dest: LL? = null
    private var last: LL? = null
    private var lastNanos = 0L
    private var lastMoving = false
    private var metres = 0.0
    private var seconds = 0.0

    fun reset() { dest = null; last = null; lastMoving = false; metres = 0.0; seconds = 0.0 }

    /** Takes one GPS position and gives the average so far in m/s, or null while there's too little of it to mean anything. */
    fun add(to: LL?, driving: Boolean, pos: LL, speed: Double, accuracy: Double, nanos: Long): Double? {
        if (to == null) { reset(); return null }
        val old = dest
        if (old == null || Geo.dist(old, to) > 150.0) { reset(); dest = to }
        val moving = speed > MOVING && accuracy <= 50.0
        val from = last
        if (driving && moving && from != null) {
            val dt = (nanos - lastNanos) / 1e9
            // (after a long gap, only if you were already moving before it: a tunnel counts, a break doesn't)
            if (dt > 0.0 && dt <= 120.0 && (dt <= 10.0 || lastMoving)) {
                val d = Geo.dist(from, pos)
                if (d / dt < 90.0) { metres += d; seconds += dt }
            }
        }
        // (a rough position isn't kept as the place to measure from)
        if (!driving) { last = null; lastMoving = false }
        else if (accuracy <= 50.0) { last = pos; lastNanos = nanos; lastMoving = moving }
        return if (seconds >= 10.0 && metres >= 100.0) metres / seconds else null
    }

    private companion object { const val MOVING = 0.8 }
}
