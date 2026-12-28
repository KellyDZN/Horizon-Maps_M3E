package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject

/**
 * A trip that was closed, or cut short by a crash, before its destination: everything needed to go on with it as if nothing had
 * happened. [stats]: the figures ([RouteStats.keep]); [drive]: the recording it belongs to (0: none); [left] metres of the route
 * were left; [at]: when it was cut short, [since]: when it set off (ms).
 */
class OpenTrip(val dest: Place, val via: List<Place>, val at: Long, val since: Long, val left: Double, val frac: Float, val drive: Long, val from: LL?, val stats: String) {
    fun text(): String {
        fun place(p: Place) = JSONObject().put("n", p.name).put("s", p.sub).put("la", p.pos.lat).put("lo", p.pos.lon).put("st", p.onStreet)
        val v = JSONArray(); for (p in via) v.put(place(p))
        val o = JSONObject().put("to", place(dest)).put("v", v).put("at", at).put("since", since).put("left", left).put("frac", frac.toDouble()).put("drive", drive).put("stats", stats)
        if (from != null) o.put("fla", from.lat).put("flo", from.lon)
        return o.toString()
    }

    companion object {
        /** How long it's offered (ms). */
        const val KEEP = 3 * 3600_000L
        /** Nearer to the destination than this it isn't (m). */
        const val NEAR = 1000.0

        fun of(text: String): OpenTrip? = try {
            val o = JSONObject(text)
            fun place(p: JSONObject) = Place(p.optString("n"), p.optString("s"), LL(p.getDouble("la"), p.getDouble("lo"))).let { if (p.optBoolean("st")) it.copy(onStreet = true) else it }
            if (!o.has("to")) null else {
                val v = o.optJSONArray("v") ?: JSONArray()
                OpenTrip(place(o.getJSONObject("to")), (0 until v.length()).map { place(v.getJSONObject(it)) }, o.getLong("at"), o.getLong("since"), o.getDouble("left"), o.getDouble("frac").toFloat(),
                    o.getLong("drive"), if (o.has("fla")) LL(o.getDouble("fla"), o.getDouble("flo")) else null, o.getString("stats"))
            }
        } catch (e: Exception) { null }
    }
}
