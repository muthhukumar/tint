package dev.tint.reference

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tint.Blank
import dev.tint.Button
import dev.tint.Dock
import dev.tint.DockItem
import dev.tint.DockWork
import dev.tint.Icons
import dev.tint.MarkScene
import dev.tint.Stage
import dev.tint.StopScene
import dev.tint.Text
import dev.tint.TintTheme
import dev.tint.WorkState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Round 7: finished work leaves the dock by itself, failed work stays, gaps say what they wait for, a stage keeps its size. */
@RunWith(AndroidJUnit4::class)
class ShowTheWorkTest {
    @get:Rule val rule = createComposeRule()

    private fun job(name: String, state: WorkState, step: String) = DockWork(name, name, 150f, state, step)

    @Test fun aFinishedJobTicksAndLeavesWhileAFailedOneStays() {
        var work by mutableStateOf(listOf(job("Seal", WorkState.Failed, "Stopped"), job("Tint", WorkState.Working, "Installing")))
        var opened = 0
        rule.mainClock.autoAdvance = false
        rule.setContent {
            TintTheme { Box(Modifier.width(393.dp)) { Dock(listOf(DockItem(Icons.Home, "Home"), DockItem(Icons.Download, "Queue")), 0, {}, {}, work = work, onWork = { opened++ }) } }
        }
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithContentDescription("Seal: Stopped. Tint: Installing").performClick()
        assertEquals(1, opened)
        work = listOf(work[0], job("Tint", WorkState.Done, "Updated"))
        rule.mainClock.advanceTimeBy(500)
        rule.onNodeWithContentDescription("Seal: Stopped. Tint: Updated").assertExists()
        rule.mainClock.advanceTimeBy(1500)
        rule.onNodeWithContentDescription("Seal: Stopped").assertExists()
        // The same app updating again later is new work, tick and all.
        work = listOf(work[0], job("Tint", WorkState.Working, "Downloading"))
        rule.mainClock.advanceTimeBy(500)
        work = listOf(work[0], job("Tint", WorkState.Done, "Updated"))
        rule.mainClock.advanceTimeBy(300)
        rule.onNodeWithContentDescription("Seal: Stopped. Tint: Updated").assertExists()
    }

    @Test fun aDockFullOfWorkFitsASmallPhone() {
        val work = List(12) { job("App $it", if (it == 0) WorkState.Working else WorkState.Waiting, "Checking") }
        rule.setContent {
            TintTheme { Box(Modifier.width(320.dp)) { Dock(List(3) { DockItem(Icons.Home, "Tab $it") }, 0, {}, {}, Modifier.testTag("dock"), work = work) } }
        }
        rule.waitForIdle()
        val dock = rule.onNodeWithTag("dock").fetchSemanticsNode().boundsInRoot
        val plus = rule.onNodeWithContentDescription("Create").fetchSemanticsNode().boundsInRoot
        val px = rule.density.run { 320.dp.toPx() }
        assertTrue("dock is ${dock.width} of $px px", dock.width <= px - rule.density.run { 24.dp.toPx() } + 1)
        assertEquals("the plus keeps its size", rule.density.run { 58.dp.toPx() }, plus.width, 1f)
    }

    @Test fun aGapSaysWhatItWaitsForThenShowsIt() {
        var tag by mutableStateOf<String?>(null)
        rule.mainClock.autoAdvance = false
        rule.setContent { TintTheme { Blank(tag, "its latest release") { Text("Latest $it") } } }
        rule.onNodeWithContentDescription("Waiting for its latest release").assertIsDisplayed()
        tag = "v2"
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText("Latest v2").assertIsDisplayed()
        rule.onNodeWithContentDescription("Waiting for its latest release").assertDoesNotExist()
    }

    @Test fun stopButtonsStackWhenTheirWordsDoNotFit() {
        var width by mutableStateOf(360.dp)
        rule.setContent { TintTheme { Box(Modifier.width(width)) { StopScene("Stopped", "Because", "Change filter", {}, other = "Not now") } } }
        fun top(text: String) = rule.onNodeWithText(text).fetchSemanticsNode().boundsInRoot.top
        assertEquals("side by side", top("Change filter"), top("Not now"), 1f)
        width = 220.dp
        rule.waitForIdle()
        assertTrue("stacked", top("Not now") > top("Change filter") + rule.density.run { 48.dp.toPx() })
    }

    @Test fun aStageKeepsItsSizeAndItsRestingButtonsCannotBePressed() {
        var scene by mutableStateOf<String?>(null)
        var pressed = 0
        rule.setContent {
            TintTheme {
                Box(Modifier.width(320.dp).testTag("card")) {
                    Stage(scene, sceneKey = { it }, rest = { Box(Modifier.fillMaxWidth().height(140.dp)) { Button("Update", { pressed++ }, Modifier.fillMaxWidth().height(140.dp)) } }) {
                        MarkScene(it, "No tap needed") {}
                    }
                }
            }
        }
        rule.onNodeWithText("Update").performClick()
        assertEquals(1, pressed)
        scene = "Installing"
        rule.waitForIdle()
        rule.onNodeWithText("Installing", substring = true).assertIsDisplayed()
        rule.onNodeWithTag("card").assertHeightIsEqualTo(140.dp).performTouchInput { click() }
        rule.waitForIdle()
        assertEquals("a tap went through the scene", 1, pressed)
        scene = null
        rule.waitForIdle()
        rule.onNodeWithText("Update").performClick()
        assertEquals(2, pressed)
    }
}
