package com.easyhome.launcher.policy

/**
 * Small green Wi-Fi symbol only when the radio is on and the phone has joined
 * a Wi-Fi network. Any other case keeps the clear off control.
 */
object WifiLink {
    fun greenSymbol(radioOn: Boolean, joined: Boolean): Boolean = radioOn && joined
}
