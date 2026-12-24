package dev.tint.reference

import androidx.compose.foundation.text.input.rememberTextFieldState
import dev.tint.StackColumn
import dev.tint.PopupMenu
import dev.tint.MenuItem
import dev.tint.MenuDivider
import dev.tint.MenuChoice
import dev.tint.IconButton
import androidx.compose.runtime.mutableIntStateOf
import dev.tint.rememberSectionState
import dev.tint.section
import dev.tint.RollingText
import dev.tint.appear
import android.os.Build
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import dev.tint.Chevron
import dev.tint.EmptyState
import dev.tint.SearchHeader
import dev.tint.Group
import dev.tint.HueBar
import dev.tint.HueMark
import dev.tint.Icon
import dev.tint.Icons
import dev.tint.ListRow
import dev.tint.ObjectCard
import dev.tint.Page
import dev.tint.PullToRefresh
import dev.tint.SectionLabel
import dev.tint.Text
import dev.tint.Tint
import dev.tint.TintIcon
import dev.tint.bleed
import dev.tint.pressable
import dev.tint.rememberMenuAnchor
import dev.tint.morphOrigin
import dev.tint.surface
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TodayScreen(state: AppState) {
    val c = Tint.colors
    val queryState = rememberTextFieldState()
    val query = queryState.text.toString()
    var searching by rememberSaveable { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val sections = rememberSectionState()
    LaunchedEffect(refreshing) {
        if (refreshing) {
            delay(1400)
            refreshing = false
            state.notices.show("Up to date", "Synced just now", c.userHue, Icons.Refresh)
        }
    }
    val blur by animateDpAsState(if (refreshing) 10.dp else 0.dp, label = "blur")
    val dim by animateFloatAsState(if (refreshing) .55f else 1f, label = "dim")
    val today = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault()))
    val screenW = LocalConfiguration.current.screenWidthDp.dp
    var sort by rememberSaveable { mutableIntStateOf(0) }
    var pinnedFirst by rememberSaveable { mutableStateOf(true) }
    var sortMenu by rememberSaveable { mutableStateOf(false) }
    val sorted = when (sort) {
        1 -> state.things.sortedBy { it.title.lowercase() }
        2 -> state.things.sortedBy { it.hue }
        else -> state.things.toList()
    }.let { if (pinnedFirst) it.sortedByDescending { t -> t.pinned } else it }
    val matches = state.things.filter { query.isBlank() || it.title.contains(query, true) || it.kind.contains(query, true) }

    PullToRefresh(refreshing = refreshing, onRefresh = { refreshing = true }, indicatorTop = 96.dp) {
        Page(
            title = "Today",
            state = list,
            showLargeTitle = false,
            sections = sections,
            listModifier = Modifier
                .graphicsLayer { alpha = dim }
                .then(if (Build.VERSION.SDK_INT >= 31) Modifier.blur(blur) else Modifier),
        ) {
            item(key = "head") {
                SearchHeader(
                    title = "Today", subtitle = today, titleStyle = Tint.type.largeTitle,
                    query = queryState,
                    expanded = searching, onExpandedChange = { searching = it },
                    recent = listOf("Lisbon", "Budget", "Run"),
                    modifier = Modifier.padding(bottom = 10.dp),
                    actions = {
                        Box {
                            IconButton(Icons.Sort, "Sort your things", { sortMenu = true }, size = 52.dp)
                            PopupMenu(sortMenu, { sortMenu = false }) {
                                MenuChoice("Sort", listOf("Recent", "A–Z", "Colour"), sort, { sort = it })
                                MenuDivider()
                                MenuItem(if (pinnedFirst) "Pinned first: on" else "Pinned first: off", Icons.Pin) { pinnedFirst = !pinnedFirst }
                            }
                        }
                    },
                )
            }
            if (searching && query.isNotBlank()) {
                item(key = "results") {
                    if (matches.isEmpty()) EmptyState("Nothing called “$query”", "Try another word, or make it now.", Icons.Search, c.userHue, action = "Create “$query”", onAction = { state.createOpen = true })
                    else StackColumn(matches.size) { i -> ThingRow(state, matches[i], divider = false) }
                }
                return@Page
            }
            item(key = "featured") {
                val featured = state.things.filter { it.featured }
                LazyRow(
                    modifier = Modifier.bleed(16.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(Tint.spacing.gap),
                ) {
                    items(featured, key = { it.id }) { t ->
                        val anchor = rememberMenuAnchor()
                        ObjectCard(
                            hue = t.hue, icon = t.icon, kind = t.kind, title = t.title, big = true,
                            modifier = Modifier.width(screenW * .78f).animateItem().appear(featured.indexOf(t)).then(anchor.modifier)
                                .morphOrigin(state.origins, "featured:${t.id}", Tint.shapes.cardRadius),
                            onLongClick = { state.openMenu(t.id, anchor.bounds) },
                            onClick = { state.push(Route.ThingPage(t.id), origin = "featured:${t.id}") },
                        ) {
                            Text(t.detail, style = Tint.type.caption, color = c.ink2, modifier = Modifier.padding(top = 6.dp), maxLines = 1)
                            Spacer(Modifier.height(18.dp))
                            if (t.tasks.isNotEmpty()) {
                                HueBar(t.progress, t.hue)
                                RollingText("${t.tasks.count { it.done }} of ${t.tasks.size} done", style = Tint.type.label, color = c.ink2, modifier = Modifier.padding(top = 8.dp))
                            }
                        }
                    }
                }
            }
            // Small lists stay one card; longer ones become a stack (see Sections.kt).
            section("everything", "Everything", sorted, sections, itemKey = { it.id }) { t -> ThingRow(state, t, divider = false) }
            item(key = "shortcuts-label") { SectionLabel("Shortcuts") }
            item(key = "shortcuts") {
                Column(Modifier.appear(2), verticalArrangement = Arrangement.spacedBy(Tint.spacing.gap)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Tint.spacing.gap)) {
                        Shortcut(state, "Calendar", "3 today", Icons.Calendar, 200f, Modifier.weight(1f)) { state.push(Route.Calendar, it) }
                        Shortcut(state, "Insights", "Up 12%", Icons.Chart, 150f, Modifier.weight(1f)) { state.push(Route.Insights, it) }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Tint.spacing.gap)) {
                        Shortcut(state, "Chat", "2 unread", Icons.Chat, 320f, Modifier.weight(1f)) { state.push(Route.Chat, it) }
                        Shortcut(state, "Pay", "Split a bill", Icons.Card, 35f, Modifier.weight(1f)) { state.payOpen = true }
                    }
                    Shortcut(state, "Components", "All 46, live", Icons.Layers, c.userHue, Modifier.fillMaxWidth()) { state.push(Route.Components, it) }
                }
            }
        }
    }
}

