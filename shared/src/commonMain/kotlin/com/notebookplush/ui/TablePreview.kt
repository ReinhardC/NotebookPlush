package com.notebookplush.ui

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.CollectionInfo
import androidx.compose.ui.semantics.collectionInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notebookplush.model.CsvTable
import com.notebookplush.model.SourceBlock
import com.notebookplush.model.readTable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil

private val SideMargin = 12.dp
private val CellSide = 10.dp
private val CellTop = 6.dp
private val NarrowestColumn = 44.dp
/** Longer text wraps, so that one long remark does not push the other columns out of the window. */
private val WidestColumn = 300.dp
/** A cell's text is cut off after so many lines and letters; all of it is in the source. */
private const val CellLines = 8
private const val CellLetters = 600
/** A table with more columns lays out only those in view, and grows a row's height as a taller cell comes into it. */
private const val AllColumns = 24

private class ShownTable(val table: CsvTable, val blocks: List<SourceBlock>)

/** Where each column starts in pixels, and at last where the table ends. */
private class Columns(val edges: IntArray) {
    val width: Int get() = edges.last()
    fun widthOf(column: Int): Int = edges[column + 1] - edges[column]

    /** The columns that show between [from] and [to], or all when they are few. */
    fun between(from: Int, to: Int): IntRange {
        val count = edges.size - 1
        if (count <= AllColumns) return 0 until count
        val first = (0 until count).firstOrNull { edges[it + 1] > from } ?: (count - 1)
        val last = (first until count).lastOrNull { edges[it] < to } ?: first
        return first..last
    }
}

/**
 * The table in a CSV or TSV file called [name], redrawn as [text] changes. Its first row is the
 * header and stays at the top. Unlike a table in Markdown it is never drawn smaller: it scrolls
 * sideways where the pane is too narrow. Only the rows in view are laid out, however many there
 * are. [topInset] and [bottomInset] are scrolling margins, for the bars drawn over the pane. It
 * follows edits and scrolls [together] with the source as the Markdown view does.
 */
@Composable
internal fun TablePreview(document: Long, name: String, text: String, topInset: Dp, bottomInset: Dp, together: ScrollTogether, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colors
    SideEffect { together.previewBusy = { false } }
    Box(modifier.background(colors.surface).semantics { contentDescription = "Table view" }) {
        key(document) {
            // Read off the main thread; the last table stays up until the next is ready.
            val shown by produceState<ShownTable?>(null, text, name) {
                value = withContext(Dispatchers.Default) { readTable(text, name).let { ShownTable(it, it.blocks()) } }
            }
            val list = rememberLazyListState()
            GoToEnds(together, list)
            shown?.let { if (it.table.columns > 0) TablePane(document, it, topInset, bottomInset, together, list) }
        }
    }
}

