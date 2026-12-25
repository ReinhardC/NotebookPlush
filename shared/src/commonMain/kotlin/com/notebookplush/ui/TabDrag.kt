package com.notebookplush.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.notebookplush.model.draggedPlace
import com.notebookplush.model.edgeScroll
import com.notebookplush.model.tabStarts
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt

/** This near to an end of the row a held tab scrolls it, and at the very end this far in a second. */
private val EdgeMargin = 40.dp
private val EdgeSpeed = 560.dp
/** A tab on the way to its place covers about two thirds of what is left in this many seconds. */
private const val GlideTime = .06f

/**
 * Dragging a tab along the others in a row that scrolls. The held tab stays with the finger, and
 * takes its new place in the order as soon as it is nearest to it, while the others glide out of
 * its way. Let go, it glides to its place itself.
 *
 * Everything is counted in pixels from the side the row starts on, which is the right one where
 * text runs from right to left.
 */
@Stable
internal class TabDrag(
    private val scroll: ScrollState,
    density: Density,
    gap: Dp,
    /** The tabs that can be dragged, in their order. */
    private val tabs: () -> List<Long>,
    /** Puts a tab at a place in that order. */
    private val onMove: (Long, Int) -> Unit,
) {
    private val gap = with(density) { gap.roundToPx() }
    private val margin = with(density) { EdgeMargin.toPx() }
    private val speed = with(density) { EdgeSpeed.toPx() }
    private val widths = mutableStateMapOf<Long, Int>()
    /** Where the tabs are seen to start, while that can be somewhere else than at their places. */
    private val shown = mutableStateMapOf<Long, Float>()
    private var held: Long? = null
    /** The finger in the visible part of the row, and on the held tab. */
    private var finger = 0f
    private var grip = 0f

    /** The tab that is in the hand, or on the way from there to its place. It is in front of the others. */
    var lifted by mutableStateOf<Long?>(null)
        private set

    /** Counts the times a tab was taken hold of; [run] has to start at each. */
    var taken by mutableIntStateOf(0)
        private set

    fun measured(id: Long, width: Int) { widths[id] = width }

    /** Where the places of the tabs start. */
    fun starts(): List<Int> = tabStarts(tabs().map { widths[it] ?: 0 }, gap)

    /** How far from its place, which starts at [start], a tab is seen. */
    fun offset(id: Long, start: Int): Int = shown[id]?.let { (it - start).roundToInt() } ?: 0

    /** Takes hold of a tab [grip] from its start, unless it is the only one or another is held already. */
    fun take(id: Long, grip: Float): Boolean {
        val place = tabs().indexOf(id)
        if (held != null || place < 0 || tabs().size < 2) return false
        held = id
        lifted = id
        this.grip = grip
        finger = (shown[id] ?: starts()[place].toFloat()) + grip - scroll.value
        taken++
        return true
    }

    fun moveBy(distance: Float) { finger += distance }

    fun drop() { held = null }

    /** Moves the tabs, frame by frame, until the last one is at its place. */
    suspend fun run() {
        if (lifted == null) return
        var last = withFrameNanos { it }
        while (lifted != null) withFrameNanos { now ->
            step((now - last) / 1e9f)
            last = now
        }
    }

    private fun step(seconds: Float) {
        val order = tabs()
        val starts = starts()
        val from = order.indexOf(held)
        var settled = from < 0
        order.forEachIndexed { index, id ->
            if (index == from) return@forEachIndexed
            val left = (shown[id] ?: starts[index].toFloat()) - starts[index]
            shown[id] = starts[index] + left * exp(-seconds / GlideTime)
            if (abs(left) >= .5f) settled = false
        }
        if (from >= 0) {
            val id = order[from]
            val all = order.map { widths[it] ?: 0 }
            scroll.dispatchRawDelta(edgeScroll(finger, scroll.viewportSize.toFloat(), margin) * speed * seconds)
            val end = (starts.last() + all.last() - all[from]).toFloat()
            val start = (finger + scroll.value - grip).coerceIn(0f, end)
            shown[id] = start
            val place = draggedPlace(start, all.filterIndexed { index, _ -> index != from }, gap)
            if (place != from) onMove(id, place)
        }
        if (settled) {
            shown.clear()
            lifted = null
        }
    }
}

/**
 * Lets the tab [id] be dragged. The mouse takes it along at once. A finger that moves at once
 * scrolls the row, so it has to hold the tab first; that opens the tab's menu, which [menuOpen]
 * tells, and [onTaken] is to close it again when the finger then moves on. This has to come
 * before the clickable it goes with, to keep the drag from it.
 */
@Composable
internal fun Modifier.tabDrag(drag: TabDrag, id: Long, menuOpen: () -> Boolean, onTaken: () -> Unit): Modifier {
    val open by rememberUpdatedState(menuOpen)
    val taken by rememberUpdatedState(onTaken)
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    return pointerInput(drag, id, mirrored) {
        awaitEachGesture {
            val down = awaitFirstDown(pass = PointerEventPass.Initial)
            val mouse = down.type == PointerType.Mouse
            if (mouse && !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
            // Where the pointer was when it could first drag the tab: a finger moves a little as it holds.
            var from = if (mouse) down.position.x else null
            var dragging = false
            try {
                while (true) {
                    val change = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                    if (from == null && open()) from = change.previousPosition.x
                    // Neither does the row scroll under the open menu, nor is the end of a drag a tap.
                    if (dragging || open()) change.consume()
                    if (!change.pressed) break
                    if (dragging) {
                        val by = change.positionChangeIgnoreConsumed().x
                        drag.moveBy(if (mirrored) -by else by)
                    } else if (from != null && abs(change.position.x - from) > viewConfiguration.touchSlop) {
                        val x = change.position.x
                        dragging = drag.take(id, if (mirrored) size.width - x else x)
                        if (dragging) { change.consume(); taken() }
                    }
                }
            } finally {
                if (dragging) drag.drop()
            }
        }
    }
}
