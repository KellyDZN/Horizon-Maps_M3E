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
    val gear = bold("M12.00 1.40L12.68 1.56L13.32 2.01L13.86 2.63L14.34 3.28L14.78 3.82L15.25 4.15L15.82 4.25L16.51 4.18L17.31 4.06L18.13 4.01L18.90 4.14L19.50 4.50L19.86 5.10L19.99 5.87L19.94 6.69L19.82 7.49L19.75 8.18L19.85 8.75L20.18 9.22L20.72 9.66L21.37 10.14L21.99 10.68L22.44 11.32L22.60 12.00L22.44 12.68L21.99 13.32L21.37 13.86L20.72 14.34L20.18 14.78L19.85 15.25L19.75 15.82L19.82 16.51L19.94 17.31L19.99 18.13L19.86 18.90L19.50 19.50L18.90 19.86L18.13 19.99L17.31 19.94L16.51 19.82L15.82 19.75L15.25 19.85L14.78 20.18L14.34 20.72L13.86 21.37L13.32 21.99L12.68 22.44L12.00 22.60L11.32 22.44L10.68 21.99L10.14 21.37L9.66 20.72L9.22 20.18L8.75 19.85L8.18 19.75L7.49 19.82L6.69 19.94L5.87 19.99L5.10 19.86L4.50 19.50L4.14 18.90L4.01 18.13L4.06 17.31L4.18 16.51L4.25 15.82L4.15 15.25L3.82 14.78L3.28 14.34L2.63 13.86L2.01 13.32L1.56 12.68L1.40 12.00L1.56 11.32L2.01 10.68L2.63 10.14L3.28 9.66L3.82 9.22L4.15 8.75L4.25 8.18L4.18 7.49L4.06 6.69L4.01 5.87L4.14 5.10L4.50 4.50L5.10 4.14L5.87 4.01L6.69 4.06L7.49 4.18L8.18 4.25L8.75 4.15L9.22 3.82L9.66 3.28L10.14 2.63L10.68 2.01L11.32 1.56ZM12 8A4 4 0 1 0 12 16A4 4 0 1 0 12 8Z", 0.3f)
    val drop = bold("M12 3.8C10 6.4 5.8 11 5.8 14.6A6.2 6.2 0 0 0 18.2 14.6C18.2 11 14 6.4 12 3.8Z", 2f)
    val flake = bold(lines = "M12 3.4V20.6M4.6 7.7L19.4 16.3M19.4 7.7L4.6 16.3M9.4 4.6L12 7L14.6 4.6M9.4 19.4L12 17L14.6 19.4", width = 2.5f)
    val cloud = bold("M7 18A4 4 0 0 1 6.8 10A5.6 5.6 0 0 1 17.4 10.4A3.8 3.8 0 0 1 17.4 18Z", 2.2f)
    val wind = bold(lines = "M3.4 9H13.6A2.6 2.6 0 1 0 11 6.4M3.4 13.4H18A2.7 2.7 0 1 1 15.3 16.2M3.4 17.8H9.6", width = 2.8f)
    val live = bold("M9.6 12A2.4 2.4 0 1 0 14.4 12A2.4 2.4 0 1 0 9.6 12Z", 2.4f, "M6.6 6.6A7.6 7.6 0 0 0 6.6 17.4M17.4 6.6A7.6 7.6 0 0 1 17.4 17.4", 3f)
    val share = bold("M4 12A2.2 2.2 0 1 0 8.4 12A2.2 2.2 0 1 0 4 12ZM15.4 6A2.2 2.2 0 1 0 19.8 6A2.2 2.2 0 1 0 15.4 6ZM15.4 18A2.2 2.2 0 1 0 19.8 18A2.2 2.2 0 1 0 15.4 18Z", 3f, "M7 11.4L17 6.4M7 12.6L17 17.6", 2.7f)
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

