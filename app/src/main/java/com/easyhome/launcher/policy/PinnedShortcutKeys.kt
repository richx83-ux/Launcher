package com.easyhome.launcher.policy

import java.security.MessageDigest

/**
 * Keys for shortcuts another app asked this launcher to pin, such as a WhatsApp chat.
 * They are separate from the WhatsApp app icon. The old `whatsapp_chat` tile is not used.
 */
object PinnedShortcutKeys {
    const val PREFIX = "sc:"

    fun isShortcut(key: String): Boolean = key.startsWith(PREFIX)

    fun key(packageName: String, shortcutId: String): String {
        return PREFIX + encode(packageName) + ":" + encode(shortcutId)
    }

    fun legacyKey(label: String, intentUri: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest((label.trim() + "\n" + intentUri).toByteArray(Charsets.UTF_8))
        val hex = digest.take(12).joinToString("") { "%02x".format(it.toInt() and 0xff) }
        return PREFIX + "legacy:" + hex
    }

    /**
     * Puts [key] on the home list when the page is not already full.
     * A full page keeps the shortcut stored elsewhere so Admin can pin it later.
     */
    fun place(current: List<String>, key: String): List<String> {
        if (key in current || HomePins.appCount(current) >= HomePins.MAX_HOME_ICONS) return current
        return current + key
    }

    private fun encode(value: String): String {
        val bytes = value.toByteArray(Charsets.UTF_8)
        return buildString(bytes.size) {
            for (byte in bytes) {
                val b = byte.toInt() and 0xff
                val ch = b.toChar()
                if (ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch == '.' || ch == '_' || ch == '-') {
                    append(ch)
                } else {
                    append('%')
                    append("%02X".format(b))
                }
            }
        }
    }
}
