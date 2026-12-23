package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NoticeReminderTest {
    @Test
    fun defaultIsFiveMinutes() {
        assertEquals(5, NoticeReminder.minutes(0))
        assertEquals(5, NoticeReminder.minutes(7))
        assertEquals(10, NoticeReminder.minutes(10))
        assertEquals(5 * 60_000L, NoticeReminder.intervalMs(5))
    }

    @Test
    fun missedCallsWhatsAppAndSmsRepeat() {
        assertTrue(NoticeReminder.unreadShown(NoticeLines.Kind.MISSED))
        assertTrue(NoticeReminder.unreadShown(NoticeLines.Kind.WHATSAPP))
        assertTrue(NoticeReminder.unreadShown(NoticeLines.Kind.SMS))
        assertFalse(NoticeReminder.unreadShown(NoticeLines.Kind.CALL))
        assertFalse(NoticeReminder.unreadShown(null))
    }

    @Test
    fun repeatOnlyWhileJoinedToSavedHomeWifi() {
        assertTrue(NoticeReminder.onHomeWifi(setOf("Home"), "\"Home\""))
        assertFalse(NoticeReminder.onHomeWifi(setOf("Home"), "Cafe"))
        assertFalse(NoticeReminder.onHomeWifi(setOf("Home"), null))
        assertFalse(NoticeReminder.onHomeWifi(emptySet(), "Home"))
        assertTrue(
            NoticeReminder.shouldRepeat(NoticeLines.Kind.WHATSAPP, setOf("Home"), "Home"),
        )
        assertFalse(
            NoticeReminder.shouldRepeat(NoticeLines.Kind.WHATSAPP, setOf("Home"), "Cafe"),
        )
        assertTrue(
            NoticeReminder.shouldRepeat(NoticeLines.Kind.SMS, setOf("Home"), "Home"),
        )
        assertFalse(
            NoticeReminder.shouldRepeat(NoticeLines.Kind.CALL, setOf("Home"), "Home"),
        )
    }

    @Test
    fun noticeKeyChangesWhenTheShownNoticeChanges() {
        assertEquals(
            "WHATSAPP|com.whatsapp|Ada",
            NoticeReminder.noticeKey(NoticeLines.Kind.WHATSAPP, "com.whatsapp", "Ada"),
        )
        assertNull(NoticeReminder.noticeKey(NoticeLines.Kind.CALL, "com.android.dialer", "Ada"))
    }

    @Test
    fun countdownShowsMinutesAndSeconds() {
        assertEquals("4:32", NoticeReminder.countdown(272_000L, 0L))
        assertEquals("0:01", NoticeReminder.countdown(1_000L, 1L))
        assertNull(NoticeReminder.countdown(null, 0L))
        assertNull(NoticeReminder.countdown(1_000L, 1_000L))
    }

    @Test
    fun reminderFollowsTheRingerMode() {
        assertTrue(NoticeReminder.playsSound(RingerSwitch.NORMAL))
        assertTrue(NoticeReminder.vibrates(RingerSwitch.NORMAL))
        assertFalse(NoticeReminder.playsSound(RingerSwitch.VIBRATE))
        assertTrue(NoticeReminder.vibrates(RingerSwitch.VIBRATE))
        assertFalse(NoticeReminder.playsSound(RingerSwitch.SILENT))
        assertFalse(NoticeReminder.vibrates(RingerSwitch.SILENT))
    }
}
