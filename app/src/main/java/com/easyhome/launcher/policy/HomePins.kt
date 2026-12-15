package com.easyhome.launcher.policy

/**
 * Which icons fit on the end-user home screen.
 * At most [MAX_HOME_ICONS]. A stored list, including an empty one, replaces the defaults.
 *
 * [REMOVED_GENERIC_CHAT] was an old built-in tile. Saved layouts that still contain it
 * drop that key. A contact pinned from WhatsApp uses an `sc:` key and is left in place.
 */
object HomePins {
    const val MAX_HOME_ICONS = 12

    /** Old generic WhatsApp chat tile. Not a contact shortcut. */
    const val REMOVED_GENERIC_CHAT = "whatsapp_chat"

    fun displayKeys(stored: List<String>?, defaults: List<String>): List<String> {
        val source = stored ?: defaults
        return source.map { it.trim() }
            .filter { it.isNotEmpty() && it != REMOVED_GENERIC_CHAT }
            .distinct()
            .take(MAX_HOME_ICONS)
    }

    fun pin(current: List<String>, key: String): List<String> {
        if (key in current || current.size >= MAX_HOME_ICONS) return current
        return current + key
    }

    fun unpin(current: List<String>, key: String): List<String> = current.filterNot { it == key }

    fun canAdd(current: List<String>, key: String): Boolean {
        return key in current || current.size < MAX_HOME_ICONS
    }

    /** Moves [fromKey] to the slot held by [toKey]. Contact shortcuts use the same list. */
    fun moveKey(keys: List<String>, fromKey: String, toKey: String): List<String> {
        return reorder(keys, keys.indexOf(fromKey), keys.indexOf(toKey))
    }

    /** Moves the icon at [from] to [to]. Other icons keep their relative order. */
    fun reorder(keys: List<String>, from: Int, to: Int): List<String> {
        if (from !in keys.indices || to !in keys.indices || from == to) return keys
        val next = keys.toMutableList()
        next.add(to, next.removeAt(from))
        return next
    }
}
