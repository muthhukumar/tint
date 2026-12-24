package dev.tint

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/* ---------------- bottom sheet with stops: Peek, Half and Full (picked 24 December) ---------------- */

enum class SheetStop { Peek, Half, Full }

/** Where a [StopsSheet] is resting. Survives rotation. */
@Stable
class StopsSheetState(initial: SheetStop) {
    var stop by mutableStateOf(initial)
        private set
    internal var velocity = 0f
    fun moveTo(stop: SheetStop) { velocity = 0f; this.stop = stop }
    internal fun settle(stop: SheetStop, velocity: Float) { this.velocity = velocity; this.stop = stop }

    companion object {
        val Saver = Saver<StopsSheetState, Int>({ it.stop.ordinal }, { StopsSheetState(SheetStop.entries[it]) })
    }
}

@Composable
fun rememberStopsSheetState(initial: SheetStop = SheetStop.Peek): StopsSheetState =
    rememberSaveable(saver = StopsSheetState.Saver) { StopsSheetState(initial) }

/**
 * Which stop a sheet whose top is at [y] settles on. [tops] are the stops' top edges, smallest
 * (highest on screen) first. A fling faster than [flingVelocity] goes on to the next stop that way.
 */
fun nearestStop(y: Float, tops: List<Float>, velocity: Float, flingVelocity: Float): Int = when {
    velocity > flingVelocity -> tops.indexOfFirst { it > y + 1f }.takeIf { it >= 0 } ?: tops.lastIndex
    velocity < -flingVelocity -> tops.indexOfLast { it < y - 1f }.takeIf { it >= 0 } ?: 0
    else -> tops.indices.minBy { abs(tops[it] - y) }
}

/**
 * A sheet that rests at Peek, Half or Full. Drag it (or its handle) and it settles on the nearest
 * stop on the page spring, carrying the fling on; the handle also offers Expand and Collapse to
 * TalkBack. Place it last in a full-size Box. Keep the content short: it moves with the sheet and
 * doesn't scroll by itself; for long content use [FullScreenSheet].
 */
@Composable
fun StopsSheet(
    state: StopsSheetState,
    modifier: Modifier = Modifier,
    peekHeight: Dp = 96.dp,
    title: String = "Sheet",
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Tint.colors
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val page = Tint.motion.page<Float>()
    val statusTop = WindowInsets.statusBars.getTop(density)
    BoxWithConstraints(modifier.fillMaxSize()) {
        val h = with(density) { maxHeight.toPx() }
        // Top edge of the sheet at each stop, highest first: Full, Half, Peek.
        val tops = listOf(statusTop + with(density) { 12.dp.toPx() }, h * .5f, h - with(density) { peekHeight.toPx() })
        fun topOf(s: SheetStop) = tops[2 - s.ordinal]
        val offset = remember { Animatable(topOf(state.stop)) }
        LaunchedEffect(state.stop, h) {
            offset.updateBounds(tops[0], tops[2])
            offset.animateTo(topOf(state.stop), page, initialVelocity = state.velocity)
        }
        val drag = rememberDraggableState { d -> scope.launch { offset.snapTo(offset.value + d) } }
        val shape = Tint.shapes.sheet
        Column(
            Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = offset.value }
                .shadow(20.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(shape)
                .background(c.sheet)
                .border(1.dp, c.line, shape)
                .draggable(drag, Orientation.Vertical, onDragStopped = { v ->
                    val i = nearestStop(offset.value, tops, v, with(density) { 600.dp.toPx() })
                    state.settle(SheetStop.entries[2 - i], v)
                }),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .semantics {
                        role = Role.Button
                        contentDescription = "$title, drag to resize"
                        stateDescription = state.stop.name
                        customActions = listOfNotNull(
                            if (state.stop != SheetStop.Full) CustomAccessibilityAction("Expand") { state.moveTo(SheetStop.entries[state.stop.ordinal + 1]); true } else null,
                            if (state.stop != SheetStop.Peek) CustomAccessibilityAction("Collapse") { state.moveTo(SheetStop.entries[state.stop.ordinal - 1]); true } else null,
                        )
                    }
                    .pressable(scale = 1f, role = null) { state.moveTo(SheetStop.entries[(state.stop.ordinal + 1) % 3]) },
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(36.dp, 4.dp).clip(CircleShape).background(c.line2)) }
            Column(Modifier.padding(horizontal = 16.dp), content = content)
        }
    }
}
