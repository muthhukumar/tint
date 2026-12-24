package dev.tint.reference

import androidx.compose.foundation.text.input.rememberTextFieldState
import dev.tint.MenuSelect
import dev.tint.IconButton
import dev.tint.MenuChoice
import dev.tint.MenuDivider
import dev.tint.MenuItem
import dev.tint.PopupMenu
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.tint.AgendaItem
import dev.tint.AgendaStrip
import dev.tint.Badge
import dev.tint.ChipTabs
import dev.tint.DownloadButton
import dev.tint.DownloadState
import dev.tint.EmptyState
import dev.tint.ExpandingSearch
import dev.tint.Flashcard
import dev.tint.Gauge
import dev.tint.Icons
import dev.tint.InlineMessage
import dev.tint.InlineSelect
import dev.tint.LineChart
import dev.tint.MessageKind
import dev.tint.OutlinedField
import dev.tint.Page
import dev.tint.PermissionCard
import dev.tint.PinPad
import dev.tint.SectionLabel
import dev.tint.SelectOption
import dev.tint.StatTile
import dev.tint.StepperRow
import dev.tint.StepsBar
import dev.tint.TaskRow
import dev.tint.Text
import dev.tint.ThinSlider
import dev.tint.TimeInput
import dev.tint.TimerRing
import dev.tint.Tint
import dev.tint.Chip
import dev.tint.surface
import kotlinx.coroutines.delay

