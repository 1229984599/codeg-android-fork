package app.codeg.android.feature.sessiondetail

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.DisposableEffect
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import app.codeg.android.feature.sessiondetail.composer.ComposerReferenceCodec
import app.codeg.android.feature.sessiondetail.timeline.ForkControl
import app.codeg.android.feature.sessiondetail.timeline.LocalForkControl
import app.codeg.android.feature.sessiondetail.timeline.LocalMessageActions
import app.codeg.android.feature.sessiondetail.timeline.MessageActions
import app.codeg.android.feature.tasks.TaskNavigation
import app.codeg.android.feature.tasks.TaskWritesHost
import app.codeg.android.feature.sessiondetail.ask.AskComposerSheet
import app.codeg.android.feature.sessiondetail.ask.AskQuote
import app.codeg.android.feature.sessiondetail.rendering.ActivityLive
import app.codeg.android.feature.sessiondetail.timeline.launchCardTitle
import app.codeg.android.feature.sessiondetail.timeline.runningSubAgents
import app.codeg.android.feature.sessiondetail.rendering.LocalActivityLive
import app.codeg.android.feature.sessiondetail.rendering.GoalControl
import app.codeg.android.feature.sessiondetail.rendering.LocalGoalControl
import app.codeg.android.feature.sessiondetail.rendering.LocalOpenConversation
import app.codeg.android.feature.sessiondetail.rendering.DelegationTaskFold
import app.codeg.android.feature.sessiondetail.rendering.LocalDelegationTasks
import app.codeg.android.feature.sessiondetail.rendering.RenderPart
import app.codeg.android.feature.sessiondetail.rendering.LocalServerImages
import app.codeg.android.feature.sessiondetail.rendering.ServerImage
import app.codeg.android.feature.sessiondetail.rendering.ServerImageLoader
import app.codeg.android.core.model.DelegationBinding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.codeg.android.R
import app.codeg.android.core.common.RelativeTime
import app.codeg.android.core.datastore.Bookmark
import app.codeg.android.core.datastore.LocalAppSettings
import app.codeg.android.core.designsystem.markdown.LocalRichBlockGrew
import app.codeg.android.core.designsystem.markdown.LocalMarkdownImage
import app.codeg.android.core.designsystem.markdown.MarkdownImageRenderer
import app.codeg.android.core.data.BlockingPrompts
import app.codeg.android.core.designsystem.component.AwaitingColor
import app.codeg.android.feature.sessions.awaitingLabel
import app.codeg.android.core.designsystem.component.EmptyState
import app.codeg.android.core.designsystem.component.InlineError
import app.codeg.android.core.designsystem.component.LoadingView
import app.codeg.android.core.designsystem.component.touchTarget
import app.codeg.android.core.designsystem.theme.CodegTheme
import app.codeg.android.core.model.FeedbackNote
import app.codeg.android.feature.sessiondetail.interactive.AskQuestionCard
import app.codeg.android.feature.sessiondetail.interactive.PermissionRequestCard
import app.codeg.android.feature.sessiondetail.interactive.PlanApprovalCard
import app.codeg.android.feature.sessiondetail.timeline.LocalDisclosures
import app.codeg.android.feature.sessiondetail.timeline.LocalReplyFoldActions
import app.codeg.android.feature.sessiondetail.timeline.LocalTimelineScroll
import app.codeg.android.feature.sessiondetail.timeline.NodeBody
import app.codeg.android.feature.sessiondetail.timeline.NodeContent
import app.codeg.android.feature.sessiondetail.timeline.TimelineNode
import app.codeg.android.core.designsystem.markdown.MarkdownBlock
import app.codeg.android.core.designsystem.markdown.LocalFindQuery
import app.codeg.android.core.model.TurnRole
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import app.codeg.android.feature.sessiondetail.timeline.ReplyFoldActions
import app.codeg.android.feature.sessiondetail.timeline.ReplyFoldInput
import app.codeg.android.feature.sessiondetail.timeline.ReplyFolds
import app.codeg.android.feature.sessiondetail.timeline.ThreadEntry
import app.codeg.android.feature.sessiondetail.timeline.TimelineRow
import app.codeg.android.feature.sessiondetail.timeline.TranscriptTimeline
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import java.time.Instant

/**
 * How close to the head of the list the viewport has to come before the next page
 * of older history is requested. Rows, not turns — one turn is many rows — so this
 * fires while the loader is still comfortably below the fold and the page lands
 * before the user reaches the top.
 */
private const val OLDER_HISTORY_TRIGGER_ROWS = 6

/** Rows past the last visible one beyond which [followToEnd] jumps rather than scrolls. */
private const val FOLLOW_SCROLL_MAX_ROWS = 20

/** Viewports [followToEnd] scrolls through before it gives up and jumps. */
private const val FOLLOW_SCROLL_MAX_STEPS = 12

/**
 * How tall a scrollable advisory strip above the composer may get before it scrolls inside
 * itself: about two of its rows. The dock shares the foot of the screen with the keyboard and
 * the transcript, and a strip that lists everything in a long turn (notes, queued prompts) is
 * exactly the one that has to give the room back.
 */
private val DOCK_STRIP_MAX_HEIGHT = 58.dp

/** The running-command line's own budget: two wrapped lines, then it ellipsizes. */
private const val RUN_STATUS_MAX_LINES = 2

/**
 * The width from which the session's top bar shows everything it has.
 *
 * [SessionTopBar] measures the actions against what is left after the back button, so they can
 * never cover it; the title gets whatever is left over. The full row (bookmarks · find · avatar
 * + settings summary · message nav · overflow) is 242dp plus the summary, which runs up to
 * 240dp, and leaves a 360dp phone's title nothing. The settings summary beside the avatar is
 * what takes the room.
 *
 * Below this width the row is cut to four 48dp slots — find · avatar · message nav · overflow,
 * 192dp — by leaving the summary to the options sheet and bookmarks to the overflow menu. A
 * 360dp phone's title then keeps 104dp (about five 18sp characters a line, two lines when no
 * status line sits under it); from here up the summary's own cap (AgentOptionsButton) holds the
 * title at 112dp.
 */
private const val EXPANDED_TOP_BAR_WIDTH_DP = 600

/**
 * Bring the end of the list into view by SCROLLING to it, not by snapping to an index.
 *
 * In this Compose (foundation 1.7) a snap to an index resets the list's item animator to an
 * empty key map (`LazyLayoutItemAnimator.reset`), after which every row with an item animation
 * reads as newly inserted: following each streamed update that way faded the prompt, the reply
 * header, its thoughts and tool cards out and back in at every step. A scroll is not a jump.
 *
 * Far from the end (a long thread just opened, a send from well up the history) it jumps
 * instead: scrolling there would lay out every row in between.
 */
private suspend fun LazyListState.followToEnd() {
    val info = layoutInfo
    val last = info.totalItemsCount - 1
    val lastVisible = info.visibleItemsInfo.lastOrNull()?.index ?: return
    if (last - lastVisible <= FOLLOW_SCROLL_MAX_ROWS) {
        val step = info.viewportSize.height.toFloat().coerceAtLeast(1f)
        scroll {
            var steps = 0
            while (canScrollForward && steps++ < FOLLOW_SCROLL_MAX_STEPS) {
                if (scrollBy(step) <= 0f) break
            }
        }
    }
    if (canScrollForward) scrollToItem(last)
}

