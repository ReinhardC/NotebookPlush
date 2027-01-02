package com.notebookplush.ui

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.notebookplush.model.LeastPageZoom
import com.notebookplush.model.ListScroll
import com.notebookplush.model.MostPageZoom
import com.notebookplush.model.pageEdge
import com.notebookplush.model.pinchedEdge
import com.notebookplush.model.pinchedScroll
import com.notebookplush.model.throwsPage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

@Composable
internal fun rememberPageZoom(list: LazyListState): PageZoom {
    val scope = rememberCoroutineScope()
    val decay = rememberSplineBasedDecay<Offset>()
    val density = LocalDensity.current
    return remember(list, scope, decay, density) { PageZoom(list, scope, decay, density) }
}

/**
 * Pinch-zoom for the preview's page, which [list] holds. A pinch magnifies all of it around the
 * fingers, and it stays as it is let go, to be dragged about in every direction. A tap, pinching
 * it small again, or Back returns it to its size. Whatever a touch does in the page it still does
 * in a magnified one: links open, boxes are ticked and words are held.
 *
 * The list is laid out only as tall as the part of it that shows, and drawn larger. So it goes up
 * and down by scrolling as it always does, and all that reads or moves its place needs to know
 * nothing of the zoom. Only sideways does the page move by itself.
 *
 * Positions are in the coordinates of the pane, in pixels.
 */
