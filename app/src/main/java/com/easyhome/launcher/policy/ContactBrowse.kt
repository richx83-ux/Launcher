package com.easyhome.launcher.policy

/** Favourites and name search for the contacts screen. */
object ContactBrowse {
    fun matches(name: String, query: String): Boolean {
        val needle = query.trim()
        if (needle.isEmpty()) return true
        return name.contains(needle, ignoreCase = true)
    }

    fun <T> favourites(contacts: List<T>, starred: (T) -> Boolean, name: (T) -> String, query: String): List<T> {
        return contacts.filter { starred(it) && matches(name(it), query) }
    }

    fun <T> others(contacts: List<T>, starred: (T) -> Boolean, name: (T) -> String, query: String): List<T> {
        return contacts.filter { !starred(it) && matches(name(it), query) }
    }
}
