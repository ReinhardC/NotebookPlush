package com.notebookplush.model

import kotlin.math.max
import kotlin.math.min

/**
 * The handle of a scrollbar beside a view that is [height] high and scrolls by up to [most]. The bar runs over
 * [room] pixels from [top], the part of the view that nothing covers, and the handle is at least [shortest] long
 * where there is space for that.
 */
class ScrollbarHandle(private val top: Float, private val room: Float, height: Int, private val most: Int, shortest: Float) {
    val length = max(room * height / (height + most), min(shortest, room / 2))

    /** Where the handle begins with the text scrolled by [scroll]. */
    fun start(scroll: Int): Float = top + (room - length) * (scroll.toFloat() / most).coerceIn(0f, 1f)

    /** How far the text scrolls for each pixel the handle moves. */
    val pace = most / (room - length)

    /** How long the handle would be with the same way to go in a bar as long as the whole view. */
    val lengthInFullBar = height - (room - length)
}
