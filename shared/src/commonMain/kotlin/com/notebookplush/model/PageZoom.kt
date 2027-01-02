package com.notebookplush.model

import kotlin.math.floor

/**
 * How many times its size the preview's page can be magnified: enough to read a wide table that
 * had to be drawn very small to fit.
 */
const val MostPageZoom = 16f

/** A pinch let go below this puts the page back to its size. */
const val LeastPageZoom = 1.1f

/** How long, in milliseconds, the last finger of a pinch has to go on alone before it can throw the page. */
private const val AloneToThrow = 150L

/**
 * Whether a finger lifted at [letGo] may throw the page on, with the last step of a pinch in
 * the same touch at [pinched], if there was one. The two fingers of a pinch never lift at quite
 * the same moment, and the later one is still moving apart from the other at full speed: that is
 * the end of the pinch, not a flick. Both times are in milliseconds.
 */
fun throwsPage(pinched: Long?, letGo: Long): Boolean = pinched == null || letGo - pinched >= AloneToThrow

/** Where the left edge of a page may be that is magnified [scale] times in a pane [width] wide: the page always fills the pane. */
fun pageEdge(edge: Float, scale: Float, width: Float): Float = edge.coerceIn(minOf(0f, width - width * scale), 0f)

/** The left edge of the page after a pinch from [scale] to [next] that moved the fingers' middle [from] one place [to] another. */
fun pinchedEdge(edge: Float, scale: Float, next: Float, from: Float, to: Float, width: Float): Float =
    pageEdge(to - (from - edge) / scale * next, next, width)

/**
 * How far the list is scrolled after that pinch, when it was scrolled by [scroll], so that what was
 * under the fingers still is. [from] and [to] count from where the list's first row starts unscrolled.
 */
fun pinchedScroll(scroll: Float, scale: Float, next: Float, from: Float, to: Float): Float = scroll + from / scale - to / next

/**
 * A distance to scroll a list by, which only takes [whole] pixels of its own. Magnified, one of
 * those is several on the screen, so the page is drawn [rest] further on, from 0 up to 1.
 */
class ListScroll(distance: Float) {
    val whole: Int = floor(distance).toInt()
    val rest: Float = distance - whole
}
