package dev.tint

import androidx.compose.foundation.border
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

/* ---------------- notices (heads-up) ---------------- */

data class Notice(
    val id: Long,
    val title: String,
    val subtitle: String?,
    val hue: Float,
    val icon: TintIcon,
    val undo: (() -> Unit)?,
)

@Stable
class NoticeState {
    var current by mutableStateOf<Notice?>(null)
        private set
    private var seq = 0L

    fun show(title: String, subtitle: String? = null, hue: Float = 265f, icon: TintIcon = Icons.Check, undo: (() -> Unit)? = null) {
        current = Notice(++seq, title, subtitle, hue, icon, undo)
    }

    fun dismiss(id: Long? = null) {
        if (id == null || current?.id == id) current = null
    }
}

internal enum class NoticeSwipe { Up, Sideways }

/**
 * Whether a drag of the notice by ([dx], [dy]) px, let go at ([vx], [vy]) px/s, sends it away: sideways
 * past a third of its [width] or flung sideways, or up past half its [height] or flung up. Anything
 * else springs back.
 */
internal fun noticeSwipe(dx: Float, dy: Float, vx: Float, vy: Float, width: Float, height: Float, fling: Float): NoticeSwipe? = when {
    abs(dx) > width * .35f || (abs(vx) > fling && abs(vx) > abs(vy) && (dx == 0f || sign(vx) == sign(dx))) -> NoticeSwipe.Sideways
    dy < -height * .5f || vy < -fling -> NoticeSwipe.Up
    else -> null
}

/**
 * Heads-up notice, "Pill" style (picked 2026-12-24): a small capsule just under the camera with
 * the thing's colour chip, a short title, an optional muted detail and Undo. It drops in and
 * settles without overshoot, swelling slightly into place. Swipe it up or sideways to send it away
 * (it waits while held); TalkBack offers Dismiss. Place it last in a Box.
 */
