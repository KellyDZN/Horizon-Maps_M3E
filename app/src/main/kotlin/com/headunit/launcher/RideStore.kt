package com.headunit.launcher

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** The history of navigated drives, in a small file of its own on the phone. Newest first. */
class RideStore(dir: File) {
    private val file = File(dir, "rides.json")

    @Synchronized fun all(): List<Ride> = try {
        val a = JSONArray(file.readText())
        (0 until a.length()).map { i ->
            val o = a.getJSONObject(i)
            Ride(o.getLong("id"), o.optString("to"), o.getLong("s"), o.getDouble("d"), o.getDouble("a"), o.getDouble("v"), o.getInt("g"), o.optDouble("p", 0.0), o.optLong("e"))
        }
    } catch (e: Exception) { emptyList() }

    /** Adds the drive, or brings the one that started at the same moment up to date. */
    @Synchronized fun save(r: Ride) {
        val a = JSONArray()
        (listOf(r) + all().filter { it.id != r.id }).sortedByDescending { it.id }.take(500).forEach {
            a.put(JSONObject().put("id", it.id).put("to", it.to).put("s", it.seconds).put("d", it.metres).put("a", it.avg).put("v", it.max).put("g", it.gained).put("p", it.plan).put("e", it.end))
        }
        // (written beside it and swapped in, so a phone switched off mid-write keeps the old history)
        val tmp = File(file.path + ".tmp")
        tmp.writeText(a.toString())
        tmp.renameTo(file)
    }
}
