package com.easyhome.launcher.policy

/**
 * The phone is flat when the face axis is near +10 or near -10
 * and the other axes stay near 0. Readings are m/s².
 */
object FlatScreen {
    const val FACE_MIN = 8.5f
    const val FACE_MAX = 11.5f
    const val OTHER_MAX = 2.0f
    const val HOLD_MS = 60_000L

    fun isFlat(x: Float, y: Float, z: Float): Boolean {
        val face = kotlin.math.abs(z)
        return face >= FACE_MIN &&
            face <= FACE_MAX &&
            kotlin.math.abs(x) <= OTHER_MAX &&
            kotlin.math.abs(y) <= OTHER_MAX
    }

    fun due(flatSinceElapsed: Long?, nowElapsed: Long): Boolean {
        if (flatSinceElapsed == null) return false
        return nowElapsed - flatSinceElapsed >= HOLD_MS
    }
}
