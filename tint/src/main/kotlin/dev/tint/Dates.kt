package dev.tint

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

/* ---------------- date picker: the whole month, with arrows to change it (picked 24 December) ---------------- */

/**
 * The days to draw for [month], Monday first: nulls for the blank places before the 1st, then
 * every day of the month.
 */
fun monthCells(month: YearMonth, firstDay: DayOfWeek = DayOfWeek.MONDAY): List<LocalDate?> {
    val lead = (month.atDay(1).dayOfWeek.value - firstDay.value + 7) % 7
    return List(lead) { null } + (1..month.lengthOfMonth()).map { month.atDay(it) }
}

/**
 * Pick a day from a month grid. Arrows move a month at a time and the grid slides with them;
 * today has a ring, the chosen day is filled. Each day reads as its full date in TalkBack.
 */
@Composable
fun DatePicker(
    selected: LocalDate,
    onSelect: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    today: LocalDate = LocalDate.now(),
    locale: Locale = Locale.getDefault(),
) {
    val c = Tint.colors
    var month by rememberSaveable { mutableStateOf(YearMonth.from(selected)) }
    val move = Tint.motion.page<IntOffset>()
    val fade = Tint.motion.page<Float>()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(Icons.Chevron, "Previous month", { month = month.minusMonths(1) }, modifier = Modifier.graphicsLayer { rotationZ = 180f })
            Text(
                "${month.month.getDisplayName(TextStyle.FULL, locale)} ${month.year}",
                style = Tint.type.rowStrong,
                modifier = Modifier.weight(1f).semantics { heading() },
                align = androidx.compose.ui.text.style.TextAlign.Center,
            )
            IconButton(Icons.Chevron, "Next month", { month = month.plusMonths(1) })
        }
        Row(Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            DayOfWeek.entries.forEach { d ->
                Text(d.getDisplayName(TextStyle.NARROW, locale), style = Tint.type.label, color = c.ink3, modifier = Modifier.weight(1f), align = androidx.compose.ui.text.style.TextAlign.Center)
            }
        }
        AnimatedContent(
            targetState = month,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInHorizontally(move) { it / 3 * dir } + fadeIn(fade)) togetherWith (slideOutHorizontally(move) { -it / 3 * dir } + fadeOut(fade))
            },
            label = "month",
        ) { m ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                monthCells(m).chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth()) {
                        for (i in 0 until 7) {
                            val day = week.getOrNull(i)
                            Box(Modifier.weight(1f).height(46.dp), contentAlignment = Alignment.Center) {
                                if (day != null) DayCell(day, day == selected, day == today, locale) { onSelect(day) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayCell(day: LocalDate, on: Boolean, isToday: Boolean, locale: Locale, onClick: () -> Unit) {
    val c = Tint.colors
    val bg by animateColorAsState(if (on) c.accent else Color.Transparent, label = "day")
    val label = "${day.dayOfWeek.getDisplayName(TextStyle.FULL, locale)} ${day.dayOfMonth} ${day.month.getDisplayName(TextStyle.FULL, locale)}" + if (isToday) ", today" else ""
    Box(
        Modifier
            .size(42.dp)
            .semantics(mergeDescendants = true) { contentDescription = label; selected = on }
            .pressable(scale = .88f, role = null, onClick = onClick)
            .popOn(on, active = on)
            .clip(CircleShape)
            .background(bg)
            .then(if (isToday && !on) Modifier.border(1.5.dp, c.ink2, CircleShape) else Modifier),
        contentAlignment = Alignment.Center,
    ) { Text("${day.dayOfMonth}", style = if (on || isToday) Tint.type.rowStrong else Tint.type.row, color = if (on) c.onAccent else c.ink) }
}
