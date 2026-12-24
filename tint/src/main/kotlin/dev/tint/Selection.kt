package dev.tint

import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.IntOffset
import androidx.compose.animation.core.tween
import androidx.compose.animation.togetherWith
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch

/* ---------------- selection mode (floating actions, picked 24 December) and the reorder list (handle) ---------------- */

/** Which items are selected, by key. Selection mode is on while anything is selected or [active] was set. */
@Stable
class Selection<K> internal constructor() {
    private val keys = mutableStateMapOf<K, Boolean>()
    var active by mutableStateOf(false)
        private set
    val count: Int get() = keys.size
    val selected: Set<K> get() = keys.keys
    fun isSelected(key: K) = keys[key] == true
    /** Starts selection mode with [key] chosen (a long press on a row). */
    fun start(key: K) { active = true; keys[key] = true }
    fun toggle(key: K) { if (isSelected(key)) keys.remove(key) else keys[key] = true }
    fun selectAll(all: Collection<K>) { all.forEach { keys[it] = true } }
    fun clear() { keys.clear() }
    /** Leaves selection mode. */
    fun end() { keys.clear(); active = false }
}

@Composable
fun <K> rememberSelection(): Selection<K> = remember { Selection() }

data class SelectionAction(val label: String, val icon: TintIcon, val danger: Boolean = false, val onClick: () -> Unit)

/** The round check at the start of a row while selecting. */
@Composable
fun SelectCheck(selected: Boolean, modifier: Modifier = Modifier) {
    val c = Tint.colors
    val bg by animateColorAsState(if (selected) c.accent else Color.Transparent, label = "selBg")
    val s by animateFloatAsState(if (selected) 1f else 0f, Tint.motion.spec(), label = "selTick")
    Box(
        modifier.size(24.dp).clip(CircleShape).background(bg).then(if (selected) Modifier else Modifier.border(1.8.dp, c.ink3, CircleShape)),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Check, tint = c.onAccent, size = 15.dp, modifier = Modifier.graphicsLayer { scaleX = s; scaleY = s }) }
}

/**
 * The header while selecting: close, how many are chosen, and All or None. With [active] false it
 * shows [idle] instead (the screen's usual header); the selection header slides down over it.
 */
@Composable
fun SelectionHeader(
    count: Int,
    total: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onSelectNone: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    idle: @Composable () -> Unit = {},
) {
    val c = Tint.colors
    val page = Tint.motion.page<Float>()
    val move = Tint.motion.page<IntOffset>()
    AnimatedContent(
        active, modifier,
        transitionSpec = {
            if (targetState) (slideInVertically(move) { -it / 2 } + fadeIn(page)) togetherWith fadeOut(tween(120))
            else fadeIn(page) togetherWith (slideOutVertically(move) { -it / 2 } + fadeOut(tween(160)))
        },
        label = "selectionHeader",
    ) { on ->
        // Both states fill the width, so the swap never clips the header from the side.
        if (!on) Box(Modifier.fillMaxWidth()) { idle() } else Row(
            Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(18.dp)).background(lerp(c.surface, c.accent, .14f)).padding(end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(Icons.Close, "Stop selecting", onClose)
            RollingText(if (count == 0) "Select items" else "$count selected", style = Tint.type.rowStrong, modifier = Modifier.weight(1f))
            val all = count == total && total > 0
            TextButton(if (all) "None" else "All", if (all) onSelectNone else onSelectAll, color = c.ink)
        }
    }
}

/**
 * A row that can be selected with a long press. When selecting starts its check grows in from the
 * edge and the text moves over to make room; a chosen row takes a tint. Tap toggles while selecting.
 */
@Composable
fun SelectableRow(
    selecting: Boolean,
    selected: Boolean,
    onLongClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val c = Tint.colors
    val bg by animateColorAsState(if (selected) lerp(c.surface2, c.accent, .14f) else c.surface2, Tint.motion.page(), label = "selRow")
    val enter = growIn(horizontal = true)
    val exit = shrinkOut(horizontal = true)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .semantics { if (selecting) this.selected = selected }
            .pressable(scale = .98f, onLongClick = onLongClick, onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(selecting, enter = enter, exit = exit) { SelectCheck(selected, Modifier.padding(end = 12.dp)) }
        content()
    }
}

