package dev.tint

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/* ---------------- media: card with text on the picture, and file tiles (picked 24 December) ---------------- */

/**
 * A drawn stand-in picture (hills under a sun) in the colour of [hue], for demos and for things
 * that have no photo yet. Not announced by TalkBack.
 */
@Composable
fun DrawnPicture(hue: Float, modifier: Modifier = Modifier) {
    val p = Tint.colors.hue(hue)
    val far = Tint.colors.hue(hue + 150f)
    Canvas(modifier.fillMaxSize().clearAndSetSemantics {}) {
        drawRect(Brush.verticalGradient(listOf(p.surface2, p.accent)))
        drawCircle(Color.White.copy(alpha = .85f), radius = size.minDimension * .13f, center = Offset(size.width * .76f, size.height * .3f))
        val hill = { y0: Float, y1: Float, col: Color ->
            drawPath(Path().apply { moveTo(0f, size.height * y0); lineTo(size.width, size.height * y1); lineTo(size.width, size.height); lineTo(0f, size.height); close() }, col)
        }
        hill(.62f, .5f, far.accent.copy(alpha = .9f))
        hill(.72f, .86f, far.ink.copy(alpha = .55f))
    }
}

/**
 * A big picture with its title on it, over a soft shade (picked: Text on picture). [badge] is a
 * short label above the title ("6 photos"). Fill [picture] with an image, or [DrawnPicture].
 */
@Composable
fun MediaCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    badge: String? = null,
    height: Dp = 220.dp,
    onClick: (() -> Unit)? = null,
    picture: @Composable BoxScope.() -> Unit,
) {
    val shape = Tint.shapes.card
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .then(if (onClick != null) Modifier.pressable(scale = .97f, onClick = onClick) else Modifier)
            .semantics(mergeDescendants = true) { contentDescription = listOfNotNull(title, subtitle, badge).joinToString(", ") }
            .clip(shape),
    ) {
        picture()
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .62f))))
                .padding(start = 16.dp, end = 16.dp, top = 44.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            if (badge != null) Text(
                badge, style = Tint.type.label, color = Color.White,
                modifier = Modifier.padding(bottom = 6.dp).clip(CircleShape).background(Color.White.copy(alpha = .24f)).padding(horizontal = 10.dp, vertical = 4.dp),
            )
            Text(title, style = Tint.type.cardTitle, color = Color.White, maxLines = 2)
            if (subtitle != null) Text(subtitle, style = Tint.type.caption, color = Color.White.copy(alpha = .85f), maxLines = 1)
        }
    }
}

/**
 * A file as a coloured tile (picked: Tiles): its icon, name and size. While [progress] is set the
 * detail shows how much has uploaded. Lay tiles out two to a row.
 */
@Composable
fun FileTile(name: String, detail: String, hue: Float, modifier: Modifier = Modifier, progress: Float? = null, onClick: () -> Unit = {}) {
    val p = Tint.colors.hue(hue)
    val pct = progress?.let { "${(it * 100).toInt()}% uploaded" }
    Column(
        modifier
            .heightIn(min = 104.dp)
            .semantics(mergeDescendants = true) { contentDescription = "$name, ${pct ?: detail}" }
            .pressable(scale = .96f, onClick = onClick)
            .clip(RoundedCornerShape(18.dp))
            .background(p.surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Icons.File, tint = p.accent, size = 24.dp)
        Spacer(Modifier.weight(1f, fill = false).height(18.dp))
        Text(name, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = p.ink, maxLines = 1)
        Text(pct ?: detail, style = Tint.type.caption, color = p.ink2, maxLines = 1)
    }
}

/** The dashed-looking "Add file" tile that ends a grid of [FileTile]s. */
@Composable
fun AddFileTile(onClick: () -> Unit, modifier: Modifier = Modifier, label: String = "Add file") {
    val c = Tint.colors
    Column(
        modifier
            .heightIn(min = 104.dp)
            .semantics { role = Role.Button }
            .pressable(scale = .96f, onClick = onClick)
            .clip(RoundedCornerShape(18.dp))
            .border(1.5.dp, c.line2, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(Icons.Plus, tint = c.ink2, size = 24.dp)
        Spacer(Modifier.weight(1f, fill = false).height(18.dp))
        Text(label, style = Tint.type.label.copy(fontSize = Tint.type.caption.fontSize), color = c.ink2)
    }
}
