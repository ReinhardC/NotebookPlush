package com.notebookplush.model

/** What [formatJson] makes of a text. */
sealed interface JsonFormat {
    /** The [text] with its new spacing, in which a caret goes to [caret] to be at the character it was at. */
    data class Formatted(val text: String, val caret: Int) : JsonFormat

    /** The text is not JSON. The [problem], a sentence without its capital and full stop, is at [offset]. */
    data class Broken(val offset: Int, val problem: String) : JsonFormat
}

/**
 * Puts each item of the JSON in [text] on a line of its own, [indent] spaces further in than what
 * it is part of. Only the spacing between the items changes: numbers, texts, keys that occur twice
 * and the order of it all stay as they were typed, and so do the kind of line break and whether
 * the text ends with one.
 */
fun formatJson(text: String, indent: Int, caret: Int = 0): JsonFormat = JsonFormatter(text, indent, caret).format()

private class JsonFormatter(private val text: String, private val indent: Int, private val caret: Int) {
    private enum class Wanted { Value, FirstValue, Key, FirstKey, Colon, CommaOrEnd, Nothing }

    private val out = StringBuilder(text.length + text.length / 2)
    private val lineBreak = if (text.indexOf('\n').let { it > 0 && text[it - 1] == '\r' }) "\r\n" else "\n"
    /** Where the brackets are that are still open, the innermost last. */
    private val open = ArrayList<Int>()
    private var movedCaret = -1
    /** What [stringEnd] found wrong. */
    private var brokenString: JsonFormat.Broken? = null

    fun format(): JsonFormat {
        var wanted = Wanted.Value
        var comma = -1
        var at = 0
        while (true) {
            while (at < text.length && text[at] in Spacing) at++
            if (at == text.length) break
            val char = text[at]
            val end = when {
                char == '"' -> stringEnd(at)
                char in Marks -> at + 1
                text.startsWith("//", at) || text.startsWith("/*", at) -> return JsonFormat.Broken(at, "JSON has no comments")
                else -> (at + 1 until text.length).firstOrNull { text[it] in Spacing || text[it] in Marks || text[it] == '"' } ?: text.length
            }
            brokenString?.let { return it }
            when (wanted) {
                Wanted.Nothing -> return JsonFormat.Broken(at, "the JSON has already ended before this")
                Wanted.Colon -> {
                    if (char != ':') return JsonFormat.Broken(at, "a colon is missing before this")
                    put(at, end)
                    out.append(' ')
                    wanted = Wanted.Value
                }
                Wanted.CommaOrEnd -> when (char) {
                    ',' -> {
                        put(at, end)
                        comma = at
                        wanted = if (text[open.last()] == '{') Wanted.Key else Wanted.Value
                    }
                    '}', ']' -> {
                        if (char != closing(open.last())) return JsonFormat.Broken(at, "this should be a ${closing(open.last())}")
                        open.removeAt(open.lastIndex)
                        breakLine()
                        put(at, end)
                        wanted = afterValue()
                    }
                    ':' -> return JsonFormat.Broken(at, "a colon does not belong here")
                    else -> return JsonFormat.Broken(at, "a comma is missing before this")
                }
                Wanted.Key, Wanted.FirstKey -> when {
                    char == '}' && wanted == Wanted.FirstKey -> {
                        open.removeAt(open.lastIndex)
                        put(at, end)
                        wanted = afterValue()
                    }
                    char == '}' -> return JsonFormat.Broken(comma, "this comma has nothing after it")
                    char == '"' -> {
                        breakLine()
                        put(at, end)
                        wanted = Wanted.Colon
                    }
                    char in Marks -> return JsonFormat.Broken(at, "a key is missing before this")
                    else -> return JsonFormat.Broken(at, "a key must be in double quotes")
                }
                Wanted.Value, Wanted.FirstValue -> {
                    val inList = open.isNotEmpty() && text[open.last()] == '['
                    when {
                        char == ']' && wanted == Wanted.FirstValue -> {
                            open.removeAt(open.lastIndex)
                            put(at, end)
                            wanted = afterValue()
                        }
                        char == ']' && inList -> return JsonFormat.Broken(comma, "this comma has nothing after it")
                        char == '{' || char == '[' -> {
                            // Deeper than any real file, and the indents alone would fill the memory.
                            if (open.size == DeepestNesting) return JsonFormat.Broken(at, "this is nested too deep")
                            if (inList) breakLine()
                            put(at, end)
                            open.add(at)
                            wanted = if (char == '{') Wanted.FirstKey else Wanted.FirstValue
                        }
                        char in Marks -> return JsonFormat.Broken(at, "a value is missing before this")
                        char == '\'' -> return JsonFormat.Broken(at, "a text must be in double quotes")
                        char != '"' && !isWord(at, end) ->
                            return JsonFormat.Broken(at, "\u201c${text.substring(at, minOf(end, at + LongestQuote))}\u201d is not a JSON value")
                        else -> {
                            if (inList) breakLine()
                            put(at, end)
                            wanted = afterValue()
                        }
                    }
                }
            }
            at = end
        }
        if (open.isNotEmpty()) return JsonFormat.Broken(open.last(), "this ${text[open.last()]} is never closed")
        if (wanted != Wanted.Nothing) return JsonFormat.Broken(0, "there is no JSON in it")
        if (movedCaret < 0) movedCaret = out.length
        if (text.takeLastWhile { it in Spacing }.contains('\n')) out.append(lineBreak)
        return JsonFormat.Formatted(out.toString(), movedCaret)
    }

