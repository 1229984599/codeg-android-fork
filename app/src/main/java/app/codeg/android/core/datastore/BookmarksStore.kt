package app.codeg.android.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/** One starred message: which server, which conversation, which turn, and a snippet to show. */
@Serializable
data class Bookmark(
    val conversationId: Int,
    val turnId: String,
    val snippet: String,
    val at: Long,
    /** The conversation's title when it was starred, for the list across conversations. Null
     *  for bookmarks made before the list existed. */
    val conversationTitle: String? = null,
    /** The server the conversation lives on. Null for bookmarks made before servers were told
     *  apart — those are listed for whichever server asks. */
    val serverId: String? = null,
)

/**
 * Persists messages the user starred (a client-only convenience; never synced to the server).
 * One flat list keyed by (serverId, conversationId, turnId); toggling the same message flips
 * it off.
 *
 * A list that cannot be READ is never written over: a corrupted file keeps its bytes and the
 * write reports failure, rather than a decode that quietly yields an empty list replacing
 * every bookmark in it.
 */
@Singleton
class BookmarksStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    private val json = Json { ignoreUnknownKeys = true }

    val bookmarks: Flow<List<Bookmark>> = dataStore.data.map { decode(it[KEY]) }

    /** [serverId]'s bookmarks — and those made before bookmarks knew their server. */
    fun bookmarks(serverId: String): Flow<List<Bookmark>> =
        bookmarks.map { list -> list.filter { it.serverId == null || it.serverId == serverId } }

    /** Star/unstar. False when the list could not be read or written; it is then left as it is. */
    suspend fun toggle(bookmark: Bookmark): Boolean = edit { list ->
        val existed = list.removeAll { it.sameMessageAs(bookmark) }
        if (!existed) list.add(0, bookmark)
    }

    suspend fun remove(serverId: String?, conversationId: Int, turnId: String): Boolean = edit { list ->
        list.removeAll { it.serverId == serverId && it.conversationId == conversationId && it.turnId == turnId }
    }

    private suspend fun edit(change: (MutableList<Bookmark>) -> Unit): Boolean {
        var readable = true
        val written = dataStore.editSafely { prefs ->
            val list = decodeListOrRefuse(prefs[KEY]) { json.decodeFromString(ListSerializer(Bookmark.serializer()), it) }
            if (list == null) {
                readable = false
                return@editSafely
            }
            val next = list.toMutableList()
            change(next)
            prefs[KEY] = json.encodeToString(ListSerializer(Bookmark.serializer()), next)
        }
        return written && readable
    }

    private fun Bookmark.sameMessageAs(other: Bookmark): Boolean =
        serverId == other.serverId && conversationId == other.conversationId && turnId == other.turnId

    private fun decode(raw: String?): List<Bookmark> =
        raw?.let { runCatching { json.decodeFromString(ListSerializer(Bookmark.serializer()), it) }.getOrNull() } ?: emptyList()

    internal companion object {
        val KEY = stringPreferencesKey("bookmarks")
    }
}
