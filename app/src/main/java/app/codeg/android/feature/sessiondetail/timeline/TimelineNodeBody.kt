package app.codeg.android.feature.sessiondetail.timeline

import android.content.Context
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.StartOffset
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.CallSplit
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.onLongClick
import app.codeg.android.feature.sessiondetail.EditEligibility
import app.codeg.android.feature.sessiondetail.EditResend
import app.codeg.android.feature.sessiondetail.ask.AskSelectionContainer
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.AddTask
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.codeg.android.R
import app.codeg.android.core.designsystem.component.touchTarget
import app.codeg.android.core.model.AgentType
import app.codeg.android.feature.sessiondetail.ReplyFork
import app.codeg.android.core.common.RelativeTime
import app.codeg.android.core.designsystem.markdown.MarkdownContent
import app.codeg.android.core.designsystem.markdown.SingleBlockView
import app.codeg.android.core.designsystem.theme.CodegTheme
import app.codeg.android.core.model.ContentBlock
import app.codeg.android.core.model.MessageTurn
import app.codeg.android.feature.sessiondetail.rendering.BackgroundTaskRowCard
import app.codeg.android.feature.sessiondetail.rendering.GoalCard
import app.codeg.android.feature.sessiondetail.rendering.Goals
import app.codeg.android.feature.sessiondetail.rendering.LocalActivityLive
import app.codeg.android.feature.sessiondetail.rendering.ToolWarning
import app.codeg.android.feature.sessiondetail.rendering.InlineImage
import app.codeg.android.feature.sessiondetail.rendering.LivePlanView
import app.codeg.android.feature.sessiondetail.rendering.ProposedPlanCard
import app.codeg.android.feature.sessiondetail.rendering.ReasoningBlock
import app.codeg.android.feature.sessiondetail.rendering.RenderPart
import app.codeg.android.feature.sessiondetail.rendering.ToolCallCard
import app.codeg.android.feature.sessiondetail.rendering.ToolGroupCard
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private val SuccessGreen: Color
    @Composable @ReadOnlyComposable get() = CodegTheme.colors.success

/** Scrolls the timeline to a node id — used by the footer's jump-to-question button. */
val LocalTimelineScroll = staticCompositionLocalOf<(String) -> Unit> { {} }

/**
 * "Fork from here", as the session screen offers it: [onFork] is null where no fork can go out
 * (no live connection, an agent that can't fork, a conversation not saved yet); [busy] while a
 * turn runs, which the server would refuse. [onFork] takes the turn to fork from, null for the
 * tail ([ReplyFork.Offer.forkFromTurnId]).
 */
data class ForkControl(val onFork: ((String?) -> Unit)?, val busy: Boolean, val onBlocked: (Int) -> Unit = {})

val LocalForkControl = staticCompositionLocalOf { ForkControl(onFork = null, busy = false) }

/**
 * What a message's long-press menu (and a reply's footer) offers, as the session screen decides
 * it. [onEdit] is null where no edit can go out — the connection never reported
 * `rewind_supported`, a sub-session's view — and then the menu has no edit at all; [editable]
 * names the user turns that offer one ([EditResend.editableTurns]); [editBlocked] is why the
 * edit can't go out right now, said on tap. [onAsk] (null: no Ask here) opens an ask about the
 * text it is handed. [onRefill] is the client-only "fill the composer": it drops the message's
 * text straight into the input box so it can be reused without retyping — it never needs the
 * server, so it is offered even where [onEdit] is not (an older server, a delegated sub-session).
 */
