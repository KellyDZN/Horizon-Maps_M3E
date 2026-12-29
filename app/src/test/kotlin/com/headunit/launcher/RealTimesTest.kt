package com.headunit.launcher

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RealTimesTest {
    /** Stretches of (km, km/h), cut into pieces of a kilometre. */
    private fun route(vararg p: Pair<Int, Double>): Route {
        val cum = arrayListOf(0.0); val t = ArrayList<Double>()
        for ((km, v) in p) repeat(km) { cum += cum.last() + 1000.0; t += 3600.0 / v }
        return Route(cum.map { LL(48.0 + it / 111_195.0, 8.0) }, cum.toDoubleArray(), emptyList(), cum.last(), t.sum(), 0.0).also { it.segmentTimes = t.toDoubleArray() }
    }
    private fun mins(r: Route) = r.time / 60.0
    @After fun back() { RealTimes.short = 0; RealTimes.long = 0; RealTimes.shortTt = 0; RealTimes.longTt = 0; RealTimes.on = true; Vehicle.topSpeedMs = 0.0 }

    /** 580 km in about 5 hours, mostly motorway: the trip it was measured with (Google Maps: 6 h 17). */
    @Test fun acrossGermany() {
        val r = route(80 to 80.0, 500 to 124.5); assertEquals(301.0, mins(r), 1.5)
        assertEquals(377.0, mins(RealTimes.apply(r)), 6.0)
        // (the same with the motorway in changing speeds)
        val m = route(80 to 80.0, 90 to 100.0, 160 to 120.0, 250 to 140.0)
        assertTrue(mins(RealTimes.apply(m)) in 365.0..392.0)
    }

    @Test fun shortCountryRoadsHardlyChange() {
        val r = route(4 to 48.0, 15 to 85.0)
        assertEquals(1.04, RealTimes.apply(r).time / r.time, 0.01)
    }

    @Test fun aLongerTripNeverComesOutShorterAndFasterRoadsStayFaster() {
        for (len in listOf(10_000.0, 100_000.0, 600_000.0)) { var was = 0.0; for (v in 10..200) { val real = v / RealTimes.factor(v / 3.6, len); assertTrue("$v", real > was); was = real } }
    }

    /** Half way there, the rest timed again must fit the plan made at the start. */
    @Test fun theRestKeepsTheTripsShare() {
        val all = RealTimes.apply(route(580 to 120.0)); val rest = RealTimes.apply(route(290 to 120.0), trip = all.tripLen)
        assertEquals(all.time / 2, rest.time, 1.0)
    }

    @Test fun aWholeRouteByItsAverage() {
        assertEquals(6.28, 580.0 / (580.0 / 5.02) * RealTimes.whole(580.0 / 5.02 / 3.6, 580_000.0), 0.2)
        assertEquals(1.0, RealTimes.whole(80 / 3.6, 580_000.0), 0.001)
        assertTrue(6.1 * RealTimes.whole(580.0 / 6.1 / 3.6, 580_000.0) < 6.6)
    }

    @Test fun yourTopSpeedStaysTheTop() {
        Vehicle.topSpeedMs = 100 / 3.6
        val r = RealTimes.apply(route(80 to 80.0, 500 to 100.0))
        assertTrue(mins(r) in 365.0..390.0)
    }

    @Test fun ownCorrectionAndOff() {
        RealTimes.long = 10; assertEquals(1.10, RealTimes.factor(30.0, 500_000.0) / (1.04 + 23 * 0.00385) / 1.08, 0.001); assertEquals(1.04, RealTimes.factor(20.0, 20_000.0), 0.001)
        RealTimes.on = false; val r = route(10 to 50.0); assertTrue(RealTimes.apply(r) === r)
    }

    /** Applied once only. */
    @Test fun notTwice() { val r = RealTimes.apply(route(100 to 120.0)); assertTrue(RealTimes.apply(r) === r) }

    /** A road timed on its own comes out as the same route timed as a whole. */
    @Test fun aRoadOnItsOwnGetsTheSameShare() {
        val r = route(60 to 80.0, 500 to 125.0)
        assertEquals(RealTimes.apply(r).time, RealTimes.timed(r.time, r.cum, r.segmentTimes, r.len), 0.01)
    }

    /** Each service has a correction of its own. */
    @Test fun ownCorrectionForEachService() {
        fun by(p: String) = route(100 to 80.0, 400 to 120.0).also { it.from = p }
        val a = RealTimes.apply(by("mapbox")).time; val b = RealTimes.apply(by("tomtom")).time
        RealTimes.longTt = 10
        assertEquals(a, RealTimes.apply(by("mapbox")).time, 0.01); assertEquals(b * 1.10, RealTimes.apply(by("tomtom")).time, 1.0)
    }
}
