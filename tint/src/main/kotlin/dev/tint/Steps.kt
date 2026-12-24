package dev.tint

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

/* ---------------- steps: page dots (Stretch), multi-step header (Bar), accordion (Card) ---------------- */

/**
 * Dots under a pager; the current one stretches into a short pill (picked: Stretch). Each dot is
 * a 32dp tap target that jumps to its page when [onSelect] is given.
 */
@Composable
fun PageDots(count: Int, current: Int, modifier: Modifier = Modifier, onSelect: ((Int) -> Unit)? = null) {
    val c = Tint.colors
    Row(modifier.semantics(mergeDescendants = onSelect == null) { if (onSelect == null) contentDescription = "Page ${current + 1} of $count" }, verticalAlignment = Alignment.CenterVertically) {
        for (i in 0 until count) {
            val on = i == current
            val w by animateDpAsState(if (on) 24.dp else 7.dp, Tint.motion.page(), label = "dotW")
            val col by animateColorAsState(if (on) c.ink else c.line2, label = "dotC")
            Box(
                Modifier
                    .size(width = 22.dp + (w - 7.dp), height = 32.dp)
                    .then(
                        if (onSelect != null) Modifier.semantics { contentDescription = "Page ${i + 1} of $count"; selected = on }.pressable(scale = .85f, role = Role.Tab) { onSelect(i) }
                        else Modifier,
                    ),
                contentAlignment = Alignment.Center,
            ) { Box(Modifier.size(width = w, height = 7.dp).clip(CircleShape).background(col)) }
        }
    }
}

/**
 * The header of a multi-step flow (picked: Bar): one bar in pieces, filled up to this step, with
 * "Step 2 of 4 · Dates" underneath. TalkBack reads it as progress.
 */
@Composable
fun StepsHeader(steps: List<String>, current: Int, modifier: Modifier = Modifier) {
    val c = Tint.colors
    Column(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics {
                heading()
                contentDescription = "Step ${current + 1} of ${steps.size}, ${steps.getOrElse(current) { "" }}"
                progressBarRangeInfo = ProgressBarRangeInfo((current + 1).toFloat(), 0f..steps.size.toFloat(), steps.size)
            },
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            steps.indices.forEach { i ->
                val col by animateColorAsState(if (i <= current) c.accent else c.surface2, Tint.motion.page(), label = "step")
                Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(col))
            }
        }
        Text(
            buildAnnotatedString {
                append("Step ${current + 1} of ${steps.size} · ")
                withStyle(SpanStyle(color = c.ink, fontWeight = Tint.type.rowStrong.fontWeight)) { append(steps.getOrElse(current) { "" }) }
            },
            style = Tint.type.caption, color = c.ink2,
        )
    }
}

/**
 * One question or section that opens in place. The open one lifts onto a soft card (picked: Card)
 * and its chevron turns; the content grows on the page spring. Space items 4dp apart.
 */
@Composable
fun AccordionItem(
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    /** The open card's fill: the surface on a page, surface2 inside a group or card. */
    cardColor: Color = Tint.colors.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val c = Tint.colors
    val bg by animateColorAsState(if (expanded) cardColor else Color.Transparent, Tint.motion.page(), label = "accBg")
    val rot by animateFloatAsState(if (expanded) 180f else 0f, Tint.motion.page(), label = "accRot")
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(bg)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .semantics(mergeDescendants = true) { stateDescription = if (expanded) "Expanded" else "Collapsed"; role = Role.Button }
                .pressable(scale = .98f, role = null, onClick = onToggle)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = Tint.type.rowStrong, modifier = Modifier.weight(1f).padding(vertical = 12.dp))
            Box(Modifier.width(8.dp))
            Icon(Icons.ChevronDown, tint = c.ink2, size = 18.dp, modifier = Modifier.graphicsLayer { rotationZ = rot })
        }
        AnimatedVisibility(expanded, enter = expandVertically(Tint.motion.page()) + fadeIn(), exit = shrinkVertically(Tint.motion.page()) + fadeOut()) {
            Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp), content = content)
        }
    }
}
