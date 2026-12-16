package com.easyhome.launcher.policy

/** End-user home hides the status bar. Admin shows it so the shade can open. */
object HomeChrome {
    fun hidesStatusBar(adminUnlocked: Boolean): Boolean = !adminUnlocked
}
