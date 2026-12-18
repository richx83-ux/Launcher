package com.easyhome.launcher.policy

/** Battery percent, and when the home screen should ask for a charger. */
object BatteryLevel {
    const val PLUG_BELOW = 40

    fun percent(level: Int, scale: Int): Int {
        if (level < 0 || scale <= 0) return 0
        return (level * 100 / scale).coerceIn(0, 100)
    }

    /** Under 40% and not already plugged in. */
    fun askToPlugIn(percent: Int, pluggedIn: Boolean): Boolean {
        return percent < PLUG_BELOW && !pluggedIn
    }
}
