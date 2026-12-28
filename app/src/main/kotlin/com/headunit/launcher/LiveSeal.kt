package com.headunit.launcher

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec
import kotlin.math.cos
import kotlin.math.hypot

/**
 * What live sharing puts on the net, only as arithmetic (no Android, no network): everything is locked with a key that is in the
 * link alone, after its "#", which a browser never sends to anyone. docs/live/index.html unlocks it again.
 */
object LiveSeal {
    private val b64 = Base64.getUrlEncoder().withoutPadding()
    private val random = SecureRandom()

    fun newKey(): String = b64.encodeToString(ByteArray(16).also { random.nextBytes(it) })

    /** 12 bytes that differ each time, then the text locked with AES-GCM. */
    fun seal(text: String, key: String): String {
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(Base64.getUrlDecoder().decode(key), "AES"), GCMParameterSpec(128, iv))
        return b64.encodeToString(iv + c.doFinal(text.toByteArray(Charsets.UTF_8)))
    }

    fun open(sealed: String, key: String): String {
        val raw = Base64.getUrlDecoder().decode(sealed); val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, SecretKeySpec(Base64.getUrlDecoder().decode(key), "AES"), GCMParameterSpec(128, raw, 0, 12))
        return String(c.doFinal(raw, 12, raw.size - 12), Charsets.UTF_8)
    }

    /** A line as Google's polyline text, to five decimals. */
    fun line(pts: List<LL>): String = buildString {
        var la = 0L; var lo = 0L
        fun put(v: Long) { var x = if (v < 0) (v shl 1).inv() else v shl 1; while (x >= 0x20) { append(((0x20 or (x and 0x1f).toInt()) + 63).toChar()); x = x shr 5 }; append((x.toInt() + 63).toChar()) }
        for (p in pts) { val a = Math.round(p.lat * 1e5); val o = Math.round(p.lon * 1e5); put(a - la); put(o - lo); la = a; lo = o }
    }

    /** Fewer points for the same line: none of those left out is further than [metres] from it; and at most about [most] of them. */
    fun thin(pts: List<LL>, metres: Double, most: Int): List<LL> {
        var tol = metres; var out = thin(pts, tol)
        while (out.size > most) { tol *= 1.7; out = thin(out, tol) }
        return out
    }

    private fun thin(pts: List<LL>, tol: Double): List<LL> {
        if (pts.size < 3) return pts
        val k = cos(Math.toRadians(pts[0].lat)) * 111_320.0
        val keep = BooleanArray(pts.size); keep[0] = true; keep[pts.size - 1] = true
        val todo = ArrayDeque<IntArray>(); todo.addLast(intArrayOf(0, pts.size - 1))
        while (todo.isNotEmpty()) {
            val (a, b) = todo.removeLast(); if (b - a < 2) continue
            val dx = (pts[b].lon - pts[a].lon) * k; val dy = (pts[b].lat - pts[a].lat) * 110_574.0; val l2 = dx * dx + dy * dy
            var far = 0.0; var at = -1
            for (i in a + 1 until b) {
                val x = (pts[i].lon - pts[a].lon) * k; val y = (pts[i].lat - pts[a].lat) * 110_574.0
                val t = if (l2 <= 0.0) 0.0 else ((x * dx + y * dy) / l2).coerceIn(0.0, 1.0)
                val d = hypot(x - t * dx, y - t * dy); if (d > far) { far = d; at = i }
            }
            if (far > tol) { keep[at] = true; todo.addLast(intArrayOf(a, at)); todo.addLast(intArrayOf(at, b)) }
        }
        return pts.filterIndexed { i, _ -> keep[i] }
    }

    /** Which of the five bands of speed (km/h) this is: town, up to 80, up to 120, up to 150, above. */
    fun band(ms: Double): Int { val v = ms * 3.6; return if (v < 50) 0 else if (v < 80) 1 else if (v < 120) 2 else if (v < 150) 3 else 4 }
}
