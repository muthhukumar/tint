package dev.tint.reference

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tint.NoticeHost
import dev.tint.NoticeState
import dev.tint.TintTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The pill notice must stay usable with TalkBack: its words are readable and Undo is a button. */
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
}
