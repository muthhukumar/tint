package dev.tint

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.lerp
import kotlin.math.roundToInt

/* ---------------- page scaffold: large title that collapses into the top bar ---------------- */

/** Height of the top bar under the status bar. */
private val BarHeight = 56.dp

@Composable
fun Page(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    state: LazyListState = rememberLazyListState(),
    listModifier: Modifier = Modifier,
    bottomPadding: Dp = 130.dp,
    showLargeTitle: Boolean = true,
    /** Keep the bar filled with its title shown, even at the top (for pages without a large title). */
    alwaysCollapsed: Boolean = false,
    /** Give the page's [SectionState] to show the small pinned header while a stack scrolls under the bar. */
    sections: SectionState? = null,
    actions: @Composable RowScope.() -> Unit = {},
    overlay: @Composable () -> Unit = {},
    content: LazyListScope.() -> Unit,
) {
    val c = Tint.colors
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    // A bar that always shows its title needs its fade as soon as anything moves under it.
    val scrolled by remember(state, alwaysCollapsed) {
        derivedStateOf { state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > if (alwaysCollapsed) 0 else 60 }
    }
    val style = Tint.config.topBar
    val tucks = style == TopBarStyle.Tuck
    val tuck = remember { BarTuck() }
    tuck.max = with(LocalDensity.current) { BarHeight.toPx() }
    tuck.spec = Tint.motion.page()
    // Back at the very top (a jump there included), the bar is always shown.
    if (tucks) LaunchedEffect(state, tuck) { snapshotFlow { state.canScrollBackward }.collect { if (!it) tuck.settleTo(0f) } }
    Box(modifier.fillMaxSize().background(c.bg).then(if (tucks) Modifier.nestedScroll(tuck) else Modifier)) {
        LazyColumn(
            state = state,
            modifier = listModifier.fillMaxSize(),
            contentPadding = PaddingValues(start = Tint.spacing.page, end = Tint.spacing.page, top = top + if (onBack != null || alwaysCollapsed) 60.dp else 16.dp, bottom = bottomPadding),
        ) {
            if (showLargeTitle) item(key = "__title") {
                Column(Modifier.padding(start = 2.dp, bottom = 14.dp)) {
                    if (subtitle != null) Text(subtitle, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = c.ink2)
                    Text(title, style = Tint.type.largeTitle, modifier = Modifier.semantics { heading() })
                }
            }
            content()
        }
        TopBar(title = title, collapsed = alwaysCollapsed || scrolled, onBack = onBack, style = style, hidden = { if (tucks) tuck.hidden else 0f }, scrolled = scrolled, actions = actions)
        if (sections != null) PinnedSectionHeader(
            state, sections, barBottom = top + BarHeight,
            // With Tuck the capsule rises with the bar, to just under the clock.
            modifier = Modifier.offset { IntOffset(0, if (tucks) tuck.offset.roundToInt() else 0) },
        )
        overlay()
    }
}

/**
 * How the top bar looks once a page scrolls under it. Round 6: the user didn't like the solid bar
 * and picked [Fade] (25 December), which is the default.
 * - [Solid]: the bar fills with the surface colour and ends in a straight edge (the look until round 6).
 * - [Fade]: the bar keeps the page colour and fades out below its edge, so rows dissolve under it instead of being cut.
 * - [Float]: the back arrow, title and actions gather into a floating capsule, like the dock; a short fade keeps the clock clear.
 * - [Tuck]: [Fade] that slides away while you scroll down and follows your finger back as soon as you scroll up.
 */
enum class TopBarStyle { Solid, Fade, Float, Tuck }

