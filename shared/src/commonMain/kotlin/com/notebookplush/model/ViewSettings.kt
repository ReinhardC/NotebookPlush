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

/**
 * The view a drag of the divider asks for once it goes past where a pane may shrink to: source
 * only when the preview is squeezed out, preview only when the editor is. Null while the drag
 * stays within, [dragged] pixels from [from] with [room] pixels between the panes.
 */
fun draggedPast(from: Float, dragged: Float, room: Float): PreviewMode? {
    if (room <= 0f) return null
    val to = from + dragged / room
    return when {
        to > 1f - SmallestPane -> PreviewMode.Off
        to < SmallestPane -> PreviewMode.Full
        else -> null
    }
}

/** A bar opacity from the slider or from storage: anything from clear to solid. */
fun usableOpacity(value: Float): Float = if (value.isNaN()) DefaultBarOpacity else value.coerceIn(0f, 1f)

/** A text size from storage, as a multiple of the one the text starts with. A pinch stays well within these limits. */
fun usableTextScale(value: Float): Float = if (value.isNaN() || value <= 0f) 1f else value.coerceIn(.25f, 4f)
