package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinnedShortcutKeysTest {
    @Test
    fun shortcutKeyIsNotTheWhatsAppAppOrTheGenericChatTile() {
        val key = PinnedShortcutKeys.key("com.whatsapp", "Doreen Stafford")
        assertTrue(key.startsWith("sc:"))
        assertFalse(key == "whatsapp")
        assertFalse(key == "whatsapp_chat")
        assertEquals(key, PinnedShortcutKeys.key("com.whatsapp", "Doreen Stafford"))
    }

    @Test
    fun placeAddsTheContactWhenThePageHasRoom() {
        val home = listOf("phone", "contacts", "whatsapp")
        val key = PinnedShortcutKeys.key("com.whatsapp", "doreen")
        assertEquals(home + key, PinnedShortcutKeys.place(home, key))
    }

    @Test
    fun placeLeavesAFullPageUnchanged() {
        val full = (1..12).map { "pkg:app$it" }
        val key = PinnedShortcutKeys.key("com.whatsapp", "doreen")
        assertEquals(full, PinnedShortcutKeys.place(full, key))
        assertFalse(PinnedShortcutKeys.place(full, key).contains(key))
        val withSound = listOf(HomePins.SOUND_OFF) + full
        assertEquals(withSound, PinnedShortcutKeys.place(withSound, key))
    }

    @Test
    fun placeStillFitsWhenSoundOffIsOnThePage() {
        val home = listOf(HomePins.SOUND_OFF, "phone")
        val key = PinnedShortcutKeys.key("com.whatsapp", "doreen")
        assertEquals(home + key, PinnedShortcutKeys.place(home, key))
    }

    @Test
    fun placeDoesNotDuplicate() {
        val key = PinnedShortcutKeys.key("com.whatsapp", "doreen")
        val home = listOf("phone", key)
        assertEquals(home, PinnedShortcutKeys.place(home, key))
    }
}
