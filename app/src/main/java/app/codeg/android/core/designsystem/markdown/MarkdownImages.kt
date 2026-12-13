package app.codeg.android.core.designsystem.markdown

import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

/**
 * What the Markdown renderer uses to show a picture a destination names.
 *
 * The renderer cannot draw one itself: a destination is very often a file on the SERVER
 * (`/tmp/login-qr.png`, the workspace's `shot.png`), which the desktop reads off its own disk and
 * this device has no path to at all. Whoever provides this knows where the bytes are and draws
 * them, or draws nothing.
 */
class MarkdownImageRenderer(val render: @Composable (source: String, modifier: Modifier) -> Unit)

/** The renderer in scope; null where nothing can show such a picture (a preview, another screen). */
val LocalMarkdownImage = compositionLocalOf<MarkdownImageRenderer?> { null }

/**
 * `![alt](destination)` — the shape of a Markdown picture. The destination may be wrapped in
 * `<>` and may be followed by a quoted title, both of which are dropped.
 */
private val MARKDOWN_IMAGE = Regex(
    """!\[[^\]]*]\(\s*(?:<([^>]*)>|([^)\s]*))(?:\s+["'][^"']*["'])?\s*\)""",
)

/**
 * The destinations of the pictures [raw] names, in order. Empty for text without any — which is
 * almost all of it, so callers can ask unconditionally.
 */
fun markdownImageSources(raw: String): List<String> = MARKDOWN_IMAGE
    .findAll(raw)
    .mapNotNull { match ->
        val angle = match.groupValues[1]
        (if (angle.isNotEmpty()) angle else match.groupValues[2]).takeIf { it.isNotBlank() }
    }
    .toList()

/**
 * Whether [raw] is nothing but picture markup and whitespace — a paragraph an agent put a
 * screenshot on its own line in. Such a block draws as the picture alone: the `![alt](…)` source
 * would otherwise render as a line of empty text above it.
 */
fun isImageOnlyMarkdown(raw: String): Boolean =
    markdownImageSources(raw).isNotEmpty() && MARKDOWN_IMAGE.replace(raw, "").isBlank()
