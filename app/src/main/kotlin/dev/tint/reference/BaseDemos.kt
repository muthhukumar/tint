package dev.tint.reference

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import dev.tint.AccordionItem
import dev.tint.ActivityDay
import dev.tint.ActivityRow
import dev.tint.AddFileTile
import dev.tint.AvatarStack
import dev.tint.Button
import dev.tint.ButtonKind
import dev.tint.ChatMessage
import dev.tint.CheckRow
import dev.tint.CodeBlock
import dev.tint.CodeField
import dev.tint.DatePicker
import dev.tint.DetailsList
import dev.tint.DrawnPicture
import dev.tint.FileTile
import dev.tint.Icon
import dev.tint.IconButton
import dev.tint.Icons
import dev.tint.LoadingBar
import dev.tint.MediaCard
import dev.tint.NoteField
import dev.tint.PageDots
import dev.tint.PasswordField
import dev.tint.Person
import dev.tint.Quote
import dev.tint.RadioGroup
import dev.tint.RadioRow
import dev.tint.RatingNumbers
import dev.tint.ReorderColumn
import dev.tint.SelectCheck
import dev.tint.SelectionAction
import dev.tint.SelectionBar
import dev.tint.SelectionHeader
import dev.tint.SheetStop
import dev.tint.SkeletonBlur
import dev.tint.StepsHeader
import dev.tint.StopsSheet
import dev.tint.TagsField
import dev.tint.Text
import dev.tint.TextButton
import dev.tint.Tint
import dev.tint.TooltipCard
import dev.tint.codeSpan
import dev.tint.moved
import dev.tint.pressable
import dev.tint.rememberMenuAnchor
import dev.tint.rememberSelection
import dev.tint.rememberStopsSheetState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate

