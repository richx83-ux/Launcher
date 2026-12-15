package com.easyhome.launcher.apps

import android.content.Context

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

    /** False keeps every home icon large. True draws contact shortcuts two on a row. */
    fun smallContactIcons(): Boolean = prefs.getString(ICON_SIZE, SIZE_NORMAL) == SIZE_SMALL

    fun setSmallContactIcons(small: Boolean) {
        prefs.edit().putString(ICON_SIZE, if (small) SIZE_SMALL else SIZE_NORMAL).apply()
    }

    private companion object {
        const val PREFS = "launcher_options"
        const val SHOW_SWITCH = "show_switch_launcher"
        const val ICON_SIZE = "icon_size"
        const val SIZE_NORMAL = "normal"
        const val SIZE_SMALL = "small"
    }
}
