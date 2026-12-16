package com.easyhome.launcher.policy

/**
 * How long Sound off stays silent. Until-off has no end time.
 * A timed choice is an absolute clock time so it can finish in the background.
 */
object SoundOffDuration {
    enum class Choice {
        HOUR,
        HOURS_3,
        HOURS_8,
        UNTIL_OFF,
    }

    const val HOUR_MS = 60L * 60L * 1000L
    const val HOURS_3_MS = 3L * HOUR_MS
    const val HOURS_8_MS = 8L * HOUR_MS

    fun endsAt(choice: Choice, nowMs: Long): Long? {
        return when (choice) {
            Choice.HOUR -> nowMs + HOUR_MS
            Choice.HOURS_3 -> nowMs + HOURS_3_MS
            Choice.HOURS_8 -> nowMs + HOURS_8_MS
            Choice.UNTIL_OFF -> null
        }
    }

    fun due(endsAtMs: Long?, nowMs: Long): Boolean {
        return endsAtMs != null && nowMs >= endsAtMs
    }
}
