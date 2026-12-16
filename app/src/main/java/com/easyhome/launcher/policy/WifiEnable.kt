package com.easyhome.launcher.policy

/**
 * The home Wi-Fi control only turns the radio on. It never opens a settings screen.
 *
 * The radio is [android.net.wifi.WifiManager.isWifiEnabled]. Settings.Global
 * wifi_on is not the state: on a Galaxy A23 it can read 0 while Wi-Fi is connected.
 *
 * `cmd wifi` changes the radio for the shell user and fails for this app's uid.
 * [android.net.wifi.WifiManager.setWifiEnabled] is the call an app process can
 * make, and only while the app targets [MAX_TARGET_SDK] or lower.
 */
object WifiEnable {
    const val MAX_TARGET_SDK = 28
    const val SETTLE_MS = 2_000L
    const val POLL_MS = 200L

    enum class Result { ON, OFF, FAILED }

    fun result(wantedOn: Boolean, radioNow: Boolean): Result {
        if (radioNow != wantedOn) return Result.FAILED
        return if (wantedOn) Result.ON else Result.OFF
    }
}