@Composable
private fun TablePane(document: Long, shown: ShownTable, topInset: Dp, bottomInset: Dp, together: ScrollTogether, list: LazyListState) {
    val table = shown.table
    val colors = MaterialTheme.colors
    val density = LocalDensity.current
    val style = TextStyle(color = colors.onSurface, fontSize = 14.sp, lineHeight = 20.sp)
    val headerStyle = style.copy(fontWeight = FontWeight.SemiBold)
    val measurer = rememberTextMeasurer()
    val header = remember(table) { table.cells(0) }
    val columns = remember(table.longest, header, density) {
        with(density) { columnsOf(table, header, measurer, style, headerStyle, NarrowestColumn.toPx(), WidestColumn.toPx(), (CellSide * 2).toPx()) }
    }
    val rule = colors.onSurface.copy(alpha = .16f)
    val sideways = rememberScrollState()
    var headerHeight by remember { mutableIntStateOf(0) }
    val bodies = remember(table) { table.rows.subList(1, table.rows.size) }
    val rowStarts = remember(bodies) { bodies.map { it.start } }
    FollowEdits(document, table.text, rowStarts, { bodies[it].end }, list)
    FollowSource(together, shown.blocks, list)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val pane = constraints.maxWidth
        val visible = visibleColumns(columns, sideways, pane, with(density) { SideMargin.roundToPx() })
        val whole = with(density) { maxOf(columns.width.toDp() + SideMargin * 2, maxWidth) }
        Box(Modifier.fillMaxSize().horizontalScroll(sideways)) {
            LazyColumn(Modifier.width(whole).fillMaxHeight().opensAtSource(document, together, shown.blocks, list)
                .semantics { collectionInfo = CollectionInfo(table.rows.size, table.columns) }, list,
                PaddingValues(start = SideMargin, end = SideMargin, top = topInset + with(density) { headerHeight.toDp() }, bottom = bottomInset)) {
                items(bodies.size) { index ->
                    val cells = remember(table, index) { table.cells(index + 1) }
                    TableRow(cells, table, columns, visible, style, rule.copy(alpha = rule.alpha * .5f))
                }
            }
            // Its ground reaches up behind the bar, so that no row shows above it.
            Box(Modifier.width(whole).background(colors.surface).padding(start = SideMargin, top = topInset, end = SideMargin)
                .onSizeChanged { headerHeight = it.height }.semantics { heading() }) {
                TableRow(header, table, columns, visible, headerStyle, colors.onSurface.copy(alpha = .35f), Modifier.background(colors.onSurface.copy(alpha = .05f)))
            }
        }
    }
}

/** The columns to lay out as the table is moved [sideways]; it changes only when a column comes into view or leaves it. */
@Composable
private fun visibleColumns(columns: Columns, sideways: ScrollState, pane: Int, margin: Int): IntRange {
    val visible by remember(columns, sideways, pane) {
        derivedStateOf { columns.between(sideways.value - margin, sideways.value - margin + pane) }
    }
    return visible
}

/** One row, as tall as the tallest of its cells, with a line under it in [rule]. */
@Composable
private fun TableRow(cells: List<String>, table: CsvTable, columns: Columns, visible: IntRange, style: TextStyle, rule: Color, modifier: Modifier = Modifier) {
    Layout({
        for (column in visible) {
            val number = table.numeric[column]
            Box(Modifier.padding(horizontal = CellSide, vertical = CellTop), if (number) Alignment.TopEnd else Alignment.TopStart) {
                Text(cells.getOrElse(column) { "" }.take(CellLetters), style = if (number) style.copy(textAlign = TextAlign.End) else style,
                    maxLines = CellLines, overflow = TextOverflow.Ellipsis)
            }
        }
    }, modifier.drawBehind {
        val line = 1.dp.toPx()
        drawLine(rule, Offset(0f, size.height - line / 2), Offset(size.width, size.height - line / 2), line)
    }) { measurables, _ ->
        val placed = measurables.mapIndexed { index, cell -> cell.measure(Constraints.fixedWidth(columns.widthOf(visible.first + index))) }
        layout(columns.width, placed.maxOfOrNull { it.height } ?: 0) {
            placed.forEachIndexed { index, cell -> cell.place(columns.edges[visible.first + index], 0) }
        }
    }
}

/** Columns as wide as the longest things in them and their header, between [least] and [most]. */
private fun columnsOf(table: CsvTable, header: List<String>, measurer: TextMeasurer, style: TextStyle, headerStyle: TextStyle,
    least: Float, most: Float, sides: Float): Columns {
    fun width(text: String, style: TextStyle) = measurer.measure(text.take(CellLetters), style, softWrap = false).size.width + sides
    val edges = IntArray(table.columns + 1)
    for (column in 0 until table.columns) {
        // One pixel more, as text measured on its own may be rounded down.
        val wanted = (table.longest[column].map { width(it, style) } + width(header.getOrElse(column) { "" }, headerStyle)).max() + 1
        edges[column + 1] = edges[column] + ceil(wanted.coerceIn(least, most)).toInt()
    }
    return Columns(edges)
}
