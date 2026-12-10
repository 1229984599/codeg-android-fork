package app.codeg.android.feature.server

import androidx.annotation.StringRes
import app.codeg.android.R

/** The words the form says for each refusal. */
@get:StringRes
val ServerUrl.Problem.messageRes: Int
    get() = when (this) {
        ServerUrl.Problem.Empty -> R.string.server_url_required
        ServerUrl.Problem.Malformed -> R.string.server_url_malformed
        ServerUrl.Problem.MissingScheme -> R.string.server_url_missing_scheme
        ServerUrl.Problem.UnsupportedScheme -> R.string.server_url_unsupported_scheme
        ServerUrl.Problem.NoHost -> R.string.server_url_no_host
        ServerUrl.Problem.BadPort -> R.string.server_url_bad_port
    }

/**
 * The server address as a person types it, judged before anything is saved or dialled.
 *
 * The app hands the token to this address on every request, so a typo that yields a host
 * nobody meant is worth catching here rather than as a puzzling connection error — and an
 * address that is not `https` puts that token (and the conversation) in the clear on the way,
 * which the form says out loud.
 *
 * Parsed by hand rather than through `java.net.URI`, whose leniency makes the groups
 * useless for this: it reads a bare `192.168.1.10:3080` as neither a scheme nor a host and
 * throws, when what the form wants to say is "add http:// to the front".
 */
object ServerUrl {

    /** `scheme://` where the scheme is what RFC 3986 allows at the start of one. */
    private val SCHEME = Regex("^([A-Za-z][A-Za-z0-9+.\\-]*)://(.*)$")

    /** Why [raw] cannot be used as a server address, or null when it can. */
    fun problem(raw: String): Problem? {
        val text = raw.trim()
        if (text.isEmpty()) return Problem.Empty
        if (text.any { it.isWhitespace() }) return Problem.Malformed
        val match = SCHEME.find(text) ?: return Problem.MissingScheme
        val scheme = match.groupValues[1].lowercase()
        if (scheme != "http" && scheme != "https") return Problem.UnsupportedScheme
        // Everything up to the path / query / fragment is the authority: user@host:port.
        val authority = match.groupValues[2].takeWhile { it != '/' && it != '?' && it != '#' }
        val hostPort = authority.substringAfterLast('@')
        if (hostPort.isEmpty()) return Problem.NoHost
        val colon = hostPort.lastIndexOf(':')
        val host = if (colon < 0) hostPort else hostPort.substring(0, colon)
        if (host.isEmpty()) return Problem.NoHost
        if (colon >= 0) {
            val port = hostPort.substring(colon + 1)
            val value = port.toIntOrNull() ?: return Problem.BadPort
            if (value !in 1..65535) return Problem.BadPort
        }
        // A host with a space or a stray bracket is not one; IPv6 literals keep theirs.
        if (!host.startsWith("[")) {
            if (host.any { it == '[' || it == ']' || it == ':' }) return Problem.Malformed
        } else if (!host.endsWith("]")) {
            return Problem.Malformed
        }
        return null
    }

    /**
     * Whether the token would travel in the clear. A LAN server on plain HTTP is the normal
     * case for this app, so this is a notice and never a refusal — over a network somebody
     * else is on, it is the difference between the token being readable and not.
     */
    fun isCleartext(raw: String): Boolean =
        problem(raw) == null && raw.trim().startsWith("http://", ignoreCase = true)

    enum class Problem {
        Empty,
        Malformed,

        /** `192.168.1.10:3080` — everything but the scheme, which is the common typo. */
        MissingScheme,

        /** `ftp://…`, `ws://…`: parsed, but not something this client talks. */
        UnsupportedScheme,
        NoHost,
        BadPort,
    }
}