data class MessageActions(
    val editable: Map<String, EditEligibility> = emptyMap(),
    val onEdit: ((MessageTurn) -> Unit)? = null,
    val editBlocked: Int? = null,
    val onAsk: ((String) -> Unit)? = null,
    /** Put the message's text into the composer (null: no composer to fill). */
    val onRefill: ((String) -> Unit)? = null,
    /** Send this message's text again as a fresh prompt (null: nothing to send on). */
    val onResend: ((String) -> Unit)? = null,
    /** Turn ids already starred in this conversation (drawn as a filled bookmark). */
    val bookmarkedTurnIds: Set<String> = emptySet(),
    /** Star/unstar a message by (turnId, snippet); null where bookmarks aren't available. */
    val onToggleBookmark: ((String, String) -> Unit)? = null,
    val onNotice: (Int) -> Unit = {},
    /** Make a to-do from the text it is handed (null: no board on this server). */
    val onCreateTask: ((String) -> Unit)? = null,
)

val LocalMessageActions = staticCompositionLocalOf { MessageActions() }

/**
 * Renders a node's content to the right of the rail. A pure dispatcher that reuses
 * the existing render leaves verbatim — the timeline is only a new shell. Port of
 * the iOS `NodeBody`.
 */
@Composable
fun NodeBody(node: TimelineNode, modifier: Modifier = Modifier) {
    when (val c = node.content) {
        is NodeContent.User -> UserNodeBody(c.turn, modifier)
        is NodeContent.System -> SystemNodeBody(c.turn, modifier)
        is NodeContent.AssistantBlock ->
            if (c.streaming) {
                // A reply arriving word by word is invisible to a reader who cannot see the
                // screen. Politeness, not assertive: it may finish the sentence it is on first.
                val streamingLabel = stringResource(R.string.message_sending)
                Column(
                    modifier
                        .fillMaxWidth()
                        .semantics { liveRegion = LiveRegionMode.Polite; contentDescription = streamingLabel },
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    SingleBlockView(c.block, streaming = true, assistantReply = true)
                    BlinkingCaret()
                }
            } else {
                // Selectable, with "Ask" in its menu, where Ask is offered (U12).
                AskSelectionContainer(LocalMessageActions.current.onAsk) {
                    SingleBlockView(c.block, modifier, assistantReply = true)
                }
            }
        is NodeContent.Reasoning -> ReasoningBlock(c.text, modifier, streaming = c.streaming, disclosureKey = node.id)
        is NodeContent.Tool -> if (Goals.isGoalCall(c.vm.rawName)) GoalCard(c.vm, modifier) else ToolCallCard(c.vm, modifier)
        is NodeContent.ToolGroup -> ToolGroupCard(c.items, modifier, streaming = c.streaming, disclosureKey = node.id)
        is NodeContent.Image -> InlineImage(c.image, c.caption, modifier)
        is NodeContent.Compaction -> ContextCompactionDivider(c.part, modifier)
        is NodeContent.Footer -> TurnFooter(c, node.agent, modifier)
        is NodeContent.Plan -> LivePlanView(c.entries, modifier)
        is NodeContent.ProposedPlan -> ProposedPlanCard(c.markdown, c.streaming, modifier)
        // Blocked on a card above the composer, the agent isn't thinking: say who it waits on.
        is NodeContent.Thinking -> if (LocalActivityLive.current.awaitingUser) {
            Text(
                stringResource(R.string.activity_waiting_on_you),
                fontSize = 12.sp,
                color = ToolWarning,
                modifier = modifier.padding(vertical = 3.dp),
            )
        } else {
            ThinkingShimmer(modifier)
        }
        is NodeContent.Error -> InlineTurnError(c.message, c.details, modifier)
        is NodeContent.ReplyHeader -> ReplyHeaderBody(c, modifier)
        is NodeContent.ReplyFoot -> ReplyFootBody(c, modifier)
        is NodeContent.BackgroundTask -> BackgroundTaskRowCard(c.row, c.launch, key = node.id, modifier = modifier)
        is NodeContent.GoalRun -> GoalRunRow(c, modifier, disclosureKey = node.id)
        is NodeContent.Unsupported -> Text(
            stringResource(R.string.timeline_unsupported_block, c.type),
            fontSize = 12.sp,
            color = CodegTheme.colors.textTertiary,
            modifier = modifier,
        )
    }
}

