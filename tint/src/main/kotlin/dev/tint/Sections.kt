package dev.tint

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import kotlinx.coroutines.launch
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/* ---------------- sections: lists are stacks; the one-card Group is for settings ---------------- */

/** Which sections are folded and which show all their rows. Survives rotation and process death. */
@Stable
class SectionState internal constructor(folded: List<String>, all: List<String>) {
    private val folded = mutableStateMapOf<String, Boolean>().apply { folded.forEach { put(it, true) } }
    private val all = mutableStateMapOf<String, Boolean>().apply { all.forEach { put(it, true) } }
    fun isFolded(key: String) = folded[key] == true
    fun showsAll(key: String) = all[key] == true
    fun toggleFold(key: String) { if (isFolded(key)) folded.remove(key) else folded[key] = true }
    fun toggleAll(key: String) { if (showsAll(key)) all.remove(key) else all[key] = true }

    /** Title and size of each section, written by [section] so the pinned header can name it. Not saved. */
    internal val heads = HashMap<String, SectionHead>()

    internal companion object {
        val Saver = listSaver<SectionState, List<String>>(
            save = { listOf(it.folded.keys.toList(), it.all.keys.toList()) },
            restore = { SectionState(it[0], it[1]) },
        )
    }
}

@Composable
fun rememberSectionState(): SectionState = rememberSaveable(saver = SectionState.Saver) { SectionState(emptyList(), emptyList()) }

/** How a section of [count] rows is drawn. */
enum class SectionStyle { Card, Stack }

fun sectionStyle(count: Int, compactUpTo: Int = 0): SectionStyle = if (count <= compactUpTo) SectionStyle.Card else SectionStyle.Stack

/** Rows shown when a stack is not expanded: all of them if hiding would save fewer than two. */
fun sectionVisibleCount(count: Int, preview: Int, showAll: Boolean): Int =
    if (showAll || count <= preview + 1) count else preview

/**
 * A titled group of list rows in a lazy list, drawn as a **stack** (decided 2026-12-24):
 * each row is its own tile, tiles sit 3dp apart and only the outer corners are fully round,
 * so a list reads as one block without dividers. The header shows the count and folds the
 * section; after [preview] rows a "Show n more" tile reveals the rest. Every row is its own
 * lazy item, so long sections stay cheap to scroll.
 *
 * Settings keep the one-card [Group] with dividers. Pass [compactUpTo] only to draw groups of
 * that many rows or fewer as that card.
 *
 * [inset] is the horizontal padding inside each row (0 for rows that draw their own, like swipe rows).
 */
fun <T> LazyListScope.section(
    key: String,
    title: String,
    items: List<T>,
    state: SectionState,
    itemKey: (T) -> Any,
    compactUpTo: Int = 0,
    preview: Int = 5,
    inset: Dp = 16.dp,
    row: @Composable LazyItemScope.(T) -> Unit,
) {
    if (items.isEmpty()) { state.heads.remove(key); return }
    state.heads[key] = SectionHead(title, items.size)
    if (sectionStyle(items.size, compactUpTo) == SectionStyle.Card) {
        item(key = "$key:label") { SectionLabel(title, Modifier.animateItem()) }
        item(key = "$key:card") {
            Group(Modifier.animateItem(), inset = inset) {
                items.forEachIndexed { i, it ->
                    if (i > 0) Divider(Modifier.padding(horizontal = if (inset == 0.dp) 16.dp else 0.dp))
                    row(it)
                }
            }
        }
        return
    }
    val folded = state.isFolded(key)
    item(key = "$key:head") { StackHeader(title, items.size, folded, Modifier.animateItem()) { state.toggleFold(key) } }
    if (folded) return
    val shown = sectionVisibleCount(items.size, preview, state.showsAll(key))
    val hidden = items.size - shown
    val visible = items.take(shown)
    val moreTile = hidden > 0 || (state.showsAll(key) && items.size > preview + 1)
    visible.forEachIndexed { i, it ->
        val last = i == visible.lastIndex && !moreTile
        item(key = "$key:${itemKey(it)}") {
            Box(
                Modifier
                    .animateItem()
                    .padding(top = if (i == 0) 0.dp else 3.dp)
                    .fillMaxWidth()
                    .clip(stackShape(first = i == 0, last = last))
                    .background(Tint.colors.surface)
                    .padding(horizontal = inset),
            ) { row(it) }
        }
    }
    if (moreTile) item(key = "$key:more") {
        val c = Tint.colors
        val open = state.showsAll(key)
        Row(
            Modifier
                .animateItem()
                .padding(top = 3.dp)
                .fillMaxWidth()
                .clip(stackShape(first = false, last = true))
                .background(c.surface)
                .semantics { role = Role.Button }
                .pressable(scale = .98f) { state.toggleAll(key) }
                .heightIn(min = 48.dp)
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(if (open) "Show fewer" else "Show $hidden more", style = Tint.type.rowStrong, color = c.link)
            Spacer(Modifier.weight(1f))
            val rot by animateFloatAsState(if (open) 180f else 0f, Tint.motion.spec(), label = "more")
            Icon(Icons.ChevronDown, tint = c.link, size = 18.dp, modifier = Modifier.graphicsLayer { rotationZ = rot })
        }
    }
}

