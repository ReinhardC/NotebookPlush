package com.notebookplush.model

/** The editor and the preview share the window evenly until the divider between them is moved. */
const val EvenSplit = .5f

/** Neither pane can be dragged smaller than this share of the room the two have. */
private const val SmallestPane = .15f

/** How solid the bars over the text are until Settings says otherwise. */
const val DefaultBarOpacity = .7f

/** The editor's share of the room, from one that was stored or dragged: kept where both panes stay usable. */
fun paneShare(share: Float): Float = if (share.isNaN()) EvenSplit else share.coerceIn(SmallestPane, 1f - SmallestPane)

/**
 * The editor's share once the divider has been dragged [dragged] pixels from where it was at
 * [from], the two panes having [room] pixels between them.
 */
fun draggedShare(from: Float, dragged: Float, room: Float): Float =
    if (room > 0f) paneShare(from + dragged / room) else paneShare(from)

/** A bar opacity from the slider or from storage: anything from clear to solid. */
fun usableOpacity(value: Float): Float = if (value.isNaN()) DefaultBarOpacity else value.coerceIn(0f, 1f)
