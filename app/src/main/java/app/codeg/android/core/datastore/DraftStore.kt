package app.codeg.android.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Per-conversation composer drafts (client-only). The screen used to keep its draft in a
 * plain `remember`, so leaving the session, rotating, or the system reclaiming the process
 * threw away whatever was half-typed. This persists the text until it is sent or cleared.
 *
 * A draft belongs to a conversation ON A SERVER: servers number their conversations alike, so
 * a key of the conversation id alone would hand server A's half-typed prompt to server B's
 * conversation of the same number.
 *
 * A conversation that does not exist yet (the "new task" route, id -1) shares one slot per
 * server: its draft is cleared by the first send, which is also when the real id appears.
 */
@Singleton
class DraftStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    /** The saved draft for [conversationId] on [serverId], or "" when there is none. */
    suspend fun load(serverId: String, conversationId: Int): String {
        val prefs = runCatching { dataStore.data.first() }.getOrNull() ?: return ""
        prefs[key(serverId, conversationId)]?.let { return it }
        // A draft typed before drafts knew their server: any server reads it until one writes.
        return prefs[legacyKey(conversationId)].orEmpty()
    }

    /** Store [text]; blank removes the entry. False when it could not be written. */
    suspend fun save(serverId: String, conversationId: Int, text: String): Boolean = dataStore.editSafely { prefs ->
        if (text.isBlank()) prefs.remove(key(serverId, conversationId)) else prefs[key(serverId, conversationId)] = text
        // Whichever server wrote it now owns it.
        prefs.remove(legacyKey(conversationId))
    }

    private fun key(serverId: String, conversationId: Int) = stringPreferencesKey("chat_draft_$serverId:$conversationId")

    /** The key used before drafts knew their server. */
    private fun legacyKey(conversationId: Int) = stringPreferencesKey("chat_draft_$conversationId")
}