/** Header of a stack: title, a rolling count and a chevron that folds the section. */
@Composable
fun StackHeader(title: String, count: Int, folded: Boolean, modifier: Modifier = Modifier, onToggle: () -> Unit) {
    val c = Tint.colors
    val rot by animateFloatAsState(if (folded) -90f else 0f, Tint.motion.spec(), label = "fold")
    Row(
        modifier
            .fillMaxWidth()
            .padding(top = 16.dp, bottom = 6.dp)
            .semantics { heading(); role = Role.Button; stateDescription = if (folded) "Folded" else "Open" }
            .pressable(scale = .98f, onClick = onToggle)
            .padding(start = 4.dp, end = 6.dp, top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = c.ink2)
        Pill(count.toString(), bg = c.surface2, fg = c.ink2)
        Spacer(Modifier.weight(1f))
        Icon(Icons.ChevronDown, tint = c.ink3, size = 18.dp, modifier = Modifier.graphicsLayer { rotationZ = rot })
    }
}

@Composable
private fun stackShape(first: Boolean, last: Boolean): Shape {
    val outer = (Tint.shapes.cardRadius - 4.dp).coerceAtLeast(10.dp)
    val inner = 7.dp
    return RoundedCornerShape(
        topStart = if (first) outer else inner, topEnd = if (first) outer else inner,
        bottomStart = if (last) outer else inner, bottomEnd = if (last) outer else inner,
    )
}

/** The stack look for a short, non-lazy list (inside one lazy item or a plain Column). */
@Composable
fun StackColumn(count: Int, modifier: Modifier = Modifier, inset: Dp = 16.dp, footer: (@Composable () -> Unit)? = null, row: @Composable (Int) -> Unit) {
    androidx.compose.foundation.layout.Column(modifier.fillMaxWidth().animateContentSize(Tint.motion.page()), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        val total = count + if (footer != null) 1 else 0
        for (i in 0 until count) {
            Box(Modifier.fillMaxWidth().clip(stackShape(i == 0, i == total - 1)).background(Tint.colors.surface).padding(horizontal = inset)) { row(i) }
        }
        if (footer != null) Box(Modifier.fillMaxWidth().clip(stackShape(count == 0, true)).background(Tint.colors.surface).padding(horizontal = inset)) { footer() }
    }
}

/* ---------------- pinned header: a small capsule under the top bar while a stack's rows pass beneath it ---------------- */

internal data class SectionHead(val title: String, val count: Int)

/** The section whose rows are under the top bar, or null at the top, past the end or on a folded section. */
internal data class PinnedSection(val key: String, val title: String, val count: Int)

