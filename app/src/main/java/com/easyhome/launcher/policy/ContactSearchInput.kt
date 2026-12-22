package com.easyhome.launcher.policy

/** Types into the contacts search box. Letters are stored in capitals. */
object ContactSearchInput {
    const val MAX_LENGTH = 40

    fun append(current: String, letter: Char): String {
        if (current.length >= MAX_LENGTH) return current
        return current + letter.uppercaseChar()
    }

    fun space(current: String): String {
        if (current.isEmpty() || current.endsWith(' ') || current.length >= MAX_LENGTH) return current
        return "$current "
    }

    fun delete(current: String): String {
        if (current.isEmpty()) return current
        return current.dropLast(1)
    }
}
