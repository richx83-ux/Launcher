package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenWakeTest {
    private val home = "com.easyhome.launcher"

    @Test
    fun unlockedScreenReturnsHome() {
        assertTrue(ScreenWake.returnHome(keyguardLocked = false))
    }

    @Test
    fun lockedScreenStaysOnTheLock() {
        assertFalse(ScreenWake.returnHome(keyguardLocked = true))
    }

    @Test
    fun phoneSystemUiAndHomeStay() {
        assertFalse(ScreenWake.shouldClose(home, home))
        assertFalse(ScreenWake.shouldClose("android", home))
        assertFalse(ScreenWake.shouldClose("com.android.systemui", home))
        assertFalse(ScreenWake.shouldClose("com.samsung.android.systemui", home))
        assertFalse(ScreenWake.shouldClose("com.android.phone", home))
        assertFalse(ScreenWake.shouldClose("com.android.server.telecom", home))
        assertFalse(ScreenWake.shouldClose("com.android.dialer", home))
        assertFalse(ScreenWake.shouldClose("com.google.android.dialer", home))
        assertFalse(ScreenWake.shouldClose("com.samsung.android.dialer", home))
        assertFalse(ScreenWake.shouldClose("com.samsung.android.incallui", home))
        assertFalse(ScreenWake.shouldClose("com.android.incallui", home))
        assertFalse(ScreenWake.shouldClose("", home))
    }

    @Test
    fun otherAppsClose() {
        assertTrue(ScreenWake.shouldClose("com.whatsapp", home))
        assertTrue(ScreenWake.shouldClose("com.android.chrome", home))
        assertTrue(ScreenWake.shouldClose("com.samsung.android.app.contacts", home))
    }

    @Test
    fun taskWithThePhoneStays() {
        assertFalse(
            ScreenWake.shouldCloseTask(
                listOf("com.android.chrome", "com.samsung.android.incallui"),
                home,
            ),
        )
    }

    @Test
    fun taskWithNoPackageStays() {
        assertFalse(ScreenWake.shouldCloseTask(listOf(null, ""), home))
    }

    @Test
    fun ordinaryTaskCloses() {
        assertTrue(ScreenWake.shouldCloseTask(listOf("com.whatsapp", null), home))
    }

    @Test
    fun taskIdPrefersTheRealId() {
        assertEquals(12, ScreenWake.taskId(taskId = 12, persistentId = 99))
        assertEquals(7, ScreenWake.taskId(taskId = -1, persistentId = 7))
        assertEquals(-1, ScreenWake.taskId(taskId = -1, persistentId = -1))
        assertEquals(-1, ScreenWake.taskId(taskId = 0, persistentId = 0))
    }
}
