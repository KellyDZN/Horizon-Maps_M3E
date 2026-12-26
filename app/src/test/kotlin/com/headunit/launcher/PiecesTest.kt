package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PiecesTest {
    /** A road north of [km], bulging [off] degrees east between [a] and [b] (shares of the way). */
    private fun road(km: Double, min: Double, a: Double = 0.0, b: Double = 0.0, off: Double = 0.0, a2: Double = 0.0, b2: Double = 0.0): Route {
        val n = (km * 20).toInt()
        fun bump(f: Double, x: Double, y: Double) = if (y > x && f > x && f < y) Math.sin(Math.PI * (f - x) / (y - x)) else 0.0
        val pts = (0..n).map { val f = it.toDouble() / n; LL(48.6 + f * km / 111.2, 8.6 + off * (bump(f, a, b) + bump(f, a2, b2))) }
        val cum = DoubleArray(pts.size); for (i in 1 until pts.size) cum[i] = cum[i - 1] + Geo.dist(pts[i - 1], pts[i])
        val r = Route(pts, cum, emptyList(), cum.last(), min * 60, 0.0)
        r.parts = FunRoutes.parts(r.len, listOf(FunRoutes.Node(0.0, "secondary", false, null)), emptyList())
        return r
    }
    private val main = road(30.0, 30.0)
    private fun of(alt: Route, most: Double = 180.0) = Pieces.of(Pieces.Line(main), alt, emptyList(), 0, main.time, most, FunTaste(), false)

    @Test fun oneStretchIsFound() {
        val p = of(road(30.0, 31.0, 0.75, 0.95, 0.03))
        assertNotNull(p)
        assertEquals(2, p!!.where); assertEquals(1, p.minutes)
        assertEquals(22_500.0, p.from, 700.0); assertEquals(28_500.0, p.to, 700.0)
    }
    @Test fun tooLongIsLeftOut() = assertNull(of(road(30.0, 36.0, 0.75, 0.95, 0.03)))
    @Test fun anotherRouteAltogetherIsNot() { assertNull(of(road(30.0, 31.0, 0.05, 0.95, 0.05))); assertNull(of(road(30.0, 31.0, 0.05, 0.25, 0.03, 0.7, 0.95))) }
    @Test fun theSameRoadIsNot() = assertNull(of(road(30.0, 30.0)))
    @Test fun spotsKeepOffTheEnds() {
        val s = Pieces.spots(main, 3)
        assertEquals(listOf(0, 1, 2), s.map { it.first })
        assertTrue(s.all { Geo.dist(it.second, main.pts.first()) > 800 && Geo.dist(it.second, main.pts.last()) > 800 })
        assertEquals(listOf(0, 2), Pieces.spots(main, 2).map { it.first })
        assertTrue(Pieces.spots(road(4.0, 5.0), 3).isEmpty())
    }
    @Test fun overlappingOnesAreTidied() {
        val a = of(road(30.0, 31.0, 0.75, 0.95, 0.03))!!; val b = of(road(30.0, 32.0, 0.7, 0.9, 0.04))!!; val c = of(road(30.0, 30.5, 0.05, 0.2, 0.03))!!
        assertEquals(listOf(c, a), Pieces.tidy(listOf(a, b, c)))
    }
    @Test fun longTripsAreQuick() {
        val m = road(600.0, 360.0); val t = System.nanoTime()
        assertNotNull(Pieces.of(Pieces.Line(m), road(600.0, 361.0, 0.97, 0.99, 0.05), emptyList(), 2, m.time, 180.0, FunTaste(), false))
        assertTrue((System.nanoTime() - t) / 1e6 < 3000)
    }
}
