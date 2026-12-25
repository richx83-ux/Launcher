package com.easyhome.launcher.policy

/** One phone number saved for a contact. */
data class ContactNumber(
    val number: String,
    val primary: Boolean,
)

/** Rules for the Easy Home contacts list. */
object ContactList {
    fun displayName(raw: String?): String = raw?.trim().orEmpty()

    fun usableNumbers(numbers: List<ContactNumber>): List<ContactNumber> {
        return numbers.map { it.copy(number = it.number.trim()) }
            .filter { it.number.isNotEmpty() }
            .distinctBy { it.number }
    }

    /** The number a tap should call: the marked main number, otherwise the first one. */
    fun callNumber(numbers: List<ContactNumber>): String? {
        val usable = usableNumbers(numbers)
        return usable.firstOrNull { it.primary }?.number ?: usable.firstOrNull()?.number
    }

    fun sortedNames(names: List<String>): List<String> {
        return names.sortedWith { a, b -> a.compareTo(b, ignoreCase = true) }
    }
}
