// SPDX-License-Identifier: GPL-3.0-or-later
package com.gitlab.mudlej.MjPdfReader.study.ui

/** Pure layout decisions for the colour swatches shown directly in the pen toolbar. */
internal object InlineSwatchLayout {
    /** Fewer swatches than this are not worth the space; the options panel has them all. */
    const val MIN_VISIBLE = 3

    /**
     * How many swatches fit. [freeLength] is the space left along the bar once every
     * other control is placed, [cellLength] one swatch along that axis and [lanes] the
     * number of swatches side by side across the bar (2 in a vertical bar).
     */
    fun capacity(freeLength: Int, cellLength: Int, lanes: Int): Int {
        if (cellLength <= 0 || lanes <= 0 || freeLength <= 0) return 0
        return (freeLength / cellLength) * lanes
    }

    /**
     * Indexes of the swatches to show, in palette order. The selected colour always
     * stays visible: when it would be cut off it takes the last visible position.
     */
    fun visibleIndexes(total: Int, selected: Int, capacity: Int): List<Int> {
        if (total <= 0 || capacity < minOf(MIN_VISIBLE, total)) return emptyList()
        if (capacity >= total) return (0 until total).toList()
        val visible = (0 until capacity).toMutableList()
        if (selected in capacity until total) {
            visible[capacity - 1] = selected
        }
        return visible
    }
}
