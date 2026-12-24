package dev.tint

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

/* ---------------- people: avatar group (Stack) and activity feed (Compact), picked 24 December ---------------- */

/** Someone shown in an avatar group. [online] adds a small green dot. */
data class Person(val name: String, val hue: Float, val online: Boolean = false) {
    val initials: String get() = name.split(' ').filter { it.isNotEmpty() }.take(2).joinToString("") { it.first().uppercase() }
}

/** "Maya, Jonas and 6 others": the first two names, then how many more. */
fun peopleSummary(people: List<Person>): String {
    val first = people.map { it.name.substringBefore(' ') }
    return when (people.size) {
        0 -> ""
        1 -> first[0]
        2 -> "${first[0]} and ${first[1]}"
        else -> "${first[0]}, ${first[1]} and ${people.size - 2} ${if (people.size == 3) "other" else "others"}"
    }
}

/**
 * Overlapping avatars with "+3" at the end (picked: Stack). Each avatar has a ring in the page
 * colour ([ring]: the colour behind the group) so they read as separate. TalkBack reads the whole group as one line.
 */
@Composable
fun AvatarStack(people: List<Person>, modifier: Modifier = Modifier, max: Int = 5, size: Dp = 44.dp, ring: Color = Tint.colors.bg) {
    val c = Tint.colors
    val shown = people.take(max)
    val more = people.size - shown.size
    // Negative spacing overlaps them and keeps the group's width true, so it centres properly.
    Row(modifier.clearAndSetSemantics { contentDescription = peopleSummary(people) }, horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
        shown.forEachIndexed { i, p ->
            Box(Modifier.zIndex((shown.size - i).toFloat())) {
                Avatar(p.initials, p.hue, size = size, modifier = Modifier.border(3.dp, ring, CircleShape))
                if (p.online) Box(Modifier.align(Alignment.BottomEnd).size(12.dp).border(2.5.dp, ring, CircleShape).clip(CircleShape).background(c.ok))
            }
        }
        if (more > 0) Box(
            Modifier.size(size).border(3.dp, ring, CircleShape).clip(CircleShape).background(c.surface2),
            contentAlignment = Alignment.Center,
        ) { Text("+$more", style = Tint.type.label, color = c.ink2) }
    }
}

/** The day label above a group of activity rows. */
@Composable
fun ActivityDay(label: String, modifier: Modifier = Modifier) =
    Text(label, style = Tint.type.label, color = Tint.colors.ink3, modifier = modifier.padding(top = 10.dp, bottom = 2.dp).semantics { heading() })

/**
 * One line of activity (picked: Compact): a dot in the thing's colour, who did what, and when.
 * Fits a lot on a screen; for comments, show them on the thing itself.
 */
@Composable
fun ActivityRow(who: String, what: String, time: String, hue: Float, modifier: Modifier = Modifier) {
    val c = Tint.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = 32.dp).semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(c.hue(hue).accent))
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = c.ink, fontWeight = Tint.type.rowStrong.fontWeight)) { append(who) }
                append(" $what")
            },
            style = Tint.type.row.copy(fontSize = Tint.type.caption.fontSize * 1.08f), color = c.ink2, maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        Text(time, style = Tint.type.caption, color = c.ink3, maxLines = 1)
    }
}
