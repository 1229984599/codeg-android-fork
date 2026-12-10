package app.codeg.android.core.designsystem.theme

import app.codeg.android.core.designsystem.theme.ColorTone.contrastRatio
import app.codeg.android.core.designsystem.theme.ColorTone.hex
import app.codeg.android.core.designsystem.theme.ColorTone.hueDegrees
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The accent as a FILL, which is a different job from the accent as a tint.
 *
 * A palette entry is chosen as a label or a border on the canvas: bright on the dark one,
 * deep on the light one. Filling a button with it and writing on top is a second requirement
 * the entry was never picked for, and the pastels failed it hard — white on `#FF9E4D` is
 * 2.05:1. Rather than give those buttons a black glyph (legible, and what the first attempt
 * did), [CodegColors.accentFill] is the same HUE at a lightness white reads on, so the button
 * keeps its colour and its glyph stays white.
 */
class AccentFillTest {

    @Test
    fun `every fill takes a white glyph at AA`() {
        for (dark in listOf(true, false)) {
            for (palette in AccentPalette.entries) {
                val colors = codegColors(dark, palette)
                val ratio = contrastRatio(colors.onAccent, colors.accentFill)
                assertTrue(
                    "${palette.id} ${if (dark) "dark" else "light"}: white on ${colors.accentFill.hex()} " +
                        "is ${"%.2f".format(ratio)}:1",
                    ratio >= 4.5,
                )
            }
        }
    }

    /** The point of deriving it: a uniformly darkened grey would pass the ratio and lose the app. */
    @Test
    fun `a fill keeps its accent's hue`() {
        for (dark in listOf(true, false)) {
            for (palette in AccentPalette.entries) {
                val colors = codegColors(dark, palette)
                val drift = kotlin.math.abs(hue(colors.accentFill) - hue(colors.accent))
                // 360/0 wrap: an orange at 359° and one at 1° are one degree apart.
                val distance = minOf(drift, 360f - drift)
                assertTrue(
                    "${palette.id} ${if (dark) "dark" else "light"}: ${colors.accent.hex()} -> " +
                        "${colors.accentFill.hex()} moved ${"%.1f".format(distance)}°",
                    distance <= 1.5f,
                )
            }
        }
    }

    /**
     * A fill is only ever a fix: a palette that already clears the target under white is used
     * as it is, so the light-mode indigos and purples keep exactly the tone they were designed
     * with.
     */
    @Test
    fun `an accent that already reads under white is left alone`() {
        for (dark in listOf(true, false)) {
            for (palette in AccentPalette.entries) {
                val colors = codegColors(dark, palette)
                val alreadyReads = contrastRatio(Color.White, colors.accent) >= ACCENT_FILL_CONTRAST
                if (alreadyReads) {
                    assertEquals(
                        "${palette.id} ${if (dark) "dark" else "light"} was changed though it did not need it",
                        colors.accent.hex(),
                        colors.accentFill.hex(),
                    )
                }
            }
        }
    }

    /** Whatever it does to the hue, it never makes the fill harder to write on. */
    @Test
    fun `a fill is never worse than the bare accent`() {
        for (dark in listOf(true, false)) {
            for (palette in AccentPalette.entries) {
                val colors = codegColors(dark, palette)
                val before = contrastRatio(Color.White, colors.accent)
                val after = contrastRatio(Color.White, colors.accentFill)
                assertTrue(
                    "${palette.id} ${if (dark) "dark" else "light"}: ${colors.accent.hex()} " +
                        "${"%.2f".format(before)}:1 -> ${colors.accentFill.hex()} ${"%.2f".format(after)}:1",
                    after >= before - 1e-9,
                )
            }
        }
    }

    /** The tints are untouched by any of this: the soft washes still ride the designed colour. */
    @Test
    fun `the tint keeps the palette's own tone`() {
        for (dark in listOf(true, false)) {
            for (palette in AccentPalette.entries) {
                val colors = codegColors(dark, palette)
                assertEquals(palette.resolve(dark).hex(), colors.accent.hex())
            }
        }
    }

    private fun hue(color: Color): Float = color.hueDegrees()
}
