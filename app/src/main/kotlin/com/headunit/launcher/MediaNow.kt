package com.headunit.launcher

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.support.v4.media.MediaBrowserCompat
import android.support.v4.media.session.MediaControllerCompat
import android.support.v4.media.session.MediaSessionCompat
import android.support.v4.media.session.PlaybackStateCompat
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/**
 * What's playing on the head unit (any music or radio app), for the media bar on the driving screen (Reddit, mrEnmi).
 *
 * Play / pause, next and back always work: they're sent as the media buttons a steering wheel or keyboard would press, which the
 * app that last played picks up, with no permission. The song, artist and artwork need notification access (the same permission
 * home screen launchers use for their media widget); with it the bar follows the app's own media session and controls it directly.
 * Without it the bar shows only while something is playing (Android says whether music is playing; that's all it says).
 *
 * Where notification access can't be given (the GitHub edition: Play Protect blocks apps from a file that ask for it), the song comes
 * from the "now playing" broadcasts that some music apps send to every app, with no permission: the phone's own music app and many
 * local players, and Spotify with "Device broadcast status" switched on in its settings. Apps that send none (YouTube Music and most
 * streaming apps) still show just "Media". It's only used while the bar is showing, and never when notification access is given.
 *
 * Light on purpose for 2 GB head units: nothing runs while the driving screen isn't showing, with access it only listens (no
 * polling), without it it asks Android once every 3 seconds, and the artwork is kept small (160 px).
 */
object MediaNow {
    var title by mutableStateOf("")
    var artist by mutableStateOf("")
    var app by mutableStateOf("")
    var art by mutableStateOf<ImageBitmap?>(null)
    var playing by mutableStateOf(false)
    /** When something was last heard playing (uptime ms), so the bar stays a few minutes after a pause. */
    var lastPlayAt by mutableStateOf(0L)
    var hasAccess by mutableStateOf(false)

    // ---- more, for the player on the trip card (ui/MusicPage.kt) ----
    var album by mutableStateOf("")
    /** The artwork large enough to fill the card (the small one is [art]). */
    var cover by mutableStateOf<ImageBitmap?>(null)
    /** A song waiting to be played. [icon]: its small picture when the app sent it along, [uri] where else to get it. */
    class Song(val id: Long, val title: String, val artist: String, val icon: Bitmap?, val uri: android.net.Uri?,
               /** From the app's own lists (see [browse]) rather than its session: how to ask for it. */
               val mediaId: String = "")
    /** What the music app says it'll play, in order, with the song playing now at [queueAt] (-1: not known). Empty: it doesn't say. */
    var queue by mutableStateOf<List<Song>>(emptyList())
    var queueAt by mutableStateOf(-1)
    /** Playing over: "off", "all", "one", or "" when it can't be set. */
    var repeat by mutableStateOf("")
    /** In mixed order; null when it can't be set. */
    var shuffle by mutableStateOf<Boolean?>(null)
    var canSeek by mutableStateOf(false)

    // where the song is, for the ring round the cover (0 length = not known)
    var durationMs by mutableStateOf(0L)
        private set
    private var posMs = 0L
    private var posAt = 0L
    private var posSpeed = 0f

    /** How far through the song, 0 to 1. */
    fun progress(): Float {
        val len = durationMs
        if (len <= 0L) return 0f
        val on = if (playing && posAt > 0L) ((SystemClock.elapsedRealtime() - posAt) * posSpeed).toLong() else 0L
        return ((posMs + on).toFloat() / len).coerceIn(0f, 1f)
    }

    /** The session once more through the media library, which knows about repeating and mixing (Android's own class doesn't). */
    private var compat: MediaControllerCompat? = null
    private val compatCb = object : MediaControllerCompat.Callback() {
        override fun onSessionReady() { readModes() }
        override fun onRepeatModeChanged(repeatMode: Int) { readModes() }
        override fun onShuffleModeChanged(shuffleMode: Int) { readModes() }
    }
    /** The app can't repeat by itself: the song is taken back to its start from here, just before it ends. */
    private var ownLoop = false
    private val loopTick = Runnable { loopNow() }

    private fun words(a: PlaybackState.CustomAction) = (a.action + " " + a.name).lowercase()
    private fun custom(vararg w: String): PlaybackState.CustomAction? = try { ctrl?.playbackState?.customActions?.firstOrNull { a -> w.any { it in words(a) } } } catch (e: Throwable) { null }
    private fun can(action: Long): Boolean = try { ((compat?.playbackState?.actions ?: 0L) and action) != 0L } catch (e: Throwable) { false }

