package com.easyhome.launcher.policy

import org.junit.Assert.assertEquals
import org.junit.Test

class LabelFitTest {
    @Test
    fun shortNameStaysAtFullSizeOnOneLine() {
        val choice = choose("Phone", width = 200f)
        assertEquals(22f, choice.textSizePx, 0.01f)
        assertEquals(1, choice.lines)
    }

    @Test
    fun shrinksOneLineBeforeUsingTwo() {
        val choice = choose("Camera", width = 100f)
        assertEquals(16f, choice.textSizePx, 0.01f)
        assertEquals(1, choice.lines)
    }

    @Test
    fun twoWordsWrapInsteadOfCuttingAtTheMinimum() {
        val choice = choose("Doreen Stafford", width = 140f)
        assertEquals(17f, choice.textSizePx, 0.01f)
        assertEquals(2, choice.lines)
    }

    @Test
    fun longWordShrinksBelowTheMinimumInsteadOfEllipsis() {
        val choice = choose("Christopher", width = 110f, floor = 10f)
        assertEquals(10f, choice.textSizePx, 0.01f)
        assertEquals(1, choice.lines)
    }

    @Test
    fun heightCapUsesASmallerTwoLineSize() {
        val choice = choose("Ann Lee", width = 50f, height = 20f, floor = 10f)
        assertEquals(10f, choice.textSizePx, 0.01f)
        assertEquals(2, choice.lines)
    }

    @Test
    fun unknownWidthKeepsTheFullSize() {
        val choice = choose("Doreen Stafford", width = 0f)
        assertEquals(22f, choice.textSizePx, 0.01f)
        assertEquals(1, choice.lines)
    }

    private fun choose(
        text: String,
        width: Float,
        height: Float = 0f,
        floor: Float = 12f,
    ) = LabelFit.choose(
        text = text,
        widthPx = width,
        heightPx = height,
        maxSizePx = 22f,
        minSizePx = 16f,
        floorSizePx = floor,
        measureWidth = { sample, size -> sample.length * size },
        lineHeight = { size -> size },
    )
}
