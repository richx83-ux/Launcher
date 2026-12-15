package com.easyhome.launcher.policy

import java.util.Calendar
import java.util.Locale

/**
 * One line under the clock: weekday, ordinal day, month.
 * Example: Tuesday 15th December.
 */
object HomeDateLine {
    fun format(calendar: Calendar, locale: Locale = Locale.getDefault()): String {
        val dayName = calendar.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.LONG, locale).orEmpty()
        val month = calendar.getDisplayName(Calendar.MONTH, Calendar.LONG, locale).orEmpty()
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return "$dayName ${ordinal(day)} $month"
    }

    fun ordinal(day: Int): String {
        val suffix = if (day % 100 in 11..13) {
            "th"
        } else {
            when (day % 10) {
                1 -> "st"
                2 -> "nd"
                3 -> "rd"
                else -> "th"
            }
        }
        return "$day$suffix"
    }
}
