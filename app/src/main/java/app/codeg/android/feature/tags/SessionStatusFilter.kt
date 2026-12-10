package app.codeg.android.feature.tags

import androidx.annotation.StringRes
import app.codeg.android.R
import app.codeg.android.core.model.ConversationSummary

/** The Chats list's status filter: one of these at a time, or none. */
enum class SessionStatusFilter { RUNNING, AWAITING, UNREAD }

@get:StringRes
internal val SessionStatusFilter.label: Int
    get() = when (this) {
        SessionStatusFilter.RUNNING -> R.string.sessions_filter_running
        SessionStatusFilter.AWAITING -> R.string.sessions_filter_awaiting
        SessionStatusFilter.UNREAD -> R.string.sessions_filter_unread
    }

/**
 * Whether [conversation] passes this filter, given what this device knows: [awaiting] is the
 * "waiting for you" mark of a session it is connected to (see `LocalAttention`), [unread] its
 * unread dot. No filter passes everything.
 */
fun SessionStatusFilter?.matches(conversation: ConversationSummary, awaiting: Boolean, unread: Boolean): Boolean = when (this) {
    null -> true
    SessionStatusFilter.RUNNING -> conversation.status.isLive
    SessionStatusFilter.AWAITING -> awaiting
    SessionStatusFilter.UNREAD -> unread
}
