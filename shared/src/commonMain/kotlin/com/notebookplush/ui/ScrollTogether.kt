package com.notebookplush.ui

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.stopScroll
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import com.notebookplush.model.DocumentEnd
import com.notebookplush.model.SharedPlace
import com.notebookplush.model.SourceBlock
import com.notebookplush.model.SourcePane
import com.notebookplush.model.levelAt
import com.notebookplush.model.levelPlace
import com.notebookplush.model.lineStarts
import com.notebookplush.model.blockAt
import org.intellij.markdown.MarkdownTokenTypes
import org.intellij.markdown.ast.ASTNode
import kotlinx.coroutines.launch
import kotlin.math.abs

/** How long the preview takes to come level with the source when the two start out apart. */
private const val CatchUpNanos = 200_000_000L

/**
 * Scrolls the source and the preview as one while a finger is on each: the source by the
 * finger, and the preview to whatever the source shows, until the source has come to rest.
 */
@Stable
internal class ScrollTogether(private val source: () -> SourcePane?) {
    /** Counts the times the panes were joined; the preview starts to follow at each. */
    var joined by mutableIntStateOf(0)
        private set

    /** Whether the preview has a use of its own for touches, as while a picture is zoomed. */
    var previewBusy: () -> Boolean = { false }

    /** The source to follow, while the panes are joined. */
    var leader: SourcePane? = null
        private set
    private var held = false
    private var rest = 0f

    /** Whether the source may still move. */
    val moving: Boolean get() = held || leader?.coasting == true

    fun join(): Boolean {
        val pane = source()?.takeIf { !it.selecting && !previewBusy() } ?: return false
        leader = pane
        held = true
        rest = 0f
        joined++
        return true
    }

    fun scroll(distance: Float) {
        rest += distance
        val whole = rest.toInt()
        rest -= whole
        if (whole != 0) leader?.scrollBy(whole)
    }

    fun release(velocity: Float) {
        if (!held) return
        held = false
        if (velocity != 0f) leader?.fling(velocity)
    }

    /** Lets the preview go its own way again. */
    fun part() {
        held = false
        leader = null
    }

    /** Moves the preview to an end of the document; null while none shows. */
    var previewGoTo: ((DocumentEnd) -> Unit)? = null

    /** Moves the preview, if it shows, and the source, if [sourceShows], to an [end] of the document. */
    fun goTo(end: DocumentEnd, sourceShows: Boolean) {
        part()
        if (sourceShows) source()?.goTo(end)
        previewGoTo?.invoke(end)
    }
}

internal enum class TouchedPane { Source, Preview }

private class PaneFinger(val pane: TouchedPane?, var travel: Offset = Offset.Zero)

/**
 * Watches both panes for a finger in each, and once one of the two has clearly moved up or
 * down scrolls them [together]. It sees every touch before the panes do and takes none until
 * then, so everything one pane does alone, or with two fingers of its own, stays as it is.
 * [paneAt] tells which pane a place is in, and is null on the divider.
 */
internal fun Modifier.scrollsTogether(together: ScrollTogether, paneAt: (Offset) -> TouchedPane?): Modifier = pointerInput(together) {
    awaitEachGesture {
        val fingers = HashMap<PointerId, PaneFinger>()
        fun land(change: PointerInputChange) {
            fingers[change.id] = PaneFinger(if (change.type == PointerType.Touch) paneAt(change.position) else null)
            fingers.values.forEach { it.travel = Offset.Zero }
        }
        land(awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial))
        together.part()
        val speed = VelocityTracker()
        var driver: PointerId? = null
        try {
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { change ->
                    if (change.changedToDownIgnoreConsumed()) land(change)
                    else fingers[change.id]?.let { it.travel += change.positionChangeIgnoreConsumed() }
                }
                if (driver == null) {
                    driver = driverOf(event.changes.filter { it.pressed }.map { it.id }, fingers, viewConfiguration.touchSlop)
                        ?.takeIf { together.join() }
                } else event.changes.firstOrNull { it.id == driver }?.let { finger ->
                    speed.addPointerInputChange(finger)
                    together.scroll(-finger.positionChangeIgnoreConsumed().y)
                    // Whatever the other finger does now, it has nothing left to scroll.
                    if (!finger.pressed) together.release(-speed.calculateVelocity().y)
                }
                if (driver != null) event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        } finally {
            if (driver != null) together.release(0f)
        }
    }
}

