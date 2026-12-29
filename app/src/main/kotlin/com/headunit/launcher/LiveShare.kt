package com.headunit.launcher

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Sharing the drive live: a link opens a page with where you are, the route, the arrival and the figures so far. The page is a
 * plain file on GitHub Pages (docs/live); what it shows lies locked in two secret gists of your own GitHub account, one with the
 * route and one with the position, which is written anew every few minutes. Ended, both are deleted.
 */
class LiveShare(private val ctx: Context, private val scope: CoroutineScope, private val engine: NavEngine) {
    private class Share(val id: String, val road: String, val key: String) {
        override fun toString() = "$id;$road;$key"
        companion object { fun of(s: String): Share? = s.split(";").takeIf { it.size == 3 && it.all { p -> p.isNotBlank() } }?.let { Share(it[0], it[1], it[2]) } }
    }
    private class Refused(val code: Int) : java.io.IOException("GitHub $code")

    private val prefs get() = engine.prefs
    private var share by mutableStateOf<Share?>(null)
    val on: Boolean get() = share != null
    val link: String get() = share?.let { "$PAGE#${it.id}.${it.key}" }.orEmpty()
    /** The link is being made. */
    var busy by mutableStateOf(false)
        private set
    /** When the last position went out (ms), and that the newest one didn't get through. */
    var sentAt by mutableLongStateOf(0L)
        private set
    var failing by mutableStateOf(false)
        private set
    /** Up to when the card under the turn card shows (ms). */
    var cardUntil by mutableLongStateOf(0L)

    val hasKey: Boolean get() = prefs.s(PreferenceKeys.LIVE_KEY, "").isNotBlank()
    private var job: Job? = null
    private var sending = false
    private var triedAt = 0L
    private var goneSince = 0L
    private var sentRoute: Route? = null
    private var sentPaused = false
    private var sentWhole = true
    private var version = 0
    private var done = false
    private val trail = ArrayList<LL>()
    private val bands = IntArray(5)
    /** The speed at each look of the last minute (m/s), for how far the page may let the arrow go on between two reports. */
    private val pace = ArrayDeque<Double>()
    private var town = ""
    private var townAt: LL? = null

    /** At the start of the app: a share cut short goes on if its trip does, and what should be gone is deleted. */
    fun begin() {
        scope.launch {
            delay(12_000)
            Share.of(prefs.s(PreferenceKeys.LIVE_NOW, ""))?.let { if (share == null) { share = it; loop() } }
            sweep()
        }
    }

    /** Makes the link; [then] gets what went wrong, or null when it's there. */
    fun start(then: (String?) -> Unit) {
        if (busy) return
        if (on) { then(null); return }
        val r = engine.route; val at = engine.fix
        if (r == null || at == null || engine.eta == null) { then(L.t("Waiting for your location")); return }
        busy = true; clean()
        // (joined on the way: what's behind you on this route is part of the picture)
        val along = (r.len - (engine.eta?.dist ?: r.len)).coerceIn(0.0, r.len)
        for (i in r.pts.indices) { if (r.cum[i] > along) break; if (trail.isEmpty() || Geo.dist(trail.last(), r.pts[i]) > STEP) trail += r.pts[i] }
        trail += at.pos
        val key = LiveSeal.newKey(); version = 1
        scope.launch {
            var road = ""
            val wrong: String? = try {
                val line = roadText(r)
                road = withContext(Dispatchers.IO) { make(LiveSeal.seal(line(), key)) }
                keepForSweep(road, System.currentTimeMillis() + DAY)
                val now = snapshot("drive", road)
                val id = withContext(Dispatchers.IO) { make(LiveSeal.seal(now(), key)) }
                dropFromSweep(road)
                val s = Share(id, road, key); share = s; prefs.put(PreferenceKeys.LIVE_NOW, s.toString())
                sentAt = System.currentTimeMillis(); triedAt = sentAt; sentRoute = r; sentWhole = whole(); failing = false
                loop(); null
            } catch (e: Refused) { if (e.code == 401 || e.code == 403 || e.code == 404) L.t("GitHub doesn't accept this key") else L.t("No connection. Try again") }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { L.t("No connection. Try again") }
            if (wrong != null && road.isNotEmpty()) { keepForSweep(road, 0L); sweep() }
            busy = false; then(wrong)
        }
    }

