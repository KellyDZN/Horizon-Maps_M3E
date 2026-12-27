package com.headunit.launcher

import android.app.Notification
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.Icon
import android.os.Build
import androidx.annotation.RequiresApi

/** How far along the route you are, for the bar in the notification: metres driven of [len], and where the next turns are. */
class TripBar(val len: Double, val done: Double, val turns: List<Double>, val muted: Boolean, val fuel: Boolean,
              /** Stops still ahead (m), where traffic is slow or stands, and how far the next turn is (m), for the ring round its arrow. */
              val stops: List<Double> = emptyList(), val jams: List<Jam> = emptyList(), val next: Double = 1e9) {
    /** Slow (1) or standing (2) traffic, in thousandths of the route. */
    class Jam(val from: Int, val to: Int, val level: Int)
    /** Driven, in thousandths. */
    val at: Int get() = if (len > 0.0) (done / len * SCALE).toInt().coerceIn(0, SCALE) else 0
    /** The next turns ahead on the same scale, each at a place of its own (Android draws four at most). */
    val points: List<Int> get() = if (len <= 0.0) emptyList() else
        turns.map { (it / len * SCALE).toInt() }.filter { it in (at + 12)..(SCALE - 12) }.distinctBy { it / 25 }.take(4)

    /** The stops on the scale. */
    val halts: List<Int> get() = if (len <= 0.0) emptyList() else stops.map { (it / len * SCALE).toInt() }.filter { it in (at + 5)..(SCALE - 25) }.distinct().take(4)
    /** How full the ring is, in twentieths: from empty 450 m before the turn. */
    val ring: Int get() = ((450.0 - next) / 450.0 * 20).toInt().coerceIn(0, 20)
    /** The bar as pieces one after another, each with its length and traffic level; together [SCALE]. */
    val pieces: List<Pair<Int, Int>> get() {
        val out = ArrayList<Pair<Int, Int>>(); var x = 0
        for (j in jams) { if (j.from > x) out += (j.from - x) to 0; out += (j.to - j.from) to j.level; x = j.to }
        if (x < SCALE) out += (SCALE - x) to 0
        return out
    }

    companion object {
        const val SCALE = 1000

        /** The four longest queues out of the traffic level of each bit of road ([sev], between the points at [cum]); short gaps in one don't split it. */
        fun jams(cum: DoubleArray, sev: IntArray, len: Double): List<Jam> {
            if (len <= 0.0 || sev.isEmpty()) return emptyList()
            fun s(m: Double) = (m / len * SCALE).toInt().coerceIn(0, SCALE)
            val runs = ArrayList<Jam>(); var i = 0
            val n = minOf(sev.size, cum.size - 1)
            while (i < n) {
                if (sev[i] <= 0) { i++; continue }
                var j = i; while (j + 1 < n && sev[j + 1] == sev[i]) j++
                val a = s(cum[i]); val b = s(cum[j + 1]); val l = minOf(sev[i], 2)
                val last = runs.lastOrNull()
                if (last != null && last.level == l && a - last.to < 12) runs[runs.size - 1] = Jam(last.from, maxOf(b, last.to), l)
                else if (b > a) runs += Jam(a, b, l)
                i = j + 1
            }
            // (each at least wide enough to be seen, and never over the next)
            val best = runs.sortedByDescending { (it.to - it.from) * it.level }.take(4).sortedBy { it.from }
            val out = ArrayList<Jam>()
            for (q in best) { val a = maxOf(q.from, out.lastOrNull()?.to ?: 0); val b = maxOf(q.to, a + 14); if (b <= SCALE - 5) out += Jam(a, b, q.level) }
            return out
        }
    }
}

/** The pictures and the look of the live navigation notification, in the phone's own (Material You) colours. */
internal object LiveNav {
    private class Look(val accent: Int, val onAccent: Int, val tile: Int, val onTile: Int, val point: Int, val end: Int, val night: Boolean)

