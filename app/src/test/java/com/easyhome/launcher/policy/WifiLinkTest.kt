package com.easyhome.launcher.policy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiLinkTest {
    @Test
    fun greenOnlyWhenJoined() {
        assertTrue(WifiLink.connected(radioOn = true, joined = true))
        assertFalse(WifiLink.connected(radioOn = true, joined = false))
        assertFalse(WifiLink.connected(radioOn = false, joined = false))
        assertFalse(WifiLink.connected(radioOn = false, joined = true))
    }
}
