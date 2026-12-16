package com.easyhome.launcher.policy

/**
 * Media, ring, alarm, and call stay at the top of their scales.
 * The numbers are the platform stream ids.
 */
object FullVolume {
    /** System broadcast. Hidden from the public SDK, sent on every volume change. */
    const val CHANGED_ACTION = "android.media.VOLUME_CHANGED_ACTION"

    const val CALL = 0
    const val RING = 2
    const val MEDIA = 3
    const val ALARM = 4

    val streams: IntArray = intArrayOf(MEDIA, RING, ALARM, CALL)

    /** The level to write. Already-max stays put so a listener does not loop. */
    fun level(current: Int, max: Int): Int {
        if (max <= 0 || current >= max) return current
        return max
    }
}
