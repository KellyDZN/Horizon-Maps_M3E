package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class HudSpotsTest {
    @Test fun startsFromTheOldSettings() {
        assertEquals("speed,wx|trip,bend", HudSpots.of("", true, true).toString())
        assertEquals("trip,bend,wx|speed", HudSpots.of("speed|trip", false, false).toString())
    }

    @Test fun savedWithoutCurves() = assertEquals("trip,bend,wx|speed", HudSpots.of("trip,wx|speed", false, true).toString())

    @Test fun movesAndSwaps() {
        val s = HudSpots.of("speed,wx|trip", false, false)
        assertEquals("speed|trip,bend,wx", s.move("wx", false).toString())
        assertEquals("trip,wx|speed,bend", s.swap("speed", "trip").toString())
        assertEquals("wx,speed|trip,bend", s.swap("speed", "wx").toString())
        assertEquals(listOf("speed"), s.under("wx"))
    }
}
