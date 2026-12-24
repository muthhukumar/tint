package dev.tint

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/* ---------------- inline message (tinted) ---------------- */

enum class MessageKind(val hue: Float, val icon: TintIcon) { Info(250f, Icons.Info), Success(150f, Icons.Check), Warning(75f, Icons.Warn), Error(25f, Icons.Warn) }

@Composable
fun InlineMessage(
    title: String,
    text: String,
    kind: MessageKind = MessageKind.Info,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    onDismiss: (() -> Unit)? = null,
) {
    val p = Tint.colors.hue(kind.hue)
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.surface).padding(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(kind.icon, tint = p.accent, size = 21.dp)
        Column(Modifier.weight(1f)) {
            Text(title, style = Tint.type.rowStrong, color = p.ink)
            Text(text, style = Tint.type.caption.copy(fontSize = Tint.type.row.fontSize * .93f), color = p.ink2, modifier = Modifier.padding(top = 2.dp))
            if (action != null) Text(
                action, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = p.accent,
                modifier = Modifier.padding(top = 10.dp).pressable(onClick = onAction),
            )
        }
        if (onDismiss != null) IconButton(Icons.Close, "Dismiss", onDismiss, tint = p.ink2, size = 28.dp)
    }
}

/* ---------------- empty state (illustrated) ---------------- */

@Composable
fun EmptyState(
    title: String,
    text: String,
    icon: TintIcon,
    hue: Float,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
) {
    val p = Tint.colors.hue(hue)
    Column(modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(150.dp, 112.dp), contentAlignment = Alignment.Center) {
            // three stacked tinted cards make the illustration
            Box(Modifier.graphicsLayer { rotationZ = -10f; translationX = -46f }.size(78.dp, 92.dp).clip(RoundedCornerShape(20.dp)).background(p.surface))
            Box(Modifier.graphicsLayer { rotationZ = 9f; translationX = 46f }.size(78.dp, 92.dp).clip(RoundedCornerShape(20.dp)).background(p.surface))
            Box(Modifier.size(84.dp, 100.dp).clip(RoundedCornerShape(22.dp)).background(p.surface2), contentAlignment = Alignment.Center) {
                Icon(icon, tint = p.accent, size = 36.dp)
            }
        }
        Text(title, style = Tint.type.cardTitle, modifier = Modifier.padding(top = 18.dp), align = TextAlign.Center)
        Text(text, style = Tint.type.body, color = Tint.colors.ink2, modifier = Modifier.padding(top = 6.dp), align = TextAlign.Center)
        if (action != null) Button(action, onAction, Modifier.padding(top = 18.dp), small = true, icon = Icons.Plus)
    }
}

/* ---------------- permission ask (card) ---------------- */

@Composable
fun PermissionCard(
    title: String,
    text: String,
    icon: TintIcon,
    hue: Float,
    onAllow: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Tint.colors
    val p = c.hue(hue)
    Column(modifier.fillMaxWidth().surface(c.surface, c.line, Tint.shapes.card).padding(20.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(46.dp).clip(RoundedCornerShape(15.dp)).background(p.surface2), contentAlignment = Alignment.Center) { Icon(icon, tint = p.accent) }
            Text(title, style = Tint.type.cardTitle.copy(fontSize = Tint.type.barTitle.fontSize), modifier = Modifier.weight(1f))
        }
        Text(text, style = Tint.type.body, color = c.ink2, modifier = Modifier.padding(top = 12.dp, bottom = 16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button("Allow", onAllow, Modifier.weight(1f), small = true)
            Button("Not now", onLater, Modifier.weight(1f), kind = ButtonKind.Secondary, small = true)
        }
    }
}

/* ---------------- badges (soft) ---------------- */

@Composable
fun Badge(text: String, hue: Float, modifier: Modifier = Modifier) {
    val p = Tint.colors.hue(hue)
    Box(modifier.clip(RoundedCornerShape(50)).background(p.surface2).padding(horizontal = 9.dp, vertical = 2.dp)) {
        Text(text, style = Tint.type.label.copy(fontSize = Tint.type.label.fontSize * .92f), color = p.accent, maxLines = 1)
    }
}

/** A count on top of an icon. */
@Composable
fun CountBadge(count: Int, modifier: Modifier = Modifier) {
    val c = Tint.colors
    if (count <= 0) return
    Box(modifier.height(18.dp).clip(RoundedCornerShape(50)).background(c.error).padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
        Text(if (count > 99) "99+" else count.toString(), style = Tint.type.label.copy(fontSize = Tint.type.label.fontSize * .85f), color = Color.White)
    }
}

/* ---------------- progress ring (gauge: open at the bottom) ---------------- */

