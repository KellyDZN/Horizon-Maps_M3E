package com.headunit.launcher

import kotlin.math.cos
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CurvesTest {
    /** A road that goes on straight or along an arc: (metres, degrees to the right). */
    private fun road(vararg parts: Pair<Double, Double>): Route {
        var e = 0.0; var n = 0.0; var h = 0.0; val pts = ArrayList<LL>(); val cum = ArrayList<Double>(); var d = 0.0
        fun put() { pts += LL(48.0 + n / 111_195.0, 8.0 + e / (111_195.0 * cos(Math.toRadians(48.0)))); cum += d }
        put()
        for ((len, turn) in parts) { val k = (len / 4).toInt(); repeat(k) { h += turn / k; e += len / k * sin(Math.toRadians(h)); n += len / k * cos(Math.toRadians(h)); d += len / k; put() } }
        return Route(pts, cum.toDoubleArray(), listOf(Step(0.0, "DEPART", "", ""), Step(d, "ARRIVE", "", "")), d, d / 20, 0.0)
    }

    @Test fun rightAngleComesFromBelowAndLeavesToTheRight() {
        val c = Curves.of(road(400.0 to 0.0, 95.0 to 90.0, 400.0 to 0.0)).curves.single()
        assertTrue(c.right); assertEquals(Curves.TIGHT, c.level); assertEquals(400.0, c.start, 25.0)
        val s = c.shape; val n = s.size
        assertEquals(0f, s[2], 1.5f); assertTrue(s[3] > 2f)
        assertTrue(s[n - 2] > 40f); assertEquals(s[n - 1], s[n - 3], 2f)
    }

    @Test fun anSIsOne() {
        val c = Curves.of(road(300.0 to 0.0, 80.0 to 60.0, 80.0 to -60.0, 300.0 to 0.0)).curves.single()
        assertTrue(c.s); assertTrue(c.right)
    }

    @Test fun hairpinAndGentle() {
        assertEquals(Curves.HAIRPIN, Curves.of(road(300.0 to 0.0, 50.0 to 178.0, 300.0 to 0.0)).curves.single().level)
        assertEquals(Curves.EASY, Curves.of(road(300.0 to 0.0, 110.0 to 35.0, 300.0 to 0.0)).curves.single().level)
        assertEquals(0, Curves.of(road(1000.0 to 3.0)).curves.size)
    }

    @Test fun theNextOne() {
        val l = Curves.of(road(300.0 to 0.0, 95.0 to 90.0, 400.0 to 0.0, 95.0 to -90.0, 300.0 to 0.0)).curves
        assertEquals(2, l.size); assertEquals(l[0], Curves.next(l, 100.0)); assertEquals(l[1], Curves.next(l, 500.0)); assertEquals(null, Curves.next(l, 1100.0))
    }
}
