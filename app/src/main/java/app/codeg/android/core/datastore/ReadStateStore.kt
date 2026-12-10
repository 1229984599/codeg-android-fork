package app.codeg.android.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * A conversation on a server. What this device keeps per conversation — when it was last
 * opened, its draft, its bookmarks — is keyed by both: servers number their conversations
 * alike, so the conversation id alone would let one server's state answer for another's.
 * An empty [serverId] is a record made before this was told apart.
 */
data class ServerScopedId(val serverId: String, val conversationId: Int)

/**
 * When each conversation was last opened, kept on this device only. The session list uses it
 * to dot rows whose server `updatedAt` is newer than the last visit — a client-only unread
 * mark (the same conversation read on the desktop still dots here).
 */
@Singleton
class ReadStateStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    val lastOpened: Flow<Map<ServerScopedId, Long>> = dataStore.data.map { prefs ->
        prefs.asMap().entries.mapNotNull { (key, value) ->
            val name = key.name
            if (!name.startsWith(PREFIX)) return@mapNotNull null
            val at = value as? Long ?: return@mapNotNull null
            val rest = name.removePrefix(PREFIX)
            val colon = rest.lastIndexOf(':')
            val id = if (colon < 0) {
                ServerScopedId("", rest.toIntOrNull() ?: return@mapNotNull null)
            } else {
                ServerScopedId(rest.substring(0, colon), rest.substring(colon + 1).toIntOrNull() ?: return@mapNotNull null)
            }
            id to at
        }.toMap()
    }

    suspend fun markOpened(serverId: String, conversationId: Int, at: Long = System.currentTimeMillis()): Boolean =
        markOpened(listOf(ServerScopedId(serverId, conversationId)), at)

    /** Several at once, in one write ("mark all as read"). False when it could not be written. */
    suspend fun markOpened(ids: Collection<ServerScopedId>, at: Long = System.currentTimeMillis()): Boolean {
        val kept = ids.filter { it.conversationId >= 0 }
        if (kept.isEmpty()) return true
        return dataStore.editSafely { prefs ->
            kept.forEach { id -> prefs[longPreferencesKey("$PREFIX${id.serverId}:${id.conversationId}")] = at }
        }
    }

    private companion object {
        const val PREFIX = "chat_last_opened_"
    }
}
