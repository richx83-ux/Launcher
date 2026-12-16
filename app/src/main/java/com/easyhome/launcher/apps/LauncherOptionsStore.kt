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

    /** On until an admin turns it off, so existing phones keep full volume. */
    fun resetVolumeToMax(): Boolean = prefs.getBoolean(RESET_VOLUME, true)

    fun setResetVolumeToMax(reset: Boolean) {
        prefs.edit().putBoolean(RESET_VOLUME, reset).apply()
    }

    private companion object {
        const val PREFS = "launcher_options"
        const val SHOW_SWITCH = "show_switch_launcher"
        const val RESET_VOLUME = "reset_volume_to_max"
    }
}
