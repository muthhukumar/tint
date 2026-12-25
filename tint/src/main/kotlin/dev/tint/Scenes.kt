package dev.tint

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/* ---------------- scenes (round 7, picked 25 December): a card that plays the work it is doing ---------------- */

/** How far a scene rises as it comes and goes. */
private val SceneRise = 10.dp

/**
 * A card's content that turns into a stage while the card's own job runs. At rest ([scene] null) it shows
 * [rest]; each step of the job then plays as its own picture in the same space, so nothing else on the page
 * moves. Use it inside the card, and draw each step as what it is: [TransferScene] for bytes, [ChecksScene]
 * for things being verified, [MarkScene] for a step that can't be measured, [StopScene] when it fails.
 *
 * [sceneKey] says when a step is a new scene rather than the same one moving on. By default that is the
 * scene's class (or the enum value), which suits `Downloading(progress)`, `Verifying`, and so on.
 */
@Composable
fun <S : Any> Stage(
    scene: S?,
    modifier: Modifier = Modifier,
    sceneKey: (S) -> Any = { if (it is Enum<*>) it else it::class },
    rest: @Composable () -> Unit,
    play: @Composable (S) -> Unit,
) {
    // What each scene last looked like, for the one that is leaving.
    val last = remember { HashMap<Any, S>() }
    val now = scene?.let(sceneKey)
    if (scene != null && now != null) last[now] = scene
    val entries = rememberAnimatedEntries(listOfNotNull(now))
    last.keys.retainAll(entries.mapTo(HashSet()) { it.item })
    val restAlpha by animateFloatAsState(if (scene == null) 1f else 0f, Tint.motion.page(), label = "rest")
    Layout(
        contents = listOf(
            {
                Box(Modifier.graphicsLayer { alpha = restAlpha }.then(if (scene == null) Modifier else Modifier.clearAndSetSemantics {}), propagateMinConstraints = true) { rest() }
            },
            { entries.forEach { e -> key(e.item) { Scene(e) { last[e.item]?.let { play(it) } } } } },
        ),
        // Room for a scene to rise in: animating the size clips at the edges.
        modifier = modifier.blurRoom(SceneRise).animateContentSize(Tint.motion.page()).padding(SceneRise),
    ) { (rests, scenes), constraints ->
        val r = rests.first().measure(constraints)
        // A scene fills the resting card, and may ask for more (large text) but never gets less.
        val s = scenes.map { it.measure(Constraints(r.width, r.width, r.height, Constraints.Infinity)) }
        layout(r.width, constraints.constrainHeight(maxOf(r.height, s.maxOfOrNull { it.height } ?: 0))) {
            r.place(0, 0)
            s.forEach { it.place(0, 0) }
        }
    }
}

@Composable
private fun Scene(e: AnimatedEntry<Any>, content: @Composable () -> Unit) {
    val spec = Tint.motion.page<Float>()
    val shown by rememberTransition(e.visibility, label = "scene").animateFloat({ spec }, label = "sceneShown") { if (it) 1f else 0f }
    val leaving = !e.visibility.targetState
    Box(
        Modifier
            .graphicsLayer {
                alpha = shown
                translationY = (1f - shown) * SceneRise.toPx() * if (leaving) -1f else 1f
            }
            .pointerInput(Unit) {} // a tap on a scene never reaches the resting card's buttons under it
            .then(if (leaving) Modifier.clearAndSetSemantics {} else Modifier),
        propagateMinConstraints = true,
    ) { content() }
}

/* ---------------- bytes moving ---------------- */

/**
 * Turns "this many bytes so far" into what [TransferScene] draws. Make one per transfer and [report] to it
 * as bytes arrive. [total] is 0 or less when the server didn't say.
 */
@Stable
class TransferMeter(val total: Long, val columns: Int = 32) {
    var done by mutableLongStateOf(0L)
        private set
    /** Bytes a second lately; 0 until there is enough to tell. */
    var speed by mutableFloatStateOf(0f)
        private set
    /** Bytes a second for each slice of the file that has arrived; the file has [columns] slices. 0: it was there before. */
    val slices = mutableStateListOf<Float>()

    val fraction: Float get() = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f

    // When recent slices ended: time and bytes. The speed shown is over these, so it doesn't flicker.
    private val marks = ArrayDeque<Pair<Long, Long>>()