    private fun readModes() {
        val cc = compat
        val mode = try { cc?.repeatMode ?: -1 } catch (e: Throwable) { -1 }
        val mix = try { cc?.shuffleMode ?: -1 } catch (e: Throwable) { -1 }
        repeat = when {
            ctrl == null -> ""
            ownLoop -> "one"
            mode == PlaybackStateCompat.REPEAT_MODE_ONE -> "one"
            mode == PlaybackStateCompat.REPEAT_MODE_ALL || mode == PlaybackStateCompat.REPEAT_MODE_GROUP -> "all"
            can(PlaybackStateCompat.ACTION_SET_REPEAT_MODE) || custom("repeat", "loop") != null -> "off"
            canSeek && durationMs > 0L -> "off"
            else -> ""
        }
        shuffle = when {
            ctrl == null -> null
            mix > 0 -> true
            can(PlaybackStateCompat.ACTION_SET_SHUFFLE_MODE) || custom("shuffle") != null -> false
            else -> null
        }
    }

    /** Off, the whole list, one song, and round again. An app that can't do that itself still gets one song over and over, done from here. */
    fun nextRepeat() {
        val cc = compat
        try {
            if (cc != null && can(PlaybackStateCompat.ACTION_SET_REPEAT_MODE)) {
                val to = when (repeat) { "off" -> PlaybackStateCompat.REPEAT_MODE_ALL; "all" -> PlaybackStateCompat.REPEAT_MODE_ONE; else -> PlaybackStateCompat.REPEAT_MODE_NONE }
                cc.transportControls.setRepeatMode(to)
                // (shown at once; the app's own word follows and is the one that counts)
                repeat = when (repeat) { "off" -> "all"; "all" -> "one"; else -> "off" }
                main.postDelayed({ readModes() }, 900L)
                return
            }
            val c = custom("repeat", "loop")
            if (c != null) { ctrl?.transportControls?.sendCustomAction(c, null); main.postDelayed({ readModes() }, 500L); return }
        } catch (e: Throwable) { }
        ownLoop = !ownLoop
        readModes(); planLoop()
    }

    fun toggleShuffle() {
        val cc = compat
        try {
            if (cc != null && can(PlaybackStateCompat.ACTION_SET_SHUFFLE_MODE)) {
                val on = shuffle != true
                cc.transportControls.setShuffleMode(if (on) PlaybackStateCompat.SHUFFLE_MODE_ALL else PlaybackStateCompat.SHUFFLE_MODE_NONE)
                shuffle = on
                main.postDelayed({ readModes() }, 900L)
            } else custom("shuffle")?.let { ctrl?.transportControls?.sendCustomAction(it, null); main.postDelayed({ readModes() }, 500L) }
        } catch (e: Throwable) { }
    }

    private fun planLoop() {
        main.removeCallbacks(loopTick)
        if (!ownLoop || !playing || durationMs <= 0L) return
        val left = ((1f - progress()) * durationMs).toLong()
        main.postDelayed(loopTick, (left - 700L).coerceIn(0L, 20_000L))
    }

    private fun loopNow() {
        if (!ownLoop || !playing || durationMs <= 0L) return
        val left = ((1f - progress()) * durationMs).toLong()
        if (left > 900L) { planLoop(); return }
        try { ctrl?.transportControls?.seekTo(0L) } catch (e: Throwable) { }
        posMs = 0L; posAt = SystemClock.elapsedRealtime()
        planLoop()
    }

    /** To [f] of the song, 0 to 1. */
    fun seek(f: Float) {
        val to = (durationMs * f.coerceIn(0f, 1f)).toLong()
        try { ctrl?.transportControls?.seekTo(to) ?: return } catch (e: Throwable) { return }
        posMs = to; posAt = SystemClock.elapsedRealtime()
        planLoop()
    }

    fun play(s: Song) {
        try { if (s.mediaId.isNotEmpty()) ctrl?.transportControls?.playFromMediaId(s.mediaId, null) else ctrl?.transportControls?.skipToQueueItem(s.id) } catch (e: Throwable) { }
    }

