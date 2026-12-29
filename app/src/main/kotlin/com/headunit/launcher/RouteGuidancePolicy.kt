package com.headunit.launcher

/** Removes routing-service markers for intermediate shaping points on a recorded My Route. */
object RouteGuidancePolicy {
    fun guidanceSteps(steps: List<Step>, isMyRoute: Boolean): List<Step> {
        if (!isMyRoute) return steps
        return steps.filterNot { step ->
            when (step.maneuver.uppercase()) {
                "WAYPOINT_REACHED", "WAYPOINT_LEFT" -> true
                else -> false
            }
        }
    }

    /**
     * Lanes for the turn at [turnOff] that end some way before it: where a motorway splits, they're often given at the start of the
     * slip road, up to [reach] metres ahead of the turn itself (OpenStreetMap's have been checked for it, and may be further). Only when the lanes to use lead to the turn's own side.
     */
    fun early(lanes: List<LaneSec>, progress: Double, turnOff: Double, maneuver: String, reach: Double): LaneSec? {
        val m = maneuver.uppercase()
        val side = if ("LEFT" in m) "LEFT" else if ("RIGHT" in m) "RIGHT" else return null
        return lanes.filter { s ->
            val use = s.lanes.mapNotNull { it.follow }
            s.end > progress + 5 && s.end > turnOff - (if (s.osm) 1500.0 else reach) && s.end < turnOff + 60 && use.isNotEmpty() && use.size < s.lanes.size && use.all { side in it }
        }.maxByOrNull { it.end }
    }

    /** The next junction with turning lanes that's passed straight on, within [from] metres and well before the turn at [turnOff]; null when there's none. */
    fun passing(lanes: List<LaneSec>, progress: Double, turnOff: Double, from: Double, wanted: (LaneSec) -> Boolean = { true }): LaneSec? = lanes.filter { s ->
        val any = s.lanes.any { it.follow != null }
        val use = s.lanes.count { if (any) it.follow != null else "STRAIGHT" in it.dirs }
        s.lanes.size >= 2 && s.end > progress + 8 && s.end - progress < from && s.end < turnOff - 120 &&
            (!s.osm || s.lanes.any { it.follow == "STRAIGHT" }) && use in 1 until s.lanes.size && s.lanes.any { l -> l.dirs.any { it != "STRAIGHT" } } && wanted(s)
    }.minByOrNull { it.end }

    /**
     * How far along the route the arrow at a turn has to reach so that it points where the turn really leads. The turn is often given at
     * the start of a wide junction, 20 to 60 m before the road bends: an arrow of a fixed length ended there, still pointing straight on.
     * It goes on until the road has turned ([least] degrees at least) and then runs straight for a while. [heading]: the route's direction
     * at a distance along it.
     */
    fun arrowTurned(off: Double, end: Double, least: Double, heading: (Double) -> Double): Double {
        fun gap(a: Double, b: Double) = Math.abs(((b - a + 540.0) % 360.0) - 180.0)
        val before = heading(maxOf(0.0, off - 25.0))
        var s = off
        while (s < minOf(end, off + 140.0)) {
            val h = heading(s)
            if (gap(before, h) >= least && (1..5).all { gap(h, heading(minOf(end, s + it * 6.0))) < 16.0 }) return s
            s += 4.0
        }
        return off
    }
}
