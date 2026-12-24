package dev.tint

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.graphics.lerp
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/* ---------------- text ---------------- */

@Composable
fun Text(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = Tint.type.body,
    color: Color = LocalContentColor.current,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.merge(TextStyle(color = color, textAlign = align ?: TextAlign.Unspecified)),
        maxLines = maxLines,
        overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
    )
}

/** Text with styled spans (a bold name inside a sentence, inline code). */
@Composable
fun Text(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    style: TextStyle = Tint.type.body,
    color: Color = LocalContentColor.current,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign? = null,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.merge(TextStyle(color = color, textAlign = align ?: TextAlign.Unspecified)),
        maxLines = maxLines,
        overflow = if (maxLines == Int.MAX_VALUE) TextOverflow.Clip else TextOverflow.Ellipsis,
    )
}

@Composable
fun ProvideContentColor(color: Color, content: @Composable () -> Unit) =
    CompositionLocalProvider(LocalContentColor provides color, content = content)

/* ---------------- press feedback ---------------- */

/**
 * Tint's press feedback: the element springs down to [scale] while pressed. No ripple.
 * Long press gives a haptic tick.
 */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.pressable(
    enabled: Boolean = true,
    scale: Float = .96f,
    role: Role? = Role.Button,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val motion = LocalTint.current.motion
    val s by animateFloatAsState(if (pressed && enabled) scale else 1f, if (pressed) motion.press() else motion.spec(), label = "press")
    val haptic = LocalHapticFeedback.current
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .combinedClickable(
            interactionSource = source,
            indication = null,
            enabled = enabled,
            role = role,
            onLongClick = onLongClick?.let { { haptic.performHapticFeedback(HapticFeedbackType.LongPress); it() } },
            onClick = onClick,
        )
}

/* ---------------- buttons ---------------- */

enum class ButtonKind { Primary, Secondary, Quiet, Danger }

/**
 * How buttons are filled, app-wide (a [TintConfig] pick). Soft, picked 24 December: the main
 * action gets a soft wash of the accent and the others are outlined.
 */
enum class ButtonStyle { Solid, Soft, Outline }

private data class ButtonLook(val bg: Color, val fg: Color, val edge: Color?)

@Composable
private fun buttonLook(kind: ButtonKind, style: ButtonStyle): ButtonLook {
    val c = Tint.colors
    return when (kind) {
        ButtonKind.Primary -> when (style) {
            ButtonStyle.Solid -> ButtonLook(c.accent, c.onAccent, null)
            ButtonStyle.Soft -> ButtonLook(lerp(c.surface2, c.accent, .22f), c.ink, null)
            ButtonStyle.Outline -> ButtonLook(Color.Transparent, c.ink, c.ink)
        }
        ButtonKind.Secondary -> if (style == ButtonStyle.Solid) ButtonLook(c.surface2, c.ink, null) else ButtonLook(Color.Transparent, c.ink, c.line2)
        ButtonKind.Quiet -> ButtonLook(Color.Transparent, c.ink, c.line2)
        ButtonKind.Danger -> when (style) {
            ButtonStyle.Solid -> ButtonLook(c.error, Color.White, null)
            ButtonStyle.Soft -> ButtonLook(c.error.copy(alpha = .14f), c.error, null)
            ButtonStyle.Outline -> ButtonLook(Color.Transparent, c.error, c.error.copy(alpha = .6f))
        }
    }
}

/**
 * A button. [loading] swaps the icon for the loading bar, ignores taps and tells TalkBack it is
 * busy; keep [text] short and say what is happening ("Saving").
 */
@Composable
fun Button(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    kind: ButtonKind = ButtonKind.Primary,
    small: Boolean = false,
    icon: TintIcon? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
) {
    val look = buttonLook(kind, Tint.config.buttons)
    val bg by animateColorAsState(look.bg, label = "btnBg")
    val shape = Tint.shapes.button
    Row(
        modifier
            .height(if (small) 40.dp else 50.dp)
            .graphicsLayer { alpha = if (enabled) 1f else .38f }
            .semantics { if (loading) stateDescription = "Busy" }
            .pressable(enabled = enabled && !loading, onClick = onClick)
            .clip(shape)
            .background(bg)
            .then(if (look.edge != null) Modifier.border(1.5.dp, look.edge, shape) else Modifier)
            .padding(horizontal = if (small) 16.dp else 22.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            LoadingBar(Modifier.width(24.dp), color = look.fg)
            Box(Modifier.width(10.dp))
        } else if (icon != null) {
            Icon(icon, tint = look.fg, size = 18.dp)
            Box(Modifier.width(8.dp))
        }
        Text(text, style = Tint.type.button, color = look.fg, maxLines = 1)
    }
}

@Composable
fun TextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = Tint.colors.link) {
    Box(
        modifier
            .height(40.dp)
            .pressable(onClick = onClick)
            .clip(RoundedCornerShape(50))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = Tint.type.button.copy(fontSize = Tint.type.row.fontSize), color = color, maxLines = 1) }
}

