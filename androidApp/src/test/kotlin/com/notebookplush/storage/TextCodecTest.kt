package com.notebookplush.storage

import com.notebookplush.model.Document
import com.notebookplush.model.TextEncoding
import com.notebookplush.model.TextEncoding.*
import com.notebookplush.model.Workspace
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.CharacterCodingException

class TextCodecTest {
    private fun bytes(vararg values: Int) = ByteArray(values.size) { values[it].toByte() }

    @Test fun everyEncodingWritesWhatItReads() {
        val samples = mapOf(Windows1250 to "Łódź", Windows1251 to "Привет", ShiftJis to "こんにちは", Gb18030 to "你好 🧸",
            Utf8 to "Grüße 🧸", Utf8Bom to "Grüße 🧸", Utf16Le to "Grüße 🧸", Utf16Be to "Grüße 🧸")
        TextEncoding.entries.forEach { encoding ->
            val text = (samples[encoding] ?: "Grüße") + "\r\n"
            val written = TextCodec.encode(text, encoding)
            assertEquals(encoding.label, text, TextCodec.decode(written, encoding))
            assertNull(encoding.label, TextCodec.missing(text, encoding))
            // Read again as a file known to be in it, it stays in it.
            assertEquals(encoding.label, encoding, TextCodec.detect(written, encoding).encoding)
        }
    }

    @Test fun aFileIsReadByItsMarkOrAsUtf8() {
        assertEquals(Utf8, TextCodec.detect("Grüße".toByteArray()).encoding)
        assertEquals(Utf8, TextCodec.detect(ByteArray(0)).encoding)
        listOf(Utf8Bom, Utf16Le, Utf16Be).forEach { encoding ->
            val read = TextCodec.detect(TextCodec.encode("Grüße", encoding))
            assertEquals(encoding, read.encoding)
            // The mark is not part of the text.
            assertEquals("Grüße", read.text)
        }
        assertArrayEquals(bytes(0xEF, 0xBB, 0xBF, 0x61), TextCodec.encode("a", Utf8Bom))
        assertArrayEquals(bytes(0xFF, 0xFE, 0x61, 0x00), TextCodec.encode("a", Utf16Le))
    }

    @Test fun anOldWesternFileKeepsItsUmlautsAndItsBytes() {
        val file = bytes('G'.code, 'r'.code, 0xFC, 0xDF, 'e'.code)
        val read = TextCodec.detect(file)
        assertEquals("Grüße", read.text)
        assertEquals(Windows1252, read.encoding)
        assertArrayEquals(file, TextCodec.encode(read.text, read.encoding))
    }

    @Test fun anyBytesAtAllOpenAndAreWrittenBackUnchanged() {
        val every = ByteArray(256) { it.toByte() }
        listOf(every, bytes(0xFF, 0xFE, 0x00), bytes(0xEF, 0xBB, 0xBF, 0xFF), bytes(0xFE, 0xFF, 0xD8, 0x00)).forEach { file ->
            val read = TextCodec.detect(file)
            assertArrayEquals(file, TextCodec.encode(read.text, read.encoding))
        }
    }

    @Test fun aFileChangedElsewhereIsReadByWhatItShowsNow() {
        assertEquals(Utf8, TextCodec.detect("plain".toByteArray(), known = Utf16Le).encoding)
        assertEquals(Utf8, TextCodec.detect("plain".toByteArray(), known = Utf8Bom).encoding)
        assertEquals(Windows1251, TextCodec.detect("plain".toByteArray(), known = Windows1251).encoding)
        assertEquals(Utf16Be, TextCodec.detect(TextCodec.encode("plain", Utf16Be), known = Windows1251).encoding)
    }

    @Test fun nothingIsReplacedOnTheWay() {
        assertThrows(CharacterCodingException::class.java) { TextCodec.decode(bytes(0x47, 0xFC), Utf8) }
        assertThrows(CharacterCodingException::class.java) { TextCodec.encode("a → b", Windows1252) }
        assertEquals("→", TextCodec.missing("ü → 🧸", Windows1252))
        assertEquals("🧸", TextCodec.missing("ü 🧸", Iso8859x1))
        // Half an emoji is in no encoding, and does not stop a save.
        assertNull(TextCodec.missing("a\uD83E", Windows1252))
        assertEquals("a?", TextCodec.decode(TextCodec.encode("a\uD83E", Windows1252), Windows1252))
        TextCodec.encode("a\uD83E", Utf8)
    }

    @Test fun anEncodingIsKeptWithItsTabAndAChangeOfItIsUnsaved() {
        val file = Document(1, "a.txt", "ü", "content://a", "ü", encoding = Windows1252)
        assertFalse(file.modified)
        val converted = file.copy(encoding = Utf8)
        assertTrue(converted.modified)
        val workspace = Workspace(listOf(file, converted.copy(id = 2)))
        assertEquals(workspace, WorkspaceCodec.decode(WorkspaceCodec.encode(workspace)))
        // Workspaces from before encodings were kept.
        val earlier = WorkspaceCodec.encode(Workspace(listOf(Document(1, text = "a"))))
            .replace(Regex(""","(savedE|e)ncoding":"\w+""""), "")
        assertFalse("ncoding" in earlier)
        assertEquals(Utf8, WorkspaceCodec.decode(earlier).active.encoding)
        assertEquals(Utf8, WorkspaceCodec.decode(earlier).active.savedEncoding)
    }
}