/**
 * The session detail screen: the transcript rendered as a vertical **timeline**
 * (one rail, every event a node) over a pinned composer. Sending resolves/opens an
 * ACP connection, streams the reply, and reconciles against the server transcript
 * on completion. Port of the iOS `SessionDetailView`.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SessionDetailScreen(
    onBack: () -> Unit,
    onOpenSession: (Int) -> Unit = {},
    /** Open another conversation by id — a delegated child's session. */
    onOpenConversation: ((Int) -> Unit)? = null,
    onManageTags: (() -> Unit)? = null,
    viewModel: SessionDetailViewModel = hiltViewModel(),
) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    // The live stream follows the screen: paused while it's stopped (backgrounded, or covered
    // by another destination), picked back up from its cursor when it starts again.
    LifecycleStartEffect(viewModel) {
        viewModel.setScreenVisible(true)
        onStopOrDispose { viewModel.setScreenVisible(false) }
    }
    val colors = CodegTheme.colors
    // What the top bar has room for (see [EXPANDED_TOP_BAR_WIDTH_DP]).
    val compactTopBar = LocalConfiguration.current.screenWidthDp < EXPANDED_TOP_BAR_WIDTH_DP
    var draft by rememberSaveable { mutableStateOf("") }
    // Remembered across a rotation: a sheet or a panel the reader opened is still what they were
    // looking at, and closing it under them mid-sentence is the screen's doing, not theirs.
    var showInsert by rememberSaveable { mutableStateOf(false) }
    var showOptions by rememberSaveable { mutableStateOf(false) }
    var showFullComposer by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // In-conversation find: a small bar over the transcript; matches its own text.
    var showFind by rememberSaveable { mutableStateOf(viewModel.initialFind != null) }
    var findQuery by rememberSaveable { mutableStateOf(viewModel.initialFind.orEmpty()) }
    var findPos by remember { mutableIntStateOf(0) }
    // Back closes the find bar first, as it would a dialog; a second back leaves the session.
    BackHandler(enabled = showFind) { showFind = false; findQuery = "" }
    var showBookmarks by rememberSaveable { mutableStateOf(false) }
    var showDetails by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    // Keep the screen awake while a turn runs, when the reader asked for it.
    val appSettings = LocalAppSettings.current
    val rootView = LocalView.current
    DisposableEffect(rootView, ui.isInFlight, appSettings.keepScreenOn) {
        rootView.keepScreenOn = ui.isInFlight && appSettings.keepScreenOn
        onDispose { rootView.keepScreenOn = false }
    }

    // A failed send returns the user's typed text to the composer so it isn't lost — but only
    // when the composer is empty, so it never clobbers a fresh draft typed during the send.
    LaunchedEffect(ui.restoreDraft) {
        ui.restoreDraft?.let { restored ->
            // It left in its wire form; its mention links read as tokens again.
            if (draft.isBlank()) draft = viewModel.composer.restore(restored)
            viewModel.consumeRestoredDraft()
        }
    }

    // The draft this conversation last held (client-only, persisted). Restore it only into an
    // empty composer, then keep the store in step with every keystroke; flush on the way out so
    // backing out inside the debounce window never loses the last edit.
    val savedDraft by viewModel.savedDraft.collectAsStateWithLifecycle()
    var draftRestored by remember { mutableStateOf(false) }
    LaunchedEffect(savedDraft) {
        val saved = savedDraft ?: return@LaunchedEffect
        if (!draftRestored) {
            if (draft.isEmpty() && saved.isNotEmpty()) draft = viewModel.composer.restore(saved)
            draftRestored = true
        }
    }
    LaunchedEffect(draft, draftRestored) {
        if (draftRestored) viewModel.onDraftChanged(draft)
    }
    val latestDraft = rememberUpdatedState(draft)
    DisposableEffect(Unit) { onDispose { viewModel.flushDraft(latestDraft.value) } }

    if (showOptions) AgentOptionsSheet(
        viewModel = viewModel,
        onOpenSession = onOpenSession,
        onDismiss = { showOptions = false },
    )
    // Pictures come from the system photo picker — several at a time, no permission, and its grid
    // is the thing the user actually wants to be looking at. The camera is deliberately not here:
    // that picker's own UI cannot be extended with a "take a photo" entry (Android owns it), and
    // a chooser of ours in front of it only added a tap before the grid.
    val pickImages = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(AttachmentPrep.MAX_COUNT),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addAttachments(uris, context.contentResolver)
        // The tile that launched it is part of the compose sheet: the pick answers it.
        showInsert = false
    }

    // Any file the system can hand us. What comes back decides where it goes: an image joins the
    // draft's attachments, a small text file is inlined as a fenced block, and the rest is said
    // out loud — the prompt protocol carries text and images, and nothing else (see [PickedFile]).
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) when (val picked = ComposerFilePick.read(context.contentResolver, uri)) {
            is PickedFile.Image -> viewModel.addAttachments(listOf(uri), context.contentResolver)
            is PickedFile.Text -> draft = ComposerFilePick.inline(draft, picked.name, picked.content)
            is PickedFile.Unsupported -> viewModel.showNoticeText(
                context.getString(
                    when (picked.reason) {
                        PickedFile.Unsupported.Reason.TOO_LARGE -> R.string.compose_file_too_large
                        PickedFile.Unsupported.Reason.BINARY -> R.string.compose_file_unsupported
                    },
                    picked.name,
                ),
                isError = true,
            )
        }
        showInsert = false
    }

    if (showFullComposer) FullScreenComposerDialog(
        text = draft,
        onTextChange = { draft = it },
        onSend = {
            viewModel.send(viewModel.composer.encode(draft))
            draft = ""
        },
        onDismiss = { showFullComposer = false },
        canSend = draft.isNotBlank() || ui.attachments.isNotEmpty(),
    )

    if (showInsert) {
        ComposeInsertSheet(
            viewModel = viewModel,
            onInsert = { transform -> draft = transform(draft) },
            // Each picker is launched from its own tile, and the sheet stays up under it: a tile
            // that dismisses its own sheet before launching races the activity result.
            onPickImages = { pickImages.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
            onPickFile = { pickFile.launch(arrayOf("*/*")) },
            onDismiss = { showInsert = false },
        )
    }

    // The top bar's title and the overflow menu both open it.
    ui.summary?.takeIf { showDetails }?.let { summary ->
        SessionDetailsSheet(summary, ui.agent, ui.folderName, onDismiss = { showDetails = false })
    }

    // Flatten the transcript into timeline nodes. The persisted half is memoized on its
    // own so the ~50ms live stream only re-runs the cheap live append, not a full re-adapt.
    // On reattach the live turn (rebuilt from the snapshot) owns the in-flight reply, so
    // hide the partial copy the server persists into `turns` to avoid a doubled reply.
    val hideReattachDup = ui.liveFromReattach && ui.live != null
    // Out-of-turn turns read off the agent's transcript join the finished rounds after the
    // server's window, in wall-clock order, until a detail load brings their persisted copies.
    // A turn an overlay re-tells (a background reply read while it was still growing) gives
    // way to the overlay's newer copy, so no step is drawn twice.
    val persistedEntries = remember(ui.turns, ui.localTurns, ui.backgroundTurns, ui.pendingUserTurns, ui.agent, hideReattachDup, ui.inFlightUserTurnId) {
        val retold = BackgroundOverlays.callIds(ui.backgroundTurns)
        TranscriptTimeline.persistedEntries(
            BackgroundOverlays.withoutRetold(ui.turns, retold), ui.pendingUserTurns, ui.agent, hideReattachDup, ui.inFlightUserTurnId,
            BackgroundOverlays.interleave(BackgroundOverlays.withoutRetold(ui.localTurns, retold), ui.backgroundTurns),
        )
    }
    val liveEntries = remember(ui.live, ui.agent) { TranscriptTimeline.liveEntries(ui.live, ui.agent) }
    val entries = remember(persistedEntries, liveEntries) {
        TranscriptTimeline.dedupeCompactions(TranscriptTimeline.joinLive(persistedEntries, liveEntries))
    }
    // What the checks on each delegated task said — newest last — for its card and marker. The
    // transcript is read once; only the live reply is read again as it streams.
    val persistedTasks = remember(persistedEntries, ui.delegations) {
        DelegationTaskFold().also { it.addCalls(persistedEntries, ui.delegations) }
    }
    val delegationTasks = remember(persistedTasks, liveEntries, ui.delegations) {
        persistedTasks.copy().also { it.addCalls(liveEntries, ui.delegations) }.index()
    }
    // Which replies show their steps (ReplyFold.kt): observed here, stored after the frame
    // that draws it, so a send and the fold it causes land together.
    val folds = remember { ReplyFolds() }
    val disclosures = remember { mutableStateMapOf<String, Boolean>() }
    val newestReply = remember(entries) { entries.lastOrNull { it is ThreadEntry.Reply } as ThreadEntry.Reply? }
    val foldView = folds.observe(
        ReplyFoldInput(ui.sendSignal, running = newestReply?.rows?.completed == false, runId = ui.live?.id),
        newestReply?.rows?.id,
    )
    SideEffect { folds.commit(foldView) }
    val nodes = remember(entries, foldView, folds.version) {
        // Row ids key the list, and two rows under one id crash it: whatever source a repeat
        // came by, only its first copy is drawn.
        TranscriptTimeline.terminate(TranscriptTimeline.flatten(entries) { folds.isOpen(foldView, it) }.distinctBy { it.id })
    }
    val hasContent = nodes.isNotEmpty()
    // Rows whose own text contains the find query (case-insensitive) — tool cards included.
    val findMatches = remember(nodes, findQuery) {
        val q = findQuery.trim()
        if (q.isEmpty()) emptyList() else nodes.indices.filter { nodes[it].matchesFind(q) }
    }
    // What the connection knows that the transcript doesn't: the call a permission request
    // waits on, and how the answered ones went (the chips on their rows).
    val activityLive = remember(ui.pendingPermission, ui.pendingQuestion, ui.pendingPlanApproval, ui.toolApprovals, ui.delegations) {
        ActivityLive(
            awaitingToolCallId = ui.pendingPermission?.parsed?.toolCallId,
            awaitingUser = ui.pendingPermission != null || ui.pendingQuestion != null || ui.pendingPlanApproval != null,
            approvals = ui.toolApprovals,
            delegations = ui.delegations,
        )
    }
    // Goal controls go out on the live connection, gated on what its adapter offers.
    // The actions are a live connection's (they go when it does).
    val currentGoal = remember(entries) { TranscriptTimeline.latestGoalCallId(entries) }
    val goalControl = remember(ui.goalActions, currentGoal) {
        GoalControl(onControl = viewModel::goalControl, actions = ui.goalActions, currentCallId = currentGoal)
    }
    // A fork goes out on the live connection, for an agent that can fork, on a saved conversation.
    val canFork = ui.forkSupported && ui.summary != null
    val forkControl = remember(canFork, ui.isInFlight) {
        ForkControl(onFork = if (canFork) viewModel::forkFrom else null, busy = ui.isInFlight, onBlocked = viewModel::showNotice)
    }
    // Edit and resend: only on a connection that reported `rewind_supported` (an older server
    // would send the edit as a new message), on a saved conversation — not a delegated
    // sub-session's view. While a turn runs or messages wait the entry stays, saying why on tap.
    val canEditHere = EditResend.offersEdit(ui.rewindSupported, ui.summary)
    val editable = remember(ui.turns, ui.localTurns, ui.window, canEditHere) {
        if (canEditHere) EditResend.editableTurns(ui.window, ui.turns, ui.localTurns) else emptyMap()
    }
    val editBlocked = when {
        ui.isInFlight -> R.string.edit_message_busy_wait
        ui.queue.isNotEmpty() -> R.string.edit_message_queued
        else -> null
    }
    // Ask (U12): from a reply's selection menu, a message's long-press menu, a reply's footer —
    // on a saved conversation that isn't a delegated sub-session's view, of a server known to
    // have Ask conversations. The composer holds the quote and the mention.
    val askSummary = ui.summary?.takeIf { ui.askSupported && onOpenConversation != null && (it.parentId == null || it.isAsk) }
    val onAsk: ((String) -> Unit)? = askSummary?.let { s ->
        { selection -> viewModel.openAsk(AskQuote.composerText(selection, s.id, AskQuote.label(s))) }
    }
    // A to-do from a message (desktop "Create task from message"), on a server whose board is up.
    val caps by viewModel.capabilitiesFlow.collectAsStateWithLifecycle()
    val canCreateTasks = remember(caps) { viewModel.canCreateTasks() }
    // Starred messages of this conversation (client-only; never sent to the server).
    val allBookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val conversationBookmarks = remember(allBookmarks, ui.summary?.id) {
        allBookmarks.filter { it.conversationId == ui.summary?.id }
    }
    val bookmarkedIds = remember(conversationBookmarks) { conversationBookmarks.map { it.turnId }.toSet() }
    val messageActions = remember(editable, canEditHere, editBlocked, askSummary, canCreateTasks, bookmarkedIds) {
        MessageActions(
            editable = editable,
            onEdit = if (canEditHere) ({ turn -> viewModel.openEdit(turn.id) }) else null,
            editBlocked = editBlocked,
            onAsk = onAsk,
            // Fill a sent message back into the composer (client-only): append when something is
            // already being written, so a fresh draft is never clobbered. Its text left in wire
            // form, so its mention links read as tokens again.
            onRefill = { text ->
                val restored = viewModel.composer.restore(text)
                draft = if (draft.isBlank()) restored else draft.trimEnd() + "\n" + restored
            },
            onNotice = viewModel::showNotice,
            onCreateTask = if (canCreateTasks) viewModel::createTaskFrom else null,
            // Re-issue a message the server never got (a network / connection failure).
            onResend = viewModel::resendMessage,
            bookmarkedTurnIds = bookmarkedIds,
            onToggleBookmark = viewModel::toggleBookmark,
        )
    }
    val taskFolders by viewModel.taskFolders.collectAsStateWithLifecycle()
    TaskWritesHost(viewModel.taskWrites, taskFolders) { nav ->
        if (nav is TaskNavigation.Created) {
            android.widget.Toast.makeText(context, context.getString(R.string.board_created_from_message, nav.title), android.widget.Toast.LENGTH_SHORT).show()
        }
    }
    // The composer and the ask it waits on live in the ViewModel: a rotation brings the sheet
    // back on the same ask, and the conversation it made opens once.
    ui.askDraft?.let { draft ->
        AskComposerSheet(
            draft = draft,
            available = ui.askSupported,
            loadAgents = viewModel::askAgents,
            onSubmit = viewModel::submitAsk,
            onDismiss = viewModel::closeAsk,
        )
    }
    val createdAsk = ui.askDraft?.created
    LaunchedEffect(createdAsk) {
        if (createdAsk == null) return@LaunchedEffect
        viewModel.consumeAskCreated()
        onOpenConversation?.invoke(createdAsk)
    }
    // A transcript's `codeg://session/<id>` (an ask's mention of the conversation it was asked
    // from) opens that conversation here — on this screen's server only. Every other link goes
    // where it always did.
    val platformUris = androidx.compose.ui.platform.LocalUriHandler.current
    val uriHandler = remember(platformUris, onOpenConversation) {
        object : androidx.compose.ui.platform.UriHandler {
            override fun openUri(uri: String) {
                val route = app.codeg.android.core.common.DeepLinkRoute.parse(uri)
                if (route is app.codeg.android.core.common.DeepLinkRoute.OpenConversation && onOpenConversation != null) {
                    viewModel.linkedConversation(route.id)?.let(onOpenConversation)
                } else {
                    platformUris.openUri(uri)
                }
            }
        }
    }
    ui.editDraft?.let { draft ->
        EditMessageSheet(draft = draft, onSubmit = viewModel::submitEdit, onDismiss = viewModel::closeEdit)
    }
    // Pictures a message names live on the SERVER — the desktop reads them off its own disk, and
    // this device has no path to them at all. The transcript fetches their bytes instead, and draws
    // them where the message wrote the destination (`![]()`, or an image block that carries a uri).
    val serverImages = remember(viewModel) {
        ServerImageLoader(
            root = { viewModel.workspacePath },
            readAbsolute = { path, maxBytes -> viewModel.readFileBase64(path, maxBytes) },
            readInRoot = { root, path, maxBytes -> viewModel.readWorkspaceFileBase64(root, path, maxBytes) },
        )
    }
    val markdownImages = remember {
        MarkdownImageRenderer { source, imageModifier -> ServerImage(source, imageModifier) }
    }
    // The "load older" row sits at the head of the list, so every list index the
    // screen computes from a NODE index has to step over it.
    val headerCount = if (ui.hasOlderTurns) 1 else 0

    // Find: reset to the first match on a new query, and bring the current one into view.
    LaunchedEffect(findQuery) { findPos = 0 }
    LaunchedEffect(findMatches, findPos) {
        if (findMatches.isEmpty()) return@LaunchedEffect
        val i = findPos.coerceIn(0, findMatches.size - 1)
        val target = findMatches[i] + headerCount
        if (target in 0 until (nodes.size + headerCount)) listState.animateScrollToItem(target)
    }

    // Native stick-to-bottom: auto-follow only while the bottom anchor is in view.
    val isAtBottom by remember {
        derivedStateOf {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf true
            last.index >= info.totalItemsCount - 1
        }
    }
    var stick by remember { mutableStateOf(true) }
    // An explicit ask for the bottom (a send, "jump to latest") that holds until the bottom is
    // reached or the user drags: a scroll already under way when it came — a fling, the jump's
    // own animation — mustn't unpin it as it settles short of the end.
    var repin by remember { mutableStateOf(false) }
    // Re-evaluate "follow" only when a *user* scroll settles — programmatic scrolls
    // and streamed growth must not flip it (that would race the auto-follow off).
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect { inProgress ->
            if (inProgress) return@collect
            val atBottom = isAtBottom
            stick = atBottom || repin
            if (atBottom) repin = false
        }
    }
    LaunchedEffect(listState) {
        listState.interactionSource.interactions.collect { if (it is DragInteraction.Start) repin = false }
    }
    // A freshly sent message always re-pins to the bottom — stopping a fling still under way,
    // which the follow would otherwise wait out.
    LaunchedEffect(ui.pendingUserTurns.lastOrNull()?.id) {
        if (ui.pendingUserTurns.isEmpty()) return@LaunchedEffect
        stick = true
        repin = true
        if (listState.isScrollInProgress) listState.stopScroll()
    }
    // Follow while pinned: whenever the end of the list is out of view and no one is scrolling,
    // scroll to it. Driven by the layout, not by the update that grew it, so a card unfolding,
    // a diagram landing or the keyboard taking room is followed like a streamed word.
    LaunchedEffect(listState) {
        snapshotFlow { stick && listState.canScrollForward && !listState.isScrollInProgress }
            .collect { behind ->
                if (!behind) return@collect
                try {
                    listState.followToEnd()
                } catch (e: CancellationException) {
                    // A drag outranks the follow and interrupts it; only this effect ending
                    // ends the collection.
                    currentCoroutineContext().ensureActive()
                }
            }
    }
    // A diagram or HTML preview that lands after the first layout grows its row: a reader who
    // was at the bottom stays there (iOS 0893d53). The follow above sees that growth too; this
    // only asks sooner.
    val latestStick by rememberUpdatedState(stick)
    val richBlockGrew: () -> Unit = remember(listState, scope) {
        { if (latestStick) scope.launch { listState.followToEnd() } }
    }
    // Set by a deliberate jump (a transcript link, "jump to latest") so a scroll
    // restore queued before it does not undo it. `stick` alone does not cover
    // these: a link jump explicitly unpins.
    var jumped by remember { mutableStateOf(false) }
    val scrollToId: (String) -> Unit = remember(nodes, headerCount) {
        { id ->
            val idx = nodes.indexOfFirst { it.id == id }
            if (idx >= 0) {
                stick = false // unpin so the stream doesn't immediately yank us back down
                jumped = true
                scope.launch { listState.animateScrollToItem(idx + headerCount) }
            }
        }
    }
    // Where this visit starts reading: the first message newer than the last one this device
    // opened ([firstUnreadNodeId]). Latched, so the line stays put as the transcript grows; not
    // when the screen was opened on a find query — that lands where it was asked to.
    val unreadSince by viewModel.unreadSince.collectAsStateWithLifecycle()
    var unreadNodeId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(nodes, unreadSince) {
        if (unreadNodeId == null && viewModel.initialFind == null && viewModel.initialTurn == null) {
            unreadNodeId = firstUnreadNodeId(nodes, unreadSince, ui.pendingUserTurns.mapTo(HashSet()) { it.id })
        }
    }
    LaunchedEffect(unreadNodeId) {
        val id = unreadNodeId ?: return@LaunchedEffect
        val idx = nodes.indexOfFirst { it.id == id }
        if (idx < 0) return@LaunchedEffect
        // Not following the stream from here: the reader starts where they left off, and this
        // jump cuts short the follow that ran before it.
        stick = false
        jumped = true
        listState.scrollToItem(idx + headerCount)
    }
    // A message handed in by the bookmarks list: page to it once the transcript has loaded.
    LaunchedEffect(ui.loading, viewModel.initialTurn) {
        val turn = viewModel.initialTurn ?: return@LaunchedEffect
        if (!ui.loading) viewModel.revealTurn(turn, null)
    }
    // The navigator's jump: once the target row is drawn (after paging, if it had to).
    LaunchedEffect(ui.scrollToTurn, nodes) {
        val target = ui.scrollToTurn ?: return@LaunchedEffect
        val idx = nodes.indexOfFirst { it.id == target.turnId }
        if (idx >= 0) {
            stick = false
            jumped = true
            // In the screen's scope: consuming the request restarts this effect.
            scope.launch { listState.scrollToItem(idx + headerCount) }
        }
        viewModel.consumeScrollToTurn()
    }
    var showNav by rememberSaveable { mutableStateOf(false) }
    // A row a fold action wants in view, scrolled to once the fold has drawn it.
    var pendingScroll by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(nodes, pendingScroll) {
        val id = pendingScroll ?: return@LaunchedEffect
        val idx = nodes.indexOfFirst { it.id == id }
        if (idx < 0) return@LaunchedEffect
        // Cleared here, which restarts this effect: the scroll runs in the screen's scope, or
        // that restart would cancel it.
        pendingScroll = null
        stick = false
        jumped = true
        scope.launch { listState.animateScrollToItem(idx + headerCount) }
    }
    val latestFoldView by rememberUpdatedState(foldView)
    val foldActions = remember(folds) {
        object : ReplyFoldActions {
            override fun setOpen(replyId: String, open: Boolean) {
                // Opening a reply is reading it: the stream mustn't pull the view away.
                if (open) stick = false
                folds.setOpen(latestFoldView, replyId, open)
            }

            override fun foldBack(replyId: String) {
                folds.setOpen(latestFoldView, replyId, false)
                pendingScroll = "$replyId#header"
            }

            override fun showFailure(replyId: String, rowId: String) {
                folds.setOpen(latestFoldView, replyId, true)
                // A group (keyed as its first call's row), or a goal run, opens onto the
                // failed step it holds; a lone call's card keeps no state here.
                if (rowId.startsWith("tool-") || rowId.startsWith("goal-")) disclosures[rowId] = true
                pendingScroll = rowId
            }
        }
    }

    // ── Reverse infinite scroll over older history ───────────────────────────
    // Ask for the next page once the viewport nears the top, handing the ViewModel
    // the row to keep in place; it comes back on `ui.prepend` with the turns.
    //
    // Gated on `!stick`, because the follow-the-bottom effect above would fight it:
    // the two would take turns paging and yanking the view back down. A list too
    // short to scroll is exempt — it is at the top and the bottom at once, so it
    // would never page at all, and with nothing to scroll there is no fight.
    LaunchedEffect(listState, nodes, headerCount, ui.hasOlderTurns, stick, ui.loadingOlder) {
        if (!ui.hasOlderTurns || ui.loadingOlder) return@LaunchedEffect
        snapshotFlow {
            Triple(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset,
                // Not `visibleItemsInfo.size >= totalItemsCount` — a partially clipped
                // row still counts as visible, so that reads "fits" for a list that
                // does scroll. Whether either direction can move is the actual question.
                !listState.canScrollForward && !listState.canScrollBackward,
            )
        }.collect { (first, offset, fitsOnScreen) ->
            if (stick && !fitsOnScreen) return@collect
            if (first > OLDER_HISTORY_TRIGGER_ROWS) return@collect
            // The loader row is not a node; while it is the first visible row, the
            // row to keep in place is the one right after it, aligned to the top.
            val nodeIndex = first - headerCount
            jumped = false
            viewModel.loadOlderTurns( // single-flight in the ViewModel
                PrependAnchor(
                    epoch = 0, // assigned by the ViewModel when the page lands
                    rowId = nodes.getOrNull(nodeIndex.coerceAtLeast(0))?.id,
                    rowIndex = nodeIndex.coerceAtLeast(0),
                    rowCount = nodes.size,
                    offset = if (nodeIndex < 0) 0 else offset,
                ),
            )
        }
    }
    // Put the viewport back. Compose does re-anchor by the first visible item's
    // key, but only across the lazy layout's nearest-item range (~130 rows) — a
    // page expands to more rows than that, so the correction misses and everything
    // the user was reading slides off the bottom.
    LaunchedEffect(ui.prepend) {
        val anchor = ui.prepend ?: return@LaunchedEffect
        // Consumed either way: left pending it would replay on a fresh composition
        // (a rotation, a navigation return) and scroll back to a position the user
        // has long left.
        viewModel.consumePrepend()
        // `stick` means the user went to the bottom while the page was in flight —
        // by scrolling there, or by tapping "jump to latest". That is newer intent
        // than the anchor, and the follow-the-bottom effect is about to act on it;
        // restoring here would drag them back up and the two would fight.
        if (stick || jumped) return@LaunchedEffect
        // By id first: exact, and unaffected by anything that arrived at the tail
        // while the page was in flight. By growth otherwise — the id is gone when
        // the prepend re-keyed the run it belonged to.
        val byId = anchor.rowId?.let { id -> nodes.indexOfFirst { it.id == id } } ?: -1
        val idx = if (byId >= 0) byId else anchor.rowIndex + (nodes.size - anchor.rowCount)
        if (idx in nodes.indices) listState.scrollToItem(idx + headerCount, anchor.offset)
    }

    val title = when {
        ui.isNew -> stringResource(R.string.session_new_task)
        else -> ui.summary?.trimmedTitle ?: stringResource(R.string.session_title_fallback)
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                SessionTopBar(
                    title = {
                        // Waiting on the user (desktop `statusAwaiting`), kept in view while the
                        // card that asks is scrolled under the composer or folded away.
                        val awaiting = BlockingPrompts.kindOf(
                            ui.pendingPermission != null, ui.pendingQuestion?.questions?.size, ui.pendingPlanApproval != null,
                        )
                        val detailsLabel = stringResource(R.string.sessionactions_session_details)
                        Column(
                            Modifier
                                .fillMaxWidth()
                                // A real target for the tap that opens the session's details.
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .then(
                                    if (ui.summary != null) {
                                        Modifier.clickable(role = Role.Button, onClickLabel = detailsLabel) { showDetails = true }
                                    } else {
                                        Modifier
                                    },
                                ),
                            verticalArrangement = Arrangement.Center,
                        ) {
                            // The chevron is the whole affordance: without it nothing says the
                            // title opens anything. It sits beside the text, not inside it, so it
                            // stays put while the title ellipsizes.
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    title,
                                    // A phone's bar is narrow; with no status line under it the title
                                    // gets the bar's full height for a second line.
                                    maxLines = if (awaiting == null && ui.summary?.isAsk != true && compactTopBar) 2 else 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                if (ui.summary != null) {
                                    Icon(
                                        Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = colors.textTertiary,
                                        modifier = Modifier.padding(start = 2.dp).size(16.dp),
                                    )
                                }
                            }
                            if (awaiting != null) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(Modifier.size(7.dp).clip(CircleShape).background(AwaitingColor))
                                    Text(stringResource(awaitingLabel(awaiting)), fontSize = 12.sp, color = AwaitingColor, maxLines = 1)
                                }
                            } else if (ui.summary?.isAsk == true) {
                                Text(stringResource(R.string.ask_conversation_subtitle), fontSize = 12.sp, color = colors.textTertiary, maxLines = 1)
                            }
                        }
                    },
                    titleStyle = if (compactTopBar) {
                        MaterialTheme.typography.titleLarge.copy(fontSize = 18.sp, lineHeight = 24.sp)
                    } else {
                        MaterialTheme.typography.titleLarge
                    },
                    onBack = onBack,
                    actions = {
                        // Everything here is bounded by the bar's width budget
                        // ([EXPANDED_TOP_BAR_WIDTH_DP]): what a phone leaves out is reachable
                        // from the sheet and the menu below, never lost.
                        if (!compactTopBar && ui.summary != null) {
                            IconButton(onClick = { showBookmarks = true }) {
                                Icon(
                                    if (bookmarkedIds.isEmpty()) Icons.Rounded.BookmarkBorder else Icons.Rounded.Bookmark,
                                    contentDescription = stringResource(R.string.bookmarks_title),
                                    tint = if (bookmarkedIds.isEmpty()) colors.textPrimary else colors.accent,
                                )
                            }
                        }
                        IconButton(onClick = { if (showFind) { showFind = false; findQuery = "" } else showFind = true }) {
                            Icon(
                                Icons.Rounded.Search,
                                contentDescription = stringResource(R.string.chat_find_title),
                                tint = if (showFind) colors.accent else colors.textPrimary,
                            )
                        }
                        // The agent avatar is no longer here: the agent, its model and the sheet
                        // behind them moved to the composer's action row ([ComposerOptionsChip]).
                        // On a phone this bar showed the avatar alone anyway — the values only fit
                        // from 600dp up — so the button was a second door to the same sheet.
                        // Message navigation: once there is a message to go to.
                        if (!ui.isNew && (ui.window?.hasOlder == true || ui.turns.any { it.role == TurnRole.USER })) {
                            IconButton(onClick = { viewModel.loadOutline(); showNav = true }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.FormatListBulleted,
                                    contentDescription = stringResource(R.string.message_nav_title),
                                    tint = colors.textPrimary,
                                )
                            }
                        }
                        if (ui.summary != null) {
                            SessionActionsMenu(
                                ui,
                                viewModel,
                                onDeleted = onBack,
                                onManageTags = onManageTags,
                                onOpenConversation = onOpenConversation,
                                onOpenDetails = { showDetails = true },
                                onOpenBookmarks = if (compactTopBar) ({ showBookmarks = true }) else null,
                            )
                        }
                    },
                )
                if (showFind) {
                    SessionFindBar(
                        query = findQuery,
                        onQuery = { findQuery = it },
                        matchCount = findMatches.size,
                        position = if (findMatches.isEmpty()) 0 else findPos.coerceIn(0, findMatches.size - 1),
                        onPrev = { if (findMatches.isNotEmpty()) findPos = (findPos - 1 + findMatches.size) % findMatches.size },
                        onNext = { if (findMatches.isNotEmpty()) findPos = (findPos + 1) % findMatches.size },
                        onClose = { showFind = false; findQuery = "" },
                    )
                }
                if (showBookmarks) {
                    BookmarksDialog(
                        bookmarks = conversationBookmarks,
                        onJump = { turnId -> showBookmarks = false; scrollToId(turnId) },
                        onRemove = viewModel::removeBookmark,
                        onDismiss = { showBookmarks = false },
                    )
                }
                // Where the web docks it: over the transcript, since it is about the session as a
                // whole rather than the next message.
                ui.remoteControl?.let { rc ->
                    RemoteControlStrip(
                        info = rc,
                        onTurnOff = viewModel::turnOffRemoteControl,
                        turnRunning = ui.isInFlight,
                    )
                }
            }
        },
        bottomBar = {
            // The keyboard takes a third of the screen and a blocking card another; together
            // they leave the transcript nowhere to go. So while a card asks something the
            // advisory strips fold into one row ([ComposerFoldRow]), and the card's own body
            // folds while the keyboard is up.
            //
            // `isImeVisible` rather than `ime.getBottom() > 0`: the bottom bar sits under an
            // `imePadding()`, and whether the raw inset still reaches this composable depends on
            // what the Scaffold and the window have consumed. Reading the inset's size made the
            // fold fail on exactly the screens that needed it — the card stayed at its full
            // height with the keyboard up and the transcript was gone.
            val keyboardUp = WindowInsets.isImeVisible
            val blocking = ui.pendingPermission != null || ui.pendingQuestion != null || ui.pendingPlanApproval != null
            // A card's body is capped against the room that is actually left, not a fixed 360dp
            // that a phone with a keyboard up does not have. The composer needs its own share
            // back; a card that takes the whole screen answers nothing.
            val screenHeight = LocalConfiguration.current.screenHeightDp.dp
            val cardBodyMax = if (keyboardUp) screenHeight * 0.22f else screenHeight * 0.40f
            // Remembered per request: a new card starts folded, and the choice survives a rotation.
            var stripsFolded by rememberSaveable(
                ui.pendingPermission?.requestId,
                ui.pendingQuestion?.questionId,
                ui.pendingPlanApproval?.approvalId,
            ) { mutableStateOf(true) }
            // Notes belong to the turn that is running; once it ends they describe
            // nothing the user can still act on, so they go with it.
            //
            // BOTH conditions, and neither is redundant. `noteTurnOpen` is the narrow
            // one — the server's own turn, not the optimistic `isInFlight` that is set
            // the moment Send is tapped and so also covers connect and attach. Most of
            // that window simply has no turn to steer (the note bounces), but the tail of
            // it does the real damage: once the server arms the turn and before it emits
            // `user_message`, a note is accepted and then wiped unread. `isInFlight` is
            // the broad backstop: several turn-end paths (transcript reconcile,
            // unreconciled-turn promotion) clear only that flag, and leaving a live note
            // button on a finished turn is worse than losing it a moment early.
            val noteChannelLive = ui.noteTurnOpen && ui.isInFlight
            // A note steered into the reply is shown there, as the user's message.
            val steered = ui.live?.segments.orEmpty().mapNotNullTo(HashSet()) { (it as? LiveSegment.Steer)?.noteId }
            val stripNotes = ui.feedbackNotes.filterNot { it.id in steered }
            // What runs beyond the reply — and outlives its turn.
            val runs = remember(ui.asyncTasks, ui.backgroundTasks, ui.delegatedChildren, ui.delegations, ui.live, ui.turns, ui.localTurns) {
                LiveRuns.collect(
                    asyncTasks = ui.asyncTasks,
                    foreground = runningSubAgents(ui.live),
                    background = ui.backgroundTasks,
                    delegatedChildren = ui.delegatedChildren,
                    launchTitle = { id -> launchCardTitle(ui.localTurns, id) ?: launchCardTitle(ui.turns, id) },
                    delegationBindings = ui.delegations.values,
                )
            }
            // What the fold hides, counted: each strip below is skipped rather than composed.
            val foldedStrips = listOf(
                runs.count > 0,
                composerStatusShows(ui.apiRetry, ui.sessionFailures, ui.isInFlight),
                ui.sendStatus != null && ui.isInFlight,
                ui.attachments.isNotEmpty(),
                stripNotes.isNotEmpty() && noteChannelLive,
                ui.queue.isNotEmpty(),
                ui.configStale?.dismissed == false,
            ).count { it }
            // The strips fold for one reason only: a blocking card is asking something and the
            // keyboard is up (or about to be), which together leave the transcript nowhere to go.
            // They never fold on their own — a count and a chevron would hide a retry, a queue or
            // a note behind a tap, and those are exactly the rows telling the user what the turn
            // is doing. Visible, just short: each strip caps at [DOCK_STRIP_MAX_HEIGHT].
            val foldStrips = blocking && foldedStrips > 0
            Column(Modifier.imePadding()) {
                ui.pendingPermission?.let { p ->
                    PermissionRequestCard(
                        parsed = p.parsed,
                        options = p.options,
                        onRespond = viewModel::respondPermission,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        queued = p.queued,
                        keyboardUp = keyboardUp,
                        maxBodyHeight = cardBodyMax,
                    )
                }
                ui.pendingQuestion?.let { q ->
                    AskQuestionCard(
                        questionId = q.questionId,
                        questions = q.questions,
                        onSubmit = viewModel::answerQuestion,
                        onSkip = viewModel::dismissQuestion,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        keyboardUp = keyboardUp,
                        maxBodyHeight = cardBodyMax,
                    )
                }
                ui.pendingPlanApproval?.let { p ->
                    PlanApprovalCard(
                        planMarkdown = p.planMarkdown,
                        onAnswer = viewModel::answerPlanApproval,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        keyboardUp = keyboardUp,
                        maxBodyHeight = cardBodyMax,
                    )
                }
                // Opened from a to-do: say who drives it, and what chatting here does to it.
                viewModel.drivenByTaskId?.let { taskId ->
                    var drivenShown by rememberSaveable { mutableStateOf(true) }
                    if (drivenShown) TaskDrivenBanner(taskId, onDismiss = { drivenShown = false })
                }
                // Keep the last shown message so the exit animation has content to fade.
                var lastNotice by remember { mutableStateOf("") }
                var lastNoticeIsError by remember { mutableStateOf(false) }
                LaunchedEffect(ui.notice) {
                    ui.notice?.let { lastNotice = it; lastNoticeIsError = ui.noticeIsError }
                }
                AnimatedVisibility(
                    visible = ui.notice != null,
                    enter = expandVertically(tween(220)) + fadeIn(tween(220)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(180)),
                ) {
                    NoticeBanner(lastNotice, lastNoticeIsError, onDismiss = viewModel::dismissNotice)
                }
                if (foldStrips) ComposerFoldRow(foldedStrips, stripsFolded) { stripsFolded = !stripsFolded }
                ComposerStrips(folded = foldStrips && stripsFolded) {
                    LiveRunsBar(runs, ui.agent.displayName, onStopTask = viewModel::stopAsyncTask, onOpenConversation = onOpenConversation)
                    ComposerStatusStrips(
                        retry = ui.apiRetry,
                        failures = ui.sessionFailures,
                        running = ui.isInFlight,
                        onDismissFailures = viewModel::dismissSessionFailures,
                    )
                    AnimatedVisibility(
                        visible = ui.sendStatus != null && ui.isInFlight,
                        enter = fadeIn(tween(160)),
                        exit = fadeOut(tween(160)),
                    ) {
                        SendStatusLine(ui.sendStatus ?: "")
                    }
                    if (ui.attachments.isNotEmpty()) AttachmentStrip(ui.attachments, onRemove = viewModel::removeAttachment)
                    if (stripNotes.isNotEmpty() && noteChannelLive) FeedbackNotesStrip(stripNotes)
                    if (ui.queue.isNotEmpty()) {
                        QueueStrip(
                            items = ui.queue,
                            // While a turn runs the queue waits for it anyway.
                            paused = ui.queuePaused && !ui.isInFlight,
                            onResume = viewModel::resumeQueue,
                            onEdit = { id ->
                                // Back into the composer, after anything already being written there.
                                viewModel.takeQueued(id)?.let { item ->
                                    // Queued text is in its wire form; its mention links read as tokens.
                                    val restored = viewModel.composer.restore(item.text)
                                    draft = if (draft.isBlank()) restored else draft.trimEnd() + "\n" + restored
                                }
                            },
                            onRemove = viewModel::removeQueued,
                        )
                    }
                    ui.configStale?.takeIf { !it.dismissed }?.let { stale ->
                        ConfigStaleBanner(
                            stale = stale,
                            turnRunning = ui.isInFlight,
                            onReconnect = viewModel::reapplyConfig,
                            onDismiss = viewModel::dismissConfigStale,
                            remoteControlOn = ui.remoteControl != null,
                        )
                    }
                }
                // A session that couldn't load takes the composer's place: a send would only
                // fail the same way.
                val loadError = ui.sessionLoadError
                if (loadError != null) {
                    SessionLoadErrorBanner(
                        error = loadError,
                        onReload = viewModel::reloadAfterLoadFailure,
                        onNewSession = loadError.folderId?.let { id -> { onOpenSession(id) } },
                    )
                } else ComposeBar(
                    text = draft,
                    onTextChange = { draft = it },
                    // The `@` mentions leave as the web's Markdown links: from here on (the queue
                    // included) the text is in its wire form.
                    onSend = {
                        viewModel.send(viewModel.composer.encode(draft))
                        draft = ""
                    },
                    isInFlight = ui.isInFlight,
                    onStop = viewModel::cancel,
                    // The insert sheet: a photo, a file, or one of the agent's own lists. It opens
                    // mid-turn too — the action row gives the field its width back, so the "+" costs
                    // the draft nothing, and a file or an expert is exactly what a running turn's
                    // next note is made of.
                    onPlus = { showInsert = true },
                    onQueue = if (ui.isInFlight) ({
                        viewModel.send(viewModel.composer.encode(draft))
                        draft = ""
                    }) else null,
                    // The agent and its model, where the draft is written; the sheet behind it is
                    // the same one the top bar used to open.
                    leading = {
                        ComposerOptionsChip(
                            viewModel = viewModel,
                            agent = ui.agent,
                            isInFlight = ui.isInFlight,
                            conversationId = ui.summary?.id,
                            sheetOpen = showOptions,
                        ) { showOptions = true }
                    },
                    onExpand = { showFullComposer = true },
                    canSendOverride = ui.attachments.isNotEmpty(),
                    onSendNote = if (ui.supportsNotes && noteChannelLive) {
                        {
                            val sent = draft
                            scope.launch {
                                // Clear only once the note is really with the server, and
                                // only if the composer still holds what was sent — a refusal
                                // (or an edit made while it was in flight) leaves the text
                                // exactly where the user can see it.
                                // Sent in its wire form; compared against what the field showed.
                                if (viewModel.sendNote(viewModel.composer.encode(sent)).await() && draft == sent) draft = ""
                            }
                        }
                    } else {
                        null
                    },
                    noteLandsInstantly = ui.notesLandInstantly,
                    sendingNote = ui.sendingNote,
                    suggestion = ui.promptSuggestion?.takeIf { !ui.isInFlight },
                    suggestions = viewModel.composer,
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when {
                ui.loading && !hasContent ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        LoadingView(message = stringResource(R.string.common_loading))
                    }

                ui.error != null && !hasContent ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        InlineError(
                            icon = Icons.Rounded.Forum,
                            title = stringResource(R.string.session_load_failed),
                            message = ui.error!!,
                            onRetry = viewModel::load,
                            retryLabel = stringResource(R.string.common_retry),
                        )
                    }

                !hasContent ->
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(
                            icon = Icons.Rounded.Forum,
                            title = if (ui.isNew) {
                                stringResource(R.string.session_new_task)
                            } else {
                                stringResource(R.string.session_empty_title)
                            },
                            message = stringResource(R.string.session_empty_message),
                        )
                    }

                else -> CompositionLocalProvider(
                    LocalTimelineScroll provides scrollToId,
                    LocalReplyFoldActions provides foldActions,
                    LocalDisclosures provides disclosures,
                    LocalActivityLive provides activityLive,
                    LocalDelegationTasks provides delegationTasks,
                    LocalOpenConversation provides onOpenConversation,
                    LocalGoalControl provides goalControl,
                    LocalForkControl provides forkControl,
                    LocalMessageActions provides messageActions,
                    androidx.compose.ui.platform.LocalUriHandler provides uriHandler,
                    LocalRichBlockGrew provides richBlockGrew,
                    LocalServerImages provides serverImages,
                    LocalMarkdownImage provides markdownImages,
                    // Client-only: tint find-query matches in the transcript it lands on.
                    LocalFindQuery provides findQuery,
                ) {
                    // A reading column, not the full width of a tablet: prose and diffs stop
                    // being readable well before a 1000dp line.
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.fillMaxWidth().widthIn(max = 720.dp),
                            contentPadding = PaddingValues(start = 12.dp, end = 16.dp, top = 8.dp, bottom = 12.dp),
                        ) {
                            if (ui.hasOlderTurns) {
                                item(key = "__timeline_older_loader__", contentType = "older-loader") {
                                    OlderHistoryRow(loading = ui.loadingOlder)
                                }
                            }
                            items(nodes, key = { it.id }, contentType = { it.contentTypeKey }) { node ->
                                // No item animation: every change lands at once. A fade blinked a
                                // re-keyed row (live → saved, a pending prompt → the saved one) out
                                // and back, left a removed row over its successor, and after any
                                // index snap faded every row on screen in anew ([followToEnd]).
                                // Moves alone slid rows across the ones that land in place — the
                                // reply's text, a row just inserted — as a turn ended or a reply
                                // folded.
                                val row: @Composable () -> Unit = {
                                    TimelineRow(
                                        marker = node.marker,
                                        connectTop = node.connectTop,
                                        connectBottom = node.connectBottom,
                                        startsGroup = node.startsGroup,
                                        rail = node.rail,
                                    ) {
                                        NodeBody(node)
                                    }
                                }
                                // The line sits above the row, not inside it, so it spans the
                                // column and the rail runs on into the message below it.
                                if (node.id == unreadNodeId) {
                                    Column {
                                        UnreadDivider()
                                        row()
                                    }
                                } else {
                                    row()
                                }
                            }
                            item(key = "__timeline_bottom_anchor__") { Spacer(Modifier.height(1.dp)) }
                        }
                    }
                }
            }
            // Floating "jump to latest" — overlaid bottom-center OVER the transcript rather
            // than sitting in the composer stack, where its full-width row pushed the bottom
            // of the transcript up under a band. Shown only while scrolled up — not while
            // following, when growth puts the end out of view for the frame before the follow.
            AnimatedVisibility(
                visible = hasContent && !isAtBottom && !stick,
                enter = fadeIn(tween(150)),
                exit = fadeOut(tween(150)),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
            ) {
                JumpToLatestButton {
                    stick = true
                    repin = true
                    jumped = true
                    scope.launch { listState.animateScrollToItem(nodes.size + headerCount) }
                }
            }
        }
    }
    if (showNav) {
        val window = ui.window
        val above = remember(ui.outline, window) {
            val ready = ui.outline as? OutlineState.Ready
            if (ready != null && window != null) MessageNav.outlinePrefix(ready.outline, window) else null
        }
        val entries = remember(above, ui.turns, ui.localTurns, ui.pendingUserTurns) {
            MessageNav.entries(above.orEmpty(), ui.turns + ui.localTurns + ui.pendingUserTurns)
        }
        // The message being read: the one at or above the top of the viewport.
        val current = remember(nodes, headerCount) {
            val top = (listState.firstVisibleItemIndex - headerCount).coerceIn(0, (nodes.size - 1).coerceAtLeast(0))
            (top downTo 0).firstNotNullOfOrNull { i -> nodes.getOrNull(i)?.takeIf { it.content is NodeContent.User }?.id }
        }
        val hasEarlier = window?.hasOlder == true && ui.outlineSupported
        MessageNavSheet(
            entries = entries,
            numbered = window?.hasOlder != true || above != null,
            outline = ui.outline,
            hasEarlier = hasEarlier,
            currentTurnId = current,
            running = ui.isInFlight,
            onRetryEarlier = viewModel::loadOutline,
            onPick = { entry ->
                showNav = false
                viewModel.revealTurn(entry.turnId, entry.turnIndex)
            },
            onDismiss = { showNav = false },
        )
    }
}

