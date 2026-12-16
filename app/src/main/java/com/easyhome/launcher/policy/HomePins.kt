package com.easyhome.launcher.policy

/**
 * Which icons fit on the end-user home screen.
 * At most [MAX_HOME_ICONS] apps and contact shortcuts. [SOUND_OFF] is always
 * shown and does not use one of those slots. A stored list, including an empty
 * one, replaces the defaults.
 *
 * [REMOVED_GENERIC_CHAT] was an old built-in tile. Saved layouts that still contain it
 * drop that key. A contact pinned from WhatsApp uses an `sc:` key and is left in place.
 */
object HomePins {
    const val MAX_HOME_ICONS = 12

    /** Built-in Sound off control. It is saved in the home order and can be dragged. */
    const val SOUND_OFF = "sound_off"

    /** Old generic WhatsApp chat tile. Not a contact shortcut. */
    const val REMOVED_GENERIC_CHAT = "whatsapp_chat"

    fun appCount(keys: List<String>): Int {
        return keys.count { it.isNotEmpty() && it != SOUND_OFF && it != REMOVED_GENERIC_CHAT }
    }

    fun displayKeys(stored: List<String>?, defaults: List<String>): List<String> {
        val source = stored ?: defaults
        val cleaned = source.map { it.trim() }
            .filter { it.isNotEmpty() && it != REMOVED_GENERIC_CHAT }
            .distinct()
        val hasSound = SOUND_OFF in cleaned
        var appsLeft = MAX_HOME_ICONS
        val result = ArrayList<String>(cleaned.size + 1)
        if (!hasSound) result += SOUND_OFF
        for (key in cleaned) {
            if (key == SOUND_OFF) {
                result += key
            } else if (appsLeft > 0) {
                result += key
                appsLeft--
            }
        }
        return result
    }

    fun pin(current: List<String>, key: String): List<String> {
        if (key == SOUND_OFF || key == REMOVED_GENERIC_CHAT) return current
        if (key in current || appCount(current) >= MAX_HOME_ICONS) return current
        return current + key
    }

    fun unpin(current: List<String>, key: String): List<String> {
        if (key == SOUND_OFF) return current
        return current.filterNot { it == key }
    }

    fun canAdd(current: List<String>, key: String): Boolean {
        if (key == SOUND_OFF) return true
        if (key == REMOVED_GENERIC_CHAT) return false
        return key in current || appCount(current) < MAX_HOME_ICONS
    }

    /** Moves [fromKey] to the slot held by [toKey]. Sound off and contacts use the same list. */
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