    /**
     * [done] bytes in all have arrived by [atMs], any clock that only goes forward. The first report starts
     * the clock: what had already arrived by then (a resumed download) counts as there, with no speed.
     */
    fun report(done: Long, atMs: Long = System.nanoTime() / 1_000_000) {
        this.done = done
        val from = marks.lastOrNull()
        val filled = if (total > 0) (done.coerceAtMost(total) * columns / total).toInt() else 0
        if (from == null) { marks += atMs to done; repeat(filled) { slices += 0f }; return }
        if (total > 0 && filled <= slices.size) return
        if (total <= 0 && atMs - from.first < 250) return
        val rate = perSecond(from, atMs to done)
        repeat(filled - slices.size) { slices += rate }
        marks += atMs to done
        if (marks.size > 5) marks.removeFirst()
        speed = perSecond(marks.first(), marks.last())
    }

    private fun perSecond(a: Pair<Long, Long>, b: Pair<Long, Long>) = (b.second - a.second) * 1000f / (b.first - a.first).coerceAtLeast(1)
}

/** "4.2 MB", or "840 KB" under a megabyte. [unitOf] picks the unit when two sizes are shown side by side. */
internal fun byteWords(bytes: Long, unitOf: Long = bytes, unit: Boolean = true): String =
    if (unitOf >= 1_000_000) "%.1f".format(bytes / 1e6) + if (unit) " MB" else ""
    else "${bytes / 1000}" + if (unit) " KB" else ""

/**
 * Bytes arriving: how much, how fast, and one column for each slice of the file, as tall as that slice was
 * fast. The width is the progress and the shape is the connection, so both can be read at a glance.
 */
@Composable
fun TransferScene(meter: TransferMeter, hue: Float, modifier: Modifier = Modifier, verb: String = "Downloading") {
    val c = Tint.colors
    val p = c.hue(hue)
    val known = meter.total > 0
    val unitOf = if (known) meter.total else meter.done
    // Drawn from two moving values, so a new column grows and the others settle to a new peak without recomposing.
    val grown = animateFloatAsState(meter.slices.size.toFloat(), Tint.motion.page(), label = "slices")
    val peak = animateFloatAsState(meter.slices.maxOrNull() ?: 1f, Tint.motion.page(), label = "peak")
    Column(
        modifier.fillMaxWidth().clearAndSetSemantics {
            contentDescription = if (known) "$verb ${byteWords(meter.total)}" else verb
            progressBarRangeInfo = if (known) ProgressBarRangeInfo(meter.fraction, 0f..1f) else ProgressBarRangeInfo.Indeterminate
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                byteWords(meter.done, unitOf, unit = !known),
                style = Tint.type.bigNumber.copy(fontSize = 36.sp, lineHeight = 38.sp, fontFeatureSettings = "tnum"), maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
            Text(if (known) "of ${byteWords(meter.total)}" else "", style = Tint.type.caption, color = c.ink2, modifier = Modifier.weight(1f).alignByBaseline())
            if (meter.speed > 0f) Text(
                "${byteWords(meter.speed.toLong())}/s", style = Tint.type.caption.copy(fontFeatureSettings = "tnum"), color = c.ink2, maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
        }
        if (known) Canvas(Modifier.padding(top = 12.dp).fillMaxWidth().weight(1f)) {
            val gap = 3.dp.toPx()
            val w = (size.width - gap * (meter.columns - 1)) / meter.columns
            val low = 4.dp.toPx().coerceAtMost(size.height)
            for (i in 0 until meter.columns) {
                val up = (grown.value - i).coerceIn(0f, 1f)
                val full = (meter.slices.getOrElse(i) { 0f } / peak.value.coerceAtLeast(1f)).coerceIn(0f, 1f) * size.height
                val h = low + (full - low).coerceAtLeast(0f) * up
                drawRoundRect(if (up > 0f) p.accent else c.surface2, Offset(i * (w + gap), size.height - h), Size(w, h), CornerRadius(w / 2))
            }
        } else {
            Spacer(Modifier.weight(1f))
            LoadingBar(Modifier.fillMaxWidth(), color = p.accent)
        }
    }
}

/* ---------------- things being verified ---------------- */

/** One thing being checked: what it is, what was found, and whether it passed (null: not checked yet). */
@Immutable
data class Check(val label: String, val value: String, val passed: Boolean? = null)

/** What is being checked, two to a row. Each lights up with a tick as it passes; one that fails turns red. */
@Composable
fun ChecksScene(checks: List<Check>, hue: Float, modifier: Modifier = Modifier) {
    val words = "${checks.count { it.passed == true }} of ${checks.size} checks passed" +
        checks.filter { it.passed == false }.joinToString("") { ". ${it.label}: ${it.value}" }
    Layout(
        content = { checks.forEach { CheckTile(it, hue) } },
        modifier = modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = words; liveRegion = LiveRegionMode.Polite },
    ) { tiles, constraints ->
        val gap = 8.dp.roundToPx()
        val w = constraints.maxWidth
        val half = (w - gap) / 2
        // An odd one out at the end takes the whole row.
        fun widthOf(i: Int) = if (i == tiles.lastIndex && i % 2 == 0) w else half
        val rows = (tiles.size + 1) / 2
        val share = if (rows == 0) 0 else (constraints.minHeight - gap * (rows - 1)) / rows
        val heights = List(rows) { r -> maxOf(share, (r * 2..minOf(r * 2 + 1, tiles.lastIndex)).maxOf { tiles[it].maxIntrinsicHeight(widthOf(it)) }) }
        val placed = tiles.mapIndexed { i, t -> t.measure(Constraints.fixed(widthOf(i), heights[i / 2])) }
        layout(w, maxOf(constraints.minHeight, heights.sum() + gap * (rows - 1).coerceAtLeast(0))) {
            placed.forEachIndexed { i, t -> t.place(if (i % 2 == 0) 0 else half + gap, heights.take(i / 2).sum() + gap * (i / 2)) }
        }
    }
}

