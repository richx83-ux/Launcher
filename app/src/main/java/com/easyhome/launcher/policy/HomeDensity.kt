package com.easyhome.launcher.policy

/**
 * Home icon density. Normal draws every icon at the large size.
 * Small keeps those main icons large and packs pinned contact shortcuts
 * four to a large icon: a 2 by 2 block in the same space.
 */
object HomeDensity {
    const val LARGE_COLUMNS = 2
    const val SMALL_EDGE = 2
    const val CONTACTS_PER_LARGE_ICON = SMALL_EDGE * SMALL_EDGE

    fun partition(keys: List<String>, smallContacts: Boolean): Pair<List<String>, List<String>> {
        if (!smallContacts) return keys to emptyList()
        val large = ArrayList<String>()
        val small = ArrayList<String>()
        for (key in keys) {
            if (PinnedShortcutKeys.isShortcut(key)) small += key else large += key
        }
        return large to small
    }
}
