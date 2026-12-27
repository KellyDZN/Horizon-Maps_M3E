package com.headunit.launcher

/**
 * Which round display stands where on the upright navigation screen: a column at each side, from the bottom up. "speed" is the
 * speedometer, "trip" the average, "bend" the next curve, "wx" the weather. Held and dragged, one changes sides or swaps places with another.
 */
data class HudSpots(val left: List<String>, val right: List<String>) {
    fun isLeft(id: String) = id in left
    fun column(id: String) = if (id in left) left else right
    /** What stands under it, the lowest first. */
    fun under(id: String): List<String> = column(id).takeWhile { it != id }
    fun swap(a: String, b: String): HudSpots {
        fun other(x: String) = when (x) { a -> b; b -> a; else -> x }
        return HudSpots(left.map { other(it) }, right.map { other(it) })
    }
    /** On top of a column. */
    fun move(id: String, toLeft: Boolean): HudSpots = HudSpots(left - id + (if (toLeft) listOf(id) else emptyList()), right - id + (if (toLeft) emptyList() else listOf(id)))
    override fun toString() = left.joinToString(",") + "|" + right.joinToString(",")

    companion object {
        val ALL = listOf("speed", "trip", "bend", "wx")
        /** As saved, or (nothing saved yet, or not readable) the speedometer on its side, the average across from it with the curves over it, and the weather over the speedometer. */
        fun of(saved: String, speedLeft: Boolean, wxOverSpeed: Boolean): HudSpots {
            val p = saved.split("|").map { s -> s.split(",").filter { it.isNotEmpty() } }
            // (saved before there were curves: they go right over the average)
            if (p.size == 2 && (p[0] + p[1]).sorted() == (ALL - "bend").sorted()) {
                fun over(l: List<String>) = l.flatMap { if (it == "trip") listOf(it, "bend") else listOf(it) }
                return HudSpots(over(p[0]), over(p[1]))
            }
            if (p.size == 2 && (p[0] + p[1]).sorted() == ALL.sorted()) return HudSpots(p[0], p[1])
            val own = if (wxOverSpeed) listOf("speed", "wx") else listOf("speed"); val other = if (wxOverSpeed) listOf("trip", "bend") else listOf("trip", "bend", "wx")
            return if (speedLeft) HudSpots(own, other) else HudSpots(other, own)
        }
    }
}
