package dev.tint

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * OKLCH to sRGB. Every Tint colour comes from here, so one hue number can produce a whole palette
 * with even lightness across hues. Out-of-gamut channels are clamped.
 */
fun oklch(l: Float, c: Float, h: Float, alpha: Float = 1f): Color {
    val r = Math.toRadians(h.toDouble())
    val a = c * cos(r)
    val b = c * sin(r)
    val l1 = l + 0.3963377774 * a + 0.2158037573 * b
    val m1 = l - 0.1055613458 * a - 0.0638541728 * b
    val s1 = l - 0.0894841775 * a - 1.2914855480 * b
    val ll = l1 * l1 * l1
    val mm = m1 * m1 * m1
    val ss = s1 * s1 * s1
    fun enc(x: Double): Float {
        val v = x.coerceIn(0.0, 1.0)
        return (if (v <= 0.0031308) 12.92 * v else 1.055 * v.pow(1 / 2.4) - 0.055).toFloat().coerceIn(0f, 1f)
    }
    return Color(
        red = enc(4.0767416621 * ll - 3.3077115913 * mm + 0.2309699292 * ss),
        green = enc(-1.2684380046 * ll + 2.6097574011 * mm - 0.3413193965 * ss),
        blue = enc(-0.0041960863 * ll - 0.7034186147 * mm + 1.7076147010 * ss),
        alpha = alpha,
    )
}

/** The palette one object gets from its hue. */
@Immutable
data class HuePalette(
    val hue: Float,
    val surface: Color,
    val surface2: Color,
    val card: Color,
    val ink: Color,
    val ink2: Color,
    val accent: Color,
    val onAccent: Color,
    /** Mid-tone used for data marks: bars, dots, chart lines. */
    val mark: Color,
)

fun huePalette(h: Float, dark: Boolean, strength: Float): HuePalette = if (dark) HuePalette(
    hue = h,
    surface = oklch(.265f, .05f * strength, h),
    surface2 = oklch(.34f, .068f * strength, h),
    card = oklch(.31f, .056f * strength, h),
    ink = oklch(.95f, .03f, h),
    ink2 = oklch(.79f, .065f, h),
    accent = oklch(.77f, .15f, h),
    onAccent = oklch(.2f, .05f, h),
    mark = oklch(.66f, .15f, h),
) else HuePalette(
    hue = h,
    surface = oklch(.95f, .036f * strength, h),
    surface2 = oklch(.905f, .056f * strength, h),
    card = oklch(.985f, .012f * strength, h),
    ink = oklch(.29f, .075f, h),
    ink2 = oklch(.47f, .075f, h),
    accent = oklch(.58f, .17f, h),
    onAccent = Color.White,
    mark = oklch(.64f, .15f, h),
)

/** App-wide colours. Neutral surfaces plus the accent; object colour comes from [hue]. */
@Immutable
data class TintColors(
    val isDark: Boolean,
    /** Page background. */
    val bg: Color,
    /** Cards, groups, bars. */
    val surface: Color,
    /** Fills inside surfaces: segmented tracks, filled fields, secondary buttons. */
    val surface2: Color,
    val surface3: Color,
    val ink: Color,
    val ink2: Color,
    val ink3: Color,
    val line: Color,
    val line2: Color,
    /** Floating things: menus, notices, dialogs. */
    val elevated: Color,
    /** Sheet background and the groups inside a sheet. */
    val sheet: Color,
    val sheetGroup: Color,
    val accent: Color,
    val onAccent: Color,
    val link: Color,
    val error: Color,
    val ok: Color,
    val scrim: Color,
    val userHue: Float,
    val strength: Float,
) {
    fun hue(h: Float): HuePalette = huePalette(h, isDark, strength)
}

internal fun buildColors(cfg: TintConfig): TintColors {
    val dark = cfg.dark
    val uh = cfg.userHue
    val strength = when (cfg.strength) { ColourStrength.Soft -> .55f; ColourStrength.Medium -> 1f; ColourStrength.Vivid -> 1.7f }
    data class N(val n0: Color, val n1: Color, val n2: Color, val n3: Color, val el: Color, val sbg: Color, val sg1: Color)
    val n = if (!dark) N(Color(0xFFF2F2EF), Color.White, Color(0xFFE9E9E6), Color(0xFFDADAD7), Color.White, Color(0xFFF2F2EF), Color.White)
    else when (cfg.darkStyle) {
        DarkStyle.Graphite -> N(Color(0xFF0B0B0C), Color(0xFF1C1C1E), Color(0xFF2A2A2D), Color(0xFF3A3A3E), Color(0xFF26262A), Color(0xFF161618), Color(0xFF232326))
        DarkStyle.Black -> N(Color.Black, Color(0xFF141416), Color(0xFF222225), Color(0xFF303034), Color(0xFF1E1E21), Color(0xFF0E0E10), Color(0xFF1C1C1F))
        DarkStyle.Tinted -> N(oklch(.17f, .014f, uh), oklch(.22f, .018f, uh), oklch(.27f, .022f, uh), oklch(.33f, .026f, uh), oklch(.26f, .02f, uh), oklch(.19f, .016f, uh), oklch(.245f, .02f, uh))
    }
    val ink = if (dark) Color(0xFFF4F4F1) else Color(0xFF111112)
    val (act, onAct, link) = when (cfg.accent) {
        Accent.Ink -> Triple(ink, n.n0, ink)
        Accent.Colour -> if (dark) Triple(oklch(.76f, .13f, uh), oklch(.2f, .05f, uh), oklch(.78f, .13f, uh))
        else Triple(oklch(.56f, .17f, uh), Color.White, oklch(.52f, .18f, uh))
        Accent.Tonal -> if (dark) Triple(oklch(.35f, .07f, uh), oklch(.9f, .06f, uh), oklch(.8f, .1f, uh))
        else Triple(oklch(.9f, .05f, uh), oklch(.33f, .1f, uh), oklch(.5f, .16f, uh))
    }
    return TintColors(
        isDark = dark,
        bg = n.n0, surface = n.n1, surface2 = n.n2, surface3 = n.n3,
        ink = ink,
        ink2 = if (dark) Color(0xFF9D9DA3) else Color(0xFF6A6A6F),
        ink3 = if (dark) Color(0xFF626268) else Color(0xFFA4A4A8),
        line = if (dark) Color.White.copy(alpha = .08f) else Color(0xFF111112).copy(alpha = .08f),
        line2 = if (dark) Color.White.copy(alpha = .15f) else Color(0xFF111112).copy(alpha = .14f),
        elevated = n.el, sheet = n.sbg, sheetGroup = n.sg1,
        accent = act, onAccent = onAct, link = link,
        error = Color(0xFFE5484D), ok = Color(0xFF22A559),
        scrim = Color.Black.copy(alpha = .45f),
        userHue = uh, strength = strength,
    )
}
