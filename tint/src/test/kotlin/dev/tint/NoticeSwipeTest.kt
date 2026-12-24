package dev.tint

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The Pill notice goes away when swiped up or sideways far or fast enough, and springs back otherwise. */
class NoticeSwipeTest {
    private val w = 600f
    private val h = 90f
    private val fling = 1800f

    @Test fun shortSlowDragsSpringBack() {
        assertNull(noticeSwipe(100f, 0f, 200f, 0f, w, h, fling))
        assertNull(noticeSwipe(0f, -30f, 0f, -300f, w, h, fling))
        assertNull(noticeSwipe(0f, 40f, 0f, 2500f, w, h, fling)) // pulled down: nowhere to go
    }

    @Test fun farOrFastSidewaysSendsItAway() {
        assertEquals(NoticeSwipe.Sideways, noticeSwipe(-260f, 0f, 0f, 0f, w, h, fling))
        assertEquals(NoticeSwipe.Sideways, noticeSwipe(40f, 0f, 2400f, 100f, w, h, fling))
        assertNull(noticeSwipe(40f, 0f, -2400f, 100f, w, h, fling)) // flung back the other way
    }

    @Test fun farOrFastUpSendsItAway() {
        assertEquals(NoticeSwipe.Up, noticeSwipe(0f, -60f, 0f, 0f, w, h, fling))
        assertEquals(NoticeSwipe.Up, noticeSwipe(10f, -10f, 100f, -2400f, w, h, fling))
    }
}
