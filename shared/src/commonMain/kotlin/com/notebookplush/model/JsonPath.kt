package com.notebookplush.model

/**
 * Where the [caret] is in the JSON of [text], as a path such as `users[3].address.city`. Null where
 * there is none to tell: outside of the JSON, and at its outermost brackets.
 *
 * A caret between two items goes with the one on its line: in the indent with the one that follows,
 * behind the comma at the line's end with the one before it. On a line without an item, such as an
 * empty one or a closing bracket's, the path is that of what the line is in.
 *
 * Only the text before the caret is read, and the name it is in or in front of, so a mistake further
 * down does not matter. The reading gets past mistakes and comments before it too.
 */
fun jsonPath(text: String, caret: Int): String? = JsonPathReader(text, caret.coerceIn(0, text.length)).path()

private class JsonPathReader(private val text: String, private val caret: Int) {
    private enum class Stage {
        /** Before the first item, or on a new line after one. */
        Between,
        /** The item has its name, but no value yet. */
        Named,
        /** The item's value is there, or is the bracket that is open inside this one. */
        Valued,
        /** On the item's line still, behind its comma. */
        Comma,
    }

    /** A bracket that is open, and the item in it that was read last. */
    private class Level(val isList: Boolean) {
        var stage = Stage.Between
        var index = -1
        var name: String? = null

        fun name(name: String) {
            this.name = name
            stage = Stage.Named
        }

        fun value() {
            if (isList) index++ else if (stage != Stage.Named) name = null
            stage = Stage.Valued
        }

        fun endLine() {
            if (stage == Stage.Valued || stage == Stage.Comma) stage = Stage.Between
        }
    }

    /** The innermost last. */
    private val open = ArrayList<Level>()

    fun path(): String? {
        val end = read()
        val inner = open.lastOrNull() ?: return null
        if (inner.stage == Stage.Between || inner.stage == Stage.Comma) {
            val next = nextOnLine(end)
            when {
                next < 0 || !inner.isList && text[next] in Marks -> if (inner.stage == Stage.Between) open.removeAt(open.lastIndex)
                inner.isList -> inner.value()
                else -> inner.name(nameAt(next))
            }
        }
        val path = StringBuilder()
        for (level in open) {
            val name = level.name
            when {
                level.isList -> path.append('[').append(level.index).append(']')
                name == null -> Unit
                isPlain(name) -> path.append(if (path.isEmpty()) "" else ".").append(name)
                // As it is in the file, where what needs a backslash has one.
                else -> path.append("[\"").append(name).append("\"]")
            }
        }
        return path.toString().ifEmpty { null }
    }

    /** Reads everything that begins before the caret, and returns where the last of it ends. */
    private fun read(): Int {
        var at = 0
        while (at < caret) {
            val level = open.lastOrNull()
            val end = endOf(at)
            when (text[at]) {
                ' ', '\t', ':' -> Unit
                '\n', '\r' -> level?.endLine()
                ',' -> if (level != null && level.stage != Stage.Between) level.stage = Stage.Comma
                '{', '[' -> {
                    level?.value()
                    open.add(Level(isList = text[at] == '['))
                }
                '}', ']' -> close(isList = text[at] == ']')
                else -> when {
                    level == null -> Unit
                    isComment(at) -> if ((at until end).any { text[it] in LineBreaks }) level.endLine()
                    level.isList || level.stage == Stage.Named -> level.value()
                    else -> level.name(nameAt(at))
                }
            }
            at = end
        }
        return at
    }

    /** Closes the innermost list or object, with whatever in it was never closed. */
    private fun close(isList: Boolean) {
        val closed = open.indexOfLast { it.isList == isList }
        if (closed >= 0) open.subList(closed, open.size).clear()
    }

    /** Where an item begins between [start] and the end of its line, or -1. */
    private fun nextOnLine(start: Int): Int {
        var at = start
        while (at < text.length && (text[at] == ' ' || text[at] == '\t' || isComment(at))) at = endOf(at)
        return if (at == text.length || text[at] in LineBreaks || text[at] in "}],:") -1 else at
    }

    /** Where the bracket, text, word, comment, or character of spacing ends that begins at [start]. */
    private fun endOf(start: Int): Int = when {
        text[start] == '"' -> closingQuote(start).let { if (text.getOrNull(it) == '"') it + 1 else it }
        text[start] in Marks || text[start] in Spacing -> start + 1
        text.startsWith("//", start) -> indexOrEnd(text.indexOfAny(LineBreaks, start))
        text.startsWith("/*", start) -> text.indexOf("*/", start + 2).let { if (it < 0) text.length else it + 2 }
        else -> wordEnd(start)
    }

    private fun isComment(at: Int) = text.startsWith("//", at) || text.startsWith("/*", at)

    /** The name that begins at [start], without its quotes. */
    private fun nameAt(start: Int): String =
        if (text[start] == '"') text.substring(start + 1, closingQuote(start)) else text.substring(start, wordEnd(start))

    /** The quote that ends the text beginning at [start]. Without one, the text goes to the end of its line. */
    private fun closingQuote(start: Int): Int {
        var at = start + 1
        while (at < text.length && text[at] != '"' && text[at] !in LineBreaks) {
            at += if (text[at] == '\\' && at + 1 < text.length && text[at + 1] !in LineBreaks) 2 else 1
        }
        return at
    }

    private fun wordEnd(start: Int): Int {
        var at = start + 1
        while (at < text.length && text[at] !in Spacing && text[at] !in Marks && text[at] != '"' && text[at] != '/') at++
        return at
    }

    private fun indexOrEnd(index: Int) = if (index < 0) text.length else index

    /** Whether a [name] can follow a dot, as in JavaScript: `first_name` can, `first name`, `a.b`, and `1st` cannot. */
    private fun isPlain(name: String) =
        name.isNotEmpty() && !name[0].isDigit() && name.all { it.isLetterOrDigit() || it == '_' || it == '$' }

    private companion object {
        const val Spacing = " \t\r\n"
        const val Marks = "{}[]:,"
        val LineBreaks = charArrayOf('\n', '\r')
    }
}
