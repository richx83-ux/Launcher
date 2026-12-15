package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomePinsTest {
    @Test
    fun defaultsAreUsedUntilSomeoneCustomizes() {
        val defaults = listOf("phone", "contacts", "whatsapp", "camera", "gallery", "messages")
        assertEquals(defaults, HomePins.displayKeys(stored = null, defaults = defaults))
    }

    @Test
    fun anEmptySavedListStaysEmpty() {
        assertEquals(emptyList<String>(), HomePins.displayKeys(stored = emptyList(), defaults = listOf("phone")))
    }

    @Test
    fun homePageStopsAtTwelve() {
        val many = (1..20).map { "pkg:app$it" }
        assertEquals(12, HomePins.displayKeys(stored = many, defaults = emptyList()).size)
    }

    @Test
    fun pinAddsUntilThePageIsFull() {
        val full = (1..12).map { "pkg:app$it" }
        assertEquals(full, HomePins.pin(full, "pkg:extra"))
        assertFalse(HomePins.canAdd(full, "pkg:extra"))
        assertEquals(listOf("phone", "camera"), HomePins.pin(listOf("phone"), "camera"))
    }

    @Test
    fun pinOfAnIconAlreadyThereDoesNothing() {
        assertEquals(listOf("phone"), HomePins.pin(listOf("phone"), "phone"))
        assertTrue(HomePins.canAdd(listOf("phone"), "phone"))
    }

    @Test
    fun unpinDropsThatIconOnly() {
        assertEquals(listOf("phone", "gallery"), HomePins.unpin(listOf("phone", "camera", "gallery"), "camera"))
    }

    @Test
    fun reorderMovesAContactShortcutAndKeepsTheOthers() {
        val keys = listOf("phone", "whatsapp", "sc:com.whatsapp:doreen", "camera")
        assertEquals(
            listOf("phone", "sc:com.whatsapp:doreen", "whatsapp", "camera"),
            HomePins.reorder(keys, from = 2, to = 1),
        )
        assertEquals(keys, HomePins.reorder(keys, from = 1, to = 1))
        assertEquals(keys, HomePins.reorder(keys, from = -1, to = 0))
        assertEquals(
            listOf("sc:com.whatsapp:doreen", "phone", "whatsapp", "camera"),
            HomePins.moveKey(keys, fromKey = "sc:com.whatsapp:doreen", toKey = "phone"),
        )
    }

    @Test
    fun savedGenericChatTileIsDroppedAndContactShortcutsStay() {
        val saved = listOf(
            "phone",
            "contacts",
            "whatsapp",
            "whatsapp_chat",
            "camera",
            "sc:com.whatsapp:doreen",
        )
        assertEquals(
            listOf("phone", "contacts", "whatsapp", "camera", "sc:com.whatsapp:doreen"),
            HomePins.displayKeys(stored = saved, defaults = listOf("phone")),
        )
    }

    @Test
    fun genericChatIsNotKeptFromDefaults() {
        val shown = HomePins.displayKeys(
            stored = null,
            defaults = listOf("phone", "whatsapp_chat", "camera"),
        )
        assertEquals(listOf("phone", "camera"), shown)
        assertFalse(shown.contains("whatsapp_chat"))
    }
}
