package com.notebookplush.model

import kotlin.math.roundToInt

/**
 * The editor as the split view sees it when both panes scroll together. Places are in pixels
 * from the top of the text's scrolling area, its margins included; lines count from 0.
 */
interface SourcePane {
    /** Whether a finger is dragging a selection, which scrolling must not take over. */
    val selecting: Boolean
    /** Whether the text is still coasting after a flick. */
    val coasting: Boolean
    val scroll: Int
    val scrollMax: Int
    /** The part of the pane the bars leave clear, from its top edge. */
    val clearTop: Int
    val clearBottom: Int

    fun lineAt(place: Float): Int
    /** Where [line] begins, or where the text ends for a line past the last. */
    fun lineTop(line: Int): Float
    fun scrollBy(distance: Int)
    fun fling(velocity: Float)
    /** Moves smoothly to the start or the end of the text. */
    fun goTo(end: DocumentEnd)

    /** The place the text shows from. One it was put at stays the same until the text is scrolled or edited. */
    val place: LinePlace
    /**
     * Puts the text at [place] at once, also while the pane is out of sight. Null is for a pane that is about
     * to be laid out anew: it stays at the place it was last put at, or else where it is, but for a caret in
     * view, which stays in view.
     */
    fun show(place: LinePlace?)
}

/**
 * A place in the text that holds for any width: [share] of the way from the top of line [from] to that of
 * line [to]. A pane shows from a place that is where the first line begins when nothing is scrolled.
 */
data class LinePlace(val from: Int, val to: Int, val share: Float) {
    companion object {
        val Top = LinePlace(0, 0, 0f)
        /** As far down as the text goes. */
        val End = LinePlace(Int.MAX_VALUE, Int.MAX_VALUE, 0f)
    }
}

/** The place that [source] shows from, by how far it is scrolled. */
fun placeOf(source: SourcePane): LinePlace {
    if (source.scroll <= 0) return LinePlace.Top
    val at = source.scroll + source.lineTop(0)
    val line = source.lineAt(at)
    return LinePlace(line, line + 1, shareOf(at, source.lineTop(line), source.lineTop(line + 1)))
}

/** How far [source] is to be scrolled to show from [place], as far as it goes. */
fun scrollFor(source: SourcePane, place: LinePlace): Int {
    val from = source.lineTop(place.from)
    val at = from + place.share * (source.lineTop(place.to) - from)
    return (at - source.lineTop(0)).roundToInt().coerceIn(0, source.scrollMax.coerceAtLeast(0))
}

enum class DocumentEnd { Top, Bottom }

/** A block of the document that the preview shows as its item [item]: lines [start] up to, not including, [end]. */
data class SourceBlock(val item: Int, val start: Int, val end: Int)

/**
 * A place in the document both panes can find: [share] of the way through the block at [block],
 * or with [after], through the space between it and the next.
 */
data class SharedPlace(val block: Int, val share: Float, val after: Boolean = false)

/** The offset each line of [text] starts at. Lines end as the editor ends them: with \n, \r\n, or \r. */
fun lineStarts(text: String): List<Int> {
    val starts = arrayListOf(0)
    for (at in text.indices) {
        val ends = text[at] == '\n' || text[at] == '\r' && (at + 1 == text.length || text[at + 1] != '\n')
        if (ends) starts += at + 1
    }
    return starts
}

/**
 * How far down the view the place is that both panes keep level, 0 at its top to 1 at its
 * bottom. It moves down as the source is scrolled, so that both reach their start and their
 * end together however much longer one is than the other.
 */
fun levelAt(scroll: Int, scrollMax: Int): Float =
    if (scrollMax <= 0) 0f else (scroll.toFloat() / scrollMax).coerceIn(0f, 1f)

/** What the source shows at its level place, or null when the document has no [blocks]. */
fun levelPlace(source: SourcePane, blocks: List<SourceBlock>): SharedPlace? {
    if (blocks.isEmpty()) return null
    val level = levelAt(source.scroll, source.scrollMax)
    return sharedPlace(source.scroll + source.clearTop + level * (source.clearBottom - source.clearTop), blocks, source::lineTop)
}

/**
 * [place] among the [blocks], or null when there are none. [lineTop] tells where a line begins, by which a
 * line that takes more rows counts for more; without it, all lines count the same.
 */
fun sharedPlace(place: LinePlace, blocks: List<SourceBlock>, lineTop: (Int) -> Float = Int::toFloat): SharedPlace? {
    if (blocks.isEmpty()) return null
    val from = lineTop(place.from)
    return sharedPlace(from + place.share * (lineTop(place.to) - from), blocks, lineTop)
}

private fun sharedPlace(at: Float, blocks: List<SourceBlock>, lineTop: (Int) -> Float): SharedPlace {
    var low = 0
    var high = blocks.size - 1
    while (low < high) {
        val middle = (low + high + 1) / 2
        if (lineTop(blocks[middle].start) <= at) low = middle else high = middle - 1
    }
    val block = blocks[low]
    val end = lineTop(block.end)
    if (at < end) return SharedPlace(low, shareOf(at, lineTop(block.start), end))
    val next = blocks.getOrNull(low + 1) ?: return SharedPlace(low, 1f)
    return SharedPlace(low, shareOf(at, end, lineTop(next.start)), after = true)
}

/** A row in the preview, which shows the document's item [item]: how far its [top] is below the place the preview shows from. */
data class PreviewRow(val item: Int, val top: Int, val height: Int)

/** The place that a preview shows from which has these [rows] in view, in order, and among them some of the [blocks]. */
fun placeOf(rows: List<PreviewRow>, blocks: List<SourceBlock>): LinePlace {
    val byItem = blocks.associateBy { it.item }
    for (row in rows) {
        val block = byItem[row.item] ?: continue
        if (row.top + row.height <= 0) continue
        return if (row.top >= 0) LinePlace(block.start, block.start, 0f)
        else LinePlace(block.start, block.end, -row.top.toFloat() / row.height)
    }
    return LinePlace.End
}

private fun shareOf(place: Float, from: Float, to: Float): Float =
    if (to <= from) 0f else ((place - from) / (to - from)).coerceIn(0f, 1f)