/**
 * The session's top bar: back button · title · actions, laid out so the actions can never cover
 * the back button.
 *
 * Material 3's `TopAppBar` measures its actions row against the bar's FULL width and places it
 * flush right, so a row wider than (bar − back button) is drawn over the back button — which is
 * how the bookmark icon came to sit on top of Back. Here the title takes the weight instead: the
 * actions are measured against what is left after the back button, so they stop at its edge, and
 * the title gets the rest. What the title is left with is then a matter of what the actions hold
 * (see [EXPANDED_TOP_BAR_WIDTH_DP]).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionTopBar(
    title: @Composable () -> Unit,
    titleStyle: TextStyle,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val colors = CodegTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .windowInsetsPadding(TopAppBarDefaults.windowInsets)
            .heightIn(min = 64.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.common_back),
                tint = colors.textPrimary,
            )
        }
        Box(Modifier.weight(1f).padding(horizontal = 4.dp)) {
            ProvideTextStyle(titleStyle.copy(color = colors.textPrimary)) { title() }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/**
 * Head-of-transcript row for the history still on the server. It is a status
 * line, not a button: the page is requested by scrolling near it, and a row that
 * looks tappable but loads on approach reads as broken when it starts by itself.
 */
@Composable
private fun OlderHistoryRow(loading: Boolean) {
    val colors = CodegTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(
                Modifier.size(14.dp),
                strokeWidth = 1.5.dp,
                color = colors.textTertiary,
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            stringResource(R.string.session_older_history),
            fontSize = 12.sp,
            color = colors.textTertiary,
        )
    }
}

