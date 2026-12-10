package app.codeg.android.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * What this device keeps per conversation is keyed by the SERVER as well as the conversation:
 * two servers number their conversations alike, and a draft, an unread mark or a bookmark that
 * knew only the conversation id would leak from one into the other.
 */
class ServerScopedStoresTest {

    private fun newStore(scope: CoroutineScope) = PreferenceDataStoreFactory.create(scope = scope) {
        File.createTempFile("codeg-prefs", ".preferences_pb").also { it.deleteOnExit() }
    }

    // ── Drafts ────────────────────────────────────────────────────────────────

    @Test
    fun `two servers keep their own draft of the same conversation id`() = runTest {
        val drafts = DraftStore(newStore(backgroundScope))
        assertTrue(drafts.save("a", 5, "for server a"))
        assertTrue(drafts.save("b", 5, "for server b"))
        assertEquals("for server a", drafts.load("a", 5))
        assertEquals("for server b", drafts.load("b", 5))
    }

    @Test
    fun `a draft saved before servers were told apart is read by whoever asks first`() = runTest {
        val ds = newStore(backgroundScope)
        ds.edit { it[stringPreferencesKey("chat_draft_5")] = "typed earlier" }
        val drafts = DraftStore(ds)
        assertEquals("typed earlier", drafts.load("a", 5))
        // Once written again it lives under the server that claimed it, and the old key is gone.
        assertTrue(drafts.save("a", 5, "typed again"))
        assertEquals("typed again", drafts.load("a", 5))
        assertEquals("", drafts.load("b", 5))
        assertFalse(ds.data.first().contains(stringPreferencesKey("chat_draft_5")))
    }

    @Test
    fun `a draft that cannot be written is reported, not thrown`() = runTest {
        // A directory where the preferences file should be: every read and write of it fails.
        val asFile = File.createTempFile("codeg-prefs", ".preferences_pb").let { it.delete(); it.mkdirs(); it }
        val ds = PreferenceDataStoreFactory.create(scope = backgroundScope) { asFile }
        val drafts = DraftStore(ds)
        assertFalse(drafts.save("a", 5, "text"))
        assertEquals("", drafts.load("a", 5))
    }

    // ── Read state ────────────────────────────────────────────────────────────

    @Test
    fun `two servers keep their own last visit of the same conversation id`() = runTest {
        val read = ReadStateStore(newStore(backgroundScope))
        read.markOpened("a", 5, at = 100)
        read.markOpened("b", 5, at = 200)
        val all = read.lastOpened.first()
        assertEquals(100L, all[ServerScopedId("a", 5)])
        assertEquals(200L, all[ServerScopedId("b", 5)])
    }

    @Test
    fun `a visit recorded before servers were told apart is kept under an empty server id`() = runTest {
        val ds = newStore(backgroundScope)
        ds.edit { it[longPreferencesKey("chat_last_opened_5")] = 100L }
        val all = ReadStateStore(ds).lastOpened.first()
        assertEquals(100L, all[ServerScopedId("", 5)])
    }

    // ── Bookmarks ─────────────────────────────────────────────────────────────

    @Test
    fun `two servers keep their own bookmark of the same message`() = runTest {
        val bookmarks = BookmarksStore(newStore(backgroundScope))
        bookmarks.toggle(Bookmark(conversationId = 5, turnId = "t1", snippet = "a", at = 1, serverId = "a"))
        bookmarks.toggle(Bookmark(conversationId = 5, turnId = "t1", snippet = "b", at = 2, serverId = "b"))
        // Newest first across every server; each server's own list holds only its own.
        assertEquals(listOf("b", "a"), bookmarks.bookmarks.first().map { it.snippet })
        assertEquals(listOf("a"), bookmarks.bookmarks("a").first().map { it.snippet })
        assertEquals(listOf("b"), bookmarks.bookmarks("b").first().map { it.snippet })
        // Toggling one off leaves the other's.
        bookmarks.toggle(Bookmark(conversationId = 5, turnId = "t1", snippet = "a", at = 3, serverId = "a"))
        assertTrue(bookmarks.bookmarks("a").first().isEmpty())
        assertEquals(listOf("b"), bookmarks.bookmarks("b").first().map { it.snippet })
    }

    @Test
    fun `a bookmark made before servers were told apart is listed for whichever server asks`() = runTest {
        val bookmarks = BookmarksStore(newStore(backgroundScope))
        bookmarks.toggle(Bookmark(conversationId = 5, turnId = "t1", snippet = "old", at = 1))
        assertEquals(listOf("old"), bookmarks.bookmarks("a").first().map { it.snippet })
    }

    @Test
    fun `a list that cannot be read is left exactly as it is`() = runTest {
        val ds = newStore(backgroundScope)
        ds.edit { it[BookmarksStore.KEY] = "{ this is not json" }
        val bookmarks = BookmarksStore(ds)
        assertFalse(bookmarks.toggle(Bookmark(conversationId = 5, turnId = "t1", snippet = "new", at = 1, serverId = "a")))
        assertEquals("{ this is not json", ds.data.first()[BookmarksStore.KEY])
        assertTrue(bookmarks.bookmarks.first().isEmpty())
    }
}