    // ---- the queue of an app whose session doesn't carry one (Namida): it's in the lists the app offers cars and watches ----
    private var browser: MediaBrowserCompat? = null
    private var browsedPkg = ""
    private var queueFolder = ""
    private var found: List<MediaBrowserCompat.MediaItem> = emptyList()
    /** The player is on show: these lists are only asked for while it is. */
    private var wanted = 0
    fun wantQueue(on: Boolean) { wanted = (wanted + if (on) 1 else -1).coerceAtLeast(0); if (on) browse() else if (wanted == 0) { main.postDelayed({ if (wanted == 0) unbrowse() }, 20_000L) } }

    private val QUEUE_WORDS = listOf("queue", "now playing", "up next", "warteschlange", "file d'attente", "cola", "coda", "wachtrij", "kolejka", "очередь")
    private const val NAMIDA = "com.msob7y.namida"

    private fun browse() {
        val c = ctx ?: return
        val pkg = ctrl?.packageName ?: return
        if (wanted == 0 || sessionQueue > 1) return
        if (browser != null && browsedPkg == pkg) { ask(); return }
        unbrowse()
        try {
            val service = c.packageManager.queryIntentServices(android.content.Intent("android.media.browse.MediaBrowserService").setPackage(pkg), 0).firstOrNull()?.serviceInfo ?: return
            browsedPkg = pkg
            browser = MediaBrowserCompat(c, ComponentName(service.packageName, service.name), object : MediaBrowserCompat.ConnectionCallback() {
                override fun onConnected() { ask() }
                override fun onConnectionFailed() { browser = null }
            }, null).also { it.connect() }
        } catch (e: Throwable) { browser = null }
    }

    private fun unbrowse() {
        try { browser?.disconnect() } catch (e: Throwable) { }
        browser = null; browsedPkg = ""; queueFolder = ""
        if (found.isNotEmpty()) { found = emptyList(); showFound() }
    }

    private val askSoon = Runnable { browse() }

    private fun ask() {
        val b = browser ?: return
        if (!b.isConnected) return
        val root = try { b.root } catch (e: Throwable) { return }
        try {
            if (queueFolder.isEmpty()) load(b, root) { items ->
                // (Namida lists its own library beside the queue)
                val f = items.firstOrNull { i ->
                    val id = i.mediaId.orEmpty(); val words = (id + " " + i.description.title).lowercase()
                    i.isBrowsable && if (b.serviceComponent.packageName == NAMIDA) !id.startsWith("library:") else QUEUE_WORDS.any { it in words }
                }
                if (f != null) { queueFolder = f.mediaId.orEmpty(); ask() }
                else { val songs = items.filter { it.isPlayable }; if (songs.any { same(it) }) { found = songs; showFound() } }
            } else load(b, queueFolder) { items -> found = items.filter { it.isPlayable }; showFound() }
        } catch (e: Throwable) { }
    }

    /** One list of the app's, asked for afresh. */
    private fun load(b: MediaBrowserCompat, id: String, got: (List<MediaBrowserCompat.MediaItem>) -> Unit) {
        try { b.unsubscribe(id) } catch (e: Throwable) { }
        b.subscribe(id, object : MediaBrowserCompat.SubscriptionCallback() {
            override fun onChildrenLoaded(parentId: String, children: MutableList<MediaBrowserCompat.MediaItem>) { main.post { if (browser === b) got(children) } }
        })
    }

    private fun same(i: MediaBrowserCompat.MediaItem): Boolean {
        val id = try { ctrl?.metadata?.getString(MediaMetadata.METADATA_KEY_MEDIA_ID) } catch (e: Throwable) { null }
        if (!id.isNullOrEmpty() && id == i.mediaId) return true
        return title.isNotEmpty() && i.description.title?.toString()?.trim() == title
    }

    private fun showFound() {
        if (sessionQueue > 1) return
        val at = found.indexOfFirst { same(it) }
        val from = at.coerceAtLeast(0)
        queue = found.subList(from, minOf(found.size, from + 100)).mapIndexedNotNull { n, i ->
            val d = i.description
            val t = d.title?.toString()?.trim().orEmpty()
            if (t.isEmpty()) null else Song((from + n).toLong(), t, d.subtitle?.toString()?.trim().orEmpty(), d.iconBitmap, d.iconUri, i.mediaId.orEmpty())
        }
        queueSize = found.size; queueAt = at
    }
    /** How many songs the session itself lists. */
    private var sessionQueue = 0

