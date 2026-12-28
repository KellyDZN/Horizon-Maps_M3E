package com.headunit.launcher

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot

/**
 * Alerts from a Waze on the same phone, patched with "Share alerts with Maps" (github.com/bearinmindcat/morphe-patches) or
 * "Broadcast navigation data" (the Dutch App Patches, docs/navigation-broadcasts.md there). That Waze broadcasts the alerts it is
 * about to warn about and answers a request for them; nothing goes over the internet. The second one also carries the cameras that
 * Waze's patch warns about by itself. Any app could send such a broadcast, so what arrives is checked and only ever drawn and beeped.
 * The app's own cameras join in, so each camera is one sign and one warning, whoever it comes from; Waze's word goes first.
 */
class WazeLink(private val ctx: Context, private val engine: NavEngine) {
    /** [src]: who it comes from, see [WarnArt]. [dist]: how far Waze says it is (-1: it doesn't). */
    class Alert(val id: String, val kind: Int, val pos: LL, val warnAt: Double, val src: String = "w", val mobile: Boolean = false, val dist: Int = -1, val limit: Int = 0)
    /** An alert on the map; [limit] is the speed limit there in the units shown (0: not known, or not a camera). */
    data class Pin(val pos: LL, val kind: Int, val limit: Int, val src: String)
    /** The alert ahead: its kind, how far in metres, and how much of the warning distance is already covered (0 to 1). */
    data class Warning(val kind: Int, val dist: Int, val frac: Float, val src: String = "w", val limit: Int = 0)

    /** Waze has answered or sent something in the last 45 seconds. */
    var connected by mutableStateOf(false)
        private set
    var warning by mutableStateOf<Warning?>(null)
        private set
    /** What comes after it, when that's near too. */
    var following by mutableStateOf<Warning?>(null)
        private set
    /** The alerts that lie on the route, for the route band: metres from the start and the kind. */
    var onRoute by mutableStateOf<List<BarEvent>>(emptyList())
        private set

    /** How many warnings Waze's last word had in it (for the settings). */
    var received by mutableStateOf(0)
        private set

    /** The last warning that came from Waze, for the settings: what it was and when (0: none yet). */
    var lastTitle by mutableStateOf("")
        private set
    var lastAt by mutableStateOf(0L)
        private set

    // what each of the two broadcasts said last; [alerts] is both, each thing once
    private var bridge: List<Alert> = emptyList()
    private var state: List<Alert> = emptyList()
    private var stateAt = 0L
    private var wazeApp = "com.waze"
    private var alerts: List<Alert> = emptyList()
    // alerts Waze has let go of but which are still ahead, and since when: it drops one as soon as its own warning ends, often
    // well before the car gets there. Kept until passed, for three minutes at most
    private val kept = LinkedHashMap<String, Pair<Alert, Long>>()
    private var testAt = 0L
    private var testBeeped = false
    private var heardAt = 0L
    private var askedAt = 0L
    private var receiver: BroadcastReceiver? = null
    private var wake: ServiceConnection? = null
    private val warned = HashMap<String, Long>()
    private var shown: List<Pin> = emptyList()
    // where each alert is along the route (-1: not on it), worked out once per alert and route
    private val offsets = HashMap<String, Double>()
    private var offsetsOf: Route? = null
    private var routeAt = 0
    private var routeOf: Route? = null

    /** Once a second, on the main thread. */
    fun tick() {
        if (engine.isCar || engine.prefs.s(PreferenceKeys.WAZE_ALERTS, "off") == "off") { stop(); return }
        val now = SystemClock.elapsedRealtime()
        if (receiver == null) start()
        val use = engine.appVisible || (engine.route != null && !engine.previewing)
        if (use) bind() else unbind()
        if (use && now - askedAt >= ASK_MS) ask(now)
        val live = heardAt > 0L && now - heardAt < LIVE_MS
        if (live != connected) connected = live
        if (heardAt > 0L && now - heardAt > DROP_MS && alerts.isNotEmpty()) { bridge = emptyList(); state = emptyList(); alerts = emptyList() }
        // (the second broadcast says every five seconds what holds: once it stops, what it said doesn't any more)
        if (state.isNotEmpty() && now - stateAt > STATE_MS) { state = emptyList(); mix(now) }
        kept.values.removeAll { (a, since) -> now - since > KEEP_MS || passed(a) }
        val wanted = (alerts + kept.values.map { it.first }).filter { on(it.kind) }
        place(wanted)
        warn(wanted, now)
    }

