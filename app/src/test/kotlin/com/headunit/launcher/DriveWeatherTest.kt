package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveWeatherTest {
    private fun p(left: Double, min: Int, rain: Int = 0, mm: Double = 0.0, ice: Int = 0) =
        RouteWeather.Point(1 - left / 80_000.0, LL(51.0, 9.0), min * 60_000L, 2.0, 0, true, mapOf("rain" to rain, "ice" to ice), mm, 0.0, 0.0, left)

    @Test fun rainAheadIsFoundWithItsWorstHour() {
        val way = listOf(p(60_000.0, 0), p(48_000.0, 10, 85, 0.8), p(36_000.0, 20, 85, 2.4), p(24_000.0, 30), p(0.0, 50))
        val a = RouteWeather.next(way, 60_000.0)!!
        assertEquals("rain", a.kind); assertEquals(12_000.0, a.far, 1.0); assertEquals(2.4, a.worst.mm, 0.01); assertEquals(20, a.mins)
    }

    @Test fun iceComesFirstWhenBothBeginTogether() {
        val way = listOf(p(30_000.0, 0), p(20_000.0, 10, 90, 1.0, 70), p(0.0, 30))
        assertEquals("ice", RouteWeather.next(way, 30_000.0)!!.kind)
    }

    @Test fun nothingAheadAndNothingBehindYou() {
        assertNull(RouteWeather.next(listOf(p(30_000.0, 0), p(0.0, 30)), 30_000.0))
        assertNull(RouteWeather.next(listOf(p(90_000.0, 0, 90, 2.0), p(60_000.0, 30), p(0.0, 60)), 50_000.0))
    }

    @Test fun looksReachTheEndAndStayFew() {
        for (len in listOf(1_000.0, 20_000.0, 150_000.0, 900_000.0)) { val l = RouteWeather.looks(len); assertEquals(len, l.last(), 0.1); assertTrue(l.size <= 16); assertEquals(l.sorted(), l) }
    }

    @Test fun theOpenedCardShowsFivePlaces() {
        val way = (0..8).map { p(80_000.0 - it * 10_000.0, it * 8, it * 10) }
        val s = RouteWeather(way).shown(listOf("rain", "ice"), 5)
        assertEquals(5, s.size); assertEquals(way.first(), s.first()); assertEquals(way.last(), s.last()); assertEquals(s.sortedByDescending { it.left }, s)
    }
}