@Composable
fun BoxScope.NoticeHost(state: NoticeState) {
    val c = Tint.colors
    var shown by remember { mutableStateOf<Notice?>(null) }
    val n = state.current
    if (n != null) shown = n
    var held by remember { mutableStateOf(false) }
    val drag = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    val settle = Tint.motion.page<Offset>()
    val scope = rememberCoroutineScope()
    LaunchedEffect(n?.id) { drag.snapTo(Offset.Zero) }
    // The timer waits while a finger is on the notice, and starts again when it lets go.
    LaunchedEffect(n?.id, held) {
        if (n != null && !held) {
            delay(if (n.undo != null) 4500 else 2800)
            state.dismiss(n.id)
        }
    }
    AnimatedVisibility(
        visible = n != null,
        modifier = Modifier.align(Alignment.TopCenter).windowInsetsPadding(WindowInsets.statusBars).padding(top = 6.dp, start = 16.dp, end = 16.dp),
        enter = slideInVertically(Tint.motion.page()) { -it * 2 } + fadeIn(tween(160)) + scaleIn(Tint.motion.page(), initialScale = .9f),
        exit = slideOutVertically(Tint.motion.page()) { -it * 2 } + fadeOut(tween(140)),
    ) {
        val s = shown ?: return@AnimatedVisibility
        val p = c.hue(s.hue)
        Row(
            Modifier
                .pointerInput(s.id) {
                    val tracker = VelocityTracker()
                    val fling = 700.dp.toPx()
                    detectDragGestures(
                        onDragStart = { held = true; tracker.resetTracking() },
                        onDragCancel = { held = false; scope.launch { drag.animateTo(Offset.Zero, settle) } },
                        onDragEnd = {
                            held = false
                            val v = tracker.calculateVelocity()
                            val o = drag.value
                            when (noticeSwipe(o.x, o.y, v.x, v.y, size.width.toFloat(), size.height.toFloat(), fling)) {
                                NoticeSwipe.Sideways -> scope.launch {
                                    drag.animateTo(Offset((if (o.x != 0f) sign(o.x) else sign(v.x)) * size.width * 1.3f, o.y), settle)
                                    state.dismiss(s.id)
                                }
                                NoticeSwipe.Up -> state.dismiss(s.id)
                                null -> scope.launch { drag.animateTo(Offset.Zero, settle) }
                            }
                        },
                    ) { change, d ->
                        change.consume()
                        tracker.addPosition(change.uptimeMillis, change.position)
                        // Up and sideways move freely; down resists, since there is nowhere to go.
                        scope.launch { val o = drag.value; drag.snapTo(Offset(o.x + d.x, if (o.y + d.y > 0f) o.y + d.y * .25f else o.y + d.y)) }
                    }
                }
                .graphicsLayer {
                    translationX = drag.value.x
                    translationY = drag.value.y
                    alpha = 1f - (abs(drag.value.x) / size.width.coerceAtLeast(1f)).coerceIn(0f, 1f) * .7f
                }
                .semantics { customActions = listOf(CustomAccessibilityAction("Dismiss") { state.dismiss(s.id); true }) }
                .shadow(20.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(c.elevated)
                .border(1.dp, c.line, CircleShape)
                .padding(start = 7.dp, end = if (s.undo != null) 6.dp else 16.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            // The words are read as one live announcement; Undo stays its own button.
            Row(
                Modifier.weight(1f, fill = false).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp),
            ) {
                Box(Modifier.size(30.dp).clip(CircleShape).background(p.surface2), contentAlignment = Alignment.Center) {
                    Icon(s.icon, tint = p.accent, size = 16.dp)
                }
                Text(s.title, style = Tint.type.rowStrong, maxLines = 1)
                if (s.subtitle != null) Text(s.subtitle, style = Tint.type.caption, color = c.ink2, maxLines = 1, modifier = Modifier.weight(1f, fill = false))
            }
            if (s.undo != null) Box(
                Modifier
                    .clip(CircleShape)
                    .background(c.surface2)
                    .pressable(scale = .92f, role = androidx.compose.ui.semantics.Role.Button) { s.undo.invoke(); state.dismiss(s.id) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
            ) { Text("Undo", style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = c.ink) }
        }
    }
}

/* ---------------- scrim ---------------- */

@Composable
fun Scrim(visible: Boolean, onClick: () -> Unit) {
    AnimatedVisibility(visible, enter = fadeIn(), exit = fadeOut()) {
        Box(
            Modifier
                .fillMaxSize()
                .background(Tint.colors.scrim)
                .clickable(remember { MutableInteractionSource() }, null, onClick = onClick),
        )
    }
}

/* ---------------- full-screen sheet ---------------- */

@Composable
fun FullScreenSheet(
    visible: Boolean,
    title: String,
    onClose: () -> Unit,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(visible, onClose)
    AnimatedVisibility(
        visible,
        enter = slideInVertically(Tint.motion.page()) { it },
        exit = slideOutVertically(Tint.motion.page()) { it },
    ) {
        val c = Tint.colors
        Column(
            Modifier
                .fillMaxSize()
                .background(c.sheet)
                .clickable(remember { MutableInteractionSource() }, null) {}
                .windowInsetsPadding(WindowInsets.statusBars)
                .imePadding(),
        ) {
            Row(Modifier.fillMaxWidth().height(60.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(Icons.Close, "Close", onClose)
                Text(title, style = Tint.type.barTitle, modifier = Modifier.weight(1f).padding(start = 4.dp), maxLines = 1)
                action?.invoke()
            }
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(bottom = 30.dp),
                content = content,
            )
        }
    }
}

/* ---------------- bottom dialog ---------------- */

@Composable
fun BottomDialog(
    visible: Boolean,
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    icon: TintIcon? = null,
    destructive: Boolean = true,
    dismissLabel: String = "Cancel",
) {
    BackHandler(visible, onDismiss)
    Box(Modifier.fillMaxSize()) {
        Scrim(visible, onDismiss)
        AnimatedVisibility(
            visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(Tint.motion.page()) { it },
            exit = slideOutVertically(Tint.motion.page()) { it },
        ) {
            val c = Tint.colors
            Column(
                Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(8.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(30.dp))
                    .background(c.elevated)
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 16.dp),
            ) {
                if (icon != null) Icon(icon, tint = c.link, size = 26.dp, modifier = Modifier.padding(bottom = 12.dp))
                Text(title, style = Tint.type.barTitle.copy(fontSize = Tint.type.barTitle.fontSize * 1.1f))
                Text(text, style = Tint.type.body, color = c.ink2, modifier = Modifier.padding(top = 10.dp, bottom = 18.dp))
                Button(confirmLabel, onConfirm, Modifier.fillMaxWidth(), kind = if (destructive) ButtonKind.Danger else ButtonKind.Primary)
                Box(Modifier.height(8.dp))
                Button(dismissLabel, onDismiss, Modifier.fillMaxWidth(), kind = ButtonKind.Secondary)
            }
        }
    }
}

/* ---------------- action sheet (hold menu) ---------------- */

data class SheetAction(val label: String, val icon: TintIcon, val danger: Boolean = false, val onClick: () -> Unit)

@Composable
fun ActionSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    actions: List<SheetAction>,
    header: (@Composable () -> Unit)? = null,
    hues: List<Float> = emptyList(),
    selectedHue: Float? = null,
    onHue: (Float) -> Unit = {},
    huesAfter: Int = 2,
) {
    BackHandler(visible, onDismiss)
    Box(Modifier.fillMaxSize()) {
        Scrim(visible, onDismiss)
        AnimatedVisibility(
            visible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(Tint.motion.page()) { it },
            exit = slideOutVertically(Tint.motion.page()) { it },
        ) {
            val c = Tint.colors
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(c.sheet)
                    .clickable(remember { MutableInteractionSource() }, null) {}
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(top = 8.dp, bottom = 12.dp),
            ) {
                Box(Modifier.align(Alignment.CenterHorizontally).size(34.dp, 4.dp).clip(CircleShape).background(c.line2))
                if (header != null) {
                    Box(Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 12.dp)) { header() }
                    Divider()
                }
                actions.forEachIndexed { i, a ->
                    if (i == huesAfter && hues.isNotEmpty()) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            hues.forEach { h ->
                                val on = h == selectedHue
                                Box(
                                    Modifier
                                        .size(26.dp)
                                        .pressable(scale = .85f) { onHue(h) }
                                        .then(if (on) Modifier.background(Color.Transparent) else Modifier),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (on) Box(Modifier.size(26.dp).clip(CircleShape).background(oklch(.66f, .16f, h)).padding(2.dp).clip(CircleShape).background(c.sheet))
                                    Box(Modifier.size(if (on) 18.dp else 24.dp).clip(CircleShape).background(oklch(.66f, .16f, h)))
                                }
                            }
                        }
                    }
                    val col = if (a.danger) c.error else c.ink
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .pressable(scale = .98f) { a.onClick() }
                            .padding(horizontal = 22.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        Icon(a.icon, tint = if (a.danger) c.error else c.ink2)
                        Text(a.label, style = Tint.type.row, color = col)
                    }
                }
            }
        }
    }
}

