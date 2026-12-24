package dev.tint

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/* ---------------- configuration: every choice from the showcase is a value here ---------------- */

enum class DarkStyle { Graphite, Black, Tinted }
enum class Accent { Ink, Colour, Tonal }
enum class Density { Compact, Comfortable, Roomy }
enum class ShapeStyle { Round, Capsule, Crisp }
enum class Motion { Snappy, Gentle, Bouncy }
enum class IconWeight { Thin, Regular, Bold }
enum class ColourStrength { Soft, Medium, Vivid }
enum class TypeStyle { Mixed, Funnel, System }

/** Defaults are the picks locked after round 3 of the design. */
@Immutable
data class TintConfig(
    val dark: Boolean = true,
    val darkStyle: DarkStyle = DarkStyle.Graphite,
    val accent: Accent = Accent.Ink,
    val userHue: Float = 265f,
    val density: Density = Density.Roomy,
    val shape: ShapeStyle = ShapeStyle.Capsule,
    val motion: Motion = Motion.Snappy,
    val icons: IconWeight = IconWeight.Thin,
    val strength: ColourStrength = ColourStrength.Soft,
    val type: TypeStyle = TypeStyle.Mixed,
    /** Picked 24 December: Soft. */
    val buttons: ButtonStyle = ButtonStyle.Soft,
    // Round 5, picked 24 December on the phone (card close Melt, chosen after the back-arrow fix).
    val skeleton: SkeletonStyle = SkeletonStyle.Frost,
    val search: SearchStyle = SearchStyle.Lifted,
    val message: MessageStyle = MessageStyle.Wash,
    val permission: PermissionStyle = PermissionStyle.Spotlight,
    val choice: ChoiceStyle = ChoiceStyle.Filled,
    val reorder: ReorderStyle = ReorderStyle.Ranked,
    val morphClose: MorphClose = MorphClose.Melt,
    /** Round 6 (24 December), being picked: Solid is the look until now and stays the default until the user picks. */
    val topBar: TopBarStyle = TopBarStyle.Solid,
)

/* ---------------- tokens ---------------- */

@Immutable
data class TintShapes(
    val button: Shape,
    val field: Shape,
    val card: Shape,
    val group: Shape,
    val sheet: Shape,
    val small: Shape,
    val cardRadius: Dp,
)

@Immutable
data class TintSpacing(
    /** Gap between cards and between rows of cards. */
    val gap: Dp,
    /** Padding inside a card. */
    val cardPad: Dp,
    /** Minimum height of a list or settings row. */
    val row: Dp,
    /** Horizontal page margin. */
    val page: Dp = 16.dp,
)

@Immutable
data class TintType(
    val display: FontFamily,
    val text: FontFamily,
    val largeTitle: TextStyle,
    val pageTitle: TextStyle,
    val sectionTitle: TextStyle,
    val cardTitle: TextStyle,
    val bigNumber: TextStyle,
    val barTitle: TextStyle,
    val body: TextStyle,
    val bodyStrong: TextStyle,
    val row: TextStyle,
    val rowStrong: TextStyle,
    val caption: TextStyle,
    val label: TextStyle,
    val button: TextStyle,
)

/**
 * Springs, written the way the showcase tuned them: stiffness and damping ratio.
 * [spec] is the character spring for small things (indicators, toggles, chips) and may overshoot.
 * [page] moves whole surfaces (pages, sheets, dialogs, notices, expanding content): it is
 * critically damped, so it settles without swinging past its target in every motion style.
 */
@Immutable
data class TintMotion(val stiffness: Float, val damping: Float, val pageStiffness: Float) {
    fun <T> spec(): FiniteAnimationSpec<T> = spring(dampingRatio = damping, stiffness = stiffness)
    fun <T> page(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = pageStiffness)
    /** Quick, nearly critically damped spring for presses. */
    fun <T> press(): FiniteAnimationSpec<T> = spring(dampingRatio = .9f, stiffness = 1400f)
}

@Immutable
data class TintTokens(
    val config: TintConfig,
    val colors: TintColors,
    val shapes: TintShapes,
    val spacing: TintSpacing,
    val type: TintType,
    val motion: TintMotion,
    val iconStroke: Float,
)

val LocalTint = staticCompositionLocalOf<TintTokens> { error("Wrap content in TintTheme") }
val LocalContentColor = compositionLocalOf { Color.Black }

