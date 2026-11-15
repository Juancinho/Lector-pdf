// SPDX-License-Identifier: GPL-3.0-or-later
package com.gitlab.mudlej.MjPdfReader.study.annotation

import android.content.SharedPreferences
import androidx.core.content.edit
import com.google.gson.JsonParser
import com.google.gson.Gson

/** Local preferences only. The document's annotations themselves always live inside the PDF. */
class HighlightStyleStore(private val preferences: SharedPreferences) {
    val current: HighlightStyle
        get() = read(CURRENT).firstOrNull() ?: HighlightStyle.DEFAULT
    val recent: List<HighlightStyle> get() = read(RECENT).take(LIMIT)
    val favorites: List<HighlightStyle> get() = read(FAVORITES).take(LIMIT)

    fun use(style: HighlightStyle) {
        // One atomic preference transaction; Cancel never calls this method.
        preferences.edit()
            .putString(CURRENT, encode(listOf(style)))
            .putString(RECENT, encode((listOf(style) + recent).distinctBy { it.argb }.take(LIMIT)))
            .apply()
    }

    fun setFavorite(style: HighlightStyle, favorite: Boolean) {
        val remaining = favorites.filter { it.argb != style.argb }
        preferences.edit().putString(FAVORITES,
            encode(if (favorite) (listOf(style) + remaining).take(LIMIT) else remaining)).apply()
    }

    /** True once the user has replaced a quick-palette slot; until then favorites lead it. */
    val hasCustomPalette: Boolean get() = preferences.contains(PALETTE)

    /**
     * The quick palette shown in the selection card and the pen toolbar. [stockRgb] is
     * the stock colour list from settings, used to fill slots the user has not claimed.
     */
    fun palette(stockRgb: List<Int>): List<HighlightStyle> = resolvePalette(
        if (hasCustomPalette) read(PALETTE) else null,
        favorites,
        stockRgb,
        current.opacityPercent,
    )

    /** Puts [style] in slot [index]; a style already in another slot swaps places with it. */
    fun replacePaletteSlot(index: Int, style: HighlightStyle, stockRgb: List<Int>) {
        val next = replaceSlot(palette(stockRgb), index, style)
        preferences.edit { putString(PALETTE, encode(next)) }
    }

    /** Back to the automatic palette: favorites first, then the stock colours. */
    fun resetPalette() {
        preferences.edit { remove(PALETTE) }
    }

    /** The saved style (with its meaning) for a colour, or a plain style for unknown colours. */
    fun styleFor(argb: Int, stockRgb: List<Int>): HighlightStyle =
        (palette(stockRgb) + favorites + recent + current).firstOrNull { it.argb == argb }
            ?: HighlightStyle.fromArgb(argb)

    private fun read(key: String): List<HighlightStyle> = runCatching {
        decode(preferences.getString(key, null))
    }.getOrDefault(emptyList())

    companion object {
        const val CURRENT = "study.highlight.current.v1"
        const val RECENT = "study.highlight.recent.v1"
        const val FAVORITES = "study.highlight.favorites.v1"
        const val PALETTE = "study.highlight.palette.v1"
        const val LIMIT = 8
        const val DEFAULT_PALETTE_SLOTS = 6

        /**
         * Custom palettes are used as stored. Otherwise favorites come first and stock
         * colours (at [stockOpacity]) fill the remaining slots; more than six favorites
         * widen the palette up to [LIMIT]. Colours are unique by RGB.
         */
        internal fun resolvePalette(
            custom: List<HighlightStyle>?,
            favorites: List<HighlightStyle>,
            stockRgb: List<Int>,
            stockOpacity: Int,
        ): List<HighlightStyle> {
            if (!custom.isNullOrEmpty()) {
                return custom.distinctBy { it.argb }.take(LIMIT)
            }
            val distinctFavorites = favorites.distinctBy { it.rgb }
            val stock = stockRgb.map { HighlightStyle(it and 0xFFFFFF, stockOpacity.coerceIn(1, 100)) }
            val size = maxOf(DEFAULT_PALETTE_SLOTS, minOf(distinctFavorites.size, LIMIT))
            return (distinctFavorites + stock).distinctBy { it.rgb }.take(size)
        }

        internal fun replaceSlot(palette: List<HighlightStyle>, index: Int, style: HighlightStyle): List<HighlightStyle> {
            if (index !in palette.indices) return palette
            val next = palette.toMutableList()
            val existing = next.indexOfFirst { it.argb == style.argb }
            if (existing >= 0 && existing != index) {
                next[existing] = next[index]
            }
            next[index] = style
            return next
        }
        internal fun encode(styles: List<HighlightStyle>): String = Gson().toJson(styles)
        internal fun decode(value: String?): List<HighlightStyle> = runCatching {
            if (value == null) return emptyList()
            JsonParser.parseString(value).asJsonArray.take(LIMIT).mapNotNull { entry ->
                runCatching {
                    val obj = entry.asJsonObject
                    HighlightStyle(obj["rgb"].asInt, obj["opacityPercent"].asInt, obj["meaning"].asString)
                }.getOrNull()
            }.distinctBy { it.argb }
        }.getOrDefault(emptyList())
    }
}
