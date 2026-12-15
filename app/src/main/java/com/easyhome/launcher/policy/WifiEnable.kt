package com.easyhome.launcher.policy

/**
 * The home Wi-Fi row is a toggle.
 *
 * With WRITE_SECURE_SETTINGS the press sets the radio to the wanted state
 * and leaves the screen alone when that state sticks. If the radio does not
 * match, the system Wi-Fi panel is opened so the person can flip it.
 * Without the grant, the panel is opened straight away.
 */
object WifiEnable {
    /** How long to wait before deciding the silent change did not stick. */
    const val SETTLE_MS = 700L

    enum class Result { SILENT, PANEL }

    fun setting(on: Boolean): Int = if (on) 1 else 0

    fun command(on: Boolean): String = if (on) "enabled" else "disabled"

    fun result(secureAllowed: Boolean, wantedOn: Boolean, radioNow: Boolean): Result {
        if (secureAllowed && radioNow == wantedOn) return Result.SILENT
        return Result.PANEL
    }
}
