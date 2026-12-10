package app.codeg.android.feature.bookmarks

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.codeg.android.core.datastore.Bookmark
import app.codeg.android.core.datastore.BookmarksStore
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Every starred message across conversations (client-only; the store keeps them newest first). */
@HiltViewModel
class BookmarksViewModel @Inject constructor(
    private val store: BookmarksStore,
) : ViewModel() {

    val bookmarks: StateFlow<List<Bookmark>> =
        store.bookmarks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun remove(bookmark: Bookmark) {
        viewModelScope.launch { store.remove(bookmark.conversationId, bookmark.turnId) }
    }
}
