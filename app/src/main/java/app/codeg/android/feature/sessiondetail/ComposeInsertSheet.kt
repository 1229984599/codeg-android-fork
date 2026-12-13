package app.codeg.android.feature.sessiondetail

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.StringRes
import app.codeg.android.R
import app.codeg.android.core.designsystem.theme.CodegTheme
import app.codeg.android.core.model.AgentType
import app.codeg.android.core.model.AvailableCommandInfo
import app.codeg.android.core.model.ExpertInstallStatus
import app.codeg.android.core.model.ExpertLinkState
import app.codeg.android.core.model.ExpertListItem
import app.codeg.android.core.model.QuickMessage

/** Draft transforms for the compose "+" inserts. Port of iOS `ComposeInsertModel`. */
object ComposeInsert {
    fun appendMessage(content: String, draft: String): String =
        if (draft.isBlank()) content else "${draft.trimEnd()} $content"

    /**
     * What an advertised command runs as. Codex advertises its skills as commands NAMED
     * `$<skill>`, where the `$` is the invocation prefix itself; every other command runs as
     * `/<name>`. Port of the web's `commandInvocationToken`.
     */
    fun invocationToken(name: String): String = if (name.startsWith("$")) name else "/$name"

    fun appendCommand(name: String, draft: String): String {
        val token = invocationToken(name)
        return if (draft.isBlank()) "$token " else "${draft.trimEnd()} $token "
    }

    /** Prepend `<prefix><id> `, replacing a leading expert mention if its id is known. */
    fun applyExpert(id: String, draft: String, agent: AgentType, knownIds: Set<String>): String {
        val prefix = if (agent == AgentType.CODEX) "$" else "/"
        val regex = Regex("^" + Regex.escape(prefix) + "([A-Za-z0-9_-]+)\\s+([\\s\\S]*)$")
        val rest = regex.find(draft)?.let { m -> if (knownIds.contains(m.groupValues[1])) m.groupValues[2] else null } ?: draft
        return if (rest.isBlank()) "$prefix$id " else "$prefix$id ${rest.trimStart()}"
    }

    /**
     * The catalog's experts linked to [agent] through Codeg (`linked_to_codeg`), in catalog
     * order, and every catalog id. An expert whose name a skill of the user's took is linked
     * elsewhere, so it drops out on its own.
     */
    fun expertsFor(
        agent: AgentType,
        catalog: List<ExpertListItem>,
        statuses: List<ExpertInstallStatus>,
    ): ExpertsForInsert {
        val linked = statuses
            .filter { it.agentType == agent && it.state == ExpertLinkState.LINKED_TO_CODEG }
            .mapTo(HashSet()) { it.expertId }
        return ExpertsForInsert(catalog.filter { it.id in linked }, catalog.mapTo(HashSet()) { it.id })
    }
}

/** The compose "+" expert list: what can be inserted, and every id a mention may name. */
data class ExpertsForInsert(val items: List<ExpertListItem>, val knownIds: Set<String>)

/** One of the sheet's lists. The three tiles above it are not lists — each hands off to a
 *  system app (camera, gallery, files) and comes back through the screen's launchers. */
private enum class InsertSource { QUICK, EXPERTS, SKILLS }

