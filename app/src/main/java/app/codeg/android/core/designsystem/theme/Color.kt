package app.codeg.android.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * User-selectable accent palettes, ported from the iOS `AccentPalette`. Each has
 * a dark-mode and light-mode fill. The default is [ORANGE], matching iOS.
 */
enum class AccentPalette(val id: String, val dark: Color, val light: Color) {
    MINT("mint", Color(0xFF66E0B3), Color(0xFF0F946B)),
    BLUE("blue", Color(0xFF63A8FF), Color(0xFF0073EB)),
    INDIGO("indigo", Color(0xFF8F99FC), Color(0xFF4A4FDB)),
    PURPLE("purple", Color(0xFFC28CFF), Color(0xFF8542D4)),
    PINK("pink", Color(0xFFFF73B5), Color(0xFFDB297D)),
    ORANGE("orange", Color(0xFFFF9E4D), Color(0xFFD96B0D)),
    TEAL("teal", Color(0xFF4DD1DB), Color(0xFF008594)),
    RED("red", Color(0xFFFF7373), Color(0xFFD13033));

    fun resolve(isDark: Boolean): Color = if (isDark) dark else light

    companion object {
        val DEFAULT = ORANGE
        val all: List<AccentPalette> = entries
        fun from(id: String?): AccentPalette = entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * The full set of semantic colours used across the app, ported from the iOS
 * `Theme`. Provided via `LocalCodegColors`; resolved for the active mode +
 * accent by [codegColors].
 */
@Immutable
data class CodegColors(
    val isDark: Boolean,
    val bg: Color,
    val bgElevated: Color,
    val surfaceStroke: Color,
    val hairline: Color,
    val codeSurface: Color,
    val rail: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val danger: Color,
    val accent: Color,
    val onAccent: Color,
    val accentDim: Color,
    /** A settled, successful state: a tool that finished, a copy that landed, a green line. */
    val success: Color,
    /** Something is waiting on the reader: a plan, an approval, a plain-HTTP address. */
    val warning: Color,
    /** An added line in a diff. Its own pair, since a diff sits on [codeSurface]. */
    val diffAdded: Color,
    /** A removed line in a diff. */
    val diffDeleted: Color,
)

/**
 * Build the colour set for the given mode + accent (iOS `Theme.swift` values).
 *
 * The two text tints are held to WCAG AA (4.5:1) against the surfaces they are drawn on —
 * `bg`, `bgElevated` and `codeSurface`. Tertiary is the tempting one to leave dim, since it
 * is only ever timestamps and hints; it is also small text, which is exactly what the
 * threshold exists for. Success and warning come in two strengths for the same reason: a
 * green that reads on a near-black transcript ([CodegSuccessDark]) is barely visible on a
 * white one.
 */
fun codegColors(isDark: Boolean, accent: AccentPalette): CodegColors {
    val accentColor = accent.resolve(isDark)
    return if (isDark) {
        CodegColors(
            isDark = true,
            bg = Color(0xFF0A0B0D),
            bgElevated = Color(0xFF141619),
            surfaceStroke = Color.White.copy(alpha = 0.09f),
            hairline = Color.White.copy(alpha = 0.055f),
            codeSurface = Color.Black.copy(alpha = 0.30f),
            rail = Color.White.copy(alpha = 0.16f),
            textPrimary = Color(0xFFF7F7F7),
            textSecondary = Color(0xFFA3A3A3),
            textTertiary = CodegTextTertiaryDark,
            danger = Color(0xFFF57575),
            accent = accentColor,
            onAccent = onAccentColor(accentColor),
            accentDim = accentColor.copy(alpha = 0.16f),
            success = CodegSuccessDark,
            warning = CodegWarningDark,
            diffAdded = CodegDiffAddedDark,
            diffDeleted = CodegDiffDeletedDark,
        )
    } else {
        CodegColors(
            isDark = false,
            bg = Color(0xFFF2F4F6),
            bgElevated = Color(0xFFFFFFFF),
            surfaceStroke = Color.Black.copy(alpha = 0.10f),
            hairline = Color.Black.copy(alpha = 0.07f),
            codeSurface = Color.Black.copy(alpha = 0.045f),
            rail = Color.Black.copy(alpha = 0.20f),
            textPrimary = Color(0xFF1C1C1C),
            textSecondary = Color(0xFF404040),
            textTertiary = CodegTextTertiaryLight,
            danger = CodegDangerLight,
            accent = accentColor,
            onAccent = onAccentColor(accentColor),
            accentDim = accentColor.copy(alpha = 0.16f),
            success = CodegSuccessLight,
            warning = CodegWarningLight,
            diffAdded = CodegDiffAddedLight,
            diffDeleted = CodegDiffDeletedLight,
        )
    }
}

/** 5.3:1 on the elevated surface, 5.7:1 on the canvas. */
val CodegTextTertiaryDark = Color(0xFF8A8A8A)
/** 4.6:1 on the light code surface, 4.8:1 on white — the dimmest ink on either canvas. */
val CodegTextTertiaryLight = Color(0xFF686868)

/** 10.8:1 on the dark canvas; 1.8:1 on a white one, which is why it is dark-mode only. */
val CodegSuccessDark = Color(0xFF85D18F)

/** 4.9:1 on the light canvas. */
val CodegSuccessLight = Color(0xFF1F7A44)

/** 8.9:1 on the dark canvas. */
val CodegWarningDark = Color(0xFFE0A33A)

/** 4.5:1 on the light canvas. */
val CodegWarningLight = Color(0xFF9A6400)

/** 9.6:1 on the dark code surface. */
val CodegDiffAddedDark = Color(0xFF8CE69E)

/** 7.5:1 on the dark code surface. */
val CodegDiffDeletedDark = Color(0xFFF58585)

/** 5.3:1 on the light code surface — the old `#CC2E2E` came in at 4.3:1. */
val CodegDangerLight = Color(0xFFB91C1C)

/** 5.5:1 on the light code surface. */
val CodegDiffAddedLight = Color(0xFF146A2E)

/** 4.9:1 on the light code surface. */
val CodegDiffDeletedLight = Color(0xFFC11F2B)

/**
 * Black or white text/icon on a filled accent, chosen by luminance.
 *
 * The threshold is the luminance at which the two are equally readable, given the ink is
 * [CodegOnAccentDark] rather than pure black: 1.05 / (L + 0.05) = (L + 0.05) / 0.055, i.e.
 * L ≈ 0.19. It used to be 0.6, which handed white to every palette in [AccentPalette] — the
 * default orange takes it at 2.1:1, making the send button's arrow the least legible thing on
 * the screen. At the crossover either choice clears 4.3:1, so no palette is left short.
 */
private fun onAccentColor(accent: Color): Color =
    if (accent.luminance() > ON_ACCENT_DARK_TEXT_ABOVE) CodegOnAccentDark else Color.White

private const val ON_ACCENT_DARK_TEXT_ABOVE = 0.19f

/** Near-black rather than pure black, so it reads as the app's ink and not as a hole. */
val CodegOnAccentDark = Color(0xFF0F0F0F)

/** The cool indigo glow used in the app background (iOS `CodegBackground`). */
val CodegGlowCool = Color(0xFF4D6BF2)
