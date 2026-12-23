package com.notebookplush.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SharingTest {
    @Test fun aSharedLinkComesWithItsTitle() {
        assertEquals("Plush notebooks\nhttps://example.com/plush", sharedText("https://example.com/plush", " Plush notebooks "))
    }

    @Test fun aTitleThatTheTextHasIsNotRepeated() {
        val text = "Plush notebooks: https://example.com/plush"
        assertEquals(text, sharedText(text, "Plush notebooks"))
        assertEquals("  Two\n lines ", sharedText("  Two\n lines ", null))
        assertEquals("text", sharedText("text", ""))
    }

    @Test fun nothingSharedOpensNothing() {
        assertNull(sharedText(null, null))
        assertNull(sharedText(" \n", "  "))
        assertEquals("Only a title", sharedText("", "Only a title"))
    }

    @Test fun aFileKeepsItsNameWhenShared() {
        for (name in listOf("notes.md", "my.settings.json", "Größe 🧸.txt", "Makefile")) assertEquals(name, shareName(name))
    }

    @Test fun aNameThatIsNoFileNameIsMadeOne() {
        assertEquals("_.._other.json", shareName("/../other.json"))
        assertEquals("a_b_c.txt", shareName("a\\b\nc.txt"))
        for (name in listOf("", "  ", ".", "..")) assertEquals("untitled.txt", shareName(name))
    }

    @Test fun aLongNameIsCutBeforeItsEnding() {
        for (letter in listOf("x", "漢", "🧸")) {
            val name = shareName(letter.repeat(300) + ".markdown")
            assertTrue(name, name.endsWith("$letter.markdown"))
            assertTrue(name, name.toByteArray().size <= 255)
        }
        assertTrue(shareName("x".repeat(300) + "." + "y".repeat(300)).toByteArray().size <= 255)
    }

    @Test fun theTypeGoesByTheName() {
        assertEquals("application/json", mimeType("a.JSON"))
        assertEquals("text/markdown", mimeType("a.markdown"))
        assertEquals("text/plain", mimeType("a.log"))
    }

    @Test fun saveAsGetsATypeThatKeepsTheEnding() {
        val known = mapOf("csv" to "text/comma-separated-values", "txt" to "text/plain")::get
        assertEquals("text/comma-separated-values", saveType("a.CSV", known))
        assertEquals("application/octet-stream", saveType("config.yaml", known))
        assertEquals("application/octet-stream", saveType(".gitignore", known))
        assertEquals("application/json", saveType("a.json", known))
        assertEquals("text/markdown", saveType("a.md", known))
        for (name in listOf("a.txt", "notes", "Notes 24.12", "Dr. Smith")) {
            assertEquals(name, "text/plain", saveType(name, known))
        }
    }
}
