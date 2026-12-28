package com.headunit.launcher

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurveFitTest {
    /** (metres, degrees to the right), from below. */
    private fun shape(vararg parts: Pair<Int, Int>): FloatArray {
        val out = ArrayList<Float>(); var x = 0.0; var y = 0.0; var h = 0.0; out += 0f; out += 0f
        for ((len, turn) in parts) { val n = len / 5; repeat(n) { h += turn.toDouble() / n; x += 5 * sin(Math.toRadians(h)); y += 5 * cos(Math.toRadians(h)); out += x.toFloat(); out += y.toFloat() } }
        return out.toFloatArray()
    }
    private val all = listOf(shape(300 to 0), shape(100 to 0, 90 to 90, 100 to 0), shape(60 to 0, 60 to -90, 60 to 0), shape(60 to 0, 60 to 175, 60 to 0), shape(40 to 0, 80 to -200, 40 to 0),
        shape(50 to 0, 80 to 60, 80 to -60, 50 to 0), shape(100 to 0, 200 to 25), shape(20 to 0, 200 to -120, 100 to 0), shape(320 to 60), shape(30 to 90, 30 to 90, 80 to 0))

    @Test fun neverInTheRing() {
        for ((q, s) in all.withIndex()) {
            val f = Curves.fit(s, 6.4f); val n = s.size / 2; var big = 0f
            for (i in 0 until n) { val x = f.x + s[i * 2] * f.k; val y = f.y - s[i * 2 + 1] * f.k
                // (the ring's inner edge is 38.5 from the middle, the line 3.2 wide each way and its edge 1 more)
                assertTrue("$q", hypot(x - 52, y - 52) + 4.2f <= 38.5f); assertTrue("$q", y + 4.2f <= 59f); big = maxOf(big, hypot(x - (f.x), y - f.y)) }
            assertTrue("$q too small $big", big > 14f)
        }
    }

    @Test fun roadAhead() {
        val x = FloatArray(100); val y = FloatArray(100) { it * 10f }
        val c = Curves.Course(emptyList(), y, x)
        val s = Curves.ahead(c, 200.0); assertTrue(Curves.straight(s)); assertTrue(s[s.size - 1] > 300f && kotlin.math.abs(s[s.size - 2]) < 1f)
        assertFalse(Curves.straight(shape(100 to 0, 200 to 40)))
        assertTrue(Curves.ahead(c, 5000.0).size >= 4)
    }
}