/** "New since your last visit" — a hairline with a label, above the first message read after it. */
@Composable
private fun UnreadDivider() {
    val colors = CodegTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        HorizontalDivider(Modifier.weight(1f), color = colors.accent.copy(alpha = 0.45f))
        Text(stringResource(R.string.session_new_messages), fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.accent)
        HorizontalDivider(Modifier.weight(1f), color = colors.accent.copy(alpha = 0.45f))
    }
}

/** A circular "jump to latest" affordance, floated above the composer when scrolled up. */
@Composable
private fun JumpToLatestButton(onClick: () -> Unit) {
    val colors = CodegTheme.colors
    Box(
        Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(colors.bgElevated.copy(alpha = 0.96f))
            .border(0.5.dp, colors.surfaceStroke, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.ArrowDownward,
            contentDescription = stringResource(R.string.session_jump_to_latest),
            tint = colors.accent,
            modifier = Modifier.size(22.dp),
        )
    }
}

/**
 * The one row the composer dock's advisory strips fold into while a blocking card asks
 * something: how many are hidden, and the tap that shows them.
 */
@Composable
private fun ComposerFoldRow(count: Int, folded: Boolean, onToggle: () -> Unit) {
    val colors = CodegTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.bgElevated.copy(alpha = 0.92f))
            .clickable(role = Role.Button, onClickLabel = stringResource(R.string.composer_more_status_toggle), onClick = onToggle)
            .heightIn(min = 40.dp)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            if (folded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(18.dp),
        )
        Text(pluralStringResource(R.plurals.composer_more_status, count, count), fontSize = 12.sp, color = colors.textSecondary)
    }
}

