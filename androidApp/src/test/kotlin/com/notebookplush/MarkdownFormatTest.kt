package com.notebookplush

import com.notebookplush.model.MarkdownFormat
import com.notebookplush.model.MarkdownFormat.Bold
import com.notebookplush.model.MarkdownFormat.BulletList
import com.notebookplush.model.MarkdownFormat.Code
import com.notebookplush.model.MarkdownFormat.Heading1
import com.notebookplush.model.MarkdownFormat.Heading2
import com.notebookplush.model.MarkdownFormat.Italic
import com.notebookplush.model.MarkdownFormat.Link
import com.notebookplush.model.MarkdownFormat.NumberedList
import com.notebookplush.model.MarkdownFormat.Quote
import com.notebookplush.model.MarkdownFormat.Strikethrough
import com.notebookplush.model.MarkdownFormat.TaskList
import com.notebookplush.model.MarkdownFormat.Underline
import com.notebookplush.model.formatMarkdown
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Texts are written with the selection marked: `[` and `]` around it, or `|` for a caret. The
 * marks are not part of the text, so a text that needs a bracket of its own uses `«` and `»`.
 */
class MarkdownFormatTest {
    private fun apply(marked: String, format: MarkdownFormat, open: Char = '[', close: Char = ']'): String {
        val caret = marked.indexOf('|')
        val start = if (caret >= 0) caret else marked.indexOf(open)
        val end = if (caret >= 0) caret else marked.indexOf(close) - 1
        val text = if (caret >= 0) marked.removeRange(caret, caret + 1) else marked.replaceFirst(open.toString(), "").replaceFirst(close.toString(), "")
        val edit = formatMarkdown(text, start, end, format)
        val result = text.replaceRange(edit.start, edit.end, edit.replacement)
        return if (edit.selectionStart == edit.selectionEnd) StringBuilder(result).insert(edit.selectionStart, '|').toString()
            else StringBuilder(result).insert(edit.selectionEnd, close).insert(edit.selectionStart, open).toString()
    }

    @Test fun anInlineFormatGoesAroundTheSelectionAndComesOffAgain() {
        assertEquals("a **[bold]** word", apply("a [bold] word", Bold))
        assertEquals("a [bold] word", apply("a **[bold]** word", Bold))
        assertEquals("a [bold] word", apply("a [**bold**] word", Bold))
        assertEquals("a *[slanted]* word", apply("a [slanted] word", Italic))
        assertEquals("a <u>[lined]</u> word", apply("a [lined] word", Underline))
        assertEquals("a [lined] word", apply("a <u>[lined]</u> word", Underline))
        assertEquals("a ~~[gone]~~ word", apply("a [gone] word", Strikethrough))
        assertEquals("a `[name]` word", apply("a [name] word", Code))
        assertEquals("a [name] word", apply("a `[name]` word", Code))
    }

    @Test fun boldAndItalicAreToldApartByTheirAsterisks() {
        // Bold text is not italic, so italic goes on rather than taking one of bold's asterisks.
        assertEquals("***[both]***", apply("**[both]**", Italic))
        assertEquals("**[both]**", apply("***[both]***", Italic))
        assertEquals("*[both]*", apply("***[both]***", Bold))
        assertEquals("***[both]***", apply("*[both]*", Bold))
        assertEquals("[*both*]", apply("[***both***]", Bold))
    }

    @Test fun markersHugTheWordsAndEachLineGetsItsOwn() {
        assertEquals("a[ **bold** ]word", apply("a[ bold ]word", Bold))
        // Emphasis does not run across lines, so each line's words get their own pair.
        assertEquals("**[one**\n\n**two]**", apply("[one\n\ntwo]", Bold))
        assertEquals("[one\n\ntwo]", apply("**[one**\n\n**two]**", Bold))
        // Only what is not bold yet is made bold.
        assertEquals("**[one**\n**two]**", apply("**[one**\ntwo]", Bold))
    }

