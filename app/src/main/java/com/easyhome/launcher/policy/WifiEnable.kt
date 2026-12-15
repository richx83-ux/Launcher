package com.easyhome.launcher.policy

/**
 * How a press turns Wi-Fi on.
 * If [secureAllowed] is true, the system panel is never used, even when the
 * writes fail. The radio call is only for phones that have not granted
 * WRITE_SECURE_SETTINGS. On a Pixel that call opens the Wi-Fi panel itself.
 */
object WifiEnable {
    enum class Result { ENABLED, PANEL }

    fun result(secureAllowed: Boolean, radioAccepted: Boolean): Result {
        if (secureAllowed || radioAccepted) return Result.ENABLED
        return Result.PANEL
    }
}
