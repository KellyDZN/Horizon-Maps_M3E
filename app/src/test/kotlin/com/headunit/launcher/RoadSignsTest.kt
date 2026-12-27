package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RoadSignsTest {
    @Test fun knowsRoadNumbers() {
        for (s in listOf("L 353", "A81", "B 28", "K 4337", "E 41", "St 2091", "M25").map { it.uppercase() }) assertTrue(s, RoadSigns.isRef(s))
        for (s in listOf("Ringstraße", "Straße des 17. Juni", "Hauptstraße 12", "")) assertFalse(s, RoadSigns.isRef(s))
    }

    @Test fun signFollowsTheRoad() {
        assertEquals(RoadSigns.Kind.MOTORWAY, RoadSigns.kind("A 81"))
        assertEquals(RoadSigns.Kind.FEDERAL, RoadSigns.kind("B 28", "primary"))
        assertEquals(RoadSigns.Kind.OTHER, RoadSigns.kind("L 353", "secondary"))
        assertEquals(RoadSigns.Kind.OTHER, RoadSigns.kind("A 36", "trunk"))
        assertEquals(RoadSigns.Kind.MOTORWAY, RoadSigns.kind("M25", "motorway"))
    }

    @Test fun bareNumbersGetTheirLetter() {
        assertEquals("A 81", RoadSigns.full("81", "motorway", "DE")); assertEquals("B 28", RoadSigns.full("28", "primary", "DE")); assertEquals("B 463", RoadSigns.full("463", "trunk", "DE"))
        assertEquals("353", RoadSigns.full("353", "secondary", "DE")); assertEquals("L 353", RoadSigns.full("L 353", "primary", "DE")); assertEquals("28", RoadSigns.full("28", "primary", "US"))
        assertEquals("K 4725", RoadSigns.spaced("K4725", false)); assertEquals("M25", RoadSigns.spaced("M25", true)); assertEquals("L 353", RoadSigns.spaced("L 353", false))
    }

    @Test fun splitsStreetNumberAndSign() {
        fun l(s: String, r: String = "", g: String = "") = RoadSigns.line(s, r, g).let { it.ref + "|" + it.name }
        assertEquals("L 353|Nagold", l("L 353", "", "Nagold"))
        assertEquals("B 28|Freudenstädter Straße", l("Freudenstädter Straße", "B 28"))
        assertEquals("|Ringstraße", l("Ringstraße"))
        assertEquals("A 81|Stuttgart", l("A 81 / E 41", "", "A 81: Stuttgart, Heilbronn"))
    }

    @Test fun overviewJoinsAndDropsBits() {
        val p = { r: String, n: String, t: String, km: Double -> RouteLegs.Part(r, n, t, km * 1000) }
        val legs = RouteLegs.of(listOf(p("", "Ringstraße", "", 0.3), p("L 353", "", "", 1.5), p("L 353", "", "Nagold", 6.0), p("", "Kreisel", "", 0.1), p("L 353", "", "", 2.0),
            p("B 28", "", "Herrenberg", 17.0), p("A 81", "", "Stuttgart", 30.0), p("A 81", "", "Heilbronn", 58.0), p("", "Zielweg", "", 0.2)))
        assertEquals(listOf("L 353 Nagold", "B 28 Herrenberg", "A 81 Heilbronn"), legs.map { it.ref + " " + it.name })
        assertEquals(115.1, legs.sumOf { it.len } / 1000, 0.01)
        assertTrue(RouteLegs.of((1..40).map { p("K $it", "", "", 5.0) }).size <= 9)
        assertEquals(1, RouteLegs.of(listOf(p("", "Weg", "", 0.2))).size)
    }

    @Test fun lettersKeepTheirEdge() {
        // a 10 x 10 block inside a 16 x 16 picture, drawn 4 times too large: the edge lies at the map's 192 of 255
        val k = 4; val n = 16
        val ink = BooleanArray(n * k * n * k) { val x = it % (n * k) / k; val y = it / (n * k) / k; x in 3..12 && y in 3..12 }
        val f = GlyphSdf.field(ink, n, n, k)
        fun at(x: Int, y: Int) = f[y * n + x].toInt() and 0xFF
        assertTrue(at(3, 8) in 192..220); assertTrue(at(2, 8) in 160..191)
        assertEquals(at(3, 8).toDouble(), at(12, 8).toDouble(), 2.0); assertEquals(at(8, 3).toDouble(), at(3, 8).toDouble(), 2.0)
        assertTrue(at(8, 8) > at(4, 8)); assertTrue(at(0, 8) < at(2, 8))
        val pbf = GlyphSdf.pack("A", "0-255", listOf(GlyphSdf.Glyph(65, 10, 10, -1, -8, 12, f)))
        assertEquals(0x0A, pbf[0].toInt()); assertTrue(pbf.size > 256)
    }
}
