package dev.tint.reference

import androidx.compose.animation.AnimatedVisibility
import dev.tint.rememberAnimatedEntries
import dev.tint.shrinkOut
import dev.tint.growIn
import dev.tint.SlideBy
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import dev.tint.StackColumn
import dev.tint.pressable
import dev.tint.PopupMenu
import dev.tint.MenuItem
import dev.tint.MenuDivider
import dev.tint.MenuChoice
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.ClipEntry
import android.content.ClipData
import dev.tint.rememberMenuAnchor
import dev.tint.RollingText
import dev.tint.appear
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.tint.AgendaDay
import dev.tint.AgendaEvent
import dev.tint.AgendaItem
import dev.tint.AgendaStrip
import dev.tint.Avatar
import dev.tint.BarChart
import dev.tint.Button
import dev.tint.Chevron
import dev.tint.Divider
import dev.tint.EmptyState
import dev.tint.Gauge
import dev.tint.Group
import dev.tint.HueBar
import dev.tint.HueMark
import dev.tint.IconButton
import dev.tint.ChatMessage
import dev.tint.Icons
import dev.tint.InlineMessage
import dev.tint.LineChart
import dev.tint.ListRow
import dev.tint.MessageKind
import dev.tint.OutlinedField
import dev.tint.Page
import dev.tint.PermissionCard
import dev.tint.SectionLabel
import dev.tint.Segmented
import dev.tint.StatTile
import dev.tint.Switch
import dev.tint.TaskRow
import dev.tint.Text
import dev.tint.Tint
import dev.tint.surface
import kotlinx.coroutines.launch

/* ---------------- one thing ---------------- */

