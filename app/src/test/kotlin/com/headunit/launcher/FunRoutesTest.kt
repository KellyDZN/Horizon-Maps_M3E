package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FunRoutesTest {
    private val taste = FunTaste()

    /** A road north, [side] degrees off to the east half way; [towns] as (from, to) in km. */
    private fun road(km: Double, min: Double, side: Double, towns: List<Pair<Double, Double>>, cls: String = "secondary", moto: Pair<Double, Double>? = null): Route {
        val n = (km * 10).toInt()
        val pts = (0..n).map { i -> val f = i.toDouble() / n; LL(48.7 + f * km / 111.2, 8.6 + side * Math.sin(Math.PI * f) + (if (cls == "tertiary") 0.0006 * Math.sin(i * 0.8) else 0.0)) }
        val cum = DoubleArray(pts.size); for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        val len = cum.last(); val k = len / (km * 1000)
        val r = Route(pts, cum, emptyList(), len, min * 60, 0.0)
        val nodes = ArrayList<FunRoutes.Node>()
        nodes += FunRoutes.Node(0.0, cls, false, null)
        if (moto != null) { nodes += FunRoutes.Node(moto.first * 1000 * k, "motorway", true, null); nodes += FunRoutes.Node(moto.second * 1000 * k, cls, false, null) }
        r.parts = FunRoutes.parts(len, nodes, towns.map { (a, b) -> LimitSec(a * 1000 * k, b * 1000 * k, 50 / 3.6) })
        r.joy = FunRoutes.score(r, taste)
        return r
    }

    private val valley get() = road(18.0, 16.0, 0.0, listOf(4.0 to 8.0, 10.0 to 13.0), "primary")
    private val hills get() = road(17.0, 19.0, 0.06, listOf(5.0 to 5.3, 8.0 to 8.3, 12.0 to 12.3), "tertiary")

    @Test fun villagesBeatLongTowns() {
        val a = valley; val b = hills
        assertTrue("valley ${a.joy}", a.joy < 4.0)
        assertTrue("hills ${b.joy}", b.joy > 7.0)
        assertSame(b, FunRoutes.pick(listOf(a, b), 450.0))
        assertNull(FunRoutes.pick(listOf(a, b), 120.0))
    }

    @Test fun townsAreFoundAndSmallGapsJoined() {
        val r = road(10.0, 9.0, 0.0, listOf(2.0 to 3.0, 3.1 to 4.0, 6.0 to 6.05))
        val t = FunRoutes.towns(r.parts)
        assertEquals(1, t.size)
        assertEquals(2000.0, t[0].second - t[0].first, 40.0)
    }

    @Test fun searchKeepsOffTheTownsAndStopsWhenItIsClear() {
        val a = valley; var asked = 0
        val all = FunRoutes.search(listOf(a), taste, 450.0, emptyList()) { pts -> asked++; assertTrue(pts.all { FunRoutes.near(a, it, 60.0) }); listOf(hills) }
        assertEquals(1, asked)
        assertNotNull(FunRoutes.pick(all, 450.0))
    }

    @Test fun searchGivesUpAfterThree() {
        val a = valley; var asked = 0
        val all = FunRoutes.search(listOf(a), taste, 450.0, emptyList()) { asked++; listOf(road(30.0, 40.0, 0.1, emptyList())) }
        assertEquals(3, asked)
        assertNull(FunRoutes.pick(all, 450.0))
    }

    @Test fun longTripKeepsItsMotorway() {
        val a = road(600.0, 360.0, 0.0, listOf(5.0 to 9.0, 590.0 to 594.0), "primary", 20.0 to 580.0)
        val b = road(600.0, 365.0, 0.0, listOf(5.0 to 5.3, 590.0 to 590.3), "tertiary", 20.0 to 580.0)
        assertTrue("${a.joy} ${b.joy}", b.joy > a.joy + 2)
        assertSame(b, FunRoutes.pick(listOf(a, b), 450.0))
        assertEquals(2, FunRoutes.keepOff(a, taste).size)
        assertTrue(FunRoutes.strip(b.parts, b.len).any { it.first == RoadPart.MOTORWAY })
    }

    @Test fun outAndBackIsRefused() {
        val h = hills
        val pts = h.pts + h.pts.reversed().take(60) + h.pts.takeLast(60)
        val cum = DoubleArray(pts.size); for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        val r = Route(pts, cum, emptyList(), cum.last(), 1100.0, 0.0); r.parts = h.parts; r.joy = 9.0
        assertTrue(FunRoutes.retraced(r) > 3000.0)
        assertNull(FunRoutes.pick(listOf(valley, r), 450.0))
    }

    @Test fun shortVillageShowsInTheStrip() {
        val s = FunRoutes.strip(hills.parts, hills.len)
        assertEquals(3, s.count { it.first == RoadPart.TOWN })
        assertEquals(1f, s.sumOf { it.second.toDouble() }.toFloat(), 0.001f)
    }

    /** With live traffic Mapbox names no road classes: numbers, names and limits have to be enough. */
    @Test fun roadsWithoutAClass() {
        assertEquals("primary", FunRoutes.guess("B 463", "")); assertEquals("secondary", FunRoutes.guess("L 353", "Nagolder Straße"))
        assertEquals("tertiary", FunRoutes.guess("K 4307", "")); assertEquals("street", FunRoutes.guess("", "Hauptstraße"))
        val nodes = listOf(FunRoutes.Node(0.0, FunRoutes.guess("", "Hauptstraße"), false, null), FunRoutes.Node(1000.0, FunRoutes.guess("L 353", ""), false, null))
        val parts = FunRoutes.parts(9000.0, nodes, listOf(LimitSec(0.0, 1000.0, 50 / 3.6), LimitSec(1000.0, 9000.0, 100 / 3.6)))
        assertEquals(listOf(RoadPart.TOWN, RoadPart.LAND), parts.map { it.kind })
    }
}
