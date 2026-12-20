package com.notebookplush

import com.notebookplush.model.MaxPastedPictureBytes
import com.notebookplush.model.ImageLink
import com.notebookplush.model.liftLongDefinitions
import com.notebookplush.model.parseImageLink
import com.notebookplush.model.pastePicture
import com.notebookplush.model.pictureDataLink
import com.notebookplush.model.pictureType
import com.notebookplush.model.shrinkSides
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PastedPictureTest {
    private val link = "data:image/png;base64,AQID"

    /** The document after the paste, as the editor makes it: the reference at the selection, the picture at the end. */
    private fun pasted(text: String, start: Int = text.length, end: Int = start, data: String = link): String {
        val edit = pastePicture(text, start, end, data)
        return text.substring(0, start) + edit.reference + text.substring(end) + edit.definition
    }

    @Test fun thePictureIsNamedAtTheCaretAndKeptAtTheEnd() {
        assertEquals("![picture][picture-1]\n\n[picture-1]: $link\n", pasted(""))
        assertEquals("Before ![picture][picture-1] after.\n\nNext paragraph.\n\n[picture-1]: $link\n", pasted("Before  after.\n\nNext paragraph.\n", 7))
        assertEquals("Text\n\n![picture][picture-1]\n\n[picture-1]: $link\n", pasted("Text\n\n"))
        assertEquals("Text\n![picture][picture-1]\n\n[picture-1]: $link\n", pasted("Text\n"))
        assertEquals("![picture][picture-1]Text\n\n\n\n[picture-1]: $link\n", pasted("Text\n\n\n\n", 0))
    }

    @Test fun selectedWordsSayWhatThePictureShows() {
        assertEquals("A ![statue in the park][picture-1] here\n\n[picture-1]: $link\n", pasted("A  statue in the park  here", 2, 22))
        // Too much to be a description, or not usable as one: it is replaced as any paste replaces it.
        for (selected in listOf("two\nlines", "a [link] in it", "word ".repeat(20))) {
            assertEquals(selected, "![picture][picture-1]\n\n[picture-1]: $link\n", pasted(selected, 0, selected.length))
        }
    }

    @Test fun picturesAreNumberedOnAndTheirLinesFollowOneAnother() {
        val one = pasted("Text ")
        assertEquals("Text ![picture][picture-1]\n\n[picture-1]: $link\n", one)
        val two = pasted(one, 5)
        assertEquals("Text ![picture][picture-2]![picture][picture-1]\n\n[picture-1]: $link\n[picture-2]: $link\n", two)
        // A number freed by deleting a picture is not given out again while a higher one is in use.
        assertEquals("![picture][picture-8]![a][picture-7]\n\n[Picture-7]: $link\n[picture-8]: $link\n", pasted("![a][picture-7]\n\n[Picture-7]: $link", 0))
        assertEquals("![picture][picture-1]\n\n[spec]: https://example.org\n[picture-1]: $link\n", pasted("\n\n[spec]: https://example.org\n", 0))
        assertEquals("    [picture-3]: code\n![picture][picture-1]\n\n[picture-1]: $link\n", pasted("    [picture-3]: code\n"))
    }

    @Test fun aPictureAsLargeAsAllowedIsReadBackWhole() {
        val bytes = ByteArray(MaxPastedPictureBytes) { (it * 31).toByte() }
        val text = pasted("# Title\n\nSee .\n", 13, 13, pictureDataLink("image/png", bytes))
        val parsable = liftLongDefinitions(text)
        assertTrue(parsable.text.contains("See ![picture][picture-1]."))
        val embedded = parseImageLink(parsable.definitions.getValue("picture-1")) as ImageLink.Embedded
        assertArrayEquals(bytes, embedded.bytes)
    }

    @Test fun aPictureIsToldByHowItsFileBegins() {
        fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }
        assertEquals("image/png", pictureType(bytes(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)))
        assertEquals("image/jpeg", pictureType(bytes(0xFF, 0xD8, 0xFF, 0xE0, 0, 0x10)))
        assertEquals("image/gif", pictureType("GIF89a".encodeToByteArray()))
        assertEquals("image/webp", pictureType("RIFF".encodeToByteArray() + bytes(1, 2, 3, 4) + "WEBPVP8 ".encodeToByteArray()))
        assertEquals("image/svg+xml", pictureType("<svg xmlns=\"http://www.w3.org/2000/svg\"/>".encodeToByteArray()))
        assertEquals("image/svg+xml", pictureType("\n<?xml version=\"1.0\"?>\n<!-- drawn by hand -->\n<svg viewBox=\"0 0 1 1\"></svg>".encodeToByteArray()))
        for (other in listOf("", "plain text", "<html><body>", "RIFF....WAVE", "BM")) assertEquals(other, null, pictureType(other.encodeToByteArray()))
    }

    @Test fun aHeavyPictureIsTriedAtItsOwnSizeThenSmaller() {
        assertEquals(listOf(1000, 800, 640, 512, 400, 320, 256, 192, 128), shrinkSides(1000))
        assertEquals(listOf(1600, 1280, 1024, 800, 640, 512, 400, 320, 256, 192, 128), shrinkSides(4000))
        assertEquals(listOf(1600, 1280, 1024, 800, 640, 512, 400, 320, 256, 192, 128), shrinkSides(1600))
        assertEquals(listOf(100), shrinkSides(100))
        assertEquals(listOf(1), shrinkSides(1))
    }
}
