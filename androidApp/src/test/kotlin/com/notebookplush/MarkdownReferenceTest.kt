package com.notebookplush

import com.notebookplush.model.hasLocalImages
import com.notebookplush.model.liftLongDefinitions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Base64

/** The page a new Markdown file starts with. It is an asset, so nothing else would notice it going missing or stale. */
class MarkdownReferenceTest {
    private val page = File("src/main/assets/markdown/reference.md").readText()

    @Test fun itShowsEveryKindOfMarkdownThePreviewDraws() {
        for (example in listOf(
            "# Markdown reference", "## Text", "###### Heading 6", "**bold**", "*italic*", "~~struck out~~", "<u>underlined</u>",
            "- [x] ", "- [ ] ", "1. ", "  - ", "> ", "> [!NOTE]", "```json", "| :-- | :-: | --: |", "---\n",
            "](https://", "<https://", "[spec]: https://", "![Hills under an evening sky][picture]",
        )) assertTrue("missing: $example", page.contains(example))
    }

    @Test fun itsPicturesAreKeptInThePageAndAreWhatTheySayTheyAre() {
        fun embedded(name: String, type: String): ByteArray {
            val line = page.lineSequence().single { it.startsWith("[$name]: ") }
            val prefix = "[$name]: data:$type;base64,"
            assertTrue(line.startsWith(prefix))
            return Base64.getDecoder().decode(line.removePrefix(prefix))
        }
        val png = embedded("picture", "image/png")
        assertEquals(listOf(0x89, 'P'.code, 'N'.code, 'G'.code), png.take(4).map { it.toInt() and 0xFF })
        val svg = embedded("drawing", "image/svg+xml").decodeToString()
        assertTrue(svg.startsWith("<svg") && svg.endsWith("</svg>"))
        // Small enough that the source stays easy to scroll past them.
        assertTrue(page.length < 8000)
    }

    @Test fun itsPictureIsReadThoughTheParserWouldNotReadItsLine() {
        val parsable = liftLongDefinitions(page)
        assertEquals(setOf("picture"), parsable.definitions.keys)
        assertTrue(parsable.definitions.getValue("picture").startsWith("data:image/png;base64,"))
        assertFalse(parsable.text.contains("[picture]: "))
        assertTrue(parsable.text.contains("[drawing]: ") && parsable.text.contains("![Hills under an evening sky][picture]"))
    }

    @Test fun itNeedsNoFilesBesideIt() {
        // Its examples of pictures from files are written as code; a new file has no folder to read them from.
        assertFalse(hasLocalImages(page))
    }

    @Test fun itNamesTheSettingThatTurnsItOff() {
        assertTrue(page.contains("**Markdown reference in new files**"))
    }
}