/** The player's own signs, solid and round like the rest. */
internal object MusicGlyphs {
    val play = bold("M8 5.4L18.6 12L8 18.6Z", 3f)
    val pause = bold("M7 5.6H8.6V18.4H7ZM15.4 5.6H17V18.4H15.4Z", 3.2f)
    val next = bold("M5 6.4L13.6 12L5 17.6Z", 2.8f, "M18.8 6V18", 3.4f)
    val back = bold("M19 6.4L10.4 12L19 17.6Z", 2.8f, "M5.2 6V18", 3.4f)
    val note = bold("M5.2 17.4A2.5 2.5 0 1 0 10.2 17.4A2.5 2.5 0 1 0 5.2 17.4ZM14.4 15.4A2.5 2.5 0 1 0 19.4 15.4A2.5 2.5 0 1 0 14.4 15.4Z", 1.6f, "M9.8 17V6.4L19 4.4V15", 2.6f)
}

/** The signs of the map menu. */
internal object MenuGlyphs {
    val layers = bold("M12 4.4L19.4 8.4L12 12.4L4.6 8.4Z", 3.2f, "M4.4 14.6L12 18.9L19.6 14.6", 3.6f)
    val routes = bold("M3.4 8.2L6.2 4.4L9 8.2ZM15 8.2L17.8 4.4L20.6 8.2Z", 2.4f, "M12 20.4V15.2C12 11.6 6.2 12.4 6.2 7.6M12 15.2C12 11.6 17.8 12.4 17.8 7.6", 3.8f)
    private const val EYE = "M12 4.4C17.4 4.4 21 8.4 22.6 11Q23.2 12 22.6 13C21 15.6 17.4 19.6 12 19.6S3 15.6 1.4 13Q0.8 12 1.4 11C3 8.4 6.6 4.4 12 4.4ZM12 7.8A4.2 4.2 0 1 0 12 16.2A4.2 4.2 0 1 0 12 7.8ZM12 10.2A1.8 1.8 0 1 1 12 13.8A1.8 1.8 0 1 1 12 10.2Z"
    val eye = bold(EYE, 0.3f)
    val eyeOff = bold(EYE, 0.3f, "M4.4 3.8L19.6 20.2", 3.4f)
    val overview = bold("M4.7 19.4A0.8 0.8 0 1 0 6.3 19.4A0.8 0.8 0 1 0 4.7 19.4ZM17.7 4.6A0.8 0.8 0 1 0 19.3 4.6A0.8 0.8 0 1 0 17.7 4.6Z", 4.8f, "M10.6 19.4H15.6A3.7 3.7 0 0 0 15.6 12H8.4A3.7 3.7 0 0 1 8.4 4.6H13.4", 3.5f)
    val plus = bold(lines = "M12 5V19M5 12H19", width = 4.8f)
    val minus = bold(lines = "M5 12H19", width = 4.8f)
    val close = bold(lines = "M6.6 6.6L17.4 17.4M17.4 6.6L6.6 17.4", width = 4.6f)
    val save = bold("M7 4.6H17V19L12 15.6L7 19Z", 3.8f)
    val reset = bold("M4.2 3.6V9.4H10Z", 2.6f, "M6.4 7.4A7.6 7.6 0 1 1 4.5 13.4", 3.8f)
    val menu = bold("M5.7 5.7H8.1V8.1H5.7ZM15.9 6.9A1.2 1.2 0 1 0 18.3 6.9A1.2 1.2 0 1 0 15.9 6.9ZM5.7 15.9H8.1V18.3H5.7ZM15.9 15.9H18.3V18.3H15.9Z", 5.8f)
    private const val SPEAKER = "M4.6 10H7.4L11.2 6.8V17.2L7.4 14H4.6Z"
    val sound = bold(SPEAKER, 3.4f, "M15.8 9A4.4 4.4 0 0 1 15.8 15M18.8 5.8A9 9 0 0 1 18.8 18.2", 3.1f)
    val alerts = bold(SPEAKER, 3.4f, "M18 6.2V13M18 17.8H18.01", 3.8f)
    val mute = bold(SPEAKER, 3.4f, "M16.4 9.6L21.2 14.4M21.2 9.6L16.4 14.4", 3.2f)
    val demo = bold("M12 1.8A10.2 10.2 0 1 0 12 22.2A10.2 10.2 0 1 0 12 1.8ZM9 8.4Q9 6.4 10.8 7.4L16.4 10.7Q18.2 12 16.4 13.3L10.8 16.6Q9 17.6 9 15.6Z", 0.3f)
    val report = bold("M9.3 3.9Q12 -0.4 14.7 3.9L22.4 17.2Q24.6 21.8 19.6 22H4.4Q-0.6 21.8 1.6 17.2ZM12 7Q10.1 7 10.3 9L10.8 13.4Q12 14.7 13.2 13.4L13.7 9Q13.9 7 12 7ZM12 15.6A1.75 1.75 0 1 0 12 19.1A1.75 1.75 0 1 0 12 15.6Z", 0.3f)
    val centre = bold("M12 3.4A8.6 8.6 0 1 0 12 20.6A8.6 8.6 0 1 0 12 3.4ZM12 7A5 5 0 1 1 12 17A5 5 0 1 1 12 7ZM12 9.3A2.7 2.7 0 1 0 12 14.7A2.7 2.7 0 1 0 12 9.3Z", 0.3f, "M12 1.6V4M12 20V22.4M1.6 12H4M20 12H22.4", 3f)
}

