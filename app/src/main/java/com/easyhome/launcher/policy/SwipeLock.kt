package com.easyhome.launcher.policy

/**
 * A swipe-only lock screen can be dismissed so the home screen is visible
 * when the display turns on. A PIN, pattern, or password is left in place.
 */
object SwipeLock {
    fun dismissSwipe(keyguardSecure: Boolean): Boolean = !keyguardSecure
}
