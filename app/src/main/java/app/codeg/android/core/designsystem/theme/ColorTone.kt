package app.codeg.android.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Tonal arithmetic on a colour, so a palette entry can be asked for a readable tone of itself
 * instead of every call site carrying a hand-picked hex.
 *
 * The accent palettes are built for the dark canvas: `#FF9E4D`, `#66E0B3`, `#63A8FF` are meant
 * to be read ON a near-black surface — as a label, a border, a soft wash. Filling a button with
 * one and writing white on it is 2:1, which is why the glyphs used to have to be near-black.
 * [towardContrast] keeps the hue and moves the lightness to where the glyph reads, so the
 * button keeps its colour identity and the text keeps its legibility.
 */
object ColorTone {

    /** WCAG 2.1 contrast between two opaque colours, 1.0 to 21.0. */
    fun contrastRatio(a: Color, b: Color): Double {
        val la = a.luminance().toDouble()
        val lb = b.luminance().toDouble()
        return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }

    /**
     * [this] moved in lightness — never in hue — until its contrast against [background]
     * reaches [target]. Returned unchanged when it already does, and the nearest tone reached
     * when the hue cannot get there at all (a target no lightness of a mid grey can meet
     * against a mid grey).
     *
     * [darken] says which way to move: white text wants a darker fill, dark text a lighter one.
     */
    fun Color.towardContrast(background: Color, target: Double, darken: Boolean, keepAlpha: Boolean = false): Color {
        if (contrastRatio(this, background) >= target) return this
        val (h, s, lightness) = toHsl()
        val alpha = if (keepAlpha) this.alpha else 1f
        var best = this
        // 1% of lightness per step: fine enough that the chosen tone looks deliberate, and 100
        // steps is the whole range, so the loop always terminates at a bound.
        for (step in 1..100) {
            val l = lightness + (if (darken) -step else step) * 0.01f
            if (l < 0f || l > 1f) break
            val candidate = fromHsl(h, s, l, alpha)
            best = candidate
            if (contrastRatio(candidate, background) >= target) return candidate
        }
        return best
    }

    /** Hue in degrees (0–360), saturation and lightness 0–1. */
    fun Color.toHsl(): Triple<Float, Float, Float> {
        val max = maxOf(red, green, blue)
        val min = minOf(red, green, blue)
        val l = (max + min) / 2f
        val d = max - min
        if (d == 0f) return Triple(0f, 0f, l)
        val s = d / (1f - abs(2f * l - 1f))
        val h = when (max) {
            red -> ((green - blue) / d).mod(6f)
            green -> (blue - red) / d + 2f
            else -> (red - green) / d + 4f
        } * 60f
        return Triple(h, s, l)
    }

    /** The colour of HSL [h]°/ [s]/ [l], at [alpha]. */
    fun fromHsl(h: Float, s: Float, l: Float, alpha: Float = 1f): Color {
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs((h / 60f).mod(2f) - 1f))
        val m = l - c / 2f
        val (r, g, b) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        fun channel(v: Float) = (v + m).coerceIn(0f, 1f)
        return Color(channel(r), channel(g), channel(b), alpha)
    }

    /** [this]'s hue in degrees, for tests and for anything that must not drift. */
    fun Color.hueDegrees(): Float = toHsl().first

    /** `#rrggbb`, for a test's failure message. */
    fun Color.hex(): String {
        fun c(v: Float) = (v * 255f).roundToInt().coerceIn(0, 255)
        return "#%02X%02X%02X".format(c(red), c(green), c(blue))
    }
}
