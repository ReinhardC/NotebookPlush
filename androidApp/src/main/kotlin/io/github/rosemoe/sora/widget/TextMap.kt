package io.github.rosemoe.sora.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import com.notebookplush.model.TextMapScale
import com.notebookplush.model.mapRow
import com.notebookplush.model.wordsOf
import io.github.rosemoe.sora.util.IntPair
import io.github.rosemoe.sora.util.LongArrayList
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

/**
 * The whole text in miniature, for beside the scrollbar while it is dragged: very faint, with the words
 * standing out that the search has found, and a box around the part in view. It is on a strip
 * that joins the two bars in their own color, reaches the right edge behind the scrollbar, and is wide
 * enough to be seen beside the finger on the scrollbar.
 *
 * Sora has a map of its own, but its rows have a fixed height, so of a longer text it shows a part.
 */
internal class TextMap(private val editor: InsetCodeEditor) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG)
    private val panel = RectF()
    private val view = RectF()

    /** The text and its matches, drawn once for a drag, and what they were drawn from. */
    private var picture: Bitmap? = null
    private var pictureOf = emptyList<Any?>()

    /** Draws the strip and the map on it, clear of the scrollbar, which goes over the strip. */
    fun draw(canvas: Canvas) {
        val dp = editor.dpUnit
        val rows = editor.layout?.rowCount ?: 0
        panel.set(ceil(editor.width - min(dp * 150, editor.width * .45f)), editor.obscuredTop.toFloat(),
            editor.width.toFloat(), (editor.height - editor.obscuredBottom).toFloat())
        if (panel.height() <= 0) return
        paint.color = editor.barColor
        canvas.drawRect(panel, paint)
        panel.set(panel.left + dp * 6, panel.top + dp * 6, panel.right - dp * (ScrollbarWidth + 6), panel.bottom - dp * 6)
        if (rows == 0 || panel.width() < dp * 16 || panel.height() < dp * 40) return
        val scale = TextMapScale(editor.getRowTop(0).toFloat(), rows * editor.rowHeight.toFloat(), panel.height())

        val top = scale.at((editor.offsetY + editor.obscuredTop).toFloat())
        val bottom = scale.at((editor.offsetY + editor.height - editor.obscuredBottom).toFloat())
        // In a very long text the part in view is next to nothing; the box can still be seen.
        val more = max(0f, dp * 6 - (bottom - top)) / 2
        view.set(panel.left - dp * 2, panel.top + top - more, panel.right + dp * 2, panel.top + bottom + more)
        paint.shade(EditorColorScheme.TEXT_NORMAL, 0x24)
        canvas.drawRoundRect(view, dp * 3, dp * 3, paint)
        canvas.drawBitmap(picture(scale), panel.left, panel.top, null)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = dp
        paint.shade(EditorColorScheme.TEXT_NORMAL, 0x70)
        canvas.drawRoundRect(view, dp * 3, dp * 3, paint)
        paint.style = Paint.Style.FILL
    }

    /** Lets go of the picture, once the scrollbar is no longer held. */
    fun drop() {
        picture = null
        pictureOf = emptyList()
    }

    private fun picture(scale: TextMapScale): Bitmap {
        val searcher = editor.searcher
        val found: LongArrayList? = if (searcher.hasQuery() && searcher.isResultValid()) searcher.lastResults else null
        val of = listOf(editor.text.documentVersion, editor.text.length, editor.layout.layoutHeight, panel.width(), panel.height(), found)
        picture?.let { if (of == pictureOf) return it }
        val drawn = Bitmap.createBitmap(ceil(panel.width()).toInt(), ceil(panel.height()).toInt(), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(drawn)
        ink.typeface = editor.typefaceText
        ink.textSize = editor.textSizePx
        val letter = ink.measureText("0") * scale.scale
        val narrowest = editor.dpUnit * 1.5f
        // Shrunk as much in width as in height, a long text would be a thin strip. Its letters could not be read either.
        val letters = letter >= narrowest
        if (letters) drawLetters(canvas, scale, letter) else drawWords(canvas, scale, narrowest)
        found?.let { drawFoundWords(canvas, it, scale, max(letter, narrowest), letters) }
        picture = drawn
        pictureOf = of
        return drawn
    }

    private fun drawLetters(canvas: Canvas, scale: TextMapScale, column: Float) {
        ink.textSize = editor.textSizePx * scale.scale
        ink.shade(EditorColorScheme.TEXT_NORMAL, 0x58)
        val baseline = editor.getRowBaseline(0) * scale.scale
        eachRow(canvas, scale, column) { top, row -> canvas.drawText(row, 0f, top + baseline, ink) }
    }

    /** A bar for each word, for a text too long to show its letters. */
    private fun drawWords(canvas: Canvas, scale: TextMapScale, column: Float) {
        ink.shade(EditorColorScheme.TEXT_NORMAL, 0x38)
        val thickness = max(editor.rowHeight * scale.scale * .7f, 1f)
        eachRow(canvas, scale, column) { top, row ->
            for (word in wordsOf(row)) canvas.drawRect(word.first * column, top, (word.last + 1) * column, top + thickness, ink)
        }
    }

    private inline fun eachRow(canvas: Canvas, scale: TextMapScale, column: Float, draw: (top: Float, row: String) -> Unit) {
        val layout = editor.layout
        val columns = ceil(canvas.width / column).toInt()
        for (index in 0 until layout.rowCount step scale.step(editor.rowHeight)) {
            val row = layout.getRowAt(index)
            draw(scale.at(editor.getRowTop(index).toFloat()),
                mapRow(editor.text.getLine(row.lineIndex), row.startColumn, row.endColumn, editor.tabWidth, columns))
        }
    }

    /**
     * Writes the [found] words again where they are, large enough to read also where the text itself is only bars.
     * One that begins beyond the map's right edge goes at the edge. One that would cover another is left out, as
     * its place is marked already.
     */
    private fun drawFoundWords(canvas: Canvas, found: LongArrayList, scale: TextMapScale, column: Float, letters: Boolean) {
        val layout = editor.layout
        val text = editor.text
        val columns = ceil(canvas.width / column).toInt()
        val shrunk = editor.textSizePx * scale.scale
        val size = max(shrunk, editor.dpUnit * SmallestFoundWord)
        // One that is larger than the text around it grows from its middle, about a third of its size above the baseline.
        val baseline = editor.getRowBaseline(0) * scale.scale + (size - shrunk) / 3
        val drawn = ArrayList<RectF>()
        ink.textSize = size
        ink.strokeJoin = Paint.Join.ROUND
        eachMatch(found, scale) { start, end ->
            val first = text.indexer.getCharPosition(start)
            val (firstLine, firstColumn) = first.line to first.column
            val last = text.indexer.getCharPosition(end)
            val (lastLine, lastColumn) = last.line to last.column
            // One that is wrapped goes on in the next row.
            for (index in layout.getRowIndexForPosition(start)..layout.getRowIndexForPosition(end)) {
                val row = layout.getRowAt(index)
                val from = if (row.lineIndex == firstLine) max(firstColumn, row.startColumn) else row.startColumn
                val to = if (row.lineIndex == lastLine) min(lastColumn, row.endColumn) else row.endColumn
                if (from >= to) continue
                val line = text.getLine(row.lineIndex)
                val word = mapRow(line, from, to, editor.tabWidth, columns)
                val before = mapRow(line, row.startColumn, from, editor.tabWidth, columns)
                val width = ink.measureText(word)
                val place = if (letters) ink.measureText(before) * shrunk / size else before.length * column
                val left = min(place, canvas.width - min(width, canvas.width / 2f))
                val bottom = (scale.at(editor.getRowTop(index).toFloat()) + baseline)
                    .coerceIn(size * .8f, canvas.height - size * .25f)
                val spot = RectF(left, bottom - size * .7f, left + width, bottom)
                val covers = drawn.asReversed().asSequence().takeWhile { it.bottom > spot.top }
                    .any { it.left < spot.right - 1 && spot.left < it.right - 1 }
                if (covers) continue
                drawn += spot
                if (!editor.colorScheme.isDark) {
                    ink.style = Paint.Style.STROKE
                    ink.strokeWidth = size * .3f
                    ink.shade(EditorColorScheme.TEXT_NORMAL, EdgeOpacity)
                    canvas.drawText(word, left, bottom, ink)
                }
                ink.style = Paint.Style.FILL_AND_STROKE
                ink.strokeWidth = size * .06f
                ink.color = MatchColor
                canvas.drawText(word, left, bottom, ink)
            }
        }
        ink.style = Paint.Style.FILL
    }

    private inline fun eachMatch(found: LongArrayList, scale: TextMapScale, draw: (start: Int, end: Int) -> Unit) {
        var pixel = -1
        var here = 0
        for (at in 0 until found.size()) {
            val match = found.get(at)
            val start = IntPair.getFirst(match)
            val end = IntPair.getSecond(match)
            if (end > editor.text.length) break
            val top = scale.at(editor.getRowTop(editor.layout.getRowIndexForPosition(start)).toFloat()).toInt()
            if (top != pixel) {
                pixel = top
                here = 0
            } else if (++here > MostMatchesInAPixel) continue
            draw(start, end)
        }
    }

    private fun Paint.shade(id: Int, opacity: Int) {
        color = editor.colorScheme.getColor(id)
        alpha = opacity
    }

    private companion object {
        /** A bright yellow, which in light mode gets a dark edge, as it would be lost on the light strip. */
        const val MatchColor = 0xFFFFF200.toInt()
        const val EdgeOpacity = 0xD8
        /** The smallest text size of a found word, in dp. */
        const val SmallestFoundWord = 5
        /** In a long text thousands of matches can share a pixel's height. */
        const val MostMatchesInAPixel = 30
    }
}
