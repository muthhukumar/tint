package dev.tint

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.Stable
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
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * The pages an app has open, bottom first. The first page (usually the tabs) is never popped.
 * Show it with [StackHost].
 */
@Stable
class PageStack<R : Any>(start: R) {
    /** A page in the stack. [origin] names the card it grew out of (see [MorphOrigins]), if any. */
    class Entry<R>(val id: Long, val route: R, val origin: String? = null)

    private var seq = 0L
    val entries: SnapshotStateList<Entry<R>> = mutableStateListOf(Entry(seq++, start))
    /** Cards and rows that pages grow out of. */
    val origins = MorphOrigins()
    val top: R get() = entries.last().route
    val canPop: Boolean get() = entries.size > 1

    /** Opens [route] on top; with an [origin] it grows out of that card (see [Modifier.morphOrigin]). */
    fun push(route: R, origin: String? = null) { entries.add(Entry(seq++, route, origin)) }

    /**
     * Closes the top page with its animation ([StackHost] sets [animatedPop]). Back arrows call
     * this; removing the page directly would skip the close, so every close style would look alike.
     */
    fun pop() { animatedPop?.invoke() ?: removeTop() }

    /**
     * Back to the first page, for example to show another tab: the pages between are dropped at once
     * and the top one closes with its animation, revealing the first page.
     */
    fun popToRoot() {
        while (entries.size > 2) entries.removeAt(entries.lastIndex - 1)
        pop()
    }

    internal var animatedPop: (() -> Unit)? = null
    internal fun removeTop() { if (entries.size > 1) entries.removeAt(entries.lastIndex) }
}

/**
 * Shows a [PageStack] with the "slide over" motion: a new page slides in from the right while the page
 * under it drifts left and dims. Predictive back shrinks the top page with the gesture and
 * reveals the page below; letting go finishes the pop, cancelling springs it back.
 *
 * A page pushed with an origin (a card or row, see [MorphOrigins]) grows out of that
 * card instead. How it closes follows [MorphClose]: Melt shrinks back into the card (predictive
 * back starts that with the gesture), Settle sinks and fades in place, Slide leaves like any page; the
 * last two make the card swell once. If the card is no longer on screen, the page slides out as usual.
 */
@Composable
fun <R : Any> StackHost(state: PageStack<R>, modifier: Modifier = Modifier, content: @Composable (R) -> Unit) {
    val holder = rememberSaveableStateHolder()
    val motion = Tint.motion
    val close = Tint.config.morphClose
    val scope = rememberCoroutineScope()
    // How far each entry has entered: 0 = off screen right, 1 = in place. A plain map: each
    // Animatable's value is state already, and the map is filled during composition (below).
    val enter = remember { HashMap<Long, Animatable<Float, AnimationVector1D>>() }
    var leaving by remember { mutableStateOf<PageStack.Entry<R>?>(null) }
    var back by remember { mutableFloatStateOf(0f) }
    var backEdgeLeft by remember { mutableStateOf(true) }

    val entries = state.entries.toList()
    val top = entries.last()

    // Created while composing, not in the effect: otherwise the first frame after a push has no
    // entry yet, draws the new page fully in place, then snaps it off screen (the flicker).
    val topEnter = enter.getOrPut(top.id) { Animatable(if (entries.size == 1) 1f else 0f) }
    LaunchedEffect(top.id) { topEnter.animateTo(1f, motion.page()) }

    fun popAnimated(from: Float) {
        if (state.entries.size < 2) return
        val e = state.entries.last()
        leaving = e
        state.removeTop()
        scope.launch {
            val a = enter.getOrPut(e.id) { Animatable(from) }
            a.snapTo(from)
            // Settle and Slide: the card swells once as the page has nearly cleared it.
            var told = e.origin == null || close == MorphClose.Melt
            a.animateTo(0f, motion.page()) {
                if (!told && value < .35f) { told = true; e.origin?.let { state.origins.markReturned(it) } }
            }
            enter.remove(e.id)
            holder.removeState(e.id)
            if (leaving?.id == e.id) leaving = null
            back = 0f
        }
    }

    // Back arrows (PageStack.pop()) close with the same animation as the system Back. Set on every
    // composition, so the close style is always the current one.
    SideEffect { state.animatedPop = { popAnimated(1f) } }
    DisposableEffect(state) { onDispose { state.animatedPop = null } }

    PredictiveBackHandler(enabled = entries.size > 1) { events ->
        try {
            events.collect { ev: BackEventCompat ->
                back = ev.progress
                backEdgeLeft = ev.swipeEdge == BackEventCompat.EDGE_LEFT
            }
            popAnimated(if (state.entries.last().origin != null && close == MorphClose.Melt) 1f - MorphBack * back else 1f)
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
    BoxWithConstraints(modifier.fillMaxSize().onGloballyPositioned { host = it.positionInWindow() }) {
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
                val found = if (moving) e.origin?.let { state.origins[it] } else null
                val closing = isLeaving || (isTop && leaving == null && back > 0f)
                // Opening always grows out of the card; closing does so only in the Melt style.
                val origin = if (closing && close != MorphClose.Melt) null else found
                val melting = origin != null && closing
                val settling = isLeaving && found != null && close == MorphClose.Settle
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
                            if (settling) {
                                // Sink back from wherever the back gesture left it, and fade.
                                // It fades over the first 70% of the way, long enough to see it sink, short
                                // enough that the two pages are never both readable for long.
                                val s = (1f - .1f * back) * (.86f + .14f * progress)
                                scaleX = s; scaleY = s
                                translationX = (if (backEdgeLeft) 1f else -1f) * back * 24.dp.toPx() * progress
                                alpha = ((progress - .3f) / .7f).coerceIn(0f, 1f)
                                shape = RoundedCornerShape(34.dp * (1f - progress * (1f - back)))
                                clip = true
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
                    if (origin != null) Box(
                        Modifier.fillMaxSize()
                            .graphicsLayer { alpha = if (melting) meltSurfaceAlpha(shown) else 1f }
                            .background(lerp(c.surface, c.bg, shown.coerceIn(0f, 1f))),
                    )
                    Box(Modifier.fillMaxSize().graphicsLayer { alpha = if (origin == null) 1f else if (melting) meltContentAlpha(shown) else morphContentAlpha(shown) }) {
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
