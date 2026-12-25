package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IncidentMatchTest {
    // straight north, with only three points 1 km apart; then east
    private val lat = 1000.0 / 110_540.0
    private val lon = 1000.0 / (111_320.0 * Math.cos(Math.toRadians(48.0)))
    private fun p(north: Double, east: Double) = LL(48.0 + north * lat, 8.0 + east * lon)
    private val route = Route(listOf(p(0.0, 0.0), p(1.0, 0.0), p(2.0, 0.0), p(2.0, 1.0)), doubleArrayOf(0.0, 1000.0, 2000.0, 3000.0), emptyList(), 3000.0, 180.0, 0.0)
    private fun at(vararg l: LL) = IncidentMatch.offset(route, l.toList(), -200.0, 40_000.0)

    @Test fun roadworksBetweenTwoFarApartPointsAreFound() {
        assertEquals(400.0, at(p(0.4, 0.005), p(0.6, 0.005))!!, 15.0)
        assertEquals(1500.0, at(p(1.5, 0.004))!!, 15.0)
    }

    @Test fun longLineThatStartsBeforeTheRouteCounts() = assertEquals(0.0, at(p(-3.0, 0.0), p(0.7, 0.0))!!, 30.0)

    @Test fun otherRoadsDontCount() {
        // the other way, crossing it, a parallel road, and a point beside it
        assertNull(at(p(0.6, 0.0), p(0.4, 0.0)))
        assertNull(at(p(0.5, -0.5), p(0.5, 0.5)))
        assertNull(at(p(0.4, 0.06), p(0.6, 0.06)))
        assertNull(at(p(0.5, 0.03)))
    }

    @Test fun theSameRoadworksFromTwoSourcesAreShownOnce() {
        fun i(id: String, cat: String, off: Double) = Triple(Incident(id, cat, "", 0, listOf(p(0.0, 0.0))), off, "")
        val m = IncidentMatch.merge(listOf(i("a", "roadWorks", 500.0)), listOf(i("mb-1", "roadWorks", 650.0), i("mb-2", "accident", 650.0), i("mb-3", "roadWorks", 2000.0)))
        assertEquals(listOf("a", "mb-2", "mb-3"), m.map { it.first.id })
    }
}
