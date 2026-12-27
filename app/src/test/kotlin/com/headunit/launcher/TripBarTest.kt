package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class TripBarTest {
    @Test fun turnsAheadBecomePoints() {
        // 10 km, 3 km driven: the turn behind, the one right here and the one at the end are left out, and two close ones are one dot
        val b = TripBar(10_000.0, 3_000.0, listOf(1_000.0, 3_050.0, 4_000.0, 4_050.0, 5_000.0, 7_000.0, 8_000.0, 9_000.0, 9_990.0), false, true)
        assertEquals(300, b.at)
        assertEquals(listOf(400, 500, 700, 800), b.points)
    }

    @Test fun nothingToShowWithoutALength() {
        assertEquals(0, TripBar(0.0, 5.0, listOf(1.0), false, true).at)
        assertEquals(emptyList<Int>(), TripBar(0.0, 5.0, listOf(1.0), false, true).points)
    }

    @Test fun trafficBecomesPiecesOfTheWholeBar() {
        val cum = DoubleArray(11) { it * 1000.0 }
        val jams = TripBar.jams(cum, intArrayOf(0, 0, 1, 1, 0, 2, 0, 0, 0, 0), 10_000.0)
        assertEquals(listOf(Triple(200, 400, 1), Triple(500, 600, 2)), jams.map { Triple(it.from, it.to, it.level) })
        val p = TripBar(10_000.0, 0.0, emptyList(), false, true, listOf(5_000.0), jams, 225.0)
        assertEquals(1000, p.pieces.sumOf { it.first }); assertEquals(listOf(500), p.halts); assertEquals(10, p.ring)
        assertEquals(emptyList<TripBar.Jam>(), TripBar.jams(cum, IntArray(0), 10_000.0))
    }
}