    private fun afterValue() = if (open.isEmpty()) Wanted.Nothing else Wanted.CommaOrEnd

    private fun closing(bracket: Int) = if (text[bracket] == '{') '}' else ']'

    private fun breakLine() {
        out.append(lineBreak)
        repeat(open.size * indent) { out.append(' ') }
    }

    /**
     * Takes over the characters [start] until [end], and the caret if it is at them or in the spacing
     * before them. Behind a value it stays there; behind a bracket or a comma it goes with what follows.
     */
    private fun put(start: Int, end: Int) {
        if (movedCaret < 0 && (caret < end || caret == end && text[start] !in Marks)) movedCaret = out.length + (caret - start).coerceAtLeast(0)
        out.append(text, start, end)
    }

    private fun isWord(start: Int, end: Int): Boolean =
        text.substring(start, end).let { it == "true" || it == "false" || it == "null" || Number.matches(it) }

    /** Where the string that begins at [start] ends. One that is not right has no end, and is [brokenString]. */
    private fun stringEnd(start: Int): Int {
        fun broken(at: Int, problem: String): Int {
            brokenString = JsonFormat.Broken(at, problem)
            return start
        }
        var at = start + 1
        while (at < text.length) {
            val char = text[at]
            when {
                char == '"' -> return at + 1
                char == '\n' || char == '\r' -> break
                char < ' ' -> return broken(at, if (char == '\t') "a tab in a text is written \\t" else "this character must be escaped")
                char == '\\' -> {
                    val escaped = text.getOrNull(at + 1)
                    val hex = if (escaped == 'u') 4 else 0
                    if (escaped == null || escaped == '\n' || escaped == '\r') break
                    if (escaped != 'u' && escaped !in "\"\\/bfnrt") return broken(at, "JSON has no \\$escaped; a backslash is written \\\\")
                    if ((1..hex).any { text.getOrNull(at + 1 + it)?.isHexDigit() != true }) return broken(at, "\\u takes four hex digits")
                    at += 2 + hex
                }
                else -> at++
            }
        }
        return broken(start, "the closing quote is missing")
    }

    private fun Char.isHexDigit() = this in '0'..'9' || this in 'a'..'f' || this in 'A'..'F'

    private companion object {
        const val Spacing = " \t\r\n"
        const val Marks = "{}[]:,"
        const val DeepestNesting = 500
        const val LongestQuote = 20
        val Number = Regex("-?(0|[1-9][0-9]*)(\\.[0-9]+)?([eE][+-]?[0-9]+)?")
    }
}
