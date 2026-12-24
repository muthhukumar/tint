package dev.tint

import org.junit.Assert.assertEquals
import org.junit.Test

class MicroTest {
    @Test fun rollingPartsSplitsDigitsOnly() {
        assertEquals(listOf("1", "2", " of ", "1", "5", " done"), rollingParts("12 of 15 done"))
        assertEquals(listOf("All read"), rollingParts("All read"))
    }

    @Test fun leadingNumberReadsFirstNumber() {
        assertEquals(12, leadingNumber("12 of 15 done"))
        assertEquals(null, leadingNumber("All read"))
    }
}

class SectionTest {
    @Test fun listsStackByDefaultAndCanOptIntoTheCard() {
        assertEquals(SectionStyle.Stack, sectionStyle(1))
        assertEquals(SectionStyle.Stack, sectionStyle(5))
        assertEquals(SectionStyle.Card, sectionStyle(3, compactUpTo = 4))
    }

    @Test fun previewHidesOnlyWhenItSavesTwoOrMoreRows() {
        assertEquals(5, sectionVisibleCount(12, preview = 5, showAll = false))
        assertEquals(6, sectionVisibleCount(6, preview = 5, showAll = false)) // "Show 1 more" is pointless
        assertEquals(12, sectionVisibleCount(12, preview = 5, showAll = true))
    }
}
