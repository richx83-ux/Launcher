package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HomeWifiTest {
    @Test
    fun quotesAndUnknownNames() {
        assertEquals("Home", HomeWifi.normalize("\"Home\""))
        assertEquals("Home", HomeWifi.normalize(" Home "))
        assertNull(HomeWifi.normalize("<unknown ssid>"))
        assertNull(HomeWifi.normalize("\"<unknown ssid>\""))
        assertNull(HomeWifi.normalize("  "))
        assertNull(HomeWifi.normalize(null))
    }

    @Test
    fun noSavedHomesIsNotAway() {
        assertEquals(
            HomeWifi.Reach.NONE_SAVED,
            HomeWifi.reach(emptySet(), scan = setOf("Cafe"), connected = null),
        )
    }

    @Test
    fun connectedHomeIsDetected() {
        assertEquals(
            HomeWifi.Reach.DETECTED,
            HomeWifi.reach(setOf("Home"), scan = emptySet(), connected = "\"Home\""),
        )
    }

    @Test
    fun homeInTheLastScanIsDetected() {
        assertEquals(
            HomeWifi.Reach.DETECTED,
            HomeWifi.reach(setOf("\"Home\""), scan = setOf("Home", "Cafe"), connected = "Cafe"),
        )
    }

    @Test
    fun otherNetworksWithoutHomeAreAway() {
        assertEquals(
            HomeWifi.Reach.NOT_DETECTED,
            HomeWifi.reach(setOf("Home"), scan = setOf("Cafe"), connected = null),
        )
    }

    @Test
    fun emptyReadableScanIsAway() {
        assertEquals(
            HomeWifi.Reach.NOT_DETECTED,
            HomeWifi.reach(setOf("Home"), scan = emptySet(), connected = null),
        )
    }

    @Test
    fun unreadableScanIsNotTreatedAsAway() {
        assertEquals(
            HomeWifi.Reach.UNKNOWN,
            HomeWifi.reach(setOf("Home"), scan = null, connected = "Cafe"),
        )
        assertEquals(
            HomeWifi.Reach.UNKNOWN,
            HomeWifi.reach(setOf("Home"), scan = null, connected = null),
        )
    }

    @Test
    fun radioOffAlwaysOffersTurnOn() {
        for (reach in HomeWifi.Reach.entries) {
            assertEquals(
                HomeWifi.Banner.WIFI_OFF,
                HomeWifi.banner(
                    radioOn = false,
                    joined = false,
                    reach = reach,
                    mobileDataOn = true,
                    hasMobile = true,
                ),
            )
        }
    }

    @Test
    fun joinedWifiHidesTheBanner() {
        assertEquals(
            HomeWifi.Banner.HIDDEN,
            HomeWifi.banner(
                radioOn = true,
                joined = true,
                reach = HomeWifi.Reach.NOT_DETECTED,
                mobileDataOn = false,
                hasMobile = true,
            ),
        )
    }

    @Test
    fun homeInRangeKeepsTheWifiWarning() {
        assertEquals(
            HomeWifi.Banner.WIFI_NOT_CONNECTED,
            HomeWifi.banner(
                radioOn = true,
                joined = false,
                reach = HomeWifi.Reach.DETECTED,
                mobileDataOn = false,
                hasMobile = true,
            ),
        )
    }

    @Test
    fun unmarkedOrUnknownKeepsTheWifiWarning() {
        assertEquals(
            HomeWifi.Banner.WIFI_NOT_CONNECTED,
            HomeWifi.banner(
                radioOn = true,
                joined = false,
                reach = HomeWifi.Reach.NONE_SAVED,
                mobileDataOn = false,
                hasMobile = true,
            ),
        )
        assertEquals(
            HomeWifi.Banner.WIFI_NOT_CONNECTED,
            HomeWifi.banner(
                radioOn = true,
                joined = false,
                reach = HomeWifi.Reach.UNKNOWN,
                mobileDataOn = true,
                hasMobile = true,
            ),
        )
    }

    @Test
    fun awayHidesWifiAndWarnsWhenMobileDataIsOff() {
        assertEquals(
            HomeWifi.Banner.MOBILE_DATA_OFF,
            HomeWifi.banner(
                radioOn = true,
                joined = false,
                reach = HomeWifi.Reach.NOT_DETECTED,
                mobileDataOn = false,
                hasMobile = true,
            ),
        )
    }

    @Test
    fun awayWithMobileDataOnShowsNothing() {
        assertEquals(
            HomeWifi.Banner.HIDDEN,
            HomeWifi.banner(
                radioOn = true,
                joined = false,
                reach = HomeWifi.Reach.NOT_DETECTED,
                mobileDataOn = true,
                hasMobile = true,
            ),
        )
    }

    @Test
    fun awayWithoutAMobileRadioShowsNothing() {
        assertEquals(
            HomeWifi.Banner.HIDDEN,
            HomeWifi.banner(
                radioOn = true,
                joined = false,
                reach = HomeWifi.Reach.NOT_DETECTED,
                mobileDataOn = false,
                hasMobile = false,
            ),
        )
    }
}
