package app.codeg.android.feature.sessiondetail.interactive

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.codeg.android.R
import app.codeg.android.core.designsystem.theme.CodegTheme

/**
 * Whether a blocking card (permission, question, plan) shows its body.
 *
 * [keyboardUp] is the screen's reading of the soft keyboard: a card asks for an answer while the
 * keyboard takes a third of the screen, so the body folds away and leaves the transcript its
 * room. A tap opens it ([BlockingBodyFolded]); the keyboard going down opens it again. [key]
 * is what the card is about — a new request starts from the keyboard's reading, not the old
 * card's choice.
 */
@Composable
internal fun rememberBlockingBody(key: Any?, keyboardUp: Boolean): MutableState<Boolean> {
    val expanded = remember(key) { mutableStateOf(!keyboardUp) }
    LaunchedEffect(key, keyboardUp) { expanded.value = !keyboardUp }
    return expanded
}

/**
 * The folded body's stand-in: one line of what the card is about ([summary], when it has one)
 * and the tap that opens it. A real touch target — the card's own buttons are all that is left
 * of it, and they are what the turn is waiting on.
 */
@Composable
internal fun BlockingBodyFolded(summary: String?, onExpand: () -> Unit) {
    val colors = CodegTheme.colors
    val label = stringResource(R.string.blocking_show_details)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable(role = Role.Button, onClickLabel = label, onClick = onExpand)
            .heightIn(min = 44.dp)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = summary?.takeIf { it.isNotBlank() } ?: label,
            fontSize = 12.sp,
            color = colors.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(Icons.Rounded.ExpandMore, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
    }
}