@Composable
fun TopBar(
    title: String,
    collapsed: Boolean,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    style: TopBarStyle = Tint.config.topBar,
    /** How far the bar has slid away, from 0 (shown) to 1 (gone). Only [TopBarStyle.Tuck] moves; [Page] drives it. */
    hidden: () -> Float = { 0f },
    /**
     * Whether content is under the bar. The fade below the bar follows this, not [collapsed], so a bar that
     * always shows its title doesn't dim what sits right below it. Pass false when nothing scrolls under it.
     */
    scrolled: Boolean = collapsed,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = Tint.colors
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val a by animateFloatAsState(if (collapsed) 1f else 0f, label = "barTitle")
    val y by animateDpAsState(if (collapsed) 0.dp else 6.dp, Tint.motion.spec(), label = "barY")
    // How far the bar has turned into its scrolled look, 0 at the top of the page.
    val on by animateFloatAsState(if (collapsed) 1f else 0f, Tint.motion.page(), label = "barOn")
    val under by animateFloatAsState(if (scrolled) 1f else 0f, Tint.motion.page(), label = "barUnder")
    val float = style == TopBarStyle.Float
    val bar: @Composable (Modifier) -> Unit = { m ->
        Row(m.fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).height(BarHeight), verticalAlignment = Alignment.CenterVertically) {
            val edge = if (float) lerp(6.dp, 2.dp, on) else 6.dp
            Row(
                if (float) Modifier
                    .fillMaxSize()
                    .padding(horizontal = lerp(0.dp, 10.dp, on), vertical = lerp(0.dp, 4.dp, on))
                    .graphicsLayer {
                        shadowElevation = 14.dp.toPx() * on
                        shape = CircleShape
                        ambientShadowColor = Color.Black.copy(alpha = .4f)
                        spotShadowColor = Color.Black.copy(alpha = .4f)
                    }
                    .drawBehind { drawRoundRect(c.elevated.copy(alpha = on), cornerRadius = CornerRadius(size.height / 2)) }
                    .padding(horizontal = edge)
                else Modifier.fillMaxSize().padding(horizontal = edge),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (onBack != null) IconButton(Icons.Back, "Back", onBack)
                Text(
                    title,
                    style = Tint.type.barTitle,
                    maxLines = 1,
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = if (onBack != null) 4.dp else 12.dp)
                        .offset(y = y)
                        .graphicsLayer { alpha = a },
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp), content = actions)
                Spacer(Modifier.width(edge))
            }
        }
    }
    when (style) {
        TopBarStyle.Solid -> {
            val bg by animateColorAsState(if (collapsed) c.surface else c.bg.copy(alpha = 0f), label = "bar")
            bar(modifier.background(bg))
        }
        TopBarStyle.Fade -> Box(modifier.fillMaxWidth()) {
            FadeBackdrop(top + BarHeight) { under }
            bar(Modifier)
        }
        TopBarStyle.Float -> Box(modifier.fillMaxWidth()) {
            // Quiet down to the capsule's middle, so text doesn't peek out above it.
            FadeBackdrop(top + BarHeight / 2, fade = 44.dp) { under }
            bar(Modifier)
        }
        TopBarStyle.Tuck -> Box(modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().offset { IntOffset(0, -(hidden() * BarHeight.toPx()).roundToInt()) }) {
                FadeBackdrop(top + BarHeight) { under }
                bar(Modifier)
            }
            // Keeps the clock readable once the bar has gone; the bar slides away beneath it.
            FadeBackdrop(top, fade = 16.dp) { hidden() }
        }
    }
}

/**
 * The page colour over [solid] from the top, then fading to nothing over [fade] below it, so what
 * scrolls under it dissolves instead of being cut by an edge. Lets touches through.
 */
@Composable
private fun FadeBackdrop(solid: Dp, fade: Dp = 24.dp, alpha: () -> Float) {
    val bg = Tint.colors.bg
    Box(
        Modifier
            .fillMaxWidth()
            .height(solid + fade)
            .graphicsLayer { this.alpha = alpha() }
            .drawBehind {
                val s = solid.toPx() / size.height
                val f = 1f - s
                drawRect(
                    Brush.verticalGradient(
                        0f to bg, s to bg,
                        s + f * .25f to bg.copy(alpha = .85f),
                        s + f * .5f to bg.copy(alpha = .5f),
                        s + f * .75f to bg.copy(alpha = .18f),
                        1f to bg.copy(alpha = 0f),
                    ),
                )
            },
    )
}

