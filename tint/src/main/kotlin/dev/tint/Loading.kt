package dev.tint

import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.offset
import androidx.compose.ui.layout.layout
import kotlin.math.sin
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Alignment
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/* ---------------- loading: a short bar sliding along a track (picked 24 December), and the blur skeleton ---------------- */

/**
 * The loading indicator: a short bar that slides along a rounded track. Give it a width; it is
 * 4dp tall. TalkBack reads it as "Loading" (an indeterminate progress bar).
 */
@Composable
fun LoadingBar(modifier: Modifier = Modifier, color: Color = Tint.colors.ink, height: Dp = 4.dp) {
    val t = rememberInfiniteTransition(label = "loadingBar")
    val x by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "x")
    Canvas(
        modifier
            .height(height)
            .semantics { contentDescription = "Loading"; progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate },
    ) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(color.copy(alpha = .22f), cornerRadius = r)
        val w = size.width * .4f
        // Eased so the bar speeds up in the middle and slows at the ends, then wraps round.
        val e = x * x * (3f - 2f * x)
        val left = -w + (size.width + w) * e
        val l = left.coerceAtLeast(0f)
        val rgt = (left + w).coerceAtMost(size.width)
        if (rgt > l) drawRoundRect(color, Offset(l, 0f), Size(rgt - l, size.height), r)
    }
}

/**
 * How content shows that it's loading (round 5, 24 December; the plain blurred content looked broken).
 * All three keep the blur idea but blur a placeholder, never the real text:
 * - [Frost] (picked, then reworked 24 December): Glow's colour without its pulsing. A blurred placeholder in the
 *   user's hue, with one soft sheen sweeping across it; when ready the frost wipes away from the top.
 * - [Focus]: crisp placeholder bars breathe; the content then pulls into focus from a blur, row by row.
 * - [Glow]: the placeholder is soft, coloured glows that drift; the content resolves out of them.
 */
enum class SkeletonStyle { Frost, Focus, Glow }

/** A neutral placeholder: [count] rows of a round picture and two lines. */
@Composable
fun SkeletonRows(count: Int = 3, modifier: Modifier = Modifier, picture: Boolean = true) {
    val c = Tint.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(count) { i ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (picture) Box(Modifier.size(42.dp).clip(CircleShape).background(c.surface3))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.fillMaxWidth(listOf(.62f, .5f, .7f)[i % 3]).height(12.dp).clip(CircleShape).background(c.surface3))
                    Box(Modifier.fillMaxWidth(listOf(.42f, .56f, .34f)[i % 3]).height(10.dp).clip(CircleShape).background(c.surface3))
                }
            }
        }
    }
}

/**
 * Shows [placeholder] while [loading], then [content], in the [style] picked. Content is only composed
 * once loading ends, so it never shows half-filled data. TalkBack hears "Loading" until then.
 */
/** Space a blur gets to fade out in. A layer is drawn only inside its own bounds, so without it blurs stop at a hard edge. */
private val BlurRoom = 28.dp

/** Grows a layer by [pad] on every side for drawing, without taking any more room in the layout. Pair it with `padding(pad)` inside. */
internal fun Modifier.blurRoom(pad: Dp): Modifier = layout { measurable, constraints ->
    val p = pad.roundToPx()
    val placeable = measurable.measure(constraints.offset(2 * p, 2 * p))
    layout((placeable.width - 2 * p).coerceAtLeast(0), (placeable.height - 2 * p).coerceAtLeast(0)) { placeable.place(-p, -p) }
}

