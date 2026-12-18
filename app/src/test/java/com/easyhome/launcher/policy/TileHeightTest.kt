package com.easyhome.launcher.policy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TileHeightTest {
    @Test
    fun googleMessagesAndWhatsAppChatsStartHalf() {
        assertTrue(TileHeight.defaultsToHalf("messages", TileHeight.GOOGLE_MESSAGES))
        assertTrue(TileHeight.defaultsToHalf("pkg:${TileHeight.GOOGLE_MESSAGES}", null))
        assertTrue(TileHeight.defaultsToHalf("sc:com.whatsapp:doreen", "com.whatsapp"))
        assertTrue(TileHeight.defaultsToHalf("sc:com.whatsapp.w4b:ada", "com.whatsapp.w4b"))
    }

    @Test
    fun otherIconsStartFull() {
        assertFalse(TileHeight.defaultsToHalf("phone", "com.google.android.dialer"))
        assertFalse(TileHeight.defaultsToHalf("messages", "com.samsung.android.messaging"))
        assertFalse(TileHeight.defaultsToHalf("whatsapp", "com.whatsapp"))
        assertFalse(TileHeight.defaultsToHalf("whatsapp_camera", "com.whatsapp"))
        assertFalse(TileHeight.defaultsToHalf(HomePins.SOUND_OFF, null))
    }

    @Test
    fun savedChoiceOverridesTheDefault() {
        val chat = "sc:com.whatsapp:doreen"
        assertFalse(
            TileHeight.isHalf(chat, "com.whatsapp", forcedHalf = emptySet(), forcedFull = setOf(chat)),
        )
        assertTrue(
            TileHeight.isHalf("phone", "com.android.dialer", forcedHalf = setOf("phone"), forcedFull = emptySet()),
        )
        assertFalse(
            TileHeight.isHalf("phone", null, forcedHalf = setOf("phone"), forcedFull = setOf("phone")),
        )
    }
}
