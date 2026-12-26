package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaceKindTest {
    private fun g(cat: String, name: String, sub: String = "", key: String = "") = PlaceKind.group(cat, name, sub, key, false)

    @Test fun serviceSaysSo() {
        assertEquals(PlaceKind.SHOP, g(PlaceKind.mapbox("poi", "restaurant"), "Bahnhof 1"))
        assertEquals(PlaceKind.TOWN, g(PlaceKind.mapbox("place", ""), "Horb"))
        assertEquals(PlaceKind.ADDRESS, g(PlaceKind.osm("highway", "residential"), "Sandweg"))
        assertEquals(PlaceKind.TOWN, g(PlaceKind.osm("place", "village"), "Sulz"))
    }

    @Test fun toldFromTheName() {
        assertEquals(PlaceKind.ADDRESS, g("", "Sandweg 12", "72202 Nagold"))
        assertEquals(PlaceKind.ADDRESS, g("", "Sandweg 12 b", "72202 Nagold"))
        assertEquals(PlaceKind.ADDRESS, g("", "28 Wren Gardens", "Alder Holt", "28wrengardens"))
        assertEquals(PlaceKind.TOWN, g("", "Sasbach", "Ortenaukreis, Deutschland"))
        assertEquals(PlaceKind.SHOP, g("", "Aral", "Hauptstr. 4, 72160 Horb"))
    }

    @Test fun signs() {
        assertEquals("food", PlaceKind.sign("poi:restaurant,food"))
        assertEquals("parking", PlaceKind.sign("poi:parking_lot"))
        assertEquals("park", PlaceKind.sign("poi:nature_reserve"))
        assertEquals("", PlaceKind.sign("poi:clothing_store"))
        assertEquals("", PlaceKind.sign("town"))
    }
}
