package com.notebookplush.model

/** Where each tab of a row starts, given their widths in order and the [gap] between them. */
fun tabStarts(widths: List<Int>, gap: Int): List<Int> {
    var start = 0
    return widths.map { width -> start.also { start += width + gap } }
}

/**
 * The place, counted from 0, for a tab that has been dragged so far that it starts at [start]: of
 * all the places it could have among the [others], whose widths are given in order, the one
 * nearest to there.
 */
fun draggedPlace(start: Float, others: List<Int>, gap: Int): Int {
    var place = 0
    var from = 0
    for (width in others) {
        val next = from + width + gap
        if (start - from <= next - start) break
        from = next
        place++
    }
    return place
}

/**
 * How fast the row scrolls under a tab held at [finger] in a view [room] wide: not at all in the
 * middle, and within [margin] of an end the faster the nearer to it, up to 1 there and beyond.
 * Below 0 is toward the start.
 */
fun edgeScroll(finger: Float, room: Float, margin: Float): Float = when {
    finger < margin -> ((finger - margin) / margin).coerceAtLeast(-1f)
    finger > room - margin -> ((finger - room + margin) / margin).coerceAtMost(1f)
    else -> 0f
}