/** The signs of the settings list that the others don't have. */
internal object SetGlyphs {
    val arrow = bold("M12 3.6L19 19.4L12 15.8L5 19.4Z", 3f)
    val turn = bold(lines = "M6 20V13Q6 8.6 10.4 8.6H18M13.6 3.8L18.6 8.6L13.6 13.4", width = 4f)
    val bell = bold("M12 3.6C8 3.6 6.6 6.8 6.6 10V13.6L4.8 16.6H19.2L17.4 13.6V10C17.4 6.8 16 3.6 12 3.6Z", 2.6f, "M10.4 20.6H13.6", 3.2f)
    val palette = bold("M12 2A10 10 0 0 0 12 22Q14.6 22 14.2 19.6Q13.8 16.2 17 16.2H18.6Q22 16.2 22 12A10 10 0 0 0 12 2ZM7 10.2A1.7 1.7 0 1 0 7 13.6A1.7 1.7 0 1 0 7 10.2ZM10 5.4A1.7 1.7 0 1 0 10 8.8A1.7 1.7 0 1 0 10 5.4ZM15.6 5.8A1.7 1.7 0 1 0 15.6 9.2A1.7 1.7 0 1 0 15.6 5.8Z", 0.4f)
}

/** The signs of the pages about driving. */
internal object DriveGlyphs {
    val motorway = bold(lines = "M8.2 3.6L4 20.4M15.8 3.6L20 20.4M12 4.6V6.4M12 11V13.2M12 18V19.8", width = 3.4f)
    val toll = bold("M12 2A10 10 0 1 0 12 22A10 10 0 1 0 12 2ZM15.9 8.1L14.4 9.7A3.4 3.4 0 0 0 9.6 10.1H13V11.6H9V12.6H12.4V14.1H9.7A3.4 3.4 0 0 0 14.4 14.4L15.9 15.9A5.6 5.6 0 0 1 7.3 14.1H5.8V12.6H6.8V11.6H5.8V10.1H7.2A5.6 5.6 0 0 1 15.9 8.1Z", 0.3f)
    val ferry = bold("M3.4 13.2L12 10.4L20.6 13.2L18.2 17.6H5.8ZM7.4 10.4V6.4H16.6V10.4", 2f, "M3 21Q6 19 9 21T15 21T21 21", 2.4f)
    val rough = bold("M4 19.4L9 12L12 15.4L15.4 9L20.4 19.4Z", 3f, "M6 6H6.01M11.4 4.4H11.41M18 4.8H18.01", 4.4f)
    val bends = bold(lines = "M8 21C8 16.6 16.4 16.6 16.4 12.2C16.4 8 8.4 8.6 9.6 3.4", width = 4.2f)
    val fork = bold(lines = "M12 20.6V14.6C12 10.4 6 10.6 6 4.4M12 14.6C12 10.4 18 10.6 18 4.4", width = 3.8f)
    val limit = bold(lines = "M3.8 12A8.2 8.2 0 1 0 20.2 12A8.2 8.2 0 1 0 3.8 12M9.6 9V15M14.6 9V15", width = 3.2f)
    val bump = bold("M4 16.4C8 16.4 8.4 10.4 12 10.4C15.6 10.4 16 16.4 20 16.4Z", 2.4f, "M3 19.8H21", 2.8f)
    val rail = bold(lines = "M4.4 6L19.6 18M19.6 6L4.4 18", width = 4.6f)
}
