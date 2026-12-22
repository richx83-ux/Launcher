package com.easyhome.launcher.policy

/** What the expanded contact row can open. */
object ContactActions {
    const val WHATSAPP_PROFILE = "vnd.android.cursor.item/vnd.com.whatsapp.profile"
    const val WHATSAPP_VOICE = "vnd.android.cursor.item/vnd.com.whatsapp.voip.call"
    const val WHATSAPP_BUSINESS_PROFILE = "vnd.android.cursor.item/vnd.com.whatsapp.w4b.profile"
    const val WHATSAPP_BUSINESS_VOICE = "vnd.android.cursor.item/vnd.com.whatsapp.w4b.voip.call"

    fun digits(number: String): String = number.filter { it.isDigit() }

    fun whatsAppChatUrl(digits: String): String = "https://api.whatsapp.com/send?phone=$digits"

    fun smsUri(number: String): String = "smsto:${number.trim()}"

    fun voiceMime(whatsAppPackage: String): String {
        return if (whatsAppPackage == "com.whatsapp.w4b") WHATSAPP_BUSINESS_VOICE else WHATSAPP_VOICE
    }

    fun profileMime(whatsAppPackage: String): String {
        return if (whatsAppPackage == "com.whatsapp.w4b") WHATSAPP_BUSINESS_PROFILE else WHATSAPP_PROFILE
    }
}
