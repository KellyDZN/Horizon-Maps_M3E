package com.headunit.launcher.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/*
 * The signs of the places, contacts and kinds of place on the home screen and the stops page: heavier and rounder than the icon
 * set's. Each is made of a filled shape with rounded edges and thick lines.
 */

/** What a sign is drawn from, for the pins on the map, which are painted as pictures. */
internal class GlyphData(val solid: String?, val edge: Float, val lines: String?, val width: Float)
private val drawnFrom = java.util.IdentityHashMap<ImageVector, GlyphData>()
internal fun glyphData(v: ImageVector): GlyphData? = drawnFrom[v]

/** [solid]: a filled shape, its edges rounded by a line of width [edge]; [lines]: thick lines of width [width]. */
private fun bold(solid: String? = null, edge: Float = 2.4f, lines: String? = null, width: Float = 2.4f): ImageVector {
    val b = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
    val ink = SolidColor(Color.Black)
    if (solid != null) b.addPath(addPathNodes(solid), pathFillType = PathFillType.EvenOdd, fill = ink, stroke = ink, strokeLineWidth = edge, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
    if (lines != null) b.addPath(addPathNodes(lines), stroke = ink, strokeLineWidth = width, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
    return b.build().also { drawnFrom[it] = GlyphData(solid, edge, lines, width) }
}

internal object BoldGlyphs {
    val home = bold("M12 4.2L20 11V19.6H14.6V15.4H9.4V19.6H4V11Z")
    val work = bold("M5.2 8.4H18.8A1.6 1.6 0 0 1 20.4 10V18A1.6 1.6 0 0 1 18.8 19.6H5.2A1.6 1.6 0 0 1 3.6 18V10A1.6 1.6 0 0 1 5.2 8.4Z", 2.5f, "M8.8 7.6V4.6H15.2V7.6", 2.5f)
    val star = bold("M12 4.2L14.3 9.2L19.8 9.8L15.7 13.5L16.9 18.9L12 16.1L7.1 18.9L8.3 13.5L4.2 9.8L9.7 9.2Z", 2.6f)
    val bike = bold(lines = "M2.3 15.6A3.7 3.7 0 1 0 9.7 15.6A3.7 3.7 0 1 0 2.3 15.6M14.3 15.6A3.7 3.7 0 1 0 21.7 15.6A3.7 3.7 0 1 0 14.3 15.6M6 15.6L9.4 9.2H15L18 15.6M9.8 9.4L12.6 15.2L15 9.2M14.2 5.8H16.2", width = 2.3f)
    val gym = bold(lines = "M7.4 7V17M16.6 7V17M7.4 12H16.6M3.2 10V14M20.8 10V14", width = 3.4f)
    val park = bold("M12 3.6L17.6 10.4H15.6L19.4 16.6H4.6L8.4 10.4H6.4Z", 2.4f, "M12 16.6V21", 3.2f)
    val school = bold("M12 4.8L21.2 9.4L12 14L2.8 9.4Z", 2f, "M6.4 13V16.6Q12 20.2 17.6 16.6V13", 2.8f)
    val shop = bold("M6.6 7.4H20L18.2 14H8.2Z", 2.2f, "M2.8 3.8H5.4L8.2 15M9.4 19.6H9.5M16.8 19.6H16.9", 2.9f)
    val food = bold("M16.8 4.4Q19.8 7 19.6 13H16.8Z", 2.4f, "M16.8 13V20M7.4 4V20M4.2 4V8.2Q4.2 11 7.4 11Q10.6 11 10.6 8.2V4", 2.6f)
    val cafe = bold("M4.4 6H15.6V13.4Q15.6 17 12 17H8Q4.4 17 4.4 13.4Z", 2.4f, "M16.6 8H18A2.4 2.4 0 0 1 18 12.8H16.6M4.4 21H15.6", 2.5f)
    val sport = bold("M12 8.8L15 11L13.9 14.6H10.1L9 11Z", 1.6f, "M3.8 12A8.2 8.2 0 1 0 20.2 12A8.2 8.2 0 1 0 3.8 12M12 4.4V8.4M14.4 15L16.8 18M9.6 15L7.2 18", 2.6f)
    val beach = bold("M3.6 11.6A8.4 8.4 0 0 1 20.4 11.6Z", 2.4f, "M12 12V18.4A2.3 2.3 0 0 0 16.6 18.4", 2.8f)
    val car = bold("M3.8 12L6 5.4H18L20.2 12V17H3.8ZM7 11.2H17L15.9 7.8H8.1Z", 1.8f, "M6.4 17.4V19.4M17.6 17.4V19.4", 3.2f)
    val doctor = bold(lines = "M12 5.4V18.6M5.4 12H18.6", width = 6.4f)
    val heart = bold("M12 19.2L4.9 12.2A4.3 4.3 0 0 1 12 7.4A4.3 4.3 0 0 1 19.1 12.2Z", 2.6f)
    val fuel = bold("M5.2 4.4H12A1.4 1.4 0 0 1 13.4 5.8V19.8H3.8V5.8A1.4 1.4 0 0 1 5.2 4.4ZM6.2 6.8V10.8H11V6.8Z", 1.8f, "M14.4 12.4H15A1.6 1.6 0 0 1 16.6 14V16.4A1.8 1.8 0 0 0 20.2 16.4V9.6L17 6.4", 2.4f)
    val charger = bold("M5.2 4.4H12A1.4 1.4 0 0 1 13.4 5.8V19.8H3.8V5.8A1.4 1.4 0 0 1 5.2 4.4ZM9.6 6.6L5.6 12.8H8L7.4 17.4L11.6 11H9.2Z", 1.4f, "M14.4 12.4H15A1.6 1.6 0 0 1 16.6 14V16.4A1.8 1.8 0 0 0 20.2 16.4V9.6L17 6.4", 2.4f)
    val parking = bold(lines = "M7.6 20V4.6H12.8A4.7 4.7 0 0 1 12.8 14H7.6", width = 4.4f)
    val toilets = bold("M4.8 9.6H9.2L8.5 20H5.5ZM17 9.4L19.8 16H14.2Z", 2.3f, "M7 4.4H7.01M17 4.4H17.01M17 16V20", 3.8f)
    val mark = bold("M6.6 4.2H17.4V19.8L12 16.2L6.6 19.8Z", 2.8f)
    val people = bold("M5.8 7.6A2.8 2.8 0 1 0 11.4 7.6A2.8 2.8 0 1 0 5.8 7.6ZM3.2 18.6C3.2 14.8 5.6 13.8 8.6 13.8C11.6 13.8 14 14.8 14 18.6Z", 2.4f, "M15.4 5.2A2.9 2.9 0 0 1 15.4 10.2M17.6 14A4.6 4.6 0 0 1 20.8 18.6", 2.6f)
    val flag = bold("M6 4.6H18.4L15.8 9L18.4 13.4H6Z", 2.5f, "M6 21V4", 2.8f)
    val clock = bold(lines = "M3.6 12A8.4 8.4 0 1 0 20.4 12A8.4 8.4 0 1 0 3.6 12M12 7.4V12.4L15.2 14.4", width = 3f)
    val route = bold("M3.6 19A2.2 2.2 0 1 0 8 19A2.2 2.2 0 1 0 3.6 19ZM16 5A2.2 2.2 0 1 0 20.4 5A2.2 2.2 0 1 0 16 5Z", 2f, "M10.4 19H15.4A3.5 3.5 0 0 0 15.4 12H8.6A3.5 3.5 0 0 1 8.6 5H13.6", 3f)
    val hills = bold("M2.8 18.4L9 8.6L12.6 14L15 11L21.2 18.4Z", 2.6f)
    val down = bold(lines = "M5.6 9L12 15.4L18.4 9", width = 3.4f)
    val gear = bold("M5 12A7 7 0 1 0 19 12A7 7 0 1 0 5 12ZM8.2 12A3.8 3.8 0 1 1 15.8 12A3.8 3.8 0 1 1 8.2 12Z", 1.2f,
        "M12 5.4V2.8M12 18.6V21.2M5.4 12H2.8M18.6 12H21.2M7.3 7.3L5.5 5.5M16.7 16.7L18.5 18.5M16.7 7.3L18.5 5.5M7.3 16.7L5.5 18.5", 3.9f)
    val drop = bold("M12 3.8C10 6.4 5.8 11 5.8 14.6A6.2 6.2 0 0 0 18.2 14.6C18.2 11 14 6.4 12 3.8Z", 2f)
    val flake = bold(lines = "M12 3.4V20.6M4.6 7.7L19.4 16.3M19.4 7.7L4.6 16.3M9.4 4.6L12 7L14.6 4.6M9.4 19.4L12 17L14.6 19.4", width = 2.5f)
    val cloud = bold("M7 18A4 4 0 0 1 6.8 10A5.6 5.6 0 0 1 17.4 10.4A3.8 3.8 0 0 1 17.4 18Z", 2.2f)
    val wind = bold(lines = "M3.4 9H13.6A2.6 2.6 0 1 0 11 6.4M3.4 13.4H18A2.7 2.7 0 1 1 15.3 16.2M3.4 17.8H9.6", width = 2.8f)
    val bolt = bold("M13.4 3.8L6 13.4H11.2L10.4 20.2L18 10.4H12.8Z", 2f)
    val sun = bold("M8.4 12A3.6 3.6 0 1 0 15.6 12A3.6 3.6 0 1 0 8.4 12Z", 1.6f, "M12 2.8V4.4M12 19.6V21.2M2.8 12H4.4M19.6 12H21.2M5.5 5.5L6.6 6.6M17.4 17.4L18.5 18.5M18.5 5.5L17.4 6.6M6.6 17.4L5.5 18.5", 2.8f)
    val moon = bold("M19.4 14.6A8 8 0 1 1 9.6 4.8A6.6 6.6 0 0 0 19.4 14.6Z", 2f)
    val dots = bold(lines = "M5 12H5.01M12 12H12.01M19 12H19.01", width = 5f)
    val cross = bold(lines = "M6 6L18 18M18 6L6 18", width = 4f)
    val camera = bold("M8.6 5.4H15.4L16.8 7.6H19.4A1.4 1.4 0 0 1 20.8 9V17.6A1.4 1.4 0 0 1 19.4 19H4.6A1.4 1.4 0 0 1 3.2 17.6V9A1.4 1.4 0 0 1 4.6 7.6H7.2ZM12 9.4A3.7 3.7 0 1 0 12 16.8A3.7 3.7 0 1 0 12 9.4Z", 1.4f)
    val works = bold("M10.4 4.4H13.6L18 18.6H6Z", 1.8f, "M3.8 19.8H20.2", 3f)
    val warn = bold(lines = "M12 4.4V13.4M12 19H12.01", width = 4.6f)
    val closed = bold(lines = "M4.6 12H19.4", width = 6f)
    val jam = bold("M4.6 8.4H11V15.6H4.6ZM13.6 8.4H19.4V15.6H13.6Z", 2.4f)
    val plus = bold(lines = "M12 4.6V19.4M4.6 12H19.4", width = 4f)
}
