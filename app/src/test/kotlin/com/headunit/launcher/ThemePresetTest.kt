package com.headunit.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemePresetTest {
    private fun lum(c: Int): Double {
        fun f(v: Int): Double { val x = v / 255.0; return if (x <= 0.03928) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4) }
        return 0.2126 * f(c shr 16 and 255) + 0.7152 * f(c shr 8 and 255) + 0.0722 * f(c and 255)
    }
    private fun contrast(a: Int, b: Int): Double { val x = lum(a) + 0.05; val y = lum(b) + 0.05; return maxOf(x, y) / minOf(x, y) }

    @Test fun hsl() {
        assertEquals("#FF0000", Hsl.hex(Hsl.of(0.0, 1.0, 0.5)))
        assertEquals("#0000FF", Hsl.hex(Hsl.of(240.0, 1.0, 0.5)))
        assertEquals("#808080", Hsl.hex(Hsl.of(77.0, 0.0, 0.5)))
    }

    @Test fun everySliderSettingCanBeRead() {
        val text = 0xFFF1F3FA.toInt()
        for (dark in listOf(false, true)) for (h in 0..360 step 15) for (s in 0..100 step 20) for (b in 0..100 step 25) {
            val p = ThemePreset("own:1", "", h, s, b, dark)
            val at = "$h $s $b $dark"
            assertTrue("text on card $at", contrast(text, p.surface) > 9)
            assertTrue("text on tile $at", contrast(text, p.tile) > 7)
            assertTrue("sub on tile $at ${contrast(p.sub, p.tile)}", contrast(p.sub, p.tile) > 3.4)
            assertTrue("ink on accent $at ${contrast(p.ink, p.accent)}", contrast(p.ink, p.accent) > 4.0)
            assertTrue("accent on card $at", contrast(p.accent, p.surface) > 4.5)
            assertTrue("day accent $at ${contrast(p.dayAccent, -1)}", contrast(p.dayAccent, -1) > 4.0)
        }
    }

    @Test fun everyPresetHasADarkMapByDayAndADarkerOneByNight() {
        fun land(p: ThemePreset) = lum(android(p.map.colours.getValue("land")))
        for (p in ThemePresets.builtIn + ThemePreset("own:1", "x", 262, 70, 50, false)) {
            val day = ThemePresets.side(p, false); val night = ThemePresets.side(p, true)
            assertTrue(p.id, !day.dark && night.dark && day.hue == p.hue && night.hue == p.hue)
            assertTrue(p.id, land(night) < land(day) && land(day) < 0.03)
        }
    }
    private fun android(hex: String) = hex.removePrefix("#").toInt(16)
}
