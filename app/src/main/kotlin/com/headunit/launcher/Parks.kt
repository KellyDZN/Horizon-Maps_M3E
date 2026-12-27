package com.headunit.launcher

/** A car park near the destination: what kind it is, whether it costs, and the walk from it to where you're going. */
data class ParkSpot(val n: Nearby, val kind: Int, val paid: Boolean?, val price: String, val spaces: Int, val metres: Double, val secs: Double, val walk: List<LL> = emptyList()) {
    val mins: Int get() = maxOf(1, Math.round(secs / 60.0).toInt())
    val covered: Boolean get() = kind == GARAGE || kind == UNDERGROUND
    fun with(w: WalkRoute) = copy(walk = w.pts, metres = w.len, secs = if (w.secs > 0) w.secs else w.len / PACE)

    companion object {
        const val LOT = 0; const val GARAGE = 1; const val UNDERGROUND = 2; const val STREET = 3
        /** Not a car park: the destination among their signs on the map. */
        const val FLAG = 9
        /** An easy walk (m/s). */
        const val PACE = 1.35
        private val garage = Regex("garage|parkhaus|parking couvert|multi-?stor|parcheggio multipiano|parkeergarage|p-hus|parkhuset", RegexOption.IGNORE_CASE)
        private val under = Regex("tiefgarage|underground|souterrain|subterr|sotterraneo|ondergronds", RegexOption.IGNORE_CASE)
        private val price = Regex("^\\D{0,4}\\d+([.,]\\d+)?.*/(hr|day|night)$")

        /** From a place found nearby; until its walk is known the straight line and a third more stands in for it. */
        fun of(n: Nearby): ParkSpot {
            val parts = n.extra.split(" · ").map { it.trim() }
            val cost = parts.firstOrNull { price.matches(it) }.orEmpty()
            val kind = when { n.park == "street" -> STREET; "Underground" in parts || under.containsMatchIn(n.place.name) -> UNDERGROUND
                "Multi-storey" in parts || garage.containsMatchIn(n.place.name) -> GARAGE; else -> LOT }
            val m = n.dist * 1.3
            return ParkSpot(n, kind, if (cost.isNotEmpty() || "Paid" in parts) true else if ("Free" in parts) false else null, cost,
                parts.firstNotNullOfOrNull { Regex("^(\\d+) spaces$").find(it)?.groupValues?.get(1)?.toIntOrNull() } ?: 0, m, m / PACE)
        }
    }
}
