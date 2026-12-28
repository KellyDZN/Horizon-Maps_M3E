package com.headunit.launcher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/** A drive in the list: what its row shows. [road]: its shape in a square (x, y from 0 to 1, one after the other), [pace]: the speed at each of those points. */
class DriveHead(val id: Long, val from: String, val to: String, val saved: Boolean, val metres: Double, val drive: Int, val avg: Double,
                /** The seconds gained in all (lost: below 0), null without a route. */
                val net: Double?, val road: FloatArray, val pace: IntArray)

/**
 * The recorded drives, in files/drives: a small file for the list (<start>.json) and one with every point (<start>.pts). Saved ones
 * stay; of the others the last [LOG] are kept, so one can still be saved afterwards. (Everything here off the main thread.)
 */
class DriveStore(files: File) {
    private val dir = File(files, "drives")

    @Synchronized fun all(): List<DriveHead> = (dir.listFiles { f -> f.name.endsWith(".json") } ?: emptyArray()).mapNotNull { f ->
        try {
            val o = JSONObject(f.readText())
            val r = o.optJSONArray("road") ?: JSONArray(); val p = o.optJSONArray("pace") ?: JSONArray()
            DriveHead(f.nameWithoutExtension.toLong(), o.optString("from"), o.optString("to"), o.optBoolean("saved"), o.getDouble("m"), o.getInt("s"), o.getDouble("avg"),
                if (o.has("net")) o.getDouble("net") else null, FloatArray(r.length()) { r.getDouble(it).toFloat() }, IntArray(p.length()) { p.getInt(it) })
        } catch (e: Exception) { null }
    }.sortedByDescending { it.id }

    private fun put(f: File, text: String) {
        val tmp = File(f.path + ".tmp"); tmp.writeText(text)
        if (!tmp.renameTo(f)) { tmp.copyTo(f, true); tmp.delete() }
    }

    @Synchronized fun write(d: DriveData, from: String, to: String, saved: Boolean) {
        dir.mkdirs()
        val pts = JSONArray(); var la = 0L; var lo = 0L
        for (p in d.pts) { val a = Math.round(p.lat * 1e6); val b = Math.round(p.lon * 1e6); pts.put(a - la); pts.put(b - lo); la = a; lo = b }
        fun steps(a: IntArray): JSONArray { val o = JSONArray(); var l = 0; for (x in a) { o.put(x - l); l = x }; return o }
        val o = JSONObject().put("p", pts).put("t", steps(d.t)).put("v", steps(d.v))
        if (d.hasPlan) o.put("b", steps(d.b))
        val h = JSONArray(); for (x in d.halts) { h.put(x.at); h.put(x.from); h.put(x.secs); h.put(if (x.rest) 1 else 0) }
        o.put("h", h).put("plan", d.plan).put("planned", d.planned).put("m", d.metres).put("mov", d.moving).put("top", d.top)
        d.live?.let { o.put("live", it) }
        put(File(dir, "${d.start}.pts"), o.toString())
        // the small drawing of the road: 32 points of it in a square, north up
        val n = minOf(32, d.pts.size)
        val few = (0 until n).map { it * (d.pts.size - 1) / (n - 1) }
        val k = Math.cos(Math.toRadians(d.pts[0].lat))
        val x0 = few.minOf { d.pts[it].lon } * k; val x1 = few.maxOf { d.pts[it].lon } * k; val y0 = few.minOf { d.pts[it].lat }; val y1 = few.maxOf { d.pts[it].lat }
        val size = maxOf(x1 - x0, y1 - y0, 1e-6)
        val road = JSONArray(); val pace = JSONArray()
        for (i in few) {
            road.put(Math.round((0.5 + (d.pts[i].lon * k - (x0 + x1) / 2) / size) * 1000) / 1000.0); road.put(Math.round((0.5 - (d.pts[i].lat - (y0 + y1) / 2) / size) * 1000) / 1000.0); pace.put(d.v[i])
        }
        val head = JSONObject().put("from", from).put("to", to).put("saved", saved).put("m", d.metres).put("s", d.drive).put("avg", d.avg).put("road", road).put("pace", pace)
        if (d.hasPlan) head.put("net", d.b.last() / 10.0)
        put(File(dir, "${d.start}.json"), head.toString())
        val old = all().filter { !it.saved }.drop(LOG)
        for (x in old) delete(x.id)
    }

