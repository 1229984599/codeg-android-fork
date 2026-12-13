package app.codeg.android.feature.sessiondetail

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.KeyboardTab
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.codeg.android.feature.sessiondetail.composer.ComposerKey
import app.codeg.android.feature.sessiondetail.composer.ComposerKeyOutcome
import app.codeg.android.feature.sessiondetail.composer.ComposerPick
import app.codeg.android.feature.sessiondetail.composer.ComposerSuggestionPanel
import app.codeg.android.feature.sessiondetail.composer.ComposerSuggestions
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import app.codeg.android.R
import app.codeg.android.core.designsystem.theme.CodegTheme

/**
 * How many lines the bar's field shows before it scrolls. The bar is a card with the draft on top
 * and the actions on a row of their own, so the field is no longer sharing its width with a
 * button cluster: six lines is where a prompt stops being readable at a glance in the bar, and
 * anything longer is reviewed in [FullScreenComposerDialog].
 */
private const val COMPOSER_MAX_LINES = 6

/** Draft length past which the full-screen editor is offered, as a glyph inside the field. */
private const val EXPAND_HINT_CHARS = 80

/** Lines a placeholder may take. A hint that runs long pushes the card up; the draft is what
 *  grows. */
private const val COMPOSER_PLACEHOLDER_MAX_LINES = 2

/** The least a two-glyph rail takes: 28dp of glyph at each end, and 20dp of nothing between
 *  them, so neither is inside a thumb's reach of the other. */
private val COMPOSER_GLYPH_RAIL_MIN_HEIGHT = 76.dp

/** The least the draft's area takes, so an empty composer still looks like somewhere to write. */
private val COMPOSER_FIELD_MIN_HEIGHT = 46.dp

/**
 * The prompt composer pinned to the bottom of the session detail screen: ONE card holding the
 * draft on top and a row of actions under it — [leading] (the agent/model chip), the insert
 * ("+"), the queue, the note and the send / stop action. The send button morphs between Send and
 * Stop with a Material scale-and-fade transition and an accent↔danger colour tween.
 *
 * The split is the whole design. Side by side, every button took its width out of the field, and
 * a phone's bottom row came down to about a hundred dp of text: a seven-character draft wrapped
 * one character per line. Given its own row the cluster costs the field nothing, so the draft
 * gets the full width and grows to [COMPOSER_MAX_LINES] lines before it scrolls.
 *
 * The cluster is therefore the only place a 48dp target costs anything, and what sits there is
 * what earns it: insert, queue, note, send. Clear, expand and fill-the-suggestion are glyphs
 * *inside* the field ([InlineFieldAction]) — they are about the text, and they are read with it.
 *
 * While a turn is running the bar has a second job: on sessions that accept mid-turn
 * steering notes ([onSendNote]) the text field stays live and grows a note button beside
 * Stop. Stop keeps the trailing slot it has always had — the destructive action must not
 * slide under a finger that was already reaching for it.
 */
