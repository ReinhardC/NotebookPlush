package com.notebookplush.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.CollectionItemInfo
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.collectionItemInfo
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.annotator.annotatorSettings
import com.mikepenz.markdown.compose.LocalMarkdownAnnotator
import com.mikepenz.markdown.compose.LocalMarkdownColors
import com.mikepenz.markdown.compose.elements.MarkdownText
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownAnnotatorConfig
import com.notebookplush.model.ColumnAlign
import com.notebookplush.model.columnAligns
import com.notebookplush.model.fitTable
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import kotlin.math.ceil
import kotlin.math.roundToInt

/** A column with more text than fits is wrapped no narrower than this, padding included. */
private val ComfortableColumn = 120.dp
private val CellSide = 10.dp
private val CellTop = 7.dp

/** How far the table is drawn smaller than it was laid out, and where its rows end, as drawn. */
private class TableLines(val shrink: Float, val rowEnds: List<Float>)

/**
 * A table that always shows all its columns. They are as wide as what is in them; where the
 * pane is too narrow for that the cells wrap, and where wrapping is not enough the whole table
 * is drawn smaller. Like a picture it can be pinched out of the text with [zoom], which is how
 * a table drawn small is read.
 */
@Composable
internal fun PreviewTable(content: String, node: ASTNode, style: TextStyle, zoom: ImageZoom) {
    val rows = remember(node) {
        node.children.filter { it.type == GFMElementTypes.HEADER || it.type == GFMElementTypes.ROW }
            .map { row -> row.children.filter { it.type == GFMTokenTypes.CELL } }
    }
    val columns = rows.firstOrNull()?.size ?: 0
    if (columns == 0) return
    val aligns = remember(node, content) {
        node.children.firstOrNull { it.type == GFMTokenTypes.TABLE_SEPARATOR }
            ?.let { columnAligns(content.substring(it.startOffset, it.endOffset)) }.orEmpty()
    }
    val colors = LocalMarkdownColors.current
    val settings = annotatorSettings()
    // A picture in a cell stays in its line; elsewhere a tall one stands between the lines.
    val annotator = LocalMarkdownAnnotator.current
    val inCells = remember(annotator) { markdownAnnotator(markdownAnnotatorConfig(inlineImageAsBlock = false), annotator.annotate) }
    val lines = remember { mutableStateOf(TableLines(1f, emptyList())) }
    Layout(
        content = { CompositionLocalProvider(LocalMarkdownAnnotator provides inCells) {
            rows.forEachIndexed { row, cells ->
                for (column in 0 until columns) {
                    val align = aligns.getOrElse(column) { ColumnAlign.Start }
                    Box(Modifier.semantics {
                        if (row == 0) heading()
                        collectionItemInfo = CollectionItemInfo(row, 1, column, 1)
                    }.padding(horizontal = CellSide, vertical = CellTop), contentAlignment = when (align) {
                        ColumnAlign.Start -> Alignment.CenterStart
                        ColumnAlign.Center -> Alignment.Center
                        ColumnAlign.End -> Alignment.CenterEnd
                    }) {
                        // A row may have fewer cells than the header; the rest stay empty.
                        cells.getOrNull(column)?.let { cell ->
                            MarkdownText(content, cell, style.copy(
                                fontWeight = if (row == 0) FontWeight.SemiBold else style.fontWeight,
                                textAlign = when (align) {
                                    ColumnAlign.Start -> TextAlign.Start
                                    ColumnAlign.Center -> TextAlign.Center
                                    ColumnAlign.End -> TextAlign.End
                                }), annotatorSettings = settings)
                        }
                    }
                }
            }
        } },
        // The zoom comes first, so that what it lifts includes the ground and the rules.
        modifier = zoom.drawn(detail = { 1f / lines.value.shrink })
            .drawBehind {
                val drawn = lines.value
                val rule = 1.dp.toPx() * drawn.shrink.coerceAtLeast(.5f)
                drawRoundRect(colors.tableBackground, cornerRadius = CornerRadius(8.dp.toPx() * drawn.shrink))
                // A full rule under the header, and a faint one between the rows that follow.
                drawn.rowEnds.dropLast(1).forEachIndexed { row, end ->
                    drawLine(colors.dividerColor, Offset(0f, end), Offset(size.width, end), rule, alpha = if (row == 0) 1f else .45f)
                }
            }
            .semantics { collectionInfo = CollectionInfo(rows.size, columns) },
    ) { cells, constraints ->
        val least = FloatArray(columns)
        val most = FloatArray(columns)
        cells.forEachIndexed { index, cell ->
            val column = index % columns
            least[column] = maxOf(least[column], cell.minIntrinsicWidth(Constraints.Infinity).toFloat())
            most[column] = maxOf(most[column], cell.maxIntrinsicWidth(Constraints.Infinity).toFloat())
        }
        val room = if (constraints.hasBoundedWidth) constraints.maxWidth.toFloat() else Float.POSITIVE_INFINITY
        val widths = fitTable(least, most, room, ComfortableColumn.toPx()).map { it.toInt() }
        val width = widths.sum()
        val shrink = if (width > room) room / width else 1f
        val placed = cells.mapIndexed { index, cell -> cell.measure(Constraints.fixedWidth(widths[index % columns])) }
        val heights = placed.chunked(columns).map { row -> row.maxOf { it.height } }
        var bottom = 0
        lines.value = TableLines(shrink, heights.map { bottom += it; bottom * shrink })
        layout(ceil(width * shrink).toInt(), ceil(bottom * shrink).toInt()) {
            var y = 0
            placed.chunked(columns).forEachIndexed { row, rowCells ->
                var x = 0
                rowCells.forEachIndexed { column, cell ->
                    val top = y + (heights[row] - cell.height) / 2
                    if (shrink == 1f) cell.place(x, top)
                    // Drawn small cell by cell, so that links in it are still under the finger.
                    else cell.placeWithLayer((x * shrink).roundToInt(), (top * shrink).roundToInt()) {
                        scaleX = shrink
                        scaleY = shrink
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                    x += widths[column]
                }
                y += heights[row]
            }
        }
    }
}
