package dev.tint

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/* ---------------- details list: a dotted line joins each label to its value (picked 24 December) ---------------- */

/**
 * Facts about one thing, like a receipt: label on the left, value on the right, joined by a dotted
 * line (picked: Dotted). Each row reads as "label, value" in TalkBack.
 */
@Composable
fun DetailsList(rows: List<Pair<String, String>>, modifier: Modifier = Modifier) {
    val c = Tint.colors
    Column(modifier.fillMaxWidth()) {
        rows.forEach { (label, value) ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(vertical = 6.dp).semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(label, style = Tint.type.row.copy(fontSize = Tint.type.caption.fontSize * 1.08f), color = c.ink2, maxLines = 1)
                Canvas(Modifier.weight(1f).widthIn(min = 12.dp).height(2.dp).padding(bottom = 0.dp)) {
                    drawLine(c.line2, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = size.height, cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(.1f, 5.dp.toPx()), 0f))
                }
                Text(value, style = Tint.type.rowStrong, maxLines = 1)
            }
        }
    }
}