@Composable
fun Skeleton(
    loading: Boolean,
    modifier: Modifier = Modifier,
    style: SkeletonStyle = Tint.config.skeleton,
    placeholder: @Composable () -> Unit = { SkeletonRows() },
    content: @Composable () -> Unit,
) {
    val c = Tint.colors
    val spec = Tint.motion.page<Float>()
    // 0 = placeholder, 1 = content. Animated for the hand-over, snapped back when loading starts again.
    val reveal = remember { Animatable(if (loading) 0f else 1f) }
    LaunchedEffect(loading) { if (loading) reveal.snapTo(0f) else reveal.animateTo(1f, if (style == SkeletonStyle.Frost) tween(700, easing = FastOutSlowInEasing) else spec) }
    val r = reveal.value
    val t = rememberInfiniteTransition(label = "skeleton")
    val loop by t.animateFloat(0f, 1f, infiniteRepeatable(tween(if (style == SkeletonStyle.Focus) 1100 else 2200, easing = LinearEasing), if (style == SkeletonStyle.Focus) RepeatMode.Reverse else RepeatMode.Restart), label = "skLoop")
    Box(
        modifier
            .blurRoom(BlurRoom)
            .animateContentSize(Tint.motion.page())
            .padding(BlurRoom)
            .then(if (loading) Modifier.clearAndSetSemantics { contentDescription = "Loading" } else Modifier),
    ) {
        if (r < 1f) Box(
            Modifier
                .blurRoom(BlurRoom)
                .graphicsLayer { alpha = when (style) { SkeletonStyle.Frost -> 1f; else -> 1f - r } }
                .then(
                    if (style == SkeletonStyle.Frost) Modifier.drawWithContent {
                        // The wipe runs over the placeholder itself; the room around it stays open.
                        val p = BlurRoom.toPx()
                        clipRect(top = if (r <= 0f) 0f else p + (size.height - 2 * p) * r) { this@drawWithContent.drawContent() }
                    } else Modifier,
                )
                .padding(BlurRoom),
        ) {
            when (style) {
                SkeletonStyle.Frost -> Box(
                    Modifier
                        .blurRoom(BlurRoom)
                        .blur(7.dp, BlurredEdgeTreatment.Unbounded)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            // Everything below paints only on the placeholder's shapes (SrcAtop), never as a
                            // box of its own, so nothing square shows against the card behind it.
                            // The user's hue and its neighbours, held still.
                            drawRect(
                                Brush.linearGradient(
                                    listOf(c.hue(c.userHue).accent, c.hue(c.userHue + 50f).accent, c.hue(c.userHue - 40f).accent),
                                    start = Offset.Zero, end = Offset(size.width, size.height),
                                ),
                                alpha = if (c.isDark) .5f else .42f, blendMode = BlendMode.SrcAtop,
                            )
                            // Frost: one soft sheen sweeping across, no pulsing.
                            val x = -size.width + loop * size.width * 2.6f
                            val band = Color.White.copy(alpha = if (c.isDark) .16f else .55f)
                            drawRect(
                                Brush.linearGradient(listOf(Color.Transparent, band, Color.Transparent), start = Offset(x, 0f), end = Offset(x + size.width * .6f, size.height)),
                                blendMode = BlendMode.SrcAtop,
                            )
                        }
                        .padding(BlurRoom),
                ) { placeholder() }
                SkeletonStyle.Focus -> Box(Modifier.graphicsLayer { alpha = .55f + .45f * loop }) { placeholder() }
                SkeletonStyle.Glow -> Box(
                    Modifier
                        .blurRoom(BlurRoom)
                        .blur(14.dp, BlurredEdgeTreatment.Unbounded)
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen; scaleX = 1f + .02f * sin(loop * 6.283f); scaleY = scaleX }
                        .drawWithContent {
                            drawContent()
                            // Colour only where the placeholder is: a drifting band of the user's hue and its neighbours.
                            val x = loop * size.width
                            drawRect(
                                Brush.linearGradient(
                                    listOf(c.hue(c.userHue).accent, c.hue(c.userHue + 60f).accent, c.hue(c.userHue - 60f).accent, c.hue(c.userHue).accent),
                                    start = Offset(x - size.width, 0f), end = Offset(x + size.width, size.height),
                                ),
                                alpha = .75f, blendMode = BlendMode.SrcAtop,
                            )
                        }
                        .padding(BlurRoom),
                ) { placeholder() }
            }
        }
        if (!loading || r > 0f) Box(
            Modifier
                .graphicsLayer {
                    when (style) {
                        SkeletonStyle.Frost -> alpha = (r * 1.4f).coerceIn(0f, 1f)
                        SkeletonStyle.Focus -> { alpha = r; val s = .985f + .015f * r; scaleX = s; scaleY = s }
                        SkeletonStyle.Glow -> alpha = r
                    }
                }
                .then(
                    when (style) {
                        SkeletonStyle.Frost -> Modifier.drawWithContent { clipRect(bottom = size.height * r + 1f) { this@drawWithContent.drawContent() } }
                        else -> Modifier.blurRoom(BlurRoom).blur(((1f - r) * if (style == SkeletonStyle.Focus) 16f else 10f).dp, BlurredEdgeTreatment.Unbounded).padding(BlurRoom)
                    },
                ),
        ) { content() }
    }
}
