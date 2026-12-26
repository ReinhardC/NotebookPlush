package com.notebookplush.model

/** What the selection popup of a Markdown tab can do to the selection, or to the caret's word or line. */
enum class MarkdownFormat(val label: String, val shownByDefault: Boolean = true) {
    Bold("Bold"), Italic("Italic"), Underline("Underline", false), Strikethrough("Strikethrough", false),
    Code("Code"), Link("Link"),
    Heading1("Heading 1"), Heading2("Heading 2"), Heading3("Heading 3", false),
    BulletList("Bullet list"), NumberedList("Numbered list"), TaskList("Task list"), Quote("Quote"),
    Clear("Clear formatting"),
}

/**
 * One step of an edit as a single replacement, so that it is a single undo: put [replacement]
 * in place of the text from [start] to [end], then select from [selectionStart] to
 * [selectionEnd] of the text as it then is.
 */
data class FormatEdit(val start: Int, val end: Int, val replacement: String, val selectionStart: Int, val selectionEnd: Int)

/**
 * [format] applied to [text] where it is selected from [selectionStart] to [selectionEnd], the
 * two equal for a caret. Formats toggle on and off; Clear only removes formatting.
 *
 * The inline ones wrap the selection, each line's part on its own since emphasis does not run
 * across lines, and hug the words when the selection takes in the spaces around them. A caret
 * inside a word stands for that word; anywhere else it gets an empty pair to type into. The
 * selection stays on the same words, so a second format can follow the first.
 *
 * The block ones act on every line the selection touches, and replace one another: a bullet
 * becomes a heading, a heading a numbered item. A quote goes around whatever the lines are.
 */
fun formatMarkdown(text: String, selectionStart: Int, selectionEnd: Int, format: MarkdownFormat): FormatEdit {
    val start = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
    val end = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
    return when (format) {
        MarkdownFormat.Bold -> inline(text, start, end, "**", "**")
        MarkdownFormat.Italic -> inline(text, start, end, "*", "*")
        MarkdownFormat.Underline -> inline(text, start, end, "<u>", "</u>")
        MarkdownFormat.Strikethrough -> inline(text, start, end, "~~", "~~")
        MarkdownFormat.Code ->
            if (text.substring(start, end).contains('\n')) fence(text, start, end) else inline(text, start, end, "`", "`")
        MarkdownFormat.Link -> link(text, start, end)
        MarkdownFormat.Heading1 -> lines(text, start, end) { heading(it, 1) }
        MarkdownFormat.Heading2 -> lines(text, start, end) { heading(it, 2) }
        MarkdownFormat.Heading3 -> lines(text, start, end) { heading(it, 3) }
        MarkdownFormat.BulletList -> lines(text, start, end) { list(it, Marker.Bullet) { "- " } }
        MarkdownFormat.NumberedList -> lines(text, start, end) { list(it, Marker.Number) { index -> "${index + 1}. " } }
        MarkdownFormat.TaskList -> lines(text, start, end) { list(it, Marker.Task) { "- [ ] " } }
        MarkdownFormat.Quote -> quote(text, start, end)
        MarkdownFormat.Clear -> clearMarkdown(text, start, end)
    }
}

/** [insert] in place of the [remove] characters at [at]. */
private class Change(val at: Int, val remove: Int, val insert: String)

/**
 * [changes], in order and apart from one another, as one edit of [text], with the selection
 * carried along. Its start goes behind what is put in where it stands, and its end stays in
 * front, so that markers put around a selection end up outside it; a caret goes behind.
 */
private fun edit(text: String, changes: List<Change>, start: Int, end: Int, caret: Boolean = start == end): FormatEdit {
    if (changes.isEmpty()) return FormatEdit(start, start, "", start, end)
    val from = changes.first().at
    val to = changes.last().let { it.at + it.remove }
    val replacement = StringBuilder()
    var kept = from
    for (change in changes) {
        replacement.append(text, kept, change.at).append(change.insert)
        kept = change.at + change.remove
    }
    fun moved(offset: Int, behind: Boolean): Int {
        var shift = 0
        for (change in changes) {
            val stop = change.at + change.remove
            when {
                offset < change.at -> break
                offset == change.at && change.remove == 0 -> if (behind) shift += change.insert.length else break
                offset >= stop -> shift += change.insert.length - change.remove
                else -> return change.at + shift + if (offset == change.at && !behind) 0 else change.insert.length
            }
        }
        return offset + shift
    }
    return FormatEdit(from, to, replacement.toString(), moved(start, true), moved(end, caret))
}

private fun isStar(open: String) = open.all { it == '*' }

