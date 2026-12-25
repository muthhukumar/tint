package dev.tint.reference

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import dev.tint.Badge
import dev.tint.Blank
import dev.tint.Button
import dev.tint.ButtonKind
import dev.tint.Check
import dev.tint.ChecksScene
import dev.tint.Dock
import dev.tint.DockItem
import dev.tint.DockWork
import dev.tint.Icon
import dev.tint.Icons
import dev.tint.MarkScene
import dev.tint.MessageKind
import dev.tint.RollingText
import dev.tint.Stage
import dev.tint.StopScene
import dev.tint.Text
import dev.tint.TextButton
import dev.tint.Tint
import dev.tint.TransferMeter
import dev.tint.TransferScene
import dev.tint.WorkState
import dev.tint.bleed
import kotlinx.coroutines.delay
import kotlin.math.sin

/* Round 7 (25 December), "show the work": Scenes, Blanks and Line-up. The work here is pretend, and slower than real. */

fun LazyListScope.showTheWork(state: AppState) {
    item(key = "w-head") {
        Column {
            Heading("Show the work")
            Text("Round 7. Whatever the app is doing, it draws it, and it never makes progress up.", style = Tint.type.caption, color = Tint.colors.ink2, modifier = Modifier.padding(start = 2.dp))
        }
    }
    item(key = "w-scenes") { Demo("A job with steps", "Scenes") { UpdateDemo() } }
    item(key = "w-blank") { Demo("Looking something up", "Blanks") { LookupDemo() } }
    item(key = "w-dock") {
        Demo("Work left running", "Line-up", bare = true) {
            Text("Start it, then go back to Today: the app’s own dock shows it too.", style = Tint.type.caption, color = Tint.colors.ink2, modifier = Modifier.padding(start = 4.dp, bottom = 12.dp))
            Box(Modifier.fillMaxWidth().bleed(16.dp).padding(bottom = 14.dp), contentAlignment = Alignment.Center) {
                var tab by rememberSaveable { mutableIntStateOf(2) }
                Dock(
                    listOf(DockItem(Icons.Package, "Apps"), DockItem(Icons.Download, "Queue"), DockItem(Icons.Sliders, "Settings")), tab, { tab = it }, {},
                    work = state.work, onWork = { tab = 1 },
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button("Update all", { state.startWork(fails = false) }, small = true, icon = Icons.Download)
                Button("One fails", { state.startWork(fails = true) }, small = true, kind = ButtonKind.Secondary)
            }
        }
    }
}

/* ---------------- a job with steps ---------------- */

private sealed interface Step {
    data class Download(val meter: TransferMeter) : Step
    data class Verify(val checks: List<Check>) : Step
    data object Install : Step
    data object Stopped : Step
}

private const val Bytes = 4_194_162L
private val Checks = listOf(Check("SHA-256", "002e…d536"), Check("Package", "com.muthukumar.seal"), Check("Version code", "13 → 14"), Check("Signing key", "Same as before"))

@Composable
private fun UpdateDemo() {
    val c = Tint.colors
    var step by remember { mutableStateOf<Step?>(null) }
    var installed by rememberSaveable { mutableStateOf(false) }
    /** 0 = not started, odd runs pass and even ones fail. */
    var run by remember { mutableIntStateOf(0) }
    LaunchedEffect(run) {
        if (run == 0) return@LaunchedEffect
        installed = false
        val meter = TransferMeter(Bytes)
        step = Step.Download(meter)
        meter.report(0)
        for (i in 1..64) {
            delay((46 + 18 * sin(i * .3) + if (i in 34..40) 40 else 0).toLong())
            meter.report(Bytes * i / 64)
        }
        delay(300)
        Checks.indices.forEach { n ->
            step = Step.Verify(Checks.mapIndexed { i, k -> if (i < n) k.copy(passed = true) else k })
            delay(480)
        }
        if (run % 2 == 0) {
            step = Step.Verify(Checks.mapIndexed { i, k -> if (i < 3) k.copy(passed = true) else k.copy(value = "Not the same", passed = false) })
            delay(1300)
            step = Step.Stopped
        } else {
            step = Step.Verify(Checks.map { it.copy(passed = true) })
            delay(600)
            step = Step.Install
            delay(1700)
            step = null
            installed = true
        }
    }
    Stage(
        step,
        rest = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Installed", style = Tint.type.label, color = c.ink2)
                        RollingText(if (installed) "0.1.0-14" else "0.1.0-13", Modifier.padding(top = 4.dp), style = Tint.type.cardTitle)
                    }
                    Icon(Icons.Chevron, tint = c.ink3, size = 20.dp)
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("Latest", style = Tint.type.label, color = c.ink2)
                        Text("0.1.0-14", style = Tint.type.cardTitle, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                Text(if (installed) "4.2 MB · 4 checks passed" else "4.2 MB · released 1 h ago", style = Tint.type.caption, color = c.ink2, modifier = Modifier.padding(top = 12.dp))
                Row(Modifier.padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(if (installed) "Again" else "Update", { run += if (run % 2 == 0) 1 else 2 }, Modifier.weight(1f), icon = if (installed) Icons.Refresh else Icons.Download)
                    Button("Fail", { run += if (run % 2 == 0) 2 else 1 }, kind = ButtonKind.Secondary)
                }
            }
        },
    ) { s ->
        when (s) {
            is Step.Download -> TransferScene(s.meter, 150f)
            is Step.Verify -> ChecksScene(s.checks, 150f)
            Step.Install -> MarkScene("Replacing 0.1.0-13 with 0.1.0-14", "Parcel installed Seal, so Android won’t ask") { Letter("S", 150f, 52.dp) }
            Step.Stopped -> StopScene("Signed with a different key", "Android won’t install 0.1.0-14 over the 0.1.0-13 on this phone. 0.1.0-13 is untouched.", "Reinstall", { step = null }, other = "Not now", onOther = { step = null })
        }
    }
}

