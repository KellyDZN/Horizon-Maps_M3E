package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveLogTest {
    private val rec = DriveRecorder()
    private var now = 1_000_000L
    private var lat = 48.0
    private var left = 10_000.0
    private var other = false

    /** [secs] seconds at [kmh], along a route planned at [plan] km/h. */
    private fun go(secs: Int, kmh: Double, plan: Double = 72.0) = repeat(secs) {
        now += 1000; lat += kmh / 3.6 / 111_195.0; left -= kmh / 3.6
        rec.add(LL(lat, 8.0), kmh / 3.6, 5.0, now)
        rec.progress(left, now, other, false) { it / (plan / 3.6) }
        other = false
    }

    @Test fun asPlannedNothingIsGained() {
        go(300, 72.0)
        val d = rec.data()!!
        assertEquals(6000.0, d.metres, 80.0); assertEquals(20.0, d.avg, 0.3); assertEquals(20.0, d.plan, 0.01)
        assertEquals(0.0, d.b.last() / 10.0, 1.5)
    }

    @Test fun fasterGainsAndLightsCost() {
        go(120, 72.0); go(120, 90.0)
        assertEquals(30.0, rec.data()!!.b.last() / 10.0, 2.0)
        go(40, 0.0); go(30, 72.0)
        val d = rec.data()!!
        assertEquals(-10.0, d.b.last() / 10.0, 3.0)
        assertEquals(1, d.halts.size); assertEquals(40, d.halts[0].secs, 2); assertTrue(!d.halts[0].rest)
        val a = DriveMath.along(d); val p = DriveMath.pieces(d, a)
        assertEquals(12, p.size); assertEquals(d.b.last() / 10.0, p.sum(), 0.2)
        assertTrue(p.joinToString(), p.any { it > 2 } && p.any { it < -20 })
    }

    private fun assertEquals(a: Int, b: Int, by: Int) = assertTrue("$a and $b", Math.abs(a - b) <= by)

    @Test fun aBreakIsNotLostTime() {
        go(120, 72.0); go(600, 0.0); go(60, 72.0)
        val d = rec.data()!!
        assertEquals(600, d.rest, 3); assertEquals(180, d.drive, 4); assertEquals(0.0, d.b.last() / 10.0, 3.0)
        val s = DriveMath.steps(d, DriveMath.along(d), 1.0)
        assertEquals(d.metres, s.first.sum(), 40.0); assertEquals(180.0, s.second.sum(), 5.0)
        assertTrue(DriveMath.overTime(d, 50).count { it < 0 } in 35..42)
    }

    @Test fun aShorterRouteIsGained() {
        go(120, 72.0)
        left -= 1200.0; other = true
        go(60, 72.0)
        assertEquals(60.0, rec.data()!!.b.last() / 10.0, 3.0)
    }

    @Test fun withoutARoute() {
        repeat(100) { now += 1000; lat += 20.0 / 111_195.0; rec.add(LL(lat, 8.0), 20.0, 5.0, now) }
        val d = rec.data()!!
        assertTrue(!d.hasPlan); assertEquals(0, DriveMath.pieces(d, DriveMath.along(d)).size)
        rec.clear(); assertNull(rec.data())
    }

    @Test fun longDrivesAreThinned() {
        repeat(30_000) { now += 1000; lat += 25.0 / 111_195.0; rec.add(LL(lat, 8.0), 25.0, 5.0, now) }
        val d = rec.data()!!
        assertTrue(d.pts.size < 12_000); assertEquals(750_000.0, d.metres, 2000.0)
        assertTrue(d.t.toList().zipWithNext().all { (a, b) -> b >= a })
    }

    @Test fun coloursAndShortStretches() {
        assertEquals(0xFFFF4D4D.toInt(), DriveMath.colour(0.0)); assertEquals(0xFF4FA3FF.toInt(), DriveMath.colour(100.0)); assertEquals(0xFFFF5FC8.toInt(), DriveMath.colour(260.0))
        val along = DoubleArray(10) { it * 100.0 }
        val on = booleanArrayOf(true, true, true, true, false, true, true, true, true, true)
        assertTrue(DriveMath.calm(on, along, 150.0).all { it })
    }
}
