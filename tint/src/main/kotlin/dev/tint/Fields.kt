package dev.tint

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.maxLengthTrim
import androidx.compose.foundation.text.input.then
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp

/* ---------------- fields: password with meter, code entry in a capsule, growing note, tags with suggestions ---------------- */

/** The outlined frame of [OutlinedField], with the label sitting on the border. */
@Composable
private fun OutlinedFrame(
    label: String,
    focused: Boolean,
    error: Boolean,
    background: Color,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val c = Tint.colors
    val border by animateColorAsState(if (error) c.error else if (focused) c.accent else c.line2, label = "fb")
    val width by animateDpAsState(if (focused || error) 2.dp else 1.5.dp, label = "fw")
    val shape = Tint.shapes.field
    Box(modifier.padding(top = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().height(56.dp).clip(shape).border(width, border, shape).padding(start = 20.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
        Text(
            label,
            style = Tint.type.label.copy(fontWeight = FontWeight.Medium),
            color = if (error) c.error else if (focused) c.ink else c.ink2,
            modifier = Modifier.offset(x = 15.dp, y = (-8).dp).background(background).padding(horizontal = 5.dp),
        )
    }
}

/**
 * How strong a password is, 0 to 4: 0 when empty, 1 when shorter than 8 characters, otherwise 1
 * plus one for each of a number, a capital letter and a symbol.
 */
fun passwordStrength(p: CharSequence): Int {
    if (p.isEmpty()) return 0
    if (p.length < 8) return 1
    return 1 + listOf(p.any(Char::isDigit), p.any(Char::isUpperCase), p.any { !it.isLetterOrDigit() }).count { it }
}

/** The word for [passwordStrength], or "" when empty. */
fun passwordStrengthWord(p: CharSequence): String = when {
    p.isEmpty() -> ""
    p.length < 8 -> "Too short"
    else -> listOf("", "Weak", "Okay", "Good", "Strong")[passwordStrength(p)]
}

/**
 * A new-password field with a show/hide button and the picked strength meter: four bars that fill
 * and change colour as the password gets stronger, with a word under them that TalkBack reads out.
 * Pass [showStrength] false for a sign-in field.
 */
@Composable
fun PasswordField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String = "Password",
    showStrength: Boolean = true,
    background: Color = Tint.colors.bg,
) {
    val c = Tint.colors
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    var visible by rememberSaveable { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        OutlinedFrame(label, focused, error = false, background = background) {
            BasicSecureTextField(
                state = state,
                interactionSource = source,
                textObfuscationMode = if (visible) TextObfuscationMode.Visible else TextObfuscationMode.RevealLastTyped,
                textStyle = Tint.type.body.copy(color = c.ink),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.weight(1f).semantics {
                    contentDescription = label
                    contentType = if (showStrength) ContentType.NewPassword else ContentType.Password
                },
            )
            IconButton(if (visible) Icons.EyeOff else Icons.Eye, if (visible) "Hide password" else "Show password", { visible = !visible }, tint = c.ink2)
        }
        if (showStrength) {
            val text = state.text
            val n = passwordStrength(text)
            val col = when { n <= 1 -> c.error; n == 2 -> c.hue(75f).accent; else -> c.ok }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0 until 4) {
                    val on by animateColorAsState(if (i < n) col else c.surface2, label = "meter")
                    Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(on))
                }
            }
            Text(
                passwordStrengthWord(text).ifEmpty { "At least 8 characters" },
                style = Tint.type.caption, color = c.ink2,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** Keeps only digits, then at most [length] of them. */
fun digitsOnly(length: Int): InputTransformation = InputTransformation {
    val digits = toString().filter(Char::isDigit)
    if (digits != toString()) replace(0, this.length, digits)
}.then(InputTransformation.maxLengthTrim(length))

/** Keeps a decimal amount: digits and one separator (a dot or a comma), at most [maxLength] characters. */
fun decimalOnly(maxLength: Int = 9): InputTransformation = InputTransformation {
    var sep = false
    val kept = toString().filter { ch -> ch.isDigit() || ((ch == '.' || ch == ',') && !sep).also { if (it) sep = true } }
    if (kept != toString()) replace(0, this.length, kept)
}.then(InputTransformation.maxLengthTrim(maxLength))

/**
 * A one-time code in one capsule (picked: Capsule): typed digits sit in a row, empty places are
 * dots and the next place blinks. It offers SMS codes from the keyboard. [onComplete] runs once
 * all [length] digits are in.
 */
@Composable
fun CodeField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    length: Int = 6,
    label: String = "$length-digit code",
    onComplete: (String) -> Unit = {},
) {
    val c = Tint.colors
    val focus = remember { FocusRequester() }
    val blink = rememberInfiniteTransition(label = "caret")
    val caret by blink.animateFloat(1f, 0f, infiniteRepeatable(tween(500), RepeatMode.Reverse), label = "caretA")
    LaunchedEffect(state) { snapshotFlow { state.text.toString() }.collect { if (it.length == length) onComplete(it) } }
    BasicTextField(
        state = state,
        inputTransformation = digitsOnly(length),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        cursorBrush = SolidColor(Color.Transparent),
        textStyle = Tint.type.body.copy(color = Color.Transparent),
        modifier = modifier.focusRequester(focus).semantics { contentDescription = label; contentType = ContentType.SmsOtpCode },
        decorator = { inner ->
            val text = state.text
            Row(
                Modifier.clip(CircleShape).background(c.surface).border(1.5.dp, c.line2, CircleShape).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in 0 until length) {
                    if (i == length / 2) Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(34.dp, 40.dp), contentAlignment = Alignment.Center) {
                        val ch = text.getOrNull(i)
                        when {
                            ch != null -> Text(ch.toString(), style = Tint.type.sectionTitle, modifier = Modifier.popOn(text.length, active = i == text.length - 1, amount = .12f))
                            i == text.length -> Box(Modifier.size(2.dp, 24.dp).graphicsLayer { alpha = caret }.background(c.accent))
                            else -> Box(Modifier.size(9.dp).clip(CircleShape).background(c.line2))
                        }
                    }
                }
                // The real text field: invisible, but it holds focus, the keyboard and autofill.
                Box(Modifier.size(1.dp).graphicsLayer { alpha = 0f }) { inner() }
            }
        },
    )
}