    @Synchronized fun read(id: Long): DriveData? = try {
        val o = JSONObject(File(dir, "$id.pts").readText())
        val p = o.getJSONArray("p"); val pts = ArrayList<LL>(p.length() / 2); var la = 0L; var lo = 0L
        for (i in 0 until p.length() / 2) { la += p.getLong(2 * i); lo += p.getLong(2 * i + 1); pts.add(LL(la / 1e6, lo / 1e6)) }
        fun sums(k: String): IntArray { val a = o.optJSONArray(k) ?: return IntArray(pts.size) { DriveData.NONE }; var l = 0; return IntArray(a.length()) { l += a.getInt(it); l } }
        val h = o.optJSONArray("h") ?: JSONArray()
        val halts = (0 until h.length() / 4).map { DriveHalt(h.getInt(4 * it).coerceIn(0, pts.size - 1), h.getInt(4 * it + 1), h.getInt(4 * it + 2), h.getInt(4 * it + 3) == 1) }
        val d = DriveData(id, pts, sums("t"), sums("v"), sums("b"), halts, o.optDouble("plan"), o.optDouble("planned"), o.getDouble("m"), o.getDouble("mov"), o.optDouble("top"), if (o.has("live")) o.getInt("live") else null)
        if (pts.size < 2 || d.t.size != pts.size || d.v.size != pts.size || d.b.size != pts.size) null else d
    } catch (e: Exception) { null }

    @Synchronized fun keep(id: Long, on: Boolean) { try { val f = File(dir, "$id.json"); put(f, JSONObject(f.readText()).put("saved", on).toString()) } catch (e: Exception) { } }
    @Synchronized fun rename(id: Long, to: String) { try { val f = File(dir, "$id.json"); put(f, JSONObject(f.readText()).put("to", to).toString()) } catch (e: Exception) { } }
    @Synchronized fun delete(id: Long) { File(dir, "$id.json").delete(); File(dir, "$id.pts").delete() }

    companion object {
        const val LOG = 40
        /** The names of its files, as they go into the backup. */
        val names = Regex("[0-9]{1,20}\\.(json|pts)")
    }
}

/** Records every drive while the app follows your position, and hands the recorded ones to their pages. */
class Drives(private val ctx: Context, private val scope: CoroutineScope, private val engine: NavEngine) {
    val store = DriveStore(ctx.filesDir)
    private val rec = DriveRecorder()
    /** This drive is saved once it ends (the button on the trip card). */
    var keep by mutableStateOf(false)
        private set
    /** A drive is being recorded. */
    var running by mutableStateOf(false)
        private set
    /** The drive that just ended, for the arrival card. */
    var ended by mutableStateOf<Long?>(null)
    var endedSaved by mutableStateOf(false)
        private set
    /** Goes up with every change to the list. */
    var version by mutableIntStateOf(0)
        private set
    /** The list is open; [shown]: one drive's page. */
    var open by mutableStateOf(false)
    var shown by mutableStateOf<Long?>(null)

    private var to = ""
    private var from = ""
    private var route: Route? = null
    private var stops = 0
    private var wroteAt = 0L
    private var fixAt = 0L
    // the display starts again from zero with another destination: what it said for the ones before is kept
    private var goal: LL? = null
    private var liveBefore = 0
    private var liveNow = 0

    fun fix(p: LL, speed: Double, acc: Double, now: Long) {
        // (the car's own screen has an engine of its own: the phone's does the recording)
        if (engine.isCar) return
        val guiding = engine.route != null && !engine.previewing
        if (guiding) engine.dest?.name?.takeIf { it.isNotBlank() && it != "Dropped pin" && it != L.t("Dropped pin") }?.let { to = it }
        // (no positions for a long while, the app was put away: what comes now is another drive)
        if (rec.running && fixAt > 0L && now - fixAt > 20 * 60_000L) finish()
        fixAt = now
        val was = rec.running
        rec.pause(engine.tripValues.paused)
        rec.add(p, speed, acc, now)
        if (rec.running != running) running = rec.running
        if (!was && rec.running) { ended = null; name(p) { from = it } }
        if (!guiding) { route = null; rec.noRoute() }
        // (parked: without a route after five minutes, with one after an hour)
        if (rec.running && rec.still(now) > (if (guiding) 3600 else 300)) { finish(); return }
        if (rec.running && now - wroteAt > 60_000L && rec.length > 500.0) { wroteAt = now; write(false) }
    }

