package app.codeg.android.feature.sessiondetail

import app.codeg.android.core.designsystem.diff.DiffFile
import app.codeg.android.core.designsystem.diff.DiffHunk
import app.codeg.android.core.designsystem.markdown.MarkdownBlock
import app.codeg.android.core.model.AgentType
import app.codeg.android.core.model.ContentBlock
import app.codeg.android.core.model.MessageTurn
import app.codeg.android.core.model.TurnRole
import app.codeg.android.feature.sessiondetail.rendering.ToolCallState
import app.codeg.android.feature.sessiondetail.rendering.ToolCallVM
import app.codeg.android.feature.sessiondetail.rendering.ToolKindBucket
import app.codeg.android.feature.sessiondetail.timeline.NodeContent
import app.codeg.android.feature.sessiondetail.timeline.TimelineNode
import java.time.Instant
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What in-conversation find matches ([matchesFind]): a row's own text, tool cards included. */
class SessionFindTest {

    private val agent = AgentType.CLAUDE_CODE

    private fun node(content: NodeContent) = TimelineNode("row", content, agent)

    private fun user(text: String) =
        node(NodeContent.User(MessageTurn("u1", TurnRole.USER, listOf(ContentBlock.Text(text)), Instant.EPOCH)))

    private fun tool(
        title: String = "Bash",
        input: String? = null,
        output: String? = null,
        diff: List<DiffFile>? = null,
    ) = ToolCallVM(
        id = "t1",
        rawName = "Bash",
        kind = "execute",
        state = ToolCallState.DONE,
        input = input,
        output = output,
        content = null,
        isError = false,
        displayTitle = title,
        bucket = ToolKindBucket.EXECUTE,
        diffFiles = diff,
    )

    @Test
    fun `a user message matches its own text, whatever the case`() {
        assertTrue(user("Fix the Login bug").matchesFind("login"))
        assertFalse(user("Fix the Login bug").matchesFind("logout"))
    }

    @Test
    fun `an assistant block matches its prose and its code`() {
        assertTrue(node(NodeContent.AssistantBlock(MarkdownBlock.Paragraph("The retry loop is here"))).matchesFind("RETRY"))
        assertTrue(node(NodeContent.AssistantBlock(MarkdownBlock.Code("kotlin", "val token = fetch()"))).matchesFind("token"))
        assertFalse(node(NodeContent.AssistantBlock(MarkdownBlock.Paragraph("nothing to see"))).matchesFind("token"))
    }

    @Test
    fun `a tool card matches its title, its input and its output`() {
        assertTrue(node(NodeContent.Tool(tool(title = "Read src/auth/Token.kt"))).matchesFind("auth/token"))
        assertTrue(node(NodeContent.Tool(tool(input = """{"command":"grep -r refreshToken ."}"""))).matchesFind("refreshtoken"))
        assertTrue(node(NodeContent.Tool(tool(output = "BUILD FAILED: 2 tests"))).matchesFind("build failed"))
        assertFalse(node(NodeContent.Tool(tool(title = "Bash", input = "{}", output = "ok"))).matchesFind("gradle"))
    }

    @Test
    fun `a tool card matches the paths of the files it changed`() {
        val file = DiffFile(
            path = "app/src/main/Auth.kt",
            oldPath = null,
            mode = DiffFile.Mode.MODIFIED,
            additions = 1,
            deletions = 0,
            hunks = listOf(DiffHunk(null, emptyList())),
        )
        assertTrue(node(NodeContent.Tool(tool(title = "Edit", diff = listOf(file)))).matchesFind("auth.kt"))
    }

    @Test
    fun `a tool group matches when any of its calls does`() {
        val group = NodeContent.ToolGroup(listOf(tool(title = "Read a.kt"), tool(title = "Grep needle")), streaming = false)
        assertTrue(node(group).matchesFind("needle"))
        assertFalse(node(group).matchesFind("haystack"))
    }

    @Test
    fun `an error row matches its message`() {
        assertTrue(node(NodeContent.Error("connection reset by peer")).matchesFind("reset"))
    }

    @Test
    fun `rows with no text of their own never match`() {
        assertFalse(node(NodeContent.Thinking).matchesFind("a"))
        val footer = NodeContent.Footer(MessageTurn("a1", TurnRole.ASSISTANT, listOf(ContentBlock.Text("done")), Instant.EPOCH), questionId = null)
        assertFalse(node(footer).matchesFind("done"))
        assertFalse(node(NodeContent.Unsupported("weird")).matchesFind("weird"))
    }

    @Test
    fun `an empty query matches nothing`() {
        assertFalse(user("anything").matchesFind(""))
    }
}