@Composable
fun ThingPage(state: AppState, id: Int) {
    val c = Tint.colors
    val t = state.thing(id)
    val newTask = rememberTextFieldState()
    Page(
        title = t?.title ?: "Gone",
        onBack = { state.pop() },
        showLargeTitle = false,
        actions = { if (t != null) { val more = rememberMenuAnchor(); IconButton(Icons.More, "More", { state.openMenu(id, more.bounds) }, more.modifier) } },
    ) {
        if (t == null) {
            item { EmptyState("This was archived", "It’s no longer in your list.", Icons.Archive, c.userHue) }
            return@Page
        }
        val p = c.hue(t.hue)
        item(key = "hero") {
            Column(Modifier.fillMaxWidth().clip(Tint.shapes.card).background(p.surface).padding(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HueMark(t.hue, t.icon, size = 34.dp)
                    Text(t.kind, style = Tint.type.label, color = p.accent)
                }
                Text(t.title, style = Tint.type.pageTitle, color = p.ink, modifier = Modifier.padding(top = 16.dp))
                Text(t.detail, style = Tint.type.body, color = p.ink2, modifier = Modifier.padding(top = 6.dp))
                if (t.tasks.isNotEmpty()) {
                    Box(Modifier.padding(top = 20.dp)) { HueBar(t.progress, t.hue, height = 8.dp) }
                    RollingText("${t.tasks.count { it.done }} of ${t.tasks.size} done", style = Tint.type.label, color = p.ink2, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }
        item(key = "tasks-label") { SectionLabel(if (t.tasks.isEmpty()) "Nothing to do yet" else "To do") }
        item(key = "tasks") {
            StackColumn(t.tasks.size, footer = {
                Row(Modifier.padding(vertical = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val add = {
                        val text = newTask.text.toString().trim()
                        if (text.isNotEmpty()) {
                            state.update(id) { it.copy(tasks = it.tasks + Task(text)) }
                            newTask.clearText()
                        }
                    }
                    OutlinedField("New task", newTask, Modifier.weight(1f), placeholder = "Add a step", onSubmit = add, background = c.surface)
                    IconButton(Icons.Plus, "Add task", add, filled = true, modifier = Modifier.padding(top = 8.dp))
                }
            }) { i ->
                val task = t.tasks[i]
                TaskRow(task.title, task.done, { state.toggleTask(id, i) }, hue = t.hue, modifier = Modifier.appear(i))
            }
        }
        item(key = "about-label") { SectionLabel("About") }
        item(key = "about") {
            Group {
                val colour = rememberMenuAnchor()
                ListRow("Colour", colour.modifier, trailing = { HueMark(t.hue, Icons.Palette, size = 28.dp) }, onClick = { state.openMenu(id, colour.bounds) })
                Divider()
                ListRow("Pinned", trailing = { Switch(t.pinned, { v -> state.update(id) { it.copy(pinned = v) } }, label = "Pinned") })
                Divider()
                ListRow("Show on Today", trailing = { Switch(t.featured, { v -> state.update(id) { it.copy(featured = v) } }, label = "Show on Today") })
            }
        }
    }
}

/* ---------------- privacy ---------------- */

@Composable
fun PrivacyPage(state: AppState) {
    var lock by rememberSaveable { mutableStateOf(false) }
    var hide by rememberSaveable { mutableStateOf(true) }
    var analytics by rememberSaveable { mutableStateOf(false) }
    var asked by rememberSaveable { mutableStateOf(false) }
    Page(title = "Privacy", onBack = { state.pop() }) {
        if (!asked) item(key = "perm") {
            PermissionCard(
                "Allow notifications?", "So reminders and messages reach you when the app is closed. You can change this later.",
                Icons.Bell, 35f,
                onAllow = { asked = true; state.notices.show("Notifications on", null, 35f, Icons.Bell) },
                onLater = { asked = true },
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        item(key = "lock-label") { SectionLabel("Lock") }
        item(key = "lock") {
            Group {
                ListRow("App lock", subtitle = "Ask for your PIN when opening", trailing = { Switch(lock, { lock = it; if (it) state.lockOpen = true }, label = "App lock") })
                Divider()
                ListRow("Try the lock screen", trailing = { Chevron() }, onClick = { state.lockOpen = true })
                Divider()
                ListRow("Hide previews", subtitle = "In notifications and recents", trailing = { Switch(hide, { hide = it }, label = "Hide previews") })
            }
        }
        item(key = "data-label") { SectionLabel("Your data") }
        item(key = "data") {
            Group {
                ListRow("Share usage stats", subtitle = "Anonymous, helps fix crashes", trailing = { Switch(analytics, { analytics = it }, label = "Share usage stats") })
                Divider()
                ListRow("Export everything", trailing = { Chevron() }, onClick = { state.notices.show("Export started", "We’ll tell you when it’s ready", 200f, Icons.Open) })
            }
        }
        item(key = "note") {
            InlineMessage("Stored on this phone", "Nothing leaves your device unless you turn on sync.", MessageKind.Info, Modifier.padding(top = 18.dp))
        }
    }
}

/* ---------------- calendar (agenda) ---------------- */

private val week = listOf(
    AgendaDay("Mon", 21, listOf(AgendaEvent("9:00", "Standup", "Video call", 200f, 15), AgendaEvent("18:30", "Easy 5K", "River path", 150f, 35))),
    AgendaDay("Tue", 22, listOf(AgendaEvent("12:30", "Lunch with Ana", "Café Lume", 320f, 60))),
    AgendaDay("Wed", 23, listOf(AgendaEvent("8:00", "Intervals", "Track", 150f, 40), AgendaEvent("11:00", "Design review", "Room 4", 265f, 45), AgendaEvent("19:00", "Book club", "Ana’s place", 320f, 90))),
    AgendaDay("Thu", 24, listOf(AgendaEvent("10:00", "Boards delivered", "Home", 200f, 240))),
    AgendaDay("Fri", 25, emptyList()),
    AgendaDay("Sat", 26, listOf(AgendaEvent("8:00", "Long run 9K", "Bridge", 150f, 55), AgendaEvent("11:00", "Groceries", "Market", 85f, 30))),
    AgendaDay("Sun", 27, emptyList()),
)

@Composable
fun CalendarPage(state: AppState) {
    val todayIndex = week.indexOfFirst { it.date == 24 }
    var day by rememberSaveable { mutableIntStateOf(todayIndex.coerceAtLeast(0)) }
    var menu by rememberSaveable { mutableStateOf(false) }
    // Events deleted from the menu, by key; Undo puts them back.
    var removed by rememberSaveable { mutableStateOf(listOf<String>()) }
    var held by remember { mutableStateOf<String?>(null) }
    var heldAt by remember { mutableStateOf<androidx.compose.ui.unit.IntRect?>(null) }
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    // Deleted events leave the strip's dots too.
    val days = week.map { w -> w.copy(events = w.events.filter { "${w.date}-${it.time}" !in removed }) }
    val d = days[day]
    val events = d.events
    Page(
        title = "Calendar", subtitle = "December", onBack = { state.pop() },
        actions = {
            Box {
                IconButton(Icons.More, "Calendar options", { menu = true })
                PopupMenu(menu, { menu = false }) {
                    MenuItem("Go to today", Icons.Calendar, trailing = "${week[todayIndex].weekday} ${week[todayIndex].date}") { menu = false; day = todayIndex }
                    MenuItem("New event", Icons.Plus) { menu = false; state.createOpen = true }
                    if (removed.isNotEmpty()) {
                        MenuDivider()
                        MenuItem("Restore deleted", Icons.Refresh, trailing = "${removed.size}") { menu = false; removed = emptyList() }
                    }
                }
            }
        },
    ) {
        item(key = "strip") { AgendaStrip(days, day, { day = it }, Modifier.padding(bottom = 6.dp)) }
        item(key = "label") {
            RollingText(
                if (events.isEmpty()) "Free day" else "${events.size} on ${d.weekday} ${d.date}",
                style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = Tint.colors.ink2,
                modifier = Modifier.padding(start = 4.dp, top = 22.dp, bottom = 8.dp),
            )
        }
        // The day's events slide in from the side you moved towards; a deleted one shrinks out.
        item(key = "events") {
            SlideBy(day, label = "calendarDay") { di ->
                val dd = days[di]
                Column(Modifier.fillMaxWidth()) {
                    AnimatedVisibility(dd.events.isEmpty(), enter = growIn(), exit = shrinkOut()) {
                        EmptyState("Nothing planned", "A good day for a long walk.", Icons.Calendar, 200f, action = "Add event", onAction = { state.createOpen = true })
                    }
                    rememberAnimatedEntries(dd.events).forEach { entry ->
                        val e = entry.item
                        val k = "${dd.date}-${e.time}"
                        AnimatedVisibility(entry.visibility, enter = growIn(), exit = shrinkOut()) {
                            Box {
                                val anchor = rememberMenuAnchor()
                                AgendaItem(
                                    e, anchor.modifier,
                                    onLongClick = { held = k; heldAt = anchor.bounds },
                                    onClick = { state.notices.show(e.title, "${e.time} · ${e.place}", e.hue, Icons.Calendar) },
                                )
                                PopupMenu(held == k, { held = null }, anchor = heldAt) {
                                    MenuItem("Remind me 10 minutes before", Icons.Bell) { held = null; state.notices.show("Reminder set", "${e.title} at ${e.time}", e.hue, Icons.Bell) }
                                    MenuItem("Copy details", Icons.Copy) {
                                        held = null
                                        scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("event", "${e.title}, ${dd.weekday} ${dd.date} December at ${e.time}, ${e.place}"))) }
                                        state.notices.show("Copied", e.title, e.hue, Icons.Copy)
                                    }
                                    MenuDivider()
                                    MenuItem("Delete", Icons.Trash, danger = true) {
                                        held = null
                                        removed = removed + k
                                        state.notices.show("Event deleted", e.title, e.hue, Icons.Trash) { removed = removed - k }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ---------------- insights ---------------- */

@Composable
fun InsightsPage(state: AppState) {
    var range by rememberSaveable { mutableIntStateOf(0) }
    val week = listOf(3.2f, 4.1f, 3.8f, 5.6f, 4.9f, 6.3f, 7.1f)
    val month = listOf(18f, 22f, 19f, 26f)
    var menu by rememberSaveable { mutableStateOf(false) }
    Page(
        title = "Insights", onBack = { state.pop() },
        actions = {
            Box {
                IconButton(Icons.More, "Insights options", { menu = true })
                PopupMenu(menu, { menu = false }) {
                    MenuChoice("Range", listOf("Week", "Month"), range, { range = it })
                    MenuDivider()
                    MenuItem("Share summary", Icons.Send) { menu = false; state.notices.show("Summary ready to share", if (range == 0) "This week" else "This month", 150f, Icons.Send) }
                    MenuItem("Export as CSV", Icons.Download) { menu = false; state.notices.show("Exported", "insights-${if (range == 0) "week" else "month"}.csv", 150f, Icons.Download) }
                }
            }
        },
    ) {
        item(key = "range") { Segmented(listOf("Week", "Month"), range, { range = it }, Modifier.padding(bottom = 16.dp)) }
        item(key = "chart") {
            Column(Modifier.fillMaxWidth().surface(Tint.colors.surface, Tint.colors.line, Tint.shapes.card).padding(18.dp)) {
                Text("Distance run", style = Tint.type.caption, color = Tint.colors.ink2)
                if (range == 0) LineChart(week, listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"), 150f, format = { "%.1f km".format(it) }, title = "Distance run")
                else LineChart(month, listOf("Wk 1", "Wk 2", "Wk 3", "Wk 4"), 150f, format = { "%.0f km".format(it) }, title = "Distance run")
            }
        }
        item(key = "tiles") {
            Column(Modifier.padding(top = Tint.spacing.gap), verticalArrangement = Arrangement.spacedBy(Tint.spacing.gap)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Tint.spacing.gap)) {
                    StatTile("Spent", "€1,240", -8f, Modifier.weight(1f), goodWhenUp = false, spark = listOf(5f, 7f, 6f, 4f, 5f, 3f))
                    StatTile("Saved", "€420", 12f, Modifier.weight(1f), spark = listOf(2f, 3f, 3f, 4f, 5f, 6f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Tint.spacing.gap)) {
                    StatTile("Books", "2 of 6", 100f, Modifier.weight(1f))
                    StatTile("Sleep", "6h 50m", -4f, Modifier.weight(1f), spark = listOf(7f, 6.5f, 7.2f, 6f, 6.8f, 6.5f))
                }
            }
        }
        item(key = "goal-label") { SectionLabel("Monthly budget") }
        item(key = "goal") {
            Row(
                Modifier.fillMaxWidth().surface(Tint.colors.surface, Tint.colors.line, Tint.shapes.card).padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Gauge(.69f, 265f, size = 130.dp, label = "used")
                Column(Modifier.weight(1f)) {
                    Text("€560 left", style = Tint.type.cardTitle)
                    Text("8 days to go. On track if you keep under €70 a day.", style = Tint.type.caption, color = Tint.colors.ink2, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        item(key = "bars-label") { SectionLabel("Focus hours") }
        item(key = "bars") {
            Box(Modifier.fillMaxWidth().surface(Tint.colors.surface, Tint.colors.line, Tint.shapes.card).padding(18.dp)) {
                BarChart(listOf(2f, 3.5f, 1.5f, 4f, 3f, .5f, 2.5f), listOf("M", "T", "W", "T", "F", "S", "S"), 200f, highlight = 3)
            }
        }
    }
}

/* ---------------- chat ---------------- */

private data class Bubble(val mine: Boolean, val text: String)

@Composable
fun ChatPage(state: AppState) {
    val c = Tint.colors
    val bubbles = remember {
        mutableStateListOf(
            Bubble(false, "Found a flat in Alfama with a terrace, €96 a night."),
            Bubble(true, "Oh nice. Is it near the tram?"),
            Bubble(false, "Two minutes from the 28 stop."),
            Bubble(false, "Want me to book it for the 12th to the 18th?"),
        )
    }
    val draft = rememberTextFieldState()
    var menu by rememberSaveable { mutableStateOf(false) }
    var muted by rememberSaveable { mutableStateOf(false) }
    var held by remember { mutableStateOf<Int?>(null) }
    var heldAt by remember { mutableStateOf<androidx.compose.ui.unit.IntRect?>(null) }
    val clipboard = LocalClipboard.current
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    LaunchedEffect(bubbles.size) { list.animateScrollToItem(bubbles.size) }
    Box(Modifier.fillMaxSize().background(c.bg).imePadding()) {
        Page(
            title = "Maya Chen", onBack = { state.pop() }, state = list, showLargeTitle = false, alwaysCollapsed = true,
            bottomPadding = 100.dp,
            actions = {
                Avatar("MC", 35f, size = 32.dp)
                Box {
                    IconButton(Icons.More, "Chat options", { menu = true })
                    PopupMenu(menu, { menu = false }) {
                        MenuItem(if (muted) "Unmute" else "Mute for 1 hour", if (muted) Icons.Bell else Icons.BellOff) {
                            menu = false; muted = !muted
                            state.notices.show(if (muted) "Muted for 1 hour" else "Notifications on", "Maya Chen", 35f, if (muted) Icons.BellOff else Icons.Bell)
                        }
                        MenuItem("Search in chat", Icons.Search) { menu = false; state.notices.show("Search in chat", "Coming in the next round", 35f, Icons.Search) }
                        MenuDivider()
                        MenuItem("Clear chat", Icons.Trash, danger = true, enabled = bubbles.isNotEmpty()) {
                            menu = false
                            val before = bubbles.toList()
                            bubbles.clear()
                            state.notices.show("Chat cleared", "${before.size} messages", 35f, Icons.Trash) { bubbles.clear(); bubbles.addAll(before) }
                        }
                    }
                }
            },
        ) {
            item(key = "day") { Text("Today", style = Tint.type.label, color = c.ink3, modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), align = androidx.compose.ui.text.style.TextAlign.Center) }
            bubbles.forEachIndexed { i, b ->
                item(key = "b$i") {
                    // Flat chat (picked 24 December): theirs is plain text, yours a soft grey bubble.
                    // One to one, so the name is only read by TalkBack, not shown.
                    Box {
                        val anchor = rememberMenuAnchor()
                        ChatMessage(b.text, b.mine, anchor.modifier, sender = "Maya", showSender = false, onLongClick = { held = i; heldAt = anchor.bounds })
                        PopupMenu(held == i, { held = null }, anchor = heldAt, alignEnd = b.mine) {
                            MenuItem("Copy", Icons.Copy) {
                                held = null
                                scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("message", b.text))) }
                                state.notices.show("Copied", b.text.take(40), 35f, Icons.Copy)
                            }
                            MenuItem("Delete", Icons.Trash, danger = true) {
                                held = null
                                val at = bubbles.indexOf(b)
                                if (at >= 0) {
                                    bubbles.removeAt(at)
                                    state.notices.show("Message deleted", b.text.take(40), 35f, Icons.Trash) { bubbles.add(at.coerceAtMost(bubbles.size), b) }
                                }
                            }
                        }
                    }
                }
            }
        }
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(c.bg)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(Modifier.weight(1f).height(48.dp).clip(Tint.shapes.field).background(c.surface2).padding(horizontal = 18.dp), contentAlignment = Alignment.CenterStart) {
                if (draft.text.isEmpty()) Text("Message", style = Tint.type.body, color = c.ink3)
                BasicTextField(
                    state = draft, lineLimits = androidx.compose.foundation.text.input.TextFieldLineLimits.SingleLine,
                    textStyle = Tint.type.body.copy(color = c.ink), cursorBrush = SolidColor(c.accent),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = "Message" },
                )
            }
            Button("Send", {
                if (draft.text.isNotBlank()) {
                    bubbles.add(Bubble(true, draft.text.toString().trim()))
                    draft.clearText()
                    scope.launch {
                        kotlinx.coroutines.delay(900)
                        bubbles.add(Bubble(false, "Booked! Sending the details now."))
                    }
                }
            }, icon = Icons.Send, small = true, enabled = draft.text.isNotBlank())
        }
    }
}