@Composable
fun ComposeBar(
    text: String,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    isInFlight: Boolean,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
    onPlus: (() -> Unit)? = null,
    /** The head of the action row: the agent and what it is set to, which opens the options sheet. */
    leading: (@Composable () -> Unit)? = null,
    /** Open the long-draft editor, offered in-field once the draft outgrows [COMPOSER_MAX_LINES]. */
    onExpand: (() -> Unit)? = null,
    canSendOverride: Boolean = false,
    /** Send the draft to the running agent as a steering note. Null when this session
     *  can't take one, or when no turn is running — the affordance is absent, not disabled. */
    onSendNote: (() -> Unit)? = null,
    /** Whether a note lands in the running turn at once (native steering) or waits for the
     *  agent to check for it. Chooses the placeholder and the button's icon. */
    noteLandsInstantly: Boolean = false,
    /** A note submit is awaiting the server. */
    sendingNote: Boolean = false,
    /** Queue the draft to go out once the running turn ends. Null when no turn is running. */
    onQueue: (() -> Unit)? = null,
    /** The prompt the agent predicts comes next, offered in gray while the field is empty; a
     *  tap on the button beside it fills it in (nothing is sent). */
    suggestion: String? = null,
    /** The inline `/`·`$` menu and `@` panel this field feeds; null for a field without them. */
    suggestions: ComposerSuggestions? = null,
) {
    val colors = CodegTheme.colors
    val haptics = LocalHapticFeedback.current
    // The field keeps its own selection (the menus read the caret); the text stays the
    // caller's. An outside change — a send clearing it, a restored draft — puts the caret at
    // the end.
    var field by remember { mutableStateOf(TextFieldValue(text, TextRange(text.length))) }
    val value = if (field.text == text) field else TextFieldValue(text, TextRange(text.length))
    // Adopted as the field's own once drawn, so a draft cleared and then restored to the same
    // text never brings back the caret (or composition) it had before.
    LaunchedEffect(text) {
        if (field.text != text) field = TextFieldValue(text, TextRange(text.length))
    }
    var focused by remember { mutableStateOf(false) }
    // The field, from anywhere in its box: a tap that lands on the box rather than on the text
    // still has to put the caret in it and bring the keyboard up.
    val focusRequester = remember { FocusRequester() }
    val boxInteraction = remember { MutableInteractionSource() }
    val panel = suggestions?.panel?.collectAsStateWithLifecycle()?.value
    if (suggestions != null) {
        LaunchedEffect(suggestions, value.text, value.selection, focused) {
            suggestions.update(value.text, value.selection.takeIf { it.collapsed }?.end, focused)
        }
    }
    val applyPick: (ComposerPick) -> Unit = { pick ->
        field = TextFieldValue(pick.text, TextRange(pick.caret))
        if (pick.text != text) onTextChange(pick.text)
    }
    // `sendingNote` blocks the ordinary Send too. The draft is deliberately still on screen
    // while a note is in flight, and the turn can finish underneath it — a native note is
    // allowed to complete after `turn_complete`. Without this the Stop would flip back to
    // Send with the note's own text sitting there, one tap from being delivered twice.
    val canSend = (text.isNotBlank() || canSendOverride) && !isInFlight && !sendingNote
    val canSendNote = onSendNote != null && text.isNotBlank() && !sendingNote
    // Same reason as `canSend` for holding it while a note is in flight: the queued copy
    // would be the note's own text, sent a second time once the turn ends.
    val canQueue = onQueue != null && (text.isNotBlank() || canSendOverride) && !sendingNote
    val sendContainer by animateColorAsState(
        targetValue = if (isInFlight) colors.danger else colors.accentFill,
        animationSpec = tween(220),
        label = "send-container",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        if (suggestions != null && panel != null) {
            ComposerSuggestionPanel(
                state = panel,
                onPick = { row -> suggestions.pick(row, value.text)?.let(applyPick) },
                onSelectTab = suggestions::selectTab,
            )
        }
        // A hairline setting the composer off from the timeline above it — the same
        // separator the bottom navigation bar uses, so every bottom-chrome surface is
        // delineated from its content the same way.
        HorizontalDivider(thickness = Dp.Hairline, color = colors.surfaceStroke)
        // The bar's own surface: it runs on under the gesture bar; the card stops above it. With
        // the keyboard up the screen's imePadding has already taken this, so it adds nothing then.
        Column(
            Modifier
                .fillMaxWidth()
                .background(colors.bgElevated.copy(alpha = 0.92f))
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            // The card. Its corner is the bar's shape now that there is one box instead of a
            // field and a strip of buttons trading widths.
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(colors.codeSurface)
                    .border(0.5.dp, colors.surfaceStroke, RoundedCornerShape(22.dp))
                    .padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
            ) {
                // The draft, full width, bottom-aligned in a box that never collapses to a
                // hairline: what the user is writing is the bar's subject. The field's own
                // controls sit in a column on the right edge rather than in a row of their own —
                // two of them stack into about the height of a one-line draft, and they line up
                // under each other whatever height the draft has.
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .weight(1f)
                            .heightIn(min = COMPOSER_FIELD_MIN_HEIGHT)
                            // A tap anywhere in the box belongs to the field. Without this, the box
                            // swallowed the ones that missed the text: an empty field's own hit area
                            // is one line at the bottom of the box, so with a suggestion's two lines
                            // showing, a tap on it did nothing at all — no focus, no keyboard, no
                            // way to type until the suggestion was filled in for you.
                            .clickable(
                                interactionSource = boxInteraction,
                                indication = null,
                            ) { focusRequester.requestFocus() },
                        contentAlignment = Alignment.BottomStart,
                    ) {
                        val offered = suggestion?.takeIf { text.isEmpty() && onSendNote == null && it.isNotBlank() }
                        if (offered != null) {
                            Text(
                                offered,
                                color = colors.textTertiary,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = COMPOSER_PLACEHOLDER_MAX_LINES,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else if (text.isEmpty()) {
                            Text(
                                // Mid-turn the field means something different, and the two note
                                // channels differ in when the agent sees it — say which before the
                                // user commits to typing, not after.
                                stringResource(
                                    when {
                                        onSendNote == null -> R.string.compose_message_placeholder
                                        noteLandsInstantly -> R.string.feedback_placeholder_instant
                                        else -> R.string.feedback_placeholder_pending
                                    },
                                ),
                                color = colors.textTertiary,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = COMPOSER_PLACEHOLDER_MAX_LINES,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = { next ->
                                field = next
                                if (next.text != text) onTextChange(next.text)
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accent),
                            // Six lines and then it scrolls inside the card: past that the bar
                            // would be the screen, and a long prompt is reviewed in the
                            // full-screen editor the glyph offers.
                            maxLines = COMPOSER_MAX_LINES,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                                .onFocusChanged { focused = it.isFocused }
                                // A hardware keyboard drives an open menu: arrows move, Enter/Tab pick,
                                // Escape closes. Soft keyboards send none of these as key events.
                                .onPreviewKeyEvent { event ->
                                    val s = suggestions
                                    val key = composerKey(event)
                                    if (s == null || panel == null || key == null) return@onPreviewKeyEvent false
                                    when (val outcome = s.handleKey(key, value.text, composing = value.composition != null)) {
                                        ComposerKeyOutcome.Ignored -> false
                                        ComposerKeyOutcome.Handled -> true
                                        is ComposerKeyOutcome.Replace -> {
                                            applyPick(ComposerPick(outcome.text, outcome.caret))
                                            true
                                        }
                                    }
                                },
                        )
                    }
                    // The glyphs that are about the text itself, in one column at its foot.
                    val useSuggestion = suggestion?.takeIf { text.isEmpty() && onSendNote == null && it.isNotBlank() }
                    val fieldActions = buildList {
                        if (useSuggestion != null) add(
                            FieldAction(Icons.AutoMirrored.Rounded.KeyboardTab, stringResource(R.string.compose_use_suggestion)) { onTextChange(useSuggestion) },
                        )
                        if (onExpand != null && text.length >= EXPAND_HINT_CHARS) add(
                            FieldAction(Icons.Rounded.OpenInFull, stringResource(R.string.compose_expand)) { onExpand() },
                        )
                        // Clear the draft in one tap, while there is something to clear and nothing sending.
                        if (text.isNotEmpty() && !isInFlight && onSendNote == null) add(
                            FieldAction(Icons.Rounded.Close, stringResource(R.string.compose_clear)) { onTextChange("") },
                        )
                    }
                    if (fieldActions.isNotEmpty()) {
                        // The glyphs ride one rail at the field's right edge, pushed to its two
                        // ends: expand at the top, clear at the bottom. Side by side they were a
                        // thumb apart, and one of the two clears the draft.
                        Column(
                            Modifier
                                .padding(start = 4.dp)
                                .heightIn(min = if (fieldActions.size > 1) COMPOSER_GLYPH_RAIL_MIN_HEIGHT else 0.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            fieldActions.forEach { action ->
                                InlineFieldAction(action.icon, action.label, action.onClick)
                            }
                        }
                    }
                }

                // The action row: the agent chip on the left, then the actions that act on the
                // draft as a whole — insert, queue, steer, send.
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    leading?.invoke()
                    Spacer(Modifier.weight(1f))

                    if (onPlus != null) {
                        FilledTonalIconButton(
                            onClick = onPlus,
                            modifier = Modifier.padding(start = 4.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = colors.textPrimary.copy(alpha = 0.06f),
                                contentColor = colors.textSecondary,
                            ),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.compose_insert), modifier = Modifier.size(22.dp))
                        }
                    }

                    if (onQueue != null) {
                        FilledTonalIconButton(
                            onClick = onQueue,
                            enabled = canQueue,
                            modifier = Modifier.padding(start = 6.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = colors.accent.copy(alpha = 0.16f),
                                contentColor = colors.accent,
                                disabledContainerColor = colors.textPrimary.copy(alpha = 0.06f),
                                disabledContentColor = colors.textTertiary,
                            ),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.PlaylistAdd,
                                contentDescription = stringResource(R.string.compose_queue),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    if (onSendNote != null) {
                        val noteLabel = stringResource(R.string.feedback_send)
                        FilledIconButton(
                            onClick = onSendNote,
                            enabled = canSendNote,
                            // The name lives on the button, not the icon: the icon is swapped for a
                            // progress spinner mid-submit, and a label that comes and goes with the
                            // child would leave the control unnamed exactly while it is busy.
                            modifier = Modifier
                                .padding(start = 6.dp)
                                .semantics { contentDescription = noteLabel },
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = colors.accentFill,
                                contentColor = colors.onAccent,
                                disabledContainerColor = colors.accentFill.copy(alpha = 0.4f),
                                disabledContentColor = colors.onAccent.copy(alpha = 0.7f),
                            ),
                        ) {
                            if (sendingNote) {
                                CircularProgressIndicator(
                                    color = colors.onAccent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                Icon(
                                    imageVector = if (noteLandsInstantly) Icons.Rounded.Bolt else Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }

                    FilledIconButton(
                        onClick = {
                            // A send and a stop are both a deliberate, irreversible tap: say so.
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (isInFlight) onStop() else onSend()
                        },
                        enabled = canSend || isInFlight,
                        modifier = Modifier.padding(start = 6.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = sendContainer,
                            contentColor = colors.onAccent,
                            disabledContainerColor = colors.accentFill.copy(alpha = 0.4f),
                            disabledContentColor = colors.onAccent.copy(alpha = 0.7f),
                        ),
                    ) {
                        AnimatedContent(
                            targetState = isInFlight,
                            transitionSpec = {
                                (fadeIn(tween(150)) + scaleIn(tween(150), initialScale = 0.6f)) togetherWith
                                    (fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.6f))
                            },
                            label = "send-stop-icon",
                        ) { inFlight ->
                            Icon(
                                imageVector = if (inFlight) Icons.Rounded.Stop else Icons.Rounded.ArrowUpward,
                                contentDescription = if (inFlight) stringResource(R.string.compose_stop) else stringResource(R.string.compose_send),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/** One of the composer field's own affordances, drawn inside the field's box. */
private data class FieldAction(val icon: ImageVector, val label: String, val onClick: () -> Unit)

/**
 * A glyph inside the text field — clear, expand, fill the suggestion. Sized to the glyph, not
 * to a 48dp touch target: a phone's composer has no width to spare, and these three used to
 * hold down full button slots on every keystroke. The 28dp box is the compromise — reachable
 * with a thumb, invisible in the text's flow.
 */
@Composable
private fun InlineFieldAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    val colors = CodegTheme.colors
    Box(
        Modifier
            .padding(start = 2.dp)
            .size(28.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = colors.textTertiary, modifier = Modifier.size(17.dp))
    }
}

/** The hardware key an open suggestion menu may take, or null for any other key. */
private fun composerKey(event: KeyEvent): ComposerKey? {
    if (event.type != KeyEventType.KeyDown) return null
    return when (event.key) {
        Key.DirectionUp -> ComposerKey.UP
        Key.DirectionDown -> ComposerKey.DOWN
        // Shift+Enter stays the field's newline.
        Key.Enter, Key.NumPadEnter -> if (event.isShiftPressed) null else ComposerKey.ENTER
        Key.Tab -> if (event.isShiftPressed) ComposerKey.SHIFT_TAB else ComposerKey.TAB
        Key.Escape -> ComposerKey.ESCAPE
        else -> null
    }
}
