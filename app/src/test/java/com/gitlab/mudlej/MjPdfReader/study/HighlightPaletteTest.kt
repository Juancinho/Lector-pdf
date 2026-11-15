// SPDX-License-Identifier: GPL-3.0-or-later
package com.gitlab.mudlej.MjPdfReader.study

import com.gitlab.mudlej.MjPdfReader.study.annotation.HighlightStyle
import com.gitlab.mudlej.MjPdfReader.study.annotation.HighlightStyleStore
import com.gitlab.mudlej.MjPdfReader.support.InMemorySharedPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HighlightPaletteTest {
    private val stock = listOf(0xFFF176, 0xFFB74D, 0x81C784, 0x64B5F6, 0xF06292, 0xB39DDB)
    private val pastelPink = HighlightStyle(0xFADADD, 55, "Definición")
    private val pastelMint = HighlightStyle(0xD5F5E3, 60)

    @Test fun withoutFavoritesThePaletteIsTheStockColoursAtTheCurrentOpacity() {
        val store = HighlightStyleStore(InMemorySharedPreferences())
        store.use(HighlightStyle(0xFFF176, 70))
        val palette = store.palette(stock)
        assertEquals(stock, palette.map { it.rgb })
        assertTrue(palette.all { it.opacityPercent == 70 })
        assertFalse(store.hasCustomPalette)
    }

    @Test fun favoritesLeadThePaletteAndKeepTheirOwnOpacityAndMeaning() {
        val store = HighlightStyleStore(InMemorySharedPreferences())
        store.setFavorite(pastelMint, true)
        store.setFavorite(pastelPink, true)
        val palette = store.palette(stock)
        assertEquals(listOf(pastelPink, pastelMint), palette.take(2))
        assertEquals(stock.take(4), palette.drop(2).map { it.rgb })
        assertEquals(6, palette.size)
    }

    @Test fun moreThanSixFavoritesWidenThePaletteUpToEight() {
        val favorites = (1..8).map { HighlightStyle(it * 0x111111, 40) }
        assertEquals(8, HighlightStyleStore.resolvePalette(null, favorites, stock, 40).size)
        assertEquals(7, HighlightStyleStore.resolvePalette(null, favorites.take(7), stock, 40).size)
    }

    @Test fun aFavoriteWithAStockRgbDoesNotAppearTwice() {
        val favorite = HighlightStyle(0xFFB74D, 25)
        val palette = HighlightStyleStore.resolvePalette(null, listOf(favorite), stock, 40)
        assertEquals(1, palette.count { it.rgb == 0xFFB74D })
        assertEquals(favorite, palette.first())
    }

    @Test fun replacingASlotPersistsAndStopsFollowingFavorites() {
        val prefs = InMemorySharedPreferences()
        val store = HighlightStyleStore(prefs)
        store.replacePaletteSlot(2, pastelPink, stock)
        assertTrue(store.hasCustomPalette)
        val palette = HighlightStyleStore(prefs).palette(stock)
        assertEquals(pastelPink, palette[2])
        assertEquals(stock.filterIndexed { i, _ -> i != 2 }, palette.filterIndexed { i, _ -> i != 2 }.map { it.rgb })
        store.setFavorite(pastelMint, true)
        assertFalse("custom palettes are not reshuffled by new favorites", pastelMint in store.palette(stock))
    }

    @Test fun replacingWithAColourAlreadyInThePaletteSwapsTheTwoSlots() {
        val palette = stock.map { HighlightStyle(it, 40) }
        val swapped = HighlightStyleStore.replaceSlot(palette, 0, palette[3])
        assertEquals(palette[3], swapped[0])
        assertEquals(palette[0], swapped[3])
        assertEquals(palette.toSet(), swapped.toSet())
        assertEquals(palette, HighlightStyleStore.replaceSlot(palette, 9, pastelPink))
    }

    @Test fun resetReturnsToFavoritesFirst() {
        val store = HighlightStyleStore(InMemorySharedPreferences())
        store.replacePaletteSlot(0, pastelPink, stock)
        store.setFavorite(pastelMint, true)
        store.resetPalette()
        assertFalse(store.hasCustomPalette)
        assertEquals(pastelMint, store.palette(stock).first())
    }

    @Test fun styleLookupRestoresTheSavedMeaning() {
        val store = HighlightStyleStore(InMemorySharedPreferences())
        store.setFavorite(pastelPink, true)
        assertEquals(pastelPink, store.styleFor(pastelPink.argb, stock))
        assertEquals("", store.styleFor(HighlightStyle(0x010203, 30).argb, stock).meaning)
    }
}
