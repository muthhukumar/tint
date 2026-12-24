package dev.tint

import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/* ---------------- line chart: draws in, scrub to read a value ---------------- */

@Composable
fun LineChart(
    values: List<Float>,
    labels: List<String>,
    hue: Float,
    modifier: Modifier = Modifier,
    format: (Float) -> String = { it.roundToInt().toString() },
    title: String = "",
) {
    val c = Tint.colors
    val p = c.hue(hue)
    var active by remember(values) { mutableIntStateOf(values.lastIndex) }
    val draw = remember(values) { Animatable(0f) }
    LaunchedEffect(values) { draw.animateTo(1f, androidx.compose.animation.core.tween(700)) }
    val max = (values.maxOrNull() ?: 1f) * 1.15f
    val min = 0f
    Column(modifier.fillMaxWidth().semantics { contentDescription = "$title chart. Latest ${format(values.last())}" }) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(format(values[active]), style = Tint.type.bigNumber)
            Text("  ${labels[active]}", style = Tint.type.caption, color = c.ink2, modifier = Modifier.padding(bottom = 5.dp))
        }
        Canvas(
            Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .height(150.dp)
                .pointerInput(values) {
                    fun pick(x: Float) { active = ((x / size.width) * values.lastIndex).roundToInt().coerceIn(0, values.lastIndex) }
                    detectTapGestures { pick(it.x) }
                }
                .pointerInput(values) {
                    fun pick(x: Float) { active = ((x / size.width) * values.lastIndex).roundToInt().coerceIn(0, values.lastIndex) }
                    detectDragGestures(onDragStart = { pick(it.x) }) { ch, _ -> pick(ch.position.x) }
                },
        ) {
            val w = size.width
            val h = size.height
            fun pt(i: Int) = Offset(w * i / values.lastIndex, h - (values[i] - min) / (max - min) * h)
            // grid
            for (g in 1..3) {
                val y = h * g / 4f
                drawLine(c.line, Offset(0f, y), Offset(w, y), 1.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f)))
            }
            val line = Path().apply {
                moveTo(pt(0).x, pt(0).y)
                for (i in 1..values.lastIndex) {
                    val a = pt(i - 1); val b = pt(i)
                    val mx = (a.x + b.x) / 2
                    cubicTo(mx, a.y, mx, b.y, b.x, b.y)
                }
            }
            val area = Path().apply { addPath(line); lineTo(w, h); lineTo(0f, h); close() }
            clipRect(right = w * draw.value) {
                drawPath(area, Brush.verticalGradient(listOf(p.accent.copy(alpha = .28f), p.accent.copy(alpha = 0f))))
                drawPath(line, p.accent, style = Stroke(2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
            val a = pt(active)
            drawLine(c.line2, Offset(a.x, 0f), Offset(a.x, h), 1.dp.toPx())
            drawCircle(c.bg, 7.dp.toPx(), a)
            drawCircle(p.accent, 5.dp.toPx(), a)
        }
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEachIndexed { i, l -> Text(l, style = Tint.type.caption.copy(fontSize = Tint.type.label.fontSize), color = if (i == active) c.ink else c.ink3) }
        }
    }
}

/* ---------------- stat tile (with change) ---------------- */

