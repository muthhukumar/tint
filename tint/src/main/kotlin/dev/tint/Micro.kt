package dev.tint

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.IntSize
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/* Small motions shared by components and screens. All of them follow the user's motion style. */

/**
 * Fades and lifts content into place the first time it is shown. [index] staggers siblings.
 * The "already shown" flag is saveable, so items scrolled back into a lazy list, or a page
 * returned to, don't animate again.
 */
@Composable
fun Modifier.appear(index: Int = 0): Modifier {
    val shown = rememberSaveable { mutableStateOf(false) }
    val a = remember { Animatable(if (shown.value) 1f else 0f) }
    val spec = Tint.motion.page<Float>()
    LaunchedEffect(Unit) {
        if (shown.value) return@LaunchedEffect
        delay(index.coerceIn(0, 8) * 45L)
        a.animateTo(1f, spec)
        shown.value = true
    }
    return graphicsLayer {
        alpha = a.value
        translationY = (1f - a.value) * 16.dp.toPx()
    }
}

/**
 * A quick swell and settle each time [trigger] changes while [active] (for example a check
 * being ticked or a dock icon being chosen). Nothing happens on first composition.
 */
@Composable
fun Modifier.popOn(trigger: Any?, active: Boolean = true, amount: Float = .18f): Modifier {
    val scale = remember { Animatable(1f) }
    val last = remember { mutableStateOf(trigger) }
    val settle = Tint.motion.spec<Float>()
    LaunchedEffect(trigger) {
        if (last.value == trigger) return@LaunchedEffect
        last.value = trigger
        if (!active) return@LaunchedEffect
        scale.animateTo(1f + amount, spring(dampingRatio = 1f, stiffness = 1600f))
        scale.animateTo(1f, settle)
    }
    return graphicsLayer { scaleX = scale.value; scaleY = scale.value }
}

/**
 * Text whose digits roll when they change: up when the number grows, down when it shrinks.
 * Letters and spaces stay still. TalkBack reads the whole text once.
 */
@Composable
fun RollingText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Tint.type.body,
    color: Color = LocalContentColor.current,
) {
    val number = leadingNumber(text)
    // Plain holder, not state: the direction is fixed at the moment the number changes.
    val dir = remember { RollDirection(number) }
    if (number != dir.last) { dir.up = (number ?: 0) >= (dir.last ?: 0); dir.last = number }
    val up = dir.up
    val spec = Tint.motion.page<IntOffset>()
    Row(modifier.clearAndSetSemantics { contentDescription = text }) {
        rollingParts(text).forEachIndexed { i, part ->
            if (part.firstOrNull()?.isDigit() != true) {
                Text(part, style = style, color = color, maxLines = 1)
                return@forEachIndexed
            }
            // Keyed by position, so only the digit that changed moves.
            androidx.compose.runtime.key(i) {
                AnimatedContent(
                    targetState = part,
                    transitionSpec = {
                        val d = if (up) 1 else -1
                        (slideInVertically(spec) { it * d } + fadeIn(tween(140))) togetherWith
                            (slideOutVertically(spec) { -it * d } + fadeOut(tween(110))) using SizeTransform(clip = true)
                    },
                    label = "roll",
                ) { Text(it, style = style, color = color, maxLines = 1) }
            }
        }
    }
}

/** Each digit on its own, and runs of anything else together. */
internal fun rollingParts(text: String): List<String> {
    val out = mutableListOf<String>()
    val run = StringBuilder()
    text.forEach { ch ->
        if (ch.isDigit()) {
            if (run.isNotEmpty()) { out += run.toString(); run.clear() }
            out += ch.toString()
        } else run.append(ch)
    }
    if (run.isNotEmpty()) out += run.toString()
    return out
}

internal fun leadingNumber(text: String): Int? =
    Regex("\\d+").find(text)?.value?.toIntOrNull()

private class RollDirection(var last: Int?, var up: Boolean = true)

/* ---------------- lists that animate their changes ---------------- */

/**
 * The order to draw an animated list in: [now] in its own order, with items that have just left
 * kept where they were in [shown], so they can shrink out in place instead of vanishing.
 */
internal fun <T> mergeOrder(shown: List<T>, now: List<T>): List<T> {
    val nowSet = now.toHashSet()
    val out = now.toMutableList()
    var prev: T? = null
    for (k in shown) {
        if (k in nowSet) { prev = k; continue }
        val at = if (prev == null) 0 else out.indexOf(prev) + 1
        out.add(at, k)
        prev = k
    }
    return out
}

/** One item of [rememberAnimatedEntries]: draw it inside `AnimatedVisibility(entry.visibility)`. */
@Stable
class AnimatedEntry<T> internal constructor(val item: T, visible: Boolean) {
    val visibility = MutableTransitionState(visible).apply { targetState = true }
    internal val gone: Boolean get() = !visibility.targetState && !visibility.currentState && visibility.isIdle
}

private class EntriesHolder<T> { var entries: List<AnimatedEntry<T>> = emptyList(); var started = false }

/**
 * Tracks [items] so that added ones can grow in and removed ones shrink out where they were. Items
 * there on first show don't animate. Items must be distinct (use stable keys or values).
 */
@Composable
fun <T> rememberAnimatedEntries(items: List<T>): List<AnimatedEntry<T>> {
    val h = remember { EntriesHolder<T>() }
    val alive = h.entries.filterNot { it.gone }
    val byItem = alive.associateBy { it.item }
    val result = mergeOrder(alive.map { it.item }, items).map { k -> byItem[k] ?: AnimatedEntry(k, visible = !h.started) }
    h.entries = result
    h.started = true
    val nowSet = items.toHashSet()
    SideEffect { result.forEach { it.visibility.targetState = it.item in nowSet } }
    return result
}

/** How an item of an animated row or column grows in: it opens its space, fades and swells. */
@Composable
fun growIn(horizontal: Boolean = false): EnterTransition {
    val size = Tint.motion.page<IntSize>()
    val scale = Tint.motion.page<Float>()
    return fadeIn(tween(140)) + scaleIn(scale, .7f) +
        if (horizontal) expandHorizontally(size, Alignment.Start) else expandVertically(size, Alignment.Top)
}

/** The opposite of [growIn]: the item fades and shrinks, and its space closes. */
@Composable
fun shrinkOut(horizontal: Boolean = false): ExitTransition {
    val size = Tint.motion.page<IntSize>()
    val scale = Tint.motion.page<Float>()
    return fadeOut(tween(120)) + scaleOut(scale, .7f) +
        if (horizontal) shrinkHorizontally(size, Alignment.Start) else shrinkVertically(size, Alignment.Top)
}

/**
 * Switches content by an index (a day, a tab, a step): a higher index slides in from the right and a
 * lower one from the left, with a short fade, on the page spring. The height follows the new content.
 */
@Composable
fun <S : Comparable<S>> SlideBy(target: S, modifier: Modifier = Modifier, label: String = "slideBy", content: @Composable (S) -> Unit) {
    val move = Tint.motion.page<IntOffset>()
    val size = Tint.motion.page<IntSize>()
    AnimatedContent(
        target, modifier,
        transitionSpec = {
            val dir = if (targetState > initialState) 1 else -1
            (slideInHorizontally(move) { dir * it / 3 } + fadeIn(tween(180, 60))) togetherWith
                (slideOutHorizontally(move) { -dir * it / 3 } + fadeOut(tween(120))) using SizeTransform(clip = false) { _, _ -> size }
        },
        label = label,
    ) { content(it) }
}
