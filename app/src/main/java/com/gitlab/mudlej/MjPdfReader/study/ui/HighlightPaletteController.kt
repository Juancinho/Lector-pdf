// SPDX-License-Identifier: GPL-3.0-or-later
package com.gitlab.mudlej.MjPdfReader.study.ui

import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.fragment.app.FragmentActivity
import com.gitlab.mudlej.MjPdfReader.R
import com.gitlab.mudlej.MjPdfReader.study.annotation.HighlightStyle
import com.gitlab.mudlej.MjPdfReader.study.annotation.HighlightStyleStore
import com.google.android.material.button.MaterialButton

/**
 * The quick highlight palette shared by the selection card and the pen toolbar.
 *
 * Favorites lead the palette automatically. Long-pressing any swatch opens a small
 * menu to replace that slot with a favorite or recent colour in one tap, or with a
 * new custom colour. Only preferences change here; highlights already in a PDF keep
 * the colour they were saved with.
 */
class HighlightPaletteController(
    private val activity: FragmentActivity,
    private val store: HighlightStyleStore,
    private val stockColors: () -> List<Int>,
) {
    /** [slot] is null for the current style when it is not one of the palette slots. */
    data class Swatch(val style: HighlightStyle, val slot: Int?, val selected: Boolean)

    private val listeners = mutableListOf<() -> Unit>()
    private var menu: PopupWindow? = null

    val current: HighlightStyle get() = store.current

    fun addListener(listener: () -> Unit) {
        listeners += listener
    }

    fun swatches(): List<Swatch> {
        val current = store.current
        val slots = store.palette(stockColors()).mapIndexed { index, style ->
            Swatch(style, index, style.argb == current.argb)
        }
        return if (slots.any { it.selected }) slots else listOf(Swatch(current, null, true)) + slots
    }

    fun styleFor(argb: Int): HighlightStyle = store.styleFor(argb, stockColors())

    fun use(style: HighlightStyle) {
        store.use(style)
        notifyChanged()
    }

    fun replace(slot: Int, style: HighlightStyle) {
        store.replacePaletteSlot(slot, style, stockColors())
        store.use(style)
        notifyChanged()
    }

    fun describe(swatch: Swatch): String {
        val base = activity.getString(R.string.study_swatch_description, swatch.style.hex, swatch.style.opacityPercent)
        val meaning = swatch.style.meaning.takeIf { it.isNotBlank() }?.let { ", $it" }.orEmpty()
        val state = if (swatch.selected) ", " + activity.getString(R.string.study_selected) else ""
        val hint = if (swatch.slot != null) ". " + activity.getString(R.string.study_swatch_long_press)
        else ". " + activity.getString(R.string.study_extra_color)
        return base + meaning + state + hint
    }

    /** Opens the full editor; with [slot] the chosen style replaces that palette slot. */
    fun openEditor(slot: Int? = null, argb: Int? = null) {
        val manager = activity.supportFragmentManager
        if (manager.isStateSaved || manager.findFragmentByTag(HighlightStyleDialog.RESULT) != null) return
        HighlightStyleDialog.newInstance(argb, slot).show(manager, HighlightStyleDialog.RESULT)
    }

    fun dismissMenu() {
        menu?.dismiss()
        menu = null
    }

    /** Small glass menu anchored to a swatch: replace this slot in one tap. */
    fun showReplaceMenu(anchor: View, slot: Int) {
        dismissMenu()
        val palette = store.palette(stockColors())
        val target = palette.getOrNull(slot) ?: return
        val context = anchor.context
        val density = context.resources.displayMetrics.density
        fun dp(value: Int) = (value * density).toInt()

        val column = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_glass_panel_strong)
            setPadding(dp(18), dp(16), dp(18), dp(10))
        }
        column.addView(TextView(context).apply {
            setText(R.string.study_replace_color)
            textSize = 16f
            typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL)
            setTextColor(context.getColor(R.color.study_ink))
            ViewCompat.setAccessibilityHeading(this, true)
        })
        column.addView(TextView(context).apply {
            setText(R.string.study_replace_color_hint)
            textSize = 13f
            setTextColor(context.getColor(R.color.study_muted))
            setPadding(0, dp(2), 0, dp(6))
        })

        val inPalette = palette.map { it.argb }.toSet()
        val candidates = (store.favorites + store.recent)
            .distinctBy { it.argb }
            .filterNot { it.argb in inPalette }
            .take(MAX_CANDIDATES)
        if (candidates.isNotEmpty()) {
            column.addView(TextView(context).apply {
                setText(R.string.study_replace_candidates)
                textSize = 13f
                setTextColor(context.getColor(R.color.study_muted))
                setPadding(0, dp(6), 0, 0)
            })
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            candidates.forEach { style ->
                val description = context.getString(R.string.study_swatch_description, style.hex, style.opacityPercent) +
                    style.meaning.takeIf { it.isNotBlank() }?.let { ", $it" }.orEmpty()
                row.addView(
                    StudySwatches.create(context, StudySwatches.onPaper(style), false, 44, 48, 28, description).apply {
                        setOnClickListener {
                            dismissMenu()
                            replace(slot, style)
                        }
                    }
                )
            }
            column.addView(HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                addView(row)
            }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(-8)
            })
        }

        fun action(text: Int, onClick: () -> Unit) = MaterialButton(
            context, null, androidx.appcompat.R.attr.borderlessButtonStyle,
        ).apply {
            setText(text)
            isAllCaps = false
            textSize = 14f
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            minHeight = dp(48)
            setPadding(0, 0, 0, 0)
            strokeWidth = 0
            backgroundTintList = android.content.res.ColorStateList.valueOf(Color.TRANSPARENT)
            setTextColor(context.getColor(R.color.study_accent_strong))
            setOnClickListener {
                dismissMenu()
                onClick()
            }
        }.also {
            column.addView(it, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
        action(R.string.study_custom_color_ellipsis) { openEditor(slot, target.argb) }
        if (store.hasCustomPalette) {
            action(R.string.study_reset_palette) {
                store.resetPalette()
                notifyChanged()
            }
        }

        val width = dp(MENU_WIDTH_DP)
        val popup = PopupWindow(column, width, ViewGroup.LayoutParams.WRAP_CONTENT, true).apply {
            setBackgroundDrawable(Color.TRANSPARENT.toDrawable())
            isOutsideTouchable = true
            elevation = 18 * density
            animationStyle = android.R.style.Animation_Dialog
            setOnDismissListener { if (menu === this) menu = null }
        }
        menu = popup
        popup.showAsDropDown(anchor, (anchor.width - width) / 2, dp(6))
    }

    /** Re-reads preferences, e.g. after returning from Settings. */
    fun refresh() = notifyChanged()

    private fun notifyChanged() {
        listeners.toList().forEach { it() }
    }

    companion object {
        private const val MENU_WIDTH_DP = 300
        private const val MAX_CANDIDATES = 10
    }
}
