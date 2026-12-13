package app.codeg.android.feature.sessiondetail.rendering

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Where a message's picture lives, and which server read goes to get it: the decision a phone has
 * to make and a desktop never does, since the desktop can just open the path.
 */
class ResolveImageTargetTest {

    private val root = "E:\\code\\github\\codeg-android"

    @Test
    fun anAbsolutePosixPathGoesToTheServerUnconfined() {
        val target = resolveImageTarget("/tmp/login-qr.png", root)
        assertEquals("/tmp/login-qr.png", target?.path)
        assertTrue(target?.absolute == true)
    }

    @Test
    fun aWindowsDrivePathIsAPathNotAScheme() {
        val target = resolveImageTarget("C:\\Users\\me\\shot.PNG", root)
        assertEquals("C:/Users/me/shot.PNG", target?.path)
        assertTrue(target?.absolute == true)
    }

    @Test
    fun aRelativePathIsResolvedAgainstTheWorkspace() {
        val target = resolveImageTarget("docs/shot.png", root)
        assertEquals("docs/shot.png", target?.path)
        assertFalse(target?.absolute == true)
        assertEquals(root, target?.root)
    }

    @Test
    fun aRelativePathWithoutAWorkspaceNamesNothing() {
        assertNull(resolveImageTarget("docs/shot.png", null))
        assertNull(resolveImageTarget("docs/shot.png", "   "))
    }

    @Test
    fun aFileUrlLosesItsScheme() {
        assertEquals("/tmp/a.png", resolveImageTarget("file:///tmp/a.png", root)?.path)
        // A host stays: `//host/a.png` is what a share is called on the server.
        assertEquals("//host/a.png", resolveImageTarget("file://host/a.png", root)?.path)
        assertEquals("C:/x/a.png", resolveImageTarget("file://C:/x/a.png", root)?.path)
    }

    @Test
    fun anotherSchemeIsSomebodyElsesNetwork() {
        assertNull(resolveImageTarget("https://example.com/a.png", root))
        assertNull(resolveImageTarget("data:image/png;base64,AAAA", root))
        assertNull(resolveImageTarget("content://media/external/images/1", root))
    }

    @Test
    fun onlyPicturesAreWorthFetching() {
        assertNull(resolveImageTarget("/tmp/notes.txt", root))
        assertNull(resolveImageTarget("/tmp/archive.tar.gz", root))
        assertNull(resolveImageTarget("/tmp/vector.svg", root))
        assertNull(resolveImageTarget("no-extension", root))
    }

    @Test
    fun aQueryOrFragmentIsNotPartOfThePath() {
        assertEquals("/tmp/a.png", resolveImageTarget("/tmp/a.png?v=2", root)?.path)
        assertEquals("docs/a.png", resolveImageTarget("docs/a.png#top", root)?.path)
    }

    @Test
    fun theSameFileHasOneCacheKeyHoweverItIsSpelled() {
        assertEquals(
            resolveImageTarget("file:///tmp/a.png", root)?.key,
            resolveImageTarget("/tmp/a.png", root)?.key,
        )
        assertEquals(
            resolveImageTarget("./docs/a.png", root)?.key,
            resolveImageTarget("docs/a.png", root)?.key,
        )
    }

    @Test
    fun controlCharactersAndBlankSourcesNameNothing() {
        assertNull(resolveImageTarget("", root))
        assertNull(resolveImageTarget("   ", root))
        assertNull(resolveImageTarget("/tmp/a\u0000.png", root))
    }
}
