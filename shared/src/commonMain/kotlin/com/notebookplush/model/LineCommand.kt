package com.notebookplush.model

/** What can be done to whole lines: that of the caret, or every one the selection touches. */
enum class LineCommand { Duplicate, Delete, Indent, Outdent, MoveUp, MoveDown }

/**
 * [command] on the lines of [text] that are selected from [selectionStart] to [selectionEnd], the two
 * equal for a caret; null if it changes nothing. A selection that ends at the start of a line does not
 * touch that line.
 *
 * A duplicate goes below, and the selection to the same place in it. After a deletion the caret is in
 * the line that has moved up, or in the new last line, as far to the right as it was if the line is that
 * long. The text keeps its kind of line break.
 */
fun editLines(text: String, selectionStart: Int, selectionEnd: Int, command: LineCommand, tabSize: Int = 2): FormatEdit? {
    val from = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
    val to = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
    val start = lineStart(text, from)
    val end = if (to > start && to > from && lineStart(text, to) == to) to - breakBefore(text, to).length else lineEnd(text, to)
    val after = breakAt(text, end)
    val before = breakBefore(text, start)
    return when (command) {
        LineCommand.Indent, LineCommand.Outdent -> indentLines(text, start, end, from, to, command == LineCommand.Outdent, tabSize.coerceIn(1, 8))
        LineCommand.MoveUp -> if (start == 0) null else {
            val previousEnd = start - before.length
            val previousStart = lineStart(text, previousEnd)
            val shift = start - previousStart
            FormatEdit(previousStart, end, text.substring(start, end) + before + text.substring(previousStart, previousEnd),
                from - shift, if (to > end) previousStart + end - start + before.length else to - shift)
        }
        LineCommand.MoveDown -> if (after.isEmpty()) null else {
            val nextStart = end + after.length
            val nextEnd = lineEnd(text, nextStart)
            val shift = nextEnd - nextStart + after.length
            FormatEdit(start, nextEnd, text.substring(nextStart, nextEnd) + after + text.substring(start, end),
                from + shift, if (to > end) nextEnd + breakAt(text, nextEnd).length else to + shift)
        }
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

/** Complete touched lines, including their final line break when there is one. */
fun selectWholeLines(text: String, selectionStart: Int, selectionEnd: Int): Pair<Int, Int> {
    val from = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
    val to = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
    val start = lineStart(text, from)
    val end = if (to > from && lineStart(text, to) == to) to else lineEnd(text, to).let { it + breakAt(text, it).length }
    return start to end
}

/** Lines with nothing on them stay as they are, unless there are no others. */
private fun indentLines(text: String, start: Int, end: Int, from: Int, to: Int, outdent: Boolean, size: Int): FormatEdit? {
    // Where lines start, and how many characters are removed there; less than none where some are added.
    val changes = mutableListOf<Pair<Int, Int>>()
    val skipBlank = text.substring(start, end).isNotBlank()
    var at = start
    val replacement = buildString {
        while (true) {
            val stop = lineEnd(text, at).coerceAtMost(end)
            var removed = 0
            if (outdent) {
                while (at + removed < stop && removed < size && text[at + removed] == ' ') removed++
                if (removed < size && at + removed < stop && text[at + removed] == '\t') removed++
                changes += at to removed
            } else if (!skipBlank || text.substring(at, stop).isNotBlank()) {
                append(" ".repeat(size))
                changes += at to -size
            }
            append(text.substring(at + removed, stop))
            if (stop == end) break
            val separator = breakAt(text, stop)
            append(separator)
            at = stop + separator.length
        }
    }
    if (replacement == text.substring(start, end)) return null
    fun moved(offset: Int): Int {
        var shift = 0
        for ((place, removed) in changes) {
            if (place > offset) break
            shift -= minOf(removed, offset - place)
        }
        return offset + shift
    }
    return FormatEdit(start, end, replacement, moved(from), moved(to))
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
