package com.notebookplush

import io.github.rosemoe.sora.util.IntPair
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.regex.PatternSyntaxException

class RegexSearchTest {
    private fun RegexSearch.places(text: String): List<Pair<Int, Int>> =
        findIn(text)!!.let { found -> List(found.size()) { IntPair.getFirst(found.get(it)) to IntPair.getSecond(found.get(it)) } }

    private fun RegexSearch.found(text: String): List<String> = places(text).map { (start, end) -> text.substring(start, end) }

    /** Replaces the matches one by one from the last, which is to come to the same as all at once. */
    private fun assertReplaced(expected: String, text: String, pattern: String, replacement: String) {
        val search = RegexSearch(pattern)
        assertEquals(expected, search.replaceAllIn(text, replacement))
        val oneByOne = search.places(text).foldRight(text) { (start, end), sofar ->
            sofar.replaceRange(start, end, search.replacementAt(text, start, end, replacement)!!)
        }
        assertEquals(expected, oneByOne)
    }

    @Test fun matchesAreFoundOnEveryLine() {
        assertEquals(listOf("12", "3", "456"), RegexSearch("\\d+").found("a12b3\n\n456"))
        assertEquals(listOf(1 to 3, 4 to 5, 7 to 10), RegexSearch("\\d+").places("a12b3\n\n456"))
        assertEquals(listOf("a", "c"), RegexSearch("^\\w").found("a b\nc d"))
        assertEquals(listOf("b", "d"), RegexSearch("\\w$").found("a b\r\nc d"))
    }

    @Test fun aSelectionBecomesThePatternThatFindsIt() {
        for (selected in listOf("a.b", "f(x)[0]", "one\ntwo.", "\n", "\\n")) {
            assertEquals(listOf(selected), RegexSearch(RegexSearch.patternFor(selected)).found("- $selected -"))
        }
        assertEquals(listOf("one\r\ntwo"), RegexSearch(RegexSearch.patternFor("one\r\ntwo")).found("one\r\ntwo"))
    }

    @Test fun wholeWordsAreToldFromPartsOfThem() {
        fun whole(text: String, part: String) = text.indexOf(part).let { RegexSearch.isWholeWords(text, it, it + part.length) }
        assertTrue(whole("a cat sat", "cat"))
        assertTrue(whole("a cat sat", "cat sat"))
        assertTrue(whole("one\ntwo\nthree", "two\n"))
        assertTrue(!whole("a cat sat", "ca"))
        assertTrue(!whole("a cat sat", "at"))
        assertTrue(!whole("f(x) y", "f(x)"))
        assertTrue(!whole("snake_case", "snake"))
    }

    @Test fun aMatchStaysWithinItsLine() {
        assertEquals(listOf(" 1", " 2"), RegexSearch("(?<=:)[^,]*").found("\"a\": 1,\n\"b\": 2\n"))
        assertEquals(listOf("  ", " "), RegexSearch("\\s+").found("a  \n b"))
    }

    @Test fun aPatternWithLineBreaksGoesAcrossThem() {
        assertEquals(listOf("1,\n2"), RegexSearch("1,\\n2").found("1,\n2"))
        assertEquals(listOf("<a\nb>"), RegexSearch("<[\\s\\S]*?>").found("x <a\nb> >"))
        assertEquals(listOf("<a\nb>"), RegexSearch("(?s)<.*?>").found("x <a\nb> >"))
        assertEquals(listOf("\n\n"), RegexSearch("\\n{2,}").found("a\n\nb\nc"))
    }

    @Test fun everyKindOfLineBreakIsOne() {
        val text = "a,\r\nb,\r\n\r\nc,\rd"
        assertEquals(listOf(",\r\n", ",\r\n", ",\r"), RegexSearch(",\\n").found(text))
        assertEquals(listOf("\r\n\r\n"), RegexSearch("\\n\\n").found(text))
        assertEquals(listOf("b", "d"), RegexSearch("(?<=\\n)[bd]").found(text))
        assertEquals(listOf(4 to 5), RegexSearch("b(?=,\\n)").places(text))
    }

    @Test fun matchesOfNothingAreLeftOut() {
        assertEquals(listOf("xx", "x"), RegexSearch("x*").found("axxbx"))
        assertEquals(emptyList<String>(), RegexSearch("^|$|\\b").found("one two\n\nthree"))
        assertEquals(emptyList<String>(), RegexSearch("x*\\n?").found(""))
    }

