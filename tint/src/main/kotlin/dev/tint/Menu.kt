package dev.tint

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties

/* ---------------- popup menu: opens from the thing you tapped, not from the bottom ---------------- */

/**
 * Where a menu opens from. Put [modifier] on the button, row or card that opens the menu and
 * pass [bounds] to [PopupMenu] (useful when the menu lives elsewhere, such as an app-wide layer).
 */
@Stable
class MenuAnchor {
    /** The anchor's bounds in window pixels, from its last layout. */
    var bounds: IntRect? = null
        private set
    val modifier: Modifier = Modifier.onGloballyPositioned { bounds = it.boundsInWindow().roundToIntRect() }
}

@Composable
fun rememberMenuAnchor(): MenuAnchor = remember { MenuAnchor() }

/**
 * A floating menu that grows out of its anchor's corner and settles without overshoot.
 * It opens below the anchor, or above it when there isn't room, and stays inside the screen.
 * Without [anchor], the parent layout is the anchor: wrap the button and the menu in a Box.
 * Back and a tap outside call [onDismiss].
 */
@Composable
fun PopupMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    anchor: IntRect? = null,
    alignEnd: Boolean = true,
    /** A fixed width, such as the field's for a select; otherwise the menu fits its items (220 to 300dp). */
    width: Dp? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val progress = remember { Animatable(0f) }
    var mounted by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (expanded) {
            mounted = true
            progress.animateTo(1f, spring(dampingRatio = 1f, stiffness = 900f))
        } else if (mounted) {
            progress.animateTo(0f, tween(120))
            mounted = false
        }
    }
    if (!expanded && !mounted) return

    val density = LocalDensity.current
    val shadowRoom = with(density) { 16.dp.roundToPx() }
    val top = WindowInsets.statusBars.getTop(density)
    val bottom = WindowInsets.navigationBars.getBottom(density)
    val origin = remember { mutableStateOf(TransformOrigin(1f, 0f)) }
    val position = remember(anchor, alignEnd, shadowRoom, top, bottom) {
        MenuPosition(anchor, alignEnd, gap = with(density) { 6.dp.roundToPx() }, margin = with(density) { 10.dp.roundToPx() }, room = shadowRoom, top = top, bottom = bottom) { origin.value = it }
    }
    val c = Tint.colors
    val shape = RoundedCornerShape(26.dp)
    Popup(popupPositionProvider = position, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        Box(Modifier.padding(with(density) { shadowRoom.toDp() })) {
            Column(
                modifier
                    .graphicsLayer {
                        val p = progress.value
                        transformOrigin = origin.value
                        scaleX = .86f + .14f * p
                        scaleY = .8f + .2f * p
                        alpha = p
                    }
                    .shadow(22.dp, shape, ambientColor = androidx.compose.ui.graphics.Color.Black, spotColor = androidx.compose.ui.graphics.Color.Black)
                    .clip(shape)
                    .background(c.elevated)
                    .border(1.dp, c.line, shape)
                    .then(if (width != null) Modifier.width(width) else Modifier.width(IntrinsicSize.Max).widthIn(min = 220.dp, max = 300.dp))
                    .padding(vertical = 8.dp),
                content = content,
            )
        }
    }
}

/** One action. [danger] paints it in the error colour (delete, remove). */
@Composable
fun MenuItem(label: String, icon: TintIcon? = null, danger: Boolean = false, trailing: String? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val c = Tint.colors
    val ink = if (danger) c.error else c.ink
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .graphicsLayer { alpha = if (enabled) 1f else .4f }
            .pressable(enabled = enabled, scale = .97f, onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (icon != null) Icon(icon, tint = if (danger) c.error else c.ink2, size = 21.dp)
        Text(label, style = Tint.type.row, color = ink, maxLines = 1, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = Tint.type.caption, color = c.ink3, maxLines = 1)
    }
}

/**
 * One option of a choice, with a tick on the chosen one (used by [MenuSelect]). [leading] is a
 * short symbol drawn in a small circle, such as a currency sign.
 */
