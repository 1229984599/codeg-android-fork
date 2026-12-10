package app.codeg.android.core.designsystem.component

import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import app.codeg.android.core.designsystem.theme.CodegTheme

/**
 * The app's switch colours, defined once.
 *
 * Twenty-one copies of `SwitchDefaults.colors(checkedTrackColor = accent, checkedThumbColor =
 * onAccent)` is how the pastel accent ended up under a white thumb — 2:1 on the dark canvas,
 * well below the 3:1 a control's own shape is held to. The track takes [CodegColors.accentFill]
 * instead: the same hue, deep enough that the thumb reads on it, which is also what a Material
 * switch is supposed to look like.
 */
@Composable
fun codegSwitchColors(): SwitchColors = SwitchDefaults.colors(
    checkedThumbColor = CodegTheme.colors.onAccent,
    checkedTrackColor = CodegTheme.colors.accentFill,
    checkedBorderColor = CodegTheme.colors.accentFill,
)
