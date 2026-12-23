package dev.tint

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.ui.graphics.luminance

class ColorTest {
    private fun hex(c: androidx.compose.ui.graphics.Color) =
        "%02X%02X%02X".format(Math.round(c.red * 255), Math.round(c.green * 255), Math.round(c.blue * 255))

    @Test fun pureRedRoundTrips() {
        // Reference values for sRGB red in OKLCH (Björn Ottosson's definition).
        assertEquals("FF0000", hex(oklch(.62796f, .25768f, 29.2339f)))
    }

    @Test fun whiteAndBlack() {
        assertEquals("FFFFFF", hex(oklch(1f, 0f, 0f)))
        assertEquals("000000", hex(oklch(0f, 0f, 0f)))
    }

    @Test fun outOfGamutIsClampedNotWrapped() {
        val c = oklch(.7f, .4f, 145f)
        listOf(c.red, c.green, c.blue).forEach { assertTrue(it in 0f..1f) }
    }

    @Test fun lightnessStaysEvenAcrossHues() {
        // Same L should give similar perceived lightness: compare relative luminance across hues.
        val lum = Sample.hues.map { h -> oklch(.66f, .1f, h).luminance() }
        assertTrue("luminance spread ${lum.max() - lum.min()}", lum.max() - lum.min() < .12f)
    }

    @Test fun darkInkHasContrastOnDarkSurface() {
        val p = huePalette(265f, dark = true, strength = .55f)
        val ratio = (p.ink.luminance() + .05f) / (p.surface.luminance() + .05f)
        assertTrue("contrast $ratio", ratio >= 7f)
    }

    @Test fun lightInkHasContrastOnLightSurface() {
        Sample.hues.forEach { h ->
            val p = huePalette(h, dark = false, strength = 1f)
            val ratio = (p.surface.luminance() + .05f) / (p.ink.luminance() + .05f)
            assertTrue("hue $h contrast $ratio", ratio >= 7f)
        }
    }

    private object Sample { val hues = listOf(5f, 35f, 85f, 150f, 200f, 265f, 320f) }
}