@Composable
fun Gauge(
    progress: Float,
    hue: Float,
    modifier: Modifier = Modifier,
    size: Dp = 150.dp,
    stroke: Dp = 12.dp,
    label: String = "",
    value: String = "${(progress * 100).toInt()}%",
) {
    val c = Tint.colors
    val p = c.hue(hue)
    val f by animateFloatAsState(progress.coerceIn(0f, 1f), Tint.motion.spec(), label = "gauge")
    Box(
        modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f); contentDescription = "$label $value" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val arc = Size(this.size.width - w, this.size.height - w)
            val tl = Offset(w / 2, w / 2)
            drawArc(c.surface2, 135f, 270f, false, tl, arc, style = Stroke(w, cap = StrokeCap.Round))
            drawArc(p.accent, 135f, 270f * f, false, tl, arc, style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = Tint.type.bigNumber.copy(fontSize = Tint.type.bigNumber.fontSize * (size.value / 150f)))
            if (label.isNotEmpty()) Text(label, style = Tint.type.caption, color = c.ink2)
        }
    }
}

/* ---------------- progress bar (steps) ---------------- */

@Composable
fun StepsBar(steps: Int, done: Float, hue: Float, modifier: Modifier = Modifier, title: String? = null, detail: String? = null) {
    val c = Tint.colors
    val p = c.hue(hue)
    Column(modifier.fillMaxWidth().semantics { progressBarRangeInfo = ProgressBarRangeInfo(done, 0f..steps.toFloat()) }) {
        if (title != null) Row(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
            Text(title, style = Tint.type.rowStrong, modifier = Modifier.weight(1f))
            if (detail != null) Text(detail, style = Tint.type.caption, color = c.ink2)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            repeat(steps) { i ->
                val fill by animateFloatAsState((done - i).coerceIn(0f, 1f), Tint.motion.spec(), label = "step$i")
                Box(Modifier.weight(1f).height(8.dp).clip(CircleShape).background(c.surface2)) {
                    Box(Modifier.fillMaxWidth(fill).fillMaxHeight().clip(CircleShape).background(p.accent))
                }
            }
        }
    }
}

/* ---------------- update button (fills while downloading) ---------------- */

enum class DownloadState { Idle, Running, Done }

@Composable
fun DownloadButton(state: DownloadState, progress: Float, onClick: () -> Unit, modifier: Modifier = Modifier, idleLabel: String = "Download update") {
    val c = Tint.colors
    val f by animateFloatAsState(if (state == DownloadState.Done) 1f else progress, Tint.motion.spec(), label = "dl")
    val shape = Tint.shapes.button
    Box(
        modifier
            .fillMaxWidth()
            .height(52.dp)
            .pressable(enabled = state != DownloadState.Running, onClick = onClick)
            .clip(shape)
            .background(if (state == DownloadState.Idle) c.accent else c.surface2)
            .semantics { if (state == DownloadState.Running) progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f) },
        contentAlignment = Alignment.Center,
    ) {
        if (state != DownloadState.Idle) Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().fillMaxWidth(f).background(c.accent))
        val label = when (state) { DownloadState.Idle -> idleLabel; DownloadState.Running -> "Downloading… ${(progress * 100).toInt()}%"; DownloadState.Done -> "Restart to update" }
        AnimatedContent(label, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "dlt") { t ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (state == DownloadState.Done) Icon(Icons.Refresh, tint = c.onAccent, size = 18.dp)
                Text(t, style = Tint.type.button, color = if (state == DownloadState.Running && f < .55f) c.ink else c.onAccent)
            }
        }
    }
}

/* ---------------- task row (circle check) ---------------- */

@Composable
fun TaskRow(
    title: String,
    done: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    hue: Float = Tint.colors.userHue,
    divider: Boolean = false,
) {
    val c = Tint.colors
    val p = c.hue(hue)
    val fill by animateColorAsState(if (done) p.accent else Color.Transparent, label = "tf")
    val ring by animateColorAsState(if (done) p.accent else c.ink3, label = "tr")
    val tick by animateFloatAsState(if (done) 1f else 0f, Tint.motion.spec(), label = "tt")
    val textCol by animateColorAsState(if (done) c.ink3 else c.ink, label = "tc")
    Column(modifier) {
        if (divider) Divider(inset = 40.dp)
        Row(
            Modifier
                .fillMaxWidth()
                .semantics { role = Role.Checkbox; stateDescription = if (done) "Done" else "Not done" }
                .pressable(scale = .98f, role = Role.Checkbox, onClick = onToggle)
                .padding(vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(26.dp).popOn(done, active = done).clip(CircleShape).background(fill).border(1.8.dp, ring, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Check, tint = p.onAccent, size = 16.dp, modifier = Modifier.graphicsLayer { scaleX = tick; scaleY = tick; alpha = tick })
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = Tint.type.row.copy(textDecoration = if (done) TextDecoration.LineThrough else null), color = textCol, maxLines = 2)
                if (detail != null) Text(detail, style = Tint.type.caption, color = c.ink2)
            }
        }
    }
}

