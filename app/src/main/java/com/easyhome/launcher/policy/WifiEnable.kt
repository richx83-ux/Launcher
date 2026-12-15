package com.easyhome.launcher.policy

/**
 * The home Wi-Fi row is a toggle. It never opens a settings screen.
 *
 * With WRITE_SECURE_SETTINGS the press writes WIFI_ON and runs
 * `cmd wifi set-wifi-enabled`. Success is the radio matching the wanted
 * state. Anything else, including a missing grant, is a failure toast.
 */
object WifiEnable {
    /** How long to wait before deciding the silent change did not stick. */
    const val SETTLE_MS = 700L

    enum class Result { ON, OFF, FAILED }

    fun setting(on: Boolean): Int = if (on) 1 else 0

    fun command(on: Boolean): String = if (on) "enabled" else "disabled"

    fun result(secureAllowed: Boolean, wantedOn: Boolean, radioNow: Boolean): Result {
        if (secureAllowed && radioNow == wantedOn) {
            return if (wantedOn) Result.ON else Result.OFF
        }
        return Result.FAILED
    }
}
