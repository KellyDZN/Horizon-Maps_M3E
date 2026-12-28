package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LaneRulesTest {
    // a straight road north, a point every 100 m
    private val step = 100.0 / 111_195.0
    private val pts = (0..60).map { LL(49.0 + it * step, 9.0) }
    private val cum = DoubleArray(61) { it * 100.0 }
    private fun p(m: Double, side: Double = 0.0) = LL(49.0 + m / 111_195.0, 9.0 + side / 73_000.0)
    private fun on(from: Double, to: Double, vararg t: Pair<String, String>) = OsmLanes.Way(listOf(p(from), p((from + to) / 2), p(to)), mapOf(*t))
    private fun off(at: Double, vararg t: Pair<String, String>) = OsmLanes.Way(listOf(p(at), p(at + 80, 6.0), p(at + 160, 40.0), p(at + 260, 120.0)), mapOf(*t))
    private fun read(vararg w: OsmLanes.Way) = LaneRules.read(w.toList(), 0.0, 6000.0, OsmLanes.placer(pts, cum, 0.0, 6000.0)!!)
    private fun sec(end: Double, stay: Int, leave: Int) = LaneSec(end - 300, end, List(stay) { Lane(listOf("STRAIGHT"), "STRAIGHT") } + List(leave) { Lane(listOf("SLIGHT_RIGHT"), null) }, way = true)
    private val a6 = on(0.0, 6000.0, "highway" to "motorway", "ref" to "A 6")

    @Test fun interchangesShowAndSmallExitsDoNot() {
        val a = read(a6, off(1000.0, "highway" to "motorway_link", "destination:ref" to "A 81", "destination" to "Stuttgart"),
            off(3000.0, "highway" to "motorway_link", "destination" to "Kirchberg an der Jagst"), off(4500.0, "highway" to "motorway", "ref" to "A 7"))
        assertEquals(LaneRules.Road.MOTORWAY, a.road(3000.0))
        assertEquals(LaneRules.CROSS, a.at(1000.0)); assertEquals(LaneRules.EXIT, a.at(2980.0)); assertEquals(LaneRules.FORK, a.at(4480.0)); assertEquals(null, a.at(2000.0))
        fun main(at: Double, leave: Int = 1) = LaneRules.shown("main", LaneRules.Road.MOTORWAY, a.at(at), sec(at, 2, leave), 9000.0, emptySet(), 4)
        assertTrue(main(1000.0)); assertFalse(main(2980.0)); assertTrue(main(4480.0))
        assertTrue(LaneRules.shown("own", LaneRules.Road.MOTORWAY, LaneRules.EXIT, sec(1.0, 2, 1), 9000.0, setOf(LaneRules.EXIT), 4))
        assertTrue(LaneRules.shown("all", LaneRules.Road.MOTORWAY, LaneRules.EXIT, sec(1.0, 2, 1), 9000.0, emptySet(), 4))
        assertFalse(LaneRules.shown("turns", LaneRules.Road.MOTORWAY, LaneRules.CROSS, sec(1.0, 2, 1), 9000.0, setOf(LaneRules.CROSS), 4))
        // nothing known of it: only where two lanes leave
        assertTrue(main(2000.0, 2)); assertFalse(main(2000.0, 1))
    }

    @Test fun theOwnRoadsNumberAndRestAreasAreNoInterchange() {
        val a = read(a6, off(1000.0, "highway" to "motorway_link", "destination:ref" to "A 6"), off(3000.0, "highway" to "motorway_link", "name" to "Rastplatz Hohenlohe"),
            off(4500.0, "highway" to "motorway_link", "destination:ref" to "B 27;B 39", "lanes" to "2"))
        assertEquals(LaneRules.EXIT, a.at(1000.0)); assertEquals(LaneRules.REST, a.at(3000.0)); assertEquals(LaneRules.BIG_EXIT, a.at(4500.0))
    }

    @Test fun roadsMergingInDoNotCount() {
        val into = OsmLanes.Way(listOf(p(1000.0, 120.0), p(1100.0, 40.0), p(1250.0)), mapOf("highway" to "motorway_link", "destination:ref" to "A 81"))
        assertEquals(null, read(a6, into).at(1250.0))
    }

    @Test fun offTheMotorwayTheSizeAndTheNextTurnCount() {
        val a = read(on(0.0, 3000.0, "highway" to "primary", "ref" to "B 28", "maxspeed" to "100"), on(3000.0, 6000.0, "highway" to "primary", "maxspeed" to "50"), off(1000.0, "highway" to "motorway_link", "destination:ref" to "A 81"))
        assertEquals(LaneRules.Road.MAIN, a.road(1000.0)); assertEquals(LaneRules.Road.TOWN, a.road(5000.0)); assertEquals(LaneRules.SLIP, a.at(1000.0))
        fun main(what: String?, lanes: Int, gap: Double) = LaneRules.shown("main", LaneRules.Road.TOWN, what, sec(1.0, 1, lanes - 1), gap, emptySet(), 2)
        assertTrue(main(null, 4, 3000.0)); assertFalse(main(null, 2, 3000.0)); assertTrue(main(null, 2, 400.0)); assertTrue(main(LaneRules.SLIP, 2, 3000.0))
    }
}
