package dev.tint

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/* ---------------- the dock's line-up (round 7, 25 December): what is running queues in the dock ---------------- */

enum class WorkState { Waiting, Working, Done, Failed }

/**
 * One job shown in the [Dock] while the user is on another page: an app updating, a file uploading.
 * Its mark fills from the bottom with [progress], in the colour of its [hue].
 */
@Immutable
data class DockWork(
    /** Stable and unique in the line, so a mark keeps its place while it changes. */
    val key: Any,
    val name: String,
    val hue: Float,
    val state: WorkState,
    /** What it is doing now, in a word or two ("Checking"). TalkBack says it each time it changes, so leave numbers out. */
    val step: String,
    /** The step as an icon; null shows the first letter of [name]. Done and Failed bring their own icon. */
    val icon: TintIcon? = null,
    /** How much is done, 0 to 1. Only what is really known: keep it at 1 for a later step that can't be measured. */
    val progress: Float = 0f,
)

private val MarkSize = 38.dp
private val MarkGap = 6.dp
private val LineEnd = 3.dp
private const val MostMarks = 5

/** How long a finished mark shows its tick before it leaves. */
private const val DoneHoldMs = 900L

/** The key of the "+2" mark. */
private object Rest

/** How many marks fit in [width]. */
internal fun dockSlots(width: Dp): Int = ((width - LineEnd) / (MarkSize + MarkGap)).toInt().coerceIn(0, MostMarks)

/**
 * The marks to show in [slots] places, in the order of [work], and how many a "+n" mark stands for.
 * When they don't all fit, the one just finished, the running and the failed go before the waiting.
 * A single place always shows a job, never a count.
 */
internal fun dockLine(work: List<DockWork>, slots: Int): Pair<List<DockWork>, Int> {
    if (work.size <= slots) return work to 0
    if (slots <= 0) return emptyList<DockWork>() to 0
    val room = if (slots == 1) 1 else slots - 1
    val shown = work.sortedBy {
        when (it.state) { WorkState.Done -> 0; WorkState.Working -> 1; WorkState.Failed -> 2; WorkState.Waiting -> 3 }
    }.take(room).toSet()
    return work.filter { it in shown } to if (slots == 1) 0 else work.size - room
}

/** The whole line in words: "Seal: Checking. 2 waiting". */
internal fun dockWords(work: List<DockWork>): String {
    val (waiting, others) = work.partition { it.state == WorkState.Waiting }
    return (others.map { "${it.name}: ${it.step}" } + listOfNotNull(waiting.size.takeIf { it > 0 }?.let { "$it waiting" })).joinToString(". ")
}

/** The marks in the dock. A finished one ticks and leaves by itself; a failed one stays until it is taken out of [work]. */
@Composable
internal fun DockLine(work: List<DockWork>, slots: Int, onClick: () -> Unit) {
    // Finished marks that have left. Those already finished when the dock first shows are old news.
    val left = remember { mutableStateMapOf<Any, Unit>().apply { work.forEach { if (it.state == WorkState.Done) put(it.key, Unit) } } }
    work.forEach { w ->
        if (w.state == WorkState.Done) key(w.key) {
            LaunchedEffect(Unit) { if (w.key !in left) { delay(DoneHoldMs); left[w.key] = Unit } }
            DisposableEffect(Unit) { onDispose { left.remove(w.key) } } // it may run again later
        }
    }
    val current = work.filter { it.key !in left || it.state != WorkState.Done }
    val (shown, more) = dockLine(current, slots)

    // What each mark last looked like, for the ones shrinking out.
    val last = remember { HashMap<Any, DockWork>() }
    shown.forEach { last[it.key] = it }
    val rest = remember { intArrayOf(0) }
    if (more > 0) rest[0] = more

    val entries = rememberAnimatedEntries(shown.map { it.key } + if (more > 0) listOf(Rest) else emptyList())
    last.keys.retainAll(entries.mapTo(HashSet()) { it.item })
    val end by animateDpAsState(if (shown.isEmpty()) 0.dp else LineEnd, Tint.motion.page(), label = "lineEnd")
    val words = dockWords(current)
    Row(
        (if (shown.isEmpty()) Modifier else Modifier
            .semantics { contentDescription = words; liveRegion = LiveRegionMode.Polite }
            .pressable(scale = .94f, onClick = onClick))
            .height(48.dp)
            .padding(end = end)
            .clearAndSetSemantics {},
        verticalAlignment = Alignment.CenterVertically,
    ) {
        entries.forEach { e ->
            key(e.item) {
                AnimatedVisibility(e.visibility, enter = growIn(horizontal = true), exit = shrinkOut(horizontal = true), label = "dockMark") {
                    Box(Modifier.padding(start = MarkGap)) {
                        if (e.item === Rest) RestMark(rest[0]) else last[e.item]?.let { WorkMark(it) }
                    }
                }
            }
        }
    }
}

@Composable
private fun RestMark(count: Int) {
    val c = Tint.colors
    Box(Modifier.size(MarkSize).clip(RoundedCornerShape(MarkSize * .33f)).background(c.surface2), contentAlignment = Alignment.Center) {
        Text("+$count", style = Tint.type.label.copy(fontSize = with(LocalDensity.current) { 13.dp.toSp() }), color = c.ink2, maxLines = 1)
    }
}

@Composable
private fun WorkMark(w: DockWork) {
    val c = Tint.colors
    val waiting = w.state == WorkState.Waiting
    val p = c.hue(if (w.state == WorkState.Failed) MessageKind.Error.hue else w.hue)
    val bg by animateColorAsState(if (waiting) c.surface2 else p.surface2, label = "markBg")
    val ink by animateColorAsState(if (waiting) c.ink3 else p.accent, label = "markInk")
    val fill by animateColorAsState(p.accent, label = "markFill")
    val level = animateFloatAsState(
        when (w.state) { WorkState.Waiting -> 0f; WorkState.Working -> w.progress.coerceIn(0f, 1f); else -> 1f },
        Tint.motion.page(), label = "markLevel",
    )
    val icon = when (w.state) { WorkState.Done -> Icons.Check; WorkState.Failed -> Icons.Warn; else -> w.icon }
    val letter = w.name.trim().take(1).uppercase()
    Box(Modifier.size(MarkSize).clip(RoundedCornerShape(MarkSize * .33f)).background(bg)) {
        MarkFace(icon, letter, ink)
        // The same face again in the filled colours, cut off at the level, so the edge crosses the letter cleanly.
        Box(
            Modifier.matchParentSize().drawWithContent {
                clipRect(top = size.height * (1f - level.value)) {
                    drawRect(fill)
                    this@drawWithContent.drawContent()
                }
            },
        ) { MarkFace(icon, letter, p.onAccent) }
    }
}

/** The step's icon or the job's letter; a new step slides up as the old one leaves. Sized in dp: it is a picture, not text to read. */
@Composable
private fun MarkFace(icon: TintIcon?, letter: String, color: Color) {
    val move = Tint.motion.page<IntOffset>()
    AnimatedContent(
        icon,
        Modifier.fillMaxSize(),
        transitionSpec = { (slideInVertically(move) { it / 5 } + fadeIn(tween(180))) togetherWith (slideOutVertically(move) { -it / 6 } + fadeOut(tween(120))) },
        contentKey = { it?.name },
        label = "markFace",
    ) { i ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (i != null) Icon(i, tint = color, size = 19.dp)
            else with(LocalDensity.current) {
                Text(letter, style = Tint.type.cardTitle.copy(fontSize = 17.dp.toSp(), lineHeight = 19.dp.toSp()), color = color, maxLines = 1)
            }
        }
    }
}
