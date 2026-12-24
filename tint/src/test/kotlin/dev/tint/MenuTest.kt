package dev.tint

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuTest {
    private val window = IntSize(1080, 2340)
    private val menu = IntSize(600, 700)
    private fun place(a: IntRect, end: Boolean = true) = placeMenu(a, window, menu, end, gap = 16, margin = 26, top = 100, bottom = 60)

    @Test fun opensBelowAndAlignsToTheAnchorsEnd() {
        val p = place(IntRect(940, 120, 1040, 220))
        assertEquals(236, p.y)
        assertEquals(1040 - 600, p.x) // right edges line up
        assertEquals(0f, p.pivotY)
    }

    @Test fun flipsAboveWhenThereIsNoRoomBelow() {
        val p = place(IntRect(100, 1900, 900, 2050), end = false)
        assertEquals(1900 - 16 - 700, p.y)
        assertEquals(1f, p.pivotY)
        assertEquals(100, p.x)
    }

    @Test fun staysOnScreenForAHugeAnchor() {
        val p = place(IntRect(40, 80, 1040, 2300))
        assertTrue(p.y >= 126 && p.y + menu.height <= window.height - 60 - 26)
        assertTrue(p.x >= 26 && p.x + menu.width <= window.width - 26)
    }
}
