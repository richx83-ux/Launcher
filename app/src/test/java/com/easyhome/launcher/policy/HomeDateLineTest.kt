package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class HomeDateLineTest {
    @Test
    fun tuesdayTheFifteenthIsOneLine() {
        val calendar = Calendar.getInstance(Locale.UK)
        calendar.set(2026, Calendar.DECEMBER, 15, 9, 0, 0)
        assertEquals("Tuesday 15th December", HomeDateLine.format(calendar, Locale.UK))
    }

    @Test
    fun ordinalsCoverFirstSecondThirdAndTeens() {
        assertEquals("1st", HomeDateLine.ordinal(1))
        assertEquals("2nd", HomeDateLine.ordinal(2))
        assertEquals("3rd", HomeDateLine.ordinal(3))
        assertEquals("4th", HomeDateLine.ordinal(4))
        assertEquals("11th", HomeDateLine.ordinal(11))
        assertEquals("12th", HomeDateLine.ordinal(12))
        assertEquals("13th", HomeDateLine.ordinal(13))
        assertEquals("21st", HomeDateLine.ordinal(21))
        assertEquals("22nd", HomeDateLine.ordinal(22))
        assertEquals("23rd", HomeDateLine.ordinal(23))
        assertEquals("31st", HomeDateLine.ordinal(31))
    }
}