    private fun look(ctx: Context): Look {
        val night = ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        fun of(id: Int, other: Long) = if (Build.VERSION.SDK_INT >= 31) try { ctx.getColor(id) } catch (e: Exception) { other.toInt() } else other.toInt()
        return if (night) Look(of(android.R.color.system_accent1_200, 0xFFB79DFF), of(android.R.color.system_accent1_800, 0xFF25074D),
            of(android.R.color.system_accent1_700, 0xFF3B1C63), 0xFFFFFFFF.toInt(), of(android.R.color.system_accent1_50, 0xFFF1E4FF), 0xFF34C759.toInt(), true)
        else Look(of(android.R.color.system_accent1_600, 0xFF6A4FB3), 0xFFFFFFFF.toInt(),
            of(android.R.color.system_accent1_100, 0xFFE9DDFF), of(android.R.color.system_accent1_900, 0xFF22005D), of(android.R.color.system_accent1_900, 0xFF22005D), 0xFF1B873A.toInt(), false)
    }

    fun accent(ctx: Context) = look(ctx).accent

    /** What went wrong the last time the live look was put on (for the line in the settings), or "". */
    @Volatile var lastError = ""

    /** Where the Live Update stands: allowed by you, fit to be one, and taken as one by Android. Null before Android 16. */
    @RequiresApi(36)
    fun state(ctx: Context): String {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        fun mark(b: Boolean) = if (b) "✓" else "✗"
        val n = try { nm.activeNotifications.firstOrNull { it.id == NavService.ID }?.notification } catch (e: Throwable) { null }
        val allowed = try { mark(nm.canPostPromotedNotifications()) } catch (e: Throwable) { "?" }
        val fit = if (n == null) "–" else try { mark(n.hasPromotableCharacteristics()) } catch (e: Throwable) { "?" }
        val live = if (n == null) "–" else mark(n.flags and Notification.FLAG_PROMOTED_ONGOING != 0)
        return "Android ${Build.VERSION.RELEASE} · allowed $allowed · ready $fit · live $live" + if (lastError.isEmpty()) "" else " · $lastError"
    }

    /** Android's own switch for this app's Live Updates (its name changed between versions), or else the app's notification settings. */
    fun openSettings(ctx: Context) {
        for (a in listOf("android.settings.APP_NOTIFICATION_PROMOTION_SETTINGS", "android.settings.MANAGE_APP_PROMOTED_NOTIFICATIONS", android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)) try {
            ctx.startActivity(android.content.Intent(a).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (e: Exception) { }
    }

    // (made once each: the same few turns come round again and again)
    private val made = HashMap<String, Bitmap>()
    private fun once(key: String, make: () -> Bitmap): Bitmap = made[key] ?: make().also { if (made.size > 40) made.clear(); made[key] = it }

    /** The turn arrow's shape alone, drawn bolder than in the file and without its faint "straight on" line. */
    private fun bold(ctx: Context, res: Int, size: Int, color: Int): Bitmap {
        val thin = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val grow = size * 0.042f
        ctx.getDrawable(res)?.let { d -> val m = (grow + 1f).toInt(); d.setBounds(m, m, size - m, size - m); d.draw(Canvas(thin)) }
        val px = IntArray(size * size)
        thin.getPixels(px, 0, size, 0, 0, size, size)
        for (i in px.indices) {
            val a = (((px[i] ushr 24) - 110) * 255 / 110).coerceIn(0, 255)
            px[i] = (a shl 24) or (color and 0xFFFFFF)
        }
        thin.setPixels(px, 0, size, 0, 0, size, size)
        // (the pictures have their arrows off to one side: moved to the middle and made as large as fits)
        var x0 = size; var x1 = -1; var y0 = size; var y1 = -1
        for (y in 0 until size) for (x in 0 until size) if ((px[y * size + x] ushr 24) > 60) { if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y }
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (x1 >= x0) {
            val k = (size - 2 * grow - 2f) / maxOf(x1 - x0 + 1, y1 - y0 + 1)
            c.translate(size / 2f, size / 2f); c.scale(k, k); c.translate(-(x0 + x1 + 1) / 2f, -(y0 + y1 + 1) / 2f)
        }
        for (k in 0 until 16) { val t = Math.PI * 2 * k / 16; c.drawBitmap(thin, (grow * Math.cos(t)).toFloat(), (grow * Math.sin(t)).toFloat(), paint) }
        c.drawBitmap(thin, 0f, 0f, paint)
        return out
    }

    /** The big picture, made like the turn card: the arrow in a ring that fills up to the turn ([ring], in twentieths). */
    fun arrow(ctx: Context, res: Int, ring: Int = 0): Bitmap {
        val l = look(ctx)
        return once("a$res/$ring/${l.accent}") {
            val size = 192; val w = 16f
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp); val p = Paint(Paint.ANTI_ALIAS_FLAG)
            p.color = if (l.night) 0xFF0C0B0F.toInt() else 0xFFFFFFFF.toInt(); c.drawCircle(96f, 96f, 95f, p)
            p.style = Paint.Style.STROKE; p.strokeWidth = w; p.color = if (l.night) 0xFF2A2830.toInt() else 0xFFDCD8E4.toInt(); c.drawCircle(96f, 96f, 95f - w / 2, p)
            if (ring > 0) { p.color = l.accent; p.strokeCap = Paint.Cap.ROUND; c.drawArc(RectF(w / 2 + 1, w / 2 + 1, 191f - w / 2, 191f - w / 2), -90f, ring * 18f, false, p) }
            c.drawBitmap(bold(ctx, res, 104, l.accent), 44f, 44f, null)
            bmp
        }
    }

    /** The same arrow for the status bar and its chip (Android colours it itself). */
    fun small(ctx: Context, res: Int): Icon = Icon.createWithBitmap(once("s$res") { bold(ctx, res, 96, 0xFFFFFFFF.toInt()) })

    /** You, on the bar: your arrow from the map, pointing along it, cut out of the bar. */
    private fun you(l: Look): Bitmap = once("y${l.night}") {
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val head = Path().apply { moveTo(84f, 48f); lineTo(20f, 18f); quadTo(36f, 48f, 20f, 78f); close() }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeJoin = Paint.Join.ROUND; style = Paint.Style.FILL_AND_STROKE }
        p.color = if (l.night) 0xFF16131C.toInt() else 0xFFFFFFFF.toInt(); p.strokeWidth = 22f; c.drawPath(head, p)
        p.color = if (l.night) 0xFFFFFFFF.toInt() else 0xFF22005D.toInt(); p.strokeWidth = 8f; c.drawPath(head, p)
        bmp
    }

