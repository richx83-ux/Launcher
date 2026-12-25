package com.easyhome.launcher.apps

import android.content.Context
import android.media.AudioManager
import com.easyhome.launcher.policy.FullVolume

/** Puts media, ring, alarm, and call volume back to maximum. No volume panel. */
class VolumeKeeper(context: Context) {
    private val app = context.applicationContext
    private val audio = app.getSystemService(AudioManager::class.java)

    fun raiseIfLow() {
        val reset = LauncherOptionsStore(app).resetVolumeToMax()
        if (!reset) return
        val am = audio ?: return
        val leaveRingAlone = try {
            am.ringerMode == AudioManager.RINGER_MODE_SILENT
        } catch (e: RuntimeException) {
            false
        }
        for (stream in FullVolume.streamsToRaise(leaveRingAlone, resetToMax = true)) {
            val max = streamMax(am, stream)
            val current = streamNow(am, stream)
            val next = FullVolume.level(current, max)
            if (next == current) continue
            try {
                am.setStreamVolume(stream, next, 0)
            } catch (e: SecurityException) {
                // This stream cannot be changed right now.
            } catch (e: RuntimeException) {
                // This phone rejected the stream.
            }
        }
    }

    private fun streamMax(am: AudioManager, stream: Int): Int {
        return try {
            am.getStreamMaxVolume(stream)
        } catch (e: RuntimeException) {
            0
        }
    }

    private fun streamNow(am: AudioManager, stream: Int): Int {
        return try {
            am.getStreamVolume(stream)
        } catch (e: RuntimeException) {
            0
        }
    }
}
