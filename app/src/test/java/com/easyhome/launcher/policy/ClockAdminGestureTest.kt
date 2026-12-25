package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockAdminGestureTest {
    @Test
    fun fiveQuickTapsOpenTheCodeScreen() {
        var count = 0
        repeat(5) {
            count = ClockAdminGesture.nextCount(count, sinceLastMs = 400)
        }
        assertEquals(5, count)
        assertTrue(ClockAdminGesture.ready(count))
    }

    @Test
    fun aLongGapStartsAgain() {
        val count = ClockAdminGesture.nextCount(previous = 4, sinceLastMs = 3_000)
        assertEquals(1, count)
        assertFalse(ClockAdminGesture.ready(count))
    }
}
