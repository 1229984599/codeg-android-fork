package app.codeg.android.feature.tags

import app.codeg.android.core.model.AgentType
import app.codeg.android.core.model.ConversationStatus
import app.codeg.android.core.model.ConversationSummary
import java.time.Instant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Chats list's status filter ([matches]): what each one keeps. */
class SessionStatusFilterTest {

    private fun conv(status: ConversationStatus) = ConversationSummary(
        id = 1,
        folderId = 1,
        title = "c",
        agentType = AgentType.CLAUDE_CODE,
        status = status,
        createdAt = Instant.EPOCH,
        updatedAt = Instant.EPOCH,
    )

    @Test
    fun `no filter passes everything`() {
        assertTrue(null.matches(conv(ConversationStatus.COMPLETED), awaiting = false, unread = false))
        assertTrue(null.matches(conv(ConversationStatus.IN_PROGRESS), awaiting = true, unread = true))
    }

    @Test
    fun `running keeps a live conversation only`() {
        assertTrue(SessionStatusFilter.RUNNING.matches(conv(ConversationStatus.IN_PROGRESS), awaiting = false, unread = false))
        assertFalse(SessionStatusFilter.RUNNING.matches(conv(ConversationStatus.COMPLETED), awaiting = true, unread = true))
    }

    @Test
    fun `awaiting keeps a conversation this device is parked on only`() {
        assertTrue(SessionStatusFilter.AWAITING.matches(conv(ConversationStatus.IN_PROGRESS), awaiting = true, unread = false))
        assertFalse(SessionStatusFilter.AWAITING.matches(conv(ConversationStatus.IN_PROGRESS), awaiting = false, unread = true))
    }

    @Test
    fun `unread keeps a conversation with an unread dot only`() {
        assertTrue(SessionStatusFilter.UNREAD.matches(conv(ConversationStatus.COMPLETED), awaiting = false, unread = true))
        assertFalse(SessionStatusFilter.UNREAD.matches(conv(ConversationStatus.COMPLETED), awaiting = false, unread = false))
    }
}