/**
 * The actions for the selected items, in a floating capsule at the bottom (picked: Floating).
 * Place it at the bottom of a Box over the list, above the dock; give the list bottom padding.
 */
@Composable
fun SelectionBar(visible: Boolean, actions: List<SelectionAction>, modifier: Modifier = Modifier) {
    val c = Tint.colors
    val page = Tint.motion.page<Float>()
    AnimatedVisibility(
        visible, modifier,
        enter = slideInVertically(Tint.motion.page()) { it } + fadeIn(page) + scaleIn(page, .9f),
        exit = slideOutVertically(Tint.motion.page()) { it } + fadeOut(page) + scaleOut(page, .9f),
    ) {
        Row(
            Modifier
                .shadow(18.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(c.elevated)
                .border(1.dp, c.line, CircleShape)
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            actions.forEach { a -> IconButton(a.icon, a.label, a.onClick, tint = if (a.danger) c.error else c.ink, size = 48.dp) }
        }
    }
}

/**
 * Where a dragged row lands: start at [from], and pass each neighbour once the drag has gone
 * more than half of its height (plus the gap) past it.
 */
fun reorderTarget(from: Int, dragY: Float, heights: List<Float>, gap: Float): Int {
    var t = from
    var left = dragY
    while (left > 0 && t < heights.lastIndex && left > (heights[t + 1] + gap) / 2) { left -= heights[t + 1] + gap; t++ }
    while (left < 0 && t > 0 && -left > (heights[t - 1] + gap) / 2) { left += heights[t - 1] + gap; t-- }
    return t
}

/**
 * How a list is put in order (round 5, 24 December):
 * - [Lift]: press and hold anywhere on a row; it lifts, tilts a little and follows your finger.
 * - [Ranked]: each row shows its place; drag the handle and the numbers roll as rows make room.
 * - [Arrows]: up and down buttons on every row; the rows glide to their new places.
 * In every style TalkBack offers Move up and Move down, and every change glides instead of jumping.
 */
enum class ReorderStyle { Lift, Ranked, Arrows }

/**
 * A list you put in order. [row] draws the row's content; the component draws the row itself and its
 * handle, place number or arrows, by [style].
 */
@Composable
fun <T> ReorderColumn(
    items: List<T>,
    key: (T) -> Any,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    gap: Dp = 4.dp,
    style: ReorderStyle = Tint.config.reorder,
    row: @Composable RowScope.(item: T, index: Int) -> Unit,
) {
    val c = Tint.colors
    val haptic = LocalHapticFeedback.current
    val gapPx = with(LocalDensity.current) { gap.toPx() }
    val heights = remember { mutableStateMapOf<Any, Float>() }
    var dragging by remember { mutableStateOf<Any?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val glide = Tint.motion.page<Float>()
    // Where each row was last laid out, and how far it still has to glide to its new place.
    val lastTop = remember { HashMap<Any, Float>() }
    val offsets = remember { HashMap<Any, Animatable<Float, *>>() }
    val keys = items.map(key)
    // The drag handlers outlive a recomposition (they are keyed on the row), so they read these.
    val latestKeys = rememberUpdatedState(keys)
    val latestMove = rememberUpdatedState(onMove)
    val from = dragging?.let { keys.indexOf(it) } ?: -1
    val hs = keys.map { heights[it] ?: 0f }
    val target = if (from >= 0) reorderTarget(from, dragY, hs, gapPx) else -1
    fun endDrag(k: Any) {
        val keys = latestKeys.value
        val f = keys.indexOf(k)
        val t = reorderTarget(f, dragY, keys.map { heights[it] ?: 0f }, gapPx)
        // Hand the rest of the drag to the glide, so the row settles from under the finger.
        val passed = if (t > f) (f + 1..t).sumOf { (heights[keys[it]] ?: 0f).toDouble() + gapPx } else -(t until f).sumOf { (heights[keys[it]] ?: 0f).toDouble() + gapPx }
        val rest = dragY - passed.toFloat()
        lastTop.remove(k)
        dragging = null; dragY = 0f
        if (t != f) latestMove.value(f, t)
        val a = Animatable(rest).also { offsets[k] = it }
        scope.launch { a.animateTo(0f, glide) }
    }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(gap)) {
        items.forEachIndexed { i, item ->
            val k = keys[i]
            key(k) {
                val isDragged = k == dragging
                val shift = when {
                    from < 0 || isDragged -> 0f
                    i in (from + 1)..target -> -(hs[from] + gapPx)
                    i in target until from -> hs[from] + gapPx
                    else -> 0f
                }
                val shown by animateFloatAsState(shift, if (dragging != null) Tint.motion.page() else snap(), label = "reorder")
                val lift by animateFloatAsState(if (isDragged) 1f else 0f, Tint.motion.page(), label = "lift")
                // The place this row would take if the drag ended now, for the rolling number.
                val place = when { isDragged -> target; shift < 0f -> i - 1; shift > 0f -> i + 1; else -> i }
                val moves = Modifier.semantics {
                    customActions = listOfNotNull(
                        if (i > 0) CustomAccessibilityAction("Move up") { onMove(i, i - 1); true } else null,
                        if (i < items.lastIndex) CustomAccessibilityAction("Move down") { onMove(i, i + 1); true } else null,
                    )
                }
                val drag: suspend PointerInputScope.() -> Unit = {
                    val start = { _: Offset -> dragging = k; dragY = 0f; haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
                    val move = { change: PointerInputChange, amount: Offset -> change.consume(); dragY += amount.y }
                    if (style == ReorderStyle.Lift) detectDragGesturesAfterLongPress(onDragStart = start, onDrag = move, onDragEnd = { endDrag(k) }, onDragCancel = { dragging = null; dragY = 0f })
                    else detectDragGestures(onDragStart = start, onDrag = move, onDragEnd = { endDrag(k) }, onDragCancel = { dragging = null; dragY = 0f })
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragged || offsets[k]?.isRunning == true) 1f else 0f)
                        .onSizeChanged { heights[k] = it.height.toFloat() }
                        .onPlaced { coords ->
                            // A row that changed place without being dragged (arrows, TalkBack) glides from where it was.
                            val y = coords.positionInParent().y
                            val old = lastTop[k]
                            lastTop[k] = y
                            if (old != null && old != y && dragging == null && offsets[k]?.isRunning != true) {
                                val a = Animatable(old - y).also { offsets[k] = it }
                                scope.launch { a.animateTo(0f, glide) }
                            }
                        }
                        .graphicsLayer {
                            translationY = if (isDragged) dragY else shown + (offsets[k]?.value ?: 0f)
                            val s = 1f + (if (style == ReorderStyle.Lift) .04f else .03f) * lift
                            scaleX = s; scaleY = s
                            if (style == ReorderStyle.Lift) rotationZ = -1.2f * lift
                            shadowElevation = 16.dp.toPx() * lift
                            shape = RoundedCornerShape(16.dp)
                        }
                        .then(moves)
                        .then(if (style == ReorderStyle.Lift) Modifier.pointerInput(k, block = drag) else Modifier)
                        .heightIn(min = 54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(lerp(c.surface2, c.elevated, lift))
                        .padding(start = if (style == ReorderStyle.Ranked) 10.dp else 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (style == ReorderStyle.Ranked) Box(
                        Modifier.size(30.dp).clip(CircleShape).background(if (isDragged) c.accent else c.surface3),
                        contentAlignment = Alignment.Center,
                    ) { RollingText("${place + 1}", style = Tint.type.label, color = if (isDragged) c.onAccent else c.ink2) }
                    row(item, i)
                    when (style) {
                        ReorderStyle.Lift -> Icon(Icons.Grip, tint = c.ink3.copy(alpha = .6f), size = 18.dp, modifier = Modifier.padding(end = 12.dp))
                        ReorderStyle.Ranked -> Box(
                            Modifier.size(48.dp).pointerInput(k, block = drag).semantics { contentDescription = "Reorder" },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Grip, tint = c.ink2, size = 20.dp) }
                        ReorderStyle.Arrows -> Row {
                            IconButton(Icons.ChevronDown, "Move up", { onMove(i, i - 1) }, enabled = i > 0, size = 44.dp, modifier = Modifier.graphicsLayer { rotationZ = 180f })
                            IconButton(Icons.ChevronDown, "Move down", { onMove(i, i + 1) }, enabled = i < items.lastIndex, size = 44.dp)
                        }
                    }
                }
            }
        }
    }
}

/** Moves the item at [from] to [to] in a copy of the list. */
fun <T> List<T>.moved(from: Int, to: Int): List<T> = toMutableList().also { it.add(to, it.removeAt(from)) }