    private fun flag(l: Look): Bitmap = once("f${l.end}") {
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = l.end }
        c.drawCircle(48f, 48f, 47f, p)
        p.color = if (l.night) 0xFF06210F.toInt() else 0xFFFFFFFF.toInt(); p.strokeWidth = 8f; p.strokeCap = Paint.Cap.ROUND; p.strokeJoin = Paint.Join.ROUND
        c.drawLine(34f, 28f, 34f, 71f, p)
        p.style = Paint.Style.FILL_AND_STROKE; p.strokeWidth = 5f
        c.drawPath(Path().apply { moveTo(36f, 29f); lineTo(69f, 29f); lineTo(62f, 40f); lineTo(69f, 51f); lineTo(36f, 51f); close() }, p)
        bmp
    }

    /** Android 16: the bar with you on it, traffic in its colours, a point for each stop ahead and the flag at the end; the distance goes in the status bar's chip. */
    @RequiresApi(36)
    fun live(ctx: Context, b: Notification.Builder, bar: TripBar, chip: String) {
        val l = look(ctx)
        val style = Notification.ProgressStyle()
            .setStyledByProgress(true)
            .setProgress(bar.at)
            .setProgressSegments(bar.pieces.map { (n, level) -> Notification.ProgressStyle.Segment(n).setColor(if (level >= 2) 0xFFFF5D5D.toInt() else if (level == 1) 0xFFFFB547.toInt() else l.accent) })
            .setProgressPoints(bar.halts.map { Notification.ProgressStyle.Point(it).setColor(l.point) })
            .setProgressTrackerIcon(Icon.createWithBitmap(you(l)))
            .setProgressEndIcon(Icon.createWithBitmap(flag(l)))
        b.setStyle(style)
        b.setShortCriticalText(chip)
        // (the request to be a Live Update; its builder call came a little after Android 16 itself)
        b.addExtras(android.os.Bundle().apply { putBoolean("android.requestPromotedOngoing", true) })
    }
}
