package com.notebookplush.model

/** A file with more columns than this is hardly a table, and each of them has to be measured. */
const val MostColumns = 300

fun isTableFile(name: String): Boolean = name.endsWith(".csv", true) || name.endsWith(".tsv", true)

/** A row as it stands in the text, from [start] up to [end], its line break not included. */
data class CsvRow(val start: Int, val end: Int)

/**
 * The rows of a CSV or TSV file, the first of them its header. The cells stay in the [text] and
 * are read from it by [cells] when they are shown, so that a long file is not kept twice.
 */
class CsvTable internal constructor(
    val text: String,
    val separator: Char,
    val rows: List<CsvRow>,
    /** As many as the longest row has, up to [MostColumns]. */
    val columns: Int,
    /** For each column the longest things in it, which tell how wide it has to be. */
    val longest: List<List<String>>,
    /** The columns with nothing but numbers under their header. */
    val numeric: List<Boolean>,
) {
    /** The cells of row [index], without their quotes. A row may have fewer than [columns]. */
    fun cells(index: Int): List<String> {
        val cells = ArrayList<String>()
        CsvReader(text, separator).row(rows[index].start) { column, start, end -> if (column < columns) cells += cellText(text, start, end) }
        return cells
    }

    /** The rows under the header with the lines each is written on, to scroll level with the source. Their items count from 0. */
    fun blocks(): List<SourceBlock> {
        val starts = lineStarts(text)
        return (1 until rows.size).map { row ->
            SourceBlock(row - 1, blockAt(starts, rows[row].start), blockAt(starts, maxOf(rows[row].start, rows[row].end - 1)) + 1)
        }
    }
}

/** Reads the [text] of the file called [name] as a table. Any text is one; at worst it has a single column. */
fun readTable(text: String, name: String): CsvTable {
    // Excel's own way to name the separator, on a line that is no row.
    val named = NamedSeparator.matchAt(text, 0)
    val from = named?.range?.last?.plus(1) ?: 0
    val separator = named?.let { it.groupValues[1][0] } ?: if (name.endsWith(".tsv", true)) '\t' else findSeparator(text, from)
    val reader = CsvReader(text, separator)
    val rows = ArrayList<CsvRow>()
    val longest = ArrayList<ArrayList<IntRange>>()
    val numbers = ArrayList<Boolean?>()
    var at = from
    while (at < text.length) {
        // An empty line is no row; it is often the last one.
        if (text[at] == '\n' || text[at] == '\r') { at++; continue }
        val row = rows.size
        val end = reader.row(at) { column, start, stop ->
            if (column >= MostColumns) return@row
            if (column == longest.size) { longest += ArrayList<IntRange>(); numbers += null }
            keepLongest(longest[column], start until stop)
            if (row in 1..NumberRows && numbers[column] != false && !isBlank(text, start, stop))
                numbers[column] = isNumber(cellText(text, start, stop))
        }
        rows += CsvRow(at, end)
        at = end
    }
    return CsvTable(text, separator, rows, longest.size,
        longest.map { cells -> cells.map { cellText(text, it.first, it.last + 1) } }, numbers.map { it == true })
}

/** The separator that splits the first rows of [text] from [from] on most evenly into columns: a comma, a semicolon, or a tab. */
fun findSeparator(text: String, from: Int = 0): Char {
    // In a German file the semicolon separates and the comma is in the numbers, so a tie goes to the semicolon.
    return listOf('\t', ';', ',').maxByOrNull { separator ->
        val reader = CsvReader(text, separator)
        val widths = ArrayList<Int>()
        var at = from
        while (at < text.length && widths.size < SeparatorRows) {
            if (text[at] == '\n' || text[at] == '\r') { at++; continue }
            var width = 0
            at = reader.row(at) { _, _, _ -> width++ }
            widths += width
        }
        val header = widths.firstOrNull() ?: 0
        if (header < 2) 0f else widths.count { it == header } / widths.size.toFloat()
    }?.takeIf { separator -> text.indexOf(separator, from) >= 0 } ?: ','
}

private class CsvReader(private val text: String, private val separator: Char) {
    /** Hands each cell of the row that begins at [from] to [cell], with its column and its place, quotes included. Returns where the row ends. */
    inline fun row(from: Int, cell: (column: Int, start: Int, end: Int) -> Unit): Int {
        var start = from
        var column = 0
        while (true) {
            var end = quotedEnd(text, start).let { if (it < 0) start else it + 1 }
            while (end < text.length && text[end] != separator && text[end] != '\n' && text[end] != '\r') end++
            cell(column++, start, end)
            if (end == text.length || text[end] != separator) return end
            start = end + 1
        }
    }
}

/**
 * Where the quotes close that a cell at [start] opens with, or -1 when it has none. Quotes that
 * are never closed, as while one is being typed, are text like any other: the rest of the
 * file does not disappear into that cell.
 */
private fun quotedEnd(text: String, start: Int): Int {
    var at = start
    while (at < text.length && text[at] == ' ') at++
    if (at == text.length || text[at] != '"') return -1
    at++
    while (true) {
        at = text.indexOf('"', at)
        if (at < 0) return -1
        if (at + 1 == text.length || text[at + 1] != '"') return at
        at += 2
    }
}

/** What the cell from [start] to [end] says: without its quotes, a doubled one in it as one, and without spaces around it. */
private fun cellText(text: String, start: Int, end: Int): String {
    val close = quotedEnd(text, start)
    if (close < 0 || close >= end) return text.substring(start, end).trim()
    val open = text.indexOf('"', start)
    return (text.substring(open + 1, close).replace("\"\"", "\"") + text.substring(close + 1, end)).trim()
}

private fun isBlank(text: String, start: Int, end: Int): Boolean = (start until end).all { text[it].isWhitespace() }

/** Keeps the [LongestKept] longest in [cells]. Letters differ in width, so the longest is not always the widest. */
private fun keepLongest(cells: ArrayList<IntRange>, cell: IntRange) {
    fun length(range: IntRange) = range.last - range.first
    if (cells.size < LongestKept) { cells += cell; return }
    val shortest = cells.indices.minByOrNull { length(cells[it]) }!!
    if (length(cell) > length(cells[shortest])) cells[shortest] = cell
}

/** Whether [cell] is a number as people write them: `-3`, `1,234.50`, `1.234,50 €`, `12 %`, or `2.5e-3`. A date is none. */
fun isNumber(cell: String): Boolean = cell.length <= 40 && NumberForm.matches(cell)

private val NumberForm = Regex("""[+\-\u2212]?[$€£]?\s?(?:\d+(?:[.,]\d+)?(?:[eE][+-]?\d+)?|\d{1,3}(?:,\d{3})+(?:\.\d+)?|\d{1,3}(?:\.\d{3})+(?:,\d+)?|\d{1,3}(?:[ '\u00a0\u2019\u202f]\d{3})+(?:[.,]\d+)?)\s?[%$€£]?""")
private val NamedSeparator = Regex("""\uFEFF?sep=([^\r\n])(?:\r\n|\r|\n|$)""")
private const val SeparatorRows = 20
private const val NumberRows = 1000
private const val LongestKept = 3