/**
 * Drives [TopBarStyle.Tuck]: the bar follows the scroll away and back, and when the finger lifts (or a
 * fling ends) it settles fully shown or fully gone, never half way.
 */
@Stable
internal class BarTuck : NestedScrollConnection {
    /** How far the bar can slide, in px: its own height. */
    var max = 0f
    var spec: AnimationSpec<Float> = spring(dampingRatio = 1f, stiffness = 800f)
    /** 0 while shown, -[max] once gone. */
    var offset by mutableFloatStateOf(0f)
        private set
    val hidden: Float get() = if (max > 0f) -offset / max else 0f
    private var moves = 0

    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        moves++ // a new scroll takes over from a settle still running
        offset = tuckScrolled(offset, consumed.y, max)
        return Offset.Zero
    }

    override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
        settleTo(tuckSettled(offset, max))
        return Velocity.Zero
    }

    suspend fun settleTo(target: Float) {
        if (offset == target) return
        val mine = ++moves
        try {
            animate(offset, target, animationSpec = spec) { v, _ -> if (moves != mine) throw SettleStopped; offset = v }
        } catch (_: SettleStopped) {
        }
    }

    private object SettleStopped : RuntimeException() {
        private fun readResolve(): Any = SettleStopped
    }
}

/** Where the Tuck bar is after the list scrolled by [dy] px (negative when the content moves up). */
internal fun tuckScrolled(offset: Float, dy: Float, max: Float): Float = (offset + dy).coerceIn(-max, 0f)

/** Where the Tuck bar settles when scrolling stops: whichever end is nearer. */
internal fun tuckSettled(offset: Float, max: Float): Float = if (offset < -max / 2f) -max else 0f

/* ---------------- groups and rows ---------------- */

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) =
    Text(text, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = Tint.colors.ink2, modifier = modifier.padding(start = 4.dp, top = 22.dp, bottom = 8.dp))

/** One rounded group with hairline dividers between rows. */
@Composable
fun Group(modifier: Modifier = Modifier, inSheet: Boolean = false, inset: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    val c = Tint.colors
    Column(
        modifier
            .fillMaxWidth()
            .surface(if (inSheet) c.sheetGroup else c.surface, c.line, Tint.shapes.group)
            // Rows added or removed grow and close smoothly instead of jumping.
            .animateContentSize(Tint.motion.page())
            .padding(horizontal = inset, vertical = if (inset == 0.dp) 0.dp else 2.dp),
        content = content,
    )
}

@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    divider: Boolean = false,
    /** Lines the subtitle may take: 1 for lists, 2 or more for settings that explain themselves. */
    subtitleLines: Int = 1,
    onLongClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val c = Tint.colors
    Column(modifier) {
        if (divider) Divider()
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Tint.spacing.row)
                .then(if (onClick != null) Modifier.pressable(scale = .98f, onLongClick = onLongClick, onClick = onClick) else Modifier)
                .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f)) {
                Text(title, style = if (subtitle != null) Tint.type.rowStrong else Tint.type.row, maxLines = 1)
                if (subtitle != null) Text(subtitle, style = Tint.type.caption, color = c.ink2, maxLines = subtitleLines)
            }
            trailing?.invoke()
        }
    }
}

@Composable
fun Chevron() = Icon(Icons.Chevron, tint = Tint.colors.ink3, size = 16.dp)

/* ---------------- object card (quiet: the icon sits in a soft chip of the object's colour; never a side strip) ---------------- */

