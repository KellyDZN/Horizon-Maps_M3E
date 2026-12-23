package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RouteAverageTest {
    private val home = LL(48.0, 9.0)
    // about 20 m further north each step
    private fun at(i: Int) = LL(48.0 + i * 0.00018, 8.5)

    @Test fun standingStillDoesNotLowerTheAverage() {
        val a = RouteAverage()
        var v: Double? = null
        for (i in 0..20) v = a.add(home, true, at(i), 20.0, 5.0, i * 1_000_000_000L)
        val moving = v!!
        assertEquals(20.0, moving, 0.5)
        for (i in 21..80) v = a.add(home, true, at(20), 0.0, 5.0, i * 1_000_000_000L)
        assertEquals(moving, v!!, 0.001)
    }

    @Test fun noRouteStartsAgain() {
        val a = RouteAverage()
        for (i in 0..20) a.add(home, true, at(i), 20.0, 5.0, i * 1_000_000_000L)
        assertNull(a.add(null, true, at(21), 20.0, 5.0, 21_000_000_000L))
        assertNull(a.add(home, true, at(22), 20.0, 5.0, 22_000_000_000L))
    }
}
