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
        assertEquals(79L, a.values.seconds)
    }

    @Test fun aBreakIsLeftOutAgain() {
        val a = RouteStats()
        for (i in 0..100) { a.fix(i); a.eta(home, i * 1000L, 3600.0 - i, 90_000.0, i == 0) }
        for (i in 101..700) { a.fix(i, 0.0, 100); a.eta(home, i * 1000L, 3500.0, 88_000.0, false) }
        assertEquals(false, a.values.running)
        assertEquals(100L, a.values.seconds)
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
        assertEquals(28L, a.values.seconds)
    }

    @Test fun aSingleJumpIsNotTheTopSpeed() {
        val a = RouteStats()
        for (i in 0..10) a.fix(i, if (i == 5) 60.0 else 20.0)
        assertEquals(20.0, a.values.max!!, 0.001)
    }

    @Test fun minutesGainedAndKeptWhenAStopIsAdded() {
        val a = RouteStats()
        a.fix(0); a.fix(1)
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
        assertEquals(780.0, a.ride("Home")!!.metres, 5.0)
        assertNull(a.add(null, true, at(41), 20.0, 5.0, 41_000_000_000L, 41_000L).avg)
        assertNull(a.ride("Home"))
    }

    /** 12 km planned at 20 m/s; drives it a second at a time at the speed given for each place, and hands every figure on. */
    private fun drive(a: RouteStats, from: Double, to: Double, sec: IntArray, bump: Double = 0.0, speed: (Double) -> Double) {
        var x = from
        while (x < to) {
            val v = speed(x)
            x += v; sec[0]++
            step(a, x, v, sec, bump)
        }
    }

    private fun step(a: RouteStats, x: Double, v: Double, sec: IntArray, bump: Double = 0.0, accuracy: Double = 5.0) {
        val left = 12_000.0 - x
        a.add(home, true, LL(50.0 + x / 111_195.0, 8.0), v, accuracy, sec[0] * 1_000_000_000L, sec[0] * 1000L)
        a.eta(home, 1_000_000L + sec[0] * 1000L, left / 20.0 + bump, left, sec[0] == 1) { it / 20.0 + bump }
    }

    @Test fun sectorsFollowTheirOwnPlan() {
        val a = RouteStats(); val sec = intArrayOf(0)
        // two pieces as planned, two fast, two slow, then a jam is reported far ahead: that colours nothing here
        drive(a, 0.0, 2010.0, sec) { 20.0 }
        drive(a, 2020.0, 4010.0, sec) { 30.0 }
        drive(a, 4020.0, 6020.0, sec) { 10.0 }
        drive(a, 6020.0, 8030.0, sec, bump = 600.0) { 20.0 }
        assertEquals(listOf(0, 0, 1, 1, -1, -1, 0, 0), a.values.sectors)
        assertEquals(8030.0 / 12_000.0, a.values.progress.toDouble(), 0.02)
        // about ten minutes later than planned, so the plan is ahead
        assertEquals(true, a.values.gainedSecs - a.values.lostSecs < -600)
        assertEquals(true, a.values.planProgress > a.values.progress)
    }

    @Test fun aBreakIsNeitherLostNorCaughtUp() {
        val a = RouteStats(); val sec = intArrayOf(0)
        drive(a, 0.0, 1500.0, sec) { 20.0 }
        val before = a.values
        for (i in 1..400) { sec[0]++; step(a, 1500.0, 0.0, sec) }
        assertEquals(false, a.values.running)
        assertEquals(before.standing, a.values.standing)
        drive(a, 1500.0, 4100.0, sec) { 20.0 }
        assertEquals(0, a.values.gainedSecs)
        assertEquals(0, a.values.lostSecs)
        assertEquals(listOf(0, 0, 0, 0), a.values.sectors)
        assertEquals(205.0, a.values.seconds.toDouble(), 4.0)
    }

    @Test fun aRedLightIsLostAndCanBeCaughtUp() {
        val a = RouteStats(); val sec = intArrayOf(0)
        drive(a, 0.0, 1500.0, sec) { 20.0 }
        for (i in 1..60) { sec[0]++; step(a, 1500.0, 0.0, sec) }
        assertEquals(60.0, a.values.lostSecs.toDouble(), 5.0)
        assertEquals(60L, a.values.standing)
        drive(a, 1500.0, 4500.0, sec) { 30.0 }
        assertEquals(50.0, a.values.gainedSecs.toDouble(), 10.0)
        assertEquals(60.0, a.values.lostSecs.toDouble(), 20.0)
    }

    @Test fun roughPositionsDontSpeedUpTheClock() {
        val a = RouteStats(); val sec = intArrayOf(0)
        drive(a, 0.0, 1000.0, sec) { 20.0 }
        val was = a.values.seconds
        for (i in 1..20) { sec[0]++; step(a, 1000.0 + i * 20, 20.0, sec, accuracy = 90.0) }
        assertEquals(was + 20, a.values.seconds)
    }

    @Test fun nothingCountsBefore20() {
        val a = RouteStats()
        for (i in 0..60) a.fix(i, 4.5)
        assertEquals(false, a.values.started)
        // a single jump isn't driving
        a.fix(61, 9.0); a.fix(62, 1.0)
        assertEquals(false, a.values.started)
        a.fix(63, 9.0); a.fix(64, 9.0)
        assertEquals(true, a.values.running)
    }

    @Test fun thePauseEndsWhenYouDriveOn() {
        val a = RouteStats()
        for (i in 0..20) a.fix(i)
        val was = a.values.seconds
        a.setPaused(true, 21_500_000_000L)
        // still rolling towards the services: it stays paused
        for (i in 21..30) a.fix(i)
        assertEquals(true, a.values.paused)
        // parked, and shuffling round the car park
        for (i in 31..90) a.fix(i, 0.0, 30)
        for (i in 91..95) a.fix(i, 4.0)
        assertEquals(true, a.values.paused)
        assertEquals(was, a.values.seconds)
        assertEquals(74L, a.values.pausedFor)
        a.fix(96, 15.0); a.fix(97, 15.0)
        assertEquals(false, a.values.paused)
        assertEquals(true, a.values.running)
        a.fix(98, 15.0)
        assertEquals(was + 1, a.values.seconds)
    }

    @Test fun slowTrafficCountsAsAJamButARedLightDoesnt() {
        val a = RouteStats()
        for (i in 0..60) a.fix(i)
        for (i in 61..100) a.fix(i, 0.0, 60)
        for (i in 101..160) a.fix(i)
        assertEquals(0L, a.values.jam)
        for (i in 161..280) a.fix(i, 2.0)
        for (i in 281..300) a.fix(i)
        assertEquals(120L, a.values.jam)
        assertEquals(30, a.values.history.size)
    }

    @Test fun breaksAreAddedUpAndTheLineStaysShort() {
        val a = RouteStats()
        for (i in 0..100) a.fix(i)
        for (i in 101..700) a.fix(i, 0.0, 100)
        assertEquals(599L, a.values.breaks)
        assertEquals(11, a.values.history.size)
        for (i in 701..5000) a.fix(i)
        assertEquals(600L, a.values.breaks)
        assertEquals(true, a.values.history.size in 40..91)
    }

    @Test fun aClosedTripGoesOnWithEverythingItHad() {
        val a = RouteStats()
        for (i in 0..600) { a.fix(i); a.eta(home, i * 1000L, 3600.0 - i * 1.2, 90_000.0 - i * 20, i == 0) { it / 20.0 } }
        val was = a.values; assertEquals(true, was.gained > 0)
        // cut short, the clock of the device starting anew: ten minutes later with another route, ten minutes longer
        val b = RouteStats()
        assertEquals(true, b.take(a.keep(), home, 5_000_000_000L, 600_000L))
        assertEquals(was.seconds, b.values.seconds); assertEquals(was.metres, b.values.metres, 0.1); assertEquals(was.avg!!, b.values.avg!!, 0.01)
        assertEquals(was.gainedSecs, b.values.gainedSecs); assertEquals(was.sectors, b.values.sectors); assertEquals(was.max!!, b.values.max!!, 0.01)
        b.carryOn()
        for (i in 0..100) {
            b.add(home, true, at(700 + i), 20.0, 5.0, (6L + i) * 1_000_000_000L, 1_200_000L + i * 1000L)
            b.eta(home, 1_200_000L + i * 1000L, 3400.0 - i, 70_000.0 - i * 20, i == 0) { it / 20.0 }
        }
        assertEquals(true, b.values.running); assertEquals(was.gained, b.values.gained)
        assertEquals(was.seconds + 100, b.values.seconds)
        assertEquals(false, RouteStats().take("nonsense", home, 1L, 0L))
    }

    @Test fun drivingOnWithoutARouteKeepsTheMinutes() {
        val a = RouteStats()
        for (i in 0..600) { a.fix(i); a.eta(home, i * 1000L, 3600.0 - i * 1.2, 90_000.0 - i * 20, i == 0) }
        val was = a.values
        for (i in 601..900) a.fix(i)
        assertEquals(was.gained, a.values.gained); assertEquals(was.seconds + 300, a.values.seconds)
        a.carryOn()
        for (i in 901..960) { a.fix(i); a.eta(home, i * 1000L, 5000.0 - i, 85_000.0, i == 901) }
        assertEquals(was.gained, a.values.gained)
    }
}
