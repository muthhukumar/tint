package dev.tint

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/** Round 7: the dock's line-up has to fit any phone, and the transfer graph has to be true to the bytes. */
class ShowTheWorkTest {
    private fun job(name: String, state: WorkState, step: String = "Checking") = DockWork(name, name, 150f, state, step)
    private fun names(line: Pair<List<DockWork>, Int>) = line.first.map { it.name } to line.second

    private val queue = listOf(job("a", WorkState.Failed), job("b", WorkState.Waiting), job("c", WorkState.Working), job("d", WorkState.Waiting))

    @Test fun marksThatFitAllShowInQueueOrder() = assertEquals(listOf("a", "b", "c", "d") to 0, names(dockLine(queue, 4)))

    @Test fun whenRoomIsShortWaitingJobsAreCountedInstead() {
        assertEquals(listOf("a", "c") to 2, names(dockLine(queue, 3)))
        assertEquals(listOf("c") to 3, names(dockLine(queue, 2)))
    }

    @Test fun aSinglePlaceShowsTheRunningJobThenWhatFailed() {
        assertEquals(listOf("c") to 0, names(dockLine(queue, 1)))
        assertEquals(listOf("a") to 0, names(dockLine(queue.filter { it.name != "c" }, 1)))
        assertEquals(emptyList<String>() to 0, names(dockLine(queue, 0)))
    }

    @Test fun threeTabsLeaveRoomForThreeMarksOnA393PhoneAndOneOn320() {
        fun slots(screen: Int) = dockSlots((screen - 24 - 158 - 8 - 58).dp)
        assertEquals(listOf(1, 2, 3), listOf(320, 360, 393).map(::slots))
        assertEquals(0, dockSlots((-40).dp))
    }

    @Test fun talkBackHearsWhatEachJobDoesAndHowManyWait() {
        assertEquals("a: Checking. c: Checking. 2 waiting", dockWords(queue))
        assertEquals("", dockWords(emptyList()))
    }

    @Test fun eachSliceKeepsItsOwnSpeed() {
        val m = TransferMeter(total = 1000, columns = 4)
        m.report(0, 0)
        m.report(100, 50) // inside the first slice: nothing to draw yet
        assertEquals(emptyList<Float>(), m.slices.toList())
        m.report(250, 100)
        m.report(500, 1100)
        assertEquals(listOf(2500f, 250f), m.slices.toList())
        assertEquals(.5f, m.fraction)
        assertEquals(500_000f / 1100, m.speed, .1f)
    }

    @Test fun oneReportCanFillSeveralSlicesAndNeverMoreThanTheFileHas() {
        val m = TransferMeter(total = 1000, columns = 4)
        m.report(0, 0)
        m.report(900, 100)
        assertEquals(3, m.slices.size)
        m.report(1200, 200) // the server sent more than it said
        assertEquals(4, m.slices.size)
        assertEquals(1f, m.fraction)
    }

    @Test fun aResumedDownloadDoesNotCountOldBytesAsSpeed() {
        val m = TransferMeter(total = 1000, columns = 4)
        m.report(500, 0)
        assertEquals("the first half was already there, at no known speed", listOf(0f, 0f), m.slices.toList())
        m.report(750, 1000)
        assertEquals(250f, m.speed, .1f)
        assertEquals(listOf(0f, 0f, 250f), m.slices.toList())
    }

    @Test fun anUnknownSizeStillHasASpeedButNoSlices() {
        val m = TransferMeter(total = -1)
        m.report(0, 0)
        m.report(1000, 500)
        assertEquals(2000f, m.speed, .1f)
        assertEquals(0, m.slices.size)
        assertEquals(0f, m.fraction)
    }

    @Test fun sizesShareAUnitWhenShownSideBySide() {
        assertEquals("0.8", byteWords(840_000, unitOf = 4_200_000, unit = false))
        assertEquals("840 KB", byteWords(840_000))
        assertEquals("4.2 MB", byteWords(4_194_162))
    }
}
