package com.easyhome.launcher.policy

/**
 * What the home screen says under the clock.
 * A ringing call comes first. Unread WhatsApp is the other line.
 */
object NoticeLines {
    const val WHATSAPP = "com.whatsapp"
    const val WHATSAPP_BUSINESS = "com.whatsapp.w4b"

    private val genericTitles = setOf(
        "incoming call",
        "incoming voice call",
        "incoming video call",
        "phone",
        "call",
        "whatsapp",
        "whatsapp business",
    )

    data class Posted(
        val packageName: String,
        val category: String?,
        val title: String?,
        val text: String?,
        val groupSummary: Boolean,
        val callStyle: Boolean,
        val conversationTitle: String? = null,
        val senders: List<String> = emptyList(),
        val channelId: String? = null,
        val ongoing: Boolean = false,
        val count: Int = 0,
    )

    data class Feed(
        val ringing: Boolean,
        val ringingName: String?,
        val whatsAppNames: List<String>,
        val whatsAppSummary: Boolean,
    )

    fun from(notices: List<Posted>): Feed {
        val ringing = notices.firstOrNull { isRinging(it) }
        val chats = notices.mapNotNull { whatsAppName(it) }.distinct()
        val summary = chats.isEmpty() && notices.any { isUnreadWhatsApp(it) }
        return Feed(
            ringing = ringing != null,
            ringingName = ringing?.let { callerName(it) },
            whatsAppNames = chats,
            whatsAppSummary = summary,
        )
    }

    private fun isRinging(notice: Posted): Boolean {
        if (notice.groupSummary) return false
        val blob = blob(notice)
        if ("missed" in blob) return false
        if (notice.callStyle || notice.category == "call") return true
        if ("incoming" in blob && "call" in blob) return true
        return false
    }

    private fun callerName(notice: Posted): String? {
        val title = notice.title?.trim().orEmpty()
        if (title.isNotEmpty() && title.lowercase() !in genericTitles) return title
        return null
    }

    /**
     * A WhatsApp chat that should show under the clock. Category msg, an
     * individual-chat channel, an ongoing flag, a group summary, and a message
     * count must not hide it. A call is not a chat.
     */
    private fun isUnreadWhatsApp(notice: Posted): Boolean {
        if (!isWhatsApp(notice.packageName) || isRinging(notice)) return false
        if (notice.category == "msg" || notice.category == "message") return true
        if (notice.groupSummary || notice.ongoing || notice.count > 0) return true
        if (notice.channelId?.contains("chat") == true) return true
        return personNames(notice).isNotEmpty()
    }

    private fun whatsAppName(notice: Posted): String? {
        if (!isUnreadWhatsApp(notice)) return null
        val names = personNames(notice)
        if (names.size == 1) return names[0]
        return null
    }

    private fun personNames(notice: Posted): List<String> {
        val raw = ArrayList<String>(2 + notice.senders.size)
        notice.conversationTitle?.let { raw += it }
        notice.title?.let { raw += it }
        raw += notice.senders
        return raw.map { it.trim() }.filter { it.isNotEmpty() && !isGeneric(it) }.distinct()
    }

    private fun isGeneric(title: String): Boolean {
        val name = title.lowercase()
        return name in genericTitles || name == "you" || name == "me"
    }

    private fun isWhatsApp(packageName: String): Boolean {
        return packageName == WHATSAPP || packageName == WHATSAPP_BUSINESS
    }

    private fun blob(notice: Posted): String {
        return listOfNotNull(notice.title, notice.text).joinToString(" ").lowercase()
    }
}
