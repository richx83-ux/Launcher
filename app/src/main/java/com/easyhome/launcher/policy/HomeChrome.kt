package com.easyhome.launcher.policy

/** Everyday home hides the status bar. Admin shows it again. The navigation bar stays visible. */
object HomeChrome {
    fun hidesStatusBar(adminUnlocked: Boolean): Boolean = !adminUnlocked

    fun hidesNavigationBar(): Boolean = false

    fun navigationBarTransparent(): Boolean = true

    fun lightNavigationBar(): Boolean = true
}
