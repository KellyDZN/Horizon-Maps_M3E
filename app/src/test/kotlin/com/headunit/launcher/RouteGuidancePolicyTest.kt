package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Test

class RouteGuidancePolicyTest {
    private fun step(maneuver: String) = Step(100.0, maneuver, "", "")

    @Test fun ordinaryRoutesKeepProviderWaypointInstructions() {
        val steps = listOf(step("TURN_LEFT"), step("WAYPOINT_REACHED"), step("WAYPOINT_LEFT"))
        assertEquals(steps, RouteGuidancePolicy.guidanceSteps(steps, isMyRoute = false))
    }

    @Test fun savedMyRoutesHideOnlyIntermediateWaypointMarkers() {
        val steps = listOf(
            step("DEPART"),
            step("WAYPOINT_REACHED"),
            step("TURN_LEFT"),
            step("WAYPOINT_LEFT"),
            step("ARRIVE")
        )
        assertEquals(
            listOf("DEPART", "TURN_LEFT", "ARRIVE"),
            RouteGuidancePolicy.guidanceSteps(steps, isMyRoute = true).map { it.maneuver }
        )
    }

    @Test fun waypointMarkerMatchingIsCaseInsensitive() {
        val steps = listOf(step("waypoint_reached"), step("Waypoint_Left"), step("TURN_RIGHT"))
        assertEquals(
            listOf("TURN_RIGHT"),
            RouteGuidancePolicy.guidanceSteps(steps, isMyRoute = true).map { it.maneuver }
        )
    }

    @Test
    fun turningLanesPassedStraightOnAreFoundOnlyWellBeforeTheTurn() {
        fun sec(end: Double, vararg d: String) = LaneSec(end - 100, end, d.map { Lane(listOf(it), null) })
        val a = sec(900.0, "LEFT", "STRAIGHT", "STRAIGHT"); val plain = sec(500.0, "STRAIGHT", "STRAIGHT"); val turn = sec(2000.0, "STRAIGHT", "RIGHT")
        val l = listOf(plain, a, turn)
        org.junit.Assert.assertSame(a, RouteGuidancePolicy.passing(l, 100.0, 2000.0, 1000.0))
        org.junit.Assert.assertNull(RouteGuidancePolicy.passing(l, 950.0, 2000.0, 1500.0))
        org.junit.Assert.assertNull(RouteGuidancePolicy.passing(l, 100.0, 2000.0, 300.0))
    }

    @Test fun lanesThatEndBeforeAMotorwaySplitBelongToItOnlyOnItsSide() {
        fun sec(end: Double, use: String) = LaneSec(end - 300, end, listOf(Lane(listOf("STRAIGHT"), if (use == "STRAIGHT") use else null), Lane(listOf(use), use), Lane(listOf("LEFT"), null)), way = true)
        val right = sec(1700.0, "SLIGHT_RIGHT")
        org.junit.Assert.assertSame(right, RouteGuidancePolicy.early(listOf(sec(900.0, "SLIGHT_RIGHT"), right), 100.0, 2000.0, "KEEP_RIGHT", 500.0))
        org.junit.Assert.assertNull(RouteGuidancePolicy.early(listOf(right), 100.0, 2000.0, "KEEP_LEFT", 500.0))
        org.junit.Assert.assertNull(RouteGuidancePolicy.early(listOf(sec(1700.0, "STRAIGHT")), 100.0, 2000.0, "KEEP_RIGHT", 500.0))
        org.junit.Assert.assertNull(RouteGuidancePolicy.early(listOf(right), 1720.0, 2000.0, "KEEP_RIGHT", 500.0))
    }

    @Test fun arrowGoesOnUntilTheRoadHasTurned() {
        // the turn is given at 100 m, the road goes straight on for 40 m more and then bends left over 20 m
        val wide = { o: Double -> if (o < 140) 0.0 else if (o < 160) 360.0 - (o - 140) * 4.0 else 280.0 }
        val at = RouteGuidancePolicy.arrowTurned(100.0, 1000.0, 38.0, wide)
        org.junit.Assert.assertTrue("$at", at in 154.0..166.0)
        // a sharp corner right at the turn
        org.junit.Assert.assertTrue(RouteGuidancePolicy.arrowTurned(100.0, 1000.0, 38.0) { if (it < 100) 0.0 else 270.0 } in 100.0..104.0)
        // no bend at all: left where the turn is
        org.junit.Assert.assertEquals(100.0, RouteGuidancePolicy.arrowTurned(100.0, 1000.0, 38.0) { 0.0 }, 0.01)
    }
}
