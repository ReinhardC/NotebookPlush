package com.notebookplush.model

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
    val place = source.scroll + source.clearTop + level * (source.clearBottom - source.clearTop)
    val line = source.lineAt(place)
    var low = 0
    var high = blocks.size - 1
    while (low < high) {
        val middle = (low + high + 1) / 2
        if (blocks[middle].start <= line) low = middle else high = middle - 1
    }
    val block = blocks[low]
    val end = source.lineTop(block.end)
    if (place < end) return SharedPlace(low, shareOf(place, source.lineTop(block.start), end))
    val next = blocks.getOrNull(low + 1) ?: return SharedPlace(low, 1f)
    return SharedPlace(low, shareOf(place, end, source.lineTop(next.start)), after = true)
}

private fun shareOf(place: Float, from: Float, to: Float): Float =
    if (to <= from) 0f else ((place - from) / (to - from)).coerceIn(0f, 1f)
