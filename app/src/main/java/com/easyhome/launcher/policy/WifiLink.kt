package com.easyhome.launcher.policy

/** The home row is green when the Wi-Fi radio is on, and offline when it is off. */
object WifiLink {
    fun shownOn(radioOn: Boolean): Boolean = radioOn
}
