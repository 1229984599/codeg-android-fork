package app.codeg.android.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit

/**
 * [DataStore.edit], with a failure reported instead of thrown.
 *
 * Every write here is a convenience the user just asked for — a draft, a star, a theme. A
 * preferences file that cannot be written (no room, a corrupt file the framework refuses to
 * read) must not take the app down from inside a `viewModelScope.launch`, where nothing
 * catches it, and must not be reported as done either: the caller gets false and can say so.
 */
internal suspend fun DataStore<Preferences>.editSafely(
    change: suspend (MutablePreferences) -> Unit,
): Boolean = runCatching { edit { change(it) } }.isSuccess

/**
 * The list stored under [raw], or null when there is none OR when what is there cannot be read.
 *
 * The two are told apart on purpose. A JSON blob that no longer decodes is a file to leave
 * alone: writing a list rebuilt from `emptyList()` would replace everything in it with the one
 * entry being added, and the loss would be silent. Callers refuse the write on null.
 */
internal fun <T> decodeListOrRefuse(raw: String?, decode: (String) -> List<T>): List<T>? =
    if (raw == null) emptyList() else runCatching { decode(raw) }.getOrNull()
