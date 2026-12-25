package com.easyhome.launcher.policy

import java.util.Locale

/**
 * Repeats the unread reminder for a notice Easy Home already shows.
 * A missed call, unread WhatsApp, or unread SMS counts. A ringing call does not.
 */
object NoticeReminder {
    const val DEFAULT_MINUTES = 5
    val CHOICES = listOf(1, 2, 5, 10, 15, 30)

    fun minutes(saved: Int): Int {
        return if (saved in CHOICES) saved else DEFAULT_MINUTES
    }

    fun intervalMs(minutes: Int): Long = minutes(minutes) * 60_000L

    fun unreadShown(kind: NoticeLines.Kind?): Boolean {
        return kind == NoticeLines.Kind.MISSED ||
            kind == NoticeLines.Kind.WHATSAPP ||
            kind == NoticeLines.Kind.SMS
    }

    /** Joined to a saved home Wi-Fi. In range but not joined does not count. */
    fun onHomeWifi(saved: Set<String>, connected: String?): Boolean {
        val homes = saved.mapNotNull(HomeWifi::normalize).toSet()
        if (homes.isEmpty()) return false
        val joined = HomeWifi.normalize(connected) ?: return false
        return joined in homes
    }

    fun shouldRepeat(kind: NoticeLines.Kind?, saved: Set<String>, connected: String?): Boolean {
        return unreadShown(kind) && onHomeWifi(saved, connected)
    }

    fun noticeKey(kind: NoticeLines.Kind?, packageName: String?, name: String?): String? {
        if (!unreadShown(kind) || packageName.isNullOrBlank()) return null
        return listOf(kind!!.name, packageName, name.orEmpty()).joinToString("|")
    }

    /**
     * Minutes and seconds until the next reminder sound, such as 4:32.
     * Nothing when the reminder is not running or the time has passed.
     */
    fun countdown(nextAtMs: Long?, nowMs: Long): String? {
        if (nextAtMs == null || nowMs >= nextAtMs) return null
        val seconds = (nextAtMs - nowMs + 999L) / 1000L
        val minutes = seconds / 60L
        val secs = seconds % 60L
        return String.format(Locale.US, "%d:%02d", minutes, secs)
    }

    /** Normal ringer plays the notification sound. Vibrate, silent, and Sound off do not. */
    fun playsSound(ringerMode: Int): Boolean = ringerMode == RingerSwitch.NORMAL

    /** Normal and vibrate ringer both buzz. Silent and Sound off stay still. */
    fun vibrates(ringerMode: Int): Boolean {
        return ringerMode == RingerSwitch.NORMAL || ringerMode == RingerSwitch.VIBRATE
    }
}
