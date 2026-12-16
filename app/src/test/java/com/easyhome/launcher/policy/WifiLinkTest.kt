package com.easyhome.launcher.policy

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WifiLinkTest {
    @Test
    fun greenSymbolOnlyWhenWifiIsWorking() {
        assertTrue(WifiLink.greenSymbol(radioOn = true, joined = true))
        assertFalse(WifiLink.greenSymbol(radioOn = true, joined = false))
        assertFalse(WifiLink.greenSymbol(radioOn = false, joined = false))
        assertFalse(WifiLink.greenSymbol(radioOn = false, joined = true))
    }
}
