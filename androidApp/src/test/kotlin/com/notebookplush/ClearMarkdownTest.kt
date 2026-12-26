package com.notebookplush

import com.notebookplush.model.MarkdownFormat
import com.notebookplush.model.formatMarkdown
import org.junit.Assert.assertEquals
import org.junit.Test

class ClearMarkdownTest {
    private fun cleared(text: String, selected: String = text): Pair<String, String> {
        val start = text.indexOf(selected)
        val edit = formatMarkdown(text, start, start + selected.length, MarkdownFormat.Clear)
        val result = text.replaceRange(edit.start, edit.end, edit.replacement)
        return result to result.substring(edit.selectionStart, edit.selectionEnd)
    }

    @Test fun nestedFormattingAndSurroundingMarkersComeOffTogether() {
        assertEquals("a word z" to "word", cleared("a ***~~<u>word</u>~~*** z", "word"))
        assertEquals("one and two" to "one and two", cleared("**one** and *two*"))
        assertEquals("word" to "word", cleared("__word__"))
        assertEquals("a **two words** z" to "two", cleared("a **two words** z", "two"))
    }

    @Test fun blockMarkersComeOffOnlyTheTouchedLines() {
        assertEquals("Title\n- other" to "Title", cleared("# **Title**\n- other", "# **Title**"))
        assertEquals("one\ntwo" to "one\ntwo", cleared("> - [x] **one**\n> 2. *two*"))
        assertEquals("one\r\ntwo" to "one\r\ntwo", cleared("- one\r\n- two"))
    }

    @Test fun blockMarkersStayOnLinesThatAreNotSelectedAsAWhole() {
        assertEquals("- foo bar baz" to "bar", cleared("- foo **bar** baz", "bar"))
        assertEquals("- milk" to "milk", cleared("- **milk**", "milk"))
        assertEquals("# Title\n- other" to "Title", cleared("# **Title**\n- other", "Title"))
        assertEquals("> quoted words" to "words", cleared("> quoted *words*", "words"))
        assertEquals("- [ ] one two" to "one", cleared("- [ ] **one** two", "one"))
        assertEquals("> item" to "item", cleared("> - item", "- item"))
        // A caret takes the formats around it, and leaves the line what it is.
        assertEquals("- milk", "- **milk**".let { text ->
            formatMarkdown(text, 6, 6, MarkdownFormat.Clear).let { text.replaceRange(it.start, it.end, it.replacement) }
        })
    }

    @Test fun severalLinesCountFromTheirFirstWordToTheirLast() {
        assertEquals("one\ntwo\nthree" to "one\ntwo\nthree", cleared("- one\n- two\n- three", "one\n- two\n- three"))
        assertEquals("one\ntwo" to "one\ntwo", cleared("> - [x] one\n> - [ ] two", "one\n> - [ ] two"))
        assertEquals("- one more\ntwo\n- three more" to "more\ntwo\n- three",
            cleared("- one more\n- two\n- three more", "more\n- two\n- three"))
        assertEquals("one\n- two" to "one\n", cleared("- one\n- two", "- one\n"))
    }

    @Test fun headingsWithALineUnderThemBecomeText() {
        assertEquals("Title\n\ntext" to "Title\n\ntext", cleared("Title\n===\n\ntext"))
        assertEquals("Title\r\ntext" to "Title", cleared("Title\r\n---\r\ntext", "Title"))
        assertEquals("Quoted\ntext" to "Quoted\ntext", cleared("> Quoted\n> ===\n> text"))
        assertEquals("One bold title\n===" to "bold", cleared("One **bold** title\n===", "bold"))
        assertEquals("Title" to "Title", cleared("# Title #").let { (text, selected) -> text.trimEnd() to selected.trimEnd() })
    }

    @Test fun strikethroughOfOneTildeLosesNoLetters() {
        assertEquals("a word b" to "a word b", cleared("~~a~~ ~word~ b"))
        assertEquals("a b c" to "a b c", cleared("~~a ~b~ c~~"))
        assertEquals("approx ~5 to ~10 items" to "approx ~5 to ~10 items", cleared("approx ~5 to ~10 items"))
        // Whatever is struck through, only tildes may go.
        for (text in listOf("~~one ~two~~", "~~a~ ~b~~", "~~a~ b~", "~a~ ~~b~~ ~c~", "~~~a~~~ ~~b~~", "~~~~a~~~~", "~~x~ y ~z~~")) {
            assertEquals(text, text.replace("~", ""), cleared(text).first.replace("~", ""))
        }
    }

    @Test fun squareBracketsThatAreNoLinkStay() {
        for (text in listOf("arr[0] = x[i]", "grid[0][1]", "note[^1]", "see [1] and [2][]", "[ ] open")) assertEquals(text to text, cleared(text))
        assertEquals("arr[0]" to "arr[0]", cleared("**arr[0]**"))
        assertEquals("text and Ref\n\n[ref]: https://a.b" to "text and Ref", cleared("[text][ref] and [Ref]\n\n[ref]: https://a.b", "[text][ref] and [Ref]"))
    }

    @Test fun codeInAQuoteLosesTheQuoteMarksOfEveryLine() {
        assertEquals("one\ntwo\n" to "one\ntwo\n", cleared("> ```\n> one\n> two\n> ```"))
    }

    @Test(timeout = 20_000) fun aLargeFileIsClearedInStepWithItsSize() {
        val lines = 16_000
        val text = "- some **bold** and *it* `code` [l](u)\n".repeat(lines)
        assertEquals("some bold and it code l\n".repeat(lines), cleared(text).first)
    }

    @Test fun linksKeepTheirTextAndImagesKeepTheirDestination() {
        assertEquals("a label z" to "label", cleared("a [**label**](https://example.com/a_(b)) z", "**label**"))
        assertEquals("![photo](image.png)" to "![photo](image.png)", cleared("![photo](image.png)"))
    }

    @Test fun literalPunctuationAndCodeContentsArePreserved() {
        for (text in listOf("a_b_c = 2 * 3", "\\*literal\\*", "<u>unpaired", "**unfinished")) {
            assertEquals(text to text, cleared(text))
        }
        assertEquals("**literal** <u>x</u>" to "**literal** <u>x</u>", cleared("`**literal** <u>x</u>`"))
        assertEquals("# literal\n**code**\n" to "# literal\n**code**\n", cleared("```kt\n# literal\n**code**\n```"))
    }
}