    private fun place(wanted: List<Alert>) {
        val route = if (engine.previewing) null else engine.route
        if (route !== offsetsOf) { offsetsOf = route; offsets.clear() }
        if (offsets.size > 600) offsets.clear()
        val events = ArrayList<BarEvent>()
        val pins = wanted.map { a ->
            var limit = a.limit
            val src = if (a.kind == CAMERA) WarnArt.join(a.src, engine.cameraSources(a.pos)) else a.src
            if (route != null) {
                val off = offsets.getOrPut(a.id) { offsetOn(route, a.pos, a.kind) }
                if (off >= 0) {
                    events.add(BarEvent(off, "waze${a.kind}", if (a.mobile) "mobile" else "", src = src))
                    // Waze sends no limit: it's the route's own speed limit data at that spot, where there is any
                    if (a.kind == CAMERA) route.limits.firstOrNull { off >= it.off && off < it.end }?.let {
                        limit = (Math.round(it.ms * (if (engine.imperial) 2.23694 else 3.6) / 5.0) * 5).toInt()
                    }
                }
            }
            Pin(a.pos, a.kind, limit, src)
        }
        if (pins != shown) { shown = pins; engine.map.setWaze(pins) }
        events.sortBy { it.off }
        if (events.map { Triple(it.off, it.kind, it.src) } != onRoute.map { Triple(it.off, it.kind, it.src) }) onRoute = events
    }

    private fun offsetOn(r: Route, p: LL, kind: Int): Double {
        var best = if (kind == CAMERA) BESIDE_CAM else BESIDE
        var off = -1.0
        for (i in 0 until r.pts.size - 1) {
            // (a quick skip for the stretches nowhere near)
            if (abs(r.pts[i].lat - p.lat) > 0.03 || abs(r.pts[i].lon - p.lon) > 0.05) continue
            val d = segDist(p, r.pts[i], r.pts[i + 1])
            if (d < best) { best = d; off = r.cum[i] + minOf(Geo.dist(r.pts[i], p), r.cum[i + 1] - r.cum[i]) }
        }
        return off
    }

    fun stop() {
        receiver?.let { try { ctx.unregisterReceiver(it) } catch (e: Exception) { } }
        receiver = null
        unbind()
        alerts = emptyList(); bridge = emptyList(); state = emptyList(); stateAt = 0L; kept.clear(); received = 0; heardAt = 0L; askedAt = 0L; testAt = 0L
        if (connected) connected = false
        if (warning != null) warning = null
        if (following != null) following = null
        if (onRoute.isNotEmpty()) onRoute = emptyList()
        offsets.clear()
        if (shown.isNotEmpty()) { shown = emptyList(); engine.map.setWaze(shown) }
    }

    private fun on(kind: Int) = when (kind) {
        CAMERA -> engine.prefs.b(PreferenceKeys.WAZE_CAM, true)
        WORKS -> engine.prefs.b(PreferenceKeys.WAZE_WORKS, true)
        HAZARD -> engine.prefs.b(PreferenceKeys.WAZE_HAZARD, true)
        else -> engine.prefs.b(PreferenceKeys.WAZE_JAM, false)
    }