/**
 * The user's prompt — a left-aligned faint-accent card filling the content column. A long press
 * opens its menu: Copy, and — where [LocalMessageActions] offers them — Edit message and Ask.
 */
@Composable
private fun UserNodeBody(turn: MessageTurn, modifier: Modifier) {
    val colors = CodegTheme.colors
    val actions = LocalMessageActions.current
    val clipboard = LocalClipboardManager.current
    var menu by remember { mutableStateOf(false) }
    val text = remember(turn) { EditResend.originalText(turn).trim() }
    val eligibility = actions.editable[turn.id].takeIf { actions.onEdit != null }
    val menuLabel = stringResource(R.string.message_menu_label)
    Box(modifier.fillMaxWidth()) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(colors.accent.copy(alpha = 0.12f))
                .border(0.5.dp, colors.accent.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // The actions move off the long press (which now selects text) onto this ⋮. A 22dp
            // icon takes a 40dp target: the row keeps its height, and the bubble's clip trims
            // the few dp that would fall outside it.
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Box(
                    Modifier
                        .touchTarget(22.dp, 40.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button) { menu = true }
                        .semantics { onLongClick(menuLabel) { menu = true; true } },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.MoreVert, contentDescription = menuLabel, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
                }
            }
            // Freely selectable: copy any part of a sent message, not just the whole thing.
            AskSelectionContainer(actions.onAsk) {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (block in turn.blocks) {
                        when (block) {
                            is ContentBlock.Text -> if (block.text.isNotBlank()) MarkdownContent(block.text)
                            is ContentBlock.Image -> InlineImage(block.image, null)
                            is ContentBlock.ImageGeneration ->
                                if (block.image != null) InlineImage(block.image, block.revisedPrompt)
                                else if (!block.revisedPrompt.isNullOrBlank()) MarkdownContent(block.revisedPrompt)
                            else -> {}
                        }
                    }
                }
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            if (text.isNotEmpty()) DropdownMenuItem(
                text = { Text(stringResource(R.string.timeline_copy)) },
                leadingIcon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
                onClick = { menu = false; clipboard.setText(AnnotatedString(text)) },
            )
            // Markdown stripped: what one wants when pasting a reply into a chat or a doc.
            if (text.isNotEmpty()) DropdownMenuItem(
                text = { Text(stringResource(R.string.message_copy_plain)) },
                onClick = { menu = false; clipboard.setText(AnnotatedString(text.toPlainText())) },
            )
            // Fill the message back into the composer. Offered on its own — never gated on the
            // server-side edit — so any sent message can be reused as the next prompt.
            val onRefill = actions.onRefill
            if (onRefill != null && text.isNotEmpty()) DropdownMenuItem(
                text = { Text(stringResource(R.string.message_refill_composer)) },
                leadingIcon = { Icon(Icons.Rounded.ContentPaste, contentDescription = null) },
                onClick = { menu = false; onRefill(text) },
            )
            // Send it again — for a message the server never got (a network failure).
            val onResend = actions.onResend
            if (onResend != null && text.isNotEmpty()) DropdownMenuItem(
                text = { Text(stringResource(R.string.message_resend)) },
                leadingIcon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
                onClick = { menu = false; onResend(text) },
            )
            val onToggleBookmark = actions.onToggleBookmark
            if (onToggleBookmark != null && text.isNotEmpty()) {
                val starred = turn.id in actions.bookmarkedTurnIds
                DropdownMenuItem(
                    text = { Text(stringResource(if (starred) R.string.message_unbookmark else R.string.message_bookmark)) },
                    leadingIcon = {
                        Icon(
                            if (starred) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = null,
                        )
                    },
                    onClick = { menu = false; onToggleBookmark(turn.id, text) },
                )
            }
            val onEdit = actions.onEdit
            if (onEdit != null && eligibility != null) DropdownMenuItem(
                text = { Text(stringResource(R.string.edit_message)) },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                // Kept in the menu while it can't go out, saying why on tap (the desktop greys it).
                modifier = Modifier.alpha(if (actions.editBlocked != null || eligibility != EditEligibility.EDITABLE) 0.5f else 1f),
                onClick = {
                    menu = false
                    when {
                        eligibility == EditEligibility.IMAGES_NOT_STORED -> actions.onNotice(R.string.edit_message_images_not_stored)
                        actions.editBlocked != null -> actions.onNotice(actions.editBlocked)
                        else -> onEdit(turn)
                    }
                },
            )
            val onAsk = actions.onAsk
            if (onAsk != null && text.isNotEmpty()) DropdownMenuItem(
                text = { Text(stringResource(R.string.ask_about_this)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null) },
                onClick = { menu = false; onAsk(text) },
            )
            val onCreateTask = actions.onCreateTask
            if (onCreateTask != null && text.isNotEmpty()) DropdownMenuItem(
                text = { Text(stringResource(R.string.board_create_from_message)) },
                leadingIcon = { Icon(Icons.Rounded.AddTask, contentDescription = null) },
                onClick = { menu = false; onCreateTask(text) },
            )
        }
    }
}

