package com.easyhome.launcher.apps

/**
 * Admin stays unlocked until [leave], or until the process ends.
 * The number is hardcoded for this version.
 */
object AdminSession {
    const val PIN = "1234"
    const val HOLD_MS = 5_000L

    var unlocked: Boolean = false
        private set

    fun check(entry: String): Boolean = entry.trim() == PIN

    fun unlock() {
        unlocked = true
    }

    fun leave() {
        unlocked = false
    }
}
