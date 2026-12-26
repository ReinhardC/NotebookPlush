package com.notebookplush

import com.notebookplush.model.LineCommand
import com.notebookplush.model.editLines
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LineCommandTest {
    /** [marked] after the command, with `|` for the caret, or for both ends of the selection. */
    private fun after(marked: String, command: LineCommand): String? {
        val start = marked.indexOf('|')
        val end = marked.lastIndexOf('|').let { if (it == start) start else it - 1 }
        val text = marked.replace("|", "")
        val edit = editLines(text, start, end, command) ?: return null
        val edited = text.replaceRange(edit.start, edit.end, edit.replacement)
        val caret = edited.substring(0, edit.selectionStart) + "|" + edited.substring(edit.selectionStart)
        return if (edit.selectionStart == edit.selectionEnd) caret
        else caret.substring(0, edit.selectionEnd + 1) + "|" + caret.substring(edit.selectionEnd + 1)
    }
    private fun duplicated(marked: String) = after(marked, LineCommand.Duplicate)
    private fun deleted(marked: String) = after(marked, LineCommand.Delete)

    @Test fun linesMoveTogetherAndKeepTheSelectedCharacters() {
        assertEquals("t|wo|\none\nthree", after("one\nt|wo|\nthree", LineCommand.MoveUp))
        assertEquals("one\nthree\nt|wo|", after("one\nt|wo|\nthree", LineCommand.MoveDown))
        assertEquals("three\n|one\ntwo|", after("|one\ntwo\n|three", LineCommand.MoveDown))
        assertEquals("|two\nthree|\none", after("one\n|two\nthree|", LineCommand.MoveUp))
    }

    @Test fun movingAtTheBoundaryDoesNothingAndLineEndingsSurvive() {
        assertNull(after("|one\ntwo", LineCommand.MoveUp))
        assertNull(after("one\ntwo|", LineCommand.MoveDown))
        assertEquals("t|wo\r\none\r\nthree", after("one\r\nt|wo\r\nthree", LineCommand.MoveUp))
        assertEquals("one\r\nthree\r\nt|wo", after("one\r\nt|wo\r\nthree", LineCommand.MoveDown))
        assertEquals("one\n|\ntwo", after("one\ntwo\n|", LineCommand.MoveUp))
        assertEquals("one\ntwo\n|", after("one\n|\ntwo", LineCommand.MoveDown))
        assertEquals("|two\n|one\r\nthree", after("one\n|two\r\n|three", LineCommand.MoveUp))
        assertEquals("two\n|one\r\n|three", after("|one\n|two\r\nthree", LineCommand.MoveDown))
    }

    @Test fun indentationTracksSelectionAndDoesNotTouchTheFollowingLine() {
        assertEquals("  |one\n  two\n|three", after("|one\ntwo\n|three", LineCommand.Indent))
        assertEquals("|one\n two\n|three", after("  |one\n   two\n|three", LineCommand.Outdent))
        assertEquals("|one\r\n  two", after("\t|one\r\n  two", LineCommand.Outdent))
        assertEquals("|one", after(" | one", LineCommand.Outdent))
        assertNull(after("o|ne", LineCommand.Outdent))
        assertEquals("    one", editLines("one", 0, 0, LineCommand.Indent, 4)!!.replacement)
    }

    @Test fun blankLinesBetweenOthersAreNotIndented() {
        assertEquals("  |one\n\n  two|", after("|one\n\ntwo|", LineCommand.Indent))
        assertEquals("  |one\r\n \r\n  two|", after("|one\r\n \r\ntwo|", LineCommand.Indent))
        assertEquals("one\n  |\ntwo", after("one\n|\ntwo", LineCommand.Indent))
    }

    @Test fun aDuplicateGoesBelowAndTheCaretWithIt() {
        assertEquals("one\ntwo\nt|wo\nthree", duplicated("one\nt|wo\nthree"))
        assertEquals("one\none|\ntwo", duplicated("one|\ntwo"))
        assertEquals("one\n\n|\ntwo", duplicated("one\n|\ntwo"))
        assertEquals("one\ntwo\n|two", duplicated("one\n|two"))
        assertEquals("one\n\n|", duplicated("one\n|"))
        assertEquals("one\non|e", duplicated("on|e"))
        assertEquals("\n|", duplicated("|"))
    }

    @Test fun aSelectedWordStandsForItsLineAndALongerSelectionForAllItTouches() {
        assertEquals("a word here\na |word| here\nend", duplicated("a |word| here\nend"))
        assertEquals("one\ntwo\no|ne\nt|wo\nend", duplicated("o|ne\nt|wo\nend"))
        assertEquals("o|", deleted("o\na |word| here"))
        assertEquals("|end", deleted("|one\ntw|o\nend"))
    }

    @Test fun aSelectionThatEndsAtTheStartOfALineLeavesThatLineAlone() {
        assertEquals("one\n|one\n|two", duplicated("|one\n|two"))
        assertEquals("|two", deleted("|one\n|two"))
        assertEquals("one\n|one\n|", duplicated("|one\n|"))
        assertEquals("|", deleted("|one\n|"))
    }

    @Test fun afterADeletionTheCaretKeepsItsColumnIfTheLineIsLongEnough() {
        assertEquals("one\nth|ree", deleted("one\ntw|o\nthree"))
        assertEquals("ab|\nend", deleted("a long l|ine\nab\nend"))
        assertEquals("on|e", deleted("one\ntw|o"))
        assertEquals("one\nab|", deleted("one\nab\na long l|ine"))
        assertEquals("|one", deleted("one\n|"))
        assertEquals("|", deleted("on|e"))
        assertNull(deleted("|"))
    }

    @Test fun theTextKeepsItsKindOfLineBreak() {
        assertEquals("one\r\non|e\r\ntwo", duplicated("on|e\r\ntwo"))
        assertEquals("one\r\ntwo\r\ntw|o", duplicated("one\r\ntw|o"))
        assertEquals("one\r\n|one\r\n|two", duplicated("|one\r\n|two"))
        assertEquals("tw|o", deleted("on|e\r\ntwo"))
        assertEquals("on|e", deleted("one\r\ntw|o"))
        assertEquals("one\ron|e\rtwo", duplicated("on|e\rtwo"))
    }

    /** The editor makes one undo of an insertion and what is typed right behind it. */
    @Test fun aDuplicateReplacesSomethingUnlessThereIsNothing() {
        for (marked in listOf("one|", "one\ntwo|", "one|\ntwo", "|\ntwo", "one\n|")) {
            val at = marked.indexOf('|')
            val edit = editLines(marked.replace("|", ""), at, at, LineCommand.Duplicate)!!
            assertTrue(marked, edit.end > edit.start)
        }
    }
}
