package com.notebookplush

import com.notebookplush.model.EditorFont
import com.notebookplush.model.SettingDefaults
import com.notebookplush.model.usableEditorFont
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.ByteBuffer

class EditorFontTest {
    private val files = File("src/main/res/font").listFiles().orEmpty().filter { it.extension == "ttf" }

    @Test fun theFontThatWasChosenComesBackAndAnUnknownOneIsTheDefault() {
        for (font in EditorFont.entries) assertEquals(font, usableEditorFont(font.name))
        assertEquals(SettingDefaults.Font, usableEditorFont(null))
        assertEquals(SettingDefaults.Font, usableEditorFont("Comic"))
    }

    /** What the fonts are there for: a drawing of ─ and │ lines up with the letters around it. */
    @Test fun everyBoxDrawingCharacterIsAsWideAsALetter() {
        assertEquals(EditorFont.entries.size - 1, files.size)
        for (file in files) {
            val widths = Widths(file)
            val letter = widths.of('a'.code)
            assertTrue(file.name, letter != null && letter > 0)
            for (code in ('0'.code..'9'.code) + ('A'.code..'Z'.code) + (0x2500..0x257F))
                assertEquals("${file.name} U+${code.toString(16)}", letter, widths.of(code))
        }
    }

    /** The widths in a TrueType file, by its tables `cmap` (format 4), `hhea`, and `hmtx`. */
    private class Widths(file: File) {
        private val data = ByteBuffer.wrap(file.readBytes())
        private val tables = (0 until short(4)).associate { index ->
            val at = 12 + index * 16
            String(data.array(), at, 4, Charsets.US_ASCII) to data.getInt(at + 8)
        }
        private val map = tables.getValue("cmap").let { cmap ->
            (0 until short(cmap + 2)).map { cmap + data.getInt(cmap + 4 + it * 8 + 4) }.first { short(it) == 4 }
        }

        private fun short(at: Int) = data.getShort(at).toInt() and 0xFFFF

        /** Null for a character the font does not have. */
        fun of(code: Int): Int? {
            val segments = short(map + 6)
            val ends = map + 14
            val segment = (0 until segments step 2).first { short(ends + it) >= code }
            val starts = ends + segments + 2
            val start = short(starts + segment)
            if (start > code) return null
            val delta = short(starts + segments + segment)
            val rangeAt = starts + segments * 2 + segment
            val range = short(rangeAt)
            val glyph = if (range == 0) (code + delta) and 0xFFFF
                else short(rangeAt + range + (code - start) * 2).let { if (it == 0) 0 else (it + delta) and 0xFFFF }
            if (glyph == 0) return null
            val measured = short(tables.getValue("hhea") + 34)
            return short(tables.getValue("hmtx") + minOf(glyph, measured - 1) * 4)
        }
    }
}
