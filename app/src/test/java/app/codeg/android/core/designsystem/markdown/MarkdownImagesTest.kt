package app.codeg.android.core.designsystem.markdown

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Which pictures a Markdown source names — what the renderer fetches and where it draws them. */
class MarkdownImagesTest {

    @Test
    fun destinationsComeBackInOrder() {
        assertEquals(
            listOf("/tmp/a.png", "docs/b.jpg"),
            markdownImageSources("see ![a](/tmp/a.png) and ![b](docs/b.jpg)"),
        )
    }

    @Test
    fun anAngleWrappedDestinationAndATitleAreBothDropped() {
        assertEquals(listOf("/tmp/my shot.png"), markdownImageSources("![shot](</tmp/my shot.png>)"))
        assertEquals(listOf("/tmp/a.png"), markdownImageSources("![shot](/tmp/a.png \"the title\")"))
    }

    @Test
    fun textWithoutPicturesNamesNone() {
        assertTrue(markdownImageSources("just [a link](https://x/y) and words").isEmpty())
        assertTrue(markdownImageSources("").isEmpty())
    }

    @Test
    fun aPictureOnItsOwnLineIsAnImageOnlyBlock() {
        assertTrue(isImageOnlyMarkdown("![shot](/tmp/a.png)"))
        assertTrue(isImageOnlyMarkdown("  ![a](/tmp/a.png)  \n"))
        assertTrue(isImageOnlyMarkdown("![a](/tmp/a.png) ![b](/tmp/b.png)"))
    }

    @Test
    fun proseAroundAPictureKeepsTheParagraph() {
        assertFalse(isImageOnlyMarkdown("here it is: ![shot](/tmp/a.png)"))
        assertFalse(isImageOnlyMarkdown("plain text"))
    }

    @Test
    fun anEmptyDestinationIsNotAPicture() {
        assertTrue(markdownImageSources("![]()").isEmpty())
        assertFalse(isImageOnlyMarkdown("![]()"))
    }
}