@Stable
internal class PageZoom(private val list: LazyListState, private val scope: CoroutineScope,
    private val decay: DecayAnimationSpec<Offset>, private val density: Density) {
    /** How many times its size the page is shown. */
    var scale by mutableFloatStateOf(1f)
        private set

    val zoomed: Boolean by derivedStateOf { scale > 1f }

    /** The left edge of the page, which is off the pane where that shows a part further right. */
    private var left by mutableFloatStateOf(0f)

    /** What the list is scrolled short of, as it scrolls by whole pixels of its own. */
    private var rest by mutableFloatStateOf(0f)

    /** The space above the first row and below the last, for the bars drawn over the page. It is not magnified. */
    var top by mutableStateOf(0.dp)
    var bottom by mutableStateOf(0.dp)
    private var width = 0f
    private var motion: Job? = null

    /** Whether the page is on its way back to its size, which no touch interrupts. */
    var closing = false
        private set

    /** Whether the page moves by itself. */
    val moving: Boolean get() = motion?.isActive == true

    /** The list's space around its rows, [side] on the left and right. */
    fun padding(side: Dp): PaddingValues = object : PaddingValues {
        // Read as the list is laid out, so that a pinch does not compose it anew.
        override fun calculateTopPadding() = with(density) { rowsFrom().toDp() }
        override fun calculateBottomPadding() = bottom / scale
        override fun calculateLeftPadding(layoutDirection: LayoutDirection) = side
        override fun calculateRightPadding(layoutDirection: LayoutDirection) = side
    }

    /** Where the first row starts in the list, a whole pixel of it. */
    private fun rowsFrom(): Int = (topEdge / scale).roundToInt()
    private val topEdge: Float get() = with(density) { top.roundToPx().toFloat() }

    /** Lays the list out as tall as what shows of it, and draws that as large as the pane. */
    fun magnify(): Modifier = Modifier.clipToBounds().layout { measurable, constraints ->
        val scale = scale
        width = constraints.maxWidth.toFloat()
        val page = measurable.measure(Constraints.fixed(constraints.maxWidth, ceil(constraints.maxHeight / scale).toInt()))
        layout(constraints.maxWidth, constraints.maxHeight) {
            if (scale == 1f) page.place(0, 0)
            else page.placeWithLayer(0, 0) {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = scale
                scaleY = scale
                translationX = pageEdge(left, scale, width)
                // At its end the list has nothing further on.
                translationY = topEdge - rowsFrom() * scale - if (list.canScrollForward) rest * scale else 0f
            }
        }
    }

    /**
     * A step of a pinch: what was under the fingers' middle stays under it. With the last finger
     * off there is no middle, and nothing to do.
     */
    fun pinch(centroid: Offset, pan: Offset, zoom: Float) {
        if (centroid.isSpecified) show((scale * zoom).coerceIn(1f, MostPageZoom), centroid - pan, centroid)
    }

    /** Shows the page [next] times its size, with what was at [from] at [to]. */
    private fun show(next: Float, from: Offset, to: Offset) {
        left = pinchedEdge(pageEdge(left, scale, width), scale, next, from.x, to.x, width)
        val scroll = ListScroll(pinchedScroll(list.firstVisibleItemScrollOffset + rest, scale, next, from.y - topEdge, to.y - topEdge))
        scale = next
        rest = if (next == 1f) 0f else scroll.rest
        // Takes effect as the list is laid out at its new height, and stops at its ends.
        list.requestScrollToItem(list.firstVisibleItemIndex, scroll.whole)
    }

    /** Moves the page with a finger, and tells whether it could go any of the way. */
    fun drag(by: Offset): Boolean {
        val before = pageEdge(left, scale, width)
        left = pageEdge(before + by.x, scale, width)
        return scroll(-by.y / scale) || left != before
    }

    private fun scroll(distance: Float): Boolean {
        if (distance == 0f) return false
        if (if (distance > 0) !list.canScrollForward else !list.canScrollBackward && rest == 0f) {
            rest = 0f
            return false
        }
        val scroll = ListScroll(rest + distance)
        val went = if (scroll.whole == 0) 0f else list.dispatchRawDelta(scroll.whole.toFloat())
        // An end came first.
        val stopped = abs(went) < abs(scroll.whole) - .5f
        rest = if (stopped) 0f else scroll.rest
        return !stopped
    }

    /** A new touch stops the page where it is. Tells whether it was moving. */
    fun touch(): Boolean {
        val moved = moving || zoomed && list.isScrollInProgress
        hold()
        if (moved) scope.launch { list.stopScroll(MutatePriority.UserInput) }
        return moved
    }

    private fun hold() {
        motion?.cancel()
        motion = null
    }

    /** The fingers are off: the page goes back to its size if it was hardly larger, and otherwise stays or coasts on at [velocity]. */
    fun release(velocity: Offset, at: Offset) {
        if (scale < LeastPageZoom) return close(at)
        if (velocity.getDistance() <= with(density) { Flick.toPx() }) return
        motion = scope.launch {
            var last = Offset.Zero
            AnimationState(Offset.VectorConverter, last, velocity).animateDecay(decay) {
                val step = value - last
                last = value
                if (step != Offset.Zero && !drag(step)) cancelAnimation()
            }
        }
    }

    /** Returns the page to its size. What is at the height of [at] stays there. */
    fun close(at: Offset) {
        if (!zoomed || closing) return
        hold()
        closing = true
        motion = scope.launch {
            try {
                val from = scale
                val edge = pageEdge(left, scale, width)
                animate(0f, 1f, animationSpec = tween(220)) { part, _ ->
                    show(if (part == 1f) 1f else lerp(from, 1f, part).coerceAtLeast(1f), at, at)
                    left = lerp(edge, 0f, part)
                }
            } finally {
                closing = false
            }
        }
    }

    /** The blocks of the page that scroll sideways by themselves, such as code. */
    private val wide = HashMap<ScrollState, LayoutCoordinates>()

    /** Goes on a block that [scroll] scrolls sideways. At the edge of a magnified page, it can still be. */
    @Composable
    fun scrollsSideways(scroll: ScrollState): Modifier {
        DisposableEffect(scroll) { onDispose { wide -= scroll } }
        return Modifier.onGloballyPositioned { wide[scroll] = it }
    }

    /**
     * Whether a finger that set out from [start] and has moved by [travel] is to scroll a block
     * there, seen from [pane]: it moves sideways, the page cannot go any further that way, and the block can.
     */
    fun leaves(pane: LayoutCoordinates?, start: Offset, travel: Offset): Boolean {
        if (pane == null || !pane.isAttached || abs(travel.x) <= abs(travel.y)) return false
        val edge = pageEdge(left, scale, width)
        if (abs(pageEdge(edge + travel.x, scale, width) - edge) >= 1f) return false
        return wide.any { (scroll, place) ->
            (if (travel.x < 0) scroll.canScrollForward else scroll.canScrollBackward) &&
                place.isAttached && pane.localBoundingBoxOf(place).contains(start)
        }
    }
}

