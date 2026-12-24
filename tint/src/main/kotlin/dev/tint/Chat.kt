package dev.tint

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/* ---------------- chat: flat messages (picked 24 December) ---------------- */

/**
 * One chat message in the Flat style: theirs is plain text, with the sender's name over the first
 * of a run ([sender], shown when [showSender]: turn it off in a one-to-one chat, where TalkBack still
 * reads the name); yours sits in a soft grey bubble on the right.
 * [onLongClick] opens the message's menu (copy, delete).
 */
@Composable
fun ChatMessage(
    text: String,
    mine: Boolean,
    modifier: Modifier = Modifier,
    sender: String? = null,
    showSender: Boolean = true,
    onLongClick: (() -> Unit)? = null,
) {
    val c = Tint.colors
    Box(modifier.fillMaxWidth().padding(vertical = 3.dp), contentAlignment = if (mine) Alignment.CenterEnd else Alignment.CenterStart) {
        val press = Modifier
            .semantics(mergeDescendants = true) { contentDescription = "${if (mine) "You" else sender ?: "Them"}: $text" }
            .then(if (onLongClick != null) Modifier.pressable(scale = .97f, role = null, onLongClick = onLongClick) {} else Modifier)
        if (mine) {
            Text(
                text, style = Tint.type.body,
                modifier = press.widthIn(max = 290.dp).clip(RoundedCornerShape(18.dp)).background(c.surface2).padding(horizontal = 14.dp, vertical = 9.dp),
            )
        } else {
            Column(press.padding(end = 40.dp)) {
                if (sender != null && showSender) Text(sender, style = Tint.type.label, color = c.ink3, modifier = Modifier.padding(start = 2.dp, top = 6.dp, bottom = 2.dp))
                Text(text, style = Tint.type.body, modifier = Modifier.padding(horizontal = 2.dp))
            }
        }
    }
}
