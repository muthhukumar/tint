package dev.tint

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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

/* ---------------- page scaffold: large title that collapses into the top bar ---------------- */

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
    val collapsed by remember(state, alwaysCollapsed) {
        derivedStateOf { alwaysCollapsed || state.firstVisibleItemIndex > 0 || state.firstVisibleItemScrollOffset > 60 }
    }
    Box(modifier.fillMaxSize().background(c.bg)) {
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
        TopBar(title = title, collapsed = collapsed, onBack = onBack, actions = actions)
        if (sections != null) PinnedSectionHeader(state, sections, barBottom = top + 56.dp)
        overlay()
    }
}

@Composable
fun TopBar(title: String, collapsed: Boolean, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    val c = Tint.colors
    val bg by animateColorAsState(if (collapsed) c.surface else c.bg.copy(alpha = 0f), label = "bar")
    val a by animateFloatAsState(if (collapsed) 1f else 0f, label = "barTitle")
    val y by animateDpAsState(if (collapsed) 0.dp else 6.dp, Tint.motion.spec(), label = "barY")
    Row(
        Modifier
            .fillMaxWidth()
            .background(bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(56.dp)
            .padding(horizontal = 6.dp),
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
        Spacer(Modifier.width(6.dp))
    }
}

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

@Composable
fun Dock(
    items: List<DockItem>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier,
    /** What the round plus button does, for TalkBack ("Create", "Add an app"). */
    plusLabel: String = "Create",
) {
    val c = Tint.colors
    val x by animateDpAsState(50.dp * selected.coerceAtLeast(0), Tint.motion.spec(), label = "dock")
    val pillAlpha by animateFloatAsState(if (selected >= 0) 1f else 0f, label = "dockA")
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .shadow(18.dp, CircleShape, ambientColor = Color.Black, spotColor = Color.Black)
                .clip(CircleShape)
                .background(c.elevated)
                .padding(5.dp),
        ) {
            Box(Modifier.offset(x = x).size(48.dp).graphicsLayer { alpha = pillAlpha }.clip(CircleShape).background(c.accent))
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                items.forEachIndexed { i, item ->
                    val on = i == selected
                    val tint by animateColorAsState(if (on) c.onAccent else c.ink2, label = "dockI")
                    Box(
                        Modifier
                            .size(48.dp)
                            .semantics { contentDescription = item.label; this.selected = on }
                            .pressable(scale = .88f) { onSelect(i) },
                        contentAlignment = Alignment.Center,
                    ) { Icon(item.icon, tint = tint, size = 22.dp, modifier = Modifier.popOn(selected, active = on, amount = .16f)) }
                }
            }
        }
        Box(
            Modifier
                .size(58.dp)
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
