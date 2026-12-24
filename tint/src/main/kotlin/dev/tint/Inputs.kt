package dev.tint

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.shadow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.scaleOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.Role
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/* ---------------- outlined text field: label sits on the border ---------------- */

@Composable
fun OutlinedField(
    label: String,
    state: TextFieldState,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    prefix: String? = null,
    helper: String? = null,
    error: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    /** Filters or limits what can be typed, such as [decimalOnly]. */
    inputTransformation: InputTransformation? = null,
    /** Runs on the keyboard's Done key; the key shows Done when this is set. */
    onSubmit: (() -> Unit)? = null,
    /** The colour behind the field, so the label's cut-out matches it. */
    background: Color = Tint.colors.bg,
) {
    val c = Tint.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val isError = error != null
    val border by animateColorAsState(if (isError) c.error else if (focused) c.accent else c.line2, label = "fb")
    val width by animateDpAsState(if (focused || isError) 2.dp else 1.5.dp, label = "fw")
    val shape = Tint.shapes.field
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.padding(top = 8.dp)) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(shape)
                    .border(width, border, shape)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (prefix != null) Text(prefix, style = Tint.type.body.copy(fontSize = Tint.type.bodyStrong.fontSize), color = c.ink2, modifier = Modifier.padding(end = 4.dp))
                Box(Modifier.weight(1f)) {
                    if (state.text.isEmpty() && placeholder.isNotEmpty()) Text(placeholder, style = Tint.type.body, color = c.ink3)
                    BasicTextField(
                        state = state,
                        lineLimits = TextFieldLineLimits.SingleLine,
                        inputTransformation = inputTransformation,
                        interactionSource = source,
                        textStyle = Tint.type.body.copy(color = c.ink, fontSize = Tint.type.body.fontSize),
                        cursorBrush = SolidColor(c.accent),
                        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = if (onSubmit != null) ImeAction.Done else ImeAction.Default),
                        onKeyboardAction = onSubmit?.let { submit -> KeyboardActionHandler { submit() } },
                        modifier = Modifier.fillMaxWidth().semantics { contentDescription = label },
                    )
                }
            }
            Text(
                label,
                style = Tint.type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Medium),
                color = if (isError) c.error else if (focused) c.ink else c.ink2,
                modifier = Modifier.offset(x = 15.dp, y = (-8).dp).background(background).padding(horizontal = 5.dp),
            )
        }
        val msg = error ?: helper
        if (msg != null) Text(msg, style = Tint.type.caption, color = if (isError) c.error else c.ink2, modifier = Modifier.padding(start = 20.dp, top = 5.dp))
    }
}

/* ---------------- search header ---------------- */

/**
 * How search sits in a page header (round 5, 24 December):
 * - [Bar]: a flat bar always under the title. Focusing it folds the title away and slides in Cancel;
 *   recent searches show as chips under it.
 * - [Lifted]: a raised capsule under the title. Focusing it widens it to the edges and drops recent
 *   searches below it.
 * - [Title]: a search icon by the title. Tapping it turns the title itself into the field.
 * [expanded] is true while searching; the caller filters by [query] then.
 */
enum class SearchStyle { Bar, Lifted, Title }

