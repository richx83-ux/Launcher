package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomePinsTest {
    @Test
    fun defaultsAreUsedUntilSomeoneCustomizes() {
        val defaults = listOf("phone", "contacts", "whatsapp", "camera", "gallery", "messages")
        assertEquals(
            listOf(HomePins.SOUND_OFF) + defaults,
            HomePins.displayKeys(stored = null, defaults = defaults),
        )
    }

    @Test
    fun anEmptySavedListKeepsSoundOff() {
        assertEquals(
            listOf(HomePins.SOUND_OFF),
            HomePins.displayKeys(stored = emptyList(), defaults = listOf("phone")),
        )
    }

    @Test
    fun homePageStopsAtTwelveAppsAndStillShowsSoundOff() {
        val many = (1..20).map { "pkg:app$it" }
        val shown = HomePins.displayKeys(stored = many, defaults = emptyList())
        assertEquals(listOf(HomePins.SOUND_OFF) + many.take(12), shown)
        assertEquals(12, HomePins.appCount(shown))
    }

    @Test
    fun soundOffKeepsItsSavedSlotAndDoesNotUseAnAppSlot() {
        val stored = listOf("phone", HomePins.SOUND_OFF, "camera") + (1..12).map { "pkg:app$it" }
        val shown = HomePins.displayKeys(stored = stored, defaults = emptyList())
        assertEquals(listOf("phone", HomePins.SOUND_OFF, "camera") + (1..10).map { "pkg:app$it" }, shown)
        assertEquals(12, HomePins.appCount(shown))
        assertEquals(
            listOf("phone", "camera", HomePins.SOUND_OFF),
            HomePins.moveKey(listOf("phone", HomePins.SOUND_OFF, "camera"), HomePins.SOUND_OFF, "camera"),
        )
        assertEquals(listOf("phone", HomePins.SOUND_OFF), HomePins.unpin(listOf("phone", HomePins.SOUND_OFF), HomePins.SOUND_OFF))
        val full = listOf(HomePins.SOUND_OFF) + (1..12).map { "pkg:app$it" }
        assertFalse(HomePins.canAdd(full, "pkg:extra"))
        assertEquals(full, HomePins.pin(full, "pkg:extra"))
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
    fun placeAfterStacksCameraUnderContacts() {
        val keys = listOf("phone", "contacts", "whatsapp", "camera")
        assertEquals(
            listOf("phone", "contacts", "camera", "whatsapp"),
            HomePins.place(keys, fromKey = "camera", toKey = "contacts", after = true),
        )
        assertEquals(
            listOf("phone", "camera", "contacts", "whatsapp"),
            HomePins.place(keys, fromKey = "camera", toKey = "contacts", after = false),
        )
        assertEquals(keys, HomePins.place(keys, fromKey = "camera", toKey = "camera", after = true))
        assertEquals(keys, HomePins.place(keys, fromKey = "missing", toKey = "contacts", after = true))
    }

    @Test
    fun placeAfterWorksWhenTheDraggedIconStartedEarlier() {
        assertEquals(
            listOf("phone", "camera", "contacts"),
            HomePins.place(listOf("phone", "contacts", "camera"), "contacts", "camera", after = true),
        )
    }

    @Test
    fun lowerHalfOfATileMeansUnderIt() {
        assertTrue(HomePins.dropUnder(localY = 40f, height = 80))
        assertTrue(HomePins.dropUnder(localY = 80f, height = 80))
        assertFalse(HomePins.dropUnder(localY = 39f, height = 80))
        assertTrue(HomePins.dropUnder(localY = 0f, height = 0))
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
            listOf(HomePins.SOUND_OFF, "phone", "contacts", "whatsapp", "camera", "sc:com.whatsapp:doreen"),
            HomePins.displayKeys(stored = saved, defaults = listOf("phone")),
        )
    }

    @Test
    fun genericChatIsNotKeptFromDefaults() {
        val shown = HomePins.displayKeys(
            stored = null,
            defaults = listOf("phone", "whatsapp_chat", "camera"),
        )
        assertEquals(listOf(HomePins.SOUND_OFF, "phone", "camera"), shown)
        assertFalse(shown.contains("whatsapp_chat"))
    }
}
