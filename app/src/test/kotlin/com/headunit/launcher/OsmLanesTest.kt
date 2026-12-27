package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class OsmLanesTest {
    private fun at(m: Double, east: Double = 0.0) = LL(48.0 + m / 111_195.0, 8.0 + east / (111_320 * Math.cos(Math.toRadians(48.0))))
    // three kilometres north
    private val pts = (0..60).map { at(it * 50.0) }
    private val cum = DoubleArray(pts.size) { it * 50.0 }
    private fun way(a: Double, b: Double, lanes: String, vararg t: Pair<String, String>) = OsmLanes.Way(listOf(at(a), at((a + b) / 2), at(b)), mapOf("highway" to "motorway", "turn:lanes" to lanes) + t)
    private fun used(s: LaneSec) = s.lanes.map { it.follow ?: "-" }

    @Test fun passedStraightOnAndAtTheTurn() {
        val l = OsmLanes.sections(listOf(way(500.0, 800.0, "none|none|slight_right"), way(800.0, 900.0, "none|none|slight_right"), way(1700.0, 2000.0, "through|through;right|right")),
            pts, cum, listOf(Step(2000.0, "KEEP_RIGHT", "A 5", "")), 0.0, 3000.0)
        assertEquals(2, l.size)
        assertEquals(listOf("STRAIGHT", "STRAIGHT", "-"), used(l[0])); assertEquals(900.0, l[0].end, 3.0); assertEquals(true, l[0].way)
        assertEquals(listOf("-", "RIGHT", "RIGHT"), used(l[1])); assertEquals(false, l[1].way)
    }

    @Test fun aSlipRoadStartsTheTurnThatComesLater() {
        val link = OsmLanes.Way(listOf(at(1000.0), at(1400.0)), mapOf("highway" to "motorway_link", "oneway" to "yes"))
        val steps = listOf(Step(1400.0, "KEEP_RIGHT", "A 5", ""))
        assertEquals(listOf("-", "-", "SLIGHT_RIGHT"), used(OsmLanes.sections(listOf(way(700.0, 1000.0, "||slight_right"), link), pts, cum, steps, 0.0, 3000.0).single()))
        assertEquals(listOf("STRAIGHT", "STRAIGHT", "-"), used(OsmLanes.sections(listOf(way(700.0, 1000.0, "||slight_right")), pts, cum, steps, 0.0, 3000.0).single()))
    }

    @Test fun theOtherCarriagewayAndCrossingRoadsDontCount() {
        val back = way(900.0, 600.0, "left|through"); val side = OsmLanes.Way(listOf(at(500.0, -200.0), at(500.0, 200.0)), mapOf("highway" to "primary", "turn:lanes" to "left|through"))
        assertEquals(0, OsmLanes.sections(listOf(back, side), pts, cum, emptyList(), 0.0, 3000.0).size)
    }

    @Test fun theServicesOwnLanesComeFirst() {
        fun s(end: Double, osm: Boolean) = LaneSec(end - 100, end, emptyList(), osm = osm)
        assertEquals(listOf(false, true), OsmLanes.fill(listOf(s(500.0, false)), listOf(s(520.0, true), s(900.0, true))).map { it.osm })
    }
}