/**
 * The composer dock's advisory strips — what runs, the retry line, attachments, steering notes,
 * the queue, the config banner. While [folded] they are not composed at all: a hidden strip
 * costs nothing, and [ComposerFoldRow] is all the dock gives up for them.
 */
@Composable
private fun ComposerStrips(folded: Boolean, content: @Composable ColumnScope.() -> Unit) {
    if (!folded) Column(content = content)
}

/**
 * The running-command line: what the turn is doing right now ("Running <tool>…", where the
 * title of a shell call IS the command line).
 *
 * It is a status, not the command's body — the transcript's own tool card is where a command is
 * read. Uncapped, a long one wrapped as many times as the command had words and the dock grew
 * upward with it, so it stops at [RUN_STATUS_MAX_LINES] and ellipsizes.
 */
@Composable
private fun SendStatusLine(status: String) {
    val colors = CodegTheme.colors
    Text(
        text = status,
        fontSize = 12.sp,
        color = colors.textTertiary,
        maxLines = RUN_STATUS_MAX_LINES,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.bgElevated.copy(alpha = 0.92f))
            .padding(horizontal = 16.dp, vertical = 4.dp),
    )
}

/**
 * The steering notes sent during the running turn, listed just above the composer.
 *
 * Read-only — a note can't be edited or withdrawn once the server has it. What each row
 * really carries is whether the note has *reached* the agent: delivery here is cooperative
 * (on the pull channel the agent picks notes up when it next checks), so "sent" and
 * "received" are different states, and only the second one can still change the turn.
 */