/**
 * A note that starts as one line and grows as you write, on a soft fill with no outline (picked:
 * Grows). It stops growing at [maxLines] and scrolls after that.
 */
@Composable
fun NoteField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String = "Write something",
    maxLines: Int = 8,
) {
    val c = Tint.colors
    Column(modifier.fillMaxWidth()) {
        if (label != null) Text(label, style = Tint.type.label, color = c.ink2, modifier = Modifier.padding(start = 4.dp, bottom = 6.dp))
        BasicTextField(
            state = state,
            lineLimits = TextFieldLineLimits.MultiLine(minHeightInLines = 1, maxHeightInLines = maxLines),
            textStyle = Tint.type.body.copy(color = c.ink),
            cursorBrush = SolidColor(c.accent),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Default),
            modifier = Modifier.fillMaxWidth().semantics { contentDescription = label ?: placeholder },
            decorator = { inner ->
                Box(
                    Modifier.fillMaxWidth().animateContentSize(Tint.motion.page()).clip(RoundedCornerShape(20.dp)).background(c.surface2).padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    if (state.text.isEmpty()) Text(placeholder, style = Tint.type.body, color = c.ink3)
                    inner()
                }
            },
        )
    }
}

/** Splits typed text into new tags at commas; trims, drops blanks and ones already in [existing]. */
fun parseTags(typed: String, existing: List<String>): List<String> =
    typed.split(',').map { it.trim() }.filter { it.isNotEmpty() }.distinctBy { it.lowercase() }
        .filter { t -> existing.none { it.equals(t, ignoreCase = true) } }

