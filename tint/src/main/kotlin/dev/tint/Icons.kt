package dev.tint

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A line icon on a 24 unit grid. Parts are stroked; parts marked filled are filled. */
@Immutable
class TintIcon internal constructor(val name: String, internal val parts: List<Pair<String, Boolean>>)

private fun r(x: Float, y: Float, w: Float, h: Float, rr: Float) =
    "M${x + rr} ${y}h${w - 2 * rr}a$rr $rr 0 0 1 $rr ${rr}v${h - 2 * rr}a$rr $rr 0 0 1 -$rr ${rr}h-${w - 2 * rr}a$rr $rr 0 0 1 -$rr -${rr}v-${h - 2 * rr}a$rr $rr 0 0 1 $rr -${rr}z"

private fun c(cx: Float, cy: Float, rad: Float) =
    "M${cx - rad} ${cy}a$rad $rad 0 1 0 ${2 * rad} 0a$rad $rad 0 1 0 -${2 * rad} 0z"

private fun icon(name: String, vararg d: String) = TintIcon(name, d.map { it to false })

/** An app's own line icon, drawn like [Icons]: SVG path data on a 24 unit grid, each path stroked. */
fun TintIcon(name: String, vararg paths: String): TintIcon = TintIcon(name, paths.map { it to false })
private fun iconF(name: String, vararg d: Pair<String, Boolean>) = TintIcon(name, d.toList())

