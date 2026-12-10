package app.codeg.android.feature.server

import app.codeg.android.feature.server.ServerUrl.Problem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the server editor refuses, and what it only warns about ([ServerUrl]). */
class ServerUrlTest {

    @Test
    fun `a plain address is accepted`() {
        assertNull(ServerUrl.problem("http://192.168.1.10:3080"))
        assertNull(ServerUrl.problem("https://codeg.example.com"))
        assertNull(ServerUrl.problem("  http://localhost:3080  "))
        // A path is theirs to keep: the client only appends /api/<name>.
        assertNull(ServerUrl.problem("https://example.com/codeg"))
    }

    @Test
    fun `an address with no scheme is named as that`() {
        assertEquals(Problem.MissingScheme, ServerUrl.problem("192.168.1.10:3080"))
        assertEquals(Problem.MissingScheme, ServerUrl.problem("codeg.example.com"))
    }

    @Test
    fun `an empty address is empty, not malformed`() {
        assertEquals(Problem.Empty, ServerUrl.problem(""))
        assertEquals(Problem.Empty, ServerUrl.problem("   "))
    }

    @Test
    fun `a scheme this client cannot talk is refused`() {
        assertEquals(Problem.UnsupportedScheme, ServerUrl.problem("ftp://example.com"))
        assertEquals(Problem.UnsupportedScheme, ServerUrl.problem("ws://example.com:3080"))
        assertEquals(Problem.UnsupportedScheme, ServerUrl.problem("file:///etc/passwd"))
    }

    @Test
    fun `a scheme with no host is refused`() {
        assertEquals(Problem.NoHost, ServerUrl.problem("http://"))
        assertEquals(Problem.NoHost, ServerUrl.problem("https:///api"))
    }

    @Test
    fun `a port outside the range is refused`() {
        assertEquals(Problem.BadPort, ServerUrl.problem("http://example.com:70000"))
    }

    @Test
    fun `only http is cleartext`() {
        assertTrue(ServerUrl.isCleartext("http://192.168.1.10:3080"))
        assertFalse(ServerUrl.isCleartext("https://codeg.example.com"))
        // Nothing to warn about in an address that will not be used at all.
        assertFalse(ServerUrl.isCleartext("192.168.1.10:3080"))
        assertFalse(ServerUrl.isCleartext(""))
    }
}
