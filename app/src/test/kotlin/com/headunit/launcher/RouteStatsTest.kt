package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RouteStatsTest {
    private val home = LL(48.0, 9.0)
    // about 20 m further north each step
    private fun at(i: Int) = LL(48.0 + i * 0.00018, 8.5)
    private fun RouteStats.fix(i: Int, speed: Double = 20.0, place: Int = i) = add(home, true, at(place), speed, 5.0, (i + 1) * 1_000_000_000L, i * 1000L + 1)

    @Test fun nothingCountsBelowTenKmh() {
        val a = RouteStats()
        for (i in 0..60) a.fix(i, 2.0)
        assertEquals(false, a.values.running)
        assertEquals(0L, a.values.seconds)
        assertNull(a.values.avg)
    }

    @Test fun aShortStopKeepsCountingWithoutLoweringTheAverage() {
        val a = RouteStats()
        for (i in 0..20) a.fix(i)
        for (i in 21..80) a.fix(i, 0.0, 20)
        assertEquals(true, a.values.running)
        assertEquals(20.0, a.values.avg!!, 0.5)
        assertEquals(80L, a.values.seconds)
    }

    @Test fun aBreakIsLeftOutAgain() {
        val a = RouteStats()
        for (i in 0..100) { a.fix(i); a.eta(home, i * 1000L, 3600.0 - i, 90_000.0, i == 0) }
        for (i in 101..700) { a.fix(i, 0.0, 100); a.eta(home, i * 1000L, 3500.0, 88_000.0, false) }
        assertEquals(false, a.values.running)
        assertEquals(101L, a.values.seconds)
        assertEquals(0, a.values.gained)
        // off again after ten minutes: still nothing lost
        a.fix(701, 20.0, 101)
        assertEquals(0, a.eta(home, 701_000L, 3500.0, 88_000.0, false).gained)
    }

    @Test fun thePauseButtonHoldsTheFigures() {
        val a = RouteStats()
        for (i in 0..20) a.fix(i)
        a.setPaused(true, 21_000_000_000L)
        val held = a.values
        for (i in 21..50) a.fix(i)
        assertEquals(held.seconds, a.values.seconds)
        a.setPaused(false, 51_000_000_000L)
        for (i in 51..60) a.fix(i)
        assertEquals(true, a.values.running)
        assertEquals(29L, a.values.seconds)
    }

    @Test fun aSingleJumpIsNotTheTopSpeed() {
        val a = RouteStats()
        for (i in 0..10) a.fix(i, if (i == 5) 60.0 else 20.0)
        assertEquals(20.0, a.values.max!!, 0.001)
    }

    @Test fun minutesGainedAndKeptWhenAStopIsAdded() {
        val a = RouteStats()
        a.fix(0)
        a.eta(home, 1_000_000L, 3600.0, 100_000.0, true)
        // half an hour later with only 20 minutes left: 10 minutes gained
        assertEquals(10, a.eta(home, 2_800_000L, 1200.0, 40_000.0, false).gained)
        a.stopsChanged()
        assertEquals(10, a.eta(home, 2_800_000L, 2400.0, 60_000.0, true).gained)
        assertEquals(5, a.eta(home, 2_800_000L, 2700.0, 60_000.0, false).gained)
    }

    @Test fun noRouteStartsAgain() {
        val a = RouteStats()
        for (i in 0..40) a.fix(i)
        assertEquals(800.0, a.ride("Home")!!.metres, 5.0)
        assertNull(a.add(null, true, at(41), 20.0, 5.0, 41_000_000_000L, 41_000L).avg)
        assertNull(a.ride("Home"))
    }
}