@Composable
fun SearchHeader(
    title: String,
    /** What is typed; closing the search clears it. */
    query: TextFieldState,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    titleStyle: TextStyle = Tint.type.sectionTitle,
    subtitle: String? = null,
    placeholder: String = "Search your things",
    /** Recent searches, offered while the field is empty; tapping one searches for it. */
    recent: List<String> = emptyList(),
    style: SearchStyle = Tint.config.search,
    /** Buttons by the title, such as a sort menu. They hide while searching. */
    actions: @Composable RowScope.() -> Unit = {},
) {
    val c = Tint.colors
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val page = Tint.motion.page<Float>()
    fun close() { query.clearText(); focusManager.clearFocus(force = true); onExpandedChange(false) }
    @Composable
    fun TitleBlock(m: Modifier = Modifier) = Row(m.fillMaxWidth().heightIn(min = 52.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            if (subtitle != null) Text(subtitle, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = c.ink2, modifier = Modifier.padding(start = 2.dp), maxLines = 1)
            Text(title, style = titleStyle, modifier = Modifier.padding(start = 2.dp), maxLines = 1)
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
    @Composable
    fun Field(m: Modifier, textStyle: TextStyle, placeholderStyle: TextStyle = textStyle) = Box(m, contentAlignment = Alignment.CenterStart) {
        if (query.text.isEmpty()) Text(placeholder, style = placeholderStyle, color = c.ink3, maxLines = 1)
        BasicTextField(
            state = query, lineLimits = TextFieldLineLimits.SingleLine,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            textStyle = textStyle.copy(color = c.ink), cursorBrush = SolidColor(c.accent),
            modifier = Modifier.fillMaxWidth().focusRequester(focus).onFocusChanged { if (it.isFocused && !expanded) onExpandedChange(true) }.semantics { contentDescription = "Search" },
        )
    }
    @Composable
    fun RecentChips() = AnimatedVisibility(expanded && query.text.isEmpty() && recent.isNotEmpty(), enter = growIn(), exit = shrinkOut()) {
        Row(Modifier.padding(top = 10.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Recent", style = Tint.type.label, color = c.ink3)
            recent.forEach { r -> Chip(r, false, { query.setTextAndPlaceCursorAtEnd(r) }) }
        }
    }
    when (style) {
        SearchStyle.Bar -> Column(modifier.fillMaxWidth()) {
            AnimatedVisibility(!expanded, enter = growIn(), exit = shrinkOut()) { TitleBlock(Modifier.padding(bottom = 10.dp)) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                val ring by animateColorAsState(if (expanded) c.accent else Color.Transparent, Tint.motion.page(), label = "barRing")
                Row(
                    Modifier.weight(1f).height(50.dp).clip(Tint.shapes.field).background(c.surface2).border(1.5.dp, ring, Tint.shapes.field)
                        .pressable(scale = 1f, role = null) { focus.requestFocus() }.padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Search, tint = c.ink2, size = 20.dp)
                    Field(Modifier.weight(1f), Tint.type.body)
                    AnimatedVisibility(query.text.isNotEmpty(), enter = scaleIn(Tint.motion.page()) + fadeIn(), exit = scaleOut(Tint.motion.page()) + fadeOut()) {
                        IconButton(Icons.Close, "Clear", { query.clearText() }, size = 40.dp)
                    }
                }
                AnimatedVisibility(expanded, enter = growIn(horizontal = true), exit = shrinkOut(horizontal = true)) {
                    TextButton("Cancel", ::close, Modifier.padding(start = 4.dp))
                }
            }
            RecentChips()
        }
        SearchStyle.Lifted -> Column(modifier.fillMaxWidth()) {
            AnimatedVisibility(!expanded, enter = growIn(), exit = shrinkOut()) { TitleBlock(Modifier.padding(bottom = 10.dp)) }
            val open by animateFloatAsState(if (expanded) 1f else 0f, page, label = "lifted")
            Column(
                Modifier
                    .padding(horizontal = (10f * (1f - open)).dp)
                    .shadow((6f + 10f * open).dp, RoundedCornerShape((26f - 8f * open).dp))
                    .clip(RoundedCornerShape((26f - 8f * open).dp))
                    .background(c.elevated)
                    .animateContentSize(Tint.motion.page()),
            ) {
                Row(
                    Modifier.fillMaxWidth().height(52.dp).pressable(scale = 1f, role = null) { focus.requestFocus() }.padding(start = 6.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Crossfade(expanded, label = "liftedLead") { e ->
                        if (e) IconButton(Icons.Back, "Close search", ::close, size = 44.dp)
                        else Box(Modifier.size(44.dp), contentAlignment = Alignment.Center) { Icon(Icons.Search, tint = c.ink2, size = 20.dp) }
                    }
                    Field(Modifier.weight(1f), Tint.type.body)
                    if (query.text.isNotEmpty()) IconButton(Icons.Close, "Clear", { query.clearText() }, size = 44.dp)
                }
                if (expanded && query.text.isEmpty() && recent.isNotEmpty()) Column(Modifier.padding(bottom = 6.dp)) {
                    Divider(Modifier.padding(horizontal = 16.dp))
                    recent.forEachIndexed { i, r ->
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 46.dp).appear(i).pressable(scale = .98f) { query.setTextAndPlaceCursorAtEnd(r) }.padding(horizontal = 18.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Icon(Icons.Refresh, tint = c.ink3, size = 18.dp)
                            Text(r, style = Tint.type.row, modifier = Modifier.weight(1f), maxLines = 1)
                        }
                    }
                }
            }
        }
        SearchStyle.Title -> Column(modifier.fillMaxWidth()) {
            val move = Tint.motion.page<IntOffset>()
            Box(Modifier.fillMaxWidth().heightIn(min = if (subtitle != null) 64.dp else 52.dp), contentAlignment = Alignment.BottomStart) {
                androidx.compose.animation.AnimatedVisibility(!expanded, enter = slideInVertically(move) { -it / 2 } + fadeIn(), exit = slideOutVertically(move) { -it / 2 } + fadeOut()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TitleBlock(Modifier.weight(1f))
                        IconButton(Icons.Search, "Search", { onExpandedChange(true) }, size = 48.dp)
                    }
                }
                androidx.compose.animation.AnimatedVisibility(expanded, enter = slideInVertically(move) { it / 2 } + fadeIn(), exit = slideOutVertically(move) { it / 2 } + fadeOut()) {
                    // The field takes the title's place, and its hint starts at the title's size and settles to body size.
                    val grow = remember { Animatable(0f) }
                    LaunchedEffect(Unit) { grow.animateTo(1f, page); focus.requestFocus() }
                    val size = androidx.compose.ui.unit.lerp(titleStyle.fontSize, Tint.type.body.fontSize, grow.value)
                    Row(Modifier.fillMaxWidth().height(52.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(Icons.Back, "Close search", ::close, size = 44.dp)
                        Field(Modifier.weight(1f), Tint.type.body, placeholderStyle = titleStyle.copy(fontSize = size))
                        if (query.text.isNotEmpty()) IconButton(Icons.Close, "Clear", { query.clearText() }, size = 44.dp)
                    }
                }
            }
            RecentChips()
        }
    }
}

/* ---------------- select: inline (the pick) or in a menu under the field ---------------- */

data class SelectOption(val code: String, val name: String, val symbol: String)

/** The closed select: the symbol, the label and the chosen name, with a chevron that turns when open. */
@Composable
private fun SelectField(label: String, cur: SelectOption, open: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Tint.colors
    val rot by animateFloatAsState(if (open) 180f else 0f, Tint.motion.spec(), label = "rot")
    Row(
        modifier
            .fillMaxWidth()
            .height(62.dp)
            .semantics(mergeDescendants = true) { role = Role.DropdownList; stateDescription = if (open) "Open" else "Closed" }
            .pressable(scale = .98f, onClick = onClick)
            .clip(Tint.shapes.field)
            .background(c.surface2)
            .padding(start = 10.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(40.dp).clip(CircleShape).background(c.surface), contentAlignment = Alignment.Center) { Text(cur.symbol, style = Tint.type.bodyStrong) }
        Column(Modifier.weight(1f)) {
            Text(label, style = Tint.type.caption.copy(fontSize = Tint.type.label.fontSize), color = c.ink2)
            Text(cur.name, style = Tint.type.bodyStrong)
        }
        Icon(Icons.ChevronDown, tint = c.ink2, modifier = Modifier.graphicsLayer { rotationZ = rot })
    }
}

/** Select whose options open right under the field and push the rest down (the picked style). */
@Composable
fun InlineSelect(
    label: String,
    options: List<SelectOption>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Tint.colors
    var open by remember { mutableStateOf(false) }
    val cur = options.firstOrNull { it.code == selected } ?: options.first()
    Column(modifier.fillMaxWidth()) {
        SelectField(label, cur, open) { open = !open }
        AnimatedVisibility(open, enter = expandVertically(Tint.motion.page()) + fadeIn(), exit = shrinkVertically(Tint.motion.page()) + fadeOut()) {
            Column(Modifier.padding(top = 6.dp)) {
                options.forEach { o ->
                    val on = o.code == selected
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .pressable(scale = .98f) { onSelect(o.code); open = false }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(Modifier.size(32.dp).clip(CircleShape).background(c.surface2), contentAlignment = Alignment.Center) { Text(o.symbol, style = Tint.type.rowStrong) }
                        Text(o.name, style = Tint.type.row, modifier = Modifier.weight(1f))
                        Text(o.code, style = Tint.type.caption, color = c.ink2)
                        Radio(on)
                    }
                }
            }
        }
    }
}

/**
 * Select whose options open in a popup menu anchored under the field, as wide as the field.
 * Use it where pushing the page down would be jarring, such as near the bottom of a sheet.
 */
@Composable
fun MenuSelect(
    label: String,
    options: List<SelectOption>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by remember { mutableStateOf(false) }
    var width by remember { mutableIntStateOf(0) }
    val anchor = rememberMenuAnchor()
    val cur = options.firstOrNull { it.code == selected } ?: options.first()
    Box(modifier.fillMaxWidth()) {
        SelectField(label, cur, open, anchor.modifier.onSizeChanged { width = it.width }) { open = !open }
        PopupMenu(open, { open = false }, anchor = anchor.bounds, alignEnd = false, width = with(LocalDensity.current) { width.toDp() }) {
            options.forEach { o -> MenuOption(o.name, o.code == selected, leading = o.symbol, trailing = o.code) { onSelect(o.code); open = false } }
        }
    }
}

@Composable
fun Radio(selected: Boolean) {
    val c = Tint.colors
    val ring by animateColorAsState(if (selected) c.accent else c.line2, label = "radio")
    val dot by animateFloatAsState(if (selected) 1f else 0f, Tint.motion.spec(), label = "dot")
    Box(Modifier.size(22.dp).border(2.dp, ring, CircleShape), contentAlignment = Alignment.Center) {
        Box(Modifier.size(10.dp).graphicsLayer { scaleX = dot; scaleY = dot }.clip(CircleShape).background(c.accent))
    }
}

/* ---------------- tabs as chips ---------------- */

@Composable
fun ChipTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        tabs.forEachIndexed { i, t -> Chip(t, i == selected, { onSelect(i) }) }
    }
}

