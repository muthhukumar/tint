package dev.tint

import org.junit.Assert.assertEquals
import org.junit.Test

/** The Tuck top bar follows the scroll within its own height and always settles fully shown or fully gone. */
class TopBarTuckTest {
    private val max = 168f

    @Test fun scrollingDownSlidesItAwayButNoFurtherThanItsHeight() {
        assertEquals(-40f, tuckScrolled(0f, -40f, max))
        assertEquals(-max, tuckScrolled(-150f, -900f, max))
    }

    @Test fun scrollingUpBringsItBackButNoFurtherThanShown() {
        assertEquals(-128f, tuckScrolled(-max, 40f, max))
        assertEquals(0f, tuckScrolled(-20f, 600f, max))
    }

    @Test fun itSettlesAtTheNearerEnd() {
        assertEquals(0f, tuckSettled(-50f, max))
        assertEquals(-max, tuckSettled(-120f, max))
        assertEquals(0f, tuckSettled(0f, max))
        assertEquals(-max, tuckSettled(-max, max))
    }

    @Test fun hiddenIsAFractionOfTheHeight() {
        val t = BarTuck().apply { this.max = 100f }
        t.onPostScroll(androidx.compose.ui.geometry.Offset(0f, -25f), androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput)
        assertEquals(.25f, t.hidden, 1e-4f)
        t.onPostScroll(androidx.compose.ui.geometry.Offset(0f, -500f), androidx.compose.ui.geometry.Offset.Zero, androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput)
        assertEquals(1f, t.hidden, 1e-4f)
    }

    @Test fun solidStaysTheDefaultUntilTheUserPicks() = assertEquals(TopBarStyle.Solid, TintConfig().topBar)
}
