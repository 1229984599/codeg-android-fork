package app.codeg.android.feature.server

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import app.codeg.android.R
import app.codeg.android.core.designsystem.component.CodegTextField
import app.codeg.android.core.designsystem.component.PrimaryButton
import app.codeg.android.core.designsystem.component.SecretField
import app.codeg.android.core.designsystem.theme.CodegTheme
import app.codeg.android.feature.sessiondetail.rendering.ToolWarning

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerEditorScreen(
    onDone: () -> Unit,
    viewModel: ServerEditorViewModel = hiltViewModel(),
) {
    val colors = CodegTheme.colors
    var confirmingDiscard by remember { mutableStateOf(false) }

    // What the form says about the address: a refusal, or the plain-HTTP notice.
    val urlProblem = remember(viewModel.url) { ServerUrl.problem(viewModel.url) }
    val cleartext = urlProblem == null && ServerUrl.isCleartext(viewModel.url)
    val urlMessage = urlProblem?.let { stringResource(it.messageRes) }

    // Leaving with unsaved edits: these fields are the only copy of what was typed.
    val leave: () -> Unit = { if (viewModel.hasUnsavedChanges) confirmingDiscard = true else onDone() }

    Scaffold(
        containerColor = Color.Transparent,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (viewModel.isEditing) R.string.server_edit else R.string.server_add))
                },
                navigationIcon = {
                    IconButton(onClick = leave) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_cancel), tint = colors.textSecondary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = colors.textPrimary,
                ),
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SectionHeader(stringResource(R.string.server_section_connection))
            // `Next` walks the form: the keyboard's action key goes on to the field below.
            CodegTextField(
                value = viewModel.name,
                onValueChange = viewModel::onNameChange,
                label = stringResource(R.string.server_name),
                imeAction = ImeAction.Next,
            )
            CodegTextField(
                value = viewModel.url,
                onValueChange = viewModel::onUrlChange,
                label = stringResource(R.string.server_url),
                placeholder = stringResource(R.string.server_url_placeholder),
                keyboardType = KeyboardType.Uri,
                mono = true,
                message = urlMessage,
                isError = urlProblem != null,
                imeAction = ImeAction.Next,
            )
            if (cleartext) CleartextNotice()

            SectionHeader(stringResource(R.string.server_section_auth))
            SecretField(
                value = viewModel.token,
                onValueChange = viewModel::onTokenChange,
                label = stringResource(R.string.server_token),
                message = stringResource(R.string.server_save_failed).takeIf { viewModel.saveError },
                isError = viewModel.saveError,
                imeAction = ImeAction.Done,
            )

            PrimaryButton(
                text = stringResource(R.string.server_test_connection),
                onClick = viewModel::testConnection,
                loading = viewModel.test is TestState.Testing,
                enabled = viewModel.canTest,
            )
            when (val test = viewModel.test) {
                is TestState.Success -> Text(
                    stringResource(R.string.server_connection_ok, test.version),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.success,
                    fontFamily = FontFamily.Monospace,
                )
                is TestState.Failure -> Text(
                    stringResource(R.string.server_connection_failed, test.message),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.danger,
                )
                else -> Unit
            }

            PrimaryButton(
                text = stringResource(R.string.server_save),
                onClick = { viewModel.save(onDone) },
                enabled = viewModel.canSave,
            )
        }
    }

    if (confirmingDiscard) {
        AlertDialog(
            onDismissRequest = { confirmingDiscard = false },
            containerColor = colors.bgElevated,
            title = { Text(stringResource(R.string.server_discard_title), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.server_discard_message), color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = { confirmingDiscard = false; onDone() }) {
                    Text(stringResource(R.string.server_discard_confirm), color = colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDiscard = false }) {
                    Text(stringResource(R.string.common_cancel), color = colors.textSecondary)
                }
            },
        )
    }
}

/**
 * The token rides on every request to this address, so a plain-HTTP one is worth saying out
 * loud — but not worth refusing: a codeg server on a home LAN is what this app is usually
 * pointed at, and it has no certificate.
 */
@Composable
private fun CleartextNotice() {
    val colors = CodegTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(ToolWarning.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(Icons.Rounded.LockOpen, contentDescription = null, tint = ToolWarning, modifier = Modifier.padding(top = 2.dp).size(16.dp))
        Text(
            stringResource(R.string.server_url_cleartext),
            fontSize = 12.sp,
            color = colors.textSecondary,
            modifier = Modifier.weight(1f),
        )
    }
}

/** The same green the transcript uses for a settled state. */
@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = CodegTheme.colors.textTertiary,
        modifier = Modifier.padding(start = 4.dp),
    )
}
