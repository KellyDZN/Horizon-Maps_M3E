package com.headunit.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.net.Uri
import com.mapbox.bindgen.ExpectedFactory
import com.mapbox.common.HttpRequest
import com.mapbox.common.HttpRequestOrResponse
import com.mapbox.common.HttpResponse
import com.mapbox.common.HttpResponseData
import com.mapbox.common.HttpServiceFactory
import com.mapbox.common.HttpServiceInterceptorInterface
import com.mapbox.common.HttpServiceInterceptorRequestContinuation
import com.mapbox.common.HttpServiceInterceptorResponseContinuation
import java.io.File
import java.util.concurrent.Executors
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

/**
 * The map's lettering from fonts on this phone. Mapbox only knows its own fonts and those uploaded to one's Mapbox account, and asks
 * for a font's letters over the network, 256 at a time. For a font of this app or one you added, that request is answered here
 * instead, with letters drawn from the font's file (see [GlyphSdf]); nothing about it leaves the phone.
 */
object MapFonts {
    const val BUNDLED = "Google Sans Flex Rounded"
    /** How the map knows a font that comes from here (the number goes up when the letters are drawn differently, as the map keeps them). */
    private const val MARK = "M3E1"
    private const val LARGER = 4
    /** From the top of a line down to the letters' foot, as Mapbox's own fonts have it (at 24 to the letter size). */
    private const val FOOT = 26

    /** A font you added: "file:" and its file's name is what the setting keeps. */
    class Own(val file: File) {
        val id: String get() = "file:" + file.name
        val name: String get() = file.nameWithoutExtension.substringAfter('-').ifBlank { "Font" }
    }

    fun dir(ctx: Context) = File(ctx.filesDir, "mapfonts")
    fun own(ctx: Context): List<Own> = (dir(ctx).listFiles { f -> f.isFile && f.length() > 0 && (f.name.endsWith(".ttf") || f.name.endsWith(".otf")) } ?: emptyArray()).sortedBy { it.name.substringAfter('-').lowercase() }.map { Own(it) }