/* ---------------- slider: thin track, white knob that grows while dragging ---------------- */

@Composable
fun ThinSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    step: Float = 1f,
    label: String = "",
    /** Paint the whole track with this instead of a filled part, e.g. a hue rainbow. */
    track: Brush? = null,
) {
    val c = Tint.colors
    var widthPx by remember { mutableFloatStateOf(1f) }
    var dragging by remember { mutableStateOf(false) }
    val knob by animateDpAsState(if (dragging) 30.dp else 24.dp, Tint.motion.press(), label = "knob")
    val frac = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    fun set(x: Float) {
        val raw = range.start + (x / widthPx).coerceIn(0f, 1f) * (range.endInclusive - range.start)
        val v = ((raw / step).roundToInt() * step).coerceIn(range.start, range.endInclusive)
        if (v != value) { onValueChange(v); if (step > 1f) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick) }
    }
    Box(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .onSizeChanged { widthPx = it.width.toFloat() }
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(value, range)
                setProgress { t -> onValueChange(t.coerceIn(range.start, range.endInclusive)); true }
            }
            .pointerInput(range, step) { detectTapGestures { set(it.x) } }
            .pointerInput(range, step) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true; set(it.x) },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { ch, _ -> set(ch.position.x) }
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (track != null) Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(track))
        else Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(c.surface2)) {
            Box(Modifier.fillMaxWidth(frac).fillMaxHeight().background(c.accent))
        }
        val x = with(density) { (frac * widthPx).toDp() } - knob / 2
        Box(
            Modifier
                .offset(x = x)
                .size(knob)
                .graphicsLayer { shadowElevation = 6f; shape = CircleShape; clip = true }
                .background(Color.White)
                .then(if (track != null) Modifier.border(2.dp, c.line2, CircleShape) else Modifier),
        )
    }
}

