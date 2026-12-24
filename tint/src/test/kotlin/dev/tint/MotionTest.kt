package dev.tint

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pages, sheets and dialogs must settle without swinging past their target (review of v0.1, 2026-12-24). */
class MotionTest {
    private fun run(spec: androidx.compose.animation.core.FiniteAnimationSpec<Float>): Pair<Float, Long> {
        val a = TargetBasedAnimation(spec, Float.VectorConverter, 0f, 1f)
        var peak = 0f
        var t = 0L
        while (t <= a.durationNanos) {
            peak = maxOf(peak, a.getValueFromNanos(t))
            t += 2_000_000L
        }
        return peak to a.durationNanos / 1_000_000L
    }

    @Test fun pageSpringNeverOvershootsInAnyStyle() {
        Motion.entries.forEach { style ->
            val (peak, _) = run(motionFor(style).page())
            assertTrue("$style page spring peaked at $peak", peak <= 1f + 1e-4f)
        }
    }

    @Test fun pageSpringSettlesQuickly() {
        Motion.entries.forEach { style ->
            val (_, ms) = run(motionFor(style).page())
            assertTrue("$style page spring took $ms ms", ms < 700)
        }
    }

    @Test fun gentleIsNoLongerSlow() {
        // Gentle was 170 stiffness (~0.5 s to settle); the user found it too slow.
        val (_, ms) = run(motionFor(Motion.Gentle).spec())
        assertTrue("Gentle took $ms ms", ms < 400)
    }

    @Test fun springsOutsideTheTokensNeverBounce() {
        // Components should use Tint.motion; a one-off spring is allowed only if it is critically damped.
        val src = java.io.File("src/main/kotlin/dev/tint")
        assertTrue("source folder not found from ${java.io.File(".").absolutePath}", src.isDirectory)
        val bad = src.walk().filter { it.extension == "kt" && it.name != "Theme.kt" }.flatMap { f ->
            f.readLines().mapIndexedNotNull { i, line ->
                if (Regex("""\bspring(<[^>]*>)?\(""").containsMatchIn(line) && "dampingRatio = 1f" !in line) "${f.name}:${i + 1}: ${line.trim()}" else null
            }
        }.toList()
        assertTrue("Use Tint.motion.page()/spec(), or a spring with dampingRatio = 1f:\n" + bad.joinToString("\n"), bad.isEmpty())
    }
}