    @Test fun theOtherOptionsApplyToo() {
        assertEquals(listOf("Ab", "aB", "Ä"), RegexSearch("ab|ä").found("Ab aB Ä"))
        assertEquals(listOf("ab"), RegexSearch("ab|ä", matchCase = true).found("Ab aB Ä ab"))
        assertEquals(listOf("cat", "dog"), RegexSearch("cat|dog", wholeWord = true).found("cat cats dog bulldog"))
    }

    @Test fun whatIsNoExpressionIsRefused() {
        for (pattern in listOf("(", "[a", "a)(b", "*", "x\\"))
            for (wholeWord in listOf(false, true)) assertThrows(pattern, PatternSyntaxException::class.java) { RegexSearch(pattern, wholeWord = wholeWord) }
    }

    @Test fun aReplacementUsesWhatTheBracketsFound() {
        assertReplaced("b=a, d=c", "a=b, c=d", "(\\w)=(\\w)", "$2=$1")
        assertReplaced("[a1][b2]", "a1b2", "[a-z]\\d", "[$&]")
        assertReplaced("[a1][b2]", "a1b2", "[a-z]\\d", "[$0]")
        // The second did not take part, and there is no third.
        assertReplaced("<a||$3>", "a", "(a)|(b)", "<$1|$2|$3>")
        assertReplaced("a2", "a", "(a)", "$12")
        assertReplaced("l", "abcdefghijkl", "(a)(b)(c)(d)(e)(f)(g)(h)(i)(j)(k)(l)", "$12")
    }

    @Test fun aReplacementMayHaveLineBreaksAndTabs() {
        assertReplaced("a\nb\tc", "a;b;c".replaceFirst(";", "\n"), ";", "\\t")
        assertReplaced("a,\nb,\n", "a,b,", ",", ",\\n")
        assertReplaced("x\r\na,\r\nb", "x\r\na,b", ",", ",\\n")
        assertReplaced("a b\r\nc", "a\r\nb\r\nc", "a\\nb", "a b")
        assertReplaced("(\r\n)b", "\r\nb", "(\\n)", "($1)")
    }

    @Test fun whatMeansNothingInAReplacementStaysAsItIs() {
        assertReplaced("$ \\d \\ $", "x", "x", "$$ \\d \\\\ $")
        assertReplaced("\\", "x", "x", "\\")
        assertReplaced("\\n", "x", "x", "\\\\n")
        assertReplaced("", "x", "x", "")
    }

    @Test fun whatIsAroundAMatchCountsWhenReplacingToo() {
        assertReplaced("a: 0, b: 2", "a: 1, b: 2", "(?<=a: )\\d", "0")
        assertReplaced("x1\ny2", "1\ny2", "^(?=\\d)(\\d)", "x$1")
        assertNull(RegexSearch("a").replacementAt("ba", 0, 1, "c"))
        assertNull(RegexSearch("a+").replacementAt("aaa", 1, 3, "c"))
    }

    @Test fun aSelectionBecomesAPatternForJustThat() {
        for (text in listOf("f(x) = [1, 2].*", "a\\b|c^\$d?", "{\"a\": 1}", "tab\there"))
            assertEquals(listOf(text), RegexSearch(RegexSearch.patternFor(text), matchCase = true).found("- $text -"))
    }

    @Test fun anExpressionTooDeepForTheTextFailsQuietly() {
        val text = "ab".repeat(200_000)
        val search = RegexSearch("(a|b)*c")
        assertNull(search.findIn(text))
        assertNull(search.replaceAllIn(text, "x"))
        assertNull(search.replacementAt(text, 0, 1, "x"))
    }

    @Test fun aSearchEndsWhenItIsNoLongerWanted() {
        var asked = 0
        val found = RegexSearch("a").findIn("a\n".repeat(1000)) { asked++ < 10 }!!
        assertTrue("${found.size()}", found.size() in 1..10)
    }

    @Test fun aLongFileIsSearched() {
        val text = List(200_000) { "{\"id\": $it}," }.joinToString("\r\n")
        assertEquals(200_000, RegexSearch("\\d+(?=\\})").findIn(text)!!.size())
        assertEquals(199_999, RegexSearch(",\\n").findIn(text)!!.size())
    }
}
