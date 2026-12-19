package com.notebookplush.model

/**
 * How far a picture lifted out of the preview can be zoomed. A scale counts from the size the
 * picture has in the text: it settles no smaller than [rest], a double tap takes it to [near],
 * and it grows no larger than [most].
 */
data class ZoomRange(val rest: Float, val near: Float, val most: Float) {
    /**
     * A pinch let go below this scale puts the picture back in the text. The pinch that lifts
     * it has to grow it a little to keep it out; after that ([opened]) it takes a clear pinch
     * inward to send it back.
     */
    fun closesBelow(opened: Boolean): Float = if (opened) rest * .85f else 1.1f
}

/**
 * The range for a picture, from two scales: [fit], at which the whole picture just fits the
 * pane, and [detail], at which one pixel of the picture is one pixel of the screen.
 */
fun zoomRange(fit: Float, detail: Float): ZoomRange {
    // A picture taller than the pane rests smaller than it is in the text, so all of it shows.
    val rest = minOf(1f, fit).coerceAtLeast(.05f)
    // Past its own pixels a picture only blurs, but small ones should still be able to fill the pane.
    val most = maxOf(4f, fit * 2, detail * 2).coerceAtMost(16f)
    return ZoomRange(rest, maxOf(rest * 2.5f, detail).coerceAtMost(most), most)
}

/**
 * Where a zoomed picture comes to rest along one axis. [edge] is its leading edge and [length]
 * its extent; the result is the edge to rest at. A picture that fits the pane is centered in
 * it, and a larger one covers the pane from end to end, leaving no gap on either side.
 */
fun restingEdge(edge: Float, length: Float, paneStart: Float, paneLength: Float): Float =
    if (length <= paneLength) paneStart + (paneLength - length) / 2
    else edge.coerceIn(paneStart + paneLength - length, paneStart)
