package com.easyhome.launcher.policy

/** End-user home hides the status bar and closes the shade. Admin leaves both alone. */
object HomeChrome {
    fun hidesStatusBar(adminUnlocked: Boolean): Boolean = !adminUnlocked

    fun collapseShade(adminUnlocked: Boolean): Boolean = !adminUnlocked
}
