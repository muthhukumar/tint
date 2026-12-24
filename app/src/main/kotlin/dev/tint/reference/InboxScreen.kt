package dev.tint.reference

import androidx.compose.animation.animateContentSize
import dev.tint.appear
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import dev.tint.Avatar
import dev.tint.ChipTabs
import dev.tint.Divider
import dev.tint.EmptyState
import dev.tint.Icons
import dev.tint.Page
import dev.tint.SectionLabel
import dev.tint.SwipeRow
import dev.tint.Text
import dev.tint.Tint
import dev.tint.pressable
import dev.tint.surface

@Composable
fun InboxScreen(state: AppState) {
    val c = Tint.colors
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val shown = state.messages.filter {
        when (filter) { 1 -> it.unread; 2 -> it.mention; else -> true }
    }
    val unread = state.messages.count { it.unread }
    Page(title = "Inbox", subtitle = if (unread > 0) "$unread unread" else "All read") {
        item(key = "filters") {
            ChipTabs(listOf("All", "Unread", "Mentions"), filter, { filter = it }, Modifier.padding(bottom = 4.dp))
        }
        if (shown.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    title = if (filter == 0) "Inbox zero" else "Nothing here",
                    text = if (filter == 0) "You’ve cleared everything. Enjoy the quiet." else "No messages match this filter.",
                    icon = Icons.Inbox, hue = c.userHue,
                )
            }
        }
        listOf(true to "Today", false to "Earlier").forEach { (isToday, label) ->
            val group = shown.filter { it.today == isToday }
            if (group.isNotEmpty()) {
                item(key = "label-$label") { SectionLabel(label, Modifier.animateItem()) }
                item(key = "group-$label") {
                    Column(Modifier.animateItem().appear(if (isToday) 0 else 1).fillMaxWidth().surface(c.surface, c.line, Tint.shapes.group).animateContentSize(Tint.motion.page())) {
                        group.forEachIndexed { i, m ->
                            if (i > 0) Divider(Modifier.padding(horizontal = 16.dp))
                            SwipeRow("Archive", Icons.Archive, c.hue(150f).mark, onSwiped = { state.archiveMessage(m.id) }) {
                                MessageRow(m) {
                                    val idx = state.messages.indexOfFirst { it.id == m.id }
                                    if (idx >= 0) state.messages[idx] = m.copy(unread = false)
                                    state.push(Route.Chat)
                                }
                            }
                        }
                    }
                }
            }
        }
        item(key = "hint") {
            Text("Swipe a message left to archive it.", style = Tint.type.caption, color = c.ink3, modifier = Modifier.padding(start = 4.dp, top = 14.dp))
        }
    }
}

@Composable
private fun MessageRow(m: Message, onClick: () -> Unit) {
    val c = Tint.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(c.surface)
            .pressable(scale = .98f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Avatar(m.initials, m.hue, size = 42.dp)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(m.from, style = Tint.type.rowStrong, maxLines = 1, modifier = Modifier.weight(1f))
                Text(m.time, style = Tint.type.caption, color = if (m.unread) c.ink else c.ink3)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(m.title, style = Tint.type.row, maxLines = 1, color = if (m.unread) c.ink else c.ink2, modifier = Modifier.weight(1f))
                if (m.unread) Box(Modifier.padding(start = 8.dp).size(9.dp).clip(CircleShape).background(c.hue(m.hue).accent))
            }
            Text(m.preview, style = Tint.type.caption, color = c.ink2, maxLines = 2, modifier = Modifier.padding(top = 2.dp))
        }
    }
}
