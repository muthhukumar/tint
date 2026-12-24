package dev.tint

import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.shadow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Spacer
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.Crossfade
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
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

/**
 * How an inline message looks (round 5, 24 December):
 * - [Tinted]: a soft fill in the message's colour, its icon in a round chip, and a small action button.
 * - [Outline]: one compact line in an outline; tap it to open the detail.
 * - [Wash]: a wash of colour fading across the card, with a big icon and a bolder title.
 * All of them grow in when they first show and shrink away when dismissed.
 */
enum class MessageStyle { Tinted, Outline, Wash }

@Composable
fun InlineMessage(
    title: String,
    text: String,
    kind: MessageKind = MessageKind.Info,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    onDismiss: (() -> Unit)? = null,
    style: MessageStyle = Tint.config.message,
) {
    val c = Tint.colors
    val p = c.hue(kind.hue)
    // Grows in on first show; Dismiss shrinks it away first and only then tells the caller.
    val shown = remember { MutableTransitionState(false).apply { targetState = true } }
    LaunchedEffect(shown.isIdle, shown.currentState) { if (shown.isIdle && !shown.currentState && !shown.targetState) onDismiss?.invoke() }
    val dismiss: (() -> Unit)? = onDismiss?.let { { shown.targetState = false } }
    AnimatedVisibility(shown, modifier, enter = growIn(), exit = shrinkOut()) {
        when (style) {
            MessageStyle.Tinted -> Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(p.surface).padding(start = 14.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.size(36.dp).popOn(shown.currentState).clip(CircleShape).background(p.surface2), contentAlignment = Alignment.Center) {
                    Icon(kind.icon, tint = p.accent, size = 19.dp)
                }
                Column(Modifier.weight(1f).padding(top = 2.dp)) {
                    Text(title, style = Tint.type.rowStrong, color = p.ink)
                    Text(text, style = Tint.type.caption.copy(fontSize = Tint.type.row.fontSize * .93f), color = p.ink2, modifier = Modifier.padding(top = 2.dp))
                    if (action != null) Box(
                        Modifier.padding(top = 12.dp).pressable(scale = .94f, onClick = onAction).clip(CircleShape).background(p.surface2).padding(horizontal = 14.dp, vertical = 7.dp),
                    ) { Text(action, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = p.ink) }
                }
                if (dismiss != null) IconButton(Icons.Close, "Dismiss", dismiss, tint = p.ink2, size = 32.dp)
            }
            MessageStyle.Outline -> {
                var open by rememberSaveable { mutableStateOf(false) }
                val turn by animateFloatAsState(if (open) 180f else 0f, Tint.motion.page(), label = "msgChevron")
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.5.dp, p.accent.copy(alpha = .45f), RoundedCornerShape(18.dp))
                        .pressable(scale = .99f, role = Role.Button) { open = !open }
                        .semantics { stateDescription = if (open) "Open" else "Closed" }
                        .animateContentSize(Tint.motion.page())
                        .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                ) {
                    Row(Modifier.heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(kind.icon, tint = p.accent, size = 19.dp)
                        Text(title, style = Tint.type.rowStrong, modifier = Modifier.weight(1f), maxLines = if (open) 3 else 1)
                        Icon(Icons.ChevronDown, tint = c.ink2, size = 18.dp, modifier = Modifier.graphicsLayer { rotationZ = turn })
                        if (dismiss != null) IconButton(Icons.Close, "Dismiss", dismiss, tint = c.ink2, size = 32.dp)
                    }
                    if (open) Column(Modifier.padding(start = 29.dp, end = 10.dp, bottom = 8.dp)) {
                        Text(text, style = Tint.type.caption.copy(fontSize = Tint.type.row.fontSize * .93f), color = c.ink2)
                        if (action != null) TextButton(action, onAction, Modifier.padding(top = 4.dp).offset(x = (-12).dp), color = p.accent)
                    }
                }
            }
            MessageStyle.Wash -> Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(p.surface2, p.surface, c.surface), start = Offset.Zero, end = Offset(900f, 700f)))
                    .padding(18.dp),
            ) {
                Row(verticalAlignment = Alignment.Top) {
                    Icon(kind.icon, tint = p.accent, size = 30.dp, modifier = Modifier.popOn(shown.currentState, amount = .25f))
                    Spacer(Modifier.weight(1f))
                    if (dismiss != null) IconButton(Icons.Close, "Dismiss", dismiss, tint = p.ink2, size = 32.dp, modifier = Modifier.offset(x = 8.dp, y = (-8).dp))
                }
                Text(title, style = Tint.type.cardTitle.copy(fontSize = Tint.type.barTitle.fontSize), color = p.ink, modifier = Modifier.padding(top = 10.dp))
                Text(text, style = Tint.type.body, color = p.ink2, modifier = Modifier.padding(top = 4.dp))
                if (action != null) Button(action, onAction, Modifier.padding(top = 14.dp), small = true)
            }
        }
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
    /** The action button's icon: a plus for "add the first one", null when the action only goes somewhere. */
    actionIcon: TintIcon? = Icons.Plus,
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
        if (action != null) Button(action, onAction, Modifier.padding(top = 18.dp), small = true, icon = actionIcon)
    }
}

