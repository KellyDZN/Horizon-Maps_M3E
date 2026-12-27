package com.headunit.launcher

import java.io.ByteArrayOutputStream
import kotlin.math.sqrt

/**
 * Letters in the form the map draws its names from: a small picture of each letter that holds, for every point, how far it is from the
 * letter's edge (a "distance field"), 24 pixels to the letter size with 3 to spare all round, packed as Mapbox's own fonts are.
 */
internal object GlyphSdf {
    const val SIZE = 24
    const val BUFFER = 3
    private const val RADIUS = 8f
    private const val CUTOFF = 0.25f
    private const val FAR = 1e10f

    /** [left], [top]: from the pen and from the line's top, as the map counts them; [w] x [h] without the spare edge that [bitmap] has. */
    class Glyph(val id: Int, val w: Int, val h: Int, val left: Int, val top: Int, val advance: Int, val bitmap: ByteArray?)

    /** The distance field of a letter drawn [k] times too large: [ink] is [w]*[k] by [h]*[k] points, true inside the letter. */
    fun field(ink: BooleanArray, w: Int, h: Int, k: Int): ByteArray {
        val bw = w * k; val bh = h * k
        val out = FloatArray(bw * bh) { if (ink[it]) 0f else FAR }
        val inn = FloatArray(bw * bh) { if (ink[it]) FAR else 0f }
        squared(out, bw, bh); squared(inn, bw, bh)
        val res = ByteArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            // (the middle of the large points that make up this one)
            var sum = 0f; var n = 0
            for (dy in (k - 1) / 2..k / 2) for (dx in (k - 1) / 2..k / 2) {
                val i = (y * k + dy) * bw + x * k + dx
                sum += if (ink[i]) 0.5f - sqrt(inn[i]) else sqrt(out[i]) - 0.5f
                n++
            }
            val d = sum / n / k
            res[y * w + x] = (255f - 255f * (d / RADIUS + CUTOFF)).coerceIn(0f, 255f).toInt().toByte()
        }
        return res
    }

    /** Felzenszwalb and Huttenlocher's distance transform, first down the columns, then along the rows. */
    private fun squared(g: FloatArray, w: Int, h: Int) {
        val n = maxOf(w, h)
        val f = FloatArray(n); val v = IntArray(n); val z = FloatArray(n + 1)
        for (x in 0 until w) line(g, x, w, h, f, v, z)
        for (y in 0 until h) line(g, y * w, 1, w, f, v, z)
    }

    private fun line(g: FloatArray, at: Int, step: Int, n: Int, f: FloatArray, v: IntArray, z: FloatArray) {
        for (q in 0 until n) f[q] = g[at + q * step]
        var k = 0
        v[0] = 0; z[0] = -FAR * 4; z[1] = FAR * 4
        for (q in 1 until n) {
            var s: Float
            while (true) {
                val r = v[k]
                s = (f[q] - f[r] + q.toFloat() * q - r.toFloat() * r) / (2f * (q - r))
                if (s <= z[k] && k > 0) k-- else break
            }
            if (s <= z[k]) { v[k] = q } else { k++; v[k] = q; z[k] = s }
            z[k + 1] = FAR * 4
        }
        k = 0
        for (q in 0 until n) {
            while (z[k + 1] < q) k++
            val r = v[k]
            g[at + q * step] = f[r] + (q - r).toFloat() * (q - r)
        }
    }

    // ---- the file: one font stack with its letters ----
    fun pack(stack: String, range: String, glyphs: List<Glyph>): ByteArray {
        val s = Out()
        s.text(1, stack); s.text(2, range)
        for (g in glyphs) {
            val o = Out()
            o.num(1, g.id)
            g.bitmap?.let { o.bytes(2, it) }
            o.num(3, g.w); o.num(4, g.h); o.signed(5, g.left); o.signed(6, g.top); o.num(7, g.advance)
            s.bytes(3, o.done())
        }
        return Out().apply { bytes(1, s.done()) }.done()
    }

    private class Out {
        private val b = ByteArrayOutputStream()
        private fun raw(n: Int) { var v = n; while (v and 0x7F.inv() != 0) { b.write((v and 0x7F) or 0x80); v = v ushr 7 }; b.write(v) }
        fun num(field: Int, v: Int) { raw(field shl 3); raw(v) }
        fun signed(field: Int, v: Int) = num(field, (v shl 1) xor (v shr 31))
        fun bytes(field: Int, v: ByteArray) { raw((field shl 3) or 2); raw(v.size); b.write(v, 0, v.size) }
        fun text(field: Int, v: String) = bytes(field, v.toByteArray(Charsets.UTF_8))
        fun done(): ByteArray = b.toByteArray()
    }
}
