package dev.tint

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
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

/* ---------------- choices: checkbox and radio rows, and a number rating ---------------- */

/**
 * How a chosen option shows (round 5, 25 December; the tick alone was not clear enough):
 * - [Tinted]: the chosen row fills with your colour, its label turns bold and a tick draws in at the end.
 * - [Filled]: a box (or ring) at the start fills with your colour and the tick draws itself in it.
 * - [Tiles]: every option is its own tile; the chosen one gets a ring in your colour and a filled tick.
 */
enum class ChoiceStyle { Tinted, Filled, Tiles }

/** A tick that draws itself along its stroke as [progress] goes from 0 to 1. */
@Composable
fun TickMark(progress: Float, color: Color, modifier: Modifier = Modifier, stroke: Dp = 2.2.dp) {
    Canvas(modifier) {
        val path = Path().apply {
            moveTo(size.width * .2f, size.height * .53f)
            lineTo(size.width * .42f, size.height * .74f)
            lineTo(size.width * .8f, size.height * .3f)
        }
        val m = PathMeasure().apply { setPath(path, false) }
        val part = Path()
        m.getSegment(0f, m.length * progress.coerceIn(0f, 1f), part, true)
        drawPath(part, color, style = Stroke(stroke.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** The start control for [ChoiceStyle.Filled]: a rounded box for checks, a ring for radios. */
@Composable
private fun FilledMark(on: Float, radio: Boolean) {
    val c = Tint.colors
    val p = c.hue(c.userHue)
    val shape = if (radio) CircleShape else RoundedCornerShape(7.dp)
    val ring = lerp(c.ink3, p.accent, on)
    Box(Modifier.size(24.dp).clip(shape).border(2.dp, ring, shape), contentAlignment = Alignment.Center) {
        if (radio) Box(Modifier.size(12.dp).graphicsLayer { scaleX = on; scaleY = on }.clip(CircleShape).background(p.accent))
        else {
            Box(Modifier.matchParentSize().graphicsLayer { alpha = on }.background(p.accent))
            TickMark(on, p.onAccent, Modifier.size(18.dp), stroke = 2.4.dp)
        }
    }
}

/** The end mark for [ChoiceStyle.Tiles]: an empty ring that fills with your colour and a tick. */
@Composable
private fun TileMark(on: Float) {
    val c = Tint.colors
    val p = c.hue(c.userHue)
    Box(
        Modifier.size(24.dp).clip(CircleShape).border(2.dp, lerp(c.line2, p.accent, on), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.matchParentSize().graphicsLayer { scaleX = on; scaleY = on; alpha = on }.clip(CircleShape).background(p.accent))
        TickMark(on, p.onAccent, Modifier.size(18.dp), stroke = 2.4.dp)
    }
}

@Composable
private fun ChoiceRow(label: String, subtitle: String?, on: Boolean, enabled: Boolean, radio: Boolean, style: ChoiceStyle, modifier: Modifier, onClick: () -> Unit) {
    val c = Tint.colors
    val p = c.hue(c.userHue)
    val t by animateFloatAsState(if (on) 1f else 0f, Tint.motion.page(), label = "choice")
    val tile = style == ChoiceStyle.Tiles
    val shape = RoundedCornerShape(if (tile) 18.dp else 16.dp)
    Row(
        modifier
            .fillMaxWidth()
            .padding(vertical = if (tile) 4.dp else 1.dp)
            .heightIn(min = Tint.spacing.row)
            .graphicsLayer { alpha = if (enabled) 1f else .4f }
            .pressable(enabled = enabled, scale = .98f, role = null, onClick = onClick)
            .clip(shape)
            .then(
                when (style) {
                    ChoiceStyle.Tinted -> Modifier.background(lerp(Color.Transparent, p.surface2, t))
                    ChoiceStyle.Tiles -> Modifier.background(lerp(Color.Transparent, p.surface, t)).border(lerpDp(1.5.dp, 2.dp, t), lerp(c.line2, p.accent, t), shape)
                    ChoiceStyle.Filled -> Modifier
                },
            )
            .padding(horizontal = if (style == ChoiceStyle.Filled) 4.dp else 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (style == ChoiceStyle.Filled) FilledMark(t, radio)
        Column(Modifier.weight(1f)) {
            val strong = style != ChoiceStyle.Filled && on
            Text(label, style = if (strong) Tint.type.rowStrong else Tint.type.row, color = if (style == ChoiceStyle.Filled) c.ink else lerp(c.ink, p.ink, t), maxLines = 2)
            if (subtitle != null) Text(subtitle, style = Tint.type.caption, color = if (style == ChoiceStyle.Filled) c.ink2 else lerp(c.ink2, p.ink2, t), maxLines = 2)
        }
        when (style) {
            ChoiceStyle.Tinted -> TickMark(t, p.accent, Modifier.size(24.dp), stroke = 2.6.dp)
            ChoiceStyle.Tiles -> TileMark(t)
            ChoiceStyle.Filled -> Unit
        }
    }
}

private fun lerpDp(a: Dp, b: Dp, t: Float): Dp = a + (b - a) * t

/**
 * A row you turn on and off, in the [style] the user picked. Put rows in a plain column or a stack;
 * [ChoiceStyle.Tiles] rows are cards already.
 */
@Composable
fun CheckRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, subtitle: String? = null, enabled: Boolean = true, style: ChoiceStyle = Tint.config.choice) =
    ChoiceRow(
        label, subtitle, checked, enabled, radio = false, style = style,
        modifier = modifier.semantics(mergeDescendants = true) { toggleableState = ToggleableState(checked); this.role = Role.Checkbox },
    ) { onCheckedChange(!checked) }

/** One option of a single choice. Wrap the rows in [RadioGroup]. */
@Composable
fun RadioRow(label: String, selected: Boolean, onSelect: () -> Unit, modifier: Modifier = Modifier, subtitle: String? = null, enabled: Boolean = true, style: ChoiceStyle = Tint.config.choice) =
    ChoiceRow(
        label, subtitle, selected, enabled, radio = true, style = style,
        modifier = modifier.semantics(mergeDescendants = true) { this.selected = selected; this.role = Role.RadioButton },
        onClick = onSelect,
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
