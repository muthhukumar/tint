package dev.tint.reference

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import dev.tint.ActionSheet
import dev.tint.BottomDialog
import dev.tint.Button
import dev.tint.Chip
import dev.tint.Divider
import dev.tint.FullScreenSheet
import dev.tint.Group
import dev.tint.HoldToConfirm
import dev.tint.HueMark
import dev.tint.Icons
import dev.tint.InlineMessage
import dev.tint.InlineSelect
import dev.tint.ListRow
import dev.tint.MessageKind
import dev.tint.OutlinedField
import dev.tint.PinPad
import dev.tint.SectionLabel
import dev.tint.SelectOption
import dev.tint.SheetAction
import dev.tint.StepperRow
import dev.tint.Switch
import dev.tint.Text
import dev.tint.TextButton
import dev.tint.TimeInput
import dev.tint.Tint
import dev.tint.TintIcon
import dev.tint.oklch
import dev.tint.pressable
import kotlinx.coroutines.delay

private val kinds: List<Pair<String, TintIcon>> = listOf(
    "Trip" to Icons.Folder, "Health" to Icons.Pulse, "Money" to Icons.Card, "Books" to Icons.Book,
    "List" to Icons.Bag, "Home" to Icons.Layers, "Notes" to Icons.Note,
)

/* ---------------- create (full-screen sheet) ---------------- */

@Composable
fun CreateSheet(state: AppState) {
    val c = Tint.colors
    var name by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableIntStateOf(0) }
    var hue by rememberSaveable { mutableFloatStateOf(265f) }
    var remind by rememberSaveable { mutableStateOf(false) }
    var hour by rememberSaveable { mutableIntStateOf(9) }
    var minute by rememberSaveable { mutableIntStateOf(30) }
    var pm by rememberSaveable { mutableStateOf(false) }
    var every by rememberSaveable { mutableIntStateOf(1) }
    var tried by rememberSaveable { mutableStateOf(false) }
    fun close() { state.createOpen = false; name = ""; tried = false }
    fun create() {
        tried = true
        if (name.isBlank()) return
        state.create(name.trim(), kinds[kind].first, hue, kinds[kind].second)
        close()
    }
    FullScreenSheet(
        visible = state.createOpen,
        title = "New thing",
        onClose = ::close,
        action = { TextButton("Create", ::create) },
    ) {
        OutlinedField(
            "Name", name, { name = it },
            placeholder = "What is it?",
            error = if (tried && name.isBlank()) "Give it a name first" else null,
            helper = "You can rename it any time",
            background = c.sheet,
        )
        SectionLabel("Kind")
        FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            kinds.forEachIndexed { i, (k, ic) -> Chip(k, kind == i, { kind = i }, icon = ic) }
        }
        SectionLabel("Colour")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Sample.hues.forEach { h ->
                val on = h == hue
                Box(
                    Modifier
                        .size(44.dp)
                        .semantics { contentDescription = "Colour ${Sample.hues.indexOf(h) + 1}"; selected = on }
                        .pressable(scale = .86f) { hue = h }
                        .then(if (on) Modifier.border(2.dp, oklch(.7f, .15f, h), CircleShape) else Modifier)
                        .padding(5.dp)
                        .clip(CircleShape)
                        .background(oklch(.68f, .15f, h)),
                )
            }
        }
        SectionLabel("Preview")
        Group(inSheet = true) {
            ListRow(if (name.isBlank()) "Untitled" else name, subtitle = kinds[kind].first, leading = { HueMark(hue, kinds[kind].second) })
        }
        SectionLabel("Reminder")
        Group(inSheet = true) {
            ListRow("Remind me", trailing = { Switch(remind, { remind = it }, label = "Remind me") })
            if (remind) {
                Divider()
                Box(Modifier.padding(vertical = 14.dp)) {
                    TimeInput(hour, minute, pm, { h, m, p -> hour = h; minute = m; pm = p })
                }
                Divider()
                StepperRow("Repeat every", every, { every = it }, subtitle = if (every == 1) "Every day" else "Every $every days", range = 1..14)
            }
        }
        Button("Create", ::create, Modifier.fillMaxWidth().padding(top = 26.dp))
    }
}

/* ---------------- pay (hold to confirm) ---------------- */

private val currencies = listOf(SelectOption("EUR", "Euro", "€"), SelectOption("USD", "US dollar", "$"), SelectOption("GBP", "British pound", "£"), SelectOption("INR", "Indian rupee", "₹"))

