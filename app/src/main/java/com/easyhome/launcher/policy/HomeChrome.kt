package com.easyhome.launcher.policy

/** Everyday home hides the status bar. Admin shows it again. Home hides the navigation bar. */
object HomeChrome {
    fun hidesStatusBar(adminUnlocked: Boolean): Boolean = !adminUnlocked

    fun hidesNavigationBar(): Boolean = true
}
