package com.easyhome.launcher.policy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeChromeTest {
    @Test
    fun statusBarHidesUntilAdmin() {
        assertTrue(HomeChrome.hidesStatusBar(adminUnlocked = false))
        assertFalse(HomeChrome.hidesStatusBar(adminUnlocked = true))
        assertTrue(HomeChrome.collapseShade(adminUnlocked = false))
        assertFalse(HomeChrome.collapseShade(adminUnlocked = true))
    }
}
