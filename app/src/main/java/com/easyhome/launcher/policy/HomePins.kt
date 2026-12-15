package com.easyhome.launcher.policy

/**
 * Which icons fit on the end-user home screen.
 * At most [MAX_HOME_ICONS]. A stored list, including an empty one, replaces the defaults.
 *
 * A layout saved before WhatsApp chat existed leaves [LauncherPolicy.SHORTCUT_CHAT] out
 * and then ignores newer defaults. [insertWhatsAppChat] puts that icon back, directly
 * after the WhatsApp app, whenever WhatsApp is installed. If the page is already full,
 * the last icon that is not Phone, Contacts, WhatsApp, or Chat is dropped.
 */
object HomePins {
    const val MAX_HOME_ICONS = 12

    fun displayKeys(stored: List<String>?, defaults: List<String>): List<String> {
        val source = stored ?: defaults
        return source.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(MAX_HOME_ICONS)
    }

    fun insertWhatsAppChat(keys: List<String>, whatsAppInstalled: Boolean): List<String> {
        if (!whatsAppInstalled || LauncherPolicy.SHORTCUT_CHAT in keys) return keys
        val next = keys.toMutableList()
        val whatsApp = next.indexOf("whatsapp")
        next.add(if (whatsApp >= 0) whatsApp + 1 else 0, LauncherPolicy.SHORTCUT_CHAT)
        val keep = setOf("phone", "contacts", "whatsapp", LauncherPolicy.SHORTCUT_CHAT)
        while (next.size > MAX_HOME_ICONS) {
            // Pinned chat contacts (sc:) stay. Drop another icon first.
            val drop = next.indexOfLast { it !in keep && !PinnedShortcutKeys.isShortcut(it) }
                .takeIf { it >= 0 }
                ?: next.indexOfFirst { PinnedShortcutKeys.isShortcut(it) }
            if (drop < 0) break
            next.removeAt(drop)
        }
        return next.take(MAX_HOME_ICONS)
    }

    fun pin(current: List<String>, key: String): List<String> {
        if (key in current || current.size >= MAX_HOME_ICONS) return current
        return current + key
    }

    fun unpin(current: List<String>, key: String): List<String> = current.filterNot { it == key }

    fun canAdd(current: List<String>, key: String): Boolean {
        return key in current || current.size < MAX_HOME_ICONS
    }
}
