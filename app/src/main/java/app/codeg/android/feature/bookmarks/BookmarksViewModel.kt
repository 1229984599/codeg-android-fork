package app.codeg.android.feature.bookmarks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.codeg.android.core.data.ServerRepository
import app.codeg.android.core.datastore.Bookmark
import app.codeg.android.core.datastore.BookmarksStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * The selected server's starred messages (client-only; the store keeps them newest first).
 * Bookmarks belong to a server as well as a conversation, so a conversation id alone would
 * open the wrong one of the same number on another server.
 */
@HiltViewModel
class BookmarksViewModel @Inject constructor(
    private val store: BookmarksStore,
    repository: ServerRepository,
) : ViewModel() {

    val bookmarks: StateFlow<List<Bookmark>> =
        combine(store.bookmarks, repository.selectedProfile) { list, profile ->
            if (profile == null) emptyList() else list.filter { it.serverId == null || it.serverId == profile.id }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun remove(bookmark: Bookmark) {
        viewModelScope.launch { store.remove(bookmark.serverId, bookmark.conversationId, bookmark.turnId) }
    }
}