@Composable
fun MenuOption(label: String, selected: Boolean, leading: String? = null, trailing: String? = null, onClick: () -> Unit) {
    val c = Tint.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .semantics(mergeDescendants = true) { role = Role.RadioButton; this.selected = selected }
            .pressable(scale = .97f, onClick = onClick)
            .padding(start = 12.dp, end = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (leading != null) Box(Modifier.size(32.dp).clip(CircleShape).background(c.surface2), contentAlignment = Alignment.Center) {
            Text(leading, style = Tint.type.rowStrong)
        }
        Text(label, style = if (selected) Tint.type.rowStrong else Tint.type.row, maxLines = 1, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, style = Tint.type.caption, color = c.ink3, maxLines = 1)
        Box(Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            if (selected) Icon(Icons.Check, tint = c.link, size = 20.dp, modifier = Modifier.popOn(selected, active = true))
        }
    }
}

@Composable
fun MenuDivider() = Divider(Modifier.padding(horizontal = 18.dp, vertical = 6.dp))

/** A label with a small choice of options on one line, such as "Group by: Day | Sender". */
@Composable
fun MenuChoice(label: String, options: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    val c = Tint.colors
    Row(
        Modifier.fillMaxWidth().padding(start = 18.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(label, style = Tint.type.rowStrong, color = c.ink2, maxLines = 1)
        Spacer(Modifier.weight(1f))
        Row(Modifier.clip(CircleShape).background(c.surface2).padding(3.dp)) {
            options.forEachIndexed { i, o ->
                val on = i == selected
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(if (on) c.accent else androidx.compose.ui.graphics.Color.Transparent)
                        .semantics { role = Role.RadioButton; this.selected = on }
                        .pressable(scale = .94f) { onSelect(i) }
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                ) { Text(o, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = if (on) c.onAccent else c.ink, maxLines = 1) }
            }
        }
    }
}

/** A row of colour dots; the chosen one gets a ring. */
@Composable
fun MenuSwatches(hues: List<Float>, selected: Float?, onPick: (Float) -> Unit, dot: Dp = 26.dp) {
    val c = Tint.colors
    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        hues.forEach { h ->
            val on = h == selected
            Box(
                Modifier
                    .size(dot + 6.dp)
                    .semantics { contentDescription = "Colour ${h.toInt()}"; this.selected = on }
                    .pressable(scale = .85f) { onPick(h) }
                    .popOn(on, active = on),
                contentAlignment = Alignment.Center,
            ) {
                if (on) Box(Modifier.size(dot + 6.dp).border(2.dp, oklch(.66f, .16f, h), CircleShape))
                Box(Modifier.size(if (on) dot - 6.dp else dot).clip(CircleShape).background(oklch(.66f, .16f, h)))
            }
        }
    }
}

/** Places the menu (with [room] of shadow padding around it) next to its anchor, inside the window. */
internal class MenuPosition(
    private val fixed: IntRect?,
    private val alignEnd: Boolean,
    private val gap: Int,
    private val margin: Int,
    private val room: Int,
    private val top: Int,
    private val bottom: Int,
    private val onOrigin: (TransformOrigin) -> Unit,
) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset {
        val p = placeMenu(fixed ?: anchorBounds, windowSize, IntSize(popupContentSize.width - 2 * room, popupContentSize.height - 2 * room), alignEnd, gap, margin, top, bottom)
        onOrigin(TransformOrigin(p.pivotX, p.pivotY))
        return IntOffset(p.x - room, p.y - room)
    }
}

internal data class MenuPlacement(val x: Int, val y: Int, val pivotX: Float, val pivotY: Float)

/** Pure placement maths, kept apart so it can be unit tested. */
internal fun placeMenu(a: IntRect, window: IntSize, menu: IntSize, alignEnd: Boolean, gap: Int, margin: Int, top: Int, bottom: Int): MenuPlacement {
    val w = menu.width
    val h = menu.height
    val minX = margin
    val maxX = (window.width - w - margin).coerceAtLeast(minX)
    val x = (if (alignEnd) a.right - w else a.left).coerceIn(minX, maxX)
    val minY = top + margin
    val maxY = (window.height - bottom - h - margin).coerceAtLeast(minY)
    val below = a.bottom + gap
    val above = a.top - gap - h
    val opensDown = below <= maxY || above < minY
    val y = (if (opensDown) below else above).coerceIn(minY, maxY)
    // Grow out of the point nearest the anchor's centre.
    val pivotX = if (w == 0) .5f else (((a.left + a.right) / 2f - x) / w).coerceIn(0f, 1f)
    return MenuPlacement(x, y, pivotX, if (opensDown) 0f else 1f)
}
