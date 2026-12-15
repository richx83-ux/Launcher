package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherPolicyTest {
    @Test
    fun userAppCanBeUninstalledThroughTheSystemScreen() {
        val kind = LauncherPolicy.removalKind(0)
        assertEquals(RemovalKind.UNINSTALL, kind)
        assertTrue(LauncherPolicy.offersUninstall(kind))
    }

    @Test
    fun systemAppIsNotOfferedForUninstall() {
        val kind = LauncherPolicy.removalKind(LauncherPolicy.FLAG_SYSTEM)
        assertEquals(RemovalKind.SYSTEM_ONLY, kind)
        assertFalse(LauncherPolicy.offersUninstall(kind))
    }

    @Test
    fun updatedSystemAppUninstallsTheUpdateOnly() {
        val flags = LauncherPolicy.FLAG_SYSTEM or LauncherPolicy.FLAG_UPDATED_SYSTEM_APP
        val kind = LauncherPolicy.removalKind(flags)
        assertEquals(RemovalKind.UNINSTALL_UPDATE, kind)
        assertTrue(LauncherPolicy.offersUninstall(kind))
    }

    @Test
    fun otherApplicationFlagsDoNotChangeTheDecision() {
        val debuggable = 2
        val kind = LauncherPolicy.removalKind(LauncherPolicy.FLAG_SYSTEM or debuggable)
        assertEquals(RemovalKind.SYSTEM_ONLY, kind)
    }

    @Test
    fun hiddenPackagesStayOutOfListsWithoutBeingTreatedAsDeleted() {
        val hidden = setOf("com.android.phone")
        assertFalse(LauncherPolicy.isListed("com.android.phone", hidden))
        assertTrue(LauncherPolicy.isListed("com.android.dialer", hidden))
        assertFalse(LauncherPolicy.offersUninstall(LauncherPolicy.removalKind(LauncherPolicy.FLAG_SYSTEM)))
    }

    @Test
    fun whatsAppShortcutsAppearOnlyWhenTheyResolve() {
        assertEquals(
            emptyList<String>(),
            LauncherPolicy.whatsAppShortcutIds(chat = false, camera = false, status = false),
        )
        assertEquals(
            listOf(LauncherPolicy.SHORTCUT_CAMERA),
            LauncherPolicy.whatsAppShortcutIds(chat = false, camera = true, status = false),
        )
        assertEquals(
            listOf(
                LauncherPolicy.SHORTCUT_CHAT,
                LauncherPolicy.SHORTCUT_CAMERA,
                LauncherPolicy.SHORTCUT_STATUS,
            ),
            LauncherPolicy.whatsAppShortcutIds(chat = true, camera = true, status = true),
        )
    }
}
