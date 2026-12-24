package dev.tint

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

/** The header while selecting: close, how many are chosen, and All or None. */
@Composable
fun SelectionHeader(count: Int, total: Int, onClose: () -> Unit, onSelectAll: () -> Unit, onSelectNone: () -> Unit, modifier: Modifier = Modifier) {
    val c = Tint.colors
    Row(
        modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(18.dp)).background(lerp(c.surface, c.accent, .14f)).padding(end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(Icons.Close, "Stop selecting", onClose)
        RollingText(if (count == 0) "Select items" else "$count selected", style = Tint.type.rowStrong, modifier = Modifier.weight(1f))
        val all = count == total && total > 0
        TextButton(if (all) "None" else "All", if (all) onSelectNone else onSelectAll, color = c.ink)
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
 * A short list you reorder by dragging a handle (picked: Handle). [row] gets the item, its index
 * and the handle modifier to put on a grip icon. The handle also offers "Move up" and "Move down"
 * to TalkBack and Switch Access. For long lists, use a lazy list with its own drag support.
 */
@Composable
fun <T> ReorderColumn(
    items: List<T>,
    key: (T) -> Any,
    onMove: (from: Int, to: Int) -> Unit,
    modifier: Modifier = Modifier,
    gap: Dp = 3.dp,
    row: @Composable (item: T, index: Int, handle: Modifier) -> Unit,
) {
    val gapPx = with(LocalDensity.current) { gap.toPx() }
    val heights = remember { mutableStateMapOf<Any, Float>() }
    var dragging by remember { mutableStateOf<Any?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    val settle = remember { HashMap<Any, Animatable<Float, *>>() }
    val scope = rememberCoroutineScope()
    val drop = Tint.motion.page<Float>()
    val keys = items.map(key)
    val from = dragging?.let { keys.indexOf(it) } ?: -1
    val hs = keys.map { heights[it] ?: 0f }
    val target = if (from >= 0) reorderTarget(from, dragY, hs, gapPx) else -1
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
                val handle = Modifier
                    .semantics {
                        contentDescription = "Reorder"
                        customActions = listOfNotNull(
                            if (i > 0) CustomAccessibilityAction("Move up") { onMove(i, i - 1); true } else null,
                            if (i < items.lastIndex) CustomAccessibilityAction("Move down") { onMove(i, i + 1); true } else null,
                        )
                    }
                    .pointerInput(k) {
                        detectDragGestures(
                            onDragStart = { dragging = k; dragY = 0f },
                            onDrag = { change, amount -> change.consume(); dragY += amount.y },
                            onDragEnd = {
                                val f = keys.indexOf(k)
                                val t = reorderTarget(f, dragY, keys.map { heights[it] ?: 0f }, gapPx)
                                // What is left of the drag once the row takes its new place, so it settles instead of jumping.
                                val passed = if (t > f) (f + 1..t).sumOf { (heights[keys[it]] ?: 0f).toDouble() + gapPx } else -(t until f).sumOf { (heights[keys[it]] ?: 0f).toDouble() + gapPx }
                                val rest = dragY - passed.toFloat()
                                dragging = null; dragY = 0f
                                if (t != f) onMove(f, t)
                                val a = Animatable(rest)
                                settle[k] = a
                                scope.launch { a.animateTo(0f, drop); settle.remove(k) }
                            },
                            onDragCancel = { dragging = null; dragY = 0f },
                        )
                    }
                Box(
                    Modifier
                        .zIndex(if (isDragged || settle.containsKey(k)) 1f else 0f)
                        .onSizeChanged { heights[k] = it.height.toFloat() }
                        .graphicsLayer {
                            translationY = if (isDragged) dragY else shown + (settle[k]?.value ?: 0f)
                            val s = 1f + .03f * lift
                            scaleX = s; scaleY = s
                            shadowElevation = 14.dp.toPx() * lift
                            shape = RoundedCornerShape(16.dp)
                        },
                ) { row(item, i, handle) }
            }
        }
    }
}

/** Moves the item at [from] to [to] in a copy of the list. */
fun <T> List<T>.moved(from: Int, to: Int): List<T> = toMutableList().also { it.add(to, it.removeAt(from)) }
