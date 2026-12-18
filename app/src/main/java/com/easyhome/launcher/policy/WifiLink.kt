package com.easyhome.launcher.policy

/**
 * Small green Wi-Fi symbol only when the radio is on and the phone has joined
 * a Wi-Fi network. While the radio is on, every home Wi-Fi control is status:
 * a tap does not change the radio. The yellow control turns Wi-Fi on only when
 * the radio is off.
 */
object WifiLink {
    enum class Tap { IGNORE, TURN_ON }

    fun greenSymbol(radioOn: Boolean, joined: Boolean): Boolean = radioOn && joined

    fun tap(radioOn: Boolean): Tap = if (radioOn) Tap.IGNORE else Tap.TURN_ON
}
