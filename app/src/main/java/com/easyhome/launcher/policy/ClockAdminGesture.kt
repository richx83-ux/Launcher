package com.easyhome.launcher.policy

/**
 * Five taps on the clock open the admin code screen.
 * Taps that are too far apart start again at one.
 */
object ClockAdminGesture {
    const val TAPS = 5
    const val GAP_MS = 2_500L

    fun nextCount(previous: Int, sinceLastMs: Long): Int {
        if (previous <= 0 || sinceLastMs > GAP_MS) return 1
        return previous + 1
    }

    fun ready(count: Int): Boolean = count >= TAPS
}
