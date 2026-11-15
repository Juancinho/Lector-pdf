// SPDX-License-Identifier: GPL-3.0-or-later
package com.gitlab.mudlej.MjPdfReader.study.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class InlineSwatchLayoutTest {
    @Test fun capacityCountsWholeCellsPerLane() {
        assertEquals(5, InlineSwatchLayout.capacity(179, 34, 1))
        assertEquals(6, InlineSwatchLayout.capacity(110, 34, 2))
        assertEquals(0, InlineSwatchLayout.capacity(-20, 34, 1))
        assertEquals(0, InlineSwatchLayout.capacity(100, 0, 1))
    }

    @Test fun everythingIsShownWhenItFits() {
        assertEquals(listOf(0, 1, 2, 3, 4, 5), InlineSwatchLayout.visibleIndexes(6, 4, 8))
        assertEquals(listOf(0, 1), InlineSwatchLayout.visibleIndexes(2, 0, 2))
    }

    @Test fun theSelectedColourTakesTheLastPlaceWhenItWouldBeCutOff() {
        assertEquals(listOf(0, 1, 2, 6), InlineSwatchLayout.visibleIndexes(8, 6, 4))
        assertEquals(listOf(0, 1, 2, 3), InlineSwatchLayout.visibleIndexes(8, 1, 4))
        assertEquals(listOf(0, 1, 2, 3), InlineSwatchLayout.visibleIndexes(8, -1, 4))
    }

    @Test fun tooLittleRoomShowsNoneAndLeavesThemToTheOptionsPanel() {
        assertTrue(InlineSwatchLayout.visibleIndexes(8, 0, InlineSwatchLayout.MIN_VISIBLE - 1).isEmpty())
        assertTrue(InlineSwatchLayout.visibleIndexes(0, 0, 10).isEmpty())
    }
}
