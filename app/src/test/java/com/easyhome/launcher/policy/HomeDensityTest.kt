package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeDensityTest {
    @Test
    fun fourContactShortcutsFillOneLargeIcon() {
        assertEquals(4, HomeDensity.CONTACTS_PER_LARGE_ICON)
        assertEquals(2, HomeDensity.SMALL_EDGE)
    }

    @Test
    fun normalSizeKeepsContactsWithTheMainIcons() {
        val keys = listOf("phone", "whatsapp", "sc:com.whatsapp:doreen")
        val (large, small) = HomeDensity.partition(keys, smallContacts = false)
        assertEquals(keys, large)
        assertEquals(emptyList<String>(), small)
    }

    @Test
    fun smallSizePacksOnlyContactShortcuts() {
        val keys = listOf("phone", "sc:com.whatsapp:doreen", "whatsapp", "sc:com.whatsapp:sam")
        val (large, small) = HomeDensity.partition(keys, smallContacts = true)
        assertEquals(listOf("phone", "whatsapp"), large)
        assertEquals(listOf("sc:com.whatsapp:doreen", "sc:com.whatsapp:sam"), small)
    }
}