@Composable
private fun FeedbackNotesStrip(notes: List<FeedbackNote>) {
    val colors = CodegTheme.colors
    val scroll = rememberScrollState()
    // Past two rows the strip is capped and the newest note lands below the fold — where
    // the user would never see the note they just sent, nor its "received" flip. Follow the
    // tail on every append.
    LaunchedEffect(notes.size) { scroll.animateScrollTo(scroll.maxValue) }
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.bgElevated.copy(alpha = 0.92f))
            // A long turn can collect more notes than the composer should give up room for.
            .heightIn(max = DOCK_STRIP_MAX_HEIGHT)
            .verticalScroll(scroll)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        notes.forEach { note ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.codeSurface)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                // Decorative: the trailing label already states the status in words, and
                // announcing it twice is worse than not at all.
                Icon(
                    imageVector = if (note.isDelivered) Icons.Rounded.Check else Icons.Rounded.Schedule,
                    contentDescription = null,
                    tint = if (note.isDelivered) colors.accent else colors.textTertiary,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    note.text,
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    stringResource(if (note.isDelivered) R.string.feedback_read else R.string.feedback_waiting),
                    fontSize = 12.sp,
                    color = colors.textTertiary,
                )
            }
        }
    }
}

/**
 * The messages waiting for the running turn to end, in the order they will go out. [paused]
 * after a failure: they wait for "send now" ([onResume]) instead of going out on their own.
 */
