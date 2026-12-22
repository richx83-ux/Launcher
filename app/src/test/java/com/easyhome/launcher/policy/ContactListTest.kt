package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ContactListTest {
    @Test
    fun tapCallsTheMainNumber() {
        val numbers = listOf(
            ContactNumber("0161 000 000", primary = false),
            ContactNumber("07700 900123", primary = true),
        )
        assertEquals("07700 900123", ContactList.callNumber(numbers))
    }

    @Test
    fun tapCallsTheFirstNumberWhenNoneIsMain() {
        val numbers = listOf(
            ContactNumber(" 0161 000 000 ", primary = false),
            ContactNumber("07700 900123", primary = false),
        )
        assertEquals("0161 000 000", ContactList.callNumber(numbers))
    }

    @Test
    fun blankNumbersAreSkipped() {
        assertNull(ContactList.callNumber(listOf(ContactNumber("  ", primary = true))))
        assertEquals(
            listOf(ContactNumber("07700 900123", primary = false)),
            ContactList.usableNumbers(
                listOf(
                    ContactNumber("", primary = true),
                    ContactNumber("07700 900123", primary = false),
                    ContactNumber("07700 900123", primary = true),
                ),
            ),
        )
    }

    @Test
    fun namesSortWithoutCaringAboutCase() {
        assertEquals(
            listOf("alice", "Bob", "cara"),
            ContactList.sortedNames(listOf("cara", "Bob", "alice")),
        )
    }
}