    /** Takes a font file in; null when it isn't one the phone can read. (Off the main thread.) */
    fun add(ctx: Context, uri: Uri): Own? = try {
        val shown = try { ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null } } catch (e: Exception) { null } ?: "Font.ttf"
        val bytes = ctx.contentResolver.openInputStream(uri)?.use { s ->
            val out = java.io.ByteArrayOutputStream(); val buf = ByteArray(64 * 1024)
            while (true) { val n = s.read(buf); if (n < 0) break; out.write(buf, 0, n); if (out.size() > 30_000_000) return null }
            out.toByteArray()
        } ?: return null
        val otf = bytes.size > 4 && String(bytes, 0, 4, Charsets.ISO_8859_1) == "OTTO"
        val ttf = bytes.size > 4 && ((bytes[0].toInt() == 0 && bytes[1].toInt() == 1 && bytes[2].toInt() == 0 && bytes[3].toInt() == 0) || String(bytes, 0, 4, Charsets.ISO_8859_1) == "true")
        if (!otf && !ttf) null else {
            val sum = java.util.zip.CRC32().apply { update(bytes) }.value
            val name = shown.substringBeforeLast('.').replace(Regex("[^A-Za-z0-9 _-]"), "").replace('-', ' ').trim().take(40).ifBlank { "Font" }
            val d = dir(ctx).apply { mkdirs() }
            val tmp = File(ctx.cacheDir, "font.tmp").apply { writeBytes(bytes) }
            // (a file that only looks like a font: the phone gives back its own font, or fails)
            val face = try { Typeface.createFromFile(tmp) } catch (e: Throwable) { null }
            if (face == null || face == Typeface.DEFAULT) { tmp.delete(); null } else {
                val f = File(d, String.format(java.util.Locale.US, "%08x-%s.%s", sum, name, if (otf) "otf" else "ttf"))
                tmp.copyTo(f, true); tmp.delete()
                Own(f)
            }
        }
    } catch (e: Throwable) { null }

    fun face(ctx: Context, pref: String): Typeface? = try {
        if (pref.startsWith("file:")) File(dir(ctx), File(pref.removePrefix("file:")).name).takeIf { it.isFile }?.let { Typeface.createFromFile(it) }
        else if (pref == BUNDLED) androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.gsflex_rounded_medium) else null
    } catch (e: Throwable) { null }

    /** What the map is told to ask for ("" for Mapbox's own lettering). */
    fun family(ctx: Context, pref: String): String = when {
        pref == BUNDLED -> "$MARK Rounded"
        pref.startsWith("file:") -> File(dir(ctx), File(pref.removePrefix("file:")).name).takeIf { it.isFile }?.let { "$MARK " + it.name.substringBefore('-') } ?: "$MARK Rounded"
        pref in MAP_FONTS -> pref
        else -> ""
    }

    // ---- answering the map ----
    @Volatile private var app: Context? = null
    private val worker by lazy { Executors.newSingleThreadExecutor { r -> Thread(r, "map letters").apply { priority = Thread.NORM_PRIORITY - 1; isDaemon = true } } }

    /** Before the first map is made (does nothing after that). */
    fun start(ctx: Context) {
        if (app != null) return
        app = ctx.applicationContext
        try { HttpServiceFactory.setHttpServiceInterceptor(Answers) } catch (e: Throwable) { android.util.Log.w("MapFonts", "not started", e) }
    }

    private object Answers : HttpServiceInterceptorInterface {
        override fun onRequest(request: HttpRequest, continuation: HttpServiceInterceptorRequestContinuation) {
            val url = request.url
            if (!url.contains("/fonts/v1/") || !url.contains(MARK)) { continuation.run(HttpRequestOrResponse(request)); return }
            worker.execute {
                val body = try { letters(url) } catch (e: Throwable) { android.util.Log.w("MapFonts", "letters", e); null }
                if (body == null) continuation.run(HttpRequestOrResponse(request))
                else {
                    val head = hashMapOf("content-type" to "application/x-protobuf", "cache-control" to "max-age=31536000", "content-length" to body.size.toString())
                    continuation.run(HttpRequestOrResponse(HttpResponse(0L, request, ExpectedFactory.createValue(HttpResponseData(head, 200, body)))))
                }
            }
        }
        override fun onResponse(response: HttpResponse, continuation: HttpServiceInterceptorResponseContinuation) = continuation.run(response)
    }

    /** .../fonts/v1/mapbox/<font, font>/<0-255>.pbf?... */
    private fun letters(url: String): ByteArray? {
        val ctx = app ?: return null
        val path = url.substringAfter("/fonts/v1/").substringBefore('?').split('/')
        if (path.size < 3) return null
        val stack = Uri.decode(path[1]); val range = path[2].removeSuffix(".pbf")
        val first = range.substringBefore('-').toIntOrNull() ?: return null
        if (first < 0 || first > 65280) return null
        val font = stack.split(',').map { it.trim() }.firstOrNull { it.startsWith(MARK) } ?: return null
        val which = font.removePrefix(MARK).trim().substringBefore(' ')
        val bold = font.endsWith("Bold", true); val italic = font.endsWith("Italic", true)
        val kept = File(ctx.cacheDir, "mapletters/$MARK-$which-${if (bold) "b" else if (italic) "i" else "m"}-$first.pbf")
        if (kept.isFile && kept.length() > 0) return kept.readBytes()
        val made = GlyphSdf.pack(stack, range, draw(ctx, which, bold, italic, first))
        try { kept.parentFile?.mkdirs(); val t = File(kept.path + ".tmp"); t.writeBytes(made); t.renameTo(kept) } catch (e: Exception) { }
        return made
    }

    private fun draw(ctx: Context, which: String, bold: Boolean, italic: Boolean, first: Int): List<GlyphSdf.Glyph> {
        val file = if (which == "Rounded") null else dir(ctx).listFiles { f -> f.name.startsWith("$which-") }?.firstOrNull()
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply { textSize = (GlyphSdf.SIZE * LARGER).toFloat(); color = -1; hinting = Paint.HINTING_OFF }
        p.typeface = try {
            if (file == null) androidx.core.content.res.ResourcesCompat.getFont(ctx, if (bold) R.font.gsflex_rounded_bold else R.font.gsflex_rounded_medium)
            // (a font with all its weights in one file is asked for the right one; any other ignores that)
            else (try { Typeface.Builder(file).setFontVariationSettings("'wght' ${if (bold) 700 else 500}").build() } catch (e: Throwable) { null } ?: Typeface.createFromFile(file)).also { if (bold) p.isFakeBoldText = !it.isBold }
        } catch (e: Throwable) { null } ?: Typeface.DEFAULT
        if (italic) p.textSkewX = -0.2f
        val k = LARGER; val edge = GlyphSdf.BUFFER; val b = Rect()
        val out = ArrayList<GlyphSdf.Glyph>()
        for (id in first until first + 256) {
            if (id < 32 || id in 127..159 || id in 0xD800..0xDFFF) continue
            val s = id.toChar().toString()
            if (!p.hasGlyph(s)) continue
            val adv = (p.measureText(s) / k).roundToInt()
            p.getTextBounds(s, 0, 1, b)
            if (b.isEmpty) { out += GlyphSdf.Glyph(id, 0, 0, 0, -FOOT, adv, null); continue }
            val left = floor(b.left / k.toFloat()).toInt(); val top = ceil(-b.top / k.toFloat()).toInt()
            val w = ceil(b.right / k.toFloat()).toInt() - left; val h = top + ceil(b.bottom / k.toFloat()).toInt()
            if (w <= 0 || h <= 0 || w > 120 || h > 120) { out += GlyphSdf.Glyph(id, 0, 0, 0, -FOOT, adv, null); continue }
            val fw = w + 2 * edge; val fh = h + 2 * edge
            val bmp = Bitmap.createBitmap(fw * k, fh * k, Bitmap.Config.ARGB_8888)
            Canvas(bmp).drawText(s, ((edge - left) * k).toFloat(), ((edge + top) * k).toFloat(), p)
            val px = IntArray(fw * k * fh * k); bmp.getPixels(px, 0, fw * k, 0, 0, fw * k, fh * k); bmp.recycle()
            out += GlyphSdf.Glyph(id, w, h, left, top - FOOT, adv, GlyphSdf.field(BooleanArray(px.size) { (px[it] ushr 24) >= 128 }, fw, fh, k))
        }
        return out
    }
}
