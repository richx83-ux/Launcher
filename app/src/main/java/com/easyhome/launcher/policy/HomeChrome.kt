package com.easyhome.launcher.policy

/** Everyday home hides the status bar. Admin shows it again. The navigation bar stays visible. */
object HomeChrome {
    fun hidesStatusBar(adminUnlocked: Boolean): Boolean = !adminUnlocked

    fun hidesNavigationBar(): Boolean = false

    /** Light backing behind the buttons. The photo still shows through. */
    const val NAV_BACKING_ALPHA = 0xCC

    fun navigationBarTransparent(): Boolean = false

    fun navigationBarLightBacking(): Boolean = true

    fun lightNavigationBar(): Boolean = true
}