@Composable
fun ObjectCard(
    hue: Float,
    icon: TintIcon,
    kind: String,
    title: String,
    modifier: Modifier = Modifier,
    big: Boolean = false,
    onLongClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    val c = Tint.colors
    val p = c.hue(hue)
    val shape = Tint.shapes.card
    Column(
        modifier
            .then(if (onClick != null) Modifier.pressable(scale = .965f, onLongClick = onLongClick, onClick = onClick) else Modifier)
            .surface(c.surface, c.line, shape)
            .padding(Tint.spacing.cardPad),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.size(28.dp).clip(CircleShape).background(p.surface2), contentAlignment = Alignment.Center) {
                Icon(icon, tint = p.accent, size = 15.dp)
            }
            Text(kind, style = Tint.type.label, color = p.accent)
        }
        Text(title, style = if (big) Tint.type.sectionTitle.copy(fontSize = Tint.type.pageTitle.fontSize * .7f) else Tint.type.cardTitle, modifier = Modifier.padding(top = 8.dp), maxLines = 2)
        content()
    }
}

/** Progress bar in the object's colour. */
@Composable
fun HueBar(progress: Float, hue: Float, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    val c = Tint.colors
    val p = c.hue(hue)
    val w by animateFloatAsState(progress.coerceIn(0f, 1f), Tint.motion.spec(), label = "bar")
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(c.surface2)) {
        Box(Modifier.fillMaxWidth(w).fillMaxHeight().clip(CircleShape).background(p.accent))
    }
}

/* ---------------- dock (approved: floating, sliding pill, separate plus) ---------------- */

data class DockItem(val icon: TintIcon, val label: String)

private val DockTab = 48.dp
private val DockPlus = 58.dp

/** The least room between a dock with work in it and the edges of the screen, both sides together. */
private val DockMargins = 24.dp

/**
 * The floating dock: tabs and a separate plus. While something runs that the user may have walked away
 * from, give it as [work] and the jobs line up beside the tabs (see [DockWork]); the marks take only the
 * room the screen has, and a "+n" stands for the rest. [onWork] opens the page that shows it all.
 */
@Composable
fun Dock(
    items: List<DockItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
    /** What the round plus button does, for TalkBack ("Create", "Add an app"). */
    plusLabel: String = "Create",
    work: List<DockWork> = emptyList(),
    onWork: () -> Unit = {},
) = BoxWithConstraints(modifier) {
    val c = Tint.colors
    val tabs = DockTab * items.size + 2.dp * (items.size - 1) + 10.dp
    val slots = dockSlots(maxWidth - DockMargins - tabs - 8.dp - DockPlus)
    val x by animateDpAsState(50.dp * selected.coerceAtLeast(0), Tint.motion.spec(), label = "dock")
    val pillAlpha by animateFloatAsState(if (selected >= 0) 1f else 0f, label = "dockA")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .shadow(18.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(c.elevated)
                .padding(5.dp),
        ) {
            Box {
                Box(Modifier.offset(x = x).size(DockTab).graphicsLayer { alpha = pillAlpha }.clip(CircleShape).background(c.accent))
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    items.forEachIndexed { i, item ->
                        val on = i == selected
                        val tint by animateColorAsState(if (on) c.onAccent else c.ink2, label = "dockI")
                        Box(
                            Modifier
                                .size(DockTab)
                                .semantics { contentDescription = item.label; this.selected = on }
                                .pressable(scale = .88f) { onSelect(i) },
                            contentAlignment = Alignment.Center,
                        ) { Icon(item.icon, tint = tint, size = 22.dp, modifier = Modifier.popOn(selected, active = on, amount = .16f)) }
                    }
                }
            }
            DockLine(work, slots, onWork)
        }
        Box(
            Modifier
                .size(DockPlus)
                .semantics { contentDescription = plusLabel }
                .pressable(scale = .88f, onClick = onPlus)
                .shadow(18.dp, CircleShape)
                .clip(CircleShape)
                .background(c.accent),
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Plus, tint = c.onAccent, size = 24.dp) }
    }
}

/** Rounded tinted chip used for small labels (counts, "new"). */
@Composable
fun Pill(text: String, modifier: Modifier = Modifier, bg: Color = Tint.colors.surface2, fg: Color = Tint.colors.ink) =
    Box(modifier.clip(RoundedCornerShape(50)).background(bg).padding(horizontal = 10.dp, vertical = 3.dp)) {
        RollingText(text, style = Tint.type.label, color = fg)
    }
