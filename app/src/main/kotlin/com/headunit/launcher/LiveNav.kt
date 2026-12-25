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
class TripBar(val len: Double, val done: Double, val turns: List<Double>, val muted: Boolean, val fuel: Boolean) {
    /** Driven, in thousandths. */
    val at: Int get() = if (len > 0.0) (done / len * SCALE).toInt().coerceIn(0, SCALE) else 0
    /** The next turns ahead on the same scale, each at a place of its own (Android draws four at most). */
    val points: List<Int> get() = if (len <= 0.0) emptyList() else
        turns.map { (it / len * SCALE).toInt() }.filter { it in (at + 12)..(SCALE - 12) }.distinctBy { it / 25 }.take(4)

    companion object { const val SCALE = 1000 }
}

/** The pictures and the look of the live navigation notification, in the phone's own (Material You) colours. */
internal object LiveNav {
    private class Look(val accent: Int, val onAccent: Int, val tile: Int, val onTile: Int, val point: Int, val end: Int)

    private fun look(ctx: Context): Look {
        val night = ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        fun of(id: Int, other: Long) = if (Build.VERSION.SDK_INT >= 31) try { ctx.getColor(id) } catch (e: Exception) { other.toInt() } else other.toInt()
        return if (night) Look(of(android.R.color.system_accent1_200, 0xFFB79DFF), of(android.R.color.system_accent1_800, 0xFF25074D),
            of(android.R.color.system_accent1_700, 0xFF3B1C63), 0xFFFFFFFF.toInt(), of(android.R.color.system_accent1_50, 0xFFF1E4FF), 0xFF34C759.toInt())
        else Look(of(android.R.color.system_accent1_600, 0xFF6A4FB3), 0xFFFFFFFF.toInt(),
            of(android.R.color.system_accent1_100, 0xFFE9DDFF), of(android.R.color.system_accent1_900, 0xFF22005D), of(android.R.color.system_accent1_900, 0xFF22005D), 0xFF1B873A.toInt())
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
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        for (k in 0 until 16) { val t = Math.PI * 2 * k / 16; c.drawBitmap(thin, (grow * Math.cos(t)).toFloat(), (grow * Math.sin(t)).toFloat(), paint) }
        c.drawBitmap(thin, 0f, 0f, paint)
        return out
    }

    /** The big picture: the bold arrow on a rounded square. */
    fun arrow(ctx: Context, res: Int): Bitmap {
        val l = look(ctx)
        return once("a$res/${l.tile}") {
            val size = 192
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val c = Canvas(bmp)
            c.drawRoundRect(RectF(0f, 0f, size.toFloat(), size.toFloat()), 60f, 60f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = l.tile })
            c.drawBitmap(bold(ctx, res, 152, l.onTile), 20f, 20f, null)
            bmp
        }
    }

    /** The same arrow for the status bar and its chip (Android colours it itself). */
    fun small(ctx: Context, res: Int): Icon = Icon.createWithBitmap(once("s$res") { bold(ctx, res, 96, 0xFFFFFFFF.toInt()) })

    /** You, on the bar: an arrowhead pointing along it. */
    private fun you(l: Look): Bitmap = once("y${l.accent}") {
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawCircle(48f, 48f, 47f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = l.accent })
        val head = Path().apply { moveTo(74f, 48f); lineTo(30f, 28f); lineTo(39f, 48f); lineTo(30f, 68f); close() }
        c.drawPath(head, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = l.onAccent; style = Paint.Style.FILL_AND_STROKE; strokeWidth = 6f; strokeJoin = Paint.Join.ROUND })
        bmp
    }

    private fun flag(l: Look): Bitmap = once("f${l.end}") {
        val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = l.end; strokeWidth = 11f; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        c.drawLine(24f, 14f, 24f, 84f, p)
        p.style = Paint.Style.FILL_AND_STROKE; p.strokeWidth = 8f
        c.drawPath(Path().apply { moveTo(28f, 18f); lineTo(80f, 18f); lineTo(68f, 36f); lineTo(80f, 54f); lineTo(28f, 54f); close() }, p)
        bmp
    }

    /** Android 16: the bar with you on it, a dot for each turn ahead and the flag at the end; the distance goes in the status bar's chip. */
    @RequiresApi(36)
    fun live(ctx: Context, b: Notification.Builder, bar: TripBar, chip: String) {
        val l = look(ctx)
        val style = Notification.ProgressStyle()
            .setStyledByProgress(true)
            .setProgress(bar.at)
            .setProgressSegments(listOf(Notification.ProgressStyle.Segment(TripBar.SCALE).setColor(l.accent)))
            .setProgressPoints(bar.points.map { Notification.ProgressStyle.Point(it).setColor(l.point) })
            .setProgressTrackerIcon(Icon.createWithBitmap(you(l)))
            .setProgressEndIcon(Icon.createWithBitmap(flag(l)))
        b.setStyle(style)
        b.setShortCriticalText(chip)
        // (the request to be a Live Update; its builder call came a little after Android 16 itself)
        b.addExtras(android.os.Bundle().apply { putBoolean("android.requestPromotedOngoing", true) })
    }
}
