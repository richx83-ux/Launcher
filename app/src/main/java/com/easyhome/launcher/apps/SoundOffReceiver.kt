package com.easyhome.launcher.apps

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.easyhome.launcher.policy.RingerSwitch
import com.easyhome.launcher.policy.SoundOffDuration

/**
 * Restores normal ringer mode when a timed Sound off ends.
 * A tap that already turned sound on clears the schedule, so a late alarm does nothing.
 */
class SoundOffReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION) return
        val schedule = SoundOffSchedule(context)
        val ends = schedule.endsAt() ?: return
        if (!SoundOffDuration.due(ends, System.currentTimeMillis())) return
        RingerControl(context).setMode(RingerSwitch.NORMAL)
        schedule.clear()
    }

    companion object {
        const val ACTION = "com.easyhome.launcher.SOUND_OFF_ENDED"
    }
}
