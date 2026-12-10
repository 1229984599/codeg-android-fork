package app.codeg.android.feature.sessiondetail

/**
 * What the app should tell the user about a turn while they are looking elsewhere.
 *
 * A turn outlives the screen — it is the agent's work, not the view's — so two moments are
 * worth interrupting for: it stopped, or it is blocked on an answer only a person can give.
 * Everything else about a running turn (each tool call, each token) is deliberately not a
 * notification: it is what the transcript is for.
 */
internal object TurnWatch {

    enum class Kind { FINISHED, FAILED, NEEDS_YOU }

    sealed interface Action {
        /** Take [conversationId]'s notification down: the user is looking at it again. */
        data object Clear : Action

        data class Post(val kind: Kind) : Action
    }

    /**
     * What the observation in [current] calls for, given [previous] (null on the first
     * observation) and whether the screen is being looked at right now.
     *
     * While the screen is up nothing is posted and anything already up is taken down: a
     * notification about the thing on screen is noise. The two transitions are EDGES:
     * [NotificationState.blocked] held across many observations posts once, and
     * [NotificationState.inFlight] going false is what says a turn ended.
     */
    fun action(previous: NotificationState?, current: NotificationState, screenVisible: Boolean): Action? {
        if (screenVisible) {
            return if (previous?.notified == true || current.notified) Action.Clear else null
        }
        if (!current.onScreenContext) return null

        val wasInFlight = previous?.inFlight == true
        if (wasInFlight && !current.inFlight) {
            return Action.Post(if (current.endedWithError) Kind.FAILED else Kind.FINISHED)
        }
        val wasBlocked = previous?.blocked == true
        if (current.blocked && !wasBlocked) return Action.Post(Kind.NEEDS_YOU)
        return null
    }

    /**
     * The observable facts of one moment, as the screen's state reports them.
     *
     * [inFlight] is the server's turn, not the optimistic `isInFlight` that is also set while
     * connecting: a notification about a turn that has not started yet would be a lie.
     * [endedWithError] reads the notice the turn's failure left, which is also what tells a
     * cancellation from a crash.
     */
    data class NotificationState(
        val inFlight: Boolean,
        val blocked: Boolean,
        val endedWithError: Boolean,
        /** This screen is the conversation's own: a delegated sub-session view posts nothing. */
        val onScreenContext: Boolean,
        /** A notification is believed to be up for this conversation. */
        val notified: Boolean,
    )
}

/** The [TurnWatch.NotificationState] this screen's state and visibility describe. */
internal fun turnNotificationState(ui: SessionDetailUiState, screenVisible: Boolean, notified: Boolean): TurnWatch.NotificationState =
    TurnWatch.NotificationState(
        inFlight = ui.noteTurnOpen || ui.isInFlight,
        blocked = ui.pendingPermission != null || ui.pendingQuestion != null || ui.pendingPlanApproval != null,
        // A failure the turn left behind is still the turn's news until something clears it.
        endedWithError = ui.noticeIsError && ui.notice != null,
        onScreenContext = ui.summary?.parentId == null,
        notified = notified,
    )
