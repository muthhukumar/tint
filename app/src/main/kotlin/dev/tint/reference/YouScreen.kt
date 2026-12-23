package dev.tint.reference

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import dev.tint.oklch
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.tint.Accent
import dev.tint.Avatar
import dev.tint.Button
import dev.tint.ButtonKind
import dev.tint.Chevron
import dev.tint.ColourStrength
import dev.tint.DarkStyle
import dev.tint.Density
import dev.tint.Divider
import dev.tint.Group
import dev.tint.HueMark
import dev.tint.IconWeight
import dev.tint.Icons
import dev.tint.ListRow
import dev.tint.Motion
import dev.tint.Page
import dev.tint.SectionLabel
import dev.tint.Segmented
import dev.tint.ShapeStyle
import dev.tint.Switch
import dev.tint.Text
import dev.tint.ThinSlider
import dev.tint.Tint
import dev.tint.TintConfig
import dev.tint.TypeStyle
import dev.tint.surface

@Composable
fun YouScreen(state: AppState) {
    val c = Tint.colors
    val cfg = state.config
    fun set(f: (TintConfig) -> TintConfig) = state.applyConfig(f(cfg))
    var notifications by rememberSaveable { mutableStateOf(true) }
    var haptics by rememberSaveable { mutableStateOf(true) }
    var weekly by rememberSaveable { mutableStateOf(false) }

    Page(title = "You") {
        item(key = "profile") {
            Row(
                Modifier.fillMaxWidth().surface(c.surface, c.line, Tint.shapes.group).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Avatar("SR", cfg.userHue, size = 56.dp)
                Column(Modifier.weight(1f)) {
                    Text("Sam Rivera", style = Tint.type.cardTitle)
                    Text("Personal · 7 things", style = Tint.type.caption, color = c.ink2)
                }
                Button("Edit", {}, kind = ButtonKind.Secondary, small = true)
            }
        }

        item(key = "appearance-label") { SectionLabel("Appearance") }
        item(key = "appearance") {
            Group {
                Setting("Mode") {
                    Segmented(listOf("System", "Light", "Dark"), if (state.followSystem) 0 else if (cfg.dark) 2 else 1, {
                        state.applyFollowSystem(it == 0)
                        if (it != 0) set { c -> c.copy(dark = it == 2) }
                    })
                }
                Divider()
                Setting("Dark style", "Used whenever the app is dark") {
                    Segmented(DarkStyle.entries.map { it.name }, cfg.darkStyle.ordinal, { i -> set { it.copy(darkStyle = DarkStyle.entries[i]) } })
                }
                Divider()
                Setting("Accent", "Buttons, switches and the dock") {
                    Segmented(Accent.entries.map { it.name }, cfg.accent.ordinal, { i -> set { it.copy(accent = Accent.entries[i]) } })
                }
                Divider()
                Setting("Your colour") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        HueMark(cfg.userHue, Icons.Palette, size = 36.dp)
                        ThinSlider(
                            cfg.userHue, { v -> set { it.copy(userHue = v) } }, 0f..355f, Modifier.weight(1f), step = 5f, label = "Your colour",
                            track = remember { Brush.horizontalGradient((0..12).map { oklch(.7f, .14f, it * 355f / 12f) }) },
                        )
                    }
                }
                Divider()
                Setting("Colour strength", "How much colour things get") {
                    Segmented(ColourStrength.entries.map { it.name }, cfg.strength.ordinal, { i -> set { it.copy(strength = ColourStrength.entries[i]) } })
                }
            }
        }

        item(key = "layout-label") { SectionLabel("Layout and motion") }
        item(key = "layout") {
            Group {
                Setting("Density") { Segmented(Density.entries.map { it.name }, cfg.density.ordinal, { i -> set { it.copy(density = Density.entries[i]) } }) }
                Divider()
                Setting("Corners") { Segmented(ShapeStyle.entries.map { it.name }, cfg.shape.ordinal, { i -> set { it.copy(shape = ShapeStyle.entries[i]) } }) }
                Divider()
                Setting("Motion", "How springs feel") { Segmented(Motion.entries.map { it.name }, cfg.motion.ordinal, { i -> set { it.copy(motion = Motion.entries[i]) } }) }
                Divider()
                Setting("Icons") { Segmented(IconWeight.entries.map { it.name }, cfg.icons.ordinal, { i -> set { it.copy(icons = IconWeight.entries[i]) } }) }
                Divider()
                Setting("Type") { Segmented(TypeStyle.entries.map { it.name }, cfg.type.ordinal, { i -> set { it.copy(type = TypeStyle.entries[i]) } }) }
                Divider()
                ListRow(
                    "Reset to Tint picks",
                    trailing = { Chevron() },
                    onClick = { state.applyFollowSystem(false); state.applyConfig(TintConfig()); state.notices.show("Back to your picks", "Graphite, ink, roomy, thin icons", 265f, Icons.Refresh) },
                )
            }
        }

        item(key = "general-label") { SectionLabel("General") }
        item(key = "general") {
            Group {
                ListRow("Notifications", leading = { HueMark(35f, Icons.Bell, size = 34.dp) }, trailing = { Switch(notifications, { notifications = it }, label = "Notifications") })
                Divider(inset = 48.dp)
                ListRow("Haptics", leading = { HueMark(150f, Icons.Vibrate, size = 34.dp) }, trailing = { Switch(haptics, { haptics = it }, label = "Haptics") })
                Divider(inset = 48.dp)
                ListRow("Weekly summary", leading = { HueMark(200f, Icons.Chart, size = 34.dp) }, trailing = { Switch(weekly, { weekly = it }, label = "Weekly summary") })
                Divider(inset = 48.dp)
                ListRow("Privacy", leading = { HueMark(265f, Icons.Lock, size = 34.dp) }, trailing = { Chevron() }, onClick = { state.push(Route.Privacy) })
                Divider(inset = 48.dp)
                ListRow("Components", leading = { HueMark(320f, Icons.Layers, size = 34.dp) }, trailing = { Chevron() }, onClick = { state.push(Route.Components) })
                Divider(inset = 48.dp)
                ListRow("Help", leading = { HueMark(85f, Icons.Help, size = 34.dp) }, trailing = { Chevron() }, onClick = { state.notices.show("Help is on the way", "This is a demo app", 85f, Icons.Help) })
            }
        }
        item(key = "signout") {
            Button("Sign out", { state.signOutOpen = true }, Modifier.fillMaxWidth().padding(top = 22.dp), kind = ButtonKind.Secondary, icon = Icons.SignOut)
            Text("Tint reference 0.1.0", style = Tint.type.caption, color = c.ink3, modifier = Modifier.fillMaxWidth().padding(top = 14.dp), align = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun Setting(title: String, detail: String? = null, control: @Composable () -> Unit) {
    val c = Tint.colors
    Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column {
            Text(title, style = Tint.type.rowStrong)
            if (detail != null) Text(detail, style = Tint.type.caption, color = c.ink2)
        }
        control()
    }
}
