package app.codeg.android.feature.sessiondetail

import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import app.codeg.android.R
import app.codeg.android.core.designsystem.theme.CodegTheme
import kotlinx.coroutines.delay

/**
 * The composer given the whole screen: the bar's own field stops at three lines, which makes a
 * long prompt awkward to review. Edits the same draft (every keystroke goes straight back to
 * the caller), with the send action in the header and a character count at the foot.
 */
@Composable
fun FullScreenComposerDialog(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onDismiss: () -> Unit,
    canSend: Boolean,
) {
    val colors = CodegTheme.colors
    val view = LocalView.current
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    var field by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }

    // The dialog's own window does not inherit adjustResize; without this the keyboard covers
    // the bottom of the editor.
    DisposableEffect(view) {
        val window = (view.parent as? DialogWindowProvider)?.window
        window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        onDispose { }
    }
    LaunchedEffect(Unit) {
        focus.requestFocus()
        delay(120)
        keyboard?.show()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = colors.bg) {
            Column(Modifier.fillMaxSize().imePadding().statusBarsPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.image_viewer_close),
                            tint = colors.textSecondary,
                        )
                    }
                    Text(
                        stringResource(R.string.composer_fullscreen_title),
                        modifier = Modifier.weight(1f),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    TextButton(onClick = { if (canSend) { onSend(); onDismiss() } }, enabled = canSend) {
                        Text(
                            stringResource(R.string.composer_send),
                            color = if (canSend) colors.accent else colors.textTertiary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
                HorizontalDivider(color = colors.hairline)
                BasicTextField(
                    value = field,
                    onValueChange = { next ->
                        field = next
                        if (next.text != text) onTextChange(next.text)
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(16.dp).focusRequester(focus),
                    textStyle = androidx.compose.material3.MaterialTheme.typography.bodyLarge.copy(
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    decorationBox = { inner ->
                        if (field.text.isEmpty()) {
                            Text(
                                stringResource(R.string.compose_message_placeholder),
                                color = colors.textTertiary,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                            )
                        }
                        inner()
                    },
                )
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(R.string.composer_chars, field.text.length),
                        color = colors.textTertiary,
                        fontSize = 12.sp,
                    )
                }
            }
        }
    }
}