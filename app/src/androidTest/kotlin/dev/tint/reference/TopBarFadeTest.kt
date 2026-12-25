package dev.tint.reference

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tint.Page
import dev.tint.TintConfig
import dev.tint.TintTheme
import dev.tint.TopBarStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * With the Fade bar, a page whose title is always shown (chat, search) had the top of its content dimmed
 * before anything had scrolled. The fade may only show once content is under the bar.
 */
@RunWith(AndroidJUnit4::class)
class TopBarFadeTest {
    @get:Rule val rule = createComposeRule()

    @Test fun aBarThatAlwaysShowsItsTitleDimsOnlyScrolledContent() {
        rule.setContent {
            TintTheme(TintConfig(topBar = TopBarStyle.Fade)) {
                Page(title = "Chat", onBack = {}, showLargeTitle = false, alwaysCollapsed = true) {
                    item { Box(Modifier.fillMaxWidth().height(3000.dp).background(Color.White).testTag("content")) }
                }
            }
        }
        rule.waitForIdle()
        val content = rule.onNodeWithTag("content").fetchSemanticsNode().boundsInRoot
        val x = content.center.x.toInt()
        val y = content.top.toInt() + 2
        fun justBelowTheBar() = rule.onRoot().captureToImage().toPixelMap()[x, y]

        assertEquals("content at rest", Color.White, justBelowTheBar())

        rule.onNode(hasScrollAction()).performTouchInput { swipeUp(startY = centerY, endY = centerY - 200f) }
        rule.waitForIdle()
        assertTrue("content under the bar should fade, was ${justBelowTheBar()}", justBelowTheBar().red < .5f)
    }
}
