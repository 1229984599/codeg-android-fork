package app.codeg.android.feature.sessiondetail

import app.codeg.android.core.designsystem.markdown.MarkdownBlock
import app.codeg.android.feature.sessiondetail.rendering.ToolCallVM
import app.codeg.android.feature.sessiondetail.timeline.NodeContent
import app.codeg.android.feature.sessiondetail.timeline.TimelineNode
import app.codeg.android.feature.sessiondetail.timeline.systemText

/**
 * Whether this timeline row's own text holds [query], case-insensitively — what in-conversation
 * find matches. [query] is the trimmed query; an empty one matches nothing.
 *
 * Tool cards count as text: a file name, a command or a line of output is most often only in
 * one. Rows with nothing of their own to match (headers, footers, markers) never do.
 */
internal fun TimelineNode.matchesFind(query: String): Boolean {
    if (query.isEmpty()) return false
    fun String?.holds(): Boolean = this?.contains(query, ignoreCase = true) == true
    fun ToolCallVM.matches(): Boolean =
        displayTitle.holds() || input.holds() || output.holds() || content.holds() ||
            diffFiles?.any { it.path.holds() || it.oldPath.holds() } == true
    return when (val c = content) {
        is NodeContent.User -> EditResend.originalText(c.turn).holds()
        is NodeContent.System -> systemText(c.turn).holds()
        is NodeContent.AssistantBlock -> markdownBlockText(c.block).holds()
        is NodeContent.Reasoning -> c.text.holds()
        is NodeContent.Tool -> c.vm.matches()
        is NodeContent.ToolGroup -> c.items.any { it.matches() }
        is NodeContent.Error -> c.message.holds() || c.details.holds()
        is NodeContent.ProposedPlan -> c.markdown.holds()
        is NodeContent.Plan -> c.entries.any { it.content.holds() }
        is NodeContent.Image -> c.caption.holds()
        else -> false
    }
}

/** The plain text a Markdown block searches over (empty for blocks with nothing to match). */
internal fun markdownBlockText(block: MarkdownBlock): String = when (block) {
    is MarkdownBlock.Paragraph -> block.text
    is MarkdownBlock.Heading -> block.text
    is MarkdownBlock.BulletList -> block.items.joinToString(" ")
    is MarkdownBlock.NumberedList -> block.items.joinToString(" ") { it.second }
    is MarkdownBlock.Quote -> block.text
    is MarkdownBlock.Code -> block.code
    is MarkdownBlock.Table -> (block.header + block.rows.flatten()).joinToString(" ")
    MarkdownBlock.Rule -> ""
}