/* ---------------- stepper as a settings row ---------------- */

@Composable
fun StepperRow(
    title: String,
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    range: IntRange = 1..9,
) {
    val c = Tint.colors
    Row(modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = Tint.type.rowStrong)
            if (subtitle != null) Text(subtitle, style = Tint.type.caption, color = c.ink2)
        }
        StepButton(Icons.Minus, "Fewer", value > range.first) { onValueChange(value - 1) }
        Box(Modifier.width(36.dp), contentAlignment = Alignment.Center) {
            RollingText(value.toString(), style = Tint.type.bodyStrong.copy(fontSize = Tint.type.barTitle.fontSize * .9f))
        }
        StepButton(Icons.Plus, "More", value < range.last) { onValueChange(value + 1) }
    }
}

@Composable
private fun StepButton(icon: TintIcon, desc: String, enabled: Boolean, onClick: () -> Unit) {
    val c = Tint.colors
    Box(
        Modifier
            .size(36.dp)
            .graphicsLayer { alpha = if (enabled) 1f else .3f }
            .pressable(enabled = enabled, scale = .86f, onClick = onClick)
            .border(1.5.dp, c.line2, CircleShape)
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, size = 18.dp) }
}

/* ---------------- time picker: type it ---------------- */

@Composable
fun TimeInput(hour: Int, minute: Int, pm: Boolean, onChange: (h: Int, m: Int, pm: Boolean) -> Unit, modifier: Modifier = Modifier) {
    val c = Tint.colors
    val hState = remember { TextFieldState(hour.toString()) }
    val mState = remember { TextFieldState(minute.toString().padStart(2, '0')) }
    val latest by rememberUpdatedState(Triple(hour, minute, pm))
    val change by rememberUpdatedState(onChange)
    // Typing a valid hour or minute reports it; a half-typed or empty box waits.
    LaunchedEffect(hState, mState) {
        launch { snapshotFlow { hState.text.toString() }.collect { t -> t.toIntOrNull()?.takeIf { it in 1..12 && it != latest.first }?.let { change(it, latest.second, latest.third) } } }
        snapshotFlow { mState.text.toString() }.collect { t -> t.toIntOrNull()?.takeIf { it in 0..59 && it != latest.second }?.let { change(latest.first, it, latest.third) } }
    }
    // A change from outside (another control, a reset) shows in the boxes.
    LaunchedEffect(hour) { if (hState.text.toString().toIntOrNull() != hour) hState.setTextAndPlaceCursorAtEnd(hour.toString()) }
    LaunchedEffect(minute) { if (mState.text.toString().toIntOrNull() != minute) mState.setTextAndPlaceCursorAtEnd(minute.toString().padStart(2, '0')) }
    val box = TextStyle(fontFamily = Tint.type.display, fontWeight = Tint.type.bigNumber.fontWeight, fontSize = Tint.type.pageTitle.fontSize, color = c.ink, textAlign = TextAlign.Center)
    @Composable
    fun Field(state: TextFieldState, desc: String, caption: String) {
        val source = remember { MutableInteractionSource() }
        val focused by source.collectIsFocusedAsState()
        val bg by animateColorAsState(if (focused) c.accent else c.surface2, label = "tb")
        Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(Modifier.size(80.dp, 72.dp).clip(RoundedCornerShape(18.dp)).background(bg), contentAlignment = Alignment.Center) {
                BasicTextField(
                    state = state, inputTransformation = digitsOnly(2), lineLimits = TextFieldLineLimits.SingleLine,
                    interactionSource = source,
                    textStyle = box.copy(color = if (focused) c.onAccent else c.ink),
                    cursorBrush = SolidColor(if (focused) c.onAccent else c.accent),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().semantics { contentDescription = desc },
                )
            }
            Text(caption, style = Tint.type.caption.copy(fontSize = Tint.type.label.fontSize), color = c.ink2, modifier = Modifier.padding(start = 4.dp))
        }
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
        Field(hState, "Hour", "Hour")
        Text(":", style = box, modifier = Modifier.height(72.dp).padding(top = 8.dp))
        Field(mState, "Minutes", "Minute")
        Column(
            Modifier.padding(start = 4.dp).size(52.dp, 72.dp).clip(RoundedCornerShape(14.dp)).border(1.5.dp, c.line2, RoundedCornerShape(14.dp)),
        ) {
            listOf("AM" to false, "PM" to true).forEachIndexed { i, (t, isPm) ->
                if (i == 1) Box(Modifier.fillMaxWidth().height(1.5.dp).background(c.line2))
                val on = pm == isPm
                Box(
                    Modifier.weight(1f).fillMaxWidth()
                        .background(if (on) c.accent.copy(alpha = .22f) else Color.Transparent)
                        .pressable(scale = .95f) { onChange(hour, minute, isPm) },
                    contentAlignment = Alignment.Center,
                ) { Text(t, style = Tint.type.label, color = if (on) c.ink else c.ink2) }
            }
        }
    }
}

