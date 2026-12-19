package com.notebookplush.model

/**
 * The widths for a table's columns in a pane [room] wide, all in pixels. Each column has a
 * width at which none of its cells wraps ([most]) and one at which its longest word still
 * fits ([least]).
 *
 * A table that fits at its full widths takes them and no more: its columns are as wide as
 * what is in them. One that does not is narrowed by wrapping its cells, the room going to the
 * columns with the most to wrap, and no column that has more to say is pressed below
 * [comfortable]. When that is still too wide the result adds up to more than [room], and the
 * table is to be drawn smaller as a whole to fit: first at the comfortable widths, then, when
 * that would shrink it below [smallest], with its cells wrapped harder instead.
 */
fun fitTable(least: FloatArray, most: FloatArray, room: Float, comfortable: Float, smallest: Float = .6f): FloatArray {
    if (most.sum() <= room) return most
    val comfort = FloatArray(most.size) { maxOf(least[it], minOf(most[it], comfortable)) }
    if (comfort.sum() <= room) return spread(comfort, most, room)
    val wide = room / smallest
    return when {
        comfort.sum() <= wide -> comfort
        least.sum() <= wide -> spread(least, comfort, wide)
        else -> least
    }
}

/** Widths adding up to [total], from [from] toward [to] by the same share of each column's distance. */
private fun spread(from: FloatArray, to: FloatArray, total: Float): FloatArray {
    val distance = to.sum() - from.sum()
    if (distance <= 0f) return from
    val share = ((total - from.sum()) / distance).coerceIn(0f, 1f)
    return FloatArray(from.size) { from[it] + (to[it] - from[it]) * share }
}

/** How a column's text is set, from the colons in the table's delimiter row. */
enum class ColumnAlign { Start, Center, End }

/** The alignments a delimiter row such as `| --- | :-: | --: |` asks for, one per column. */
fun columnAligns(delimiterRow: String): List<ColumnAlign> =
    delimiterRow.trim().removePrefix("|").removeSuffix("|").split('|').map { it.trim() }.map {
        when {
            it.startsWith(':') && it.endsWith(':') && it.length > 1 -> ColumnAlign.Center
            it.endsWith(':') -> ColumnAlign.End
            else -> ColumnAlign.Start
        }
    }