@Composable
private fun QueueStrip(
    items: List<QueuedPrompt>,
    paused: Boolean,
    onResume: () -> Unit,
    onEdit: (String) -> Unit,
    onRemove: (String) -> Unit,
) {
    val colors = CodegTheme.colors
    val scroll = rememberScrollState()
    LaunchedEffect(items.size) { scroll.animateScrollTo(scroll.maxValue) }
    if (paused) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(colors.bgElevated.copy(alpha = 0.92f))
                .padding(start = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                Icons.Rounded.PauseCircle,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                stringResource(R.string.queue_paused),
                fontSize = 12.sp,
                lineHeight = 16.sp,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = onResume) {
                Text(stringResource(R.string.queue_send_now), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = colors.accent)
            }
        }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .background(colors.bgElevated.copy(alpha = 0.92f))
            .heightIn(max = DOCK_STRIP_MAX_HEIGHT)
            .verticalScroll(scroll)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        items.forEachIndexed { index, item ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.codeSurface)
                    .padding(start = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text("#${index + 1}", fontSize = 12.sp, color = colors.textTertiary)
                Text(
                    // Queued text is in its wire form; a mention reads as its label here.
                    ComposerReferenceCodec.foldLinks(item.text).ifEmpty {
                        pluralStringResource(R.plurals.queue_images, item.attachments.size, item.attachments.size)
                    },
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onEdit(item.id) }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.queue_edit),
                        tint = colors.textTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                IconButton(onClick = { onRemove(item.id) }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.queue_remove),
                        tint = colors.textTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun TaskDrivenBanner(taskId: Int, onDismiss: () -> Unit) {
    val colors = CodegTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(colors.accent.copy(alpha = 0.10f))
            .padding(start = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.board_driven_by_task, taskId), style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = colors.textPrimary)
            Text(stringResource(R.string.board_driven_by_task_hint), style = androidx.compose.material3.MaterialTheme.typography.labelSmall, color = colors.textSecondary)
        }
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.common_dismiss), tint = colors.textSecondary)
        }
    }
}