@Composable
fun StatTile(label: String, value: String, change: Float, modifier: Modifier = Modifier, goodWhenUp: Boolean = true, spark: List<Float> = emptyList()) {
    val c = Tint.colors
    val good = (change >= 0) == goodWhenUp
    val tone = c.hue(if (good) 150f else 25f)
    Column(modifier.surface(c.surface, c.line, Tint.shapes.group).padding(16.dp)) {
        Text(label, style = Tint.type.caption, color = c.ink2, maxLines = 1)
        RollingText(value, style = Tint.type.bigNumber.copy(fontSize = Tint.type.cardTitle.fontSize * 1.1f), modifier = Modifier.padding(top = 6.dp))
        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.clip(RoundedCornerShape(50)).background(tone.surface2).padding(horizontal = 8.dp, vertical = 2.dp)) {
                Text((if (change >= 0) "▲ " else "▼ ") + "%.0f%%".format(kotlin.math.abs(change)), style = Tint.type.label, color = tone.accent)
            }
            if (spark.size > 1) Canvas(Modifier.weight(1f).height(20.dp)) {
                val mx = spark.max(); val mn = spark.min()
                val path = Path()
                spark.forEachIndexed { i, v ->
                    val x = size.width * i / spark.lastIndex
                    val y = size.height - (v - mn) / ((mx - mn).takeIf { it > 0 } ?: 1f) * size.height
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, tone.accent, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}

/* ---------------- calendar (agenda) ---------------- */

data class AgendaEvent(val time: String, val title: String, val place: String, val hue: Float, val minutes: Int = 30)
data class AgendaDay(val weekday: String, val date: Int, val events: List<AgendaEvent>)

/**
 * A row of days. One highlight slides to the chosen day on the page spring, and the text colours
 * ease across, so it reads as moving rather than blinking. Each day reads as a selected tab.
 */
@Composable
fun AgendaStrip(days: List<AgendaDay>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Tint.colors
    val pos by animateFloatAsState(selected.toFloat(), Tint.motion.page(), label = "agendaPill")
    val gap = 6.dp
    val radius = 18.dp
    Row(
        modifier
            .fillMaxWidth()
            .drawBehind {
                val n = days.size.coerceAtLeast(1)
                val g = gap.toPx()
                val w = (size.width - g * (n - 1)) / n
                val r = CornerRadius(radius.toPx())
                for (i in 0 until n) drawRoundRect(c.surface, Offset(i * (w + g), 0f), Size(w, size.height), r)
                drawRoundRect(c.accent, Offset(pos * (w + g), 0f), Size(w, size.height), r)
            },
        horizontalArrangement = Arrangement.spacedBy(gap),
    ) {
        days.forEachIndexed { i, d ->
            val on = i == selected
            // How much of the moving highlight covers this day, so text stays readable as it passes.
            val cover = (1f - kotlin.math.abs(pos - i)).coerceIn(0f, 1f)
            val ink = androidx.compose.ui.graphics.lerp(c.ink, c.onAccent, cover)
            val ink2 = androidx.compose.ui.graphics.lerp(c.ink2, c.onAccent.copy(alpha = .7f), cover)
            Column(
                Modifier
                    .weight(1f)
                    .semantics { this.selected = on; role = Role.Tab }
                    .pressable(scale = .92f) { onSelect(i) }
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(d.weekday, style = Tint.type.label.copy(fontSize = Tint.type.label.fontSize * .92f), color = ink2)
                Text(d.date.toString(), style = Tint.type.cardTitle.copy(fontSize = Tint.type.barTitle.fontSize), color = ink)
                Row(Modifier.height(6.dp).padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    d.events.take(3).forEach { e ->
                        val dot = androidx.compose.ui.graphics.lerp(c.hue(e.hue).accent, c.onAccent, cover)
                        Box(Modifier.size(4.dp).clip(CircleShape).background(dot))
                    }
                }
            }
        }
    }
}

@Composable
fun AgendaItem(e: AgendaEvent, modifier: Modifier = Modifier, onLongClick: (() -> Unit)? = null, onClick: () -> Unit = {}) {
    val c = Tint.colors
    val p = c.hue(e.hue)
    Row(modifier.fillMaxWidth().pressable(scale = .98f, onLongClick = onLongClick, onClick = onClick).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(e.time, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = c.ink2, modifier = Modifier.width(52.dp).padding(top = 12.dp))
        Row(
            // Height still follows the length of the event; colour alone marks it, never a side strip.
            Modifier.weight(1f).heightIn(min = (40 + e.minutes / 3).dp).clip(RoundedCornerShape(18.dp)).background(p.surface).padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(e.title, style = Tint.type.rowStrong, color = p.ink, maxLines = 1)
                Text("${e.place} · ${e.minutes} min", style = Tint.type.caption, color = p.ink2, maxLines = 1)
            }
        }
    }
}

/** Simple vertical bars, used in the Insights screen. */
@Composable
fun BarChart(values: List<Float>, labels: List<String>, hue: Float, modifier: Modifier = Modifier, highlight: Int = values.lastIndex) {
    val c = Tint.colors
    val p = c.hue(hue)
    val mx = values.maxOrNull()?.takeIf { it > 0 } ?: 1f
    val spec = Tint.motion.page<Float>()
    // Bars grow from the floor when first shown, one after another, and ease to new values.
    val heights = remember(values.size) { List(values.size) { Animatable(0f) } }
    LaunchedEffect(values) {
        heights.forEachIndexed { i, a -> launch { delay(i * 35L); a.animateTo(values[i] / mx * .82f, spec) } }
    }
    Row(modifier.fillMaxWidth().height(130.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, v ->
            Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                val bar by animateColorAsState(if (i == highlight) p.accent else p.surface2, Tint.motion.page(), label = "barColour")
                Box(Modifier.fillMaxWidth().fillMaxHeight(heights[i].value.coerceIn(0.001f, 1f)).clip(RoundedCornerShape(8.dp)).background(bar))
                Text(labels[i], style = Tint.type.caption.copy(fontSize = Tint.type.label.fontSize * .92f), color = if (i == highlight) c.ink else c.ink3, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}
