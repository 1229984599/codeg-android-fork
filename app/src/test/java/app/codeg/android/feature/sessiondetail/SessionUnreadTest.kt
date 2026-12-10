package app.codeg.android.feature.sessiondetail

import app.codeg.android.core.model.AgentType
import app.codeg.android.core.model.ContentBlock
import app.codeg.android.core.model.MessageTurn
import app.codeg.android.core.model.TurnRole
import app.codeg.android.feature.sessiondetail.timeline.NodeContent
import app.codeg.android.feature.sessiondetail.timeline.TimelineNode
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Where a transcript last read at [firstUnreadNodeId]'s `since` opens. */
class SessionUnreadTest {

    private val agent = AgentType.CLAUDE_CODE
    private val since = 1_000_000L

    private fun user(id: String, atMs: Long) = TimelineNode(
        id,
        NodeContent.User(MessageTurn(id, TurnRole.USER, listOf(ContentBlock.Text("hi")), Instant.ofEpochMilli(atMs))),
        agent,
    )

    private fun reply(id: String) = TimelineNode(id, NodeContent.AssistantBlock(app.codeg.android.core.designsystem.markdown.MarkdownBlock.Paragraph("ok")), agent)

    @Test
    fun `a conversation never opened here has no unread row`() {
        assertNull(firstUnreadNodeId(listOf(user("u1", since + 60_000)), since = null, pendingIds = emptySet()))
    }

    @Test
    fun `nothing newer than the last visit has no unread row`() {
        val nodes = listOf(user("u1", since - 60_000), reply("a1"), user("u2", since - 1_000))
        assertNull(firstUnreadNodeId(nodes, since, emptySet()))
    }

    @Test
    fun `the first message newer than the last visit is the unread row`() {
        val nodes = listOf(user("u1", since - 60_000), reply("a1"), user("u2", since + 30_000), reply("a2"), user("u3", since + 90_000))
        assertEquals("u2", firstUnreadNodeId(nodes, since, emptySet()))
    }

    @Test
    fun `a message this client just sent is not unread`() {
        val nodes = listOf(user("u1", since - 60_000), user("pending", since + 30_000), user("u2", since + 90_000))
        assertEquals("u2", firstUnreadNodeId(nodes, since, setOf("pending")))
    }

    @Test
    fun `a message within the list's tolerance of the visit is not new`() {
        // The list dots a conversation whose `updatedAt` is more than 2s past the last visit;
        // the transcript says the same.
        assertNull(firstUnreadNodeId(listOf(user("u1", since + 1_500)), since, emptySet()))
        assertEquals("u1", firstUnreadNodeId(listOf(user("u1", since + 3_000)), since, emptySet()))
    }

    @Test
    fun `the newest message being the unread row still opens at it`() {
        val nodes = listOf(user("u1", since - 60_000), reply("a1"), user("u2", since + 30_000))
        assertEquals("u2", firstUnreadNodeId(nodes, since, emptySet()))
    }
}
