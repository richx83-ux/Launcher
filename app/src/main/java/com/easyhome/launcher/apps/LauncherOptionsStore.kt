package com.easyhome.launcher.apps

import android.content.Context
import com.easyhome.launcher.policy.NoticeReminder

/**
 * Admin choices that change the home screen. The switch-launcher button stays
 * off until someone turns it on, so the everyday screen stays a clock and icons.
 */
class LauncherOptionsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun showSwitchLauncher(): Boolean = prefs.getBoolean(SHOW_SWITCH, false)

    fun setShowSwitchLauncher(show: Boolean) {
        prefs.edit().putBoolean(SHOW_SWITCH, show).apply()
    }

    /** On until an admin turns it off, so existing phones keep full volume. */
    fun resetVolumeToMax(): Boolean = prefs.getBoolean(RESET_VOLUME, true)

    fun setResetVolumeToMax(reset: Boolean) {
        prefs.edit().putBoolean(RESET_VOLUME, reset).apply()
    }

    fun noticeReminderMinutes(): Int {
        return NoticeReminder.minutes(prefs.getInt(NOTICE_REMINDER, NoticeReminder.DEFAULT_MINUTES))
    }

    fun setNoticeReminderMinutes(minutes: Int) {
        prefs.edit().putInt(NOTICE_REMINDER, NoticeReminder.minutes(minutes)).apply()
    }

    private companion object {
        const val PREFS = "launcher_options"
        const val SHOW_SWITCH = "show_switch_launcher"
        const val RESET_VOLUME = "reset_volume_to_max"
        const val NOTICE_REMINDER = "notice_reminder_minutes"
    }
}