    private fun readQueue(list: List<android.media.session.MediaSession.QueueItem>?) {
        val now = try { ctrl?.playbackState?.activeQueueItemId ?: -1L } catch (e: Throwable) { -1L }
        val all = list.orEmpty()
        sessionQueue = all.size
        if (all.size <= 1) { main.removeCallbacks(askSoon); main.postDelayed(askSoon, 400L); if (found.isNotEmpty()) { showFound(); return } }
        val at = all.indexOfFirst { it.queueId == now }
        // (a list can be thousands long: the part from the song playing now on is what's shown)
        val from = at.coerceAtLeast(0)
        queue = try {
            all.subList(from, minOf(all.size, from + 100)).map { q ->
                val d = q.description
                Song(q.queueId, d.title?.toString()?.trim().orEmpty(), d.subtitle?.toString()?.trim().orEmpty(), d.iconBitmap, d.iconUri)
            }.filter { it.title.isNotEmpty() }
        } catch (e: Throwable) { emptyList() }
        queueSize = all.size
        queueAt = at
    }
    var queueSize by mutableStateOf(0)
        private set

    // the small pictures of the songs waiting, kept while the app runs (at most 60, some 10 KB each)
    private val thumbs = object : android.util.LruCache<String, ImageBitmap>(60) {}
    fun thumb(s: Song): ImageBitmap? = thumbs.get(s.uri?.toString() ?: ("#" + s.id + s.title))
    /** Off the main thread. */
    fun loadThumb(c: Context, s: Song): ImageBitmap? {
        thumb(s)?.let { return it }
        val b = try {
            if (s.icon != null) s.icon
            else {
                val u = s.uri ?: return null
                val o = android.graphics.BitmapFactory.Options()
                val bytes = when (u.scheme) {
                    "http", "https" -> {
                        val con = java.net.URL(u.toString()).openConnection() as java.net.HttpURLConnection
                        con.connectTimeout = 6000; con.readTimeout = 8000
                        try { con.inputStream.use { it.readBytes() } } finally { con.disconnect() }
                    }
                    else -> c.contentResolver.openInputStream(u)?.use { it.readBytes() } ?: return null
                }
                o.inJustDecodeBounds = true
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
                o.inSampleSize = maxOf(1, minOf(o.outWidth, o.outHeight) / 120)
                o.inJustDecodeBounds = false
                android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
            }
        } catch (e: Throwable) { null } ?: return null
        val out = try { scaled(b, 120f) } catch (e: Throwable) { null } ?: return null
        thumbs.put(s.uri?.toString() ?: ("#" + s.id + s.title), out)
        return out
    }

    private fun scaled(b: Bitmap, most: Float): ImageBitmap {
        val s = most / maxOf(b.width, b.height).coerceAtLeast(1)
        return (if (s < 1f) Bitmap.createScaledBitmap(b, (b.width * s).toInt().coerceAtLeast(1), (b.height * s).toInt().coerceAtLeast(1), true) else b).asImageBitmap()
    }

    private val main = Handler(Looper.getMainLooper())
    private var ctx: Context? = null
    private var users = 0
    private var mgr: MediaSessionManager? = null
    private var ctrl: MediaController? = null
    private var artFrom: Bitmap? = null
    private var activeHits = 0

    /** How long the bar stays after the music stops. */
    private const val KEEP_MS = 3 * 60_000L

    /** The bar is worth showing: playing now, or paused within the last few minutes. */
    fun showing(now: Long = SystemClock.uptimeMillis()): Boolean = playing || (lastPlayAt > 0L && now - lastPlayAt < KEEP_MS)

    /**
     * The song and artwork need notification access. This fork asks for it in the APK built from GitHub too (the original only in
     * the Play edition, as Play Protect can object to installing such an app from a file).
     */
    val songInfoPossible: Boolean get() = true

    fun accessGranted(c: Context): Boolean = songInfoPossible && try {
        androidx.core.app.NotificationManagerCompat.getEnabledListenerPackages(c).contains(c.packageName)
    } catch (e: Throwable) { false }

    /** The Android page where notification access is given (some head units hide it: then the app's own info page). */
    fun openAccessSettings(c: Context) {
        val tries = listOf(
            android.content.Intent(android.provider.Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
            android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:" + c.packageName)),
        )
        for (i in tries) {
            try { c.startActivity(i.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)); return } catch (e: Throwable) { }
        }
    }

