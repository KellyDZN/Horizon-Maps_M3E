package com.headunit.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.SystemClock

/**
 * Keeps navigation running while another app is in front (music, phone projection...).
 * It does no work itself: being a foreground location service lets the app keep its GPS updates and voice
 * guidance going in the background. It runs only while a route is active and shows a notification that opens the map.
 *
 * While navigating, the notification also shows the next turn (arrow, distance and road), marked as a navigation
 * notification, so car launchers, smartwatches and other screens that read navigation notifications can show it.
 */
class NavService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // one of the notification's buttons
        val button = intent?.action
        if (button == ACTION_END || button == ACTION_MUTE) {
            try { onButton?.invoke(button) } catch (e: Throwable) { }
            if (!running) stopSelf()
            return START_NOT_STICKY
        }
        val text = intent?.getStringExtra(EXTRA_TEXT).orEmpty().ifBlank { L.t("Navigating") }
        plainText = text
        lastSig = ""
        val n = notification(this, text)
        try {
            if (Build.VERSION.SDK_INT >= 29) startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION)
            else startForeground(ID, n)
            running = true
            // (the turn may have been worked out before the service was up: standing still, no other update would follow)
            again?.let { postExec.execute(it) }
        } catch (e: Exception) {
            // not allowed to start in the foreground right now (e.g. no location permission): just stop
            running = false
            stopSelf()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        running = false
        lastSig = ""; again = null
        super.onDestroy()
    }

    companion object {
        internal const val ID = 7
        private const val CHANNEL = "nav"
        private const val EXTRA_TEXT = "text"
        const val ACTION_END = "com.headunit.launcher.END"
        const val ACTION_MUTE = "com.headunit.launcher.MUTE"
        const val ACTION_FUEL = "com.headunit.launcher.FUEL"
        /** What the End and Mute buttons do (set by the app's screen while it's there). */
        @Volatile var onButton: ((String) -> Unit)? = null
        /** The last update, to post once more when the service (re)starts. */
        @Volatile private var again: Runnable? = null

        @Volatile private var running = false
        @Volatile private var plainText = L.t("Navigating")
        private var lastSig = ""
        private var lastPost = 0L
        private var lastTurn = ""

        private fun channel(ctx: Context) {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(NotificationChannel(CHANNEL, L.t("Navigation"), NotificationManager.IMPORTANCE_LOW).apply {
                description = L.t("Shown while a route is running, with the next turn")
                setShowBadge(false)
            })
        }

        /** The notification's Close button: handled by the app's screen, which closes as its own Close Horizon Nav does. */
        const val ACTION_CLOSE = "com.headunit.launcher.CLOSE"
        private fun closeAction(ctx: Context): Notification.Action = Notification.Action.Builder(null as android.graphics.drawable.Icon?, L.t("Close"),
            PendingIntent.getActivity(ctx, 1, Intent(ctx, MainActivity::class.java).setAction(ACTION_CLOSE)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)).build()

        private fun openApp(ctx: Context): PendingIntent = PendingIntent.getActivity(
            ctx, 0,
            Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        private fun notification(ctx: Context, text: String): Notification {
            channel(ctx)
            return Notification.Builder(ctx, CHANNEL).setSmallIcon(R.drawable.ic_stat_nav)
                .setContentTitle(L.appName)
                .setContentText(text)
                .setContentIntent(openApp(ctx))
                .addAction(closeAction(ctx))
                .setCategory(Notification.CATEGORY_NAVIGATION)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .build()
        }

        fun start(ctx: Context, text: String) {
            try {
                val i = Intent(ctx, NavService::class.java).putExtra(EXTRA_TEXT, text)
                ctx.startForegroundService(i)
            } catch (e: Exception) { /* background start not allowed: guidance still works while the app is open */ }
        }

        fun stop(ctx: Context) {
            try { ctx.stopService(Intent(ctx, NavService::class.java)) } catch (e: Exception) { }
        }

        /** The arrow picture for each kind of turn (the same arrows Android Auto's turn card uses). */
        internal fun arrowRes(maneuver: String, left: Boolean, roundaboutClockwise: Boolean): Int {
            val m = maneuver.uppercase()
            return when {
                m.startsWith("ROUNDABOUT") -> if (roundaboutClockwise) R.drawable.ic_man_roundabout_cw else R.drawable.ic_man_roundabout_ccw
                m == "TURN_LEFT" -> R.drawable.ic_man_turn_left
                m == "TURN_RIGHT" -> R.drawable.ic_man_turn_right
                m == "SHARP_LEFT" -> R.drawable.ic_man_sharp_left
                m == "SHARP_RIGHT" -> R.drawable.ic_man_sharp_right
                m == "BEAR_LEFT" || m.startsWith("MOTORWAY_EXIT_LEFT") -> R.drawable.ic_man_slight_left
                m == "BEAR_RIGHT" || m.startsWith("MOTORWAY_EXIT_RIGHT") -> R.drawable.ic_man_slight_right
                m == "KEEP_LEFT" -> R.drawable.ic_man_keep_left
                m == "KEEP_RIGHT" -> R.drawable.ic_man_keep_right
                m.contains("UTURN") || m.contains("U_TURN") -> if (left) R.drawable.ic_man_uturn_right else R.drawable.ic_man_uturn_left
                m.startsWith("ARRIVE") -> R.drawable.ic_man_destination
                else -> R.drawable.ic_man_straight
            }
        }

        /** What to do, in words: "Turn left", "Take exit 2", "Arrive"... */
        private fun what(t: TurnInfo): String {
            val m = t.maneuver.uppercase()
            return when {
                m.startsWith("ROUNDABOUT") && t.exit > 0 -> L.t("Take exit {0}", t.exit)
                m.startsWith("ROUNDABOUT") -> L.t("At the roundabout")
                m.startsWith("ARRIVE") -> L.t("Arrive")
                t.tag.isNotBlank() -> t.tag
                m == "STRAIGHT" || m == "FOLLOW" -> L.t("Continue")
                m == "DEPART" -> L.t("Head off")
                m.startsWith("MOTORWAY_EXIT_LEFT") -> L.t("Exit left")
                m.startsWith("MOTORWAY_EXIT_RIGHT") -> L.t("Exit right")
                else -> m.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
            }
        }

        private fun button(ctx: Context, label: String, action: String): Notification.Action = Notification.Action.Builder(null as android.graphics.drawable.Icon?, label,
            if (action == ACTION_FUEL) PendingIntent.getActivity(ctx, 2, Intent(ctx, MainActivity::class.java).setAction(action)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            else PendingIntent.getService(ctx, if (action == ACTION_END) 3 else 4, Intent(ctx, NavService::class.java).setAction(action),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)).build()

        /**
         * Shows the next turn in the notification. Cheap to call often: it only posts when what's shown changes
         * (the distance as displayed, the turn or the road), and at most about once a second, so it never floods
         * the system (Android drops apps that update notifications too fast).
         * [on] false (the setting is off) keeps the plain "Navigating to ..." notification.
         */
        fun update(ctx: Context, t: TurnInfo?, eta: EtaInfo?, imperial: Boolean, left: Boolean, roundaboutClockwise: Boolean, on: Boolean, bar: TripBar? = null) {
            val post = Runnable { try { updateNow(ctx, t, eta, imperial, left, roundaboutClockwise, on, bar) } catch (e: Throwable) { } }
            again = post
            if (!running) return
            // (posted on a thread of its own, and skipped while the last post is still going: the system's notification service can
            // stall for seconds on a hot phone, and called from the car screen's tick that froze the whole screen, Dotancom #489)
            if (!posting.compareAndSet(false, true)) return
            try { postExec.execute { try { post.run() } finally { posting.set(false) } } }
            catch (e: Throwable) { posting.set(false) }
        }

        private val postExec = java.util.concurrent.Executors.newSingleThreadExecutor { r -> Thread(r, "nav-notify").apply { isDaemon = true } }
        private val posting = java.util.concurrent.atomic.AtomicBoolean(false)

        private fun updateNow(ctx: Context, t: TurnInfo?, eta: EtaInfo?, imperial: Boolean, left: Boolean, roundaboutClockwise: Boolean, on: Boolean, bar: TripBar?) {
            try {
                val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                if (!on || t == null) {
                    if (lastSig != "plain") {
                        lastSig = "plain"
                        nm.notify(ID, notification(ctx, plainText))
                    }
                    return
                }
                val dist = Geo.fmtDist(t.dist, imperial)
                val doing = what(t)
                val road = t.street.ifBlank { t.sign }
                val res = arrowRes(t.maneuver, left, roundaboutClockwise)
                val rest = if (eta == null) "" else L.t("Arrive {0}", eta.arrive) + " · " + Geo.fmtDur(eta.secs) + " · " + Geo.fmtDist(eta.dist, imperial)
                // (the bar moves in steps of half a percent: finer than that can't be seen)
                val turn = "$doing|$road|$res|${bar?.muted}|${bar?.halts?.size}|${bar?.jams?.size}"
                val sig = "$dist|$rest|${bar?.let { it.at / 5 }}|${bar?.ring}|$turn"
                if (sig == lastSig) return
                val now = SystemClock.elapsedRealtime()
                if (turn == lastTurn && lastSig.isNotEmpty() && lastSig != "plain" && now - lastPost < 1000) return
                lastSig = sig; lastTurn = turn
                lastPost = now
                channel(ctx)
                val b = Notification.Builder(ctx, CHANNEL)
                    .setSmallIcon(LiveNav.small(ctx, res))
                    .setContentTitle(dist + " · " + road.ifBlank { doing })
                    .setContentText(rest.ifBlank { plainText })
                    .setContentIntent(openApp(ctx))
                    .setCategory(Notification.CATEGORY_NAVIGATION)
                    .setColor(LiveNav.accent(ctx))
                    .setShowWhen(false)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setLargeIcon(LiveNav.arrow(ctx, res, bar?.ring ?: 0))
                if (bar == null) b.addAction(closeAction(ctx))
                else {
                    b.addAction(button(ctx, L.t("End"), ACTION_END))
                    b.addAction(button(ctx, if (bar.muted) L.t("Sound") else L.t("Mute"), ACTION_MUTE))
                    if (bar.fuel) b.addAction(button(ctx, L.t("Fuel"), ACTION_FUEL))
                    if (Build.VERSION.SDK_INT >= 36) try { LiveNav.live(ctx, b, bar, dist); LiveNav.lastError = "" }
                        // (a phone that won't take the live look still gets the turn, with the plain bar)
                        catch (e: Throwable) { LiveNav.lastError = e.javaClass.simpleName + ": " + e.message.orEmpty().take(60); b.setStyle(null); b.setProgress(TripBar.SCALE, bar.at, false) }
                    else b.setProgress(TripBar.SCALE, bar.at, false)
                }
                nm.notify(ID, b.build())
            } catch (e: Throwable) { LiveNav.lastError = e.javaClass.simpleName + ": " + e.message.orEmpty().take(60) }
        }
    }
}