@Composable
fun ThingRow(state: AppState, t: Thing, divider: Boolean) {
    val c = Tint.colors
    val anchor = rememberMenuAnchor()
    ListRow(
        title = t.title,
        subtitle = t.detail,
        divider = divider,
        leading = { HueMark(t.hue, t.icon) },
        trailing = {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                if (t.pinned) Icon(Icons.Pin, tint = c.ink3, size = 16.dp, modifier = Modifier.padding(end = 6.dp))
                Chevron()
            }
        },
        modifier = anchor.modifier.morphOrigin(state.origins, "row:${t.id}", 12.dp),
        onLongClick = { state.openMenu(t.id, anchor.bounds) },
        onClick = { state.push(Route.ThingPage(t.id), origin = "row:${t.id}") },
    )
}

@Composable
private fun Shortcut(state: AppState, title: String, detail: String, icon: TintIcon, hue: Float, modifier: Modifier, onClick: (origin: String) -> Unit) {
    val c = Tint.colors
    val origin = "shortcut:$title"
    Row(
        modifier
            .morphOrigin(state.origins, origin, Tint.shapes.cardRadius - 4.dp)
            .pressable(scale = .96f) { onClick(origin) }
            .surface(c.surface, c.line, Tint.shapes.group)
            .padding(14.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HueMark(hue, icon, size = 38.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = Tint.type.rowStrong, maxLines = 1)
            Text(detail, style = Tint.type.caption, color = c.ink2, maxLines = 1)
        }
        Box { }
    }
}