/** Every lab component, in the variant picked (round 3, and the base components on 24 December), live and interactive. */
@Composable
fun ComponentsPage(state: AppState) {
    val c = Tint.colors
    val uh = c.userHue
    Page(title = "Components", subtitle = "46 picks, live", onBack = { state.pop() }) {
        item(key = "s-inputs") { Heading("Inputs") }
        item(key = "field") {
            Demo("Text field", "Outlined") {
                val email = rememberTextFieldState()
                val v = email.text
                OutlinedField("Email", email, placeholder = "you@example.com", error = if (v.isNotEmpty() && '@' !in v) "That doesn’t look like an email" else null, helper = "We never share it", background = c.surface)
            }
        }
        item(key = "search") {
            Demo("Search", "Icon that expands") {
                val q = rememberTextFieldState()
                var open by rememberSaveable { mutableStateOf(false) }
                ExpandingSearch("Library", q, open, { open = it })
            }
        }
        item(key = "select") {
            Demo("Select", "Inline") {
                var cur by rememberSaveable { mutableStateOf("EUR") }
                InlineSelect("Currency", listOf(SelectOption("EUR", "Euro", "€"), SelectOption("USD", "US dollar", "$"), SelectOption("GBP", "British pound", "£")), cur, { cur = it })
                Text("Menu variant", style = Tint.type.caption, color = Tint.colors.ink2, modifier = Modifier.padding(top = 14.dp, bottom = 6.dp))
                MenuSelect("Currency", listOf(SelectOption("EUR", "Euro", "€"), SelectOption("USD", "US dollar", "$"), SelectOption("GBP", "British pound", "£")), cur, { cur = it })
            }
        }
        item(key = "chips") {
            Demo("Filter chips", "Solid") {
                var on by rememberSaveable { mutableStateOf(setOf(0)) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Unread", "Starred", "Files").forEachIndexed { i, l -> Chip(l, i in on, { on = if (i in on) on - i else on + i }) }
                }
            }
        }
        item(key = "tabs") {
            Demo("Tabs", "Chips") {
                var t by rememberSaveable { mutableIntStateOf(0) }
                ChipTabs(listOf("Overview", "Tasks", "Files", "Activity"), t, { t = it })
            }
        }
        item(key = "slider") {
            Demo("Slider", "Thin") {
                var v by rememberSaveable { mutableFloatStateOf(60f) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Volume", style = Tint.type.row, modifier = Modifier.padding(end = 14.dp))
                    ThinSlider(v, { v = it }, 0f..100f, Modifier.weight(1f), label = "Volume")
                    Text("${v.toInt()}", style = Tint.type.rowStrong, modifier = Modifier.padding(start = 14.dp))
                }
            }
        }
        item(key = "stepper") {
            Demo("Stepper", "Settings row") {
                var n by rememberSaveable { mutableIntStateOf(2) }
                StepperRow("Guests", n, { n = it }, subtitle = "Up to 8", range = 1..8)
            }
        }
        item(key = "time") {
            Demo("Time picker", "Type it") {
                var h by rememberSaveable { mutableIntStateOf(7) }
                var m by rememberSaveable { mutableIntStateOf(45) }
                var pm by rememberSaveable { mutableStateOf(false) }
                TimeInput(h, m, pm, { a, b, p -> h = a; m = b; pm = p })
            }
        }
        item(key = "pin") {
            Demo("PIN pad", "Round") {
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PinPad(check = { it == "1234" }, onSuccess = {}, hint = "Try 1234")
                }
            }
        }

        item(key = "s-feedback") { Heading("Feedback and progress") }
        item(key = "alert") {
            Demo("Inline message", "Tinted") {
                var shown by rememberSaveable { mutableStateOf(true) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (shown) InlineMessage("Sync paused", "You’re offline. Changes will upload when you’re back.", MessageKind.Warning, action = "Try again", onAction = { state.notices.show("Still offline", null, 75f, Icons.Warn) }, onDismiss = { shown = false })
                    InlineMessage("Backup complete", "All 214 items are safe.", MessageKind.Success)
                    InlineMessage("Card declined", "Check the number or use another card.", MessageKind.Error)
                }
            }
        }
        item(key = "menu") {
            Demo("Popup menu", "Anchored") {
                var open by rememberSaveable { mutableStateOf(false) }
                var sort by rememberSaveable { mutableIntStateOf(0) }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Opens from the button, never from the bottom.", style = Tint.type.caption, color = c.ink2, modifier = Modifier.weight(1f))
                    Box {
                        IconButton(Icons.More, "Open menu", { open = true }, filled = true)
                        PopupMenu(expanded = open, onDismiss = { open = false }) {
                            MenuChoice("Sort", listOf("Recent", "A–Z"), sort, { sort = it })
                            MenuDivider()
                            MenuItem("Rename", Icons.Pen) { open = false; state.notices.show("Rename", "From the menu", c.userHue, Icons.Pen) }
                            MenuItem("Pin", Icons.Pin) { open = false; state.notices.show("Pinned", "From the menu", c.userHue, Icons.Pin) }
                            MenuDivider()
                            MenuItem("Delete", Icons.Trash, danger = true) { open = false; state.notices.show("Nothing deleted", "It’s a demo", 25f, Icons.Trash) }
                        }
                    }
                }
            }
        }
        item(key = "empty") {
            Demo("Empty state", "Illustrated") { EmptyState("No notes yet", "Notes you write show up here.", Icons.Note, 320f, action = "New note") }
        }
        item(key = "perm") {
            Demo("Permission ask", "Card", bare = true) {
                PermissionCard("Use your location?", "To suggest places near you. Only while the app is open.", Icons.Pin, 200f, {}, {})
            }
        }
        item(key = "badge") {
            Demo("Badges", "Soft") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Badge("New", 265f); Badge("3 due", 35f); Badge("Done", 150f); Badge("Beta", 320f)
                }
            }
        }
        item(key = "ring") {
            Demo("Progress ring", "Gauge") {
                var p by rememberSaveable { mutableFloatStateOf(.62f) }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    Gauge(p, 150f, size = 120.dp, label = "of goal")
                    ThinSlider(p, { p = it }, 0f..1f, Modifier.weight(1f), step = .01f, label = "Goal")
                }
            }
        }
        item(key = "bar") {
            Demo("Progress bar", "Steps") {
                var done by rememberSaveable { mutableFloatStateOf(2.4f) }
                LaunchedEffect(Unit) { while (true) { delay(700); done = if (done >= 5f) 0f else done + .3f } }
                StepsBar(5, done, uh, title = "Uploading photos", detail = "${done.toInt()} of 5")
            }
        }
        item(key = "dl") {
            Demo("Update button", "Fill") {
                var st by rememberSaveable { mutableStateOf(DownloadState.Idle) }
                var p by rememberSaveable { mutableFloatStateOf(0f) }
                LaunchedEffect(st) {
                    if (st == DownloadState.Running) { while (p < 1f) { delay(80); p = (p + .03f).coerceAtMost(1f) }; st = DownloadState.Done }
                }
                DownloadButton(st, p, { if (st == DownloadState.Idle) st = DownloadState.Running else { st = DownloadState.Idle; p = 0f } })
            }
        }
        item(key = "task") {
            Demo("Task row", "Circle") {
                var a by rememberSaveable { mutableStateOf(true) }
                var b by rememberSaveable { mutableStateOf(false) }
                Column {
                    TaskRow("Book flights", a, { a = !a }, detail = "Today")
                    TaskRow("Renew passport", b, { b = !b }, detail = "Friday", divider = true)
                }
            }
        }
        item(key = "timer") {
            Demo("Timer", "Ring") {
                var left by rememberSaveable { mutableIntStateOf(25 * 60) }
                var running by rememberSaveable { mutableStateOf(false) }
                LaunchedEffect(running) { while (running && left > 0) { delay(1000); left-- }; if (left == 0) running = false }
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TimerRing(left, 25 * 60, running, { running = !running }, { running = false; left = 25 * 60 }, 25f)
                }
            }
        }
        item(key = "flash") {
            Demo("Flashcard", "Reveal", bare = true) {
                var shown by rememberSaveable { mutableStateOf(false) }
                Flashcard("What does “saudade” mean?", "A deep longing for something or someone you love and have lost.", shown, { shown = true }, 35f, onGrade = { shown = false })
            }
        }

        item(key = "s-data") { Heading("Data and content") }
        item(key = "chart") {
            Demo("Chart", "Line") { LineChart(listOf(12f, 18f, 15f, 22f, 19f, 27f, 31f), listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"), uh, title = "Visits") }
        }
        item(key = "stat") {
            Demo("Stat tiles", "With change", bare = true) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("Revenue", "€8.4k", 14f, Modifier.weight(1f), spark = listOf(3f, 4f, 3.5f, 5f, 6f))
                    StatTile("Churn", "2.1%", 6f, Modifier.weight(1f), goodWhenUp = false, spark = listOf(1.8f, 1.9f, 2f, 2.2f, 2.1f))
                }
            }
        }
        item(key = "cal") {
            Demo("Calendar", "Agenda") {
                var d by rememberSaveable { mutableIntStateOf(1) }
                val days = listOf(
                    dev.tint.AgendaDay("Tue", 22, listOf(dev.tint.AgendaEvent("12:30", "Lunch", "Café Lume", 320f, 60))),
                    dev.tint.AgendaDay("Wed", 23, listOf(dev.tint.AgendaEvent("8:00", "Intervals", "Track", 150f, 40), dev.tint.AgendaEvent("11:00", "Review", "Room 4", 265f, 45))),
                    dev.tint.AgendaDay("Thu", 24, listOf(dev.tint.AgendaEvent("10:00", "Delivery", "Home", 200f, 120))),
                    dev.tint.AgendaDay("Fri", 25, emptyList()),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AgendaStrip(days, d, { d = it })
                    if (days[d].events.isEmpty()) Text("Nothing planned", style = Tint.type.caption, color = c.ink2, modifier = Modifier.padding(8.dp))
                    days[d].events.forEach { AgendaItem(it) }
                }
            }
        }
        baseComponentDemos(state)
        item(key = "end") {
            Text("Change the look in You → Appearance; every component follows.", style = Tint.type.caption, color = c.ink3, modifier = Modifier.padding(top = 18.dp, start = 4.dp))
        }
    }
}

@Composable
internal fun Heading(text: String) =
    Text(text, style = Tint.type.sectionTitle, modifier = Modifier.padding(top = 26.dp, bottom = 4.dp, start = 2.dp))

@Composable
internal fun Demo(name: String, variant: String, bare: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val c = Tint.colors
    Column(Modifier.padding(top = 10.dp)) {
        Row(Modifier.padding(start = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(name, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = c.ink2)
            Badge(variant, c.userHue)
        }
        // Components that are cards themselves sit on the page directly.
        if (bare) Column(Modifier.fillMaxWidth(), content = content)
        else Column(Modifier.fillMaxWidth().surface(c.surface, c.line, Tint.shapes.group).padding(16.dp), content = content)
    }
}

