package dev.tint.reference

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import dev.tint.StackHost
import dev.tint.TintTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The flicker reported on 2026-12-24: on the first frame after a push the new page was drawn
 * fully in place, then jumped off screen and slid in. It must start off screen on frame one.
 */
@RunWith(AndroidJUnit4::class)
class StackHostTest {
    @get:Rule val rule = createComposeRule()

    @Test fun pushedPageStartsOffScreenOnItsFirstFrame() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val state = AppState(ctx.getSharedPreferences("stackhost-test", 0))
        rule.mainClock.autoAdvance = false
        rule.setContent {
            TintTheme {
                StackHost(state.pages) { route -> Box(Modifier.fillMaxSize().testTag(if (route == Route.Tabs) "tabs" else "page")) }
            }
        }
        rule.mainClock.advanceTimeByFrame()
        val width = rule.onNodeWithTag("tabs", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.width

        rule.runOnUiThread { state.push(Route.Calendar) }
        rule.mainClock.advanceTimeByFrame()

        val left = rule.onNodeWithTag("page", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.left
        assertTrue("new page drawn at x=$left on its first frame; expected off screen (>= ${width * .9f})", left >= width * .9f)
    }

    /** The back arrow (state.pop()) used to remove the page at once, skipping the close animation. */
    @Test fun backArrowClosesWithTheAnimation() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val state = AppState(ctx.getSharedPreferences("stackhost-test", 0))
        rule.mainClock.autoAdvance = false
        rule.setContent {
            TintTheme {
                StackHost(state.pages) { route -> Box(Modifier.fillMaxSize().testTag(if (route == Route.Tabs) "tabs" else "page")) }
            }
        }
        rule.runOnUiThread { state.push(Route.Calendar) }
        rule.mainClock.advanceTimeBy(2000)

        rule.runOnUiThread { state.pop() }
        rule.mainClock.advanceTimeByFrame()
        rule.mainClock.advanceTimeByFrame()
        assertEquals("the page should still be leaving", 1, rule.onAllNodesWithTag("page", useUnmergedTree = true).fetchSemanticsNodes().size)

        rule.mainClock.advanceTimeBy(2000)
        assertEquals("the page should be gone after the close", 0, rule.onAllNodesWithTag("page", useUnmergedTree = true).fetchSemanticsNodes().size)
    }
}
