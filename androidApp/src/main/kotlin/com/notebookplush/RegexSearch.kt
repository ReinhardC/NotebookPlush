package com.notebookplush

import io.github.rosemoe.sora.util.IntPair
import io.github.rosemoe.sora.util.LongArrayList
import java.util.regex.Matcher
import java.util.regex.Pattern

/**
 * A search by regular expression. Making one throws a [java.util.regex.PatternSyntaxException] when the
 * [pattern] is not an expression, as it often is not while it is being typed.
 *
 * A match stays within its line, unless the pattern asks for line breaks, as `\n` and `[\s\S]` do. So
 * `[^,]*` does not run on through the file, and an expression that takes long only does so on a long line.
 * Every kind of line break is a `\n` to the pattern. Matches without a character in them are left out.
 */
internal class RegexSearch(val pattern: String, matchCase: Boolean = false, wholeWord: Boolean = false) {
    private val regex: Pattern
    private val acrossLines = AsksForLineBreaks.containsMatchIn(pattern)

    init {
        val flags = Pattern.MULTILINE or if (matchCase) 0 else Pattern.CASE_INSENSITIVE or Pattern.UNICODE_CASE
        // Always on its own first: a)(b is no expression, but would be one inside the brackets for whole words.
        val typed = Pattern.compile(pattern, flags)
        regex = if (wholeWord) Pattern.compile("\\b(?:$pattern)\\b", flags) else typed
    }

    /**
     * Where the matches in [text] begin and end, in pairs as the editor keeps them, or null when the text is
     * too much for the expression. It ends early once [goOn] says no, though not in the middle of a match.
     */
    fun findIn(text: String, goOn: () -> Boolean = { true }): LongArrayList? {
        val found = LongArrayList()
        return found.takeIf { completes { eachMatch(text, goOn) { _, start, end -> found.add(IntPair.pack(start, end)) } } }
    }

    /**
     * What takes the place of the match from [start] to [end] in [text], or null when there is none. In a
     * [replacement], `$1` to `$99` stand for what the brackets of the pattern found, `$0` or `$&` for the whole
     * match, `$$` for a dollar sign, `\n` for a line break, `\t` for a tab, and `\\` for a backslash.
     */
    fun replacementAt(text: String, start: Int, end: Int, replacement: String): String? {
        // What is on other lines makes no difference to a match within one.
        val from = if (acrossLines) 0 else text.lastIndexOfAny(LineBreaks, start - 1) + 1
        val to = if (acrossLines) text.length else lineEnd(text, start)
        var result: String? = null
        completes {
            eachMatch(text.substring(from, to), { result == null }) { match, matchStart, matchEnd ->
                if (from + matchStart == start && from + matchEnd == end) result = expand(match, replacement, lineBreakOf(text))
            }
        }
        return result
    }

    /** The [text] with every match replaced, or null when it is too much for the expression. */
    fun replaceAllIn(text: String, replacement: String): String? {
        val out = StringBuilder(text.length)
        val lineBreak = lineBreakOf(text)
        var copied = 0
        val complete = completes {
            eachMatch(text, { true }) { match, start, end ->
                out.append(text, copied, start).append(expand(match, replacement, lineBreak))
                copied = end
            }
        }
        return if (complete) out.append(text, copied, text.length).toString() else null
    }

    private fun eachMatch(text: String, goOn: () -> Boolean, onMatch: (Matcher, start: Int, end: Int) -> Unit) {
        if (acrossLines) {
            val plain = PlainBreaks(text)
            val matcher = regex.matcher(plain.text)
            while (goOn() && matcher.find()) {
                if (matcher.end() > matcher.start()) onMatch(matcher, plain.original(matcher.start()), plain.original(matcher.end()))
            }
            return
        }
        val matcher = regex.matcher("")
        var start = 0
        while (start < text.length && goOn()) {
            val end = lineEnd(text, start)
            // Between the two halves of a Windows line break is an empty line too, with as little to find in it.
            if (end > start) {
                matcher.reset(text.substring(start, end))
                while (goOn() && matcher.find()) {
                    if (matcher.end() > matcher.start()) onMatch(matcher, start + matcher.start(), start + matcher.end())
                }
            }
            start = end + 1
        }
    }