/**
 * Which stack is under a line [linePx] from the top of the list (the bottom of the top bar).
 * Item offsets count from the end of the top content padding, so the line is moved by it.
 */
internal fun SectionState.pinnedAt(info: LazyListLayoutInfo, linePx: Float): PinnedSection? {
    val line = linePx - info.beforeContentPadding
    val under = info.visibleItemsInfo.firstOrNull { it.offset + it.size > line } ?: return null
    val key = under.key as? String ?: return null
    val sec = heads.keys.firstOrNull { key.startsWith("$it:") } ?: return null
    if (key == "$sec:head" || isFolded(sec)) return null
    val head = heads[sec] ?: return null
    return PinnedSection(sec, head.title, head.count)
}

/**
 * The small version of a stack header (decided 2026-12-24): once a section's header scrolls under
 * the top bar, a capsule with its title and count settles in below the bar; it leaves again when you
 * are back at the top or past the section. Tapping it scrolls back to the section's start.
 * [Page] draws it when given a [SectionState].
 */
@Composable
fun PinnedSectionHeader(list: LazyListState, sections: SectionState, barBottom: Dp, modifier: Modifier = Modifier) {
    val c = Tint.colors
    val density = LocalDensity.current
    val linePx = with(density) { barBottom.toPx() }
    val pinned by remember(list, sections, linePx) { derivedStateOf { sections.pinnedAt(list.layoutInfo, linePx) } }
    // Where each header was last seen, so a tap can scroll back to it.
    val headIndex = remember(list) { HashMap<String, Int>() }
    LaunchedEffect(list) {
        snapshotFlow { list.layoutInfo.visibleItemsInfo.mapNotNull { i -> (i.key as? String)?.takeIf { it.endsWith(":head") }?.let { it.removeSuffix(":head") to i.index } } }
            .collect { seen -> seen.forEach { (k, i) -> headIndex[k] = i } }
    }
    var last by remember { mutableStateOf<PinnedSection?>(null) }
    if (pinned != null) last = pinned
    val scope = rememberCoroutineScope()
    val page = Tint.motion.page<Float>()
    val move = Tint.motion.page<IntOffset>()
    Box(modifier.fillMaxWidth().padding(top = barBottom + 6.dp), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = pinned != null,
            enter = fadeIn(page) + scaleIn(page, initialScale = .9f) + slideInVertically(move) { -it / 2 },
            exit = fadeOut(page) + scaleOut(page, targetScale = .9f) + slideOutVertically(move) { -it / 2 },
        ) {
            val p = last ?: return@AnimatedVisibility
            Row(
                Modifier
                    .shadow(14.dp, CircleShape, ambientColor = Color.Black.copy(alpha = .4f), spotColor = Color.Black.copy(alpha = .4f))
                    .clip(CircleShape)
                    .background(c.elevated)
                    .semantics(mergeDescendants = true) { role = Role.Button; contentDescription = "${p.title}, ${p.count}. Back to the start of this section" }
                    .pressable(scale = .94f) {
                        val i = headIndex[p.key] ?: return@pressable
                        val under = (linePx - list.layoutInfo.beforeContentPadding).toInt().coerceAtLeast(0)
                        scope.launch { list.animateScrollToItem(i, -under) }
                    }
                    .heightIn(min = 40.dp)
                    .padding(start = 16.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AnimatedContent(
                    targetState = p.title,
                    transitionSpec = { (fadeIn(page) + slideInVertically(move) { it / 2 }) togetherWith (fadeOut(page) + slideOutVertically(move) { -it / 2 }) },
                    label = "pinnedTitle",
                ) { Text(it, style = Tint.type.rowStrong, maxLines = 1) }
                Pill(p.count.toString(), bg = c.surface2, fg = c.ink2)
                Icon(Icons.ChevronDown, tint = c.ink2, size = 16.dp, modifier = Modifier.graphicsLayer { rotationZ = 180f })
            }
        }
    }
}
