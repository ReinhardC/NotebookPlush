package com.notebookplush.model

/**
 * How far a picture or table lifted out of the preview can be zoomed. A scale counts from the
 * size it has in the text: it settles no smaller than [rest], a double tap takes it to [near],
 * and it grows no larger than [most].
 */
data class ZoomRange(val rest: Float, val near: Float, val most: Float) {
    /**
     * A pinch let go below this scale puts the picture back in the text. The pinch that lifts
     * it has to grow it a little to keep it out; after that ([opened]) pinching it smaller
     * than it rests sends it back.
     */
    fun closesBelow(opened: Boolean): Float = if (opened) rest * .97f else 1.1f
}

/**
 * The range for a picture, from two scales: [fit], at which the whole picture just fits the
 * pane, and [detail], at which one pixel of the picture is one pixel of the screen. For a
 * [sharp] picture, drawn from shapes and text, [detail] is the size it was made to be seen at.
 */
fun zoomRange(fit: Float, detail: Float, sharp: Boolean = false): ZoomRange {
    // A picture taller than the pane rests smaller than it is in the text, so all of it shows.
    val rest = minOf(1f, fit).coerceAtLeast(.05f)
    // Past its own pixels a picture only blurs, but small ones should still be able to fill the pane.
    // A sharp one never blurs, and may grow to several times the size it was made for.
    val most = maxOf(if (sharp) 8f else 4f, fit * 2, detail * if (sharp) 4 else 2).coerceAtMost(16f)
    // A double tap goes to the picture's own pixels when that is a clear step up.
    return ZoomRange(rest, (if (detail >= 1.25f) detail else rest * 2.5f).coerceIn(rest, most), most)
}

/**
 * Where a zoomed picture comes to rest along one axis. [edge] is its leading edge and [length]
 * its extent; the result is the edge to rest at. A picture that fits the pane stays where it
 * was put, as long as all of it is inside; a larger one covers the pane from end to end,
 * leaving no gap on either side.
 */
fun restingEdge(edge: Float, length: Float, paneStart: Float, paneLength: Float): Float =
    if (length <= paneLength) edge.coerceIn(paneStart, paneStart + paneLength - length)
    else edge.coerceIn(paneStart + paneLength - length, paneStart)
