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

    /** The next junction with turning lanes that's passed straight on, within [from] metres and well before the turn at [turnOff]; null when there's none. */
    fun passing(lanes: List<LaneSec>, progress: Double, turnOff: Double, from: Double): LaneSec? = lanes.filter { s ->
        val any = s.lanes.any { it.follow != null }
        val use = s.lanes.count { if (any) it.follow != null else "STRAIGHT" in it.dirs }
        s.lanes.size >= 2 && s.end > progress + 8 && s.end - progress < from && s.end < turnOff - 120 &&
            use in 1 until s.lanes.size && s.lanes.any { l -> l.dirs.any { it != "STRAIGHT" } }
    }.minByOrNull { it.end }
}
