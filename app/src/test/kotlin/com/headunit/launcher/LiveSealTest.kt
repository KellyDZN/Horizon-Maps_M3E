package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveSealTest {
    @Test fun `what is locked opens with its key and says nothing without it`() {
        val key = LiveSeal.newKey(); val text = "{\"to\":\"Dresden – Köln\",\"la\":48.5}"
        val a = LiveSeal.seal(text, key); val b = LiveSeal.seal(text, key)
        assertEquals(text, LiveSeal.open(a, key)); assertNotEquals(a, b); assertFalse(a.contains("Dresden"))
        assertTrue(try { LiveSeal.open(a, LiveSeal.newKey()); false } catch (e: java.security.GeneralSecurityException) { true })
        assertTrue(Regex("[A-Za-z0-9_-]+").matches(key + a))
    }

    @Test fun `a line is written the way Google does`() =
        assertEquals("_p~iF~ps|U_ulLnnqC_mqNvxq`@", LiveSeal.line(listOf(LL(38.5, -120.2), LL(40.7, -120.95), LL(43.252, -126.453))))

    @Test fun `a straight road needs two points and a bend keeps its corner`() {
        val straight = List(500) { LL(48.0 + it * 0.0001, 8.0) }
        assertEquals(2, LiveSeal.thin(straight, 5.0, 100).size)
        val bend = straight + List(500) { LL(48.0499, 8.0 + it * 0.0001) }
        val t = LiveSeal.thin(bend, 5.0, 100)
        assertEquals(3, t.size); assertEquals(48.0499, t[1].lat, 1e-9)
        val wild = List(9000) { LL(48.0 + it * 0.0001, 8.0 + (it % 7) * 0.0003) }
        assertTrue(LiveSeal.thin(wild, 5.0, 700).size <= 700)
    }

    @Test fun `each speed has its band`() = assertEquals(listOf(0, 0, 1, 2, 3, 4), listOf(0.0, 49.0, 50.0, 100.0, 130.0, 180.0).map { LiveSeal.band(it / 3.6 + 1e-6) })
}