    /** Ends it at once: the page says so, and nothing of the drive stays on the net. */
    fun stop() {
        val s = share ?: return
        close(); keepForSweep(s.id, 0L); keepForSweep(s.road, 0L)
        scope.launch { for (n in 0..3) { sweep(); if (due().isEmpty()) break; delay(30_000L) } }
    }

    /** You're there: the page shows the arrival and the figures of the whole drive for two hours. */
    fun arrived() {
        val s = share ?: return
        if (done) return
        done = true; job?.cancel()
        val now = snapshot("end", s.road); val until = System.currentTimeMillis() + KEEP
        keepForSweep(s.id, until); keepForSweep(s.road, until)
        scope.launch {
            for (n in 0..4) {
                val ok = try { withContext(Dispatchers.IO) { write(s.id, LiveSeal.seal(now(), s.key)) }; true } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { false }
                if (ok) break
                delay(20_000L)
            }
            if (share === s) close()
            delay(KEEP + 60_000L); sweep()
        }
    }

    private fun close() { job?.cancel(); job = null; share = null; cardUntil = 0L; failing = false; prefs.put(PreferenceKeys.LIVE_NOW, "") }
    private fun clean() { trail.clear(); bands.fill(0); pace.clear(); town = ""; townAt = null; goneSince = 0L; done = false; sentRoute = null; sentPaused = false }

    // ------------------------------------------------------------------ on the way

    private fun loop() {
        job?.cancel()
        job = scope.launch { while (true) { delay(TICK); try { tick() } catch (e: kotlinx.coroutines.CancellationException) { throw e } catch (e: Exception) { android.util.Log.w("LiveShare", e) } } }
    }

    private fun tick() {
        val now = System.currentTimeMillis(); val r = engine.route; val f = engine.fix
        // (no route any more: kept for a while when the trip waits to be carried on, otherwise it's over)
        if (r == null) {
            if (goneSince == 0L) goneSince = now
            if (now - goneSince > (if (engine.openTrip != null) HOLD else 60_000L)) { stop(); return }
        } else if (!engine.previewing) goneSince = 0L
        val paused = r == null || engine.tripValues.paused
        if (f != null) { pace.addLast(if (f.speed < 0.8) 0.0 else f.speed); while (pace.size > 12) pace.removeFirst() }
        if (r != null && f != null && !paused) {
            if (trail.isEmpty() || Geo.dist(trail.last(), f.pos) > STEP) trail += f.pos
            if (trail.size > 4000) { val few = LiveSeal.thin(trail, 40.0, 1500); trail.clear(); trail.addAll(few) }
            if (f.speed > 1.4) bands[LiveSeal.band(f.speed)]++
        }
        if (sending || engine.previewing) return
        val every = minutes() * 60_000L; val since = now - triedAt
        val changed = (r != null && (r !== sentRoute || whole() != sentWhole)) || paused != sentPaused
        if (since >= every || (failing && since >= 30_000L) || (changed && since >= 15_000L)) send(r, paused)
    }

