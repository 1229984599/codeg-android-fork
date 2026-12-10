package app.codeg.android.core.designsystem.component

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A [touch] dp square hit area for a control that is laid out at [size] dp: the control is
 * measured at [touch] but reports [size] to its parent, so a small icon in a tight row keeps
 * the row's height and still takes taps from a real target.
 *
 * Compose hit-tests a child outside its parent's bounds as long as nothing on the way clips,
 * so keep the overhang clear of other controls — and off anything that takes taps of its own
 * (selectable text, a sibling button).
 *
 * The measured side is clamped to what the parent actually allows. Measuring at a fixed 44dp
 * regardless would break the one contract a layout modifier must keep — a child never reports
 * more than its constraints — and the parent's own layout is what pays for it: a row that
 * hands this 24dp of width and gets 44 back overflows its bounds and drags whatever sits
 * beside it out of place.
 */
fun Modifier.touchTarget(size: Dp, touch: Dp = 44.dp): Modifier = layout { measurable, constraints ->
    val wanted = touch.roundToPx()
    val side = wanted.coerceAtMost(constraints.maxWidth).coerceAtMost(constraints.maxHeight)
    val placeable = measurable.measure(Constraints.fixed(side, side))
    val reported = size.roundToPx().coerceAtMost(constraints.maxWidth).coerceAtMost(constraints.maxHeight)
    layout(reported, reported) {
        placeable.place((reported - side) / 2, (reported - side) / 2)
    }
}
