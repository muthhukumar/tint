package dev.tint.reference

import android.content.ClipData
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.unit.dp
import dev.tint.Avatar
import dev.tint.Badge
import dev.tint.Button
import dev.tint.ButtonKind
import dev.tint.CheckRow
import dev.tint.ChoiceStyle
import dev.tint.HueBar
import dev.tint.Icons
import dev.tint.InlineMessage
import dev.tint.MessageKind
import dev.tint.MessageStyle
import dev.tint.MorphClose
import dev.tint.ObjectCard
import dev.tint.PermissionCard
import dev.tint.PermissionStyle
import dev.tint.RadioGroup
import dev.tint.RadioRow
import dev.tint.ReorderColumn
import dev.tint.ReorderStyle
import dev.tint.SearchHeader
import dev.tint.SearchStyle
import dev.tint.Segmented
import dev.tint.Skeleton
import dev.tint.SkeletonStyle
import dev.tint.Text
import dev.tint.TextButton
import dev.tint.Tint
import dev.tint.TintConfig
import dev.tint.TopBarStyle
import dev.tint.morphOrigin
import dev.tint.moved
import dev.tint.surface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** One component of round 5: its name, the variant chosen and what to try. */
private class PickSpec<E : Enum<E>>(val name: String, val options: List<E>, val get: (TintConfig) -> E, val set: TintConfig.(E) -> TintConfig) {
    fun chosen(c: TintConfig): String = get(c).name
}

private val SPECS = listOf(
    PickSpec("Card close", MorphClose.entries, { it.morphClose }, { copy(morphClose = it) }),
    PickSpec("Skeleton", SkeletonStyle.entries, { it.skeleton }, { copy(skeleton = it) }),
    PickSpec("Search", SearchStyle.entries, { it.search }, { copy(search = it) }),
    PickSpec("Inline message", MessageStyle.entries, { it.message }, { copy(message = it) }),
    PickSpec("Permission ask", PermissionStyle.entries, { it.permission }, { copy(permission = it) }),
    PickSpec("Checkbox and radio", ChoiceStyle.entries, { it.choice }, { copy(choice = it) }),
    PickSpec("Reorder list", ReorderStyle.entries, { it.reorder }, { copy(reorder = it) }),
)

/** Round 6 (24 December): the top bar once a page scrolls under it. Solid is the old look, kept to compare. */
private val TOP_BAR = PickSpec("Top bar", TopBarStyle.entries, { it.topBar }, { copy(topBar = it) })

/** The line to paste back: the round-6 pick, then every round-5 component, as chosen now. */
internal fun picksLine(c: TintConfig): String =
    "Tint picks, round 6: ${TOP_BAR.name} ${TOP_BAR.chosen(c)}. Round 5: " + SPECS.joinToString(", ") { "${it.name} ${it.chosen(c)}" } + "."

/**
 * Round 5 (24 December): seven components, three new variants each, tried live. A choice applies
 * across the whole app at once (search on Today, ticks in forms, every card's close), and is saved.
 */