/** Accessors: `Tint.colors.ink`, `Tint.type.body`, … */
object Tint {
    val colors: TintColors @Composable get() = LocalTint.current.colors
    val shapes: TintShapes @Composable get() = LocalTint.current.shapes
    val spacing: TintSpacing @Composable get() = LocalTint.current.spacing
    val type: TintType @Composable get() = LocalTint.current.type
    val motion: TintMotion @Composable get() = LocalTint.current.motion
    val config: TintConfig @Composable get() = LocalTint.current.config
}

private fun family(res: Int) = FontFamily(
    listOf(400, 500, 600, 700).map { w ->
        Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)

private fun type(cfg: TintConfig): TintType {
    val funnelDisplay = family(R.font.funnel_display)
    val (display, text) = when (cfg.type) {
        TypeStyle.Mixed -> funnelDisplay to family(R.font.inter)
        TypeStyle.Funnel -> funnelDisplay to family(R.font.funnel_sans)
        TypeStyle.System -> family(R.font.inter) to family(R.font.inter)
    }
    val dw = if (cfg.type == TypeStyle.System) FontWeight.Bold else FontWeight.SemiBold
    val tight: TextUnit = if (cfg.type == TypeStyle.System) (-.025).em else (-.035).em
    val tight2: TextUnit = if (cfg.type == TypeStyle.System) (-.018).em else (-.025).em
    fun d(size: Int, lh: Float, ls: TextUnit) = TextStyle(fontFamily = display, fontWeight = dw, fontSize = size.sp, lineHeight = (size * lh).sp, letterSpacing = ls)
    fun t(size: Float, w: Int, lh: Float = 1.4f) = TextStyle(fontFamily = text, fontWeight = FontWeight(w), fontSize = size.sp, lineHeight = (size * lh).sp)
    return TintType(
        display = display, text = text,
        largeTitle = d(36, 1.05f, tight),
        pageTitle = d(40, 1.02f, tight),
        sectionTitle = d(24, 1.1f, tight2),
        cardTitle = d(22, 1.1f, tight2),
        bigNumber = d(32, 1.05f, tight),
        barTitle = t(19f, 500, 1.25f),
        body = t(15.5f, 400, 1.5f),
        bodyStrong = t(15.5f, 600, 1.4f),
        row = t(15f, 500, 1.3f),
        rowStrong = t(15f, 600, 1.3f),
        caption = t(13f, 400, 1.35f),
        label = t(12.5f, 600, 1.3f),
        button = t(15f, 600, 1.2f),
    )
}

/** The springs behind each motion style. Pages always settle without overshoot (see [TintMotion.page]). */
fun motionFor(style: Motion): TintMotion = when (style) {
    Motion.Snappy -> TintMotion(700f, .82f, pageStiffness = 620f)
    Motion.Gentle -> TintMotion(420f, 1f, pageStiffness = 420f)
    Motion.Bouncy -> TintMotion(380f, .5f, pageStiffness = 520f)
}

@Composable
fun TintTheme(config: TintConfig = TintConfig(), content: @Composable () -> Unit) {
    val tokens = remember(config) {
        val capsule = RoundedCornerShape(percent = 50)
        val shapes = when (config.shape) {
            ShapeStyle.Capsule -> TintShapes(capsule, capsule, RoundedCornerShape(28.dp), RoundedCornerShape(24.dp), RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp), RoundedCornerShape(14.dp), 28.dp)
            ShapeStyle.Round -> TintShapes(RoundedCornerShape(14.dp), RoundedCornerShape(12.dp), RoundedCornerShape(22.dp), RoundedCornerShape(18.dp), RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), RoundedCornerShape(12.dp), 22.dp)
            ShapeStyle.Crisp -> TintShapes(RoundedCornerShape(9.dp), RoundedCornerShape(8.dp), RoundedCornerShape(14.dp), RoundedCornerShape(12.dp), RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp), RoundedCornerShape(8.dp), 14.dp)
        }
        val spacing = when (config.density) {
            Density.Compact -> TintSpacing(7.dp, 12.dp, 46.dp)
            Density.Comfortable -> TintSpacing(10.dp, 14.dp, 54.dp)
            Density.Roomy -> TintSpacing(14.dp, 18.dp, 62.dp)
        }
        val motion = motionFor(config.motion)
        val stroke = when (config.icons) { IconWeight.Thin -> 1.35f; IconWeight.Regular -> 1.7f; IconWeight.Bold -> 2.15f }
        TintTokens(config, buildColors(config), shapes, spacing, type(config), motion, stroke)
    }
    CompositionLocalProvider(LocalTint provides tokens, LocalContentColor provides tokens.colors.ink) {
        content()
    }
}
