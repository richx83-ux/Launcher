package com.easyhome.launcher.apps

import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import com.easyhome.launcher.policy.RingerSwitch

/** Plays the phone notification sound once. Silent and Sound off stay quiet. */
object NoticeReminderSound {
    fun play(context: Context) {
        if (RingerControl(context).mode() != RingerSwitch.NORMAL) return
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION) ?: return
        try {
            val tone = RingtoneManager.getRingtone(context.applicationContext, uri) ?: return
            tone.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            tone.play()
        } catch (_: RuntimeException) {
            // This phone refused the notification sound.
        }
    }
}
