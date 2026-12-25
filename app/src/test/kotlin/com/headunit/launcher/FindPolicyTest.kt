package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class FindPolicyTest {
    private fun i(price: Double?, mins: Int, dist: Double) = FindPolicy.Item(price, mins, dist)
    private fun of(vararg l: FindPolicy.Item) = FindPolicy.best(l.toList()).map { it.index to it.why }

    @Test fun cheapestThenLeastDetour() = assertEquals(listOf(1 to "cheap", 0 to "quick"), of(i(200.9, 1, 2800.0), i(198.9, 3, 3200.0), i(203.9, 2, 11000.0)))
    @Test fun theSamePlaceIsNotShownTwice() = assertEquals(listOf(0 to "cheap", 2 to "quick"), of(i(198.9, 1, 2800.0), i(200.9, 5, 3200.0), i(null, 2, 9000.0)))
    @Test fun withoutPrices() = assertEquals(listOf(1 to "quick", 0 to "near"), of(i(null, 4, 500.0), i(null, 1, 900.0), i(null, 2, 700.0)))
    @Test fun withoutTimes() = assertEquals(listOf(1 to "near"), of(i(null, -1, 900.0), i(null, -1, 500.0)))
    @Test fun oneOrNone() { assertEquals(listOf(0 to "cheap"), of(i(1.0, 1, 1.0))); assertEquals(emptyList<Any>(), of()) }
}
