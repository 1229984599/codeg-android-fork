package app.codeg.android.feature.sessiondetail

import app.codeg.android.core.model.AcpEvent
import app.codeg.android.core.model.SessionFailureRecord
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the composer dock's status strips have to show ([composerStatusShows]) — the count its
 *  fold hides is read off the same answer. */
class ComposerStatusShowsTest {

    private fun rec(id: String, severity: String = "warning", category: String = "connection", resolved: Boolean = false) =
        SessionFailureRecord(id, 1, category, severity, "T").copy(resolved = resolved)

    private val retry = AcpEvent.ApiRetry(
        message = null,
        errorStatus = null,
        attempt = 1,
        maxRetries = 3,
        retryDelayMs = null,
        reportsError = false,
    )

    @Test
    fun `nothing in flight shows nothing`() {
        assertFalse(composerStatusShows(null, emptyList(), running = true))
    }

    @Test
    fun `a retry line shows`() {
        assertTrue(composerStatusShows(retry, emptyList(), running = true))
    }

    @Test
    fun `an incident in flight shows only while a turn runs`() {
        assertTrue(composerStatusShows(null, listOf(rec("a")), running = true))
        assertFalse(composerStatusShows(null, listOf(rec("a")), running = false))
    }

    @Test
    fun `a recovered incident shows, unless something is still in flight`() {
        assertTrue(composerStatusShows(null, listOf(rec("a", resolved = true)), running = false))
        assertFalse(composerStatusShows(null, listOf(rec("a", resolved = true), rec("b", severity = "error")), running = false))
    }

    @Test
    fun `a terminal failure alone shows nothing`() {
        assertFalse(composerStatusShows(null, listOf(rec("e", severity = "error")), running = false))
    }
}