@Composable
private fun CheckTile(check: Check, hue: Float) {
    val c = Tint.colors
    val p = c.hue(if (check.passed == false) MessageKind.Error.hue else hue)
    val known = check.passed != null
    val bg by animateColorAsState(if (known) p.surface else c.surface2, label = "checkBg")
    val label by animateColorAsState(if (known) p.ink2 else c.ink2, label = "checkLabel")
    val value by animateColorAsState(if (known) p.ink else c.ink3, label = "checkValue")
    val tick by animateFloatAsState(if (known) 1f else 0f, Tint.motion.page(), label = "checkTick")
    Column(
        Modifier.clip(RoundedCornerShape(18.dp)).background(bg).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(check.label, style = Tint.type.label, color = label, modifier = Modifier.weight(1f))
            Box(Modifier.size(16.dp)) {
                if (check.passed == false) Icon(Icons.Warn, tint = p.accent, size = 16.dp, modifier = Modifier.graphicsLayer { alpha = tick })
                else if (tick > 0f) TickMark(tick, p.accent, Modifier.size(16.dp), stroke = 1.8.dp)
            }
        }
        Text(check.value, style = Tint.type.caption.copy(fontWeight = Tint.type.rowStrong.fontWeight), color = value)
    }
}

/* ---------------- a step that can't be measured, and a stop ---------------- */

/** A step with nothing to count: the object itself, what is happening to it, and what to expect. No made-up progress. */
@Composable
fun MarkScene(title: String, detail: String, modifier: Modifier = Modifier, mark: @Composable () -> Unit) {
    Column(
        modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Box(Modifier.padding(bottom = 8.dp).clearAndSetSemantics {}) { mark() }
        Text(title, style = Tint.type.rowStrong, align = TextAlign.Center)
        Text(detail, style = Tint.type.caption, color = Tint.colors.ink2, align = TextAlign.Center)
    }
}

/** The job stopped: what went wrong, what it means, and what to do about it. [other] is a way to leave it for now. */
@Composable
fun StopScene(
    title: String,
    text: String,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    other: String? = null,
    onOther: () -> Unit = {},
) {
    val c = Tint.colors
    Column(modifier.fillMaxWidth()) {
        Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Warn, tint = c.hue(MessageKind.Error.hue).accent, size = 20.dp)
                Text(title, style = Tint.type.rowStrong)
            }
            Text(text, style = Tint.type.caption, color = c.ink2, modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.height(14.dp))
        Spacer(Modifier.weight(1f))
        ActionPair {
            Button(action, onAction)
            if (other != null) Button(other, onOther, kind = ButtonKind.Secondary)
        }
    }
}

/** One or two buttons across the full width: side by side, the first taking what is left, or stacked when their words don't fit. */
@Composable
private fun ActionPair(content: @Composable () -> Unit) = Layout(content, Modifier.fillMaxWidth()) { buttons, constraints ->
    val gap = 8.dp.roundToPx()
    val w = constraints.maxWidth
    val wants = buttons.map { it.maxIntrinsicWidth(Constraints.Infinity) }
    val stacked = buttons.size > 1 && wants.sum() + gap > w
    val placed = buttons.mapIndexed { i, b ->
        val mine = when { stacked || buttons.size == 1 -> w; i == 0 -> w - gap - wants[1]; else -> wants[1] }
        b.measure(Constraints.fixedWidth(mine))
    }
    val h = if (stacked) placed.sumOf { it.height } + gap else placed.maxOf { it.height }
    layout(w, h) { placed.forEachIndexed { i, p -> if (i == 0) p.place(0, 0) else if (stacked) p.place(0, placed[0].height + gap) else p.placeRelative(w - p.width, 0) } }
}
