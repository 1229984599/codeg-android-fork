package app.codeg.android.feature.sessions

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.codeg.android.R
import app.codeg.android.core.datastore.ServerProfile
import app.codeg.android.core.designsystem.component.EmptyState
import app.codeg.android.core.designsystem.component.InlineError
import app.codeg.android.core.designsystem.component.LoadingView
import app.codeg.android.core.designsystem.theme.CodegTheme
import app.codeg.android.core.designsystem.theme.colorFromHex
import app.codeg.android.core.model.ConversationSummary
import app.codeg.android.feature.main.LocalBarsVisible
import app.codeg.android.feature.tags.TagFilter
import app.codeg.android.feature.tags.SessionStatusFilter
import app.codeg.android.feature.tags.matches
import app.codeg.android.feature.tags.TagFilterBar
import app.codeg.android.feature.tags.TagFilterSheet
import app.codeg.android.feature.tags.TagPickerSheet

/**
 * The Chats tab: the grouped session list for the selected server (Pinned /
 * per-folder / Other), a server switcher in the title, and a "New Task" action.
 *
 * The iOS card-zoom interaction is adapted to native **collapsible sections**: tap a
 * section header to fold/unfold its rows. The grouping itself is computed off the main
 * thread ([SessionListViewModel.sections]) and the list is virtualized with per-type
 * recycling, so a very large session list stays smooth.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionListScreen(
    servers: List<ServerProfile>,
    selectedId: String?,
    onSelectServer: (String) -> Unit,
    onManageServers: () -> Unit,
    onOpenConversation: (Int) -> Unit,
    onNewTask: () -> Unit,
    onManageTags: (() -> Unit)? = null,
    /** The conversation open beside the list (a wide screen's two-pane layout), drawn as selected. */
    selectedConversationId: Int? = null,
    /** Open the bookmarks of every conversation; null leaves the action out. */
    onOpenBookmarks: (() -> Unit)? = null,
    viewModel: SessionListViewModel = hiltViewModel(),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val sections by viewModel.sections.collectAsStateWithLifecycle()
    // Unread = the server bumped `updatedAt` after this device last opened it. A conversation
    // never opened here stays undotted, so a fresh install is not a field of dots.
    val lastOpened by viewModel.lastOpened.collectAsStateWithLifecycle()
    val unreadIds = remember(lastOpened, sections) {
        val ids = mutableSetOf<Int>()
        for (section in sections) {
            for (row in section.rows) {
                val opened = lastOpened[row.conversation.id] ?: continue
                if (row.conversation.updatedAt.toEpochMilli() > opened + 2_000) ids += row.conversation.id
            }
        }
        ids
    }
    // Collapsed section ids. In the composable (not the VM) so collapsing never
    // re-runs the grouping flow; rememberSaveable keeps the fold state across
    // rotation / process death.
    var collapsed by rememberSaveable { mutableStateOf(emptySet<String>()) }
    // The conversation whose "Move to" is open.
    var moving by remember { mutableStateOf<ConversationSummary?>(null) }
    // The conversation whose tags are being edited, and whether the tag filter is open.
    var tagging by remember { mutableStateOf<ConversationSummary?>(null) }
    // The conversation a swipe asked to delete: confirmed before it goes.
    var pendingDelete by remember { mutableStateOf<ConversationSummary?>(null) }
    var filtering by remember { mutableStateOf(false) }
    val filter = ui.activeFilter
    // Status filter (running / waiting for me / unread): this device's own view, so it is
    // session state, not saved with the server's tag filter.
    var statusFilter by rememberSaveable { mutableStateOf<SessionStatusFilter?>(null) }
    val attention = LocalAttention.current
    val shownSections = remember(sections, statusFilter, attention, unreadIds) {
        if (statusFilter == null) {
            sections
        } else {
            sections.mapNotNull { section ->
                val rows = section.rows.filter { row ->
                    statusFilter.matches(
                        row.conversation,
                        awaiting = attention[row.conversation.id] != null && row.conversation.status.isLive,
                        unread = row.conversation.id in unreadIds,
                    )
                }
                if (rows.isEmpty()) null else section.copy(rows = rows)
            }
        }
    }
    // Off the raw list, not the sections (derived off the main thread, so a frame behind).
    val filteredAway = remember(ui.conversations, filter, statusFilter, shownSections) {
        (filter.isActive && ui.conversations.none(filter::matches)) ||
            (statusFilter != null && ui.conversations.isNotEmpty() && shownSections.isEmpty())
    }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(ui.notice) {
        val notice = ui.notice ?: return@LaunchedEffect
        snackbar.showSnackbar(notice)
        viewModel.dismissNotice()
    }
    val colors = CodegTheme.colors
    val selectedName = servers.firstOrNull { it.id == selectedId }?.name
        ?: stringResource(R.string.app_name)

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = {
                    ServerSwitcher(
                        name = selectedName,
                        servers = servers,
                        selectedId = selectedId,
                        onSelect = onSelectServer,
                        onManageServers = onManageServers,
                    )
                },
                actions = {
                    if (onOpenBookmarks != null) {
                        IconButton(onClick = onOpenBookmarks) {
                            Icon(
                                Icons.Rounded.BookmarkBorder,
                                contentDescription = stringResource(R.string.bookmarks_title),
                                tint = colors.textSecondary,
                            )
                        }
                    }
                    // Always there: status filters live in the same sheet as the tags.
                    IconButton(onClick = { filtering = true }) {
                        BadgedBox(
                            badge = {
                                if (filter.isActive || statusFilter != null) {
                                    Badge(containerColor = colors.accentFill) { if (filter.isActive) Text("${filter.tagIds.size}") }
                                }
                            },
                        ) {
                            Icon(
                                Icons.Rounded.FilterList,
                                contentDescription = stringResource(R.string.tags_filter_title),
                                tint = if (filter.isActive || statusFilter != null) colors.accent else colors.textSecondary,
                            )
                        }
                    }
                    IconButton(onClick = onManageServers) {
                        Icon(
                            Icons.Rounded.Dns,
                            contentDescription = stringResource(R.string.home_manage_servers),
                            tint = colors.textSecondary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = colors.textPrimary,
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNewTask,
                // Follows the bottom bar: collapses to just "+" while scrolling up,
                // expands back to the full pill when scrolling down (driven by MainShell).
                expanded = LocalBarsVisible.current,
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(stringResource(R.string.session_new_task)) },
                containerColor = colors.accentFill,
                contentColor = colors.onAccent,
            )
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                ui.isLoading && !ui.hasLoaded -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LoadingView(message = stringResource(R.string.common_loading))
                    }
                }

                !ui.hasLoaded && ui.error != null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        InlineError(
                            icon = Icons.Rounded.Forum,
                            title = stringResource(R.string.sessions_load_failed),
                            message = ui.error!!,
                            onRetry = viewModel::refresh,
                            retryLabel = stringResource(R.string.common_retry),
                        )
                    }
                }

                // Every conversation filtered away: say so, and offer the way back.
                ui.hasLoaded && !ui.isEmpty && filteredAway -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(
                            icon = Icons.Rounded.FilterList,
                            title = stringResource(R.string.tags_filter_no_matches),
                            message = "",
                            actionLabel = stringResource(R.string.tags_filter_clear),
                            onAction = { viewModel.setTagFilter(TagFilter.NONE); statusFilter = null },
                        )
                    }
                }

                ui.hasLoaded && ui.isEmpty -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(
                            icon = Icons.Rounded.Forum,
                            title = stringResource(R.string.sessions_empty_title),
                            message = stringResource(R.string.sessions_empty_message),
                            actionLabel = stringResource(R.string.session_new_task),
                            onAction = onNewTask,
                        )
                    }
                }

                else -> {
                    PullToRefreshBox(
                        isRefreshing = ui.isRefreshing,
                        onRefresh = viewModel::refresh,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        SessionList(
                            sections = shownSections,
                            collapsed = collapsed,
                            onToggleSection = { id ->
                                collapsed = if (id in collapsed) collapsed - id else collapsed + id
                            },
                            onOpenConversation = onOpenConversation,
                            onTogglePin = { conv -> viewModel.setPinned(conv, !conv.isPinned) },
                            onMove = { conv ->
                                viewModel.loadMoveTargets()
                                moving = conv
                            },
                            onEditTags = { conv -> tagging = conv },
                            onDeleteSession = { conv -> pendingDelete = conv },
                            unreadIds = unreadIds,
                            onMarkRead = viewModel::markRead,
                            branchColor = ui.branchTag.color,
                            selectedConversationId = selectedConversationId,
                            filterBar = if (filter.isActive || statusFilter != null) ({
                                TagFilterBar(
                                    filter = filter,
                                    tags = ui.tags,
                                    onChange = viewModel::setTagFilter,
                                    modifier = Modifier.padding(horizontal = 4.dp),
                                    statusFilter = statusFilter,
                                    onStatusChange = { statusFilter = it },
                                )
                            }) else null,
                            // A refresh that failed over a still-populated list: surface
                            // it inline above the rows rather than swallowing it.
                            refreshError = ui.error,
                            onRetry = viewModel::refresh,
                            onDismissError = viewModel::dismissError,
                        )
                    }
                }
            }
            SnackbarHost(snackbar, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 80.dp))
        }
    }

    tagging?.let { conv ->
        TagPickerSheet(conversation = conv, onManageTags = onManageTags, onDismiss = { tagging = null })
    }
    if (filtering) {
        TagFilterSheet(
            tags = ui.tags,
            conversations = ui.conversations,
            folders = ui.folders,
            filter = filter,
            onChange = viewModel::setTagFilter,
            onManageTags = onManageTags,
            onDismiss = { filtering = false },
            statusFilter = statusFilter,
            onStatusChange = { statusFilter = it },
            unreadCount = unreadIds.size,
            onMarkAllRead = { viewModel.markAllRead(unreadIds) },
        )
    }

    moving?.let { conv ->
        MoveConversationSheet(
            conversation = conv,
            folders = ui.moveTargets,
            allFolders = ui.folders,
            currentFolderPath = ui.folders.firstOrNull { it.id == conv.folderId }?.path,
            onMove = { folder -> viewModel.move(conv, folder) },
            onDismiss = { moving = null },
        )
    }

    pendingDelete?.let { conv ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.sessionactions_delete_session_confirm)) },
            text = { Text(stringResource(R.string.sessionactions_delete_session_message)) },
            confirmButton = {
                TextButton(onClick = { viewModel.delete(conv); pendingDelete = null }) {
                    Text(stringResource(R.string.common_delete), color = colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(R.string.common_cancel), color = colors.textSecondary)
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionList(
    sections: List<SessionSection>,
    collapsed: Set<String>,
    onToggleSection: (String) -> Unit,
    onOpenConversation: (Int) -> Unit,
    onTogglePin: (ConversationSummary) -> Unit,
    onMove: (ConversationSummary) -> Unit,
    onEditTags: (ConversationSummary) -> Unit,
    onDeleteSession: (ConversationSummary) -> Unit,
    unreadIds: Set<Int>,
    onMarkRead: (ConversationSummary) -> Unit,
    branchColor: String,
    selectedConversationId: Int?,
    filterBar: (@Composable () -> Unit)?,
    refreshError: String?,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
) {
    val colors = CodegTheme.colors
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 8.dp,
            end = 8.dp,
            top = 8.dp,
            bottom = 88.dp, // clear the extended FAB
        ),
    ) {
        if (refreshError != null) {
            item(key = "refresh-error", contentType = "banner") {
                RefreshErrorBanner(
                    message = refreshError,
                    onRetry = onRetry,
                    onDismiss = onDismissError,
                    modifier = Modifier.animateItem().padding(horizontal = 4.dp, vertical = 6.dp),
                )
            }
        }

        if (filterBar != null) {
            item(key = "tag-filter", contentType = "filter") { filterBar() }
        }

        sections.forEach { section ->
            val isCollapsed = section.id in collapsed
            item(key = "h-${section.id}", contentType = "header") {
                val style = sectionStyle(section.kind)
                CollapsibleSectionHeader(
                    icon = style.icon,
                    tint = style.tint,
                    label = style.label,
                    count = section.count,
                    collapsed = isCollapsed,
                    onToggle = { onToggleSection(section.id) },
                    collapsible = section.count > 0,
                    modifier = Modifier.animateItem(),
                )
            }
            if (!isCollapsed) {
                items(
                    items = section.rows,
                    key = { "row-${it.conversation.id}" },
                    contentType = { "row" },
                ) { row ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            when (value) {
                                SwipeToDismissBoxValue.StartToEnd -> onTogglePin(row.conversation)
                                SwipeToDismissBoxValue.EndToStart -> onDeleteSession(row.conversation)
                                else -> {}
                            }
                            // Never actually dismissed: the gesture fires the action and snaps back.
                            false
                        },
                    )
                    SwipeToDismissBox(
                        state = dismissState,
                        modifier = Modifier.animateItem(),
                        enableDismissFromStartToEnd = true,
                        enableDismissFromEndToStart = true,
                        backgroundContent = {
                            Row(
                                Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(14.dp)),
                            ) {
                                // A rightward swipe reveals this: pin / unpin.
                                Box(
                                    Modifier
                                        .fillMaxHeight()
                                        .weight(1f)
                                        .background(colors.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Row(
                                        Modifier.padding(start = 20.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = null,
                                            tint = colors.accent,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            stringResource(if (row.conversation.isPinned) R.string.session_unpin else R.string.session_pin),
                                            color = colors.accent,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                    }
                                }
                                // A leftward swipe reveals this: delete.
                                Box(
                                    Modifier
                                        .fillMaxHeight()
                                        .weight(1f)
                                        .background(colors.danger.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.CenterEnd,
                                ) {
                                    Row(
                                        Modifier.padding(end = 20.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Text(
                                            stringResource(R.string.common_delete),
                                            color = colors.danger,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                        )
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = null,
                                            tint = colors.danger,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        },
                    ) {
                        SessionRow(
                            conversation = row.conversation,
                            onClick = { onOpenConversation(row.conversation.id) },
                            folderName = row.folderName,
                            selected = row.conversation.id == selectedConversationId,
                            onTogglePin = { onTogglePin(row.conversation) },
                            onMove = if (row.conversation.isMovable) ({ onMove(row.conversation) }) else null,
                            onEditTags = { onEditTags(row.conversation) },
                            unread = row.conversation.id in unreadIds,
                            onMarkRead = { onMarkRead(row.conversation) },
                            tags = row.tags,
                            branchChip = row.branchChip,
                            branchColor = branchColor,
                        )
                    }
                }
            }
        }
    }
}

/** Resolved header presentation for a [SectionKind] (icon + theme-aware tint + label). */
private data class SectionStyle(val icon: ImageVector, val tint: Color, val label: String)

@Composable
private fun sectionStyle(kind: SectionKind): SectionStyle {
    val colors = CodegTheme.colors
    return when (kind) {
        SectionKind.Pinned -> SectionStyle(
            icon = Icons.Rounded.PushPin,
            tint = colors.accent,
            label = stringResource(R.string.sessions_pinned),
        )
        is SectionKind.Folder -> SectionStyle(
            icon = Icons.Rounded.Folder,
            tint = colorFromHex(kind.colorHex) ?: colors.accent,
            label = kind.name,
        )
        SectionKind.Other -> SectionStyle(
            icon = Icons.Rounded.Inbox,
            tint = colors.textSecondary,
            label = stringResource(R.string.sessions_other),
        )
    }
}

/**
 * A dismissible banner for a refresh that failed while rows are still on screen —
 * the stale rows stay visible and the error is surfaced inline with Retry / dismiss
 * (the Android analogue of iOS `RefreshErrorBanner`). The initial-load failure still
 * uses the full-screen [InlineError]; this is only for the keep-the-list case.
 */
@Composable
private fun RefreshErrorBanner(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = CodegTheme.colors
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.danger.copy(alpha = 0.12f))
            .border(CodegTheme.dimens.hairlineWidth, colors.danger.copy(alpha = 0.35f), shape)
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = colors.danger,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        TextButton(
            onClick = onRetry,
            colors = ButtonDefaults.textButtonColors(contentColor = colors.accent),
        ) {
            Text(stringResource(R.string.common_retry))
        }
        IconButton(onClick = onDismiss) {
            Icon(
                Icons.Rounded.Close,
                contentDescription = stringResource(R.string.common_dismiss),
                tint = colors.textTertiary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun ServerSwitcher(
    name: String,
    servers: List<ServerProfile>,
    selectedId: String?,
    onSelect: (String) -> Unit,
    onManageServers: () -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    val colors = CodegTheme.colors
    Box {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable { open = true }
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = colors.textPrimary,
            )
            Icon(
                Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(20.dp),
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            servers.forEach { server ->
                DropdownMenuItem(
                    text = { Text(server.name) },
                    onClick = {
                        open = false
                        if (server.id != selectedId) onSelect(server.id)
                    },
                    trailingIcon = {
                        if (server.id == selectedId) {
                            Icon(
                                Icons.Rounded.Check,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    },
                )
            }
            HorizontalDivider()
            DropdownMenuItem(
                text = { Text(stringResource(R.string.home_manage_servers)) },
                leadingIcon = { Icon(Icons.Rounded.Dns, contentDescription = null) },
                onClick = {
                    open = false
                    onManageServers()
                },
            )
        }
    }
}
