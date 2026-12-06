package app.codeg.android.core.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * Verifies [PathUtil.parentOf] handles both Windows and POSIX paths.
 *
 * Regression context: upstream computed the parent with
 * `path.substringBeforeLast('/')`, which returns "" for every Windows path
 * (e.g. `C:\Users\x`), so the ".." row never rendered and the directory browser
 * could not leave the server home directory.
 */
class PathUtilTest {

    @Test
    fun windowsDeepPath_returnsParent() {
        assertEquals("C:\\Users", PathUtil.parentOf("C:\\Users\\76809"))
        assertEquals("C:\\", PathUtil.parentOf("C:\\Users"))
        assertEquals("E:\\code", PathUtil.parentOf("E:\\code\\github"))
    }

    @Test
    fun windowsTrailingBackslash_isIgnored() {
        assertEquals("C:\\Users", PathUtil.parentOf("C:\\Users\\76809\\"))
        assertEquals("E:\\", PathUtil.parentOf("E:\\code\\"))
    }

    @Test
    fun windowsRoot_hasNoParent() {
        assertNull(PathUtil.parentOf("C:\\"))
        assertNull(PathUtil.parentOf("E:\\"))
        assertNull(PathUtil.parentOf("D:/"))
        assertNull(PathUtil.parentOf("E:"))
    }

    @Test
    fun posixPaths_work() {
        assertEquals("/home", PathUtil.parentOf("/home/user"))
        assertEquals("/", PathUtil.parentOf("/home"))
        assertEquals("/sdcard", PathUtil.parentOf("/sdcard/Download"))
        assertNull(PathUtil.parentOf("/"))
    }

    @Test
    fun mixedSeparatorsResolveToPosixParent() {
        // The server mixes styles: "C:/Users/76809\\ai_completion".
        // A forward slash appears, so it is treated as a POSIX-style split point.
        val parent = PathUtil.parentOf("C:/Users/76809\\ai_completion")
        assertEquals("C:/Users/76809", parent)
    }

    @Test
    fun blankInput_returnsNull() {
        assertNull(PathUtil.parentOf(""))
        assertNull(PathUtil.parentOf("   "))
    }
}