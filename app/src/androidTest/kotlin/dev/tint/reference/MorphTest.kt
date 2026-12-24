package dev.tint.reference

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tint.MorphClose
import dev.tint.TintConfig
import dev.tint.StackHost
import dev.tint.TintTheme
import dev.tint.morphOrigin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** A page pushed from a card grows out of that card, and shrinks back into it on Back. */
@RunWith(AndroidJUnit4::class)
class MorphTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private lateinit var state: AppState

    /** The Melt tests pin Melt; the default close style is whatever the user picked. */
    private fun setUp(close: MorphClose = MorphClose.Melt) {
        state = AppState(rule.activity.getSharedPreferences("morph-test", 0))
        rule.mainClock.autoAdvance = false
        rule.setContent {
            TintTheme(TintConfig(morphClose = close)) {
                StackHost(state.pages) { route ->
                    Box(Modifier.fillMaxSize().testTag(if (route == Route.Tabs) "tabs" else "page")) {
                        if (route == Route.Tabs) Box(Modifier.offset(40.dp, 300.dp).size(200.dp, 120.dp).testTag("card").morphOrigin(state.origins, "card", 20.dp))
                    }
                }
            }
        }
        rule.mainClock.advanceTimeByFrame()
    }

    private fun bounds(tag: String): Rect = rule.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun assertNear(expected: Rect, actual: Rect, what: String) {
        val tol = expected.width * .08f
        assertTrue("$what: expected about $expected, was $actual",
            kotlin.math.abs(expected.left - actual.left) < tol && kotlin.math.abs(expected.top - actual.top) < tol &&
                kotlin.math.abs(expected.width - actual.width) < tol)
    }

    @Test fun pageStartsOnTheCardAndEndsFullScreen() {
        setUp()
        val card = bounds("card"); val screen = bounds("tabs")
        rule.runOnUiThread { state.push(Route.Calendar, origin = "card") }
        rule.mainClock.advanceTimeByFrame()
        assertNear(card, bounds("page"), "first frame")

        rule.mainClock.advanceTimeBy(1500)
        assertEquals(screen, bounds("page"))
    }

    @Test fun backShrinksThePageIntoTheCard() {
        setUp()
        val card = bounds("card")
        rule.runOnUiThread { state.push(Route.Calendar, origin = "card") }
        rule.mainClock.advanceTimeBy(1500)

        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.mainClock.advanceTimeBy(250)
        val mid = bounds("page")
        assertTrue("page should be shrinking towards the card, was $mid", mid.width < bounds("tabs").width * .9f && mid.left > 0f)
        assertTrue("page should not slide right like a normal pop, was $mid", mid.left < card.left + card.width)
    }

    @Test fun predictiveBackStartsTheShrinkAndCancelRestoresThePage() {
        setUp()
        val screen = bounds("tabs")
        rule.runOnUiThread { state.push(Route.Calendar, origin = "card") }
        rule.mainClock.advanceTimeBy(1500)

        val d = rule.activity.onBackPressedDispatcher
        rule.runOnUiThread {
            d.dispatchOnBackStarted(BackEventCompat(10f, 900f, 0f, BackEventCompat.EDGE_LEFT))
            d.dispatchOnBackProgressed(BackEventCompat(200f, 900f, 1f, BackEventCompat.EDGE_LEFT))
        }
        rule.mainClock.advanceTimeBy(100)
        val dragged = bounds("page")
        assertTrue("a full back drag should shrink the page part-way towards the card, was $dragged",
            dragged.width < screen.width * .85f && dragged.width > screen.width * .5f)

        rule.runOnUiThread { d.dispatchOnBackCancelled() }
        rule.mainClock.advanceTimeBy(1500)
        assertEquals(screen, bounds("page"))
    }

    @Test fun settleSinksInPlaceInsteadOfShrinkingIntoTheCard() {
        setUp(MorphClose.Settle)
        val screen = bounds("tabs")
        rule.runOnUiThread { state.push(Route.Calendar, origin = "card") }
        rule.mainClock.advanceTimeBy(1500)

        rule.runOnUiThread { state.pop() } // the arrow at the top of the page
        rule.mainClock.advanceTimeBy(100)
        val mid = bounds("page")
        assertTrue("Settle should shrink around the middle of the screen, was $mid",
            mid.width < screen.width * .99f && mid.width > screen.width * .8f &&
                kotlin.math.abs(mid.left - (screen.right - mid.right)) < screen.width * .02f)
    }

    @Test fun settleUsesThePlainShrinkDuringABackSwipe() {
        setUp(MorphClose.Settle)
        val screen = bounds("tabs")
        rule.runOnUiThread { state.push(Route.Calendar, origin = "card") }
        rule.mainClock.advanceTimeBy(1500)
        rule.runOnUiThread {
            val d = rule.activity.onBackPressedDispatcher
            d.dispatchOnBackStarted(BackEventCompat(10f, 900f, 0f, BackEventCompat.EDGE_LEFT))
            d.dispatchOnBackProgressed(BackEventCompat(200f, 900f, 1f, BackEventCompat.EDGE_LEFT))
        }
        rule.mainClock.advanceTimeBy(100)
        val dragged = bounds("page")
        assertTrue("Settle should scale the whole page to about 90% during the swipe, was $dragged",
            dragged.width > screen.width * .86f && dragged.width < screen.width * .94f)
    }

    @Test fun slideLeavesAtFullSizeLikeAnyPage() {
        setUp(MorphClose.Slide)
        val screen = bounds("tabs")
        rule.runOnUiThread { state.push(Route.Calendar, origin = "card") }
        rule.mainClock.advanceTimeBy(1500)

        rule.runOnUiThread { state.pop() }
        rule.mainClock.advanceTimeBy(100)
        val mid = bounds("page")
        assertTrue("Slide should move right at full size, was $mid", mid.left > 0f && kotlin.math.abs(mid.width - screen.width) < 2f)
    }
}
