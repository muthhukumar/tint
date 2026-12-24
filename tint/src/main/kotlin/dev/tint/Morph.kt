package dev.tint

import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/* ---------------- card-to-page morph: a page grows out of the card you tapped and shrinks back into it ---------------- */

/** Where a morphable thing is on screen, in window pixels, and how round its corners are. */
data class MorphOrigin(val bounds: Rect, val radius: Dp)

/**
 * The cards and rows a page can grow out of, by key. They report their bounds as they move
 * (scrolling included), so a page shrinks back into wherever its card is now; a card that has
 * left the screen is forgotten, and the page then leaves the ordinary way.
 */
@Stable
class MorphOrigins {
    private val origins = mutableStateMapOf<String, MorphOrigin>()
    operator fun get(key: String): MorphOrigin? = origins[key]
    internal fun put(key: String, origin: MorphOrigin) { if (origins[key] != origin) origins[key] = origin }
    internal fun remove(key: String) { origins.remove(key) }
}

/** Marks this card or row as the place a page with origin [key] grows from. */
fun Modifier.morphOrigin(origins: MorphOrigins, key: String, radius: Dp): Modifier = composed {
    DisposableEffect(origins, key) { onDispose { origins.remove(key) } }
    onGloballyPositioned { origins.put(key, MorphOrigin(it.boundsInWindow(), radius)) }
}

/** One frame of the morph: a uniform scale, where the page's top-left goes, and the clip in page pixels. */
internal data class MorphFrame(val scale: Float, val x: Float, val y: Float, val clipHeight: Float, val radius: Float)

/**
 * The page is laid out at full size and scaled so its width matches the in-between rectangle;
 * the clip keeps only the top part that matches the rectangle's height. At [progress] 0 it is
 * exactly the card, at 1 exactly the screen.
 */
internal fun morphFrame(origin: Rect, width: Float, height: Float, progress: Float, radiusPx: Float): MorphFrame {
    val p = progress.coerceIn(0f, 1f)
    val w = lerp(origin.width, width, p).coerceAtLeast(1f)
    val h = lerp(origin.height, height, p)
    val s = w / width
    return MorphFrame(s, lerp(origin.left, 0f, p), lerp(origin.top, 0f, p), h / s, lerp(radiusPx, 0f, p) / s)
}

private fun lerp(a: Float, b: Float, t: Float) = a + (b - a) * t

private class TopClip(private val height: Float, private val radius: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Rounded(RoundRect(0f, 0f, size.width, height.coerceAtMost(size.height), CornerRadius(radius)))
}

/**
 * Draws this layer as the in-between of [origin] (in the layer's parent pixels) and the full
 * layer, at [progress]. Use inside `graphicsLayer { }` on a page that fills its host.
 */
fun GraphicsLayerScope.morphFrom(origin: MorphOrigin, progress: Float, offsetX: Float = 0f, offsetY: Float = 0f) {
    val f = morphFrame(origin.bounds.translate(-offsetX, -offsetY), size.width, size.height, progress, origin.radius.toPx())
    transformOrigin = TransformOrigin(0f, 0f)
    scaleX = f.scale; scaleY = f.scale
    translationX = f.x; translationY = f.y
    shape = TopClip(f.clipHeight, f.radius)
    clip = true
}

/** How visible the page's content is during the morph: it fades in over the first third, after the surface has started to grow. */
fun morphContentAlpha(progress: Float): Float = ((progress - .08f) / .32f).coerceIn(0f, 1f)