/* ---------------- permission ask ---------------- */

/**
 * How the app asks before the system permission prompt (round 5, 24 December):
 * - [Spotlight]: the icon in the middle with soft rings pulsing out, the reason under it, Allow full width.
 * - [Row]: one compact row with a small Allow button that turns into a tick once granted.
 * - [Preview]: shows the system dialog that comes next, so the real one is no surprise.
 * Once [granted], each one turns into a short "on" confirmation.
 */
enum class PermissionStyle { Spotlight, Row, Preview }

@Composable
fun PermissionCard(
    title: String,
    text: String,
    icon: TintIcon,
    hue: Float,
    onAllow: () -> Unit,
    onLater: () -> Unit,
    modifier: Modifier = Modifier,
    granted: Boolean = false,
    /** What is turned on, for the confirmation ("Notifications"). */
    what: String = title,
    style: PermissionStyle = Tint.config.permission,
) {
    val c = Tint.colors
    val p = c.hue(hue)
    val fade = Tint.motion.page<IntSize>()
    when (style) {
        PermissionStyle.Spotlight -> Column(
            modifier.fillMaxWidth().surface(c.surface, c.line, Tint.shapes.card).animateContentSize(fade).padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val t = rememberInfiniteTransition(label = "rings")
            val ring by t.animateFloat(0f, 1f, infiniteRepeatable(tween(2400, easing = LinearEasing)), label = "ring")
            Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
                if (!granted) Canvas(Modifier.matchParentSize()) {
                    for (k in 0..1) {
                        val f = (ring + k * .5f) % 1f
                        drawCircle(p.accent.copy(alpha = (1f - f) * .35f), radius = size.minDimension / 2 * (.45f + .55f * f), style = Stroke(2.dp.toPx()))
                    }
                }
                Box(Modifier.size(60.dp).clip(CircleShape).background(if (granted) p.accent else p.surface2), contentAlignment = Alignment.Center) {
                    Crossfade(granted, label = "spotIcon") { g -> if (g) TickMark(1f, p.onAccent, Modifier.size(30.dp), stroke = 3.dp) else Icon(icon, tint = p.accent, size = 28.dp) }
                }
            }
            Text(if (granted) "$what on" else title, style = Tint.type.cardTitle.copy(fontSize = Tint.type.barTitle.fontSize), align = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            if (!granted) {
                Text(text, style = Tint.type.body, color = c.ink2, align = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, bottom = 18.dp))
                Button("Allow", onAllow, Modifier.fillMaxWidth())
                TextButton("Not now", onLater, Modifier.padding(top = 4.dp))
            } else Text("You can change this in Settings.", style = Tint.type.caption, color = c.ink2, modifier = Modifier.padding(top = 4.dp))
        }
        PermissionStyle.Row -> Row(
            modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(c.surface).padding(start = 14.dp, end = 10.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(13.dp)).background(p.surface2), contentAlignment = Alignment.Center) { Icon(icon, tint = p.accent, size = 20.dp) }
            Column(Modifier.weight(1f)) {
                Text(title, style = Tint.type.rowStrong, maxLines = 2)
                Text(if (granted) "On. Change it in Settings." else text, style = Tint.type.caption, color = c.ink2, maxLines = 3)
            }
            val pop = Tint.motion.page<Float>()
            AnimatedContent(granted, transitionSpec = { (scaleIn(pop, .6f) + fadeIn()) togetherWith (scaleOut(pop, .6f) + fadeOut()) }, label = "rowAllow") { g ->
                if (g) Box(Modifier.size(36.dp).clip(CircleShape).background(p.accent), contentAlignment = Alignment.Center) { TickMark(1f, p.onAccent, Modifier.size(22.dp), stroke = 2.6.dp) }
                else Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(Icons.Close, "Not now", onLater, size = 36.dp)
                    Button("Allow", onAllow, small = true)
                }
            }
        }
        PermissionStyle.Preview -> Column(modifier.fillMaxWidth().surface(c.surface, c.line, Tint.shapes.card).animateContentSize(fade).padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(icon, tint = p.accent, size = 22.dp)
                Text(if (granted) "$what on" else title, style = Tint.type.cardTitle.copy(fontSize = Tint.type.barTitle.fontSize))
            }
            if (!granted) {
                Text(text, style = Tint.type.body, color = c.ink2, modifier = Modifier.padding(top = 6.dp))
                // A small picture of the system dialog that comes next, bobbing gently.
                val t = rememberInfiniteTransition(label = "bob")
                val bob by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "bobY")
                Column(
                    Modifier
                        .padding(vertical = 16.dp)
                        .align(Alignment.CenterHorizontally)
                        .graphicsLayer { translationY = -4.dp.toPx() * bob }
                        .shadow(12.dp, RoundedCornerShape(20.dp))
                        .clip(RoundedCornerShape(20.dp))
                        .background(c.elevated)
                        .clearAndSetSemantics { contentDescription = "Next, Android asks: allow notifications?" }
                        .padding(16.dp)
                        .widthIn(max = 230.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(icon, tint = c.ink2, size = 18.dp)
                    Text("Allow this app to send you ${what.lowercase()}?", style = Tint.type.caption, align = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.clip(CircleShape).background(p.surface2).padding(horizontal = 14.dp, vertical = 6.dp)) { Text("Allow", style = Tint.type.label, color = p.ink) }
                        Box(Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) { Text("Don’t allow", style = Tint.type.label, color = c.ink2) }
                    }
                }
                Text("Next, Android asks. Tap Allow there too.", style = Tint.type.caption, color = c.ink2, modifier = Modifier.padding(bottom = 12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button("Continue", onAllow, Modifier.weight(1f), small = true)
                    Button("Not now", onLater, Modifier.weight(1f), kind = ButtonKind.Secondary, small = true)
                }
            } else Text("Done. You can change this in Settings.", style = Tint.type.body, color = c.ink2, modifier = Modifier.padding(top = 6.dp))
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
    // It pops in when the first item arrives, rolls as the count changes and shrinks away at zero.
    var last by remember { mutableIntStateOf(count) }
    if (count > 0) last = count
    val scale = Tint.motion.page<Float>()
    AnimatedVisibility(count > 0, modifier, enter = scaleIn(scale, .4f) + fadeIn(), exit = scaleOut(scale, .4f) + fadeOut()) {
        Box(Modifier.height(18.dp).popOn(last).clip(RoundedCornerShape(50)).background(c.error).padding(horizontal = 5.dp), contentAlignment = Alignment.Center) {
            RollingText(if (last > 99) "99+" else last.toString(), style = Tint.type.label.copy(fontSize = Tint.type.label.fontSize * .85f), color = Color.White)
        }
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
