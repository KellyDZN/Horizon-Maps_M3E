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
}
