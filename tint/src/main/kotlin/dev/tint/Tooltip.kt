package dev.tint

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/* ---------------- tooltip: a card with a title, a line of help and Got it (picked 24 December) ---------------- */

/** Centres the tip on the anchor, below it or above when there isn't room, inside the window. */
internal fun placeTooltip(a: IntRect, window: IntSize, tip: IntSize, gap: Int, margin: Int, top: Int, bottom: Int): MenuPlacement {
    val x = ((a.left + a.right) / 2 - tip.width / 2).coerceIn(margin, (window.width - tip.width - margin).coerceAtLeast(margin))
    val minY = top + margin
    val maxY = (window.height - bottom - tip.height - margin).coerceAtLeast(minY)
    val below = a.bottom + gap
    val above = a.top - gap - tip.height
    val down = below <= maxY || above < minY
    val y = (if (down) below else above).coerceIn(minY, maxY)
    val pivotX = if (tip.width == 0) .5f else (((a.left + a.right) / 2f - x) / tip.width).coerceIn(.1f, .9f)
    return MenuPlacement(x, y, pivotX, if (down) 0f else 1f)
}

/**
 * A first-run tip pointing at [anchor] (window bounds, from [rememberMenuAnchor]): a small card with
 * a [title], one line of [text] and Got it. It settles in without overshoot and TalkBack reads it
 * as it appears. Show one tip at a time, once.
 */
@Composable
fun TooltipCard(visible: Boolean, anchor: IntRect?, title: String, text: String, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val progress = remember { Animatable(0f) }
    var mounted by remember { mutableStateOf(false) }
    val settle = Tint.motion.page<Float>()
    LaunchedEffect(visible) {
        if (visible) { mounted = true; progress.animateTo(1f, settle) }
        else if (mounted) { progress.animateTo(0f, tween(140)); mounted = false }
    }
    if ((!visible && !mounted) || anchor == null) return
    val c = Tint.colors
    val density = LocalDensity.current
    val room = with(density) { 16.dp.roundToPx() }
    val top = WindowInsets.statusBars.getTop(density)
    val bottom = WindowInsets.navigationBars.getBottom(density)
    var placed by remember { mutableStateOf(MenuPlacement(0, 0, .5f, 0f)) }
    val provider = remember(anchor, room, top, bottom) {
        object : PopupPositionProvider {
            override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
                val p = placeTooltip(anchor, windowSize, IntSize(popupContentSize.width - 2 * room, popupContentSize.height - 2 * room), with(density) { 10.dp.roundToPx() }, with(density) { 12.dp.roundToPx() }, top, bottom)
                placed = p
                return IntOffset(p.x - room, p.y - room)
            }
        }
    }
    val shape = RoundedCornerShape(18.dp)
    var width by remember { mutableStateOf(0) }
    Popup(popupPositionProvider = provider, onDismissRequest = onDismiss, properties = PopupProperties(focusable = false)) {
        Box(Modifier.padding(with(density) { room.toDp() })) {
            Box(
                modifier
                    .onSizeChanged { width = it.width }
                    .graphicsLayer {
                        val p = progress.value
                        transformOrigin = TransformOrigin(placed.pivotX, placed.pivotY)
                        scaleX = .9f + .1f * p; scaleY = .9f + .1f * p; alpha = p
                        translationY = (1f - p) * 6.dp.toPx() * (if (placed.pivotY == 0f) -1f else 1f)
                    },
            ) {
                // The arrow: a small turned square in the card's colour, under the card's edge.
                val arrowX = with(density) { (placed.pivotX * width).toDp() - 6.dp }
                Box(
                    Modifier
                        .align(if (placed.pivotY == 0f) Alignment.TopStart else Alignment.BottomStart)
                        .offset(x = arrowX, y = if (placed.pivotY == 0f) (-5).dp else 5.dp)
                        .size(12.dp)
                        .graphicsLayer { rotationZ = 45f }
                        .background(c.elevated),
                )
                Column(
                    Modifier
                        .width(240.dp)
                        .shadow(18.dp, shape, ambientColor = Color.Black, spotColor = Color.Black)
                        .clip(shape)
                        .background(c.elevated)
                        .border(1.dp, c.line, shape)
                        .semantics { paneTitle = title; liveRegion = LiveRegionMode.Polite }
                        .padding(start = 16.dp, end = 6.dp, top = 14.dp, bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(title, style = Tint.type.rowStrong, modifier = Modifier.padding(end = 10.dp))
                    Text(text, style = Tint.type.caption, color = c.ink2, modifier = Modifier.padding(end = 10.dp))
                    TextButton("Got it", onDismiss, Modifier.align(Alignment.End))
                }
            }
        }
    }
}
