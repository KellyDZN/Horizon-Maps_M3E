package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherHintsTest {
    private fun h(temp: Double, chance: Int, code: Int = 3, mm: Double = 0.0, snow: Double = 0.0, gust: Double = 10.0, humid: Int = 60) = WeatherHints.Hour(0L, temp, code, chance, mm, snow, gust, humid)
    private fun kinds(l: List<WeatherHints.Hour>) = WeatherHints.of(l).map { it.kind }

    @Test fun aQuietDayStaysDry() = assertEquals(listOf(WeatherHints.Hint("dry", 95, 0, 11, false), WeatherHints.Hint("ice", 0, 0, 11, true)), WeatherHints.of(List(12) { h(15.0, 5) }))
    @Test fun rainWithItsHours() = assertEquals(listOf(WeatherHints.Hint("rain", 80, 2, 4, false, amount = 2.3), WeatherHints.Hint("ice", 0, 0, 5, true)),
        WeatherHints.of(listOf(h(9.0, 0), h(9.0, 10), h(8.0, 60, 61, 1.0), h(8.0, 80, 61, 1.0), h(8.0, 45, 61, 0.3), h(8.0, 5))))
    @Test fun rainThenFrostIsSlippery() {
        val l = WeatherHints.of(listOf(h(4.0, 80, 61, 1.0), h(2.0, 60, 61, 0.5), h(0.0, 20), h(-1.0, 0), h(-2.0, 0)))
        assertEquals(setOf("rain", "ice"), l.map { it.kind }.toSet())
        assertTrue(l.first { it.kind == "ice" }.let { it.guess && it.percent in 40..90 })
    }
    @Test fun coldAndDryIsNotSlippery() = assertEquals(0, WeatherHints.of(List(6) { h(-5.0, 0, humid = 50) }).last { it.kind == "ice" }.percent)
    @Test fun severalAtOnce() = assertEquals(setOf("snow", "ice", "wind"), kinds(List(6) { h(-1.0, 70, 73, 1.0, 0.5, 70.0, 90) }).toSet())
    @Test fun windOnADryDay() = assertEquals(listOf("wind", "dry", "ice"), kinds(List(6) { h(12.0, 5, gust = 65.0) }))
    @Test fun nothingKnown() = assertEquals(emptyList<Any>(), WeatherHints.of(emptyList()))
}
