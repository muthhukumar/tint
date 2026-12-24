package dev.tint

import kotlinx.coroutines.delay
import androidx.compose.ui.unit.IntOffset
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.heightIn
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp

/* ---------------- rich text: code and quotes are outlined, not filled (picked 24 December) ---------------- */

/** The span style for `inline code` inside a sentence (use with buildAnnotatedString). */
@Composable
fun codeSpan(): SpanStyle = SpanStyle(fontFamily = FontFamily.Monospace, fontSize = Tint.type.caption.fontSize, background = Color.Transparent, color = Tint.colors.ink)

/**
 * A block of code in an outline (picked: Outline), with its language and a Copy button. Long lines
 * scroll sideways instead of wrapping.
 */
@Composable
fun CodeBlock(code: String, modifier: Modifier = Modifier, language: String? = null, onCopy: (() -> Unit)? = null) {
    val c = Tint.colors
    val shape = RoundedCornerShape(16.dp)
    Column(modifier.fillMaxWidth().clip(shape).border(1.5.dp, c.line2, shape)) {
        if (language != null || onCopy != null) Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 4.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(language ?: "", style = Tint.type.label, color = c.ink2, modifier = Modifier.weight(1f))
            if (onCopy != null) {
                // "Copy" turns into a tick and "Copied" for a moment, then back.
                var copied by remember { mutableStateOf(false) }
                LaunchedEffect(copied) { if (copied) { delay(1600); copied = false } }
                val move = Tint.motion.page<IntOffset>()
                AnimatedContent(copied, transitionSpec = { (slideInVertically(move) { it / 2 } + fadeIn()) togetherWith (slideOutVertically(move) { -it / 2 } + fadeOut()) }, label = "copied") { done ->
                    if (done) Row(Modifier.heightIn(min = 44.dp).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Check, tint = c.ink, size = 16.dp)
                        Text("Copied", style = Tint.type.label, color = c.ink)
                    } else TextButton("Copy", { onCopy(); copied = true }, color = c.ink2)
                }
            }
        }
        Text(
            code,
            style = Tint.type.caption.copy(fontFamily = FontFamily.Monospace, lineHeight = Tint.type.caption.fontSize * 1.5f),
            color = c.ink,
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(start = 14.dp, end = 14.dp, top = if (language != null || onCopy != null) 2.dp else 14.dp, bottom = 14.dp)
                .semantics { contentDescription = "Code${language?.let { " in $it" } ?: ""}: $code" },
        )
    }
}

/** A quote in an outline, with a spark mark, in italics. */
@Composable
fun Quote(text: String, modifier: Modifier = Modifier) {
    val c = Tint.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).border(1.5.dp, c.line2, shape).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(Icons.Spark, tint = c.ink2, size = 18.dp, modifier = Modifier.padding(top = 2.dp))
        Text(text, style = Tint.type.body.copy(fontStyle = FontStyle.Italic), modifier = Modifier.weight(1f))
    }
}
