package app.codeg.android.core.common

/**
 * Cross-platform path helpers.
 *
 * The Codeg server may run on Windows (backslash separators, drive letters) or
 * POSIX (forward slashes, single root). The Android client must not assume
 * either, otherwise navigation breaks on the other platform.
 */
object PathUtil {

    /** True when [path] looks like a Windows drive root, e.g. `C:\` or `C:/`. */
    fun isWindowsDriveRoot(path: String): Boolean {
        val p = path.trim()
        if (p.length < 2) return false
        if (!p[0].isLetter() || p[1] != ':') return false
        return p.length == 2 || (p.length == 3 && (p[2] == '\\' || p[2] == '/'))
    }

    /**
     * Parent directory of [path], or null when [path] is already a root.
     *
     * Handles both `/` and `\` separators so Windows paths sent by the server
     * (`C:\Users\name`) navigate correctly. Upstream used
     * `substringBeforeLast('/')`, which silently failed on every Windows path.
     */
    fun parentOf(path: String): String? {
        val raw = path.trim()
        if (raw.isEmpty()) return null

        val isWindows = raw.contains('\\') || (raw.length >= 2 && raw[1] == ':')
        val sep: Char = if (isWindows) '\\' else '/'

        // Drop trailing separator but keep bare roots intact ("C:\" stays "C:\").
        val trimmed = if (raw.length > 1 && (raw.endsWith('/') || raw.endsWith('\\'))) {
            raw.dropLast(1)
        } else {
            raw
        }

        // Already a root -> no parent.
        if (isWindowsDriveRoot(trimmed) || trimmed == "/") return null

        val cut = trimmed.lastIndexOfAny(charArrayOf('/', '\\'))
        if (cut < 0) return null

        val head = trimmed.substring(0, cut)
        return when {
            head.isEmpty() -> if (isWindows) null else "/"
            // "C:" -> "C:\"
            head.length == 2 && head[1] == ':' -> "$head$sep"
            else -> head
        }
    }
}