package com.headunit.launcher

import kotlin.math.abs

/**
 * Which way the map and your arrow face near a corner on the route. They look a little way ahead along it, which keeps them steady on a
 * bend; but waiting at the stop line, "ahead" is already the road you're about to turn into, and the map swung round before you had
 * turned. So with a real corner just ahead they stay with the road you're on until the car itself turns.
 */
internal object CornerView {
    /** Sharper than this and it's a corner, not a bend. */
    private const val CORNER = 40.0
    /** Off the road's direction by this much, the car is turning (less is the GPS, or a lane change). */
    private const val TURNING = 25.0
    /** How far ahead a corner is looked for (m): a little further than the map looks, so it never starts to swing. */
    val AHEAD = doubleArrayOf(8.0, 16.0, 24.0, 33.0)

    private fun diff(a: Double, b: Double): Double = abs(((a - b) % 360.0 + 540.0) % 360.0 - 180.0)

    /**
     * True while the view should stay with the road you're on. [base]: the way the road runs where you are; [next]: the way it runs at
     * each of [AHEAD]; [heading]: the way you're really driving, null when too slow to tell.
     */
    fun hold(base: Double, next: DoubleArray, heading: Double?): Boolean {
        if (next.none { diff(it, base) > CORNER }) return false
        // well off the road's own direction: the car is turning already
        return heading == null || diff(heading, base) < TURNING
    }
}
