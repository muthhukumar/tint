package dev.tint.reference

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import dev.tint.Tint
import dev.tint.morphFrom
import dev.tint.morphContentAlpha
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Page stack with the "slide over" motion: a new page slides in from the right while the page
 * under it drifts left and dims. Predictive back shrinks the top page with the gesture and
 * reveals the page below; letting go finishes the pop, cancelling springs it back.
 *
 * A page pushed with an origin (a card or row, see [dev.tint.MorphOrigins]) grows out of that
 * card instead, and shrinks back into it when it closes. Predictive back starts the shrink with
 * the gesture. If the card is no longer on screen, the page slides out as usual.
 */
@Composable
fun StackHost(state: AppState, content: @Composable (Route) -> Unit) {
    val holder = rememberSaveableStateHolder()
    val motion = Tint.motion
    val scope = rememberCoroutineScope()
    // How far each entry has entered: 0 = off screen right, 1 = in place. A plain map: each
    // Animatable's value is state already, and the map is filled during composition (below).
    val enter = remember { HashMap<Long, Animatable<Float, AnimationVector1D>>() }
    var leaving by remember { mutableStateOf<Entry?>(null) }
    var back by remember { mutableFloatStateOf(0f) }
    var backEdgeLeft by remember { mutableStateOf(true) }

    val entries = state.stack.toList()
    val top = entries.last()

    // Created while composing, not in the effect: otherwise the first frame after a push has no
    // entry yet, draws the new page fully in place, then snaps it off screen (the flicker).
    val topEnter = enter.getOrPut(top.id) { Animatable(if (entries.size == 1) 1f else 0f) }
    LaunchedEffect(top.id) { topEnter.animateTo(1f, motion.page()) }

    fun popAnimated(from: Float) {
        if (state.stack.size < 2) return
        val e = state.stack.last()
        leaving = e
        state.pop()
        scope.launch {
            val a = enter.getOrPut(e.id) { Animatable(from) }
            a.snapTo(from)
            a.animateTo(0f, motion.page())
            enter.remove(e.id)
            holder.removeState(e.id)
            if (leaving?.id == e.id) leaving = null
            back = 0f
        }
    }

    PredictiveBackHandler(enabled = entries.size > 1) { events ->
        try {
            events.collect { ev: BackEventCompat ->
                back = ev.progress
                backEdgeLeft = ev.swipeEdge == BackEventCompat.EDGE_LEFT
            }
            popAnimated(if (state.stack.last().origin != null) 1f - MorphBack * back else 1f)
        } catch (e: CancellationException) {
            val start = back
            scope.launch {
                Animatable(start).animateTo(0f, motion.page()) { back = value }
            }
            throw e
        }
    }

    val c = Tint.colors
    var host by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { host = it.positionInWindow() }) {
        val w = with(LocalDensity.current) { maxWidth.toPx() }
        // Draw: everything in the stack that is (partly) visible, plus the page that is leaving.
        val drawn = buildList {
            if (entries.size >= 2) add(entries[entries.lastIndex - 1])
            add(top)
            leaving?.let { if (it.id != top.id) add(it) }
        }
        val above = leaving ?: top
        val aboveMorphs = above.origin != null && state.origins[above.origin] != null
        drawn.forEach { e ->
            key(e.id) {
                val isLeaving = e.id == leaving?.id
                val isTop = e.id == top.id && !isLeaving
                val moving = isLeaving || isTop
                val progress = enter[e.id]?.value ?: 1f
                val leavingIn = leaving?.let { enter[it.id]?.value } ?: 0f
                // How far this page is pushed left by the page above it (0..1).
                val covered = when {
                    isLeaving -> 0f
                    isTop -> leavingIn
                    back > 0f -> (enter[top.id]?.value ?: 1f) * (1f - back)
                    else -> enter[top.id]?.value ?: 1f
                }
                val origin = if (moving) e.origin?.let { state.origins[it] } else null
                // During predictive back a morph page starts shrinking towards its card.
                val shown = if (origin != null && isTop && leaving == null) progress * (1f - MorphBack * back) else progress
                val shrink = origin == null && (isLeaving || (isTop && leaving == null)) && back > 0f
                Box(
                    Modifier
                        .fillMaxSize()
                        // Only the top page is reachable by TalkBack.
                        .then(if (isTop) Modifier else Modifier.clearAndSetSemantics {})
                        .graphicsLayer {
                            if (origin != null) {
                                morphFrom(origin, shown, host.x, host.y)
                                return@graphicsLayer
                            }
                            // The page under a morph stays put and only dims.
                            val drift = if (aboveMorphs && !isLeaving) 0f else covered * w * .25f
                            translationX = (if (moving) (1f - progress) * w else 0f) - drift
                            if (shrink) {
                                val s = 1f - .1f * back
                                scaleX = s; scaleY = s
                                translationX += (if (backEdgeLeft) 1f else -1f) * back * 24.dp.toPx()
                                shape = RoundedCornerShape(34.dp * back)
                                clip = true
                            }
                        },
                ) {
                    // The card's surface grows first; the page fades in on top of it. The page keeps the
                    // same parent either way, so it never loses its state when the morph starts or ends.
                    if (origin != null) Box(Modifier.fillMaxSize().background(lerp(c.surface, c.bg, shown.coerceIn(0f, 1f))))
                    Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (origin != null) morphContentAlpha(shown) else 1f }) {
                        holder.SaveableStateProvider(e.id) { content(e.route) }
                    }
                    if (covered > 0f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = covered * .35f }.background(Color.Black))
                }
            }
        }
    }
}

/** How far predictive back shrinks a morph page before you let go (fraction of the morph). */
private const val MorphBack = .3f
