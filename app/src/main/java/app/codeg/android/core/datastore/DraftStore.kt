package app.codeg.android.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Per-conversation composer drafts (client-only). The screen used to keep its draft in a
 * plain `remember`, so leaving the session, rotating, or the system reclaiming the process
 * threw away whatever was half-typed. This persists the text until it is sent or cleared.
 *
 * A conversation that does not exist yet (the "new task" route, id -1) shares one slot:
 * its draft is cleared by the first send, which is also when the real id appears.
 */
@Singleton
class DraftStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    /** The saved draft for [conversationId], or "" when there is none. */
    suspend fun load(conversationId: Int): String =
        dataStore.data.first()[key(conversationId)].orEmpty()

    /** Store [text]; blank removes the entry so an idle conversation keeps none. */
    suspend fun save(conversationId: Int, text: String) {
        dataStore.edit { prefs ->
            if (text.isBlank()) prefs.remove(key(conversationId)) else prefs[key(conversationId)] = text
        }
    }

    private fun key(conversationId: Int) = stringPreferencesKey("chat_draft_$conversationId")
}