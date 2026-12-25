package com.easyhome.launcher.policy

/**
 * Home icons are full height unless this says otherwise.
 * Google Messages and WhatsApp chat shortcuts start at half height.
 * A saved choice wins over that default. Sound off is not an icon here.
 */
object TileHeight {
    const val GOOGLE_MESSAGES = "com.google.android.apps.messaging"
    const val WHATSAPP_CHAT_PREFIX = "sc:com.whatsapp"

    fun defaultsToHalf(key: String, packageName: String?): Boolean {
        if (key.startsWith(WHATSAPP_CHAT_PREFIX)) return true
        if (packageName == GOOGLE_MESSAGES) return true
        if (key == "pkg:$GOOGLE_MESSAGES") return true
        return false
    }

    fun isHalf(
        key: String,
        packageName: String?,
        forcedHalf: Set<String>,
        forcedFull: Set<String>,
    ): Boolean {
        if (key in forcedFull) return false
        if (key in forcedHalf) return true
        return defaultsToHalf(key, packageName)
    }
}
