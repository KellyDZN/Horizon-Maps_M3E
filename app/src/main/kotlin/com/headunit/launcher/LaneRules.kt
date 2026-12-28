package com.headunit.launcher

/**
 * Which junctions passed straight on have their lanes shown (Settings › Navigation › Lanes): by the kind of road, and by what turns
 * off there, read from OpenStreetMap's signs: a motorway interchange, a fork, a big exit, or just one of the many small ones.
 */
object LaneRules {
    /** [key]: how its settings are kept. */
    enum class Road(val key: String, val from: Int, val farthest: Int) { MOTORWAY("m", 2000, 3000), MAIN("b", 1200, 2000), COUNTRY("c", 1000, 1500), TOWN("t", 700, 1500) }

    const val CROSS = "cross"; const val FORK = "fork"; const val BIG_EXIT = "federal"; const val EXIT = "exit"; const val REST = "rest"
    const val SLIP = "slip"; const val BIG = "big"; const val NEAR = "near"

    fun kinds(road: Road): List<String> = if (road == Road.MOTORWAY) listOf(CROSS, FORK, BIG_EXIT, EXIT, REST) else listOf(SLIP, BIG, NEAR)
    /** What "Important" shows. */
    fun usual(road: Road): Set<String> = if (road == Road.MOTORWAY) setOf(CROSS, FORK, BIG_EXIT) else setOf(SLIP, BIG, NEAR)
    const val USUAL_LANES = 4
    private val order = listOf(CROSS, FORK, SLIP, BIG_EXIT, EXIT, REST)

    /** Something that turns off the route [off] metres along it. */
    class Off(val off: Double, val what: String)
    class Stretch(val from: Double, val to: Double, val road: Road)
    class Around(val offs: List<Off> = emptyList(), val roads: List<Stretch> = emptyList()) {
        operator fun plus(o: Around) = Around(offs + o.offs, roads + o.roads)
        fun after(m: Double) = Around(offs.filter { it.off > m }, roads.filter { it.to > m })
        /** The most important thing that turns off where lanes ending at [end] part. */
        fun at(end: Double): String? = offs.filter { it.off > end - 120 && it.off < end + 350 }.minByOrNull { order.indexOf(it.what) }?.what
        fun road(at: Double): Road? = roads.filter { it.from <= at + 30 && it.to >= at - 60 }.minByOrNull { Math.abs((it.from + it.to) / 2 - at) }?.road
    }

    private fun refs(s: String?) = s.orEmpty().split(";", ",").map { it.trim().uppercase().replace(" ", "") }.filter { it.isNotEmpty() }
    private val motorway = Regex("^A[0-9]+$"); private val main = Regex("^B[0-9]+[A-Z]?$")

    /** The kind of road a way is, by its class and its limit. */
    fun road(tags: Map<String, String>): Road? {
        val hw = tags["highway"].orEmpty().removeSuffix("_link")
        if (hw == "motorway") return Road.MOTORWAY
        val limit = tags["maxspeed"]?.toIntOrNull() ?: tags["maxspeed:forward"]?.toIntOrNull()
        val town = (limit != null && limit <= 50) || listOf("source:maxspeed", "maxspeed:type", "zone:traffic").any { "urban" in tags[it].orEmpty() && "rural" !in tags[it].orEmpty() }
        return when (hw) {
            "trunk", "primary" -> if (town) Road.TOWN else Road.MAIN
            "secondary", "tertiary", "unclassified" -> if (town) Road.TOWN else Road.COUNTRY
            "residential", "living_street", "service" -> Road.TOWN
            else -> null
        }
    }

    /** What the [ways] say about the route between [from] and [to] m; [at]: where on it a point is, or -1. */
    fun read(ways: List<OsmLanes.Way>, from: Double, to: Double, at: (LL) -> Double): Around {
        val roads = ArrayList<Stretch>(); val offs = ArrayList<Off>(); val own = HashSet<String>()
        for (w in ways) {
            val hw = w.tags["highway"].orEmpty(); if (w.pts.size < 2 || hw.endsWith("_link")) continue
            val s = at(w.pts.first()); val e = at(w.pts.last())
            if (s < 0 && e < 0) continue
            val r = road(w.tags) ?: continue
            val a = if (s < 0) e - 200 else s; val b = if (e < 0) s + 200 else e
            if (s >= 0 && e >= 0 || w.pts.size > 2 && at(w.pts[w.pts.size / 2]) >= 0) { roads += Stretch(minOf(a, b), maxOf(a, b), r); if (r == Road.MOTORWAY) own += refs(w.tags["ref"]) }
        }
        for (w in ways) {
            val hw = w.tags["highway"].orEmpty(); val link = hw.endsWith("_link")
            if (w.pts.size < 2 || !(link || hw == "motorway")) continue
            val s = at(w.pts.first())
            if (s < 0 || s < from - 40 || s > to - 100 || !leaves(w.pts, at)) continue
            val to1 = refs(w.tags["destination:ref"]); val lanes = w.tags["lanes"]?.toIntOrNull() ?: 1
            val text = (w.tags["destination"].orEmpty() + " " + w.tags["name"].orEmpty() + " " + w.tags["destination:symbol"].orEmpty()).lowercase()
            offs += Off(s, when {
                hw == "motorway" -> FORK
                hw == "motorway_link" && roads.none { it.road == Road.MOTORWAY && it.from <= s + 30 && it.to >= s - 30 } && own.isEmpty() -> SLIP
                to1.any { motorway.matches(it) && it !in own } -> CROSS
                listOf("raststätte", "rasthof", "rastplatz", "parkplatz", "autohof", "parking", "services", "rest_area").any { it in text } -> REST
                to1.any { main.matches(it) } && lanes >= 2 -> BIG_EXIT
                else -> EXIT
            })
        }
        return Around(offs, roads)
    }

    /** Whether a way that starts on the route goes off it within its first 400 m. */
    private fun leaves(pts: List<LL>, at: (LL) -> Double): Boolean {
        var far = 0.0
        for (i in 1 until pts.size) { far += Geo.dist(pts[i - 1], pts[i]); if (at(pts[i]) < 0) return true; if (far > 400) return false }
        return false
    }

    /**
     * Whether the lanes of [sec], passed straight on, are shown. [level]: "all", "main", "turns" or "own" ([on]: the kinds switched
     * on, [least]: from how many lanes a junction counts as big); [what]: from [Around.at]; [gap]: how far it is on to the next turn.
     */
    fun shown(level: String, road: Road, what: String?, sec: LaneSec, gap: Double, on: Set<String>, least: Int): Boolean {
        if (level == "all") return true
        if (level == "turns") return false
        val set = if (level == "own") on else usual(road); val many = if (level == "own") least else USUAL_LANES
        val away = sec.lanes.count { it.follow == null }
        if (road == Road.MOTORWAY) {
            // (nothing known of it, with no signal say: two lanes or more that leave are no small exit)
            val w = when (what) { null, SLIP -> if (away >= 2) CROSS else EXIT; EXIT -> if (away >= 2) BIG_EXIT else EXIT; else -> what }
            return w in set
        }
        return (SLIP in set && (what == SLIP || what == CROSS || what == FORK)) || (BIG in set && sec.lanes.size >= many) || (NEAR in set && gap < 600)
    }
}
