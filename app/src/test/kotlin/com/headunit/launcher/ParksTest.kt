package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ParksTest {
    private fun spot(name: String, extra: String, park: String = "") = ParkSpot.of(Nearby(Place(name, "", LL(48.0, 8.0)), 200.0, extra, park = park))

    @Test fun readsWhatTheMapSays() {
        val a = spot("Marktgarage", "€1.80/hr · open 24 h · 180 spaces · Underground")
        assertEquals(ParkSpot.UNDERGROUND, a.kind); assertEquals(true, a.paid); assertEquals("€1.80/hr", a.price); assertEquals(180, a.spaces); assertTrue(a.covered)
        val b = spot("Rathausplatz", "Free · 40 spaces")
        assertEquals(ParkSpot.LOT, b.kind); assertEquals(false, b.paid); assertEquals(40, b.spaces)
        assertEquals(ParkSpot.STREET, spot("Ringstraße", "", "street").kind); assertEquals(null, spot("x", "").paid)
        assertEquals(ParkSpot.GARAGE, spot("Parkhaus Mitte", "Mo-Sa 07:00-20:00").kind); assertEquals("", spot("x", "Mo-Sa 07:00-20:00").price)
    }

    @Test fun minutesFromTheWalk() {
        assertEquals(3, spot("x", "").mins)
        val w = spot("x", "").with(WalkRoute(listOf(LL(48.0, 8.0), LL(48.001, 8.0)), emptyList(), 480.0, 370.0))
        assertEquals(6, w.mins); assertEquals(480.0, w.metres, 0.1)
    }
}
