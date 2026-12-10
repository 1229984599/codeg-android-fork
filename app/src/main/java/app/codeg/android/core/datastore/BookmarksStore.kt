package app.codeg.android.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** One starred message: which conversation, which turn, and a snippet to show in the list. */
@Serializable
data class Bookmark(
    val conversationId: Int,
    val turnId: String,
    val snippet: String,
    val at: Long,
    /** The conversation's title when it was starred, for the list across conversations. Null
     *  for bookmarks made before the list existed. */
    val conversationTitle: String? = null,
)

/**
 * Persists messages the user starred (a client-only convenience; never synced to the server).
 * One flat list keyed by (conversationId, turnId); toggling the same message flips it off.
 */
@Singleton
class BookmarksStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val json = Json { ignoreUnknownKeys = true }

    val bookmarks: Flow<List<Bookmark>> = dataStore.data.map { decode(it[KEY]) }

    suspend fun toggle(bookmark: Bookmark) {
        dataStore.edit { prefs ->
            val list = decode(prefs[KEY]).toMutableList()
            val existed = list.removeAll { it.conversationId == bookmark.conversationId && it.turnId == bookmark.turnId }
            if (!existed) list.add(0, bookmark)
            prefs[KEY] = json.encodeToString(ListSerializer(Bookmark.serializer()), list)
        }
    }

    suspend fun remove(conversationId: Int, turnId: String) {
        dataStore.edit { prefs ->
            val list = decode(prefs[KEY]).filterNot { it.conversationId == conversationId && it.turnId == turnId }
            prefs[KEY] = json.encodeToString(ListSerializer(Bookmark.serializer()), list)
        }
    }

    private fun decode(raw: String?): List<Bookmark> =
        raw?.let { runCatching { json.decodeFromString(ListSerializer(Bookmark.serializer()), it) }.getOrNull() } ?: emptyList()

    private companion object {
        val KEY = stringPreferencesKey("bookmarks")
    }
}
