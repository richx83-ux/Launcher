package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test

class IconPressMenuTest {
    @Test
    fun everydayHasNoMenu() {
        assertEquals(emptyList<IconPressMenu.Action>(), IconPressMenu.actions(admin = false, key = "phone", half = false))
    }

    @Test
    fun fullIconOffersHalfHeightAndHide() {
        assertEquals(
            listOf(IconPressMenu.Action.MOVE, IconPressMenu.Action.MAKE_HALF, IconPressMenu.Action.HIDE),
            IconPressMenu.actions(admin = true, key = "phone", half = false),
        )
    }

    @Test
    fun halfIconOffersFullHeight() {
        assertEquals(
            listOf(IconPressMenu.Action.MOVE, IconPressMenu.Action.MAKE_FULL, IconPressMenu.Action.HIDE),
            IconPressMenu.actions(admin = true, key = "pkg:com.google.android.apps.messaging", half = true),
        )
    }

    @Test
    fun soundOffCanOnlyMove() {
        assertEquals(
            listOf(IconPressMenu.Action.MOVE),
            IconPressMenu.actions(admin = true, key = HomePins.SOUND_OFF, half = true),
        )
    }
}