/** A system note — a dim, card-less log line. */
@Composable
private fun SystemNodeBody(turn: MessageTurn, modifier: Modifier) {
    val text = remember(turn) { systemText(turn) }
    Text(
        text,
        fontSize = 12.sp,
        color = CodegTheme.colors.textTertiary,
        modifier = modifier.fillMaxWidth(),
    )
}

/** Per-reply action + metadata row: Copy · ⋯ (everything else) · model · time/tokens. */
@Composable
private fun TurnFooter(footer: NodeContent.Footer, agent: AgentType, modifier: Modifier) {
    val turn = footer.turn
    val colors = CodegTheme.colors
    val context = LocalContext.current
    // Copy text joins every block → memoize it. Meta stays live so the relative time
    // ("47m") keeps ticking rather than freezing at whatever it was when first composed.
    val copyText = remember(turn) {
        turn.blocks
            .mapNotNull { (it as? ContentBlock.Text)?.text?.takeIf { t -> t.isNotBlank() } }
            .joinToString("\n\n")
    }
    val meta = buildList {
        add(RelativeTime.compact(context, turn.completedAt ?: turn.timestamp))
        val tokens = turn.usage?.total ?: 0
        if (tokens > 0) add(compactTokens(tokens))
        // The time the reply took is its header's (see [ReplyHeaderBody]).
    }.joinToString(" · ")

    Row(
        modifier.fillMaxWidth().padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (copyText.isNotEmpty()) CopyButton(copyText, Modifier.heightIn(min = 44.dp))
        FooterActionsMenu(footer, agent, copyText)
        // The model name takes the gap and gives way first: the meta is measured before it, so
        // it keeps its full width however long the model name is.
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            turn.model?.takeIf { it.isNotBlank() }?.let {
                Text(it, fontFamily = FontFamily.Monospace, fontSize = 12.sp, color = colors.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Text(meta, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.textTertiary, maxLines = 1)
    }
}

/**
 * What a reply's footer offers beyond copy, behind one ⋯: bookmark, ask, make a to-do, jump to
 * the question, fork. They were inline 11sp labels, about 20dp tall and up to six across — real
 * touch targets don't fit in that row, and a thumb brushing it is how a fork came to need a
 * confirm dialog.
 */
@Composable
private fun FooterActionsMenu(footer: NodeContent.Footer, agent: AgentType, copyText: String) {
    val colors = CodegTheme.colors
    val actions = LocalMessageActions.current
    val scroll = LocalTimelineScroll.current
    val forkControl = LocalForkControl.current
    val hasText = copyText.isNotEmpty()
    val onToggleBookmark = actions.onToggleBookmark?.takeIf { hasText }
    val onAsk = actions.onAsk?.takeIf { hasText }
    val onCreateTask = actions.onCreateTask?.takeIf { hasText }
    val questionId = footer.questionId
    val fork = footer.forkOffer(agent)?.takeIf { forkControl.onFork != null }
    if (onToggleBookmark == null && onAsk == null && onCreateTask == null && questionId == null && fork == null) return

    var menu by remember { mutableStateOf(false) }
    var confirmFork by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { menu = true }, modifier = Modifier.size(40.dp)) {
            Icon(Icons.Rounded.MoreVert, contentDescription = stringResource(R.string.reply_menu_label), tint = colors.textTertiary, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            if (onToggleBookmark != null) {
                val starred = footer.turn.id in actions.bookmarkedTurnIds
                DropdownMenuItem(
                    text = { Text(stringResource(if (starred) R.string.message_unbookmark else R.string.message_bookmark)) },
                    leadingIcon = { Icon(if (starred) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, contentDescription = null) },
                    onClick = { menu = false; onToggleBookmark(footer.turn.id, copyText) },
                )
            }
            if (onAsk != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.ask_about_this)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null) },
                    onClick = { menu = false; onAsk(copyText) },
                )
            }
            if (onCreateTask != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.board_create_from_message)) },
                    leadingIcon = { Icon(Icons.Rounded.AddTask, contentDescription = null) },
                    onClick = { menu = false; onCreateTask(copyText) },
                )
            }
            if (questionId != null) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.timeline_scroll_to_question)) },
                    leadingIcon = { Icon(Icons.Rounded.ArrowUpward, contentDescription = null) },
                    onClick = { menu = false; scroll(questionId) },
                )
            }
            if (fork != null) {
                val blocked = when {
                    forkControl.busy -> R.string.fork_busy
                    !fork.ready -> R.string.fork_not_ready
                    else -> null
                }
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.fork_from_here)) },
                    leadingIcon = { Icon(Icons.AutoMirrored.Rounded.CallSplit, contentDescription = null) },
                    // Kept in the menu while it can't go out, saying why on tap (the desktop greys it).
                    modifier = Modifier.alpha(if (blocked != null) 0.5f else 1f),
                    onClick = {
                        menu = false
                        if (blocked != null) forkControl.onBlocked(blocked) else confirmFork = true
                    },
                )
            }
        }
    }
    // A fork renames this conversation and moves it onto a new session: confirmed, as it was
    // when it sat in the footer.
    if (confirmFork && fork != null) {
        AlertDialog(
            onDismissRequest = { confirmFork = false },
            containerColor = colors.bgElevated,
            title = { Text(stringResource(R.string.fork_confirm_title), color = colors.textPrimary) },
            text = { Text(stringResource(R.string.fork_confirm_message), color = colors.textSecondary) },
            confirmButton = {
                TextButton(onClick = { confirmFork = false; forkControl.onFork?.invoke(fork.forkFromTurnId) }) {
                    Text(stringResource(R.string.fork_confirm), color = colors.accent)
                }
            },
            dismissButton = { TextButton(onClick = { confirmFork = false }) { Text(stringResource(R.string.common_cancel), color = colors.textSecondary) } },
        )
    }
}

