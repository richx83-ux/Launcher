package com.easyhome.launcher.policy

/**
 * With WRITE_SECURE_SETTINGS, a press turns Wi-Fi off and then on.
 * Writing the same "on" value again does not restart a radio that is already off.
 */
object WifiCycle {
    const val GAP_MS = 800L

    data class Step(val setting: Int, val command: String)

    fun steps(): List<Step> = listOf(
        Step(setting = 0, command = "disabled"),
        Step(setting = 1, command = "enabled"),
    )
}
