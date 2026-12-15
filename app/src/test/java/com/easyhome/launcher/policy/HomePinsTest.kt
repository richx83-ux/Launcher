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
    fun savedLayoutFromBeforeChatGainsChatAfterWhatsApp() {
        val saved = listOf("phone", "contacts", "whatsapp", "camera", "gallery", "messages")
        assertEquals(
            listOf("phone", "contacts", "whatsapp", "whatsapp_chat", "camera", "gallery", "messages"),
            HomePins.insertWhatsAppChat(saved, whatsAppInstalled = true),
        )
    }

    @Test
    fun chatIsNotInsertedWhenWhatsAppIsMissingOrAlreadyPinned() {
        val saved = listOf("phone", "contacts", "camera")
        assertEquals(saved, HomePins.insertWhatsAppChat(saved, whatsAppInstalled = false))
        val withChat = listOf("phone", "whatsapp", "whatsapp_chat", "camera")
        assertEquals(withChat, HomePins.insertWhatsAppChat(withChat, whatsAppInstalled = true))
    }

    @Test
    fun chatTakesASlotWhenTheSavedPageIsFull() {
        val full = listOf("phone", "contacts", "whatsapp") + (1..9).map { "pkg:app$it" }
        assertEquals(12, full.size)
        val merged = HomePins.insertWhatsAppChat(full, whatsAppInstalled = true)
        assertEquals(12, merged.size)
        assertEquals(3, merged.indexOf("whatsapp_chat"))
        assertFalse(merged.contains("pkg:app9"))
    }

    @Test
    fun chatMigrationDoesNotDropAPinnedContact() {
        val full = listOf("phone", "contacts", "whatsapp") +
            (1..8).map { "pkg:app$it" } +
            listOf("sc:com.whatsapp:doreen")
        assertEquals(12, full.size)
        val merged = HomePins.insertWhatsAppChat(full, whatsAppInstalled = true)
        assertEquals(12, merged.size)
        assertTrue(merged.contains("whatsapp_chat"))
        assertTrue(merged.contains("sc:com.whatsapp:doreen"))
        assertFalse(merged.contains("pkg:app8"))
    }
}