/* ---------------- PIN pad: round keys, dots that fill ---------------- */

@Composable
fun PinPad(
    check: (String) -> Boolean,
    onSuccess: () -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 4,
    title: String = "Enter your PIN",
    hint: String? = null,
    onBiometric: (() -> Unit)? = null,
) {
    val c = Tint.colors
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf(hint ?: "") }
    var ok by remember { mutableStateOf(false) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    fun press(k: String) {
        if (ok) return
        haptic.performHapticFeedback(HapticFeedbackType.KeyboardTap)
        pin = when (k) { "del" -> pin.dropLast(1); else -> if (pin.length < length) pin + k else pin }
        if (pin.length == length) {
            if (check(pin)) { ok = true; message = "Unlocked"; onSuccess() }
            else scope.launch {
                haptic.performHapticFeedback(HapticFeedbackType.Reject)
                message = "That’s not it. Try again"
                for (x in listOf(-10f, 9f, -6f, 3f, 0f)) shake.animateTo(x, tween(60))
                pin = ""
            }
        }
    }
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (ok) "Unlocked" else title, style = Tint.type.bodyStrong)
        Row(Modifier.padding(vertical = 18.dp).graphicsLayer { translationX = shake.value * density }, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(length) { i ->
                val filled = i < pin.length
                val s by animateFloatAsState(if (filled) 1.1f else 1f, Tint.motion.spec(), label = "pd")
                Box(
                    Modifier.size(13.dp).graphicsLayer { scaleX = s; scaleY = s }.clip(CircleShape)
                        .background(if (ok) c.ok else if (filled) c.ink else Color.Transparent)
                        .border(1.5.dp, if (filled || ok) Color.Transparent else c.ink3, CircleShape),
                )
            }
        }
        Text(message, style = Tint.type.caption, color = c.ink2, modifier = Modifier.height(20.dp))
        val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "bio", "0", "del")
        Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            keys.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                    row.forEach { k ->
                        val fn = k == "bio" || k == "del"
                        Box(
                            Modifier
                                .size(66.dp)
                                .pressable(scale = .9f) {
                                    if (k == "bio") { if (onBiometric != null) onBiometric() else { ok = true; message = "Unlocked"; pin = "x".repeat(length); onSuccess() } }
                                    else press(k)
                                }
                                .clip(CircleShape)
                                .background(if (fn) Color.Transparent else c.surface2)
                                .semantics { contentDescription = when (k) { "bio" -> "Use fingerprint"; "del" -> "Delete"; else -> k } },
                            contentAlignment = Alignment.Center,
                        ) {
                            when (k) {
                                "bio" -> Icon(Icons.Fingerprint, size = 26.dp)
                                "del" -> Icon(Icons.Backspace, size = 26.dp)
                                else -> Text(k, style = Tint.type.cardTitle.copy(fontSize = Tint.type.cardTitle.fontSize * 1.15f))
                            }
                        }
                    }
                }
            }
        }
    }
}

