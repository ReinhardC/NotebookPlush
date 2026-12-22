package com.notebookplush

import com.notebookplush.model.DocumentEnd
import com.notebookplush.model.SharedPlace
import com.notebookplush.model.SourceBlock
import com.notebookplush.model.SourcePane
import com.notebookplush.model.levelAt
import com.notebookplush.model.levelPlace
import com.notebookplush.model.lineStarts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScrollTogetherTest {
    /** Ten pixels a line, under a margin of 20, in a pane 100 high with 10 under a bar at its top. */
    private class Source(val lines: Int, override val scroll: Int) : SourcePane {
        override val selecting = false
        override val coasting = false
        override val scrollMax = maxOf(0, lines * 10 + 40 - 100)
        override val clearTop = 10
        override val clearBottom = 100
        override fun lineAt(place: Float) = ((place - 20) / 10).toInt().coerceIn(0, lines - 1)
        override fun lineTop(line: Int) = 20f + minOf(line, lines) * 10
        override fun scrollBy(distance: Int) = Unit
        override fun fling(velocity: Float) = Unit
        override fun goTo(end: DocumentEnd) = Unit
    }

    // A heading, a blank line, a paragraph of six lines, two blank lines, and a list to line 40.
    private val blocks = listOf(SourceBlock(0, 0, 1), SourceBlock(2, 2, 8), SourceBlock(5, 10, 40))

    @Test fun linesEndAsTheEditorEndsThem() {
        assertEquals(listOf(0), lineStarts(""))
        assertEquals(listOf(0, 2, 5, 7), lineStarts("a\nb\r\nc\rd"))
        assertEquals(listOf(0, 2, 3), lineStarts("a\n\n"))
    }

    @Test fun theLevelPlaceMovesFromTheTopOfTheViewToItsBottom() {
        assertEquals(0f, levelAt(0, 300), 0f)
        assertEquals(.5f, levelAt(150, 300), 0f)
        assertEquals(1f, levelAt(300, 300), 0f)
        // A document that fits its pane stays at its start.
        assertEquals(0f, levelAt(0, 0), 0f)
    }

    @Test fun bothEndsOfTheSourceAreTheEndsOfTheDocument() {
        assertEquals(SharedPlace(0, 0f), levelPlace(Source(40, 0), blocks))
        assertEquals(SharedPlace(2, 1f), levelPlace(Source(40, 340), blocks))
    }

    @Test fun aPlaceIsAShareOfItsBlockOrOfTheSpaceAfterIt() {
        // Scrolled by 34 of 340, the level place is a tenth down the clear 90: at 34 + 10 + 9 = 53.
        val inParagraph = levelPlace(Source(40, 34), blocks)!!
        assertEquals(1, inParagraph.block)
        assertEquals((53f - 40) / 60, inParagraph.share, 1e-4f)
        // At 68 it is at 96, and at 85 at 117.5: in the paragraph still, and in the blank lines after it.
        assertEquals(1, levelPlace(Source(40, 68), blocks)!!.block)
        val between = levelPlace(Source(40, 85), blocks)!!
        assertTrue(between.after)
        assertEquals((117.5f - 100) / 20, between.share, 1e-4f)
    }

    @Test fun scrollingDownNeverGoesBackInTheDocument() {
        val places = (0..340).map { levelPlace(Source(40, it), blocks)!! }.map { it.block + (if (it.after) .5f else 0f) + it.share * .49f }
        places.zipWithNext { before, after -> assertTrue("$before to $after", after >= before) }
    }

    @Test fun anEmptyDocumentHasNoPlaceToShare() {
        assertNull(levelPlace(Source(1, 0), emptyList()))
    }
}
