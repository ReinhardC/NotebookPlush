package com.notebookplush

import com.notebookplush.model.TextMapScale
import com.notebookplush.model.mapRow
import com.notebookplush.model.wordsOf
import org.junit.Assert.assertEquals
import org.junit.Test

class TextMapTest {
    @Test fun theWholeTextFitsTheMapWithoutItsMargins() {
        // 1000 pixels of text below a margin of 80, on a map 250 high.
        val scale = TextMapScale(80f, 1000f, 250f)
        assertEquals(0f, scale.at(0f), 0f)
        assertEquals(0f, scale.at(80f), 0f)
        assertEquals(125f, scale.at(580f), 0f)
        assertEquals(250f, scale.at(1080f), 0f)
        assertEquals(250f, scale.at(1160f), 0f)
    }

    @Test fun rowsAreLeftOutOnceThereAreMoreThanPixels() {
        assertEquals(1, TextMapScale(0f, 1000f, 250f).step(20))
        assertEquals(1, TextMapScale(0f, 1000f, 50f).step(20))
        // Rows of 20 become a quarter of a pixel high.
        assertEquals(4, TextMapScale(0f, 80_000f, 1000f).step(20))
        assertEquals(1, TextMapScale(0f, 0f, 1000f).step(20))
    }

    @Test fun rowsHaveTabsAsSpacesAndEndAtTheMapsEdge() {
        assertEquals("    a    b", mapRow("\ta\tb", 0, 4, 4, 100))
        assertEquals("wrapped", mapRow("a line, wrapped", 8, 15, 4, 100))
        assertEquals("a li", mapRow("a line", 0, 6, 4, 4))
        assertEquals("  ", mapRow("\t\tdeep", 0, 6, 4, 2))
        assertEquals("", mapRow("", 0, 0, 4, 10))
    }

    @Test fun wordsAreTheStretchesBetweenSpaces() {
        assertEquals(listOf(2..4, 6..6), wordsOf("  two 1 "))
        assertEquals(listOf(0..2), wordsOf("end"))
        assertEquals(emptyList<IntRange>(), wordsOf("   "))
        assertEquals(emptyList<IntRange>(), wordsOf(""))
    }
}