    fun eta(r: Route, left: Double, now: Long, planned: (Double) -> Double) {
        if (engine.isCar || !rec.running) return
        val n = engine.via.size
        val to = engine.dest?.pos
        val other = goal.let { it != null && to != null && Geo.dist(it, to) > 150.0 }
        if (other) { liveBefore += liveNow; liveNow = 0 }
        if (to != null) goal = to
        rec.progress(left, now, r !== route && route != null, n != stops || other, planned)
        val v = engine.tripValues
        if (v.started) { liveNow = v.gainedSecs - v.lostSecs; rec.live = liveBefore + liveNow }
        if (r !== route) { route = r; stops = n }
    }

    /** The recording under way, or 0. */
    val id: Long get() = if (rec.running) rec.start else 0L

    /** The route was closed: from here on the drive goes nowhere in particular, and is named after where it ends. */
    fun closed() { to = "" }

    /** The drive [id] goes on (to [goal]): what's been recorded since belongs to it. */
    fun carryOn(id: Long, goal: Place?) {
        if (engine.isCar || id == 0L) return
        if (goal != null) { this.goal = goal.pos; liveBefore = 0; liveNow = 0 }
        if (rec.running && rec.start == id) return
        scope.launch {
            val (d, h) = withContext(Dispatchers.IO) { store.read(id) to store.all().firstOrNull { it.id == id } }
            if (d == null || h == null || (rec.running && rec.start == id)) return@launch
            val part = if (rec.running) rec.start else 0L
            rec.join(d)
            if (rec.start != id) return@launch
            from = h.from; keep = keep || h.saved; fixAt = System.currentTimeMillis(); wroteAt = fixAt; running = true; ended = null
            // (what was recorded of it by itself so far is part of it now)
            if (part != 0L && part != id) { withContext(Dispatchers.IO) { store.delete(part) }; write(false) }
        }
    }

    /** The drive [id] never got to [wrong]: it's named after where it really ended. */
    fun endedShort(id: Long, wrong: String) {
        if (id == 0L || id == this.id) return
        scope.launch {
            val p = withContext(Dispatchers.IO) { if (store.all().firstOrNull { it.id == id }?.to == wrong) store.read(id)?.pts?.lastOrNull() else null } ?: return@launch
            withContext(Dispatchers.IO) { store.rename(id, engine.townOf(p)) }
            version++
        }
    }

    /** A stop was reached (not taken out): the next new route still counts for what it saves or costs. */
    fun stopReached() { stops = engine.via.size }

    fun toggleKeep() { keep = !keep }

    private fun name(p: LL, take: (String) -> Unit) {
        val home = engine.places.slot("home"); val work = engine.places.slot("work")
        if (home != null && Geo.dist(home.pos, p) < 300.0) { take(L.t("Home")); return }
        if (work != null && Geo.dist(work.pos, p) < 300.0) { take(L.t("Work")); return }
        scope.launch { val n = withContext(Dispatchers.IO) { engine.townOf(p) }; if (n.isNotBlank()) take(n) }
    }

    private fun write(last: Boolean) {
        val d = rec.data() ?: return
        val f = from; val t = to; val k = keep
        scope.launch {
            val end = if (last && t.isBlank()) withContext(Dispatchers.IO) { engine.townOf(d.pts.last()) } else t
            withContext(Dispatchers.IO) { try { store.write(d, f, end, k) } catch (e: Exception) { } }
            version++
        }
    }

    /** The drive is over: it goes to the list (among the last five, or saved). */
    fun finish() {
        if (!rec.running) return
        val id = rec.start
        val ok = rec.data() != null
        if (ok) { write(true); ended = id; endedSaved = keep }
        rec.clear(); keep = false; running = false; to = ""; from = ""; route = null; wroteAt = 0L; goal = null; liveBefore = 0; liveNow = 0
    }

    fun save(id: Long, on: Boolean) {
        if (id == ended) endedSaved = on
        scope.launch { withContext(Dispatchers.IO) { store.keep(id, on) }; version++ }
    }
    fun delete(id: Long) {
        if (id == ended) ended = null
        scope.launch { withContext(Dispatchers.IO) { store.delete(id) }; version++ }
    }

    fun show(id: Long?) { shown = id; open = true }
    fun close() { open = false; shown = null; engine.map.setDrive(emptyList(), emptyList(), false); engine.leaveDrives() }
}
