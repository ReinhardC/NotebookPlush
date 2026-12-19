package com.notebookplush.model

/** Where an edit begins: the first place [after] differs from [before], or null when they are the same. */
fun editedAt(before: String, after: String): Int? {
    val shared = minOf(before.length, after.length)
    var at = 0
    while (at < shared && before[at] == after[at]) at++
    return if (at == shared && before.length == after.length) null else at
}

/**
 * Which of a document's blocks an edit at [offset] falls in, given where each block starts, in
 * order: the last one that begins at or before it, so the blank lines after a block count as
 * its own. The first block for an edit above them all, and -1 when there are none.
 */
fun blockAt(starts: List<Int>, offset: Int): Int {
    var low = 0
    var high = starts.size - 1
    while (low < high) {
        val middle = (low + high + 1) / 2
        if (starts[middle] <= offset) low = middle else high = middle - 1
    }
    return high.coerceAtLeast(if (starts.isEmpty()) -1 else 0)
}

/** How far through a block that runs from [start] to [end] an [offset] lies, 0 at its start to 1 at its end. */
fun partOfBlock(offset: Int, start: Int, end: Int): Float =
    if (end <= start) 0f else ((offset - start).toFloat() / (end - start)).coerceIn(0f, 1f)

/**
 * How far to scroll so that what lies from [from] to [to] shows in a view from [viewStart] to
 * [viewEnd]: nothing when it already does, and otherwise no further than needed. Something
 * longer than the view is shown from its start.
 */
fun scrollToShow(from: Float, to: Float, viewStart: Float, viewEnd: Float): Float = when {
    to - from >= viewEnd - viewStart || from < viewStart -> from - viewStart
    to > viewEnd -> to - viewEnd
    else -> 0f
}
