package com.easyhome.launcher.policy

/** Green only when the Wi-Fi radio is on and the phone has joined a network. */
object WifiLink {
    fun connected(radioOn: Boolean, joined: Boolean): Boolean = radioOn && joined
}
