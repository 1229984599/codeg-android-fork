package app.codeg.android.core.designsystem.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.sp
import app.codeg.android.R
import app.codeg.android.core.designsystem.theme.CodegTheme

/** A labelled single-line text field themed to the app palette. */
@Composable
fun CodegTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    mono: Boolean = false,
    singleLine: Boolean = true,
    /** Sits under the field: why it was refused, or what to know about what was typed. */
    message: String? = null,
    /** [message] is a refusal rather than a note. */
    isError: Boolean = false,
    /** The keyboard's action key, so a form can be walked with it instead of tapped. */
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
) {
    val colors = CodegTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { { Text(it) } },
        singleLine = singleLine,
        isError = isError,
        supportingText = message?.let {
            { Text(it, fontSize = 12.sp, color = if (isError) colors.danger else colors.textTertiary) }
        },
        textStyle = if (mono) TextStyle(fontFamily = FontFamily.Monospace) else TextStyle.Default,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        // Left to Compose when no callback is given, so `Next` keeps walking the form.
        keyboardActions = imeActions(onImeAction),
        modifier = modifier.fillMaxWidth(),
        colors = fieldColors(isError),
    )
}

/** Token entry: masked by default with a show/hide toggle, monospaced (iOS `SecretField`). */
@Composable
fun SecretField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    isError: Boolean = false,
    imeAction: ImeAction = ImeAction.Default,
    onImeAction: (() -> Unit)? = null,
) {
    var visible by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        isError = isError,
        supportingText = message?.let {
            { Text(it, fontSize = 12.sp, color = if (isError) CodegTheme.colors.danger else CodegTheme.colors.textTertiary) }
        },
        textStyle = TextStyle(fontFamily = FontFamily.Monospace),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
        keyboardActions = imeActions(onImeAction),
        trailingIcon = {
            IconButton(onClick = { visible = !visible }) {
                Icon(
                    imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                    contentDescription = stringResource(if (visible) R.string.field_hide_secret else R.string.field_show_secret),
                    tint = CodegTheme.colors.textTertiary,
                )
            }
        },
        modifier = modifier.fillMaxWidth(),
        colors = fieldColors(isError),
    )
}

@Composable
private fun fieldColors(isError: Boolean = false) = OutlinedTextFieldDefaults.colors(    focusedBorderColor = if (isError) CodegTheme.colors.danger else CodegTheme.colors.accent,
    unfocusedBorderColor = if (isError) CodegTheme.colors.danger else CodegTheme.colors.surfaceStroke,
    focusedLabelColor = if (isError) CodegTheme.colors.danger else CodegTheme.colors.accent,
    unfocusedLabelColor = if (isError) CodegTheme.colors.danger else CodegTheme.colors.textTertiary,
    errorBorderColor = CodegTheme.colors.danger,
    errorLabelColor = CodegTheme.colors.danger,
    cursorColor = CodegTheme.colors.accent,
    focusedTextColor = CodegTheme.colors.textPrimary,
    unfocusedTextColor = CodegTheme.colors.textPrimary,
)

/**
 * The action-key handlers of a field that was given one. Null [action] leaves Compose's own
 * behaviour in place — which is what a form wants from `Next`: it moves to the field below.
 */
private fun imeActions(action: (() -> Unit)?): KeyboardActions =
    if (action == null) {
        KeyboardActions.Default
    } else {
        KeyboardActions(
            onNext = { action() },
            onDone = { action() },
            onGo = { action() },
            onSend = { action() },
            onSearch = { action() },
        )
    }
