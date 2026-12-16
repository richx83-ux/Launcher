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
        val summary = chats.isEmpty() && notices.any { isWhatsAppSummary(it) }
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

    private fun whatsAppName(notice: Posted): String? {
        if (!isWhatsApp(notice.packageName)) return null
        if (notice.groupSummary || isRinging(notice)) return null
        val title = notice.title?.trim().orEmpty()
        if (title.isEmpty() || title.lowercase() in genericTitles) return null
        return title
    }

    private fun isWhatsAppSummary(notice: Posted): Boolean {
        if (!notice.groupSummary || !isWhatsApp(notice.packageName)) return false
        return !isRinging(notice)
    }

    private fun isWhatsApp(packageName: String): Boolean {
        return packageName == WHATSAPP || packageName == WHATSAPP_BUSINESS
    }

    private fun blob(notice: Posted): String {
        return listOfNotNull(notice.title, notice.text).joinToString(" ").lowercase()
    }
}
