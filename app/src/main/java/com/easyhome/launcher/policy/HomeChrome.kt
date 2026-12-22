package com.easyhome.launcher.policy

/** Everyday home hides the status bar. Admin shows it again. */
object HomeChrome {
    fun hidesStatusBar(adminUnlocked: Boolean): Boolean = !adminUnlocked

    /** System buttons stay thin, so the home screen hides them and draws its own. */
    fun hidesNavigationBar(): Boolean = true

    fun drawsOwnNavigationButtons(): Boolean = true

    /** Left to right, matching the phone: Back, Home, Recents. */
    val navigationButtons: List<String> = listOf("back", "home", "recents")
}
