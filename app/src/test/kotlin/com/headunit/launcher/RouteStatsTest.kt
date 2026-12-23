package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RouteStatsTest {
    private val home = LL(48.0, 9.0)
    // about 20 m further north each step
    private fun at(i: Int) = LL(48.0 + i * 0.00018, 8.5)
    private fun sec(i: Int) = i * 1_000_000_000L

    @Test fun standingStillDoesNotLowerTheAverage() {
        val a = RouteStats()
        for (i in 0..20) a.add(home, true, at(i), 20.0, 5.0, sec(i))
        val moving = a.values.avg!!
        assertEquals(20.0, moving, 0.5)
        for (i in 21..80) a.add(home, true, at(20), 0.0, 5.0, sec(i))
        assertEquals(moving, a.values.avg!!, 0.001)
        assertEquals(20.0, a.values.max!!, 0.001)
    }

    @Test fun aSingleJumpIsNotTheTopSpeed() {
        val a = RouteStats()
        for (i in 0..10) a.add(home, true, at(i), if (i == 5) 60.0 else 20.0, 5.0, sec(i))
        assertEquals(20.0, a.values.max!!, 0.001)
    }

    @Test fun minutesGainedAndKeptWhenAStopIsAdded() {
        val a = RouteStats()
        a.eta(home, 1_000_000L, 3600.0, 100_000.0, true)
        // half an hour later with only 20 minutes left: 10 minutes gained
        assertEquals(10, a.eta(home, 2_800_000L, 1200.0, 40_000.0, false).gained)
        a.stopsChanged()
        assertEquals(10, a.eta(home, 2_800_000L, 2400.0, 60_000.0, true).gained)
        assertEquals(5, a.eta(home, 2_800_000L, 2700.0, 60_000.0, false).gained)
    }

    @Test fun noRouteStartsAgain() {
        val a = RouteStats()
        for (i in 0..20) a.add(home, true, at(i), 20.0, 5.0, sec(i))
        assertNull(a.add(null, true, at(21), 20.0, 5.0, sec(21)).avg)
        assertNull(a.add(home, true, at(22), 20.0, 5.0, sec(22)).avg)
    }
}