/**
 * One line of news above the composer. [isError] picks the tone: a failure is the danger wash
 * it always was, a confirmation ("Fork done", "Converted") rides the canvas instead — painting
 * both red made every success look like something had gone wrong.
 */
@Composable
private fun NoticeBanner(message: String, isError: Boolean, onDismiss: () -> Unit) {
    val colors = CodegTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (isError) colors.danger.copy(alpha = 0.14f) else colors.bgElevated.copy(alpha = 0.92f))
            .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = if (isError) colors.danger else colors.success,
            modifier = Modifier.size(14.dp),
        )
        Text(
            message,
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onDismiss) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.common_dismiss), tint = colors.textSecondary)
        }
    }
}

/** A horizontal strip of pending image attachments, each removable. */
@Composable
private fun AttachmentStrip(attachments: List<Attachment>, onRemove: (String) -> Unit) {
    val colors = CodegTheme.colors
    // A thumbnail, not an image viewer: 48dp reads as "this is attached" without the dock
    // giving up another 24dp of transcript for it.
    val thumb = 48.dp
    LazyRow(
        Modifier.fillMaxWidth().background(colors.bgElevated.copy(alpha = 0.92f)).padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(attachments, key = { it.id }) { att ->
            val bitmap = remember(att.id) {
                runCatching {
                    val bytes = android.util.Base64.decode(att.base64, android.util.Base64.DEFAULT)
                    android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }.getOrNull()
            }
            Box(Modifier.size(thumb)) {
                if (bitmap != null) {
                    Image(bitmap, contentDescription = stringResource(R.string.sessiondetail_attachment), contentScale = ContentScale.Crop, modifier = Modifier.size(thumb).clip(RoundedCornerShape(10.dp)))
                } else {
                    Box(Modifier.size(thumb).clip(RoundedCornerShape(10.dp)).background(colors.codeSurface))
                }
                // A 24dp badge with a 44dp target: the thumbnail takes no taps of its own, so
                // the overhang is harmless. No ripple — it would draw at the target's size.
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                        .touchTarget(24.dp, 44.dp)
                        .clip(CircleShape)
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onRemove(att.id) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(colors.bg.copy(alpha = 0.7f)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.common_remove), tint = colors.textPrimary, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

/** A thread's calls, in order, into [this] fold. */
private fun DelegationTaskFold.addCalls(entries: List<ThreadEntry>, bindings: Map<String, DelegationBinding>) {
    for (entry in entries) {
        val rows = (entry as? ThreadEntry.Reply)?.rows ?: continue
        for (part in rows.calls) (part as? RenderPart.Tool)?.let { add(it.vm, bindings) }
    }
}

/** In-conversation find bar: a query field, a match counter, and prev/next stepping. */
@Composable
private fun SessionFindBar(
    query: String,
    onQuery: (String) -> Unit,
    matchCount: Int,
    position: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val colors = CodegTheme.colors
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    // Opened to type: the field takes the focus and the keyboard comes up with it, so the
    // first tap is the query itself rather than a second tap on the field.
    LaunchedEffect(Unit) {
        focus.requestFocus()
        keyboard?.show()
    }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            singleLine = true,
            modifier = Modifier
                .weight(1f)
                .focusRequester(focus)
                // A hardware keyboard's Enter steps through the matches; the soft keyboard's
                // action key does the same through [keyboardActions].
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown || (event.key != Key.Enter && event.key != Key.NumPadEnter) || matchCount == 0) {
                        return@onPreviewKeyEvent false
                    }
                    if (event.isShiftPressed) onPrev() else onNext()
                    true
                },
            placeholder = { Text(stringResource(R.string.chat_find_hint), fontSize = 14.sp) },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { if (matchCount > 0) onNext() }),
        )
        // A fixed width: the count's digits change with the query, and a row that shifts under
        // the arrow buttons makes them a moving target.
        Text(
            text = if (matchCount == 0) {
                stringResource(R.string.chat_find_none)
            } else {
                stringResource(R.string.chat_find_count, position + 1, matchCount)
            },
            fontSize = 12.sp,
            color = colors.textSecondary,
            maxLines = 1,
            textAlign = TextAlign.End,
            modifier = Modifier.widthIn(min = 56.dp),
        )
        IconButton(onClick = onPrev, enabled = matchCount > 0) {
            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = stringResource(R.string.chat_find_prev), tint = colors.textSecondary)
        }
        IconButton(onClick = onNext, enabled = matchCount > 0) {
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = stringResource(R.string.chat_find_next), tint = colors.textSecondary)
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.common_dismiss), tint = colors.textSecondary)
        }
    }
}

/** A dialog listing this conversation's bookmarked messages; tapping one jumps to its turn. */
@Composable
private fun BookmarksDialog(
    bookmarks: List<Bookmark>,
    onJump: (String) -> Unit,
    onRemove: (Bookmark) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = CodegTheme.colors
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.bookmarks_title)) },
        text = {
            if (bookmarks.isEmpty()) {
                Text(stringResource(R.string.bookmarks_empty), color = colors.textSecondary)
            } else {
                Column(
                    Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    bookmarks.forEach { bm ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onJump(bm.turnId) }
                                .padding(start = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                                Text(
                                    text = bm.snippet.ifBlank { "…" },
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 13.sp,
                                    color = colors.textPrimary,
                                )
                                Text(
                                    text = RelativeTime.compact(context, Instant.ofEpochMilli(bm.at)),
                                    fontSize = 12.sp,
                                    color = colors.textTertiary,
                                )
                            }
                            IconButton(onClick = { onRemove(bm) }) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.message_unbookmark),
                                    tint = colors.textTertiary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_dismiss)) }
        },
    )
}