/**
 * The speed, a second, a finger has to leave at to throw the page on. Anything slower leaves
 * it exactly where it was let go, so setting it down never makes it drift.
 */
private val Flick = 300.dp

/** Has Back return a magnified page to its size. */
@Composable
internal fun BackFromZoom(zoom: PageZoom) {
    if (zoom.zoomed) NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) { zoom.close(Offset.Zero) }
}

/**
 * Goes on the preview's list, [top] and [bottom] being how far the bars reach over it. Shows it as
 * [zoom] has it and watches it for the gestures: a pinch, and on a magnified page a drag with a
 * coasting release, and a tap to put it back.
 *
 * It sees every touch before the list does, and takes none until two fingers have clearly moved
 * apart or together, so scrolling with one or two stays as it is. Of a magnified page it takes
 * every drag, and leaves the taps that something in the page has a use for.
 */
@Composable
internal fun Modifier.zooms(zoom: PageZoom, top: Dp, bottom: Dp): Modifier {
    SideEffect { zoom.top = top; zoom.bottom = bottom }
    val pane = remember { arrayOfNulls<LayoutCoordinates>(1) }
    return onGloballyPositioned { pane[0] = it }.pointerInput(zoom) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (down.type == PointerType.Mouse && !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
            val closing = zoom.closing
            // A touch that stops the page does nothing else, and presses nothing in it.
            val caught = !closing && zoom.touch()
            if (closing || caught) down.consume()
            val speed = VelocityTracker()
            var finger: PointerId? = null
            var travel = Offset.Zero
            var spread = 1f
            var middle = down.position
            var taking = false
            var left = false
            var tap = zoom.zoomed && !closing && !caught
            var pinched: Long? = null
            var letGo = down.uptimeMillis
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (closing) {
                    event.changes.forEach { it.consume() }
                    continue
                }
                // Both panes are being scrolled, or a word was held.
                if (event.changes.any { it.isConsumed }) return@awaitEachGesture
                letGo = event.changes.maxOf { it.uptimeMillis }
                val fingers = event.changes.filter { it.pressed }
                if (event.changes.any { it.changedToDownIgnoreConsumed() }) spread = 1f
                if (fingers.size > 1) {
                    finger = null
                    tap = false
                    spread *= event.calculateZoom()
                    if (!taking && (zoom.zoomed ||
                            abs(1f - spread) * event.calculateCentroidSize(useCurrent = false) > viewConfiguration.touchSlop)) {
                        taking = true
                        zoom.touch()
                    }
                    if (taking) {
                        pinched = letGo
                        event.calculateCentroid().let { if (it.isSpecified) middle = it }
                        zoom.pinch(event.calculateCentroid(), event.calculatePan(), event.calculateZoom())
                    }
                } else if (fingers.size == 1 && (taking || zoom.zoomed) && !left) {
                    val only = fingers[0]
                    if (only.id != finger) {
                        finger = only.id
                        speed.resetTracking()
                    }
                    speed.addPointerInputChange(only)
                    travel += only.positionChange()
                    if (!taking && travel.getDistance() > viewConfiguration.touchSlop) {
                        tap = false
                        if (zoom.leaves(pane[0], down.position, travel)) left = true else taking = true
                    }
                    if (taking) zoom.drag(only.positionChange())
                }
                // The lift itself tells a finger that had come to rest from one still moving.
                event.changes.firstOrNull { it.id == finger && it.changedToUpIgnoreConsumed() }?.let { speed.addPointerInputChange(it) }
                if (taking) event.changes.forEach { it.consume() }
                else if (tap && fingers.isEmpty() && letGo - down.uptimeMillis < viewConfiguration.longPressTimeoutMillis) {
                    // A link or a box that was tapped has taken it by now.
                    if (awaitPointerEvent(PointerEventPass.Final).changes.none { it.isConsumed }) zoom.close(down.position)
                }
            } while (event.changes.any { it.pressed })
            if (taking) {
                val velocity = if (finger != null && throwsPage(pinched, letGo)) speed.calculateVelocity() else null
                zoom.release(velocity?.let { Offset(it.x, it.y) } ?: Offset.Zero, middle)
            }
        }
    }.then(remember(zoom) { zoom.magnify() })
}
