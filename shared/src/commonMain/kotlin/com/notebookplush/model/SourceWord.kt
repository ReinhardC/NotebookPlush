package com.notebookplush.model

/** A place in a text as the preview shows it, and the place in the source that what follows there comes from. */
data class SourceMark(val shown: Int, val source: Int)

/** Part of the source: where it [start]s, and the [text] that was there when the preview was drawn. */
data class SourceWord(val start: Int, val text: String) {
    val end: Int get() = start + text.length

    /** Whether [source] still has it in its place. */
    fun isIn(source: String): Boolean = source.startsWith(text, start)
}

/**
 * The part of [source] that the preview shows as the characters of [shown] from [start] until [end],
 * going by the [marks] of the pieces [shown] was put together from. Formatting in the middle of a word
 * is part of it in the source: "unlikely" is `un**likely` there. Null if the source does not have the
 * first and the last character as they are shown, as in the address a picture stands for.
 */
fun sourceWord(source: String, shown: String, marks: List<SourceMark>, start: Int, end: Int): SourceWord? {
    if (start !in 0 until end || end > shown.length) return null
    val first = sourcePlace(source, shown, marks, start) ?: return null
    val last = sourcePlace(source, shown, marks, end - 1) ?: return null
    return if (last < first) null else SourceWord(first, source.substring(first, last + 1))
}

/**
 * The symbols without a gap between them that the character at [index] of [text] is one of, such as ●●○. Null
 * for a blank, a letter, or a digit.
 */
fun symbolsAt(text: String, index: Int): IntRange? {
    fun isSymbol(at: Int) = at in text.indices && !text[at].isWhitespace() && !text[at].isLetterOrDigit()
    if (!isSymbol(index)) return null
    var first = index
    var last = index
    while (isSymbol(first - 1)) first--
    while (isSymbol(last + 1)) last++
    return first..last
}

/** Where [source] has the character at [index] of [shown]. */
private fun sourcePlace(source: String, shown: String, marks: List<SourceMark>, index: Int): Int? {
    // Of several marks at one place the last in the source counts: the others are of what is not shown.
    val mark = marks.filter { it.shown <= index }.maxWithOrNull(compareBy({ it.shown }, { it.source })) ?: return null
    val before = index - mark.shown
    if (source.regionMatches(mark.source, shown, mark.shown, before + 1)) return mark.source + before
    // A backslash that keeps the next character from being formatting is not shown.
    var place = mark.source
    for (at in mark.shown..index) {
        if (source.getOrNull(place) == '\\' && source.getOrNull(place + 1) == shown[at]) place++
        if (source.getOrNull(place) != shown[at]) return null
        place++
    }
    return place - 1
}

/**
 * The marks of a code block shown as [code], one for each line, which the source has between [start] and
 * [end]. The renderer leaves out the indentation all lines have in common, and an empty first or last line.
 */
fun codeMarks(source: String, start: Int, end: Int, code: String): List<SourceMark> {
    val marks = mutableListOf<SourceMark>()
    var shown = 0
    var place = start
    val end = minOf(end, source.length)
    for (line in code.split('\n')) {
        while (place < end) {
            val next = source.indexOf('\n', place).let { if (it < 0 || it > end) end else it }
            val written = source.substring(place, next).removeSuffix("\r")
            val cut = written.length - line.length
            val found = written.endsWith(line) && written.take(cut).isBlank()
            if (found) marks += SourceMark(shown, place + cut)
            place = next + 1
            if (found) break
        }
        shown += line.length + 1
    }
    return marks
}