@Composable
private fun Letter(letter: String, hue: Float, size: Dp) {
    val p = Tint.colors.hue(hue)
    Box(Modifier.size(size).clip(RoundedCornerShape(size * .33f)).background(p.surface2), contentAlignment = Alignment.Center) {
        Text(letter, style = Tint.type.cardTitle.copy(fontSize = TextUnit(size.value * .44f, TextUnitType.Sp)), color = p.accent)
    }
}

/* ---------------- looking something up ---------------- */

private class Release(val tag: String, val apk: String?)

@Composable
private fun LookupDemo() {
    val c = Tint.colors
    var about by remember { mutableStateOf<String?>(null) }
    var release by remember { mutableStateOf<Release?>(null) }
    var file by remember { mutableStateOf<String?>(null) }
    var run by remember { mutableIntStateOf(1) }
    val fails = run % 2 == 0
    LaunchedEffect(run) {
        about = null; release = null; file = null
        delay(1500); about = "A libre lightweight streaming front-end for Android."
        delay(1500); release = Release("v0.29.3", if (fails) null else "NewPipe_v0.29.3.apk")
        delay(700); file = release?.apk ?: "Nothing to install"
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Letter("N", 150f, 52.dp)
            Column(Modifier.weight(1f)) {
                Text("TeamNewPipe/NewPipe", style = Tint.type.rowStrong)
                Blank(about, "what it is", Modifier.padding(top = 2.dp).heightIn(min = 36.dp)) { Text(it, style = Tint.type.caption, color = c.ink2) }
            }
        }
        Blank(release, "its latest release", Modifier.padding(top = 14.dp).heightIn(min = 24.dp)) { r ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (r.apk != null) Badge("Has an APK", MessageKind.Success.hue) else Badge("No APK", MessageKind.Error.hue)
                Text("Latest ${r.tag} · 6 weeks ago", style = Tint.type.caption, color = c.ink2)
            }
        }
        Blank(file, "the APK for this phone", Modifier.padding(top = 14.dp).heightIn(min = 38.dp)) {
            Column {
                Text(it, style = Tint.type.rowStrong)
                Text(if (fails) "v0.29.3 has notes only" else "17.0 MB · best fit for this phone", style = Tint.type.caption, color = c.ink2)
            }
        }
        Row(Modifier.padding(top = 8.dp)) {
            TextButton("Look again", { run += if (run % 2 == 0) 1 else 2 })
            TextButton("No APK", { run += if (run % 2 == 0) 2 else 1 })
        }
    }
}

/* ---------------- work in the dock ---------------- */

/** Three pretend updates, one after another as Parcel runs them. Ends with only the failed one left in [show]. */
internal suspend fun playWork(fails: Boolean, show: (List<DockWork>) -> Unit) {
    val jobs = listOf(Triple("Seal", 150f, 1500L), Triple("Tint", 265f, 900L), Triple("NewPipe", 200f, 2300L))
        .map { (name, hue, _) -> DockWork(name, name, hue, WorkState.Waiting, "Waiting") }.toMutableList()
    val times = listOf(1500L, 900L, 2300L)
    fun set(i: Int, f: DockWork.() -> DockWork) { jobs[i] = jobs[i].f(); show(jobs.toList()) }
    show(jobs.toList())
    jobs.indices.forEach { i ->
        for (k in 0..24) { set(i) { copy(state = WorkState.Working, step = "Downloading", progress = k / 24f) }; delay(times[i] / 24) }
        set(i) { copy(step = "Checking", icon = Icons.Shield) }
        delay(900)
        if (fails && i == 0) { set(i) { copy(state = WorkState.Failed, step = "Signed with a different key") }; return@forEach }
        set(i) { copy(step = "Installing", icon = Icons.Phone) }
        delay(1100)
        set(i) { copy(state = WorkState.Done, step = "Updated") }
        delay(300)
    }
    delay(1500)
    show(jobs.filter { it.state == WorkState.Failed })
}
