package com.easyhome.launcher.apps

import android.content.Context
import android.media.AudioManager
import com.easyhome.launcher.policy.RingerSwitch

/**
 * Switches the ringer between silent and normal. This does not open the
 * volume panel and does not change any stream volume, including media.
 */
class RingerControl(context: Context) {
    private val audio = context.applicationContext.getSystemService(AudioManager::class.java)

    fun mode(): Int {
        return try {
            audio?.ringerMode ?: RingerSwitch.NORMAL
        } catch (e: RuntimeException) {
            RingerSwitch.NORMAL
        }
    }

    fun toggle() {
        setMode(RingerSwitch.next(mode()))
    }

    fun setMode(mode: Int) {
        val am = audio ?: return
        try {
            am.ringerMode = mode
        } catch (e: SecurityException) {
            // This phone refused the ringer change.
        } catch (e: RuntimeException) {
            // This phone rejected the ringer change.
        }
    }
}
