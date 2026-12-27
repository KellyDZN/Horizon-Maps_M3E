package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class OsmLimitsTest {
    private fun at(m: Double, east: Double = 0.0) = LL(48.0 + m / 111_195.0, 8.0 + east / (111_320 * Math.cos(Math.toRadians(48.0))))
    private val pts = (0..60).map { at(it * 50.0) }
    private val cum = DoubleArray(pts.size) { it * 50.0 }
    private fun way(a: Double, b: Double, kmh: String, east: Double = 0.0, vararg t: Pair<String, String>) = OsmLanes.Way(listOf(at(a, east), at((a + b) / 2, east), at(b, east)), mapOf("highway" to "primary", "maxspeed" to kmh) + t)
    private fun read(ways: List<OsmLanes.Way>) = OsmLimits.sections(ways, pts, cum, 0.0, 3000.0) { t, back -> (t[if (back) "maxspeed:backward" else "maxspeed:forward"] ?: t["maxspeed"])?.toDoubleOrNull() }
        .map { Triple(Math.round(it.off / 10) * 10, Math.round(it.end / 10) * 10, it.ms.toInt()) }

    @Test fun oneAfterTheOther() = assertEquals(listOf(Triple(0L, 1000L, 100), Triple(1000L, 1500L, 70), Triple(1500L, 3000L, 100)),
        read(listOf(way(0.0, 1000.0, "100"), way(1500.0, 1000.0, "70"), way(1500.0, 3000.0, "100"))))

    @Test fun crossingRoadsAndTheOtherCarriagewayDontCount() {
        val cross = OsmLanes.Way(listOf(at(500.0, -200.0), at(500.0, 0.0), at(500.0, 200.0)), mapOf("highway" to "residential", "maxspeed" to "30"))
        assertEquals(listOf(Triple(0L, 2000L, 120)), read(listOf(cross, way(0.0, 2000.0, "120"), way(2000.0, 0.0, "80", 0.0, "oneway" to "yes"))))
    }

    @Test fun theCloserRoadWinsAndEachWayHasItsOwn() {
        assertEquals(listOf(Triple(0L, 2000L, 100)), read(listOf(way(0.0, 2000.0, "50", 11.0), way(0.0, 2000.0, "100", 1.0))))
        assertEquals(listOf(Triple(0L, 900L, 60)), read(listOf(way(900.0, 0.0, "80", 0.0, "maxspeed:backward" to "60"))))
    }

    @Test fun laterPiecesReplaceWhatWasThere() {
        val l = OsmLimits.add(listOf(LimitSec(0.0, 1000.0, 20.0)), listOf(LimitSec(800.0, 1500.0, 20.0), LimitSec(1500.0, 1800.0, 10.0)), 800.0)
        assertEquals(listOf(1500.0, 1800.0), l.map { it.end })
    }
}
