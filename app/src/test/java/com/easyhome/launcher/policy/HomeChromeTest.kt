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
        assertFalse(HomeChrome.navigationBarTransparent())
        assertTrue(HomeChrome.navigationBarLightBacking())
        assertTrue(HomeChrome.lightNavigationBar())
        assertTrue(HomeChrome.NAV_BACKING_ALPHA in 1..254)
    }
}