fun LazyListScope.roundFivePicks(state: AppState) {
    item(key = "p-head") { PicksHeader(state) }
    item(key = "p-topbar") {
        Pick(state, TOP_BAR, "Scroll this page a little to see the bar. Fade dissolves rows under it, Float turns it into a capsule like the dock, Tuck slides it away as you scroll down and brings it back when you scroll up. Every page follows the pick.") {
            Text("Pages with buttons in the bar", style = Tint.type.caption, color = Tint.colors.ink2, modifier = Modifier.padding(start = 2.dp, bottom = 6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button("Calendar", { state.push(Route.Calendar) }, kind = ButtonKind.Secondary, small = true, icon = Icons.Calendar)
                Button("Insights", { state.push(Route.Insights) }, kind = ButtonKind.Secondary, small = true, icon = Icons.Chart)
            }
        }
    }
    item(key = "p-head5") {
        Column(Modifier.padding(top = 8.dp)) {
            Heading("Round 5")
            Text("All seven are picked and are the defaults now. The switches stay so you can compare.", style = Tint.type.caption, color = Tint.colors.ink2, modifier = Modifier.padding(start = 2.dp))
        }
    }
    item(key = "p-close") {
        Pick(state, SPECS[0], "Open the card, then go back: try the arrow at the top and a back swipe.", bare = true) {
            val t = state.things.first()
            ObjectCard(
                hue = t.hue, icon = t.icon, kind = t.kind, title = t.title, big = true,
                modifier = Modifier.fillMaxWidth().morphOrigin(state.origins, "pick:${t.id}", Tint.shapes.cardRadius),
                onClick = { state.push(Route.ThingPage(t.id), origin = "pick:${t.id}") },
            ) {
                Text(t.detail, style = Tint.type.caption, color = Tint.colors.ink2, modifier = Modifier.padding(top = 6.dp), maxLines = 1)
                Spacer(Modifier.height(18.dp))
                if (t.tasks.isNotEmpty()) HueBar(t.progress, t.hue)
            }
        }
    }
    item(key = "p-skel") {
        Pick(state, SPECS[1], "Frost now has Glow’s colour, with one sweeping sheen and no pulsing. Load again to watch it once more.") {
            var loading by remember { mutableStateOf(true) }
            LaunchedEffect(loading) { if (loading) { delay(2200); loading = false } }
            Skeleton(loading) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    listOf(Triple("Maya Chen", "Booked the flat in Alfama", 35f), Triple("Jonas Berg", "Boards arrive Thursday", 265f), Triple("Ana Ruiz", "Bringing Piranesi", 320f)).forEach { (n, s, h) ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Avatar(n.split(" ").joinToString("") { it.take(1) }, h, size = 42.dp)
                            Column { Text(n, style = Tint.type.rowStrong); Text(s, style = Tint.type.caption, color = Tint.colors.ink2) }
                        }
                    }
                }
            }
            TextButton("Load again", { loading = true }, Modifier.padding(top = 6.dp))
        }
    }
    item(key = "p-search") {
        Pick(state, SPECS[2], "Tap the search. Recent searches show while it's empty. Today uses the same one.") {
            val q = rememberTextFieldState()
            var open by rememberSaveable { mutableStateOf(false) }
            val all = listOf("Trip to Lisbon", "Receipts 2026", "Run club", "Reading list", "Kitchen shelves")
            SearchHeader("Library", q, open, { open = it }, recent = listOf("Lisbon", "Receipts", "Run club"))
            val text = q.text.toString()
            if (open && text.isNotBlank()) Column(Modifier.padding(top = 10.dp)) {
                val hits = all.filter { it.contains(text, true) }
                if (hits.isEmpty()) Text("Nothing called “$text”", style = Tint.type.caption, color = Tint.colors.ink2, modifier = Modifier.padding(8.dp))
                hits.forEach { Text(it, style = Tint.type.row, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) }
            }
        }
    }
    item(key = "p-msg") {
        Pick(state, SPECS[3], "Dismiss the first one; Show again brings it back. Outline opens when tapped.") {
            var round by rememberSaveable { mutableIntStateOf(0) }
            var shown by rememberSaveable { mutableStateOf(true) }
            key(state.config.message, round) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (shown) InlineMessage("Sync paused", "You’re offline. Changes upload when you’re back.", MessageKind.Warning, action = "Try again", onAction = { state.notices.show("Still offline", null, 75f, Icons.Warn) }, onDismiss = { shown = false })
                    InlineMessage("Backup complete", "All 214 items are safe on this phone.", MessageKind.Success)
                    InlineMessage("Card declined", "Check the number or use another card.", MessageKind.Error, action = "Use another card", onAction = {})
                }
            }
            if (!shown) TextButton("Show again", { shown = true; round++ }, Modifier.padding(top = 6.dp))
        }
    }
    item(key = "p-perm") {
        Pick(state, SPECS[4], "Tap Allow to see the confirmation; Reset asks again.", bare = true) {
            var granted by rememberSaveable { mutableStateOf(false) }
            PermissionCard(
                "Turn on reminders?", "So Tint can remind you before a bill is due. Nothing else.", Icons.Bell, 75f,
                onAllow = { granted = true }, onLater = { state.notices.show("Maybe later", "You can turn it on in Settings", 75f, Icons.Bell) },
                granted = granted, what = "Reminders",
            )
            if (granted) TextButton("Reset", { granted = false }, Modifier.padding(top = 6.dp))
        }
    }
    item(key = "p-choice") {
        Pick(state, SPECS[5], "Tick a few and change the repeat; the chosen ones should be obvious at a glance.") {
            var picks by rememberSaveable { mutableStateOf(listOf(0, 2)) }
            var repeat by rememberSaveable { mutableIntStateOf(1) }
            listOf("Rent and bills" to "Monthly", "Runs" to null, "Birthdays" to "From your contacts").forEachIndexed { i, (t, sub) ->
                CheckRow(t, i in picks, { on -> picks = if (on) picks + i else picks - i }, subtitle = sub)
            }
            Text("Repeat", style = Tint.type.label, color = Tint.colors.ink2, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp, start = 4.dp))
            RadioGroup { listOf("Never", "Every week", "Every month").forEachIndexed { i, t -> RadioRow(t, repeat == i, { repeat = i }) } }
        }
    }
    item(key = "p-reorder") {
        Pick(state, SPECS[6], "Lift: press and hold a row. Ranked: drag the handle. Arrows: tap up or down.") {
            var rows by rememberSaveable { mutableStateOf(listOf("Book flights", "Find a flat", "Tram 28 tickets", "Dinner at Taberna", "Pack light")) }
            ReorderColumn(rows, { it }, { f, t -> rows = rows.moved(f, t) }) { t, _ ->
                Text(t, style = Tint.type.row, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PicksHeader(state: AppState) {
    val c = Tint.colors
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val line = picksLine(state.config)
    Column(Modifier.padding(top = 8.dp)) {
        Heading("Round 6")
        Text("New: how the top bar looks once a page scrolls. Solid is how it looked until now. Copy picks gives the line for what’s on.", style = Tint.type.caption, color = c.ink2, modifier = Modifier.padding(start = 2.dp, bottom = 12.dp))
        Column(Modifier.fillMaxWidth().surface(c.surface, c.line, Tint.shapes.group).padding(16.dp)) {
            Text(line, style = Tint.type.caption, color = c.ink)
            Button("Copy picks", {
                scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText("Tint picks", line))) }
                state.notices.show("Picks copied", "Paste them in our chat", c.userHue, Icons.Copy)
            }, Modifier.padding(top = 12.dp), kind = ButtonKind.Secondary, small = true, icon = Icons.Copy)
        }
    }
}

@Composable
private fun <E : Enum<E>> Pick(state: AppState, spec: PickSpec<E>, hint: String, bare: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val c = Tint.colors
    val current = spec.get(state.config)
    Column(Modifier.padding(top = 18.dp)) {
        Row(Modifier.padding(start = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(spec.name, style = Tint.type.rowStrong)
            Badge(current.name, c.userHue)
        }
        Segmented(spec.options.map { it.name }, spec.options.indexOf(current), { state.applyConfig(spec.set(state.config, spec.options[it])) })
        Text(hint, style = Tint.type.caption, color = c.ink2, modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 10.dp))
        if (bare) Column(Modifier.fillMaxWidth(), content = content)
        else Column(Modifier.fillMaxWidth().surface(c.surface, c.line, Tint.shapes.group).padding(16.dp), content = content)
    }
}