    private fun start() {
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { try { if (i.action == ACTION) take(i) else takeState(i) } catch (e: Exception) { } }
        }
        try {
            ContextCompat.registerReceiver(ctx, r, IntentFilter(ACTION).apply { addAction(STATE) }, ContextCompat.RECEIVER_EXPORTED)
            receiver = r
        } catch (e: Exception) { }
    }

    private fun take(i: Intent) {
        val type = i.getIntArrayExtra("type") ?: return
        val lat = i.getIntArrayExtra("lat") ?: return
        val lng = i.getIntArrayExtra("lng") ?: return
        if (lat.size != type.size || lng.size != type.size) return
        val trigger = i.getIntArrayExtra("trigger")
        val sub = i.getIntArrayExtra("subType")
        val id = i.getStringArrayExtra("id")
        val title = i.getStringArrayExtra("title")
        i.getStringExtra("from")?.let { from(it) }
        val out = ArrayList<Alert>()
        for (n in 0 until minOf(type.size, 200)) {
            val kind = when (type[n]) {
                1, 10 -> CAMERA                     // police, speed camera
                7, 12 -> WORKS                      // construction, closure
                2, 5, 19, 20, 21, 26 -> HAZARD      // crash, hazard, blocked lane, weather, animal
                3, 4, 32 -> JAM
                else -> continue
            }
            val p = LL(lat[n] / 1e6, lng[n] / 1e6)
            if (abs(p.lat) > 90 || abs(p.lon) > 180) continue
            val at = (trigger?.getOrNull(n) ?: 0).let { if (it <= 0) 500 else it.coerceIn(300, 1000) }
            // (police with a camera at the roadside is subtype 2)
            out.add(Alert(id?.getOrNull(n) ?: "${lat[n]},${lng[n]},$kind", kind, p, at.toDouble(), mobile = type[n] == 1 && sub?.getOrNull(n) == 2))
            note(title?.getOrNull(n), kind)
        }
        bridge = out
        val now = SystemClock.elapsedRealtime()
        heardAt = now
        if (!connected) connected = true
        mix(now)
    }

    /** The other broadcast: the whole state of that Waze, of which the warnings are a part. */
    private fun takeState(i: Intent) {
        val pkg = i.getStringExtra("source_package") ?: return
        // (Flitsmeister sends the same: only Waze is asked for here)
        if (pkg == "nl.flitsmeister" || i.getIntExtra("schema_version", 0) != 1) return
        from(pkg)
        val now = SystemClock.elapsedRealtime()
        stateAt = now
        heardAt = now
        if (!connected) connected = true
        // (it says every second that nothing has changed; and while it knows nothing, or shares only its speed, the arrays are left out)
        val kinds = i.getStringArrayExtra("alert_kinds")
        if (i.getStringExtra("alerts_status") != "valid" || kinds == null) { if (state.isNotEmpty()) { state = emptyList(); mix(now) }; return }
        val lat = i.getDoubleArrayExtra("alert_latitude") ?: return
        val lon = i.getDoubleArrayExtra("alert_longitude") ?: return
        val ids = i.getStringArrayExtra("alert_ids") ?: return
        if (lat.size != kinds.size || lon.size != kinds.size || ids.size != kinds.size) return
        val dist = i.getIntArrayExtra("alert_distance_m"); val trigger = i.getIntArrayExtra("alert_trigger_m")
        val seen = i.getLongArrayExtra("alert_updated_elapsed_ms"); val title = i.getStringArrayExtra("alert_titles")
        val out = ArrayList<Alert>()
        for (n in 0 until minOf(kinds.size, 200)) {
            val kind = when (kinds[n]) { "camera", "mobile_camera", "police" -> CAMERA; "closure" -> WORKS; "hazard", "crash" -> HAZARD; "jam" -> JAM; else -> continue }
            if (lat[n].isNaN() || lon[n].isNaN() || abs(lat[n]) > 90 || abs(lon[n]) > 180) continue
            if (seen != null && n < seen.size && now - seen[n] > 45_000L) continue
            val id = ids[n].take(160)
            // (a camera its patch took from OpenStreetMap, not one of Waze's own)
            val osm = id.startsWith("osm:")
            val limit = if (kind == CAMERA) Regex("(\\d{2,3}) ?(km/h|mph)").find(title?.getOrNull(n).orEmpty())?.groupValues?.get(1)?.toIntOrNull() ?: 0 else 0
            out.add(Alert(id, kind, LL(lat[n], lon[n]), (trigger?.getOrNull(n) ?: 0).let { if (it <= 0) 500 else it.coerceIn(300, 1000) }.toDouble(),
                if (osm) "o" else "w", kinds[n] == "mobile_camera", dist?.getOrNull(n) ?: -1, limit))
            note(title?.getOrNull(n), kind)
        }
        if (out.map { it.id } != state.map { it.id }) { state = out; mix(now) } else { state = out; alerts = merged() }
    }

    private fun from(pkg: String) {
        if (pkg.length > 100) return
        wazeApp = pkg
        if (WarnArt.loadWazeIcon(ctx, pkg)) engine.map.warnArtChanged()
    }

    private fun note(title: String?, kind: Int) {
        val t = title.orEmpty().trim().take(60).ifEmpty { when (kind) { CAMERA -> L.t("Speed camera"); WORKS -> L.t("Roadworks"); HAZARD -> L.t("Hazard"); else -> L.t("Traffic jam") } }
        if (t != lastTitle) lastTitle = t
        lastAt = System.currentTimeMillis()
    }

    /** Both broadcasts together: the same thing in both is there once, with everyone it comes from. */
    private fun merged(): List<Alert> {
        val out = ArrayList(bridge)
        for (a in state) {
            val at = out.indexOfFirst { it.id == a.id || (it.kind == a.kind && Geo.dist(it.pos, a.pos) < 80.0) }
            if (at < 0) out.add(a) else out[at] = out[at].let { b -> Alert(b.id, b.kind, b.pos, b.warnAt, WarnArt.join(b.src, a.src), b.mobile || a.mobile, a.dist, maxOf(a.limit, b.limit)) }
        }
        return out
    }

    private fun mix(now: Long) {
        val out = merged()
        for (a in alerts) if (a.id !in kept) kept[a.id] = a to now
        // (back in the list, or the same thing under another id: not kept as well)
        kept.values.removeAll { (k, _) -> out.any { it.id == k.id || (it.kind == k.kind && Geo.dist(it.pos, k.pos) < 60.0) } || passed(k) }
        alerts = out
        received = out.size
    }

    /** Everyone who knows the camera at [p], as [WarnArt] has it: Waze too, however far away it still is. */
    fun sources(p: LL): String {
        val theirs = (alerts + kept.values.map { it.first }).firstOrNull { it.kind == CAMERA && abs(it.pos.lat - p.lat) < 0.002 && Geo.dist(it.pos, p) < SAME_M }?.src.orEmpty()
        return WarnArt.join(theirs, engine.cameraSources(p)).ifEmpty { "o" }
    }

    /** Behind the car, or too far off to matter. */
    private fun passed(a: Alert): Boolean {
        val fix = engine.fix ?: return false
        val d = Geo.dist(fix.pos, a.pos)
        if (d > KEEP_M) return true
        if (d < 40.0 || fix.speed < 2.0) return false
        var turn = abs(Geo.bearing(fix.pos, a.pos) - fix.heading) % 360.0
        if (turn > 180.0) turn = 360.0 - turn
        return turn > 100.0
    }

    /** From the settings: a made-up camera 300 m ahead, counting down for 20 seconds, to see and hear the warning at home. */
    fun test() { testAt = SystemClock.elapsedRealtime(); testBeeped = false }

    private fun ask(now: Long) {
        askedAt = now
        try { ctx.sendBroadcast(Intent(ACTION_REQUEST).putExtra("from", ctx.packageName).addFlags(Intent.FLAG_RECEIVER_FOREGROUND or Intent.FLAG_INCLUDE_STOPPED_PACKAGES)) } catch (e: Exception) { }
        try { ctx.sendBroadcast(Intent(STATE_REQUEST).setPackage(wazeApp)) } catch (e: Exception) { }
    }

    // binding Waze's service starts it in the background, without opening its screen
    private fun bind() {
        if (wake != null) return
        try {
            @Suppress("DEPRECATION")
            val found = ctx.packageManager.queryIntentServices(Intent(ACTION_WAKE), 0).firstOrNull { it.serviceInfo?.exported == true }
            val service = found?.let { ComponentName(it.serviceInfo.packageName, it.serviceInfo.name) } ?: ComponentName("com.waze", "com.waze.AIDLService")
            val conn = object : ServiceConnection {
                override fun onServiceConnected(n: ComponentName?, b: IBinder?) { askedAt = 0L }
                override fun onServiceDisconnected(n: ComponentName?) { }
            }
            var flags = Context.BIND_AUTO_CREATE
            if (Build.VERSION.SDK_INT >= 30) flags = flags or Context.BIND_INCLUDE_CAPABILITIES
            val ok = ctx.bindService(Intent(ACTION_WAKE).setComponent(service).putExtra("from", ctx.packageName), conn, flags)
            // (kept even when it didn't work, so it isn't tried again every second)
            wake = conn
            if (!ok) try { ctx.unbindService(conn) } catch (e: Exception) { }
        } catch (e: Exception) { }
    }

    private fun unbind() {
        wake?.let { try { ctx.unbindService(it) } catch (e: Exception) { } }
        wake = null
    }

    private fun warn(list: List<Alert>, now: Long) {
        if (testAt > 0L) {
            val gone = now - testAt
            if (gone < TEST_MS) {
                val f = gone.toFloat() / TEST_MS
                warning = Warning(CAMERA, (Math.round(300 * (1 - f) / 10.0) * 10).toInt(), f, "wo", 70)
                if (!testBeeped) { testBeeped = true; engine.wazeBeep() }
                return
            }
            testAt = 0L
        }
        val fix = engine.fix
        var best: Alert? = null
        var bestD = Double.MAX_VALUE
        val near = ArrayList<Pair<Alert, Double>>()
        if (fix != null && list.isNotEmpty()) {
            val route = if (engine.previewing) null else engine.route
            val from = route?.let { nearestOn(it, fix.pos) } ?: -1
            for (a in list) {
                val direct = Geo.dist(fix.pos, a.pos)
                if (direct > 1500.0) continue
                // on a route: only what lies along the road still to come; otherwise only what's ahead of the arrow
                val d = if (route != null && from >= 0) alongRoute(route, from, a.pos, a.kind) ?: continue
                else {
                    if (fix.speed < 2.0) continue
                    var turn = abs(Geo.bearing(fix.pos, a.pos) - fix.heading) % 360.0
                    if (turn > 180.0) turn = 360.0 - turn
                    if (turn > 35.0) continue
                    direct
                }
                if (d <= 1500.0) near += a to d
                if (d <= a.warnAt && d < bestD) { best = a; bestD = d }
            }
        }
        // the app's own cameras (OpenStreetMap): one nearer than anything Waze has, and not the same one
        val own = engine.camAhead
        if (own != null && on(CAMERA) && own.second <= 1000.0 && best.let { it == null || (own.second < bestD - 1.0 && !(it.kind == CAMERA && Geo.dist(it.pos, own.first) < SAME_M)) }) {
            best = Alert("own" + Math.round(own.first.lat * 1e4) + "," + Math.round(own.first.lon * 1e4), CAMERA, own.first, 500.0, sources(own.first)); bestD = own.second
        }
        val b = best
        val next = b?.let { a ->
            val pin = shown.firstOrNull { it.kind == a.kind && it.pos === a.pos }
            Warning(a.kind, (Math.round(bestD / 10.0) * 10).toInt(), (1.0 - bestD / a.warnAt).toFloat().coerceIn(0f, 1f), pin?.src ?: if (a.kind == CAMERA) WarnArt.join(a.src, engine.cameraSources(a.pos)) else a.src,
                pin?.limit ?: a.limit.takeIf { it > 0 } ?: engine.limitAt(a.pos))
        }
        if (next != warning) warning = next
        // (the one after: not the same thing reported twice)
        val then = if (b == null) null else near.filter { it.second > bestD + 150.0 && it.first !== b }.minByOrNull { it.second }
            ?.let { Warning(it.first.kind, (Math.round(it.second / 10.0) * 10).toInt(), 0f, it.first.src) }
        if (then != following) following = then
        if (b != null) {
            // (the app's own cameras have an alert of their own already)
            if (now - (warned[b.id] ?: -WARN_AGAIN_MS) >= WARN_AGAIN_MS && !b.id.startsWith("own")) engine.wazeBeep(b.kind)
            warned[b.id] = now
            if (warned.size > 200) warned.entries.removeAll { now - it.value > WARN_AGAIN_MS }
        }
    }

    /** The route point the car is at, or -1 when it's off the route. */
    private fun nearestOn(r: Route, p: LL): Int {
        if (r !== routeOf) { routeOf = r; routeAt = 0 }
        fun search(a: Int, b: Int): Pair<Int, Double> {
            var at = -1; var min = Double.MAX_VALUE
            for (i in a until b) { val d = segDist(p, r.pts[i], r.pts[i + 1]); if (d < min) { min = d; at = i } }
            return at to min
        }
        val last = r.pts.size - 1
        if (last < 1) return -1
        var (at, d) = search((routeAt - 20).coerceIn(0, last), (routeAt + 300).coerceAtMost(last))
        if (d > 60.0) search(0, last).let { at = it.first; d = it.second }
        if (at < 0 || d > 60.0) return -1
        routeAt = at
        return at
    }

    private fun alongRoute(r: Route, from: Int, p: LL, kind: Int): Double? {
        var i = from
        val end = r.cum[from] + 1600.0
        var at = -1; var near = if (kind == CAMERA) BESIDE_CAM else BESIDE
        while (i < r.pts.size - 1 && r.cum[i] < end) {
            val d = segDist(p, r.pts[i], r.pts[i + 1])
            // (the nearest place on the road, not the first that's near enough: with more room that would be well before it)
            if (d < near) { near = d; at = i } else if (at >= 0 && r.cum[i] - r.cum[at] > 200.0) break
            i++
        }
        if (at < 0) return null
        val d = r.cum[at] - r.cum[from] + Geo.dist(r.pts[at], p) - Geo.dist(r.pts[from], engine.fix?.pos ?: r.pts[from])
        return d.takeIf { it > -20.0 }?.coerceAtLeast(0.0)
    }

    /** Metres from a point to a short stretch of road (flat earth, fine at this size). */
    private fun segDist(p: LL, a: LL, b: LL): Double {
        val ky = 111_320.0
        val kx = ky * cos(Math.toRadians(p.lat))
        val ax = (a.lon - p.lon) * kx; val ay = (a.lat - p.lat) * ky
        val dx = (b.lon - a.lon) * kx; val dy = (b.lat - a.lat) * ky
        val len = dx * dx + dy * dy
        val t = if (len > 0) (-(ax * dx + ay * dy) / len).coerceIn(0.0, 1.0) else 0.0
        return hypot(ax + t * dx, ay + t * dy)
    }

    companion object {
        const val CAMERA = 0
        const val WORKS = 1
        const val HAZARD = 2
        const val JAM = 3
        private const val ACTION = "org.ungoogled.waze.ALERTS"
        private const val STATE = "nl.johninnl.navigation.NAVIGATION_STATE"
        private const val STATE_REQUEST = "nl.johninnl.navigation.NAVIGATION_STATE_REQUEST"
        /** Cameras this close together are one and the same. */
        const val SAME_M = 120.0
        /** How far beside the route something still belongs to it (m). A camera more: Waze's are where a driver tapped, and wide roads have theirs over on the other side. */
        private const val BESIDE = 45.0
        private const val BESIDE_CAM = 90.0
        private const val STATE_MS = 40_000L
        private const val ACTION_REQUEST = "org.ungoogled.waze.ALERTS_REQUEST"
        private const val ACTION_WAKE = "org.ungoogled.waze.WAKE"
        private const val ASK_MS = 15_000L
        private const val LIVE_MS = 45_000L
        private const val DROP_MS = 180_000L
        private const val KEEP_MS = 180_000L
        private const val KEEP_M = 2000.0
        private const val TEST_MS = 20_000L
        private const val WARN_AGAIN_MS = 300_000L
    }
}
