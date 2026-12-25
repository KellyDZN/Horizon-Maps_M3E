package com.headunit.launcher

/** Which of the places found (fuel, parking, toilets...) are worth showing first. */
object FindPolicy {
    /** [price] in cents or pence (null: not known), [mins] added to the trip or to get there (-1: not known), [dist] in metres. */
    class Item(val price: Double?, val mins: Int, val dist: Double)
    /** The [index]th place is the best by [why]: "cheap", "quick" or "near". */
    data class Best(val index: Int, val why: String)

    /** The two best: the cheapest and, of the others, the one that takes least time (or is nearest while times aren't known). Never the same place twice. */
    fun best(items: List<Item>): List<Best> {
        if (items.isEmpty()) return emptyList()
        val all = items.indices.toList()
        fun quick(of: List<Int>) = of.minWithOrNull(compareBy<Int>({ if (items[it].mins >= 0) items[it].mins else Int.MAX_VALUE }, { items[it].dist }))
        val timed = items.any { it.mins >= 0 }
        val priced = all.filter { items[it].price != null }
        val out = ArrayList<Best>()
        if (priced.isNotEmpty()) {
            out += Best(priced.minWithOrNull(compareBy<Int>({ items[it].price ?: Double.MAX_VALUE }, { if (items[it].mins >= 0) items[it].mins else Int.MAX_VALUE }, { items[it].dist }))!!, "cheap")
            quick(all - out[0].index)?.let { out += Best(it, if (timed) "quick" else "near") }
        } else {
            out += Best(quick(all)!!, if (timed) "quick" else "near")
            if (timed) (all - out[0].index).minByOrNull { items[it].dist }?.let { out += Best(it, "near") }
        }
        return out
    }
}
