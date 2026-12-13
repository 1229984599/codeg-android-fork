package app.codeg.android.feature.sessiondetail

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Icon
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.codeg.android.R
import app.codeg.android.core.designsystem.component.AgentAvatar
import app.codeg.android.core.designsystem.theme.CodegTheme
import app.codeg.android.core.model.AgentType
import kotlinx.coroutines.delay

/** How long past a turn's end (or the screen opening) the chip re-reads the live snapshot:
 *  a reattaching session publishes its selectors a moment after, and a turn's end can still be
 *  followed by a config update the connection drains (see the sheet's own settle read). */
private const val SUMMARY_SETTLE_MS = 2_500L

/**
 * The agent and its model, in the composer's action row: the avatar, the value that leads the
 * settings, and the chevron that opens [AgentOptionsSheet] — which is where a model is actually
 * picked.
 *
 * This is the only place the summary lives now. The top bar used to carry it too, as an avatar
 * with "Opus 5.5 / High / Plan" beside it, but only from 600dp up: on a phone it was an avatar
 * alone, and the values were one sheet away. At the foot of the screen, next to the box the
 * prompt is written in, it is both readable and where the thumb already is.
 *
 * It reads [SessionDetailViewModel.optionsSummary] — what a live session published or the sheet
 * already loaded — so it never spawns a probe agent, and it re-reads the live selectors itself
 * when a turn settles: the agent can move its own mode (a plan exit does), and a chip showing
 * yesterday's model is worse than no chip.
 */
@Composable
internal fun ComposerOptionsChip(
    viewModel: SessionDetailViewModel,
    agent: AgentType,
    /** A turn is running: selectors arrive as pushes then, so the settle read is pointless. */
    isInFlight: Boolean,
    /** The conversation whose live selectors to read; null for a draft that has none yet. */
    conversationId: Int?,
    /** The options sheet is open and owns its own (fuller) reads. */
    sheetOpen: Boolean,
    onClick: () -> Unit,
) {
    val colors = CodegTheme.colors
    val summary by viewModel.optionsSummary.collectAsStateWithLifecycle()
    val modeTitle = stringResource(R.string.agentopts_mode_name)
    val parts = remember(summary, agent, modeTitle) {
        SessionSettings.summaryParts(
            summary?.takeIf { it.agent == agent }?.settings(modeTitle).orEmpty(),
        )
    }
    // The model the agent's next connection will ask for, read from local storage: a session with
    // no connection yet (a new task, a conversation nobody has sent to) reports no selectors at
    // all, and waiting for one is the wait this chip was showing. Whatever the live catalog says
    // wins the moment it lands.
    var remembered by remember(agent) { mutableStateOf<String?>(null) }
    // Re-read when the sheet closes too: that is where a model is picked, and the pick is what
    // gets remembered.
    LaunchedEffect(agent, sheetOpen) {
        if (sheetOpen) return@LaunchedEffect
        remembered = viewModel.rememberedModel(agent)
    }
    val label = stringResource(R.string.session_agent_options)
    val live = parts.firstOrNull()
    val shown = live ?: remembered

    // The identity read: a new agent or conversation, or the sheet closing. Deliberately NOT keyed
    // on the turn — a read keyed on it is cancelled by the next flip of that flag, which is how a
    // "Connecting…" chip could wait out a whole turn without ever landing a catalog.
    LaunchedEffect(agent, conversationId, sheetOpen) {
        if (sheetOpen) return@LaunchedEffect
        viewModel.refreshLiveSelectors()
    }
    // The settle read: once a turn ends, read again — the agent may have moved its own mode (a
    // plan exit does), and mid-turn the values arrive as pushes anyway.
    LaunchedEffect(agent, conversationId, isInFlight, sheetOpen) {
        if (isInFlight || sheetOpen) return@LaunchedEffect
        delay(SUMMARY_SETTLE_MS)
        viewModel.refreshLiveSelectors()
    }

    Row(
        Modifier
            .heightIn(min = 40.dp)
            .widthIn(max = 172.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
            .padding(start = 6.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AgentAvatar(agent, size = 20.dp)
        // The model leads the settings; failing any, the agent's own name stands in. A value that
        // came from the remembered pick is not the catalog's label, so it is said in the
        // tertiary tone — "deepseek-v4.1" until the provider's own name for it arrives.
        Text(
            shown ?: agent.displayName,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = if (live != null) colors.textSecondary else colors.textTertiary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            Icons.Rounded.ExpandMore,
            contentDescription = null,
            tint = colors.textTertiary,
            modifier = Modifier.size(16.dp),
        )
    }
}
