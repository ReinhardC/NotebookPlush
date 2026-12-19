package com.notebookplush.model

/**
 * How far a picture or table lifted out of the preview can be zoomed. A scale counts from the
 * size it has in the text: at [rest] all of it shows, a double tap takes it to [near], and it
 * grows no larger than [most].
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
 * Where the leading edge of a zoomed picture may lie along one axis: anywhere, off the pane's
 * edge too, as long as [keep] of the picture stays inside, or all of it where it or the pane
 * is smaller than that. The result is the allowed place nearest to [edge].
 */
fun keptInView(edge: Float, length: Float, paneStart: Float, paneLength: Float, keep: Float): Float {
    val kept = minOf(keep, length, paneLength).coerceAtLeast(0f)
    return edge.coerceIn(paneStart + kept - length, paneStart + paneLength - kept)
}

/**
 * How far a zoomed picture gets, moved from [from] towards [to]: it stops where no more than
 * [keep] of it is left in the pane. One that starts further out than that is not pulled in;
 * it only cannot go further.
 */
fun movedInView(from: Float, to: Float, length: Float, paneStart: Float, paneLength: Float, keep: Float): Float {
    val allowed = keptInView(to, length, paneStart, paneLength, keep)
    return when {
        to < allowed -> maxOf(to, minOf(from, allowed))
        to > allowed -> minOf(to, maxOf(from, allowed))
        else -> to
    }
}
