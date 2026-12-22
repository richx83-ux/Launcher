package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactBrowseTest {
    private data class Row(val name: String, val starred: Boolean)

    @Test
    fun searchMatchesPartOfTheName() {
        assertTrue(ContactBrowse.matches("Ada Lovelace", "ada"))
        assertTrue(ContactBrowse.matches("Ada Lovelace", "  "))
        assertFalse(ContactBrowse.matches("Ada Lovelace", "grace"))
    }

    @Test
    fun favouritesStaySeparateAndFollowTheSearch() {
        val rows = listOf(
            Row("Ada", starred = true),
            Row("Bob", starred = false),
            Row("Cara", starred = true),
        )
        assertEquals(
            listOf("Ada", "Cara"),
            ContactBrowse.favourites(rows, { it.starred }, { it.name }, "").map { it.name },
        )
        assertEquals(
            listOf("Cara"),
            ContactBrowse.favourites(rows, { it.starred }, { it.name }, "car").map { it.name },
        )
        assertEquals(
            listOf("Bob"),
            ContactBrowse.others(rows, { it.starred }, { it.name }, "").map { it.name },
        )
    }
}
