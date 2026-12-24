package dev.tint

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selectableGroup
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp

/* ---------------- choices: tick-only checkbox and radio rows, and a number rating (picked 24 December) ---------------- */

/** The tick at the end of a chosen row: it pops in and fades out. */
@Composable
private fun EndTick(on: Boolean) {
    val c = Tint.colors
    val s by animateFloatAsState(if (on) 1f else 0f, Tint.motion.spec(), label = "tick")
    Box(Modifier.size(24.dp), contentAlignment = Alignment.Center) {
        Icon(Icons.Check, tint = c.link, size = 22.dp, modifier = Modifier.graphicsLayer { scaleX = s; scaleY = s; alpha = s.coerceIn(0f, 1f) })
    }
}

@Composable
private fun ChoiceRow(label: String, subtitle: String?, on: Boolean, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = Tint.colors
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Tint.spacing.row)
            .graphicsLayer { alpha = if (enabled) 1f else .4f }
            .pressable(enabled = enabled, scale = .98f, role = null, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = Tint.type.row, maxLines = 2)
            if (subtitle != null) Text(subtitle, style = Tint.type.caption, color = c.ink2, maxLines = 2)
        }
        EndTick(on)
    }
}

/**
 * A row you turn on and off. The picked style has no box: a tick appears at the end when it's on.
 * Put rows in a [Group] (settings and forms) or a stack.
 */
@Composable
fun CheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, subtitle: String? = null, enabled: Boolean = true) =
    ChoiceRow(
        label, subtitle, checked, enabled,
        modifier.semantics(mergeDescendants = true) { toggleableState = ToggleableState(checked); this.role = Role.Checkbox },
    ) { onCheckedChange(!checked) }

/** One option of a single choice; the chosen one shows the tick. Wrap the rows in [RadioGroup]. */
@Composable
fun RadioRow(label: String, selected: Boolean, onSelect: () -> Unit, modifier: Modifier = Modifier, subtitle: String? = null, enabled: Boolean = true) =
    ChoiceRow(
        label, subtitle, selected, enabled,
        modifier.semantics(mergeDescendants = true) { this.selected = selected; this.role = Role.RadioButton },
        onSelect,
    )

/** Groups [RadioRow]s so TalkBack reads them as one choice. */
@Composable
fun RadioGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) =
    Column(modifier.semantics { selectableGroup() }) { content() }

/**
 * A 1 to [max] rating as round numbers (picked: Numbers). Good for mood, effort or how a place
 * was. [words] names each value ("Poor" ... "Great") and is shown under the numbers.
 */
@Composable
fun RatingNumbers(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    max: Int = 5,
    words: List<String>? = null,
) {
    val c = Tint.colors
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.semantics { selectableGroup() }, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (i in 1..max) {
                val on = i == value
                val bg by animateColorAsState(if (on) c.accent else c.surface2, label = "rate")
                val fg by animateColorAsState(if (on) c.onAccent else c.ink, label = "rateFg")
                Box(
                    Modifier
                        .size(48.dp)
                        .semantics {
                            selected = on; role = Role.RadioButton
                            contentDescription = words?.getOrNull(i - 1)?.let { "$i, $it" } ?: "$i of $max"
                        }
                        .pressable(scale = .88f, role = null) { onValueChange(i) }
                        .popOn(value, active = on)
                        .clip(CircleShape)
                        .background(bg),
                    contentAlignment = Alignment.Center,
                ) { Text("$i", style = Tint.type.bodyStrong, color = fg) }
            }
        }
        val word = words?.getOrNull(value - 1)
        if (word != null) Text(word, style = Tint.type.rowStrong)
    }
}
