package app.codeg.android.feature.sessiondetail

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import java.io.ByteArrayOutputStream
import java.io.InputStream

/** The most of a file this client will read to inline it: a prompt is not a file transfer. */
internal const val MAX_INLINE_BYTES = 128 * 1024

/**
 * What a system file pick came back as.
 *
 * The prompt protocol carries text and images and nothing else (`PromptInputBlock`), so a picked
 * file has three places to go: an image joins the composer's attachments, a small text file is
 * inlined into the draft as a fenced block, and anything else has to be said out loud — a PDF,
 * a zip or a 40MB log has nowhere to be sent from here, and dropping it silently would read as
 * the picker having failed.
 */
internal sealed interface PickedFile {
    val name: String

    data class Image(override val name: String) : PickedFile

    data class Text(override val name: String, val content: String) : PickedFile

    data class Unsupported(override val name: String, val reason: Reason) : PickedFile {
        enum class Reason { BINARY, TOO_LARGE }
    }
}

/** Reading a picked file, and writing its text into the draft. */
internal object ComposerFilePick {

    /** What [uri] holds, as far as this client can carry it. */
    fun read(resolver: ContentResolver, uri: Uri): PickedFile {
        val name = displayName(resolver, uri)
        val type = runCatching { resolver.getType(uri) }.getOrNull()
        if (type?.startsWith("image/") == true) return PickedFile.Image(name)
        val bytes = runCatching {
            resolver.openInputStream(uri)?.use { readUpTo(it, MAX_INLINE_BYTES) }
        }.getOrNull()
        if (bytes == null || bytes.isEmpty()) return PickedFile.Unsupported(name, PickedFile.Unsupported.Reason.TOO_LARGE)
        // A NUL byte is the cheapest honest test for "this is not text": a zip, a PDF and a
        // photo that arrived without an image mime all have one in their first bytes.
        if (bytes.any { it == 0.toByte() }) return PickedFile.Unsupported(name, PickedFile.Unsupported.Reason.BINARY)
        return PickedFile.Text(name, bytes.toString(Charsets.UTF_8))
    }

    /** The draft with a text file appended as a fenced block, named and language-tagged for the
     *  agent — the same shape a paste of the file would take. */
    fun inline(draft: String, name: String, content: String): String {
        val language = languageFor(name).orEmpty()
        val fence = buildString {
            append("```").append(language).append('\n')
            append(content.trimEnd()).append('\n')
            append("```")
        }
        return if (draft.isBlank()) fence else draft.trimEnd() + "\n\n" + fence
    }

    /** The fence language for [name]'s extension, or null when it has none this client knows. */
    fun languageFor(name: String): String? = when (name.substringAfterLast('.', "").lowercase()) {
        "kt", "kts" -> "kotlin"
        "java" -> "java"
        "js", "mjs", "cjs", "jsx" -> "javascript"
        "ts", "tsx" -> "typescript"
        "py" -> "python"
        "rs" -> "rust"
        "go" -> "go"
        "rb" -> "ruby"
        "sh", "bash", "zsh" -> "bash"
        "ps1" -> "powershell"
        "json" -> "json"
        "yaml", "yml" -> "yaml"
        "toml" -> "toml"
        "xml" -> "xml"
        "html", "htm" -> "html"
        "css", "scss" -> "css"
        "sql" -> "sql"
        "md" -> "markdown"
        "c", "h" -> "c"
        "cpp", "cc", "cxx", "hpp" -> "cpp"
        "cs" -> "csharp"
        "php" -> "php"
        "swift" -> "swift"
        "dart" -> "dart"
        "gradle" -> "groovy"
        "properties", "ini", "conf" -> "properties"
        "log", "txt", "csv" -> ""
        else -> null
    }

    /** The file's own name for the agent and for the notice we may have to write. */
    private fun displayName(resolver: ContentResolver, uri: Uri): String {
        val queried = runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()
        return queried?.takeIf { it.isNotBlank() }
            ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
            ?: "file"
    }

    /** The whole stream, or null as soon as it passes [max] — a big file is not worth reading. */
    private fun readUpTo(input: InputStream, max: Int): ByteArray? {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            total += read
            if (total > max) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}
