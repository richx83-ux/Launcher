package com.easyhome.launcher.policy

/**
 * Which notice the home screen should open.
 * A ringing call comes first, then a missed call, then unread WhatsApp, then unread SMS.
 */
object NoticeLines {
    enum class Kind { CALL, MISSED, WHATSAPP, SMS }

    data class Pick(
        val kind: Kind,
        val packageName: String,
        val name: String?,
        val index: Int,
    )
    const val WHATSAPP = "com.whatsapp"
    const val WHATSAPP_BUSINESS = "com.whatsapp.w4b"
    const val GOOGLE_MESSAGES = "com.google.android.apps.messaging"
    const val SAMSUNG_MESSAGES = "com.samsung.android.messaging"
    const val ANDROID_MMS = "com.android.mms"
    const val ANDROID_MESSAGING = "com.android.messaging"

    private val genericTitles = setOf(
        "incoming call",
        "incoming voice call",
        "incoming video call",
        "phone",
        "call",
        "whatsapp",
        "whatsapp business",
        "messages",
        "message",
        "sms",
        "mms",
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

    /** The one notice a tap should open. Nothing when the shade has neither. */
    fun pick(notices: List<Posted>): Pick? {
        val callAt = notices.indexOfFirst { isRinging(it) }
        if (callAt >= 0) {
            val notice = notices[callAt]
            return Pick(Kind.CALL, notice.packageName, callerName(notice), callAt)
        }
        val missedAt = notices.indexOfFirst { isMissedCall(it) }
        if (missedAt >= 0) {
            val notice = notices[missedAt]
            return Pick(Kind.MISSED, notice.packageName, callerName(notice), missedAt)
        }
        val named = notices.indexOfFirst { whatsAppName(it) != null }
        if (named >= 0) {
            val notice = notices[named]
            return Pick(Kind.WHATSAPP, notice.packageName, whatsAppName(notice), named)
        }
        val unread = notices.indexOfFirst { isUnreadWhatsApp(it) }
        if (unread >= 0) {
            return Pick(Kind.WHATSAPP, notices[unread].packageName, null, unread)
        }
        val smsNamed = notices.indexOfFirst { smsName(it) != null }
        if (smsNamed >= 0) {
            val notice = notices[smsNamed]
            return Pick(Kind.SMS, notice.packageName, smsName(notice), smsNamed)
        }
        val sms = notices.indexOfFirst { isUnreadSms(it) }
        if (sms >= 0) {
            return Pick(Kind.SMS, notices[sms].packageName, null, sms)
        }
        return null
    }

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

    private fun isMissedCall(notice: Posted): Boolean {
        if (notice.groupSummary || isRinging(notice)) return false
        if (notice.category == "msg" || notice.category == "message") return false
        if (notice.category == "missed_call") return true
        val blob = blob(notice)
        return "missed" in blob && "call" in blob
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
        if (!isWhatsApp(notice.packageName) || isRinging(notice) || isMissedCall(notice)) return false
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

    private fun isUnreadSms(notice: Posted): Boolean {
        if (!isSms(notice.packageName) || isRinging(notice) || isMissedCall(notice)) return false
        if (notice.category == "msg" || notice.category == "message") return true
        if (notice.groupSummary || notice.count > 0) return true
        return personNames(notice).isNotEmpty() || !notice.text.isNullOrBlank()
    }

    private fun smsName(notice: Posted): String? {
        if (!isUnreadSms(notice)) return null
        val names = personNames(notice)
        if (names.size == 1) return names[0]
        return null
    }

    private fun isWhatsApp(packageName: String): Boolean {
        return packageName == WHATSAPP || packageName == WHATSAPP_BUSINESS
    }

    private fun isSms(packageName: String): Boolean {
        return packageName == GOOGLE_MESSAGES ||
            packageName == SAMSUNG_MESSAGES ||
            packageName == ANDROID_MMS ||
            packageName == ANDROID_MESSAGING
    }

    private fun blob(notice: Posted): String {
        return listOfNotNull(notice.title, notice.text).joinToString(" ").lowercase()
    }
}
