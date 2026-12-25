package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteWeatherTest {
    private fun p(f: Double, vararg c: Pair<String, Int>) = RouteWeather.Point(f, LL(48.0 + f, 8.0), 0L, 1.0, 3, true, mapOf(*c))
    private fun w(ice: Int, rain: Int = 0, snow: Int = 0) = RouteWeather(listOf(p(0.0), p(0.5, "ice" to ice, "rain" to rain, "snow" to snow), p(1.0)))

    @Test fun slipperyAndRainAreAlwaysThere() = assertEquals(setOf("ice", "rain"), RouteWeather.kinds(listOf(w(0))).toSet())
    @Test fun snowOnlyWhenLikely() {
        assertTrue("snow" in RouteWeather.kinds(listOf(w(0), w(0, 0, 40))))
        assertTrue("snow" !in RouteWeather.kinds(listOf(w(0, 0, 10))))
    }
    @Test fun theLikeliestFirst() = assertEquals("rain", RouteWeather.kinds(listOf(w(10, 80))).first())
    @Test fun betterOnlyWhenClearly() {
        assertEquals(1, RouteWeather.better(listOf(w(40), w(10), w(55)), 0, "ice"))
        assertEquals(-1, RouteWeather.better(listOf(w(40), w(35)), 0, "ice"))
        assertEquals(-1, RouteWeather.better(listOf(w(40), null), 0, "ice"))
    }
    @Test fun shownKeepsTheWorstPoint() {
        val r = RouteWeather((0..8).map { p(it / 8.0, "ice" to if (it == 7) 60 else 0, "rain" to if (it == 2) 70 else 5) })
        val s = r.shown(listOf("ice", "rain"))
        assertEquals(listOf(0.0, 2 / 8.0, 7 / 8.0, 1.0), s.map { it.frac })
        assertEquals(4, RouteWeather((0..8).map { p(it / 8.0) }).shown(listOf("ice", "rain")).size)
    }
    @Test fun aRoutesTimeGoesWhereItsAlone() {
        val a = (0..100).map { LL(48.0 + it / 100.0, 8.0) }
        val b = (0..100).map { LL(48.0 + it / 100.0, 8.0 + if (it in 40..60) 0.2 else 0.0) }
        val s = RouteWeather.spots(listOf(a, b))
        assertTrue(s[1]!!.lon > 8.1)
        assertTrue(RouteWeather.spots(listOf(a))[0]!!.lat in 48.3..48.7)
        assertEquals(null, RouteWeather.spots(listOf(emptyList<LL>(), a))[0])
    }
    @Test fun fracsFitTheLength() { assertEquals(4, RouteWeather.fracs(900.0).size); assertEquals(9, RouteWeather.fracs(500_000.0).size) }
}