/* ---------------- pull to refresh ---------------- */

/**
 * Wraps a scrolling list. Pull down past [threshold] and let go to call [onRefresh].
 * The indicator sits at [indicatorTop]; [pulled] reports how far the user has pulled (0..1+).
 */
@Composable
fun PullToRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    indicatorTop: Dp = 100.dp,
    threshold: Dp = 120.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val limit = with(density) { threshold.toPx() }
    var pull by remember { mutableFloatStateOf(0f) }
    val refresh by rememberUpdatedState(onRefresh)
    val isRefreshing by rememberUpdatedState(refreshing)
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0 && pull > 0) {
                    val take = maxOf(available.y, -pull)
                    pull += take
                    return Offset(0f, take)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0 && !isRefreshing) {
                    pull += available.y * .5f
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pull > 0f) {
                    if (pull * 2f >= limit) refresh()  // pull is half the finger distance
                    animate(pull, 0f) { v, _ -> pull = v }
                    return available
                }
                return Velocity.Zero
            }
        }
    }
    val spin = rememberInfiniteTransition(label = "spin")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(800, easing = LinearEasing)), label = "angle")
    val c = Tint.colors
    Box(modifier.nestedScroll(connection)) {
        content()
        val shown = refreshing || pull > 4f
        val travel = with(density) { (if (refreshing) 6.dp.toPx() else minOf(pull, 110.dp.toPx()) - 60.dp.toPx()) }
        AnimatedVisibility(
            visible = shown,
            modifier = Modifier.align(Alignment.TopCenter).offset(y = indicatorTop),
            enter = fadeIn() + scaleIn(initialScale = .6f),
            exit = fadeOut(),
        ) {
            val armed = pull * 2f >= limit
            Box(
                Modifier
                    .graphicsLayer { translationY = travel }
                    .size(40.dp)
                    .shadow(8.dp, CircleShape)
                    .clip(CircleShape)
                    .background(c.elevated),
                contentAlignment = Alignment.Center,
            ) {
                val col = if (armed || refreshing) c.accent else c.ink2
                Canvas(Modifier.size(22.dp).graphicsLayer { rotationZ = if (refreshing) angle else pull * .9f }) {
                    drawArc(col, -90f, if (refreshing) 270f else (pull / limit * 2f * 270f).coerceAtMost(300f), false, style = Stroke(2.6.dp.toPx(), cap = StrokeCap.Round))
                }
            }
        }
    }
}

/** Fixed bottom gap so content clears the dock. */
@Composable
fun DockSpacer() = Box(Modifier.width(1.dp).height(110.dp))
