package com.easyhome.launcher.policy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiLinkTest {
    @Test
    fun greenWhenTheRadioIsOn() {
        assertTrue(WifiLink.shownOn(radioOn = true))
        assertFalse(WifiLink.shownOn(radioOn = false))
    }
}
