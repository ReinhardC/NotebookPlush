package com.notebookplush.storage

import com.notebookplush.model.Document
import com.notebookplush.model.TextChange
import com.notebookplush.model.TextEncoding
import com.notebookplush.model.textChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.FileNotFoundException

class OutsideChangeTest {
    private val saved = Document(1, "a.txt", "Grüße\r\n", "content://a", "Grüße\r\n")
    private fun Document.decide(now: String, encoding: TextEncoding = TextEncoding.Utf8): OutsideChange? =
        (fileNow(TextCodec.encode(now, encoding)) as? FileNow.Changed)?.let { outsideChange(it.read) }

    @Test fun aFileStillAsItWasSavedIsLeftAlone() {
        assertEquals(FileNow.AsSaved, saved.fileNow("Grüße\r\n".toByteArray()))
        assertEquals(FileNow.AsSaved, saved.copy(text = "edited").fileNow("Grüße\r\n".toByteArray()))
        TextEncoding.entries.filter { it != TextEncoding.ShiftJis && it != TextEncoding.Windows1251 }.forEach {
            val document = saved.copy(encoding = it, savedEncoding = it)
            assertEquals(it.label, FileNow.AsSaved, document.fileNow(TextCodec.encode(saved.savedText, it)))
        }
        // UTF-16 read without its mark, as chosen by hand, is not a change either.
        val unmarked = "Grüße\r\n".toByteArray(Charsets.UTF_16LE)
        assertEquals(FileNow.AsSaved, saved.copy(savedEncoding = TextEncoding.Utf16Le).fileNow(unmarked))
    }

    @Test fun onlyATabWithTextOfItsOwnIsAskedAbout() {
        assertEquals(OutsideChange.Reload, saved.decide("new"))
        assertEquals(OutsideChange.Ask, saved.copy(text = "edited").decide("new"))
        assertEquals(OutsideChange.Ask, saved.copy(encoding = TextEncoding.Utf8Bom).decide("new"))
        assertEquals(OutsideChange.Settled, saved.copy(text = "new").decide("new"))
        // The same text in another encoding: the tab is to save in that one from now on.
        assertEquals(OutsideChange.Reload, saved.decide("Grüße\r\n", TextEncoding.Windows1252))
        assertEquals(OutsideChange.Ask, saved.decide(""))
    }

    @Test fun aFileIsReadUntilItHoldsStill() {
        val growing = ArrayDeque(listOf("n", "ne", "new", "new").map { it.toByteArray() })
        var pauses = 0
        val now = checkFile(saved, { 0 }, { growing.removeFirst() }) { pauses++ }
        assertEquals("new", (now as FileNow.Changed).read.text)
        assertEquals(3, pauses)
        var length = 0
        assertNull(checkFile(saved, { 0 }, { ByteArray(++length) { 'x'.code.toByte() } }) {})
        // An unchanged one is read once.
        val once = ArrayDeque(listOf(saved.savedText.toByteArray()))
        assertEquals(FileNow.AsSaved, checkFile(saved, { 0 }, { once.removeFirst() }) {})
    }

    @Test fun theAppsOwnWritesAreNotChanges() {
        assertNull(checkFile(saved, { 1 }, { "half".toByteArray() }) {})
        var writes = 2
        assertNull(checkFile(saved, { writes }, { writes++; "half".toByteArray() }) {})
    }

    @Test fun aFileThatCannotBeReadIsUnreachable() {
        assertEquals(FileNow.Unreachable, checkFile(saved, { 0 }, { throw FileNotFoundException() }) {})
        assertEquals(FileNow.Unreachable, checkFile(saved, { 0 }, { throw SecurityException() }) {})
    }

    @Test fun onlyTheStretchThatDiffersIsReplaced() {
        assertNull(textChange("same", "same"))
        assertEquals(TextChange(4, 7, "2"), textChange("one two three", "one 2 three"))
        assertEquals(TextChange(0, 0, "new"), textChange("", "new"))
        assertEquals(TextChange(0, 3, ""), textChange("old", ""))
        // Line breaks and emoji stay whole.
        assertEquals(TextChange(1, 3, "\n"), textChange("a\r\nb", "a\nb"))
        assertEquals(TextChange(1, 3, "🧷"), textChange("a🧸b", "a🧷b"))
    }

    @Test fun everyChangeGivesTheNewTextAndBothTakesAndGives() {
        val texts = listOf("", "a", "ab", "aab", "aaab", "a\r\nb", "a\r\n\r\nb", "a\nb", "\r\n", "🧸", "🧸🧸", "🧸🧷", "a🧸", "\r\n\r\n", "b\r\na")
        for (old in texts) for (new in texts) {
            val edit = textChange(old, new) ?: continue
            assertEquals(new, old.replaceRange(edit.start, edit.end, edit.replacement))
            if (old.isNotEmpty() && new.isNotEmpty()) {
                assertTrue("$old -> $new: $edit", edit.start < edit.end && edit.replacement.isNotEmpty())
            }
        }
    }

    @Test fun theCaretStaysWithTheTextAroundIt() {
        val edit = textChange("one two three", "zero and one two three")!!
        assertEquals("three", "zero and one two three".substring(edit.caretAfter(8)!!))
        val middle = TextChange(4, 7, "2")
        assertEquals(2, middle.caretAfter(2))
        assertEquals(4, middle.caretAfter(4))
        assertNull(middle.caretAfter(5))
        assertEquals(5, middle.caretAfter(7))
    }
}
