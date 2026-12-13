package app.codeg.android.feature.sessiondetail

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The two decisions the compose sheet's file pick makes without a device: which fence language a
 * name implies, and how the file lands in the draft.
 */
class ComposerFilePickTest {

    @Test
    fun languageComesFromTheExtension() {
        assertEquals("kotlin", ComposerFilePick.languageFor("Main.kt"))
        assertEquals("bash", ComposerFilePick.languageFor("setup.sh"))
        assertEquals("yaml", ComposerFilePick.languageFor("ci.yml"))
        // A text file with no language still gets a fence, just an untagged one.
        assertEquals("", ComposerFilePick.languageFor("notes.txt"))
        assertEquals("", ComposerFilePick.languageFor("server.log"))
        assertNull(ComposerFilePick.languageFor("Makefile"))
        assertNull(ComposerFilePick.languageFor("archive.7z"))
    }

    @Test
    fun languageIsCaseInsensitive() {
        assertEquals("python", ComposerFilePick.languageFor("SCRIPT.PY"))
        assertEquals("rust", ComposerFilePick.languageFor("lib.RS"))
    }

    @Test
    fun aTextFileLandsAsAFencedBlock() {
        val draft = ComposerFilePick.inline("", "app.ts", "const a = 1;\n")
        assertEquals("```typescript\nconst a = 1;\n```", draft)
    }

    @Test
    fun anExistingDraftKeepsItsTextAndGetsABlankLine() {
        val draft = ComposerFilePick.inline("看一下这个\n\n", "notes.txt", "line\n")
        assertEquals("看一下这个\n\n```\nline\n```", draft)
    }

    @Test
    fun anUnknownExtensionStillFences() {
        assertEquals("```\nplain\n```", ComposerFilePick.inline("", "Makefile", "plain"))
    }

    @Test
    fun trailingBlankLinesDoNotBloatTheFence() {
        assertEquals("```json\n{}\n```", ComposerFilePick.inline("", "a.json", "{}\n\n\n"))
    }
}
