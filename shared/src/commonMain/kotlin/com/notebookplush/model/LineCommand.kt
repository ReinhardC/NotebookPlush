package com.notebookplush.model

/** What can be done to whole lines: that of the caret, or every one the selection touches. */
enum class LineCommand { Duplicate, Delete }

/**
 * [command] on the lines of [text] that are selected from [selectionStart] to [selectionEnd], the two
 * equal for a caret; null if it changes nothing. A selection that ends at the start of a line does not
 * touch that line.
 *
 * A duplicate goes below, and the selection to the same place in it. After a deletion the caret is in
 * the line that has moved up, or in the new last line, as far to the right as it was if the line is that
 * long. The text keeps its kind of line break.
 */
fun editLines(text: String, selectionStart: Int, selectionEnd: Int, command: LineCommand): FormatEdit? {
    val from = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
    val to = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
    val start = lineStart(text, from)
    val end = if (to > start && to > from && lineStart(text, to) == to) to - breakBefore(text, to).length else lineEnd(text, to)
    val after = breakAt(text, end)
    val before = breakBefore(text, start)
    return when (command) {
        LineCommand.Duplicate -> {
            val lines = text.substring(start, end)
            val down = lines.length + after.ifEmpty { before }.ifEmpty { "\n" }.length
            // A line break is replaced along with it: a mere insertion would be one undo with what is typed next.
            when {
                after.isNotEmpty() -> FormatEdit(end, end + after.length, after + lines + after, from + down, to + down)
                before.isNotEmpty() -> FormatEdit(start - before.length, start, before + lines + before, from + down, to + down)
                else -> FormatEdit(start, end, lines + "\n" + lines, from + down, to + down)
            }
        }
        LineCommand.Delete -> {
            val column = from - start
            if (after.isNotEmpty()) {
                val next = end + after.length
                val caret = start + minOf(column, lineEnd(text, next) - next)
                FormatEdit(start, next, "", caret, caret)
            } else if (before.isNotEmpty()) {
                val last = start - before.length
                val caret = minOf(lineStart(text, last) + column, last)
                FormatEdit(last, end, "", caret, caret)
            } else if (end > start) FormatEdit(start, end, "", start, start)
            else null
        }
    }
}

private fun isBreak(char: Char) = char == '\n' || char == '\r'

private fun lineStart(text: String, offset: Int): Int {
    var at = offset
    while (at > 0 && !isBreak(text[at - 1])) at--
    return at
}

private fun lineEnd(text: String, offset: Int): Int {
    var at = offset
    while (at < text.length && !isBreak(text[at])) at++
    return at
}

/** The line break that starts at [offset], or nothing at the end of the text. */
private fun breakAt(text: String, offset: Int): String = when {
    text.startsWith("\r\n", offset) -> "\r\n"
    offset < text.length && isBreak(text[offset]) -> text[offset].toString()
    else -> ""
}

/** The line break that ends at [offset], or nothing at the start of the text. */
private fun breakBefore(text: String, offset: Int): String = when {
    offset >= 2 && text.startsWith("\r\n", offset - 2) -> "\r\n"
    offset > 0 && isBreak(text[offset - 1]) -> text[offset - 1].toString()
    else -> ""
}
