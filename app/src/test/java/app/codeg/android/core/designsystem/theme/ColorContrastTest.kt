package app.codeg.android.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The palette's legibility, held as a number rather than an opinion.
 *
 * Every pair here is text (or a glyph) drawn on a surface the app actually draws it on. The
 * thresholds are WCAG 2.1 AA: 4.5:1 for body text, 3:1 for a graphical object. Several of
 * these were below it — the accent-filled send button's white arrow at 2.1:1 on the default
 * orange, the tertiary tint at 3.0:1 on the light canvas, and a green that reads on a
 * near-black transcript but disappears on a white one.
 */
class ColorContrastTest {

    private fun contrast(foreground: Color, background: Color): Double {
        val a = foreground.luminance().toDouble()
        val b = background.luminance().toDouble()
        val lighter = maxOf(a, b)
        val darker = minOf(a, b)
        return (lighter + 0.05) / (darker + 0.05)
    }

    private fun assertReadable(what: String, foreground: Color, background: Color, atLeast: Double = 4.5) {
        val ratio = contrast(foreground, background)
        assertTrue(
            "$what: ${"%.2f".format(ratio)}:1 is below ${"%.1f".format(atLeast)}:1",
            ratio >= atLeast,
        )
    }

    /** Every palette in both modes: the inks on each surface the app puts them on. */
    @Test
    fun `every palette keeps its text legible on every surface`() {
        for (dark in listOf(true, false)) {
            for (palette in AccentPalette.entries) {
                val colors = codegColors(dark, palette)
                val where = "${palette.id} ${if (dark) "dark" else "light"}"
                for (surface in surfaces(colors)) {
                    assertReadable("$where primary on ${surface.first}", colors.textPrimary, surface.second, 4.5)
                    assertReadable("$where secondary on ${surface.first}", colors.textSecondary, surface.second, 4.5)
                    assertReadable("$where tertiary on ${surface.first}", colors.textTertiary, surface.second, 4.5)
                    assertReadable("$where danger on ${surface.first}", colors.danger, surface.second, 4.5)
                }
                // The fill/glyph pairing is its own requirement with its own derivation — see
                // [AccentFillTest]. The tint above is not held to it: it is a label and a
                // border, chosen to be bright on the dark canvas.
            }
        }
    }

    /**
     * The surfaces as they are SEEN. `codeSurface` is a translucent tint of the canvas, so
     * measuring the tint's own channels would measure black — the composited result is the
     * thing text is drawn on.
     */
    private fun surfaces(colors: CodegColors): List<Pair<String, Color>> = listOf(
        "bg" to colors.bg,
        "elevated" to colors.bgElevated,
        "code" to colors.codeSurface.compositeOver(colors.bg),
    )

    /** The states that only ever appear on the transcript's own surfaces. */
    @Test
    fun `success and warning read on the surfaces that carry them`() {
        for (dark in listOf(true, false)) {
            val colors = codegColors(dark, AccentPalette.DEFAULT)
            val where = if (dark) "dark" else "light"
            assertReadable("$where success on bg", colors.success, colors.bg, 4.5)
            assertReadable("$where success on elevated", colors.success, colors.bgElevated, 4.5)
            assertReadable("$where warning on bg", colors.warning, colors.bg, 4.5)
            assertReadable("$where warning on elevated", colors.warning, colors.bgElevated, 4.5)
        }
    }

    /** A diff sits on `codeSurface`, which is its own tint of the canvas in both modes. */
    @Test
    fun `a diff's added and removed lines read on the code surface`() {
        for (dark in listOf(true, false)) {
            val colors = codegColors(dark, AccentPalette.DEFAULT)
            val where = if (dark) "dark" else "light"
            val code = colors.codeSurface.compositeOver(colors.bg)
            assertReadable("$where diffAdded", colors.diffAdded, code, 4.5)
            assertReadable("$where diffDeleted", colors.diffDeleted, code, 4.5)
        }
    }

    /**
     * The tint is the palette's own colour, unchanged: the soft washes, borders and outlines
     * ride it, and those are decoration. What is written ON the accent is a different
     * question, answered by the fill — see [AccentFillTest].
     */
    @Test
    fun `the tint is exactly the palette entry`() {
        for (dark in listOf(true, false)) {
            for (palette in AccentPalette.entries) {
                val colors = codegColors(dark, palette)
                assertEquals(
                    "${palette.id} ${if (dark) "dark" else "light"}",
                    palette.resolve(dark),
                    colors.accent,
                )
            }
        }
    }
}