    /** The driving screen is showing: start following what's playing. Pairs with [stop]. */
    fun start(c: Context) {
        users++
        if (users > 1) return
        ctx = c.applicationContext
        connect()
        main.post(poll)
    }

    fun stop() {
        users = (users - 1).coerceAtLeast(0)
        if (users > 0) return
        main.removeCallbacks(poll)
        disconnect()
    }

    /** Notification access was just given or taken away (MediaListener calls this, as does coming back from the settings page). */
    fun recheck() { main.post { if (users > 0) { disconnect(); connect() } } }

    private val sessionsChanged = MediaSessionManager.OnActiveSessionsChangedListener { list -> main.post { pick(list) } }

    // ---- the song without notification access: the broadcasts some music apps send ----
    private var bcast: android.content.BroadcastReceiver? = null
    /** The player that sent the last broadcast said it was paused: a later playing sound with no new broadcast isn't its song. */
    private var bPaused = false
    /** When the broadcast song ends (uptime ms, 0 = not known): past it with nothing new, it's no longer shown. */
    private var bUntil = 0L

    /** The music apps whose "now playing" broadcasts are listened for, and what the bar calls them (no name when it isn't known). */
    private val bcastApps = linkedMapOf(
        "com.android.music" to "", "com.sec.android.app.music" to "Samsung Music", "com.miui.player" to "Mi Music", "com.htc.music" to "",
        "com.spotify.music" to "Spotify", "com.amazon.mp3" to "Amazon Music", "com.andrew.apollo" to "Apollo", "com.android.mediacenter" to "",
        "com.nullsoft.winamp" to "Winamp", "fm.last.android" to "", "com.rdio.android" to "Rdio",
    )

