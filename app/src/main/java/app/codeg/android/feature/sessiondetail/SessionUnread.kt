package app.codeg.android.feature.sessiondetail

import app.codeg.android.feature.sessiondetail.timeline.NodeContent
import app.codeg.android.feature.sessiondetail.timeline.TimelineNode

/** How much later than the last visit a message must be to count as new — the session list's
 *  unread dot uses the same tolerance. */
private const val UNREAD_TOLERANCE_MS = 2_000L

/**
 * The id of the row a transcript last read at [since] (epoch millis) opens at: its first user
 * message newer than that. Null when there is none — nothing new, or the conversation was never
 * opened on this device ([since] null). [pendingIds] are the messages this client has just sent,
 * which the reader has seen whatever the clock says.
 */
internal fun firstUnreadNodeId(nodes: List<TimelineNode>, since: Long?, pendingIds: Set<String>): String? {
    if (since == null) return null
    val cutoff = since + UNREAD_TOLERANCE_MS
    return nodes.firstOrNull { node ->
        val content = node.content
        content is NodeContent.User && node.id !in pendingIds && content.turn.timestamp.toEpochMilli() > cutoff
    }?.id
}
