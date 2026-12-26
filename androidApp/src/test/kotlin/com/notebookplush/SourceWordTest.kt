package com.notebookplush

import com.notebookplush.model.SourceMark
import com.notebookplush.model.SourceWord
import com.notebookplush.model.codeMarks
import com.notebookplush.model.sourceWord
import com.notebookplush.model.symbolsAt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SourceWordTest {
    /** The part of [source] shown as the [nth] [word] of [shown]. */
    private fun found(source: String, shown: String, marks: List<SourceMark>, word: String, nth: Int = 1): SourceWord? {
        var at = -1
        repeat(nth) { at = shown.indexOf(word, at + 1) }
        return sourceWord(source, shown, marks, at, at + word.length)
    }

    @Test fun ofEqualWordsTheOneHeldIsFound() {
        val source = "# Tea\n\ntea and tea"
        val marks = listOf(SourceMark(0, 7))
        assertEquals(SourceWord(7, "tea"), found(source, "tea and tea", marks, "tea"))
        assertEquals(SourceWord(15, "tea"), found(source, "tea and tea", marks, "tea", nth = 2))
    }

    @Test fun formattingAroundAWordIsLeftOutAndInsideItIsKept() {
        val source = "a **bold** un**likely** end"
        val shown = "a bold unlikely end"
        // The mark of the whole bold text comes with that of its asterisks and that of its words.
        val marks = listOf(SourceMark(0, 0), SourceMark(2, 2), SourceMark(2, 3), SourceMark(2, 4), SourceMark(6, 8),
            SourceMark(6, 10), SourceMark(9, 13), SourceMark(9, 15), SourceMark(15, 21), SourceMark(15, 23))
        assertEquals(SourceWord(4, "bold"), found(source, shown, marks, "bold"))
        assertEquals(SourceWord(11, "un**likely"), found(source, shown, marks, "unlikely"))
        assertEquals(SourceWord(24, "end"), found(source, shown, marks, "end"))
    }

    @Test fun wordsAfterABackslashAreFoundWhereTheyAre() {
        val source = """5 \* 3 is \*fifteen\* or snake\_case"""
        val shown = "5 * 3 is *fifteen* or snake_case"
        val marks = listOf(SourceMark(0, 0))
        assertEquals(SourceWord(12, "fifteen"), found(source, shown, marks, "fifteen"))
        assertEquals(SourceWord(25, """snake\_case"""), found(source, shown, marks, "snake_case"))
    }

    @Test fun whatTheSourceDoesNotHaveIsNotFound() {
        val source = "![a cat](cat.png) sits"
        // The renderer puts the address in the picture's place.
        val marks = listOf(SourceMark(0, 0), SourceMark(7, 17))
        assertNull(found(source, "cat.png sits", marks, "cat"))
        assertEquals(SourceWord(18, "sits"), found(source, "cat.png sits", marks, "sits"))
        assertNull(sourceWord(source, "cat.png sits", emptyList(), 0, 3))
        assertNull(sourceWord(source, "cat.png sits", marks, 3, 3))
        assertNull(sourceWord(source, "cat.png sits", marks, 8, 20))
    }

    @Test fun codeIsFoundThroughTheIndentationItIsShownWithout() {
        val source = "Text\n\n    if (x) {\n\n        run(x)\n    }\n\nend"
        val code = "if (x) {\n\n    run(x)\n}"
        val marks = codeMarks(source, 6, source.indexOf("\n\nend"), code)
        assertEquals(listOf(SourceMark(0, 10), SourceMark(9, 19), SourceMark(10, 24), SourceMark(21, 39)), marks)
        assertEquals(SourceWord(28, "run"), found(source, code, marks, "run"))
        assertEquals(SourceWord(32, "x"), found(source, code, marks, "x", nth = 2))
    }

    @Test fun equalLinesOfCodeAreToldApartAndBackslashesInCodeAreText() {
        val source = "```\r\nsay \\\\n one\r\nsay \\\\n one\r\n```"
        val code = "say \\\\n one\nsay \\\\n one"
        val marks = codeMarks(source, source.indexOf("say"), source.length, code)
        assertEquals(SourceWord(5, "say"), found(source, code, marks, "say"))
        assertEquals(SourceWord(source.lastIndexOf("say"), "say"), found(source, code, marks, "say", nth = 2))
        assertEquals(SourceWord(source.lastIndexOf("one"), "one"), found(source, code, marks, "one", nth = 2))
    }

    @Test fun aWordIsOnlyInASourceThatHasItInItsPlace() {
        val word = SourceWord(4, "word")
        assertEquals(8, word.end)
        assertTrue(word.isIn("the word"))
        assertFalse(word.isIn("a new word"))
        assertFalse(word.isIn("the wor"))
        assertFalse(word.isIn(""))
    }

    @Test fun aSymbolIsTakenWithTheOnesNextToIt() {
        assertEquals(0..0, symbolsAt("●", 0))
        assertEquals(2..2, symbolsAt("x ○ y", 2))
        for (index in 0..4) assertEquals(0..4, symbolsAt("●●●○○", index))
        // A letter ends them, and an emoji of several characters stays in one piece.
        assertEquals(3..3, symbolsAt("tea●2", 3))
        assertEquals(1..4, symbolsAt("a\uD83D\uDC4D\uD83C\uDFFDb", 2))
        for (index in listOf(-1, 0, 2, 3, 9)) assertNull(symbolsAt("a● 1", index))
    }
}
