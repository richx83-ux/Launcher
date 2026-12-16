package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGridTest {
    @Test
    fun twoHalvesStackInOneCell() {
        val rows = HomeGrid.pack(listOf("sound_off", "messages")) { true }
        assertEquals(listOf(listOf(listOf("sound_off", "messages"))), rows)
    }

    @Test
    fun fullIconsEachTakeACell() {
        val rows = HomeGrid.pack(listOf("phone", "contacts", "camera")) { false }
        assertEquals(
            listOf(
                listOf(listOf("phone"), listOf("contacts")),
                listOf(listOf("camera")),
            ),
            rows,
        )
    }

    @Test
    fun halvesBesideAFullIconShareTheRow() {
        val half = setOf("sound_off", "sc:com.whatsapp:ada")
        val rows = HomeGrid.pack(listOf("phone", "sound_off", "sc:com.whatsapp:ada")) { it in half }
        assertEquals(
            listOf(listOf(listOf("phone"), listOf("sound_off", "sc:com.whatsapp:ada"))),
            rows,
        )
    }

    @Test
    fun aFullIconBetweenHalvesDoesNotStackThem() {
        val half = setOf("a", "c")
        val rows = HomeGrid.pack(listOf("a", "phone", "c")) { it in half }
        assertEquals(
            listOf(
                listOf(listOf("a"), listOf("phone")),
                listOf(listOf("c")),
            ),
            rows,
        )
    }

    @Test
    fun savedOrderRestoresTheStack() {
        val order = listOf("messages", "sc:com.whatsapp:ada", "phone", "sound_off", "sc:com.whatsapp:grace")
        val half = setOf("messages", "sound_off", "sc:com.whatsapp:ada", "sc:com.whatsapp:grace")
        val rows = HomeGrid.pack(order) { it in half }
        assertEquals(
            listOf(
                listOf(
                    listOf("messages", "sc:com.whatsapp:ada"),
                    listOf("phone"),
                ),
                listOf(listOf("sound_off", "sc:com.whatsapp:grace")),
            ),
            rows,
        )
    }

    @Test
    fun twoStackedHalvesMatchOneFullCell() {
        assertEquals(76, HomeGrid.halfHeight(fullHeightPx = 156, gapPx = 4))
        assertEquals(0, HomeGrid.halfHeight(fullHeightPx = 0, gapPx = 4))
    }
}