/** Whether runs of [count] asterisks hold the emphasis [open] makes: `*` is in one or three, `**` in two or three. */
private fun starsHold(count: Int, open: String) = if (open.length == 1) count == 1 || count >= 3 else count >= 2

/**
 * Where the markers of the text from [from] to [to] start, the opening one and the closing one,
 * if it has them. Each may stand just inside the range or just outside it, since a selection is
 * as likely to take the markers in as to leave them out, and one over several lines does both.
 */
private fun markers(text: String, from: Int, to: Int, open: String, close: String): Pair<Int, Int>? {
    if (isStar(open)) {
        // Asterisks are counted in runs across each end, so that bold is told from italic.
        var inFront = 0
        while (from + inFront < to && text[from + inFront] == '*') inFront++
        var inBack = 0
        while (to - inBack > from + inFront && text[to - 1 - inBack] == '*') inBack++
        if (inFront > 0 && inFront == to - from) { inBack = inFront / 2; inFront -= inBack }
        var before = 0
        while (from - before > 0 && text[from - 1 - before] == '*') before++
        var after = 0
        while (to + after < text.length && text[to + after] == '*') after++
        if (!starsHold(minOf(before + inFront, inBack + after), open)) return null
        return from - (open.length - minOf(inFront, open.length)) to to - minOf(inBack, close.length)
    }
    val openAt = when {
        to - from >= open.length && text.startsWith(open, from) -> from
        from >= open.length && text.startsWith(open, from - open.length) -> from - open.length
        else -> return null
    }
    val closeAt = when {
        to - close.length >= openAt + open.length && text.startsWith(close, to - close.length) -> to - close.length
        text.startsWith(close, to) -> to
        else -> return null
    }
    return openAt to closeAt
}

private fun inline(text: String, start: Int, end: Int, open: String, close: String): FormatEdit {
    if (start == end) {
        // A caret inside a word stands for the word.
        if (start > 0 && start < text.length && text[start - 1].isLetterOrDigit() && text[start].isLetterOrDigit()) {
            var from = start
            while (from > 0 && text[from - 1].isLetterOrDigit()) from--
            var to = start
            while (to < text.length && text[to].isLetterOrDigit()) to++
            val word = inline(text, from, to, open, close)
            val caret = start + (word.selectionStart - from)
            return word.copy(selectionStart = caret, selectionEnd = caret)
        }
        // Between an empty pair, the pair goes again; anywhere else one is put in to type into.
        markers(text, start, start, open, close)?.let { (openAt, closeAt) ->
            return FormatEdit(openAt, closeAt + close.length, "", openAt, openAt)
        }
        return FormatEdit(start, start, open + close, start + open.length, start + open.length)
    }
    // Each line's part of the selection, without the spaces at its ends.
    val parts = mutableListOf<IntRange>()
    var lineStart = start
    while (lineStart < end) {
        val lineEnd = text.indexOf('\n', lineStart).let { if (it < 0 || it > end) end else it }
        var from = lineStart
        while (from < lineEnd && text[from].isWhitespace()) from++
        var to = lineEnd
        while (to > from && text[to - 1].isWhitespace()) to--
        if (to > from) parts += from until to
        lineStart = lineEnd + 1
    }
    if (parts.isEmpty()) return FormatEdit(start, start, open + close, start + open.length, start + open.length)
    val found = parts.map { markers(text, it.first, it.last + 1, open, close) }
    val changes = mutableListOf<Change>()
    if (found.all { it != null }) {
        for ((openAt, closeAt) in found.filterNotNull()) {
            changes += Change(openAt, open.length, "")
            changes += Change(closeAt, close.length, "")
        }
    } else {
        // Only the lines that do not have it yet get it.
        for ((part, has) in parts.zip(found)) if (has == null) {
            changes += Change(part.first, 0, open)
            changes += Change(part.last + 1, 0, close)
        }
    }
    return edit(text, changes, start, end)
}

/** Where the line holding [offset] starts. */
private fun lineStart(text: String, offset: Int) = text.lastIndexOf('\n', offset - 1) + 1

/** Where the last line the selection touches ends; a selection that stops at a line's start does not touch that line. */
private fun lastLineEnd(text: String, start: Int, end: Int): Int {
    val within = if (end > start && text[end - 1] == '\n') end - 1 else end
    return text.indexOf('\n', within).let { if (it < 0) text.length else it }
}

private const val Fence = "```"

