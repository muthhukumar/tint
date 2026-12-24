package dev.tint

import androidx.compose.animation.AnimatedContent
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
