// SPDX-License-Identifier: GPL-3.0-or-later
package com.gitlab.mudlej.MjPdfReader.study.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.gitlab.mudlej.MjPdfReader.R
import com.gitlab.mudlej.MjPdfReader.study.annotation.HighlightStyle

/** One look for every colour swatch: selection card, pen toolbar, options and palette menu. */
object StudySwatches {

    /**
     * How a highlight looks on white paper: its RGB at its opacity. Very faint styles
     * are shown a little stronger so two pale swatches can still be told apart.
     */
    fun onPaper(style: HighlightStyle): Int {
        val strength = (style.opacityPercent / 100f).coerceIn(MIN_PREVIEW_STRENGTH, 1f)
        return ColorUtils.blendARGB(Color.WHITE, style.rgb or OPAQUE, strength)
    }

    /** Colour well: tinted disc with a light ring and hairline, legible on any glass. */
    fun well(context: Context, color: Int): Drawable {
        val drawable = AppCompatResources.getDrawable(context, R.drawable.bg_study_color_dot)!!.mutate() as LayerDrawable
        (drawable.findDrawableByLayerId(R.id.swatch_fill) as? GradientDrawable)?.setColor(color or OPAQUE)
        return drawable
    }

    /**
     * A tappable swatch. The touch target is [widthDp] x [heightDp]; the selected one
     * gets an ink ring, so selection never depends on colour alone.
     */
    fun create(
        context: Context,
        color: Int,
        selected: Boolean,
        widthDp: Int,
        heightDp: Int,
        dotDp: Int,
        description: CharSequence,
    ): FrameLayout {
        val density = context.resources.displayMetrics.density
        return FrameLayout(context).apply {
            layoutParams = ViewGroup.LayoutParams((widthDp * density).toInt(), (heightDp * density).toInt())
            setBackgroundResource(R.drawable.bg_glass_tool_cell)
            isClickable = true
            isFocusable = true
            isSelected = selected
            contentDescription = description
            if (selected) {
                val ringSize = ((dotDp + RING_GAP_DP) * density).toInt()
                addView(View(context).apply {
                    layoutParams = FrameLayout.LayoutParams(ringSize, ringSize, Gravity.CENTER)
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.TRANSPARENT)
                        setStroke((2 * density).toInt(), ContextCompat.getColor(context, R.color.study_ink))
                    }
                    importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                })
            }
            val dotSize = (dotDp * density).toInt()
            addView(View(context).apply {
                layoutParams = FrameLayout.LayoutParams(dotSize, dotSize, Gravity.CENTER)
                background = well(context, color)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            })
        }
    }

    private const val OPAQUE = 0xFF000000.toInt()
    private const val MIN_PREVIEW_STRENGTH = 0.22f
    private const val RING_GAP_DP = 8
}
