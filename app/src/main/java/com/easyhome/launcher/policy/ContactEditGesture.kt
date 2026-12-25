package com.easyhome.launcher.policy

/**
 * Five taps on the same contact open the phone contact editor.
 * Taps that are too far apart, or on another contact, start again at one.
 */
object ContactEditGesture {
    const val TAPS = 5
    const val GAP_MS = 5_000L

    fun nextCount(previous: Int, sameContact: Boolean, sinceLastMs: Long): Int {
        if (!sameContact || previous <= 0 || sinceLastMs > GAP_MS) return 1
        return previous + 1
    }

    fun ready(count: Int): Boolean = count >= TAPS
}