/** The 24 base components picked on 24 December, live, in the order of the lab. */
@OptIn(ExperimentalFoundationApi::class)
fun LazyListScope.baseComponentDemos(state: AppState) {
    item(key = "s-base") { Heading("Base components") }
    item(key = "b-btn") {
        Demo("Buttons", "Soft") {
            var saving by remember { mutableStateOf(false) }
            val hue = Tint.colors.userHue
            LaunchedEffect(saving) { if (saving) { delay(1600); saving = false; state.notices.show("Saved", null, hue) } }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(if (saving) "Saving" else "Save changes", { saving = true }, Modifier.fillMaxWidth(), loading = saving)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button("Cancel", {}, Modifier.weight(1f), kind = ButtonKind.Secondary)
                    Button("Duplicate", {}, Modifier.weight(1f), kind = ButtonKind.Secondary, icon = Icons.Copy)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton("Text button", {})
                    Spacer(Modifier.weight(1f))
                    IconButton(Icons.Plus, "Add", {}, filled = true)
                    Spacer(Modifier.padding(4.dp))
                    Button("Delete", {}, kind = ButtonKind.Danger, small = true, icon = Icons.Trash)
                }
            }
        }
    }
    item(key = "b-sel") {
        Demo("Checkbox and radio", "Tick only") {
            var picks by rememberSaveable { mutableStateOf(listOf(0, 2)) }
            var repeat by rememberSaveable { mutableIntStateOf(1) }
            listOf("Rent and bills", "Runs", "Birthdays").forEachIndexed { i, t ->
                CheckRow(t, i in picks, { on -> picks = if (on) picks + i else picks - i })
            }
            Text("Repeat", style = Tint.type.label, color = Tint.colors.ink2, modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
            RadioGroup { listOf("Never", "Every week", "Every month").forEachIndexed { i, t -> RadioRow(t, repeat == i, { repeat = i }) } }
        }
    }
    item(key = "b-date") {
        Demo("Date picker", "Month") {
            var day by rememberSaveable { mutableStateOf(LocalDate.now()) }
            DatePicker(day, { day = it })
        }
    }
    item(key = "b-pass") {
        Demo("Password", "Meter") { PasswordField(rememberTextFieldState("tint"), label = "New password", background = Tint.colors.surface) }
    }
    item(key = "b-otp") {
        Demo("Code entry", "Capsule") {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Enter the code we sent to •••• 4821", style = Tint.type.caption, color = Tint.colors.ink2)
                CodeField(rememberTextFieldState("2468"), onComplete = { state.notices.show("Code accepted", it, 150f) })
            }
        }
    }
    item(key = "b-area") {
        Demo("Long text", "Grows") { NoteField(rememberTextFieldState(), label = "Today’s note", placeholder = "What happened today?") }
    }
    item(key = "b-tags") {
        Demo("Tags", "Suggested") {
            var tags by rememberSaveable { mutableStateOf(listOf("Travel", "Lisbon")) }
            TagsField(tags, { tags = it }, suggestions = listOf("Food", "Family", "Work", "Running"))
        }
    }
    item(key = "b-rate") {
        Demo("Rating", "Numbers") {
            var r by rememberSaveable { mutableIntStateOf(4) }
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("How was Taberna da Rua?", style = Tint.type.caption, color = Tint.colors.ink2, modifier = Modifier.padding(bottom = 10.dp))
                RatingNumbers(r, { r = it }, words = listOf("Poor", "Fair", "Good", "Very good", "Great"))
            }
        }
    }
    item(key = "b-selm") {
        Demo("Selection mode", "Floating") {
            var items by remember { mutableStateOf(listOf("Oat milk", "Lemons", "Sourdough", "Tomatoes", "Coffee beans")) }
            val sel = rememberSelection<String>()
            Box(Modifier.fillMaxWidth().heightIn(min = 360.dp)) {
                Column(Modifier.padding(bottom = 64.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    if (sel.active) SelectionHeader(sel.count, items.size, { sel.end() }, { sel.selectAll(items) }, { sel.clear() }, Modifier.padding(bottom = 6.dp))
                    else Text("Press and hold a row to select", style = Tint.type.caption, color = Tint.colors.ink2, modifier = Modifier.padding(bottom = 8.dp, start = 4.dp).height(46.dp))
                    items.forEach { t ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                .background(if (sel.isSelected(t)) androidx.compose.ui.graphics.lerp(Tint.colors.surface2, Tint.colors.accent, .14f) else Tint.colors.surface2)
                                .pressable(scale = .98f, onLongClick = { sel.start(t) }) { if (sel.active) sel.toggle(t) }
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            if (sel.active) SelectCheck(sel.isSelected(t))
                            Text(t, style = Tint.type.row)
                        }
                    }
                    if (items.isEmpty()) TextButton("Bring them back", { items = listOf("Oat milk", "Lemons", "Sourdough", "Tomatoes", "Coffee beans") })
                }
                SelectionBar(
                    sel.active && sel.count > 0,
                    listOf(
                        SelectionAction("Pin", Icons.Pin) { state.notices.show("Pinned", "${sel.count} items", 85f, Icons.Pin); sel.end() },
                        SelectionAction("Archive", Icons.Archive) { items = items - sel.selected; sel.end() },
                        SelectionAction("Delete", Icons.Trash, danger = true) { items = items - sel.selected; sel.end() },
                    ),
                    Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
    item(key = "b-dots") {
        Demo("Page dots", "Stretch") {
            val pages = listOf("Welcome to Tint" to 265f, "Every thing has a colour" to 35f, "Springs, not curves" to 150f, "You’re ready" to 320f)
            val pager = rememberPagerState { pages.size }
            val scope = rememberCoroutineScope()
            HorizontalPager(pager, Modifier.fillMaxWidth().height(140.dp).clip(Tint.shapes.card), pageSpacing = 12.dp) { i ->
                val p = Tint.colors.hue(pages[i].second)
                Box(Modifier.fillMaxSize().background(p.surface).padding(18.dp), contentAlignment = Alignment.BottomStart) { Text(pages[i].first, style = Tint.type.cardTitle, color = p.ink) }
            }
            PageDots(pages.size, pager.currentPage, Modifier.align(Alignment.CenterHorizontally).padding(top = 6.dp)) { scope.launch { pager.animateScrollToPage(it) } }
        }
    }
    item(key = "b-acc") {
        Demo("Accordion", "Card") {
            var open by rememberSaveable { mutableIntStateOf(0) }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(
                    "Can I use Tint offline?" to "Yes. Everything is kept on your phone and syncs when you’re back online.",
                    "Who can see my things?" to "Only you, unless you share a thing with someone.",
                    "How do I change a colour?" to "Press and hold any card, then pick a colour from the menu.",
                ).forEachIndexed { i, (q, a) ->
                    AccordionItem(q, open == i, { open = if (open == i) -1 else i }, cardColor = Tint.colors.surface2) { Text(a, style = Tint.type.caption.copy(fontSize = Tint.type.row.fontSize * .95f), color = Tint.colors.ink2) }
                }
            }
        }
    }
    item(key = "b-wiz") {
        Demo("Multi-step header", "Bar") {
            var step by rememberSaveable { mutableIntStateOf(1) }
            val steps = listOf("Details", "Dates", "People", "Review")
            StepsHeader(steps, step)
            Text(listOf("Name your trip", "Pick the dates", "Who’s coming?", "Check and create")[step], style = Tint.type.rowStrong, modifier = Modifier.padding(vertical = 16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button("Back", { step-- }, Modifier.weight(1f), kind = ButtonKind.Secondary, enabled = step > 0)
                Button(if (step == steps.lastIndex) "Create" else "Next", { if (step < steps.lastIndex) step++ else state.notices.show("Trip created", "Lisbon", 35f) }, Modifier.weight(1f))
            }
        }
    }
    item(key = "b-tip") {
        Demo("Tooltip", "Card") {
            var show by rememberSaveable { mutableStateOf(false) }
            val anchor = rememberMenuAnchor()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                IconButton(Icons.Send, "Share", {}, filled = true)
                Spacer(Modifier.padding(4.dp))
                IconButton(Icons.Pin, "Pin", { show = !show }, filled = true, modifier = anchor.modifier)
                Spacer(Modifier.padding(4.dp))
                IconButton(Icons.More, "More", {}, filled = true)
            }
            TextButton(if (show) "Hide the tip" else "Show the tip", { show = !show }, Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp))
            TooltipCard(show, anchor.bounds, "Keep it on top", "Pinned things stay first on Today.", { show = false })
        }
    }
    item(key = "b-skel") {
        Demo("Skeleton", "Blur") {
            var loading by remember { mutableStateOf(true) }
            LaunchedEffect(loading) { if (loading) { delay(2500); loading = false } }
            SkeletonBlur(loading) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf(Person("Maya Chen", 35f) to "Booked the flat", Person("Jonas Berg", 265f) to "Boards arrive Thursday", Person("Ana Ruiz", 320f) to "Bringing Piranesi").forEach { (p, s) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            dev.tint.Avatar(p.initials, p.hue, size = 42.dp)
                            Column { Text(p.name, style = Tint.type.rowStrong); Text(s, style = Tint.type.caption, color = Tint.colors.ink2) }
                        }
                    }
                }
            }
            TextButton("Load again", { loading = true }, Modifier.padding(top = 6.dp))
        }
    }
    item(key = "b-sheet") {
        Demo("Bottom sheet with stops", "Stops") {
            val sheet = rememberStopsSheetState(SheetStop.Half)
            Box(Modifier.fillMaxWidth().height(380.dp).clip(Tint.shapes.group).background(Tint.colors.bg)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    repeat(4) { Box(Modifier.fillMaxWidth(listOf(.8f, .6f, .8f, .4f)[it]).height(10.dp).clip(androidx.compose.foundation.shape.CircleShape).background(Tint.colors.surface2)) }
                }
                StopsSheet(sheet, peekHeight = 84.dp, title = "Share sheet") {
                    Text("Share “Trip to Lisbon”", style = Tint.type.rowStrong, modifier = Modifier.padding(bottom = 12.dp))
                    AvatarStack(listOf(Person("Maya Chen", 35f), Person("Jonas Berg", 265f), Person("Ana Ruiz", 320f), Person("Run club", 150f)), size = 40.dp, ring = Tint.colors.sheet)
                    Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SheetStop.entries.forEach { s -> Button(s.name, { sheet.moveTo(s) }, Modifier.weight(1f), kind = if (sheet.stop == s) ButtonKind.Primary else ButtonKind.Secondary, small = true) }
                    }
                }
            }
        }
    }
    item(key = "b-load") {
        Demo("Loading indicator", "Bar") {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LoadingBar(Modifier.padding(start = 2.dp).fillMaxWidth(.12f), color = Tint.colors.ink2)
                    Text("Syncing 3 changes…", style = Tint.type.caption, color = Tint.colors.ink2)
                }
                Button("Uploading", {}, Modifier.fillMaxWidth(), loading = true)
                Column(Modifier.fillMaxWidth().clip(Tint.shapes.group).background(Tint.colors.surface2).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LoadingBar(Modifier.fillMaxWidth(.4f))
                    Text("Loading your things", style = Tint.type.rowStrong, modifier = Modifier.padding(top = 6.dp))
                    Text("This takes a second the first time.", style = Tint.type.caption, color = Tint.colors.ink2)
                }
            }
        }
    }
    item(key = "b-avs") {
        Demo("Avatar group", "Stack") {
            val people = listOf(Person("Maya Chen", 35f, online = true), Person("Jonas Berg", 265f), Person("Ana Ruiz", 320f), Person("Run club", 150f), Person("Sam Rivera", 200f), Person("Leo Park", 85f), Person("Iris Moe", 5f), Person("Tom Wu", 230f))
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                AvatarStack(people, ring = Tint.colors.surface)
                Text("${dev.tint.peopleSummary(people)} are on this trip", style = Tint.type.caption, color = Tint.colors.ink2)
            }
        }
    }
    item(key = "b-feed") {
        Demo("Activity feed", "Compact") {
            ActivityDay("Today")
            ActivityRow("You", "completed “Book flights”", "2h", 150f)
            ActivityRow("Maya", "commented on “Flat in Alfama”", "3h", 35f)
            ActivityRow("Jonas", "added “Brackets”", "5h", 265f)
            ActivityDay("Yesterday")
            ActivityRow("You", "pinned “Ideas”", "Wed", 85f)
            ActivityRow("Ana", "archived “Book swap”", "Wed", 200f)
        }
    }
    item(key = "b-media") {
        Demo("Media card", "Text on picture", bare = true) {
            MediaCard("Lisbon in March", subtitle = "12–18 March", badge = "6 photos", onClick = { state.notices.show("Lisbon in March", "6 photos", 35f) }) { DrawnPicture(35f) }
        }
    }
    item(key = "b-chat") {
        Demo("Chat", "Flat") {
            ChatMessage("Found a flat with a terrace, €96 a night.", mine = false, sender = "Maya")
            ChatMessage("Looks great. Book it!", mine = true)
            ChatMessage("Booked. I’ll send the address.", mine = false, sender = "Maya")
        }
    }
    item(key = "b-kv") {
        Demo("Details list", "Dotted") {
            DetailsList(listOf("Paid to" to "Taberna da Rua", "Amount" to "€86.40", "When" to "Thu 24 Dec, 21:10", "Split" to "3 people · €28.80 each", "Card" to "•••• 4821"))
        }
    }
    item(key = "b-file") {
        Demo("File row", "Tiles") {
            var progress by remember { mutableFloatStateOf(.62f) }
            LaunchedEffect(Unit) { while (progress < 1f) { delay(700); progress = (progress + .07f).coerceAtMost(1f) } }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FileTile("Lisbon-flights.pdf", "284 KB", 25f, Modifier.weight(1f))
                    FileTile("flat-photos.zip", "18.2 MB", 265f, Modifier.weight(1f), progress = progress.takeIf { it < 1f })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FileTile("budget.csv", "12 KB", 150f, Modifier.weight(1f))
                    AddFileTile({ state.notices.show("Pick a file", null, 265f, Icons.File) }, Modifier.weight(1f))
                }
            }
        }
    }
    item(key = "b-rich") {
        Demo("Rich text", "Outline") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Release notes", style = Tint.type.cardTitle)
                Text(buildAnnotatedString {
                    append("Pushing to "); withStyle(codeSpan()) { append("main") }
                    append(" runs "); withStyle(codeSpan()) { append("release-apk.yml") }; append(" and updates the app on your phone.")
                }, style = Tint.type.body)
                Quote("Ship small, ship often.")
                CodeBlock("PopupMenu(expanded, onDismiss) {\n  MenuItem(\"Pin\", Icons.Pin) { pin() }\n  MenuItem(\"Delete\", danger = true) { }\n}", language = "Kotlin", onCopy = { state.notices.show("Copied", "Kotlin", 265f, Icons.Copy) })
            }
        }
    }
    item(key = "b-reorder") {
        Demo("Reorder list", "Handle") {
            var rows by rememberSaveable { mutableStateOf(listOf("Book flights", "Find a flat", "Tram 28 tickets", "Dinner at Taberna", "Pack light")) }
            ReorderColumn(rows, { it }, { f, t -> rows = rows.moved(f, t) }) { t, _, handle ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 50.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)).background(Tint.colors.surface2).padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(t, style = Tint.type.row, modifier = Modifier.weight(1f))
                    Box(handle.padding(4.dp).heightIn(min = 44.dp).padding(horizontal = 10.dp), contentAlignment = Alignment.Center) { Icon(Icons.Grip, tint = Tint.colors.ink3, size = 20.dp) }
                }
            }
        }
    }
}
