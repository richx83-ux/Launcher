package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactSearchInputTest {
    @Test
    fun lettersAreAddedInCapitals() {
        assertEquals("A", ContactSearchInput.append("", 'a'))
        assertEquals("ADA", ContactSearchInput.append("AD", 'a'))
    }

    @Test
    fun spaceIsKeptBetweenNamesAndDeleteRemovesOneLetter() {
        assertEquals("MARY ", ContactSearchInput.space("MARY"))
        assertEquals("MARY ", ContactSearchInput.space("MARY "))
        assertEquals("", ContactSearchInput.space(""))
        assertEquals("MAR", ContactSearchInput.delete("MARY"))
        assertEquals("", ContactSearchInput.delete(""))
    }
}