/**
 * The finger to scroll by, once there is exactly one in each pane and either has moved up or
 * down by more than [slop]: the one on the source, unless only the other is moving.
 */
private fun driverOf(down: List<PointerId>, fingers: Map<PointerId, PaneFinger>, slop: Float): PointerId? {
    if (down.size != 2) return null
    val onSource = down.singleOrNull { fingers[it]?.pane == TouchedPane.Source } ?: return null
    val onPreview = down.singleOrNull { fingers[it]?.pane == TouchedPane.Preview } ?: return null
    fun travel(finger: PointerId) = fingers.getValue(finger).travel
    if (listOf(onSource, onPreview).none { abs(travel(it).y) > slop && abs(travel(it).y) > abs(travel(it).x) }) return null
    return if (abs(travel(onSource).y) > slop / 2) onSource else onPreview
}

/** Keeps [list], which shows [blocks] of [content] as its items, level with the source while the panes are joined. */
@Composable
internal fun FollowSource(together: ScrollTogether, content: String, blocks: List<ASTNode>, list: LazyListState) {
    val shown = remember(content, blocks) { sourceBlocks(content, blocks) }
    LaunchedEffect(together, together.joined, shown) {
        if (together.leader == null) return@LaunchedEffect
        list.stopScroll(MutatePriority.UserInput)
        var last = withFrameNanos { it }
        val level = last + CatchUpNanos
        do {
            val source = together.leader ?: break
            val settled = !together.moving
            val now = withFrameNanos { it }
            levelPlace(source, shown)?.let { place ->
                val layout = list.layoutInfo
                val target = levelAt(source.scroll, source.scrollMax) * (layout.viewportEndOffset - layout.afterContentPadding)
                val at = list.placeOf(place, shown)
                if (at == null) list.requestScrollToItem(shown[place.block].item, -target.toInt())
                else {
                    val part = if (now >= level) 1f else (now - last).toFloat() / (level - last)
                    list.dispatchRawDelta((at - target) * part)
                }
            }
            last = now
        } while (!settled || now < level)
        // At rest and level: from here an edit must not bring the preview back to the source.
        if (!together.moving) together.part()
    }
}

/** Lets [together] move [list], the preview's, to the ends of the document. */
@Composable
internal fun GoToEnds(together: ScrollTogether, list: LazyListState) {
    val scope = rememberCoroutineScope()
    DisposableEffect(together, list) {
        together.previewGoTo = { end -> if (!together.previewBusy()) scope.launch { list.animateToEnd(end) } }
        onDispose { together.previewGoTo = null }
    }
}

private suspend fun LazyListState.animateToEnd(end: DocumentEnd) {
    if (end == DocumentEnd.Top) return animateScrollToItem(0)
    animateScrollToItem((layoutInfo.totalItemsCount - 1).coerceAtLeast(0))
    // That shows the last block from its start, and it may be taller than the pane.
    val last = layoutInfo.visibleItemsInfo.lastOrNull() ?: return
    val below = last.offset + last.size - (layoutInfo.viewportEndOffset - layoutInfo.afterContentPadding)
    if (below > 0) animateScrollBy(below.toFloat())
}

/** Where [place] is in the list's view, if the list has it laid out. */
private fun LazyListState.placeOf(place: SharedPlace, blocks: List<SourceBlock>): Float? {
    val rows = layoutInfo.visibleItemsInfo
    val row = rows.firstOrNull { it.index == blocks[place.block].item } ?: return null
    if (!place.after) return row.offset + row.size * place.share
    val end = (row.offset + row.size).toFloat()
    val next = blocks.getOrNull(place.block + 1)?.let { after -> rows.firstOrNull { it.index == after.item } } ?: return end
    return end + (next.offset - end) * place.share
}

/** The lines each of the document's [blocks] is written on. Line ends between blocks are items too, but not places to go by. */
private fun sourceBlocks(content: String, blocks: List<ASTNode>): List<SourceBlock> {
    val starts = lineStarts(content)
    return blocks.mapIndexedNotNull { item, node ->
        if (node.type == MarkdownTokenTypes.EOL || node.type == MarkdownTokenTypes.WHITE_SPACE) null
        else SourceBlock(item, blockAt(starts, node.startOffset), blockAt(starts, maxOf(node.startOffset, node.endOffset - 1)) + 1)
    }
}