    @Test fun aCaretStandsForItsWordOrGetsAnEmptyPair() {
        assertEquals("a **bo|ld** word", apply("a bo|ld word", Bold))
        assertEquals("a bo|ld word", apply("a **bo|ld** word", Bold))
        assertEquals("word **|**", apply("word |", Bold))
        assertEquals("word |", apply("word **|**", Bold))
        assertEquals("<u>|</u>", apply("|", Underline))
        assertEquals("|", apply("<u>|</u>", Underline))
        assertEquals("end*|*", apply("end|", Italic))
    }

    @Test fun codeOverSeveralLinesIsAFencedBlock() {
        assertEquals("before\n```\n[one\ntwo]\n```\nafter", apply("before\n[one\ntwo]\nafter", Code))
        assertEquals("before\n[one\ntwo]\nafter", apply("before\n```\n[one\ntwo]\n```\nafter", Code))
        // Whole lines are fenced, wherever in them the selection starts and ends.
        assertEquals("```\n[first line\nsecond line]\n```", apply("fir[st line\nsecond] line", Code))
    }

    @Test fun aLinkLeavesTheMissingHalfSelected() {
        assertEquals("see «the docs»(‹url›)", apply("see ‹the docs›", Link, '‹', '›').replace("[", "«").replace("]", "»"))
        assertEquals("«‹text›»(https://example.com/a)", apply("‹https://example.com/a›", Link, '‹', '›').replace("[", "«").replace("]", "»"))
        assertEquals("«‹text›»(url)", apply("‹›", Link, '‹', '›').replace("[", "«").replace("]", "»"))
    }

    @Test fun aHeadingMarksTheLineAndReplacesAnotherLevelOrAListMarker() {
        assertEquals("## Ti|tle", apply("Ti|tle", Heading2))
        assertEquals("Ti|tle", apply("## Ti|tle", Heading2))
        assertEquals("# Ti|tle", apply("### Ti|tle", Heading1))
        assertEquals("# it|em", apply("- it|em", Heading1))
        assertEquals("## |", apply("|", Heading2))
        assertEquals("first\n## [second]\nthird", apply("first\n[second]\nthird", Heading2))
        assertEquals("#tag|", apply("## #tag|", Heading2))
    }

    @Test fun listsMarkEveryLineWithSomethingOnIt() {
        assertEquals("- [one\n- two]", apply("[one\ntwo]", BulletList))
        assertEquals("[one\ntwo]", apply("- [one\n- two]", BulletList))
        assertEquals("1. [one\n\n2. two\n3. three]", apply("[one\n\ntwo\nthree]", NumberedList))
        assertEquals("1. [one\n2. two]", apply("- [one\n- two]", NumberedList))
        assertEquals("  - [nested]", apply("  [nested]", BulletList))
        assertEquals("- |", apply("|", BulletList))
        // A line the selection only reaches the start of is left alone.
        assertEquals("- [one\n]two", apply("[one\n]two", BulletList))
    }

    @Test fun aTaskKeepsItsTickAndComesOffWithTheOthers() {
        assertEquals("- [x] «done\n- [ ] new»", apply("- [x] «done\nnew»", TaskList, '«', '»'))
        assertEquals("«done\nnew»", apply("- [x] «done\n- [ ] new»", TaskList, '«', '»'))
        assertEquals("- [ ] «one»", apply("- «one»", TaskList, '«', '»'))
        assertEquals("- «one»", apply("- [ ] «one»", BulletList, '«', '»'))
    }

    @Test fun aQuoteGoesAroundWhateverTheLinesAre() {
        assertEquals("> [one\n>\n> - two]", apply("[one\n\n- two]", Quote))
        assertEquals("[one\n\n- two]", apply("> [one\n>\n> - two]", Quote))
        assertEquals("de|ep", apply("> de|ep", Quote))
        // Only where every line is quoted does the quote come off; otherwise all get one more.
        assertEquals("> > [one\n> two]", apply("> [one\ntwo]", Quote))
        assertEquals("> ## [Title]", apply("> [Title]", Heading2))
        assertEquals("> |", apply("|", Quote))
    }

    @Test fun windowsLineEndingsStayAsTheyAre() {
        assertEquals("## [one]\r\ntwo", apply("[one]\r\ntwo", Heading2))
        assertEquals("**[one]**\r\ntwo", apply("[one]\r\ntwo", Bold))
    }
}
