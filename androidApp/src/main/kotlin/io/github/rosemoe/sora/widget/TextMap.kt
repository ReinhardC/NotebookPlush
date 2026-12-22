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
 * The whole text in miniature, for beside the scrollbar while it is dragged: very faint, with the places
 * standing out where the search has found something, and a box around the part in view. It fits between
 * the bars and is wide enough to be seen beside the finger on the scrollbar.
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

    /** Draws the map to the left of the scrollbar, which begins at [scrollbar]. */
    fun draw(canvas: Canvas, scrollbar: Float) {
        val dp = editor.dpUnit
        val rows = editor.layout?.rowCount ?: 0
        panel.set(editor.width - min(dp * 150, editor.width * .45f), editor.obscuredTop + dp * 8,
            scrollbar - dp * 6, editor.height - editor.obscuredBottom - dp * 8)
        if (rows == 0 || panel.width() < dp * 24 || panel.height() < dp * 48) return
        val dark = editor.colorScheme.isDark
        paint.shade(if (dark) EditorColorScheme.WHOLE_BACKGROUND else EditorColorScheme.CURRENT_LINE, 0xFF)
        canvas.drawRoundRect(panel, dp * 6, dp * 6, paint)
        if (dark) {
            // About half as bright as the page.
            paint.color = 0x78000000
            canvas.drawRoundRect(panel, dp * 6, dp * 6, paint)
        }
        panel.inset(dp * 4, dp * 4)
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
        if (letter >= narrowest) drawLetters(canvas, scale, letter) else drawWords(canvas, scale, narrowest)
        found?.let { drawMatches(canvas, it, scale, max(letter, narrowest)) }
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

    /** Covers what was [found] with a color nothing else here has. A match beyond the map's right edge shows at the edge. */
    private fun drawMatches(canvas: Canvas, found: LongArrayList, scale: TextMapScale, column: Float) {
        val dp = editor.dpUnit
        val layout = editor.layout
        val text = editor.text
        val columns = ceil(canvas.width / column).toInt()
        val thickness = max(editor.rowHeight * scale.scale, dp * 3)
        paint.color = if (editor.colorScheme.isDark) MatchOnDark else MatchOnLight
        var pixel = -1
        var here = 0
        for (at in 0 until found.size()) {
            val match = found.get(at)
            val start = IntPair.getFirst(match)
            val length = IntPair.getSecond(match) - start
            if (start + length > text.length) break
            val index = layout.getRowIndexForPosition(start)
            val top = min(scale.at(editor.getRowTop(index).toFloat()), canvas.height - thickness)
            if (top.toInt() != pixel) {
                pixel = top.toInt()
                here = 0
            } else if (++here > MostMatchesInAPixel) continue
            val row = layout.getRowAt(index)
            val before = mapRow(text.getLine(row.lineIndex), row.startColumn, text.indexer.getCharPosition(start).column,
                editor.tabWidth, columns).length
            val left = min(before * column, canvas.width - dp * 5)
            canvas.drawRect(left, top, left + max(min(length, columns) * column, dp * 5), top + thickness, paint)
        }
    }

    private fun Paint.shade(id: Int, opacity: Int) {
        color = editor.colorScheme.getColor(id)
        alpha = opacity
    }

    private companion object {
        /** The yellow of the magnifier's aim point, and an orange that shows as well on a light page. */
        const val MatchOnDark = 0xFFFFD600.toInt()
        const val MatchOnLight = 0xFFE07800.toInt()
        /** In a long text thousands of matches can share a pixel's height. */
        const val MostMatchesInAPixel = 60
    }
}
