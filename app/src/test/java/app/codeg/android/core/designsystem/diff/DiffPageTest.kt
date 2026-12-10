package app.codeg.android.core.designsystem.diff

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * A diff inside the transcript is a plain `Column` — one lazy list cannot nest in another —
 * so how many rows a tap draws is the only thing standing between a reader and a 5,000-line
 * change. [DiffPage] is that budget.
 */
class DiffPageTest {

    @Test
    fun `the first page is one page, however long the diff`() {
        assertEquals(DiffPage.Rows, DiffPage.visible(total = 5_000, revealed = 0))
        assertEquals(DiffPage.Rows, DiffPage.visible(total = 100, revealed = 0))
    }

    @Test
    fun `a tap adds exactly one page`() {
        assertEquals(160, DiffPage.visible(total = 5_000, revealed = 1))
        assertEquals(240, DiffPage.visible(total = 5_000, revealed = 2))
    }

    @Test
    fun `visible never runs past what there is`() {
        assertEquals(100, DiffPage.visible(total = 100, revealed = 1))
        assertEquals(100, DiffPage.visible(total = 100, revealed = 40))
        // A diff shorter than a page draws whole, revealed or not.
        assertEquals(12, DiffPage.visible(total = 12, revealed = 0))
    }

    @Test
    fun `more is offered only while something is left`() {
        assertTrue(DiffPage.hasMore(total = 5_000, revealed = 0))
        assertTrue(DiffPage.hasMore(total = 100, revealed = 0))
        // The second tap of a 100-row diff (160 asked, 100 drawn) has nothing left.
        assertFalse(DiffPage.hasMore(total = 100, revealed = 1))
        assertFalse(DiffPage.hasMore(total = 12, revealed = 0))
        assertFalse(DiffPage.hasMore(total = DiffPage.Rows, revealed = 0))
        assertTrue(DiffPage.hasMore(total = DiffPage.Rows + 1, revealed = 0))
    }

    @Test
    fun `the remainder the label names is what is left after the page this tap draws`() {
        // 5000 rows, none revealed: 80 drawn now, 4920 after -> 4840 left.
        assertEquals(4_920 - DiffPage.Rows, DiffPage.remainingAfterNextPage(total = 5_000, revealed = 0))
        // The last page consumes the rest, so the label falls back to the exact count.
        assertEquals(0, DiffPage.remainingAfterNextPage(total = 100, revealed = 0))
        assertEquals(0, DiffPage.remainingAfterNextPage(total = 5_000, revealed = 61))
    }
}