object Icons {
    val Home = icon("home", "M4 10.5 12 4l8 6.5V19a1 1 0 0 1-1 1h-4.5v-5.5h-5V20H5a1 1 0 0 1-1-1z")
    val Inbox = icon("inbox", "M4 13h4l1.5 2.5h5L16 13h4", "M6 5h12l2 8v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1v-5z")
    val User = icon("user", c(12f, 8.5f, 3.6f), "M5 19.5c1.1-3.2 3.8-5 7-5s5.9 1.8 7 5")
    val Search = icon("search", c(11f, 11f, 6.5f), "m20 20-4.2-4.2")
    val Plus = icon("plus", "M12 5v14M5 12h14")
    val Minus = icon("minus", "M5 12h14")
    val Back = icon("back", "M19.5 12h-15M10.5 6l-6 6 6 6")
    val More = iconF("more", c(12f, 6f, 1.4f) to true, c(12f, 12f, 1.4f) to true, c(12f, 18f, 1.4f) to true)
    val Close = icon("close", "M6 6l12 12M18 6 6 18")
    val Chevron = icon("chevron", "m9 6 6 6-6 6")
    val ChevronDown = icon("chevronDown", "m6 9 6 6 6-6")
    val Folder = icon("folder", "M3.5 7a1.5 1.5 0 0 1 1.5-1.5h4l2 2h8a1.5 1.5 0 0 1 1.5 1.5v8.5A1.5 1.5 0 0 1 19 19H5a1.5 1.5 0 0 1-1.5-1.5z")
    val Pulse = icon("pulse", "M3 12h4l2.5-6 4 12 3-9 2 3H21")
    val Card = icon("card", r(3.5f, 6f, 17f, 12f, 2f), "M3.5 10h17M7 14.5h3")
    val Note = icon("note", "M6 3.5h9l3 3v14H6z", "M9 11h6M9 15h4")
    val Bag = icon("bag", r(4f, 7.5f, 16f, 12f, 2f), "M9 7.5v-2h6v2M4 12.5h16")
    val Book = icon("book", "M5 4.5h9.5a3 3 0 0 1 3 3v12H8a3 3 0 0 1-3-3z", "M5 16.5a3 3 0 0 1 3-3h9.5")
    val Archive = icon("archive", r(3.5f, 4.5f, 17f, 4f, 1f), "M5 8.5v10a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-10M10 12.5h4")
    val Bell = icon("bell", "M6 16v-5a6 6 0 1 1 12 0v5l1.5 2h-15z", "M10 20.5a2 2 0 0 0 4 0")
    val Vibrate = icon("vibrate", r(8f, 4f, 8f, 16f, 2f), "M4.5 9v6M19.5 9v6")
    val Lock = icon("lock", r(5f, 10.5f, 14f, 9.5f, 2f), "M8 10.5V8a4 4 0 0 1 8 0v2.5")
    val Help = icon("help", c(12f, 12f, 8.5f), "M9.6 9.5a2.5 2.5 0 0 1 4.8 1c0 1.7-2.4 2-2.4 3.5M12 17h.01")
    val Check = icon("check", "m5 12.5 4.5 4.5L19 7.5")
    val Calendar = icon("calendar", r(4f, 5.5f, 16f, 14.5f, 2f), "M4 10h16M8.5 3.5v4M15.5 3.5v4")
    val Chart = icon("chart", "M5 19V11M10 19V6M15 19v-5M20 19V9")
    val Chat = icon("chat", "M5 5.5h14a1.5 1.5 0 0 1 1.5 1.5v8.5A1.5 1.5 0 0 1 19 17h-8l-4.5 3.5V17H5a1.5 1.5 0 0 1-1.5-1.5V7A1.5 1.5 0 0 1 5 5.5z")
    val Link = icon("link", "M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1", "M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1")
    val Pin = icon("pin", "M9 4h6l-1 5 3.5 3.5h-11L10 9z", "M12 12.5V20")
    val Trash = icon("trash", "M4.5 7h15M9.5 7V4.5h5V7M6.5 7l1 12.5h9l1-12.5")
    val Open = icon("open", "M14 4.5h5.5V10M19.5 4.5 11 13M18 14v4.5a1 1 0 0 1-1 1H5.5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1H10")
    val Send = icon("send", "M4.5 12 20 4.5 15.5 20l-3.5-6.5z", "m12 13.5 8-9")
    val Info = icon("info", c(12f, 12f, 8.5f), "M12 11v5.5M12 7.8h.01")
    val SignOut = icon("signOut", "M14 4.5H6a1 1 0 0 0-1 1v13a1 1 0 0 0 1 1h8M10.5 12H20M16.5 8.5 20 12l-3.5 3.5")
    val Spark = icon("spark", "M12 3.5 13.8 10 20.5 12l-6.7 2L12 20.5 10.2 14 3.5 12l6.7-2z")
    val Eye = icon("eye", "M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z", c(12f, 12f, 3f))
    val Layers = icon("layers", "M12 4 3.5 8.5 12 13l8.5-4.5zM3.5 12.5 12 17l8.5-4.5M3.5 16.5 12 21l8.5-4.5")
    val Copy = icon("copy", r(8.5f, 8.5f, 11f, 11f, 2f), "M15.5 8.5V6a1.5 1.5 0 0 0-1.5-1.5H6A1.5 1.5 0 0 0 4.5 6v8A1.5 1.5 0 0 0 6 15.5h2.5")
    val Refresh = icon("refresh", "M19.5 12a7.5 7.5 0 1 1-2.2-5.3M19.5 4.5v4h-4")
    val Warn = icon("warn", "M12 4 21 19.5H3z", "M12 10v4.5M12 17.2h.01")
    val Fingerprint = icon("fingerprint", "M7.5 18.5c1-1.8 1.5-4 1.5-6.5a3 3 0 0 1 6 0c0 1.2-.1 2.4-.3 3.5", "M5 15.5c.6-1.5 1-3.2 1-5a6 6 0 0 1 10.5-4", "M12 12c0 3.2-.8 6-2.3 8.3M18 10.5c.1.5.1 1 .1 1.5 0 2.6-.5 5-1.4 7")
    val Backspace = icon("backspace", "M9 5.5h10.5a1 1 0 0 1 1 1v11a1 1 0 0 1-1 1H9L3.5 12z", "m11.5 9.5 5 5M16.5 9.5l-5 5")
    val Play = iconF("play", "M8 5.5v13l10.5-6.5z" to true)
    val Pause = icon("pause", "M8.5 5.5v13M15.5 5.5v13")
    val Flag = icon("flag", "M5.5 20.5V4.5M5.5 5h11l-2 4 2 4h-11")
    val Pen = icon("pen", "M4.5 19.5h4l10-10a2.8 2.8 0 0 0-4-4l-10 10z", "m13 7 4 4")
    val Filter = icon("filter", "M4 7h16M7 12h10M10 17h4")
    val Palette = icon("palette", "M12 3.5a8.5 8.5 0 1 0 0 17c1.2 0 1.8-.8 1.8-1.7 0-1.3-1.1-1.6-1.1-2.8 0-1 .8-1.7 1.8-1.7h2.2a3.8 3.8 0 0 0 3.8-3.8C20.5 6.6 16.7 3.5 12 3.5z", c(7.5f, 11f, 1f), c(10f, 7.5f, 1f), c(14.5f, 7.5f, 1f))
    val Sort = icon("sort", "M5 7h14M7.5 12h9M10 17h4")
    val BellOff = icon("belloff", "M8.5 5.4A6 6 0 0 1 18 11v5l.6.8M15.5 18h-11L6 16v-5c0-.8.2-1.6.5-2.3", "M10 20.5a2 2 0 0 0 4 0", "M4 4l16 16")
    val Download = icon("download", "M12 4v11", "m7 10.5 5 4.5 5-4.5", "M5 19.5h14")
    val EyeOff = icon("eyeoff", "M10.6 5.6A10 10 0 0 1 12 5.5c6 0 9.5 6.5 9.5 6.5a17 17 0 0 1-2.7 3.5M6.6 6.6C3.9 8.3 2.5 12 2.5 12S6 18.5 12 18.5c1.9 0 3.5-.6 4.9-1.5", "M9.9 9.9a3 3 0 0 0 4.2 4.2M3.5 3.5l17 17")
    val Star = icon("star", "M12 3.5l2.6 5.3 5.9.9-4.3 4.1 1 5.8L12 16.9l-5.2 2.7 1-5.8-4.3-4.1 5.9-.9z")
    val StarFilled = iconF("starfilled", "M12 3.5l2.6 5.3 5.9.9-4.3 4.1 1 5.8L12 16.9l-5.2 2.7 1-5.8-4.3-4.1 5.9-.9z" to true)
    val Grip = icon("grip", "M5 9h14M5 15h14")
    val File = icon("file", "M13.5 3.5H7A1.5 1.5 0 0 0 5.5 5v14A1.5 1.5 0 0 0 7 20.5h10a1.5 1.5 0 0 0 1.5-1.5V8.5z", "M13.5 3.5v5h5")
    val Key = icon("key", c(8f, 15.5f, 3.5f), "M10.5 13 19 4.5M15.5 8l2.5 2.5M13.2 10.3l2 2")
    val Wifi = icon("wifi", "M3.5 9.5a12 12 0 0 1 17 0M6.5 12.8a7.8 7.8 0 0 1 11 0M9.4 16a3.6 3.6 0 0 1 5.2 0M12 19.2h.01")
    val Package = icon("package", "M4 7.5 12 3.5l8 4v9l-8 4-8-4z", "M4 7.5l8 4 8-4M12 11.5v9")
    val Shield = icon("shield", "M12 3.5 19 6.2v5.3c0 4.4-2.9 7.5-7 9-4.1-1.5-7-4.6-7-9V6.2z")
    val Battery = icon("battery", r(3f, 7.5f, 15f, 9f, 2f), "M20.5 10.5v3")
    val Phone = icon("phone", r(7f, 3f, 10f, 18f, 2.2f), "M11 17.8h2")
    val Branch = icon("branch", c(7f, 5.5f, 2f), c(7f, 18.5f, 2f), c(17f, 7.5f, 2f), "M7 7.5v9", "M17 9.5c0 3.6-2.6 5-8.3 5.6")
    val Clock = icon("clock", c(12f, 12f, 8.5f), "M12 7.5V12l3 2")
    val Sliders = icon("sliders", "M4 7h8.5M16.5 7H20M4 17h3.5M11.5 17H20", c(14.5f, 7f, 2f), c(9.5f, 17f, 2f))
    val Clipboard = icon("clipboard", r(5.5f, 5f, 13f, 15.5f, 2f), "M9 3.5h6v3H9z")
}

/** Draws a [TintIcon] with the theme's stroke weight. */
@Composable
fun Icon(
    icon: TintIcon,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 22.dp,
    contentDescription: String? = null,
) {
    val stroke = LocalTint.current.iconStroke
    val vector = remember(icon, stroke) {
        ImageVector.Builder(icon.name, 24.dp, 24.dp, 24f, 24f).apply {
            icon.parts.forEach { (d, filled) ->
                addPath(
                    pathData = addPathNodes(d),
                    fill = if (filled) SolidColor(Color.Black) else null,
                    stroke = if (filled) null else SolidColor(Color.Black),
                    strokeLineWidth = stroke,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()
    }
    Image(
        painter = rememberVectorPainter(vector),
        contentDescription = null,
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier
            .size(size)
            .then(if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier),
    )
}
