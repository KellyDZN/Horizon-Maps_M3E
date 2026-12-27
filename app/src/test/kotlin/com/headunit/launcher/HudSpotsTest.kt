package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class HudSpotsTest {
    @Test fun startsFromTheOldSettings() {
        assertEquals("speed,wx|trip", HudSpots.of("", true, true).toString())
        assertEquals("trip,wx|speed", HudSpots.of("speed|trip", false, false).toString())
    }

    @Test fun movesAndSwaps() {
        val s = HudSpots.of("speed,wx|trip", false, false)
        assertEquals("speed|trip,wx", s.move("wx", false).toString())
        assertEquals("trip,wx|speed", s.swap("speed", "trip").toString())
        assertEquals("wx,speed|trip", s.swap("speed", "wx").toString())
        assertEquals(listOf("speed"), s.under("wx"))
    }
}
