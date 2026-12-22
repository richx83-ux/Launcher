package com.easyhome.launcher.policy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeChromeTest {
    @Test
    fun statusBarHidesUntilAdmin() {
        assertTrue(HomeChrome.hidesStatusBar(adminUnlocked = false))
        assertFalse(HomeChrome.hidesStatusBar(adminUnlocked = true))
    }

    @Test
    fun navigationBarStaysVisibleClearAndDark() {
        assertFalse(HomeChrome.hidesNavigationBar())
        assertTrue(HomeChrome.navigationBarTransparent())
        assertTrue(HomeChrome.lightNavigationBar())
    }
}
