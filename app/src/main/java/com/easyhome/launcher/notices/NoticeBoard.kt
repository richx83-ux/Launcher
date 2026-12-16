package com.easyhome.launcher.notices

import com.easyhome.launcher.policy.NoticeLines
import java.util.concurrent.CopyOnWriteArrayList

/** Latest call and WhatsApp lines for the home screen. */
object NoticeBoard {
    private val listeners = CopyOnWriteArrayList<(NoticeLines.Feed) -> Unit>()

    @Volatile
    var feed: NoticeLines.Feed = NoticeLines.Feed(
        ringing = false,
        ringingName = null,
        whatsAppNames = emptyList(),
        whatsAppSummary = false,
    )
        private set

    fun replace(notices: List<NoticeLines.Posted>) {
        val next = NoticeLines.from(notices)
        feed = next
        listeners.forEach { it(next) }
    }

    fun watch(listener: (NoticeLines.Feed) -> Unit): () -> Unit {
        listeners.add(listener)
        listener(feed)
        return { listeners.remove(listener) }
    }
}
