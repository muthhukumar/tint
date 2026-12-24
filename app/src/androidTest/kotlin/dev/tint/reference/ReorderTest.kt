package dev.tint.reference

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tint.ReorderColumn
import dev.tint.ReorderStyle
import dev.tint.Text
import dev.tint.TintTheme
import dev.tint.moved
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Dragging a Ranked handle inside a scrolling page moves the row, every time, and leaves the page still. */
@RunWith(AndroidJUnit4::class)
class ReorderTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private var rows by mutableStateOf(listOf("A", "B", "C", "D", "E"))
    private lateinit var list: LazyListState

    private fun setUp() {
        rule.setContent {
            TintTheme {
                list = rememberLazyListState(initialFirstVisibleItemIndex = 1, initialFirstVisibleItemScrollOffset = 40)
                LazyColumn(Modifier.fillMaxSize(), state = list) {
                    item { Spacer(Modifier.height(600.dp)) }
                    item { Spacer(Modifier.height(40.dp)) }
                    item {
                        ReorderColumn(rows, { it }, { f, t -> rows = rows.moved(f, t) }, style = ReorderStyle.Ranked) { t, _ -> Text(t) }
                    }
                    item { Spacer(Modifier.height(1200.dp)) }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun dragHandle(index: Int, dy: Float) {
        rule.onAllNodesWithContentDescription("Reorder")[index].performTouchInput {
            down(center)
            repeat(12) { moveBy(Offset(0f, dy / 12)) }
            up()
        }
        rule.waitForIdle()
    }

    @Test fun handleMovesRowsAndPageStaysPut() {
        setUp()
        val index = list.firstVisibleItemIndex
        val offset = list.firstVisibleItemScrollOffset
        val row = with(rule.density) { 58.dp.toPx() } // a 54 dp row and the 4 dp gap
        dragHandle(0, row * 2.2f)
        assertEquals(listOf("B", "C", "A", "D", "E"), rows)
        assertEquals("the page scrolled during the drag", index to offset, list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset)
        // A second drag, after the list has changed, must use the new order.
        dragHandle(2, -row * 2.2f)
        assertEquals(listOf("A", "B", "C", "D", "E"), rows)
        assertEquals("the page scrolled during the drag", index to offset, list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset)
    }
}
