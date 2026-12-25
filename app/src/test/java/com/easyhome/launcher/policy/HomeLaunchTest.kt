package com.easyhome.launcher.policy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLaunchTest {
    private val home = "com.easyhome.launcher"

    @Test
    fun contactsScreenStaysInsideEasyHome() {
        assertTrue(HomeLaunch.opensInsideHome(home, home))
    }

    @Test
    fun otherAppsOpenAsTheirOwnTask() {
        assertFalse(HomeLaunch.opensInsideHome("com.samsung.android.messaging", home))
        assertFalse(HomeLaunch.opensInsideHome("com.sec.android.app.camera", home))
        assertFalse(HomeLaunch.opensInsideHome(null, home))
    }
}
