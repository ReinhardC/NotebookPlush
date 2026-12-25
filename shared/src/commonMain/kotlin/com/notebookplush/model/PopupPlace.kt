package com.notebookplush.model

/**
 * The top of a popup of [height] beside the selected rows, which reach from [rowsTop] to [rowsBottom],
 * in a view that can be seen from [viewTop] to [viewBottom]. It goes above the rows with [gapAbove]
 * between, or else below them with [gapBelow]. With room for neither it goes to the edge where it covers
 * less of them, which is the lower one if there is no difference.
 */
fun popupTop(rowsTop: Int, rowsBottom: Int, height: Int, viewTop: Int, viewBottom: Int, gapAbove: Int, gapBelow: Int): Int {
    val above = rowsTop - gapAbove - height
    val below = rowsBottom + gapBelow
    val lowest = (viewBottom - height).coerceAtLeast(viewTop)
    // By rows that have scrolled out of view it stays at the edge where they are.
    if (above >= viewTop) return minOf(above, lowest)
    if (below <= lowest) return maxOf(below, viewTop)
    val roomAbove = (rowsTop - viewTop).coerceAtLeast(0)
    val roomBelow = (viewBottom - rowsBottom).coerceAtLeast(0)
    return if (roomAbove > roomBelow) viewTop else lowest
}
