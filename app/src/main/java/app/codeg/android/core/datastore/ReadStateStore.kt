package app.codeg.android.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * When each conversation was last opened, kept on this device only. The session list uses it
 * to dot rows whose server `updatedAt` is newer than the last visit — a client-only unread
 * mark (the same conversation read on the desktop still dots here).
 */
@Singleton
class ReadStateStore @Inject constructor(
    private val dataStore: DataStore<Preferences>,
) {
    /** conversationId → epoch millis of the last open, for every conversation opened once. */
    val lastOpened: Flow<Map<Int, Long>> = dataStore.data.map { prefs ->
        prefs.asMap().entries.mapNotNull { (key, value) ->
            val name = key.name
            if (!name.startsWith(PREFIX)) return@mapNotNull null
            val id = name.removePrefix(PREFIX).toIntOrNull() ?: return@mapNotNull null
            val at = value as? Long ?: return@mapNotNull null
            id to at
        }.toMap()
    }

    suspend fun markOpened(conversationId: Int, at: Long = System.currentTimeMillis()) =
        markOpened(listOf(conversationId), at)

    /** Several at once, in one write ("mark all as read"). */
    suspend fun markOpened(conversationIds: Collection<Int>, at: Long = System.currentTimeMillis()) {
        val ids = conversationIds.filter { it >= 0 }
        if (ids.isEmpty()) return
        dataStore.edit { prefs -> ids.forEach { id -> prefs[longPreferencesKey("$PREFIX$id")] = at } }
    }

    private companion object {
        const val PREFIX = "chat_last_opened_"
    }
}