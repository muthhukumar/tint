package dev.tint

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs

/* ---------------- hold to confirm: the fill grows while the finger stays down ---------------- */

@Composable
fun HoldToConfirm(
    label: String,
    doneLabel: String,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    holdMillis: Int = 1100,
) {
    val c = Tint.colors
    val fill = remember { Animatable(0f) }
    var done by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val scale = remember { Animatable(1f) }
    val shape = Tint.shapes.button
    Box(
        modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer { scaleX = scale.value; scaleY = scale.value }
            .clip(shape)
            .background(c.surface2)
            .semantics {
                contentDescription = if (done) doneLabel else label
                onClick(label = label) { if (!done) { done = true; onConfirm() }; true }
            }
            .pointerInput(done) {
                if (done) return@pointerInput
                detectTapGestures(onPress = {
                    haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                    scope.launch { scale.animateTo(.97f, tween(120)) }
                    val run = scope.launch {
                        fill.animateTo(1f, tween((holdMillis * (1f - fill.value)).toInt(), easing = LinearEasing))
                        done = true
                        haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                        onConfirm()
                    }
                    tryAwaitRelease()
                    scope.launch { scale.animateTo(1f, tween(160)) }
                    if (!done) {
                        run.cancel()
                        scope.launch { fill.animateTo(0f, tween(260)) }
                    }
                })
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(fill.value).background(if (done) c.ok else c.accent))
        val onFill = fill.value > .5f
        Text(
            if (done) doneLabel else label,
            style = Tint.type.button,
            color = if (done) Color.White else if (onFill) c.onAccent else c.ink,
        )
    }
}

/* ---------------- swipe a row left to act on it ---------------- */

@Composable
fun SwipeRow(
    actionLabel: String,
    actionIcon: TintIcon,
    actionColor: Color,
    onSwiped: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    var width by remember { mutableFloatStateOf(1f) }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val motion = Tint.motion
    var armed by remember { mutableStateOf(false) }
    Box(
        modifier
            .onSizeChanged { width = it.width.toFloat() }
            .semantics { customActions = listOf(CustomAccessibilityAction(actionLabel) { onSwiped(); true }) },
    ) {
        Row(
            Modifier.matchParentSize().background(actionColor).padding(horizontal = 22.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val s = if (armed) 1.15f else 1f
            Icon(actionIcon, tint = Color.White, modifier = Modifier.graphicsLayer { scaleX = s; scaleY = s })
            Text("  $actionLabel", style = Tint.type.label, color = Color.White)
        }
        Box(
            Modifier
                .graphicsLayer { translationX = offset.value }
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { d ->
                        scope.launch { offset.snapTo((offset.value + d).coerceIn(-width, 0f)) }
                        val now = abs(offset.value) > width * .4f
                        if (now != armed) { armed = now; haptic.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick) }
                    },
                    onDragStopped = { v ->
                        if (abs(offset.value) > width * .4f || v < -1800f) {
                            offset.animateTo(-width, motion.page())
                            onSwiped()
                            offset.snapTo(0f)
                        } else offset.animateTo(0f, motion.page())
                        armed = false
                    },
                ),
        ) { content() }
    }
}

/** Lets a child reach past its parent's horizontal padding, for edge-to-edge carousels. */
fun Modifier.bleed(horizontal: Dp): Modifier = layout { m, c ->
    val p = horizontal.roundToPx()
    val pl = m.measure(c.copy(minWidth = c.minWidth + 2 * p, maxWidth = c.maxWidth + 2 * p))
    layout(pl.width - 2 * p, pl.height) { pl.place(-p, 0) }
}
