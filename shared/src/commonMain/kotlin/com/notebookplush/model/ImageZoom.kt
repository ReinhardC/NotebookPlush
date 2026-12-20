package com.notebookplush.model

/**
 * How far a picture or table lifted out of the preview can be zoomed. A scale counts from the
 * size it has in the text: at [rest] all of it shows, and it grows no larger than [most].
 */
data class ZoomRange(val rest: Float, val most: Float) {
    /**
     * A pinch let go below this scale puts the picture back in the text. The pinch that lifts
     * it has to grow it a little to keep it out; after that ([opened]) pinching it smaller
     * than it rests sends it back.
     */
    fun closesBelow(opened: Boolean): Float = if (opened) rest * .97f else 1.1f
}

/** How long, in milliseconds, the last finger of a pinch has to go on alone before it can throw the picture. */
private const val AloneToThrow = 150L

/**
 * Whether a finger lifted at [letGo] may throw the picture on, with the last step of a pinch in
 * the same touch at [pinched], if there was one. The two fingers of a pinch never lift at quite
 * the same moment, and the later one is still moving apart from the other at full speed: that is
 * the end of the pinch, not a flick. Both times are in milliseconds.
 */
fun throwsPicture(pinched: Long?, letGo: Long): Boolean = pinched == null || letGo - pinched >= AloneToThrow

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
    return ZoomRange(rest, most)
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