/** [modifier] lets a caller outside the dense footer row grow the hit area to a real target
 *  (the footer's own is sized to sit inline with 10sp metadata). */
@Composable
private fun CopyButton(text: String, modifier: Modifier = Modifier) {
    val colors = CodegTheme.colors
    val clipboard = LocalClipboardManager.current
    val haptics = LocalHapticFeedback.current
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) { if (copied) { delay(1500); copied = false } }
    Row(
        modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable {
                clipboard.setText(AnnotatedString(text))
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                copied = true
            }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Crossfade(copied, label = "copy-icon") { c ->
            Icon(
                if (c) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                contentDescription = null,
                tint = if (c) SuccessGreen else colors.textTertiary,
                modifier = Modifier.size(13.dp),
            )
        }
        Text(if (copied) stringResource(R.string.timeline_copied) else stringResource(R.string.timeline_copy), fontSize = 12.sp, color = colors.textTertiary)
    }
}

/** Three pulsing dots shown before the agent's first token. Port of iOS `ThinkingShimmer`. */
@Composable
fun ThinkingShimmer(modifier: Modifier = Modifier) {
    val colors = CodegTheme.colors
    val transition = rememberInfiniteTransition(label = "thinking")
    Row(
        modifier.padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (i in 0..2) {
            val a by transition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse, StartOffset(i * 180)),
                label = "dot-$i",
            )
            Spacer(
                Modifier
                    .size(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.textTertiary.copy(alpha = a)),
            )
        }
    }
}