/* ---------------- checkbox ---------------- */

@Composable
fun Checkbox(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = Tint.colors
    val bg by animateColorAsState(if (checked) c.accent else Color.Transparent, label = "cb")
    val s by animateFloatAsState(if (checked) 1f else 0f, Tint.motion.spec(), label = "cbs")
    Box(
        modifier
            .size(24.dp)
            .semantics { role = Role.Checkbox; stateDescription = if (checked) "Checked" else "Not checked" }
            .pressable(scale = .88f, role = Role.Checkbox) { onCheckedChange(!checked) }
            .popOn(checked, active = checked)
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(1.8.dp, if (checked) c.accent else c.ink3, RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Check, tint = c.onAccent, size = 16.dp, modifier = Modifier.graphicsLayer { scaleX = s; scaleY = s }) }
}

/* ---------------- timer (ring) ---------------- */

@Composable
fun TimerRing(remainingSec: Int, totalSec: Int, running: Boolean, onToggle: () -> Unit, onReset: () -> Unit, hue: Float, modifier: Modifier = Modifier) {
    val c = Tint.colors
    val p = c.hue(hue)
    val f by animateFloatAsState(if (totalSec == 0) 0f else remainingSec / totalSec.toFloat(), Tint.motion.spec(), label = "timer")
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(200.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 10.dp.toPx()
                val arc = Size(size.width - w, size.height - w)
                drawArc(c.surface2, 0f, 360f, false, Offset(w / 2, w / 2), arc, style = Stroke(w))
                drawArc(p.accent, -90f, 360f * f, false, Offset(w / 2, w / 2), arc, style = Stroke(w, cap = StrokeCap.Round))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("%d:%02d".format(remainingSec / 60, remainingSec % 60), style = Tint.type.pageTitle.copy(fontSize = Tint.type.pageTitle.fontSize * 1.1f), modifier = Modifier.semantics { contentDescription = "${remainingSec / 60} minutes ${remainingSec % 60} seconds left" })
                Text(if (running) "Focus" else if (remainingSec == totalSec) "Ready" else "Paused", style = Tint.type.caption, color = c.ink2)
            }
        }
        Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(if (running) "Pause" else "Start", onToggle, icon = if (running) Icons.Pause else Icons.Play, small = true)
            Button("Reset", onReset, kind = ButtonKind.Secondary, small = true)
        }
    }
}

/* ---------------- flashcard (reveal) ---------------- */

@Composable
fun Flashcard(question: String, answer: String, revealed: Boolean, onReveal: () -> Unit, hue: Float, modifier: Modifier = Modifier, onGrade: ((Boolean) -> Unit)? = null) {
    val c = Tint.colors
    val p = c.hue(hue)
    Column(modifier.fillMaxWidth().clip(Tint.shapes.card).background(p.surface).padding(22.dp)) {
        Text("Question", style = Tint.type.label, color = p.accent)
        Text(question, style = Tint.type.cardTitle, color = p.ink, modifier = Modifier.padding(top = 8.dp))
        AnimatedVisibility(revealed, enter = expandVertically(Tint.motion.page()) + fadeIn(), exit = shrinkVertically(Tint.motion.page()) + fadeOut()) {
            Column {
                Box(Modifier.padding(vertical = 16.dp).fillMaxWidth().height(1.dp).background(p.ink.copy(alpha = .12f)))
                Text("Answer", style = Tint.type.label, color = p.accent)
                Text(answer, style = Tint.type.bodyStrong.copy(fontSize = Tint.type.barTitle.fontSize * .95f), color = p.ink, modifier = Modifier.padding(top = 6.dp))
                if (onGrade != null) Row(Modifier.padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button("Again", { onGrade(false) }, Modifier.weight(1f), kind = ButtonKind.Secondary, small = true)
                    Button("Got it", { onGrade(true) }, Modifier.weight(1f), small = true)
                }
            }
        }
        if (!revealed) Button("Show answer", onReveal, Modifier.padding(top = 20.dp).fillMaxWidth(), kind = ButtonKind.Secondary, small = true, icon = Icons.Eye)
    }
}

/** Placeholder bar used while content loads. */
@Composable
fun SkeletonLine(modifier: Modifier = Modifier, width: Float = 1f, height: Dp = 14.dp) =
    Box(modifier.fillMaxWidth(width).height(height).clip(CircleShape).background(Tint.colors.surface2))

@Composable
internal fun Spacer(w: Dp = 0.dp, h: Dp = 0.dp) = Box(Modifier.width(w).height(h))
