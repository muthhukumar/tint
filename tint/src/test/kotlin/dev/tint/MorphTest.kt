package dev.tint

import androidx.compose.ui.geometry.Rect
import org.junit.Assert.assertEquals
import org.junit.Test

class MorphTest {
    private val card = Rect(40f, 600f, 640f, 900f) // 600 x 300 card on a 1000 x 2000 screen

    @Test fun startsExactlyOnTheCard() {
        val f = morphFrame(card, 1000f, 2000f, 0f, radiusPx = 60f)
        assertEquals(.6f, f.scale, 1e-4f)
        assertEquals(40f, f.x, 1e-4f); assertEquals(600f, f.y, 1e-4f)
        assertEquals(300f, f.clipHeight * f.scale, 1e-3f) // clip, back in screen pixels, is the card's height
        assertEquals(60f, f.radius * f.scale, 1e-3f)       // and the card's corners
    }

    @Test fun endsExactlyOnTheScreen() {
        val f = morphFrame(card, 1000f, 2000f, 1f, radiusPx = 60f)
        assertEquals(1f, f.scale, 1e-4f)
        assertEquals(0f, f.x, 1e-4f); assertEquals(0f, f.y, 1e-4f)
        assertEquals(2000f, f.clipHeight, 1e-3f); assertEquals(0f, f.radius, 1e-4f)
    }

    @Test fun progressOutsideTheRangeIsClamped() =
        assertEquals(morphFrame(card, 1000f, 2000f, 1f, 60f), morphFrame(card, 1000f, 2000f, 1.2f, 60f))

    @Test fun contentFadesInOnlyAfterTheSurfaceStartsGrowing() {
        assertEquals(0f, morphContentAlpha(0f), 0f)
        assertEquals(0f, morphContentAlpha(.08f), 0f)
        assertEquals(1f, morphContentAlpha(.4f), 1e-4f)
        assertEquals(1f, morphContentAlpha(1f), 0f)
    }
}