/** A blinking text cursor trailing streamed prose. */
@Composable
private fun BlinkingCaret() {
    val transition = rememberInfiniteTransition(label = "caret")
    val a by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(530), RepeatMode.Reverse),
        label = "caret-alpha",
    )
    Text("▌", fontFamily = FontFamily.Monospace, fontSize = 14.sp, color = CodegTheme.colors.accent, modifier = Modifier.alpha(a))
}

/**
 * The context-compaction boundary: a hairline running the content width with a small
 * archive glyph + label centred on it. Deliberately chrome-less (no card, no border) —
 * it marks "the conversation's context was compacted here", it is not something the
 * agent *did*. Web `ContextCompactionCard`.
 *
 * The before/after token counts show only for a real reduction (a no-op delta would read
 * as a bug; codex sends none), the time it took once it is done. A summary the server
 * claims for the call opens under the divider.
 */
@Composable
fun ContextCompactionDivider(part: RenderPart.Compaction, modifier: Modifier = Modifier) {
    val colors = CodegTheme.colors
    val (before, after) = part.before to part.after
    val label = when {
        part.failed -> stringResource(R.string.compaction_failed)
        part.running -> stringResource(R.string.compaction_running)
        before != null && after != null && before != after ->
            stringResource(R.string.compaction_done_tokens, groupDigits(before), groupDigits(after))
        else -> stringResource(R.string.compaction_done)
    }
    val duration = part.durationMs?.takeIf { !part.failed && !part.running && it > 0 }?.let { ms ->
        val seconds = ms / 1000.0
        if (seconds >= 10) "${seconds.roundToInt()}s" else String.format(java.util.Locale.ROOT, "%.1fs", seconds)
    }
    val summary = part.summary?.takeIf { it.isNotBlank() }
    var summaryOpen by remember { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 2.dp).alpha(if (part.running) 0.65f else 1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            HorizontalDivider(Modifier.weight(1f), color = colors.hairline)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                val tint = if (part.failed) colors.danger else colors.textTertiary
                Icon(Icons.Rounded.Archive, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
                Text(label, fontSize = 12.sp, color = tint)
                if (duration != null) Text("· $duration", fontSize = 12.sp, color = colors.textTertiary.copy(alpha = 0.75f))
                if (summary != null) {
                    Row(
                        Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { summaryOpen = !summaryOpen }
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.compaction_summary), fontSize = 12.sp, color = colors.textTertiary)
                        Icon(
                            if (summaryOpen) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
            HorizontalDivider(Modifier.weight(1f), color = colors.hairline)
        }
        if (summary != null && summaryOpen) {
            Box(
                Modifier
                    .padding(top = 4.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .border(0.5.dp, colors.hairline, RoundedCornerShape(8.dp))
                    .background(colors.bgElevated.copy(alpha = 0.4f))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                MarkdownContent(summary)
            }
        }
    }
}

/** Thousands separators for the token counts, in the user's locale. */
private fun groupDigits(value: Int): String = String.format(java.util.Locale.getDefault(), "%,d", value)

/**
 * A danger banner for a turn-tail error / cancellation. Port of iOS `InlineTurnError`.
 *
 * [details] is the server's diagnostic evidence for an error codeg inferred — the agent's
 * stderr tail and what codeg failed to parse. It stays behind a disclosure and out of the
 * message line: it is multi-line raw agent output, and only wanted once the user asks why.
 */
@Composable
fun InlineTurnError(message: String, details: String? = null, modifier: Modifier = Modifier) {
    val colors = CodegTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(colors.danger.copy(alpha = 0.10f))
            .border(0.5.dp, colors.danger.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Rounded.WarningAmber, null, tint = colors.danger, modifier = Modifier.size(14.dp))
            Text(message, fontSize = 12.sp, color = colors.danger, modifier = Modifier.weight(1f))
        }
        details?.takeIf { it.isNotBlank() }?.let { ErrorDetailsDisclosure(it) }
    }
}