/**
 * What the compose "+" opens.
 *
 * Two halves, like the sheet it was modelled on: what goes INTO the draft from outside it — the
 * camera, the gallery, the system file picker, any file type — then the agent's own catalog:
 * quick messages, experts, skills. Whichever row is picked renders its list under the rows, so
 * the whole sheet is one screen rather than a stack of pages.
 *
 * The tiles are pickers, not sources: nothing in this sheet renders a photo. A picked image joins
 * the composer's attachments, a small text file is inlined into the draft, and the rest is
 * reported — all of that is the screen's, which owns the launchers and the draft (`PickedFile`).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposeInsertSheet(
    viewModel: SessionDetailViewModel,
    onInsert: ((String) -> String) -> Unit,
    onDismiss: () -> Unit,
    /** The camera app, through this app's own provider. Null hides the tile. */
    onTakePhoto: (() -> Unit)? = null,
    /** The gallery. Null hides the tile. */
    onPickImages: (() -> Unit)? = null,
    /** The system file picker, any type: what can actually be sent is [PickedFile]'s business. */
    onPickFile: (() -> Unit)? = null,
) {
    val colors = CodegTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var source by remember { mutableStateOf<InsertSource?>(InsertSource.QUICK) }
    var loading by remember { mutableStateOf(true) }
    var quick by remember { mutableStateOf<List<QuickMessage>>(emptyList()) }
    var experts by remember { mutableStateOf<List<ExpertListItem>>(emptyList()) }
    var expertsFailed by remember { mutableStateOf(false) }
    var reloadExperts by remember { mutableStateOf(0) }
    var commands by remember { mutableStateOf<List<AvailableCommandInfo>>(emptyList()) }
    var knownIds by remember { mutableStateOf<Set<String>>(emptySet()) }
    var query by remember { mutableStateOf("") }

    LaunchedEffect(source, reloadExperts) {
        loading = true
        when (source) {
            InsertSource.QUICK -> quick = viewModel.loadQuickMessages()
            InsertSource.EXPERTS -> viewModel.loadExpertsForInsert()
                .onSuccess { experts = it.items; knownIds = it.knownIds; expertsFailed = false }
                .onFailure { experts = emptyList(); expertsFailed = true }
            InsertSource.SKILLS -> commands = viewModel.loadSlashCommands()
            null -> Unit
        }
        loading = false
    }

    // A fresh list starts unfiltered: the box filters what is under it, and it is not under the
    // list that was there before.
    LaunchedEffect(source) { query = "" }

    val needle = query.trim().lowercase()
    val filteredQuick = remember(quick, needle) {
        quick.filter { needle.isEmpty() || it.title.contains(needle, true) || it.content.contains(needle, true) }
    }
    val filteredExperts = remember(experts, needle) {
        experts.filter { needle.isEmpty() || it.metadata.title().contains(needle, true) || it.metadata.desc().contains(needle, true) }
    }
    val filteredCommands = remember(commands, needle) {
        commands.filter { needle.isEmpty() || it.name.contains(needle, true) || (it.description ?: "").contains(needle, true) }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState, containerColor = colors.bgElevated) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // What comes from outside the draft: the three system pickers.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (onTakePhoto != null) {
                    InsertTile(Icons.Rounded.PhotoCamera, stringResource(R.string.compose_take_photo), selected = false, onClick = onTakePhoto)
                }
                if (onPickImages != null) {
                    InsertTile(Icons.Rounded.Image, stringResource(R.string.compose_add_photo), selected = false, onClick = onPickImages)
                }
                if (onPickFile != null) {
                    InsertTile(Icons.Rounded.AttachFile, stringResource(R.string.compose_add_file), selected = false, onClick = onPickFile)
                }
            }

            InsertSourceRow(stringResource(R.string.insert_quick_messages), source == InsertSource.QUICK) { source = InsertSource.QUICK }
            InsertSourceRow(stringResource(R.string.insert_experts), source == InsertSource.EXPERTS) { source = InsertSource.EXPERTS }
            InsertSourceRow(stringResource(R.string.insert_skills), source == InsertSource.SKILLS) { source = InsertSource.SKILLS }

            // The filter. A catalog is not a menu: skills run to dozens, and the expert list is
            // whatever the server holds, so picking by thumb is not picking at all.
            if (source != null) {
                InsertSearchField(query, { query = it })
            }

            Box(Modifier.fillMaxWidth().padding(top = 4.dp).heightIn(min = 120.dp, max = 380.dp)) {
                when {
                    loading -> Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.accent)
                    }
                    source == InsertSource.QUICK -> InsertList(
                        filteredQuick.isEmpty(),
                        insertEmptyText(R.string.insert_empty_quick, quick.isEmpty(), query.trim()),
                    ) {
                        items(filteredQuick, key = { it.id }) { qm ->
                            InsertRow(qm.title.ifEmpty { qm.content }, qm.content) {
                                onInsert { draft -> ComposeInsert.appendMessage(qm.content, draft) }; onDismiss()
                            }
                        }
                    }
                    source == InsertSource.EXPERTS && expertsFailed -> Column(
                        Modifier.fillMaxWidth().padding(40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(stringResource(R.string.compose_experts_load_failed), fontSize = 13.sp, color = colors.danger)
                        Text(
                            stringResource(R.string.common_retry), fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            color = colors.accent, modifier = Modifier.clickable { reloadExperts++ },
                        )
                    }
                    source == InsertSource.EXPERTS -> InsertList(
                        filteredExperts.isEmpty(),
                        insertEmptyText(R.string.insert_empty_experts, experts.isEmpty(), query.trim()),
                    ) {
                        items(filteredExperts, key = { it.id }) { ex ->
                            InsertRow(ex.metadata.title(), ex.metadata.desc()) {
                                onInsert { draft -> ComposeInsert.applyExpert(ex.id, draft, viewModel.agentForInsert, knownIds) }; onDismiss()
                            }
                        }
                    }
                    else -> InsertList(
                        filteredCommands.isEmpty(),
                        insertEmptyText(R.string.insert_empty_commands, commands.isEmpty(), query.trim()),
                    ) {
                        items(filteredCommands, key = { it.name }) { cmd ->
                            InsertRow(ComposeInsert.invocationToken(cmd.name), cmd.description ?: "", mono = true) {
                                onInsert { draft -> ComposeInsert.appendCommand(cmd.name, draft) }; onDismiss()
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The list's "nothing here" line: an empty catalog and an empty FILTER say different things. */
@Composable
private fun insertEmptyText(@StringRes emptyList: Int, sourceEmpty: Boolean, needle: String): String =
    if (sourceEmpty) stringResource(emptyList) else stringResource(R.string.insert_no_matches, needle)

/** The filter above the list: matches the row's own text, which is all the row shows. */
@Composable
private fun InsertSearchField(query: String, onQuery: (String) -> Unit) {
    val colors = CodegTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.codeSurface)
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Rounded.Search, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
        Box(Modifier.weight(1f).padding(vertical = 12.dp)) {
            if (query.isEmpty()) {
                Text(stringResource(R.string.insert_search), fontSize = 14.sp, color = colors.textTertiary)
            }
            BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = TextStyle(fontSize = 14.sp, color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(R.string.compose_clear),
                tint = colors.textTertiary,
                modifier = Modifier
                    .size(20.dp)
                    .clickable { onQuery("") },
            )
        }
    }
}

/** One of the sheet's two attachment tiles: a glyph over its label, in a soft square. */
@Composable
private fun RowScope.InsertTile(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = CodegTheme.colors
    SurfaceTile(selected, Modifier.weight(1f), onClick) {
        Icon(icon, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(22.dp))
        Text(label, fontSize = 12.sp, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun SurfaceTile(
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = CodegTheme.colors
    Column(
        modifier
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.accent.copy(alpha = 0.14f) else colors.codeSurface)
            .border(
                0.5.dp,
                if (selected) colors.accent else colors.surfaceStroke,
                RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        content()
    }
}

/** The sheet's list rows: what each source holds, and the chevron that puts it on screen. */
@Composable
private fun InsertSourceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = CodegTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            label,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.accent else colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun InsertList(empty: Boolean, emptyText: String, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    val colors = CodegTheme.colors
    if (empty) {
        Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) { Text(emptyText, fontSize = 13.sp, color = colors.textTertiary) }
    } else {
        LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp), content = content)
    }
}

@Composable
private fun InsertRow(title: String, subtitle: String, mono: Boolean = false, onClick: () -> Unit) {
    val colors = CodegTheme.colors
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onClick() }.padding(horizontal = 10.dp, vertical = 11.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = colors.textPrimary, fontFamily = if (mono) FontFamily.Monospace else FontFamily.Default, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (subtitle.isNotEmpty()) Text(subtitle, fontSize = 12.sp, color = colors.textTertiary, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}
