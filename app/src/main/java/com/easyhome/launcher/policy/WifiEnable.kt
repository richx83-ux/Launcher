package com.easyhome.launcher.policy

/**
 * How a press turns Wi-Fi on without a screen.
 * The radio call comes first. The secure setting is only used when that call
 * is refused and this app is allowed to write it. The system panel is last.
 */
object WifiEnable {
    enum class Result { ENABLED, PANEL }

    fun result(radioAccepted: Boolean, secureAllowed: Boolean, secureAccepted: Boolean): Result {
        if (radioAccepted) return Result.ENABLED
        if (secureAllowed && secureAccepted) return Result.ENABLED
        return Result.PANEL
    }
}
