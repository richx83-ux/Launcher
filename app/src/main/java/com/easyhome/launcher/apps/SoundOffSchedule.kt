package com.easyhome.launcher.apps

import android.content.Context

/** When a timed Sound off should end. Empty means it stays silent until tapped. */
class SoundOffSchedule(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun endsAt(): Long? {
        if (!prefs.contains(ENDS_AT)) return null
        return prefs.getLong(ENDS_AT, 0L)
    }

    fun save(endsAtMs: Long) {
        prefs.edit().putLong(ENDS_AT, endsAtMs).apply()
    }

    fun clear() {
        prefs.edit().remove(ENDS_AT).apply()
    }

    private companion object {
        const val PREFS = "sound_off"
        const val ENDS_AT = "ends_at"
    }
}
