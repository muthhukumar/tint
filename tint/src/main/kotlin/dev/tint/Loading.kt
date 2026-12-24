package dev.tint

import android.os.Build
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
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
 * The picked skeleton (Blur): the real layout is drawn blurred and gently pulsing until [loading]
 * turns false, then it sharpens into place. TalkBack hears "Loading" instead of the half-ready
 * content. On Android 11 and older, where blur isn't available, the content fades instead.
 */
@Composable
fun SkeletonBlur(loading: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val page = Tint.motion.page<Float>()
    val blur by animateDpAsState(if (loading) 7.dp else 0.dp, Tint.motion.page(), label = "skBlur")
    val shown by animateFloatAsState(if (loading) 0f else 1f, page, label = "skShown")
    val t = rememberInfiniteTransition(label = "skPulse")
    val pulse by t.animateFloat(.6f, .35f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "pulse")
    Box(
        modifier
            .then(if (loading) Modifier.clearAndSetSemantics { contentDescription = "Loading" } else Modifier)
            .graphicsLayer { alpha = pulse + (1f - pulse) * shown }
            .then(if (Build.VERSION.SDK_INT >= 31) Modifier.blur(blur) else Modifier),
    ) { content() }
}
