package dev.tint

import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

/** The rules behind the base components picked on 24 December. */
class BaseComponentsTest {
    @Test fun passwordStrengthCountsLengthThenEachKindOfCharacter() {
        assertEquals(0, passwordStrength(""))
        assertEquals(1, passwordStrength("Ab1!"))          // too short, whatever it contains
        assertEquals(1, passwordStrength("abcdefgh"))      // long enough, nothing else
        assertEquals(2, passwordStrength("abcdefg1"))
        assertEquals(3, passwordStrength("Abcdefg1"))
        assertEquals(4, passwordStrength("Abcdef1!"))
        assertEquals("Too short", passwordStrengthWord("tint"))
        assertEquals("Strong", passwordStrengthWord("Tint-2026!"))
    }

    @Test fun tagsSplitOnCommasAndSkipDuplicatesInAnyCase() {
        assertEquals(listOf("Food", "work"), parseTags(" Food, ,work , Work,", existing = emptyList())) // the first spelling wins
        assertEquals(listOf("Family"), parseTags("travel, Family", existing = listOf("Travel")))
        assertEquals(emptyList<String>(), parseTags(" , ", existing = emptyList()))
        assertEquals(tagHue("Travel"), tagHue("travel"), 0f) // the same tag keeps its colour
    }

    @Test fun monthStartsOnMondayWithBlanksBeforeTheFirst() {
        val dec = monthCells(YearMonth.of(2026, 12)) // 1 December 2026 is a Tuesday
        assertNull(dec[0])
        assertEquals(LocalDate.of(2026, 12, 1), dec[1])
        assertEquals(1 + 31, dec.size)
        assertEquals(LocalDate.of(2027, 2, 1), monthCells(YearMonth.of(2027, 2))[0]) // a Monday: no blanks
    }

    @Test fun peopleSummaryNamesTwoThenCountsTheRest() {
        val p = listOf(Person("Maya Chen", 35f), Person("Jonas Berg", 265f), Person("Ana Ruiz", 320f), Person("Sam Rivera", 200f))
        assertEquals("Maya, Jonas and 2 others", peopleSummary(p))
        assertEquals("Maya, Jonas and 1 other", peopleSummary(p.take(3)))
        assertEquals("Maya and Jonas", peopleSummary(p.take(2)))
        assertEquals("MC", p[0].initials)
    }

    @Test fun sheetSettlesOnTheNearestStopUnlessFlung() {
        val tops = listOf(40f, 1000f, 1800f) // Full, Half, Peek
        assertEquals(1, nearestStop(1200f, tops, velocity = 0f, flingVelocity = 1500f))
        assertEquals(2, nearestStop(1200f, tops, velocity = 3000f, flingVelocity = 1500f)) // flung down
        assertEquals(1, nearestStop(1700f, tops, velocity = -3000f, flingVelocity = 1500f)) // flung up from near Peek
        assertEquals(0, nearestStop(20f, tops, velocity = -3000f, flingVelocity = 1500f))
    }

    @Test fun reorderPassesARowOnlyAfterHalfOfIt() {
        val h = listOf(100f, 100f, 100f, 100f)
        assertEquals(1, reorderTarget(1, 49f, h, gap = 4f))
        assertEquals(2, reorderTarget(1, 60f, h, gap = 4f))
        assertEquals(3, reorderTarget(1, 170f, h, gap = 4f))
        assertEquals(3, reorderTarget(1, 900f, h, gap = 4f)) // never past the end
        assertEquals(0, reorderTarget(1, -60f, h, gap = 4f))
        assertEquals(listOf("b", "c", "a"), listOf("a", "b", "c").moved(0, 2))
    }

    @Test fun tooltipCentresOnItsAnchorAndStaysOnScreen() {
        val window = IntSize(1000, 2000)
        val p = placeTooltip(IntRect(450, 100, 550, 160), window, IntSize(400, 200), gap = 10, margin = 20, top = 50, bottom = 50)
        assertEquals(300, p.x); assertEquals(170, p.y); assertEquals(.5f, p.pivotX, 1e-4f)
        val edge = placeTooltip(IntRect(900, 100, 980, 160), window, IntSize(400, 200), gap = 10, margin = 20, top = 50, bottom = 50)
        assertEquals(580, edge.x) // pushed in from the right edge, arrow moves towards the anchor
        val low = placeTooltip(IntRect(450, 1850, 550, 1900), window, IntSize(400, 200), gap = 10, margin = 20, top = 50, bottom = 50)
        assertEquals(1640, low.y); assertEquals(1f, low.pivotY, 0f) // flips above near the bottom
    }
}