    private fun expand(match: Matcher, replacement: String, lineBreak: String): String {
        val out = StringBuilder()
        var at = 0
        while (at < replacement.length) {
            val char = replacement[at]
            val next = replacement.getOrNull(at + 1)
            var length = 2
            val meant = when {
                char == '\\' && next == 'n' -> "\n"
                char == '\\' && next == 't' -> "\t"
                char == '\\' && next == '\\' -> "\\"
                char == '$' && next == '$' -> "$"
                char == '$' && next == '&' -> match.group()
                char == '$' && next in '0'..'9' -> {
                    // $12 is the twelfth, or without so many the first with a 2 behind it.
                    val group = replacement.substring(at + 1).takeWhile { it in '0'..'9' }.take(2)
                    listOf(group, group.take(1)).firstOrNull { it.toInt() <= match.groupCount() }?.let {
                        length = 1 + it.length
                        match.group(it.toInt()).orEmpty()
                    }
                }
                else -> null
            }
            // Anything else stands for itself.
            if (meant == null) out.append(char) else out.append(meant)
            at += if (meant == null) 1 else length
        }
        return if (lineBreak == "\n") out.toString() else out.toString().replace("\n", lineBreak)
    }

    /** A [source] with `\n` for every line break, and the way back from places in it to the source's. */
    private class PlainBreaks(source: String) {
        val text: String
        /** Where in the [text] the breaks are that were `\r\n`. */
        private val shortened: IntArray

        init {
            if ('\r' !in source) {
                text = source
                shortened = IntArray(0)
            } else {
                val places = ArrayList<Int>()
                text = buildString(source.length) {
                    source.forEachIndexed { at, char ->
                        if (char != '\r') append(char)
                        else if (source.getOrNull(at + 1) == '\n') places.add(length)
                        else append('\n')
                    }
                }
                shortened = places.toIntArray()
            }
        }

        fun original(at: Int): Int {
            val found = shortened.binarySearch(at)
            return at + if (found < 0) -found - 1 else found
        }
    }

    companion object {
        private val LineBreaks = charArrayOf('\n', '\r')
        /** Also finds a backslash with an n behind it, which does no harm. */
        private val AsksForLineBreaks = Regex("""\\[nrR]|\\s\\S|\\S\\s|\(\?\w*s""")
        private const val Special = "\\^$.|?*+()[]{}"

        private val AnyLineBreak = Regex("\r\n|\r|\n")

        /** The pattern that finds just this [text], its line breaks included. */
        fun patternFor(text: String): String = buildString { for (char in text) { if (char in Special) append('\\'); append(char) } }
            .replace(AnyLineBreak) { "\\n" }

        /** Whether a search for whole words finds the part of [text] from [start] to [end]: words begin or end at both of its ends. */
        fun isWholeWords(text: CharSequence, start: Int, end: Int): Boolean {
            fun inWord(at: Int) = at in text.indices && (text[at].isLetterOrDigit() || text[at] == '_')
            return listOf(start, end).all { inWord(it - 1) != inWord(it) }
        }

        private fun lineEnd(text: String, start: Int): Int {
            var at = start
            while (at < text.length && text[at] != '\n' && text[at] != '\r') at++
            return at
        }

        private fun lineBreakOf(text: String) = if ("\r\n" in text) "\r\n" else "\n"

        /** Whether [work] got to its end. Some expressions go as deep as the text is long, for which there is not always room. */
        private inline fun completes(work: () -> Unit): Boolean = try {
            work()
            true
        } catch (_: StackOverflowError) {
            false
        } catch (_: OutOfMemoryError) {
            false
        } catch (_: RuntimeException) {
            false
        }
    }
}