    private fun send(r: Route?, paused: Boolean) {
        val s = share ?: return
        sending = true; triedAt = System.currentTimeMillis()
        // (a route no longer to be shown is taken off the net too)
        val show = whole(); val anew = r != null && (r !== sentRoute || show != sentWhole)
        if (anew) version++
        val road = if (anew) roadText(r!!) else null
        val now = snapshot(if (paused) "pause" else "drive", s.road)
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    if (road != null) write(s.road, LiveSeal.seal(road(), s.key))
                    write(s.id, LiveSeal.seal(now(), s.key))
                }
                sentAt = System.currentTimeMillis(); failing = false; sentPaused = paused; if (r != null) { sentRoute = r; sentWhole = show }
            } catch (e: Refused) {
                failing = true
                // (deleted on GitHub, or the key is no longer good: there's nothing left to write to)
                if (share === s && (e.code == 404 || e.code == 401)) { stop(); engine.toast(L.t("Live sharing has ended"), 5000) }
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (e: Exception) { failing = true }
            finally { sending = false }
        }
    }

    fun minutes(): Int = prefs.i(PreferenceKeys.LIVE_EVERY, 2).let { if (it in EVERY) it else 2 }
    private fun whole() = prefs.b(PreferenceKeys.LIVE_ROUTE, true)

    // ------------------------------------------------------------------ what the page gets

    /** The route as text. The points are taken now, the work is done where the result is asked for (not on the main thread). */
    private fun roadText(r: Route): () -> String {
        val pts = r.pts; val len = r.len; val show = whole()
        return { JSONObject().put("l", if (show) LiveSeal.line(LiveSeal.thin(pts, 8.0, 5000)) else "").put("n", Math.round(len)).toString() }
    }

    /** The app's and the map's colours as they are now, for the page to look the same. The map's night light is worked in, as the page has none. */
    private fun colours(): JSONObject {
        val p = ThemePresets.current(prefs); val night = engine.map.lightNow.let { it == "night" || it == "dusk" }
        val own = if (prefs.s(PreferenceKeys.MAP_COLOURS, "horizon") == "custom") CustomLook.parse(prefs.s(if (night) PreferenceKeys.CUSTOM_NIGHT else PreferenceKeys.CUSTOM_DAY, "")) else CustomLook.Spec()
        val base = ThemePresets.side(p, night).map; val k = if (night) 0.009 * prefs.i(PreferenceKeys.NIGHT_BRIGHT, 80).coerceIn(30, 200) else 1.0
        fun lit(hex: String): String { val c = hex.drop(1).toInt(16); return "#" + listOf(16, 8, 0).joinToString("") { String.format(java.util.Locale.US, "%02X", ((c shr it and 255) * k).toInt().coerceIn(0, 255)) } }
        val map = JSONObject(); for ((part, hex) in base.colours + own.colours) map.put(part, lit(hex)); (own.route ?: base.route)?.let { map.put("route", it) }
        val g = GainColours.now(prefs)
        return JSONObject().put("a", CustomLook.hex(p.accent)).put("i", CustomLook.hex(p.ink)).put("s", CustomLook.hex(p.surface)).put("u", CustomLook.hex(p.sub))
            .put("g", CustomLook.hex(if (g.gain == GainColours.ACCENT) p.accent else g.gain)).put("l", CustomLook.hex(g.loss)).put("m", map)
    }

    /** The drive as it is now; the texts and the town are worked out where the result is asked for. */
    private fun snapshot(state: String, road: String): () -> String {
        val now = System.currentTimeMillis(); val f = engine.fix; val e = engine.eta; val r = engine.route
        // (closed on the way, waiting to be carried on: the figures as they were left)
        val kept = if (r == null) engine.openTrip else null; val v = if (kept != null) engine.openValues else engine.tripValues
        val speed = prefs.b(PreferenceKeys.LIVE_SPEED, true); val show = whole()
        val net = v.gainedSecs - v.lostSecs; val behind = if (show) ArrayList(trail) else null
        val o = JSONObject().put("v", 1).put("t", now).put("st", state).put("ev", minutes()).put("to", (engine.dest ?: kept?.dest)?.name.orEmpty())
            .put("rd", if (state == "drive") engine.onRoad.orEmpty() else "").put("sec", v.seconds).put("brk", v.breaks).put("m", Math.round(v.metres)).put("net", net).put("ok", v.started)
        if (f != null) o.put("la", Math.round(f.pos.lat * 1e5) / 1e5).put("lo", Math.round(f.pos.lon * 1e5) / 1e5)
        val left = if (state == "end") 0.0 else e?.dist ?: 0.0
        if (e != null || state == "end") o.put("left", Math.round(left)).put("eta", if (state == "end") now else now + (e!!.secs * 1000).toLong())
        else if (kept != null) o.put("left", Math.round(kept.left))
        if (r != null) o.put("al", Math.round((r.len - left).coerceAtLeast(0.0)))
        // (standing still, the page leaves the arrow where it is)
        val going = if (pace.isEmpty()) (f?.speed ?: 0.0) else if (pace.takeLast(4).all { it == 0.0 }) 0.0 else pace.average()
        if (speed || going < 0.8) o.put("go", if (going < 0.8) 0.0 else Math.round(going * 10) / 10.0)
        v.avg?.let { o.put("avg", Math.round(it * 3.6)) }
        if (speed) {
            if (f != null) o.put("sp", Math.round(f.speed * 3.6))
            v.max?.let { o.put("max", Math.round(it * 3.6)) }
            if (bands.sum() > 0) o.put("bd", JSONArray(bands.toList()))
        }
        if (v.history.size > 2) o.put("hi", JSONArray(v.history.map { Math.round(it) }))
        o.put("th", colours())
        o.put("st0", now - (v.seconds + v.breaks) * 1000L)
        if (show) { o.put("r", road).put("rv", version); o.put("via", JSONArray(engine.stopEtas.map { JSONObject().put("n", it.place.name).put("d", Math.round(it.dist)) })) }
        val pos = f?.pos
        return {
            if (pos != null && (townAt == null || Geo.dist(townAt!!, pos) > 1500.0)) { town = try { engine.townOf(pos) } catch (e: Exception) { "" }; townAt = pos }
            o.put("tw", town)
            if (behind != null && behind.size > 1) o.put("d", LiveSeal.line(LiveSeal.thin(behind, 25.0, 700)))
            o.toString()
        }
    }

    // ------------------------------------------------------------------ GitHub

    private fun ask(path: String, method: String, body: String?): Http.Reply {
        val head = mapOf("Authorization" to "Bearer " + prefs.s(PreferenceKeys.LIVE_KEY, "").trim(), "Accept" to "application/vnd.github+json", "X-GitHub-Api-Version" to "2022-11-28")
        val r = Http.request("https://api.github.com/gists$path", method, body, "application/json", head, readMs = 25_000, what = "Live sharing")
        if (!r.ok) throw Refused(r.code)
        return r
    }
    private fun file(text: String) = JSONObject().put(FILE, JSONObject().put("content", text))
    private fun make(text: String): String = JSONObject(ask("", "POST", JSONObject().put("description", "M3E Maps").put("public", false).put("files", file(text)).toString()).body).getString("id")
    private fun write(id: String, text: String) { ask("/$id", "PATCH", JSONObject().put("files", file(text)).toString()) }

    // what still has to be deleted, and when: "id@ms,id@ms"
    private fun waiting(): Map<String, Long> = prefs.s(PreferenceKeys.LIVE_GONE, "").split(",").mapNotNull { val p = it.split("@"); if (p.size == 2) p[0] to (p[1].toLongOrNull() ?: 0L) else null }.toMap()
    private fun note(m: Map<String, Long>) = prefs.put(PreferenceKeys.LIVE_GONE, m.entries.joinToString(",") { it.key + "@" + it.value })
    private fun keepForSweep(id: String, at: Long) = note(waiting() + (id to at))
    private fun dropFromSweep(id: String) = note(waiting() - id)
    private fun due() = waiting().filter { it.value <= System.currentTimeMillis() }.keys
    private suspend fun sweep() {
        if (!hasKey) return
        for (id in due()) {
            val gone = try { withContext(Dispatchers.IO) { ask("/$id", "DELETE", null) }; true } catch (e: Refused) { e.code == 404 } catch (e: java.io.IOException) { false }
            if (gone) dropFromSweep(id)
        }
    }

    companion object {
        /** The page (docs/live in this repository, on GitHub Pages). */
        const val PAGE = "https://kellydzn.github.io/Horizon-Maps_M3E/live/"
        /** Where a key that may only write gists is made. */
        const val KEY_PAGE = "https://github.com/settings/tokens/new?scopes=gist&description=M3E%20Maps%20Live"
        val EVERY = listOf(2, 5, 10)
        private const val FILE = "live.txt"
        private const val TICK = 5_000L
        private const val STEP = 60.0
        private const val HOLD = 3_600_000L
        private const val KEEP = 2 * 3_600_000L
        private const val DAY = 24 * 3_600_000L
    }
}