/** Several lines of code: a fenced block around the whole lines, or the fences around them taken away. */
private fun fence(text: String, start: Int, end: Int): FormatEdit {
    val from = lineStart(text, start)
    val to = lastLineEnd(text, start, end)
    val before = if (from > 0) lineStart(text, from - 1) else -1
    val after = if (to < text.length) text.indexOf('\n', to + 1).let { if (it < 0) text.length else it } else -1
    val fenced = before >= 0 && after >= 0 && text.startsWith(Fence, before) && text.startsWith(Fence, to + 1)
    val changes = if (fenced) listOf(Change(before, from - before, ""), Change(to, after - to, ""))
        else listOf(Change(from, 0, "$Fence\n"), Change(to, 0, "\n$Fence"))
    return edit(text, changes, from, to)
}

private val LooksLikeAddress = Regex("""(?:https?://|www\.)\S+""", RegexOption.IGNORE_CASE)

/** A link around the selection with its address left to fill in, or around an address with its text left to. */
private fun link(text: String, start: Int, end: Int): FormatEdit {
    val selected = text.substring(start, end)
    return when {
        selected.isBlank() -> FormatEdit(start, end, "[text](url)", start + 1, start + 5)
        LooksLikeAddress.matches(selected.trim()) -> FormatEdit(start, end, "[text](${selected.trim()})", start + 1, start + 5)
        else -> (start + selected.length + 3).let { FormatEdit(start, end, "[$selected](url)", it, it + 3) }
    }
}

private enum class Marker { None, Heading, Bullet, Number, Task }

/** A line taken apart: the quote marks in front, the indent, what kind of block it starts, and its text. */
private class Line(val start: Int, val quote: String, val indent: String, val marker: String, val body: String) {
    val kind: Marker = when {
        marker.isEmpty() -> Marker.None
        marker[0] == '#' -> Marker.Heading
        marker[0].isDigit() -> Marker.Number
        marker.contains('[') -> Marker.Task
        else -> Marker.Bullet
    }
    val level: Int get() = if (kind == Marker.Heading) marker.count { it == '#' } else 0
    val blank: Boolean get() = quote.isEmpty() && marker.isEmpty() && body.isBlank()
    val markerAt: Int get() = start + quote.length + indent.length
}

private val LineParts = Regex(
    """^((?:[ \t]{0,3}>[ \t]?)*)([ \t]*)(#{1,6}(?:[ \t]+|$)|[-*+][ \t]+\[[ xX]](?:[ \t]+|$)|[-*+][ \t]+|\d{1,9}[.)][ \t]+)?([\s\S]*)$""")

/** The lines the selection touches. */
private fun touched(text: String, start: Int, end: Int): List<Line> {
    val lines = mutableListOf<Line>()
    var from = lineStart(text, start)
    val to = lastLineEnd(text, start, end)
    while (true) {
        val stop = text.indexOf('\n', from).let { if (it < 0 || it > to) to else it }
        val parts = LineParts.matchEntire(text.substring(from, stop))!!.groupValues
        lines += Line(from, parts[1], parts[2], parts[3], parts[4])
        if (stop >= to) return lines
        from = stop + 1
    }
}

/** A block format on the lines with something on them, or on all of them where none has. [marker] gives each its new marker. */
private fun lines(text: String, start: Int, end: Int, marker: (List<Line>) -> List<String>): FormatEdit {
    val all = touched(text, start, end)
    val lines = all.filterNot { it.blank }.ifEmpty { all }
    val changes = lines.zip(marker(lines)).filter { (line, new) -> line.marker != new }
        .map { (line, new) -> Change(line.markerAt, line.marker.length, new) }
    return edit(text, changes, start, end)
}

private fun heading(lines: List<Line>, level: Int): List<String> {
    val off = lines.all { it.level == level }
    return lines.map { if (off) "" else "#".repeat(level) + " " }
}

/** A list of [kind]: off where every line is one already; a task keeps its tick. */
private fun list(lines: List<Line>, kind: Marker, marker: (Int) -> String): List<String> {
    val off = lines.all { it.kind == kind }
    return lines.mapIndexed { index, line ->
        when {
            off -> ""
            kind == Marker.Task && line.kind == Marker.Task -> line.marker
            else -> marker(index)
        }
    }
}

private val QuoteMark = Regex("""^[ \t]{0,3}>[ \t]?""")

/** A quote around every line the selection touches, the empty ones between too so it stays one quote; or one level of it taken off. */
private fun quote(text: String, start: Int, end: Int): FormatEdit {
    val lines = touched(text, start, end)
    val off = lines.filterNot { it.blank }.let { it.isNotEmpty() && it.all { line -> line.quote.isNotEmpty() } }
    val changes = lines.mapNotNull { line ->
        when {
            !off -> Change(line.start, 0, if (line.blank && lines.size > 1) ">" else "> ")
            line.quote.isEmpty() -> null
            else -> Change(line.start, QuoteMark.find(line.quote)!!.value.length, "")
        }
    }
    return edit(text, changes, start, end)
}