@Composable
fun IconButton(
    icon: TintIcon,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    tint: Color = LocalContentColor.current,
    size: Dp = 44.dp,
    enabled: Boolean = true,
) {
    Box(
        modifier
            .size(size)
            .graphicsLayer { alpha = if (enabled) 1f else .3f }
            .pressable(enabled = enabled, scale = .88f, onClick = onClick)
            .clip(CircleShape)
            .background(if (filled) Tint.colors.surface2 else Color.Transparent)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) { Icon(icon, tint = tint, size = 22.dp) }
}

/* ---------------- switch (pill) ---------------- */

@Composable
fun Switch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, modifier: Modifier = Modifier, label: String? = null) {
    val c = Tint.colors
    val m = Tint.motion
    val track by animateColorAsState(if (checked) c.accent else c.line2, label = "track")
    val knob by animateColorAsState(if (checked) c.onAccent else Color.White, label = "knob")
    val x by animateDpAsState(if (checked) 23.dp else 3.dp, m.spec(), label = "x")
    val haptic = LocalHapticFeedback.current
    Box(
        modifier
            .size(48.dp, 28.dp)
            .semantics {
                role = Role.Switch
                stateDescription = if (checked) "On" else "Off"
                if (label != null) contentDescription = label
            }
            .pressable(scale = .94f, role = Role.Switch) {
                haptic.performHapticFeedback(HapticFeedbackType.ToggleOn)
                onCheckedChange(!checked)
            }
            .clip(CircleShape)
            .background(track),
    ) {
        // The knob stretches mid-travel and is round again at either end.
        val travel = ((x - 3.dp) / 20.dp).coerceIn(0f, 1f)
        val stretch = 6.dp * (1f - kotlin.math.abs(2f * travel - 1f))
        Box(Modifier.offset(x = x - stretch * travel, y = 3.dp).size(22.dp + stretch, 22.dp).clip(CircleShape).background(knob))
    }
}

/* ---------------- segmented control (sliding pill) ---------------- */

@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Tint.colors
    var width by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val seg = with(density) { ((width - 6.dp.roundToPx()).coerceAtLeast(0) / options.size).toDp() }
    val x by animateDpAsState(seg * selected, Tint.motion.spec(), label = "seg")
    val outer = Tint.shapes.button
    Box(
        modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(outer)
            .background(c.surface2)
            .onSizeChanged { width = it.width }
            .padding(3.dp),
    ) {
        Box(
            Modifier
                .offset(x = x)
                .width(seg)
                .fillMaxHeight()
                .clip(outer)
                .background(if (c.isDark) c.surface3 else c.surface),
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            options.forEachIndexed { i, o ->
                val on = i == selected
                val col by animateColorAsState(if (on) c.ink else c.ink2, label = "segc")
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics { this.selected = on; role = Role.Tab }
                        .pressable(scale = .97f, role = Role.Tab) { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) { Text(o, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = col, maxLines = 1) }
            }
        }
    }
}

/* ---------------- chips (solid) ---------------- */

@Composable
fun Chip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: TintIcon? = null) {
    val c = Tint.colors
    val bg by animateColorAsState(if (selected) c.accent else c.surface, label = "chip")
    val fg by animateColorAsState(if (selected) c.onAccent else c.ink2, label = "chipf")
    val shape = Tint.shapes.button
    Row(
        modifier
            .height(36.dp)
            .semantics { this.selected = selected }
            .pressable(scale = .94f, onClick = onClick)
            .clip(shape)
            .background(bg)
            .then(if (!selected) Modifier.border(1.dp, c.line2, shape) else Modifier)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, tint = fg, size = 16.dp)
        Text(label, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = fg, maxLines = 1)
    }
}

@Composable
fun ChipRow(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) =
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically, content = content)

/* ---------------- small pieces ---------------- */

/** A tinted square with the object's icon: the main way colour shows on quiet surfaces. */
@Composable
fun HueMark(hue: Float, icon: TintIcon, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    val p = Tint.colors.hue(hue)
    Box(
        modifier.size(size).clip(RoundedCornerShape(size * .32f)).background(p.surface2),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, tint = p.accent, size = size * .46f) }
}

@Composable
fun Avatar(initials: String, hue: Float, modifier: Modifier = Modifier, size: Dp = 34.dp, ring: Color? = null) {
    val p = Tint.colors.hue(hue)
    Box(
        modifier
            .size(size)
            .then(if (ring != null) Modifier.border(2.dp, ring, CircleShape) else Modifier)
            .clip(CircleShape)
            .background(p.surface2),
        contentAlignment = Alignment.Center,
    ) { Text(initials, style = Tint.type.label.copy(fontSize = (size.value * .34f).let { androidx.compose.ui.unit.TextUnit(it, androidx.compose.ui.unit.TextUnitType.Sp) }), color = p.accent) }
}

@Composable
fun Divider(modifier: Modifier = Modifier, inset: Dp = 0.dp) =
    Box(modifier.padding(start = inset).fillMaxWidth().height(1.dp).background(Tint.colors.line))

/** Rounded neutral surface with a hairline: groups, cards in quiet style. */
fun Modifier.surface(color: Color, line: Color, shape: Shape): Modifier =
    this.clip(shape).background(color).border(1.dp, line, shape)
