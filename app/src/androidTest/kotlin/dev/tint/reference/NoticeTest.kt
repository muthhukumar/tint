package dev.tint.reference

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tint.NoticeHost
import dev.tint.NoticeState
import dev.tint.TintTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The pill notice must stay usable: its words are readable, Undo is a button, and a swipe sends it away. */
@RunWith(AndroidJUnit4::class)
class NoticeTest {
    @get:Rule val rule = createComposeRule()

    @Test fun undoIsItsOwnButtonAndWorks() {
        val notices = NoticeState()
        var undone = false
        rule.setContent { TintTheme { Box(Modifier.fillMaxSize()) { NoticeHost(notices) } } }
        rule.runOnUiThread { notices.show("All read", "2 messages") { undone = true } }
        rule.onNodeWithText("All read", substring = true).assertExists()
        rule.onNodeWithText("Undo").assertHasClickAction().performClick()
        rule.waitForIdle()
        assertTrue(undone)
    }

    @Test fun swipingSidewaysSendsItAwayAtOnce() {
        val notices = NoticeState()
        rule.mainClock.autoAdvance = false
        rule.setContent { TintTheme { Box(Modifier.fillMaxSize()) { NoticeHost(notices) } } }
        rule.runOnUiThread { notices.show("Archived", "Rent") { } }
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText("Archived", substring = true).performTouchInput { swipeLeft(startX = centerX, endX = left - width, durationMillis = 200) }
        rule.mainClock.advanceTimeBy(800) // far less than the 4.5 s it would stay with Undo
        assertNull(notices.current)
    }

    @Test fun aShortNudgeKeepsIt() {
        val notices = NoticeState()
        rule.mainClock.autoAdvance = false
        rule.setContent { TintTheme { Box(Modifier.fillMaxSize()) { NoticeHost(notices) } } }
        rule.runOnUiThread { notices.show("Archived", "Rent") { } }
        rule.mainClock.advanceTimeBy(600)
        rule.onNodeWithText("Archived", substring = true).performTouchInput { swipeRight(startX = centerX, endX = centerX + width * .1f, durationMillis = 600) }
        rule.mainClock.advanceTimeBy(800)
        assertEquals("Archived", notices.current?.title)
    }
}
