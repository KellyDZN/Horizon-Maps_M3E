package com.headunit.launcher

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path

/** Your arrow in this app's own shapes, white with a line round it in the colour of the map's ground, so it looks cut out of the route. */
object ArrowArt {
    /** [shape]: "a" classic, "b" round, "c" in two halves. [edge]: how wide the line is, in 168ths of the picture. */
    fun picture(shape: String, edge: Float, land: String, n: Int = 360): Bitmap {
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // (the arrow is 115 units high: the widest line round it fits as well)
        c.translate(n / 2f, n / 2f); c.scale(n / 168f, n / 168f); c.translate(0f, 5f)
        val p = Path()
        if (shape == "b") {
            p.moveTo(0f, -58f); p.quadTo(15f, -58f, 23f, -42f); p.lineTo(49f, 20f); p.quadTo(59f, 46f, 32f, 43f); p.quadTo(0f, 36f, -32f, 43f)
            p.quadTo(-59f, 46f, -49f, 20f); p.lineTo(-23f, -42f); p.quadTo(-15f, -58f, 0f, -58f)
        } else {
            p.moveTo(0f, -62f); p.quadTo(9f, -62f, 14f, -49f); p.lineTo(46f, 33f); p.quadTo(54f, 53f, 35f, 44f); p.lineTo(6f, 31f); p.quadTo(0f, 28f, -6f, 31f)
            p.lineTo(-35f, 44f); p.quadTo(-54f, 53f, -46f, 33f); p.lineTo(-14f, -49f); p.quadTo(-9f, -62f, 0f, -62f)
        }
        p.close()
        c.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor(land); style = Paint.Style.STROKE; strokeWidth = edge * 2f; strokeJoin = Paint.Join.ROUND })
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        c.drawPath(p, fill)
        if (shape == "c") { c.save(); c.clipRect(0f, -80f, 80f, 80f); fill.color = 0xFFC9D0E4.toInt(); c.drawPath(p, fill); c.restore() }
        return bmp
    }
}
