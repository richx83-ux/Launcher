package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundOffDurationTest {
    @Test
    fun timedChoicesEndAfterTheChosenLength() {
        val now = 1_000L
        assertEquals(now + SoundOffDuration.HOUR_MS, SoundOffDuration.endsAt(SoundOffDuration.Choice.HOUR, now))
        assertEquals(now + SoundOffDuration.HOURS_3_MS, SoundOffDuration.endsAt(SoundOffDuration.Choice.HOURS_3, now))
        assertEquals(now + SoundOffDuration.HOURS_8_MS, SoundOffDuration.endsAt(SoundOffDuration.Choice.HOURS_8, now))
    }

    @Test
    fun untilOffHasNoEnd() {
        assertNull(SoundOffDuration.endsAt(SoundOffDuration.Choice.UNTIL_OFF, 5_000L))
        assertFalse(SoundOffDuration.due(null, 5_000L))
        assertNull(SoundOffDuration.countdown(null, 5_000L))
    }

    @Test
    fun countdownShowsHoursMinutesAndSeconds() {
        val now = 10_000L
        assertEquals("1:00:00", SoundOffDuration.countdown(now + SoundOffDuration.HOUR_MS, now))
        assertEquals("3:00:00", SoundOffDuration.countdown(now + SoundOffDuration.HOURS_3_MS, now))
        assertEquals("8:00:00", SoundOffDuration.countdown(now + SoundOffDuration.HOURS_8_MS, now))
        assertEquals("1:30:00", SoundOffDuration.countdown(now + 90L * 60L * 1000L, now))
        assertEquals("0:01:05", SoundOffDuration.countdown(now + 65_000L, now))
        assertEquals("0:00:01", SoundOffDuration.countdown(now + 1L, now))
        assertNull(SoundOffDuration.countdown(now, now))
    }

    @Test
    fun aTimedChoiceIsDueAtItsEnd() {
        val end = 50_000L
        assertFalse(SoundOffDuration.due(end, end - 1))
        assertTrue(SoundOffDuration.due(end, end))
        assertTrue(SoundOffDuration.due(end, end + 1))
    }
}
