package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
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

    @Test
    fun radioOnIsStatusOnly() {
        assertEquals(WifiLink.Tap.IGNORE, WifiLink.tap(radioOn = true))
    }

    @Test
    fun offControlTurnsTheRadioOn() {
        assertEquals(WifiLink.Tap.TURN_ON, WifiLink.tap(radioOn = false))
    }
}