/** A tag chip in the colour its name maps to, with a remove button. */
@Composable
fun TagChip(tag: String, onRemove: (() -> Unit)?, modifier: Modifier = Modifier) {
    val p = Tint.colors.hue(tagHue(tag))
    Row(
        modifier.height(32.dp).clip(CircleShape).background(p.surface2).padding(start = 12.dp, end = if (onRemove != null) 2.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(tag, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = p.ink, maxLines = 1)
        if (onRemove != null) IconButton(Icons.Close, "Remove $tag", onRemove, tint = p.ink, size = 30.dp)
    }
}

/** A steady colour for a tag name, so the same tag always looks the same. */
fun tagHue(tag: String): Float = (tag.lowercase().fold(7) { a, ch -> a * 31 + ch.code }.mod(360)).toFloat()

/**
 * Tags inside the field, before what you're typing, with suggestions to tap underneath (picked:
 * Suggested). Enter or a comma adds what you typed.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagsField(
    tags: List<String>,
    onTagsChange: (List<String>) -> Unit,
    modifier: Modifier = Modifier,
    suggestions: List<String> = emptyList(),
    label: String = "Tags",
    max: Int = 8,
) {
    val c = Tint.colors
    val typing = rememberSaveable(saver = TextFieldState.Saver) { TextFieldState() }
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val border by animateColorAsState(if (focused) c.accent else c.line2, label = "tagsBorder")
    fun add(text: String) {
        val new = parseTags(text, tags)
        if (new.isNotEmpty()) onTagsChange((tags + new).take(max))
        typing.clearText()
    }
    LaunchedEffect(typing, tags) { snapshotFlow { typing.text.toString() }.collect { if (',' in it) add(it) } }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(label, style = Tint.type.label, color = c.ink2, modifier = Modifier.padding(start = 4.dp))
        FlowRow(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 54.dp)
                .clip(RoundedCornerShape(20.dp))
                .border(if (focused) 2.dp else 1.5.dp, border, RoundedCornerShape(20.dp))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // Added tags swell in and removed ones shrink out where they were, so the row reflows smoothly.
            rememberAnimatedEntries(tags).forEach { e ->
                AnimatedVisibility(e.visibility, Modifier.align(Alignment.CenterVertically), enter = growIn(horizontal = true), exit = shrinkOut(horizontal = true)) {
                    TagChip(e.item, onRemove = { onTagsChange(tags - e.item) })
                }
            }
            BasicTextField(
                state = typing,
                interactionSource = source,
                lineLimits = TextFieldLineLimits.SingleLine,
                textStyle = Tint.type.body.copy(color = c.ink),
                cursorBrush = SolidColor(c.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = { add(typing.text.toString()) },
                modifier = Modifier.widthIn(min = 96.dp).height(32.dp).align(Alignment.CenterVertically).semantics { contentDescription = "Add a tag" },
                decorator = { inner ->
                    Box(Modifier.padding(horizontal = 6.dp), contentAlignment = Alignment.CenterStart) {
                        if (typing.text.isEmpty()) Text(if (tags.isEmpty()) "Add tags" else "Add a tag", style = Tint.type.body, color = c.ink3, maxLines = 1)
                        inner()
                    }
                },
            )
        }
        val left = suggestions.filter { s -> tags.none { it.equals(s, true) } }.take(4)
        val leftEntries = rememberAnimatedEntries(left)
        AnimatedVisibility(left.isNotEmpty(), enter = growIn(), exit = shrinkOut()) {
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Suggested", style = Tint.type.label, color = c.ink3, modifier = Modifier.align(Alignment.CenterVertically).padding(end = 2.dp))
            leftEntries.forEach { e ->
              val s = e.item
              AnimatedVisibility(e.visibility, enter = growIn(horizontal = true), exit = shrinkOut(horizontal = true)) {
                Row(
                    Modifier
                        .height(32.dp)
                        .pressable(scale = .92f) { onTagsChange((tags + s).take(max)) }
                        .clip(CircleShape)
                        .border(1.5.dp, c.line2, CircleShape)
                        .padding(start = 8.dp, end = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(Icons.Plus, tint = c.ink2, size = 14.dp)
                    Text(s, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), maxLines = 1)
                }
              }
            }
          }
        }
    }
}