@Composable
fun PaySheet(state: AppState) {
    val c = Tint.colors
    var amount by rememberSaveable { mutableStateOf("84.60") }
    var cur by rememberSaveable { mutableStateOf("EUR") }
    var people by rememberSaveable { mutableIntStateOf(3) }
    var paid by remember { mutableStateOf(false) }
    val sym = currencies.first { it.code == cur }.symbol
    val total = amount.replace(',', '.').toFloatOrNull()
    val each = total?.let { it / people }
    LaunchedEffect(paid) {
        if (paid) {
            delay(900)
            state.payOpen = false
            state.notices.show("Paid $sym%.2f".format(each ?: 0f), "Maya and Jonas were told", 35f, Icons.Check)
            delay(400)
            paid = false
        }
    }
    FullScreenSheet(visible = state.payOpen, title = "Split a bill", onClose = { state.payOpen = false }) {
        OutlinedField(
            "Amount", amount, { amount = it.filter { ch -> ch.isDigit() || ch == '.' || ch == ',' }.take(9) },
            prefix = sym, keyboardType = KeyboardType.Decimal,
            error = if (total == null) "Enter an amount like 24.50" else null,
            background = c.sheet,
        )
        Box(Modifier.padding(top = 14.dp)) { InlineSelect("Currency", currencies, cur, { cur = it }) }
        SectionLabel("Split")
        Group(inSheet = true) {
            StepperRow("People", people, { people = it }, subtitle = "Including you", range = 1..12)
        }
        Column(Modifier.fillMaxWidth().padding(vertical = 26.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Each pays", style = Tint.type.caption, color = c.ink2)
            Text(if (each != null) "$sym%.2f".format(each) else "—", style = Tint.type.pageTitle.copy(fontSize = Tint.type.pageTitle.fontSize * 1.3f))
        }
        if (total != null) {
            HoldToConfirm("Hold to pay $sym%.2f".format(each), "Paid", onConfirm = { paid = true })
            Text("Keep your finger down until it fills.", style = Tint.type.caption, color = c.ink3, modifier = Modifier.fillMaxWidth().padding(top = 10.dp), align = androidx.compose.ui.text.style.TextAlign.Center)
        } else {
            InlineMessage("Can’t pay yet", "Fix the amount above first.", MessageKind.Warning)
        }
    }
}

/* ---------------- lock (PIN) ---------------- */

@Composable
fun LockSheet(state: AppState) {
    var done by remember { mutableStateOf(false) }
    LaunchedEffect(done) {
        if (done) {
            delay(700)
            state.lockOpen = false
            state.notices.show("Unlocked", null, 150f, Icons.Lock)
            done = false
        }
    }
    FullScreenSheet(visible = state.lockOpen, title = "App lock", onClose = { state.lockOpen = false }) {
        Box(Modifier.fillMaxWidth().padding(top = 24.dp), contentAlignment = Alignment.Center) {
            PinPad(check = { it == "1234" }, onSuccess = { done = true }, hint = "The demo PIN is 1234")
        }
    }
}

/* ---------------- hold menu for a thing (action sheet) ---------------- */

@Composable
fun ThingMenu(state: AppState) {
    val id = state.menuFor
    // Keep the last thing so the sheet can animate out after it is closed.
    var last by remember { mutableStateOf<Thing?>(null) }
    val t = id?.let { state.thing(it) }
    if (t != null) last = t
    val shown = last
    fun close() { state.menuFor = null }
    fun leavePageIfOpen(thingId: Int) {
        val top = state.stack.last().route
        if (top is Route.ThingPage && top.id == thingId) state.pop()
    }
    ActionSheet(
        visible = t != null,
        onDismiss = ::close,
        header = shown?.let { s ->
            {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HueMark(s.hue, s.icon)
                    Column {
                        Text(s.title, style = Tint.type.rowStrong)
                        Text(s.detail, style = Tint.type.caption, color = Tint.colors.ink2)
                    }
                }
            }
        },
        hues = Sample.hues,
        selectedHue = shown?.hue,
        onHue = { h -> shown?.let { s -> state.update(s.id) { it.copy(hue = h) } } },
        actions = if (shown == null) emptyList() else listOf(
            SheetAction("Open", Icons.Open) { close(); if (state.stack.last().route != Route.ThingPage(shown.id)) state.push(Route.ThingPage(shown.id)) },
            SheetAction(if (shown.pinned) "Unpin" else "Pin", Icons.Pin) { state.update(shown.id) { it.copy(pinned = !it.pinned) }; close() },
            SheetAction("Duplicate", Icons.Copy) {
                close()
                state.create("${shown.title} copy", shown.kind, shown.hue, shown.icon)
            },
            SheetAction("Archive", Icons.Archive) { close(); leavePageIfOpen(shown.id); state.archive(shown.id) },
            SheetAction("Delete", Icons.Trash, danger = true) {
                close(); leavePageIfOpen(shown.id)
                val i = state.things.indexOfFirst { it.id == shown.id }
                if (i >= 0) {
                    val removed = state.things.removeAt(i)
                    state.notices.show("Deleted", removed.title, removed.hue, Icons.Trash) { state.things.add(i.coerceAtMost(state.things.size), removed) }
                }
            },
        ),
    )
}

/* ---------------- sign out (bottom dialog) ---------------- */

@Composable
fun SignOutDialog(state: AppState) {
    BottomDialog(
        visible = state.signOutOpen,
        title = "Sign out of Tint?",
        text = "Your things stay on this phone. You’ll need your email to sign back in.",
        confirmLabel = "Sign out",
        icon = Icons.SignOut,
        onConfirm = { state.signOutOpen = false; state.notices.show("Signed out (demo)", "Nothing was really changed", 25f, Icons.SignOut) },
        onDismiss = { state.signOutOpen = false },
    )
}
