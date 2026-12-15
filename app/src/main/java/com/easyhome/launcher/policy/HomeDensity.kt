package com.easyhome.launcher.policy

/**
 * Home icon density. Normal draws every icon at the large size.
 * Small keeps those main icons large. Contact shortcuts are two on a row,
 * each as wide as one large icon, with a smaller photo so the name still fits.
 */
object HomeDensity {
    const val LARGE_COLUMNS = 2
    const val SMALL_COLUMNS = 2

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
