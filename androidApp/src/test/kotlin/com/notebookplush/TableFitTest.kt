package com.notebookplush

import com.notebookplush.model.ColumnAlign
import com.notebookplush.model.columnAligns
import com.notebookplush.model.fitTable
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TableFitTest {
    private fun columns(count: Int, width: Float) = FloatArray(count) { width }

    @Test fun aTableThatFitsIsAsWideAsItsContents() {
        val most = floatArrayOf(100f, 200f)
        assertArrayEquals(most, fitTable(floatArrayOf(50f, 50f), most, room = 400f, comfortable = 120f), 0f)
    }

    @Test fun aWiderTableWrapsTheColumnsWithTheMostToWrap() {
        val widths = fitTable(columns(3, 40f), floatArrayOf(100f, 600f, 150f), room = 400f, comfortable = 120f)
        assertEquals(400f, widths.sum(), .01f)
        // A column narrower than comfortable has nothing to give.
        assertEquals(100f, widths[0], 0f)
        assertTrue(widths[1] > widths[2] && widths[2] > 120f)
    }

    @Test fun whenWrappingIsNotEnoughTheTableIsShrunkAtComfortableWidths() {
        // 600 across a pane of 400: drawn at two thirds.
        assertArrayEquals(columns(5, 120f), fitTable(columns(5, 40f), columns(5, 300f), room = 400f, comfortable = 120f), 0f)
    }

    @Test fun ratherThanShrinkBelowTheSmallestItWrapsHarder() {
        val widths = fitTable(columns(8, 40f), columns(8, 300f), room = 400f, comfortable = 120f, smallest = .6f)
        assertEquals(400f / .6f, widths.sum(), .01f)
        assertTrue(widths.all { it > 40f && it < 120f })
    }

    @Test fun columnsThatCannotWrapAreShrunkAsFarAsItTakes() {
        val words = columns(10, 80f)
        assertArrayEquals(words, fitTable(words, words, room = 400f, comfortable = 120f), 0f)
    }

    @Test fun theDelimiterRowSetsEachColumnsAlignment() {
        assertEquals(listOf(ColumnAlign.Start, ColumnAlign.Center, ColumnAlign.End, ColumnAlign.Start),
            columnAligns("| --- | :-: | --: | :-- |"))
        assertEquals(listOf(ColumnAlign.Start, ColumnAlign.Center), columnAligns("--- | :---:"))
    }
}
