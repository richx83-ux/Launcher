package com.easyhome.launcher.policy

/**
 * Which icons fit on the end-user home screen.
 * At most [MAX_HOME_ICONS]. A stored list, including an empty one, replaces the defaults.
 */
object HomePins {
    const val MAX_HOME_ICONS = 12

    fun displayKeys(stored: List<String>?, defaults: List<String>): List<String> {
        val source = stored ?: defaults
        return source.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(MAX_HOME_ICONS)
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
