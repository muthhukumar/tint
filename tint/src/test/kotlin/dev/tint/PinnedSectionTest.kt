package dev.tint

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.ui.unit.IntSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PinnedSectionTest {
    private class Item(override val index: Int, override val key: Any, override val offset: Int, override val size: Int) : LazyListItemInfo {
        override val contentType: Any? = null
    }

    private class Info(override val visibleItemsInfo: List<LazyListItemInfo>, override val beforeContentPadding: Int = 100) : LazyListLayoutInfo {
        override val viewportStartOffset = -beforeContentPadding
        override val viewportEndOffset = 2000
        override val totalItemsCount = 20
        override val viewportSize = IntSize(1000, 2000)
        override val orientation = Orientation.Vertical
        override val reverseLayout = false
        override val afterContentPadding = 0
        override val mainAxisItemSpacing = 0
    }

    /** A list scrolled by [scroll] px: a 200px title, then section "all" (60px header, five 80px rows), then a footer. */
    private fun listAt(scroll: Int): Info {
        var y = -scroll
        val items = mutableListOf<LazyListItemInfo>()
        fun add(key: String, size: Int) { items += Item(items.size, key, y, size); y += size }
        add("title", 200); add("all:head", 60); repeat(5) { add("all:$it", 80) }; add("footer", 300)
        return Info(items.filter { it.offset + it.size > -100 })
    }

    private fun state() = SectionState(emptyList(), emptyList()).apply { heads["all"] = SectionHead("Everything", 5) }

    // The bar's bottom is 160px from the top of the list; offsets start after the 100px padding, so the line sits at 60.
    @Test fun noCapsuleWhileTheHeaderIsStillBelowTheBar() = assertNull(state().pinnedAt(listAt(0), 160f))

    @Test fun capsuleShowsOnceTheHeaderPassesUnderTheBar() =
        assertEquals(PinnedSection("all", "Everything", 5), state().pinnedAt(listAt(210), 160f))

    @Test fun capsuleLeavesPastTheEndOfTheSection() = assertNull(state().pinnedAt(listAt(260 + 400), 160f))

    @Test fun foldedSectionsNeverPin() {
        val s = state().apply { toggleFold("all") }
        assertNull(s.pinnedAt(listAt(210), 160f))
    }

    @Test fun keysOfOtherListsAreIgnored() = assertNull(state().pinnedAt(Info(listOf(Item(0, 42L, 0, 100))), 160f))
}
