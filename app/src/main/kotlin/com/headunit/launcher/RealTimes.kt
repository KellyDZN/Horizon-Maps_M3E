package com.headunit.launcher

/**
 * Arrival times people really reach. The route services time a clear motorway without a limit at 125 to 140 km/h all the way, which
 * nobody keeps up over hours: roadworks, lorries overtaking and busier hours later in the trip are missing. So a share is added:
 * a little on every road, more the faster a stretch is timed, and more again on long trips. Slow roads and jams keep nearly their own
 * time. Measured against: Pfalzgrafenweiler to Sassenburg, 5:01 from the service, 6:17 from Google Maps.
 */
object RealTimes {
    @Volatile var on = true
    /** Your own correction in percent, for short trips and for long ones (in between, something in between): of Mapbox's times... */
    @Volatile var short = 0
    @Volatile var long = 0
    /** ...and of TomTom's. */
    @Volatile var shortTt = 0
    @Volatile var longTt = 0

    /** A route's own share for its length: nothing up to 80 km, all of it from 500 km. */
    private fun far(len: Double) = ((len - 80_000.0) / 420_000.0).coerceIn(0.0, 1.0)
    private fun own(len: Double, by: String): Double { val w = ((len - 40_000.0) / 360_000.0).coerceIn(0.0, 1.0); val a = if (by == "tomtom") shortTt else short; val b = if (by == "tomtom") longTt else long; return 1.0 + (a + (b - a) * w) / 100.0 }

    /** How much longer a stretch timed at [ms] metres a second takes, on a trip of [len] metres. */
    fun factor(ms: Double, len: Double, by: String = ""): Double {
        val fast = ((ms * 3.6 - 85.0) * 0.00385).coerceIn(0.0, 0.24)
        return (1.04 + fast) * (1.0 + 0.08 * far(len)) * own(len, by)
    }

    /** The same for a route known only as a whole, by its average speed: a long one averaging over 88 km/h is too quick. */
    fun whole(ms: Double, len: Double, by: String = ""): Double {
        val v = ms * 3.6
        val over = if (v <= 88.0) 0.0 else v / (88.0 + (v - 88.0) * 0.16) - 1.0
        return (1.0 + over * (0.35 + 0.65 * far(len))) * own(len, by)
    }

    /**
     * The times of each stretch, [cum] being the metres along the route. [top] (m/s) is your own top speed, 0 without one: a stretch
     * already timed at it only gets the share for a long trip.
     */
    fun stretches(cum: DoubleArray, secs: DoubleArray, len: Double, top: Double = 0.0, by: String = ""): DoubleArray = DoubleArray(secs.size) { i ->
        val m = if (i + 1 < cum.size) cum[i + 1] - cum[i] else 0.0; val s = secs[i]
        if (s <= 0.0 || m <= 0.0) s else {
            val v = m / s
            if (top > 0.0 && v > top * 0.99) s * (1.0 + 0.04 * far(len)) * own(len, by)
            else maxOf(s * factor(v, len, by), if (top > 0.0) m / top else 0.0)
        }
    }

    /** A whole drive of [secs] known by its stretches ([cum], [each]), with the shares. */
    fun timed(secs: Double, cum: DoubleArray, each: DoubleArray, len: Double, top: Double = 0.0): Double =
        if (!on) secs else secs + stretches(cum, each, len, top).sum() - each.sum()

    /** [r] with these times. [trip]: the length of the whole trip when this is the rest of one, so the share doesn't melt on the way. */
    fun apply(r: Route, trip: Double = 0.0, keep: Double = 0.0): Route {
        if (!on || r.realK > 0.0 || r.time <= 0.0 || r.len <= 0.0) return r
        val len = maxOf(trip, r.len)
        val seg = r.segmentTimes
        if (seg.isNotEmpty() && seg.size == r.cum.size - 1) {
            val t = stretches(r.cum, seg, len, Vehicle.topMs(), r.from); val secs = r.time + t.sum() - seg.sum()
            return r.withTimes(secs, t, secs / r.time, len)
        }
        val k = if (keep > 0.0) keep else if (Vehicle.topMs() > 0.0) 1.0 else whole(r.len / r.time, len, r.from)
        return r.withTimes(r.time * k, seg, k, len)
    }

    /** A time and distance on its own (the times beside places). */
    fun secs(secs: Double, len: Double): Double = if (!on || secs <= 0.0 || len <= 0.0) secs else secs * maxOf(1.04 * own(len, ""), whole(len / secs, len))

    fun load(prefs: Prefs) {
        on = prefs.b(PreferenceKeys.REAL_TIMES, true)
        short = prefs.i(PreferenceKeys.REAL_SHORT, 0).coerceIn(-20, 30); long = prefs.i(PreferenceKeys.REAL_LONG, 0).coerceIn(-20, 30)
        shortTt = prefs.i(PreferenceKeys.REAL_SHORT_TT, short).coerceIn(-20, 30); longTt = prefs.i(PreferenceKeys.REAL_LONG_TT, long).coerceIn(-20, 30)
    }
}
