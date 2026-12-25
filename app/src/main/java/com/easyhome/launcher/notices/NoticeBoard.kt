package com.easyhome.launcher.notices

import android.app.PendingIntent
import com.easyhome.launcher.policy.NoticeLines
import java.util.concurrent.CopyOnWriteArrayList

/** Latest call or WhatsApp notice for the home screen, and how to open it. */
object NoticeBoard {
    data class Incoming(
        val posted: NoticeLines.Posted,
        val content: PendingIntent? = null,
        val fullScreen: PendingIntent? = null,
    )

    data class Spotlight(
        val kind: NoticeLines.Kind,
        val packageName: String,
        val name: String?,
        val content: PendingIntent?,
        val fullScreen: PendingIntent?,
    )

    private val listeners = CopyOnWriteArrayList<(NoticeLines.Feed) -> Unit>()

    @Volatile
    var feed: NoticeLines.Feed = NoticeLines.Feed(
        ringing = false,
        ringingName = null,
        whatsAppNames = emptyList(),
        whatsAppSummary = false,
    )
        private set

    @Volatile
    var spotlight: Spotlight? = null
        private set

    fun replace(incoming: List<Incoming>) {
        val posted = incoming.map { it.posted }
        val next = NoticeLines.from(posted)
        val chosen = NoticeLines.pick(posted)
        spotlight = chosen?.let { pick ->
            val source = incoming.getOrNull(pick.index)
            Spotlight(
                kind = pick.kind,
                packageName = pick.packageName,
                name = pick.name,
                content = source?.content,
                fullScreen = source?.fullScreen,
            )
        }
        feed = next
        listeners.forEach { it(next) }
        reminderSync?.invoke()
    }

    @Volatile
    var reminderSync: (() -> Unit)? = null

    fun watch(listener: (NoticeLines.Feed) -> Unit): () -> Unit {
        listeners.add(listener)
        listener(feed)
        return { listeners.remove(listener) }
    }
}
