package com.easyhome.launcher.policy

/** Everyday home hides the status bar. Admin shows it again. */
object HomeChrome {
    fun hidesStatusBar(adminUnlocked: Boolean): Boolean = !adminUnlocked
}