    private fun listen() {
        val c = ctx ?: return
        if (bcast != null) return
        val r = object : android.content.BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: android.content.Intent?) { try { onBroadcast(intent) } catch (e: Throwable) { } }
        }
        val f = android.content.IntentFilter()
        for (app in bcastApps.keys) for (what in listOf("metachanged", "metadatachanged", "playstatechanged", "playbackstatechanged")) f.addAction("$app.$what")
        try {
            if (android.os.Build.VERSION.SDK_INT >= 33) c.registerReceiver(r, f, null, main, Context.RECEIVER_EXPORTED) else c.registerReceiver(r, f, null, main)
            bcast = r
        } catch (e: Throwable) { }
    }

    private fun unlisten() {
        val r = bcast ?: return
        bcast = null
        try { ctx?.unregisterReceiver(r) } catch (e: Throwable) { }
    }

    private fun onBroadcast(i: android.content.Intent?) {
        if (hasAccess || i == null) return
        val action = i.action ?: return
        val appKey = bcastApps.keys.firstOrNull { action.startsWith("$it.") } ?: return
        val now = SystemClock.uptimeMillis()
        val track = i.getStringExtra("track")?.trim().orEmpty()
        if (track.isNotEmpty() && (action.endsWith("metachanged") || action.endsWith("metadatachanged"))) {
            title = track
            artist = (i.getStringExtra("artist")?.trim()?.takeIf { it.isNotEmpty() } ?: i.getStringExtra("album")?.trim()?.takeIf { it.isNotEmpty() }).orEmpty()
            app = bcastApps[appKey].orEmpty()
            art = null; artFrom = null
            // (the song's length, where the player says: Spotify's "length", others' "duration", in milliseconds)
            val len = maxOf(millis(i, "length"), millis(i, "duration"))
            bUntil = if (len in 10_000L..3_600_000L) now + len + 15_000L else 0L
            bPaused = false
            lastPlayAt = now
        }
        if (i.hasExtra("playing")) {
            val p = i.getBooleanExtra("playing", false)
            bPaused = !p
            if (p) lastPlayAt = now
        }
    }

    /** A number of milliseconds in a broadcast, whether the player sent it as an int or a long (0 when there isn't one). */
    private fun millis(i: android.content.Intent, key: String): Long {
        if (!i.hasExtra(key)) return 0L
        val v = try { i.extras?.get(key) } catch (e: Throwable) { null }
        return (v as? Number)?.toLong() ?: 0L
    }

    /** Without access: drops a broadcast song that can't be the one playing now (see [bPaused], [bUntil]). */
    private fun checkBroadcastSong(active: Boolean) {
        if (title.isEmpty()) return
        val now = SystemClock.uptimeMillis()
        val stale = active && ((bPaused) || (bUntil > 0L && now > bUntil))
        if (stale || lastPlayAt == 0L) { title = ""; artist = ""; app = ""; bPaused = false; bUntil = 0L }
    }

    private fun connect() {
        val c = ctx ?: return
        hasAccess = accessGranted(c)
        if (!hasAccess) { listen(); return }
        unlisten()
        try {
            val m = c.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val who = ComponentName(c, MediaListener::class.java)
            m.addOnActiveSessionsChangedListener(sessionsChanged, who, main)
            mgr = m
            pick(m.getActiveSessions(who))
        } catch (e: Throwable) {
            // (access can be listed but not yet usable for a moment after it's given)
            hasAccess = false
        }
    }

    private fun disconnect() {
        unlisten()
        try { mgr?.removeOnActiveSessionsChangedListener(sessionsChanged) } catch (e: Throwable) { }
        mgr = null
        follow(null)
    }

    /** The session to follow: one that's playing, else the most recent (Android lists the most recent first). Never our own. */
    private fun pick(list: List<MediaController>?) {
        val c = ctx ?: return
        val others = list.orEmpty().filter { it.packageName != c.packageName }
        val best = others.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING } ?: others.firstOrNull()
        if (best?.sessionToken != ctrl?.sessionToken) follow(best)
    }

    private val cb = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) { readMeta(metadata) }
        override fun onPlaybackStateChanged(state: PlaybackState?) { readState(state) }
        override fun onQueueChanged(queue: MutableList<android.media.session.MediaSession.QueueItem>?) { readQueue(queue) }
        override fun onSessionDestroyed() { main.post { follow(null); try { mgr?.let { pick(it.getActiveSessions(ComponentName(ctx ?: return@post, MediaListener::class.java))) } } catch (e: Throwable) { } } }
    }

    private fun follow(m: MediaController?) {
        try { ctrl?.unregisterCallback(cb) } catch (e: Throwable) { }
        try { compat?.unregisterCallback(compatCb) } catch (e: Throwable) { }
        compat = null; ownLoop = false; sessionQueue = 0
        if (m == null || m.packageName != browsedPkg) unbrowse()
        main.removeCallbacks(loopTick)
        ctrl = m
        if (m == null) {
            album = ""; cover = null; queue = emptyList(); queueAt = -1; queueSize = 0; repeat = ""; shuffle = null; canSeek = false
            if (hasAccess) { title = ""; artist = ""; art = null; artFrom = null; playing = false }
            durationMs = 0L; posMs = 0L; posAt = 0L
            return
        }
        try { m.registerCallback(cb, main) } catch (e: Throwable) { }
        try { compat = MediaControllerCompat(ctx!!, MediaSessionCompat.Token.fromToken(m.sessionToken)).also { it.registerCallback(compatCb, main) } } catch (e: Throwable) { }
        app = try {
            val pm = ctx!!.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(m.packageName, 0)).toString()
        } catch (e: Throwable) { "" }
        readMeta(m.metadata)
        readState(m.playbackState)
        try { readQueue(m.queue) } catch (e: Throwable) { }
    }

    private fun readMeta(md: MediaMetadata?) {
        // (a field sent empty counts as missing: some players send an empty title and put the name in the display title or the
        // description instead, which left the bar saying just "Media", bijindas)
        fun f(k: String): String? = try { md?.getString(k)?.trim()?.takeIf { it.isNotEmpty() } } catch (e: Throwable) { null }
        val desc = try { md?.description } catch (e: Throwable) { null }
        title = f(MediaMetadata.METADATA_KEY_TITLE) ?: f(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: desc?.title?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: ""
        artist = f(MediaMetadata.METADATA_KEY_ARTIST) ?: f(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE) ?: f(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: f(MediaMetadata.METADATA_KEY_ALBUM) ?: desc?.subtitle?.toString()?.trim()?.takeIf { it.isNotEmpty() } ?: ""
        // (on to another song: where it stands in the app's list, which may have changed too)
        if (sessionQueue <= 1) { showFound(); main.removeCallbacks(askSoon); main.postDelayed(askSoon, 700L) }
        album = f(MediaMetadata.METADATA_KEY_ALBUM).orEmpty().takeIf { it != artist && it != title }.orEmpty()
        durationMs = try { md?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L } catch (e: Throwable) { 0L }
        val b = try {
            md?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md?.getBitmap(MediaMetadata.METADATA_KEY_ART) ?: md?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        } catch (e: Throwable) { null }
        if (b === artFrom) return
        artFrom = b
        cover = try { if (b == null || b.isRecycled) null else scaled(b, 720f) } catch (e: Throwable) { null }
        art = try {
            if (b == null || b.isRecycled) null
            else {
                // small: it is shown at about 50 dp at most
                val s = 160f / maxOf(b.width, b.height).coerceAtLeast(1)
                (if (s < 1f) Bitmap.createScaledBitmap(b, (b.width * s).toInt().coerceAtLeast(1), (b.height * s).toInt().coerceAtLeast(1), true) else b).asImageBitmap()
            }
        } catch (e: Throwable) { null }
    }

    private fun readState(st: PlaybackState?) {
        val now = st?.state == PlaybackState.STATE_PLAYING || st?.state == PlaybackState.STATE_BUFFERING
        if (now || playing) lastPlayAt = SystemClock.uptimeMillis()
        playing = now
        posMs = st?.position?.coerceAtLeast(0L) ?: 0L
        posAt = st?.lastPositionUpdateTime ?: 0L
        posSpeed = st?.playbackSpeed ?: 0f
        canSeek = ((st?.actions ?: 0L) and PlaybackState.ACTION_SEEK_TO) != 0L
        // (on to another song: the list starts at that one)
        val id = st?.activeQueueItemId ?: -1L
        if (id >= 0L && sessionQueue > 1 && queue.firstOrNull()?.id != id) try { readQueue(ctrl?.queue) } catch (e: Throwable) { }
        readModes(); planLoop()
    }

    /** Without access: is anything playing? Asked every 3 seconds while the driving screen shows. Twice running counts, so a
     *  spoken direction on the Media channel doesn't bring the bar up by itself. */
    private val poll = object : Runnable {
        override fun run() {
            val c = ctx
            if (users <= 0 || c == null) return
            // (the few minutes after a pause are up: hide the bar)
            if (!playing && lastPlayAt > 0L && SystemClock.uptimeMillis() - lastPlayAt >= KEEP_MS) lastPlayAt = 0L
            if (!hasAccess) {
                // (given access in Android's settings while we were away)
                if (accessGranted(c)) { connect(); if (hasAccess) { main.postDelayed(this, 3000L); return } }
                val am = c.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
                val active = try { am?.isMusicActive == true } catch (e: Throwable) { false }
                activeHits = if (active) activeHits + 1 else 0
                val now = activeHits >= 2
                if (now || playing) lastPlayAt = SystemClock.uptimeMillis()
                playing = now
                checkBroadcastSong(active)
            }
            main.postDelayed(this, 3000L)
        }
    }

    /** "toggle", "next" or "prev". */
    fun press(c: Context, what: String) {
        val m = ctrl
        if (m != null) {
            try {
                val t = m.transportControls
                when (what) {
                    "next" -> t.skipToNext()
                    "prev" -> t.skipToPrevious()
                    else -> if (m.playbackState?.state == PlaybackState.STATE_PLAYING) t.pause() else t.play()
                }
                return
            } catch (e: Throwable) { }
        }
        val code = when (what) { "next" -> KeyEvent.KEYCODE_MEDIA_NEXT; "prev" -> KeyEvent.KEYCODE_MEDIA_PREVIOUS; else -> KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE }
        try {
            val am = c.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val t = SystemClock.uptimeMillis()
            am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_DOWN, code, 0))
            am.dispatchMediaKeyEvent(KeyEvent(t, t, KeyEvent.ACTION_UP, code, 0))
        } catch (e: Throwable) { }
        // (no access: show the change straight away rather than wait for the next check)
        if (!hasAccess && what == "toggle") { playing = !playing; activeHits = if (playing) 2 else 0; lastPlayAt = SystemClock.uptimeMillis() }
    }
}

/**
 * Only here so Android can give Horizon Nav notification access, which is what lets the media bar see what's playing. It reads no
 * notifications.
 */
class MediaListener : NotificationListenerService() {
    override fun onListenerConnected() { MediaNow.recheck() }
    override fun onListenerDisconnected() { MediaNow.recheck() }
}