/** Guard against a pathological stderr tail. The server bounds this already, but that
 *  bound is its own — not one this card's layout agreed to. */
private const val MAX_ERROR_DETAIL_CHARS = 4_000

@Composable
private fun ErrorDetailsDisclosure(details: String) {
    val colors = CodegTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val label = stringResource(R.string.timeline_error_details)
    val stateLabel = stringResource(
        if (expanded) R.string.common_expanded else R.string.common_collapsed,
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            Modifier
                .clip(RoundedCornerShape(6.dp))
                .clickable { expanded = !expanded }
                // The label is 11sp to sit under the error line without competing with it,
                // which leaves the text itself well under the 48dp minimum target. Grow the
                // hit area instead of the type: the row is inside a scrolling transcript, so
                // a target that has to be aimed at costs a scroll every miss.
                .heightIn(min = 44.dp)
                .padding(horizontal = 6.dp)
                // The chevron carries the state visually and is decorative, so the row that is
                // actually clickable has to carry it for a screen reader. `stateDescription`,
                // not `toggleableState`: the latter is announced as checked/unchecked, which
                // describes a checkbox rather than a section that opens.
                .semantics {
                    contentDescription = label
                    stateDescription = stateLabel
                    role = Role.Button
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = colors.danger.copy(alpha = 0.85f))
            Icon(
                if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = colors.danger.copy(alpha = 0.85f),
                modifier = Modifier.size(14.dp),
            )
        }
        if (expanded) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.bgElevated.copy(alpha = 0.6f))
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    details.take(MAX_ERROR_DETAIL_CHARS),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                    color = colors.textSecondary,
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    softWrap = false,
                )
                // Copying a stderr tail into a bug report is the reason this is on screen at
                // all. The server's containment rule is that the payload must not be
                // FORWARDED automatically to anything outliving the app (an OS notification,
                // a persisted tooltip) — it is redacted at the source precisely so it can be
                // shown here, and handed to the clipboard only when the user asks.
                CopyButton(details.take(MAX_ERROR_DETAIL_CHARS), Modifier.heightIn(min = 44.dp))
            }
        }
    }
}

private fun compactTokens(n: Int): String = when {
    n < 1_000 -> n.toString()
    n < 1_000_000 -> trimNum(n / 1_000.0) + "k"
    else -> trimNum(n / 1_000_000.0) + "M"
}

private fun trimNum(v: Double): String = if (v >= 100) v.roundToInt().toString() else String.format("%.1f", v)

/**
 * Markdown → readable plain text for pasting elsewhere: fenced code keeps its body, links keep
 * their label, emphasis/heading/quote/list markers drop out.
 */
private fun String.toPlainText(): String {
    var s = replace(Regex("```[\\w+#.-]*\\n?"), "")
    s = s.replace(Regex("`([^`\\n]*)`")) { it.groupValues[1] }
    s = s.replace(Regex("!\\[([^\\]]*)]\\([^)]*\\)")) { it.groupValues[1] }
    s = s.replace(Regex("\\[([^\\]]*)]\\([^)]*\\)")) { it.groupValues[1] }
    s = s.replace(Regex("(?m)^#{1,6}[ \\t]+"), "")
    s = s.replace(Regex("\\*\\*([^*]+)\\*\\*")) { it.groupValues[1] }
    s = s.replace(Regex("__([^_]+)__")) { it.groupValues[1] }
    s = s.replace(Regex("(?m)^[ \\t]*[-*+][ \\t]+"), "")
    s = s.replace(Regex("(?m)^[ \\t]*>[ \\t]?"), "")
    return s.trim()
}
