package com.headunit.launcher

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CornerViewTest {
    @Test fun waitingAtTheStopLineStaysPut() {
        // north, a left turn 9 m ahead, standing
        assertTrue(CornerView.hold(0.0, doubleArrayOf(0.0, 270.0, 270.0, 270.0), null))
        // rolling up to it, still driving north
        assertTrue(CornerView.hold(2.0, doubleArrayOf(0.0, 0.0, 0.0, 270.0), 358.0))
    }
    @Test fun turnsWithTheCar() {
        assertFalse(CornerView.hold(0.0, doubleArrayOf(270.0, 270.0, 270.0, 270.0), 300.0))
    }
    @Test fun bendsAndStraightRoadsAreAsBefore() {
        assertFalse(CornerView.hold(0.0, doubleArrayOf(0.0, 0.0, 0.0, 0.0), null))
        assertFalse(CornerView.hold(350.0, doubleArrayOf(355.0, 2.0, 10.0, 20.0), 352.0))
    }
}
