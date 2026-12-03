package ru.gymnasium5.schedule

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import kotlin.math.roundToInt

fun Context.dp(value: Number): Int =
    (value.toFloat() * resources.displayMetrics.density).roundToInt()

fun Context.font(resId: Int): Typeface = try {
    resources.getFont(resId)
} catch (e: Exception) {
    Typeface.DEFAULT
}

fun Int.withAlpha(alpha: Int): Int =
    (this and 0x00FFFFFF) or (alpha.coerceIn(0, 255) shl 24)

fun Int.mix(other: Int, ratio: Float): Int {
    val t = ratio.coerceIn(0f, 1f)
    return Color.rgb(
        (Color.red(this) * (1 - t) + Color.red(other) * t).roundToInt(),
        (Color.green(this) * (1 - t) + Color.green(other) * t).roundToInt(),
        (Color.blue(this) * (1 - t) + Color.blue(other) * t).roundToInt()
    )
}

fun blendOver(fg: Int, bg: Int): Int {
    val a = ((fg ushr 24) and 0xFF) / 255f
    if (a >= 1f) return fg
    return Color.rgb(
        (Color.red(fg) * a + Color.red(bg) * (1 - a)).roundToInt(),
        (Color.green(fg) * a + Color.green(bg) * (1 - a)).roundToInt(),
        (Color.blue(fg) * a + Color.blue(bg) * (1 - a)).roundToInt()
    )
}

fun Context.rounded(
    color: Int,
    radiusDp: Int,
    strokeColor: Int? = null,
    strokeWidthDp: Int = 1
): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.RECTANGLE
    setColor(color)
    cornerRadius = dp(radiusDp).toFloat()
    if (strokeColor != null) setStroke(dp(strokeWidthDp), strokeColor)
}

fun Context.ripple(color: Int, radiusDp: Int? = null): Drawable {
    val mask: Drawable? = if (radiusDp != null) {
        GradientDrawable().apply {
            setColor(Color.WHITE)
            cornerRadius = dp(radiusDp).toFloat()
        }
    } else {
        ColorDrawable(Color.WHITE)
    }
    return RippleDrawable(ColorStateList.valueOf(color.withAlpha(46)), null, mask)
}

fun Context.dialogPanel(theme: ThemeSpec): Drawable {
    val base = blendOver(theme.card, theme.bgBottom)
    return if (theme.pixel) {
        val inner = GradientDrawable().apply {
            setColor(base)
            setStroke(dp(2), theme.stroke)
        }
        val outer = GradientDrawable().apply {
            setColor(Color.BLACK)
            setStroke(dp(3), theme.accent)
        }
        LayerDrawable(arrayOf(outer, inner)).apply { setLayerInset(1, dp(4), dp(4), dp(4), dp(4)) }
    } else {
        GradientDrawable().apply {
            setColor(base.withAlpha(252))
            cornerRadius = dp(maxOf(theme.radius, 16)).toFloat()
            setStroke(dp(1), theme.stroke)
        }
    }
}

fun Context.cardDrawable(
    theme: ThemeSpec,
    accent: Int,
    highlight: Boolean = false
): Drawable {
    if (theme.pixel) {
        val innerColor = if (highlight) accent.withAlpha(38) else theme.card
        val inner = GradientDrawable().apply {
            setColor(innerColor)
            setStroke(dp(1), if (highlight) accent else 0xFF4A4A4A.toInt())
        }
        val outer = GradientDrawable().apply {
            setColor(0xFF0B0B0B.toInt())
            setStroke(dp(2), if (highlight) accent else 0xFF1A1A1A.toInt())
        }
        return LayerDrawable(arrayOf(outer, inner)).apply {
            setLayerInset(1, dp(3), dp(3), dp(3), dp(3))
        }
    }
    if (theme.glass) {
        val g = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0x46FFFFFF, 0x14FFFFFF)
        )
        g.cornerRadius = dp(theme.radius).toFloat()
        g.setStroke(dp(if (highlight) 2 else 1), if (highlight) accent else theme.stroke)
        return g
    }
    return GradientDrawable().apply {
        setColor(theme.card)
        cornerRadius = dp(theme.radius).toFloat()
        setStroke(dp(if (highlight) 2 else 1), if (highlight) accent else theme.stroke)
    }
}

fun Context.chipDrawable(
    theme: ThemeSpec,
    accent: Int,
    selected: Boolean,
    today: Boolean
): Drawable {
    if (selected) {
        return if (theme.pixel) {
            val inner = GradientDrawable().apply { setColor(accent) }
            val outer = GradientDrawable().apply { setColor(0xFF0B0B0B.toInt()) }
            LayerDrawable(arrayOf(outer, inner)).apply {
                setLayerInset(1, dp(3), dp(3), dp(3), dp(3))
            }
        } else {
            GradientDrawable().apply {
                setColor(accent)
                cornerRadius = dp(minOf(theme.radius, 20)).toFloat()
            }
        }
    }
    val base = if (theme.glass) 0x26FFFFFF else theme.card
    val strokeColor = if (today) accent.withAlpha(180) else theme.stroke
    return GradientDrawable().apply {
        setColor(base)
        cornerRadius = if (theme.pixel) 0f else dp(minOf(theme.radius, 20)).toFloat()
        setStroke(dp(if (today) 2 else 1), strokeColor)
    }
}

fun Context.badgeDrawable(theme: ThemeSpec, accent: Int, solid: Boolean): Drawable {
    if (solid) {
        return GradientDrawable().apply {
            setColor(accent)
            cornerRadius = if (theme.pixel) 0f else dp(11).toFloat()
        }
    }
    return GradientDrawable().apply {
        setColor(accent.withAlpha(if (theme.dark) 46 else 32))
        cornerRadius = if (theme.pixel) 0f else dp(11).toFloat()
        setStroke(dp(1), accent.withAlpha(90))
    }
}

fun Context.textView(
    text: String,
    sizeSp: Float,
    color: Int,
    fontRes: Int,
    bold: Boolean = false
): TextView = TextView(this).apply {
    this.text = text
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    setTextColor(color)
    typeface = font(fontRes)
    if (bold) setTypeface(typeface, Typeface.BOLD)
    includeFontPadding = false
}

fun ThemeSpec.subjectFont(): Int =
    if (pixel || style == BgStyle.PAPER || style == BgStyle.ACADEMIA) displayFont else bodyFont

fun ThemeSpec.subjectSize(): Float = when (style) {
    BgStyle.MINECRAFT -> 9.5f
    BgStyle.PAPER -> 21f
    BgStyle.ACADEMIA -> 18f
    else -> 16f
}

fun ThemeSpec.displaySize(base: Float): Float = if (pixel) base * 0.7f else base

fun View.margins(left: Int = 0, top: Int = 0, right: Int = 0, bottom: Int = 0) {
    layoutParams = (layoutParams as? ViewGroup.MarginLayoutParams)?.apply {
        setMargins(left, top, right, bottom)
    } ?: ViewGroup.MarginLayoutParams(layoutParams).apply {
        setMargins(left, top, right, bottom)
        layoutParams = this
    }
}

fun ViewGroup.addWithMargins(
    view: View,
    left: Int = 0,
    top: Int = 0,
    right: Int = 0,
    bottom: Int = 0
) {
    addView(view)
    (view.layoutParams as ViewGroup.MarginLayoutParams).setMargins(left, top, right, bottom)
}
