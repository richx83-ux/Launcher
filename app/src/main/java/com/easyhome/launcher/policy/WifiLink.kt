package com.easyhome.launcher.policy

/**
 * Small green Wi-Fi symbol only when the radio is on and the phone has joined
 * a Wi-Fi network. That symbol is status: a tap does not change the radio.
 * The yellow control turns Wi-Fi on when the radio is off, and still turns it
 * off when the radio is on but not joined.
 */
object WifiLink {
    enum class Tap { IGNORE, TURN_ON, TURN_OFF }

    fun greenSymbol(radioOn: Boolean, joined: Boolean): Boolean = radioOn && joined

    fun tap(onGreenSymbol: Boolean, radioOn: Boolean): Tap {
        if (onGreenSymbol) return Tap.IGNORE
        return if (radioOn) Tap.TURN_OFF else Tap.TURN_ON
    }
}
