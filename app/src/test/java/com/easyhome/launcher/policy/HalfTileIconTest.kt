package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HalfTileIconTest {
    @Test
    fun neverLargerThanHalfTheFullIcon() {
        assertEquals(36, HalfTileIcon.size(innerHeightPx = 400, fullIconPx = 72))
        assertEquals(36, HalfTileIcon.size(innerHeightPx = 0, fullIconPx = 72))
    }

    @Test
    fun leavesRoomInsideAShortCell() {
        assertEquals(30, HalfTileIcon.size(innerHeightPx = 50, fullIconPx = 72))
        assertTrue(HalfTileIcon.size(50, 72) < 50)
    }

    @Test
    fun measuredHalfCellIsSmallerThanTheOld48DpPicture() {
        // A23 half cell ~210px with 10dp padding at the density where 48dp is 135px.
        val padding = 135 * 10 / 48
        val inner = 210 - padding * 2
        val full = 135 * 72 / 48
        val size = HalfTileIcon.size(inner, full)
        assertTrue(size < 135)
        assertTrue(inner - size >= padding)
    }
}
