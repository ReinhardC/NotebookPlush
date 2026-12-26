package com.notebookplush

import com.notebookplush.model.DocumentEnd
import com.notebookplush.model.LinePlace
import com.notebookplush.model.PreviewRow
import com.notebookplush.model.SharedPlace
import com.notebookplush.model.SourceBlock
import com.notebookplush.model.SourcePane
import com.notebookplush.model.levelAt
import com.notebookplush.model.levelPlace
import com.notebookplush.model.lineStarts
import com.notebookplush.model.placeOf
import com.notebookplush.model.scrollFor
import com.notebookplush.model.sharedPlace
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
        override val place get() = placeOf(this)
        override fun show(place: LinePlace?) = Unit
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

    @Test fun aPaneShowsFromWhereItsFirstLineBeginsWhenNothingIsScrolled() {
        assertEquals(LinePlace.Top, placeOf(Source(40, 0)))
        assertEquals(LinePlace(3, 4, .4f), placeOf(Source(40, 34)))
        assertEquals(LinePlace(34, 35, 0f), placeOf(Source(40, 340)))
    }

    @Test fun aSourcePutWhereItWasIsScrolledAsItWas() {
        for (scroll in 0..340) assertEquals(scroll, scrollFor(Source(40, 0), placeOf(Source(40, scroll))))
        assertEquals(0, scrollFor(Source(40, 200), LinePlace.Top))
        assertEquals(340, scrollFor(Source(40, 200), LinePlace.End))
        // No further than it goes, and not at all if all of it is in view.
        assertEquals(340, scrollFor(Source(40, 0), LinePlace(39, 40, .5f)))
        assertEquals(0, scrollFor(Source(3, 0), LinePlace(2, 3, 0f)))
        assertEquals(0, scrollFor(Source(3, 0), LinePlace.End))
    }

    @Test fun aPlaceInTheLinesIsFoundAmongTheBlocks() {
        assertEquals(SharedPlace(0, 0f), sharedPlace(LinePlace.Top, blocks))
        assertEquals(SharedPlace(1, .5f), sharedPlace(LinePlace(5, 6, 0f), blocks))
        assertEquals(SharedPlace(1, .25f), sharedPlace(LinePlace(2, 8, .25f), blocks))
        assertEquals(SharedPlace(1, .5f, after = true), sharedPlace(LinePlace(9, 10, 0f), blocks))
        assertEquals(SharedPlace(2, 1f), sharedPlace(LinePlace.End, blocks))
        assertEquals(SharedPlace(2, 1f), sharedPlace(LinePlace.End, blocks, Source(40, 0)::lineTop))
        assertNull(sharedPlace(LinePlace.Top, emptyList()))
        // Line 2 takes five rows here, so the start of line 3 is half way through the paragraph's ten.
        assertEquals(SharedPlace(1, .5f), sharedPlace(LinePlace(3, 4, 0f), blocks) { (if (it > 2) it + 4 else it).toFloat() })
    }

    @Test fun aPreviewShowsFromTheFirstBlockThatIsNotAllAboveIt() {
        fun place(vararg rows: PreviewRow) = placeOf(rows.toList(), blocks)
        assertEquals(LinePlace(2, 8, .25f), place(PreviewRow(0, -90, 40), PreviewRow(1, -50, 0), PreviewRow(2, -50, 200), PreviewRow(5, 150, 900)))
        // One that ends right there is above it, and the space before a block belongs to the block.
        assertEquals(LinePlace(10, 10, 0f), place(PreviewRow(2, -200, 200), PreviewRow(5, 0, 900)))
        assertEquals(LinePlace(10, 10, 0f), place(PreviewRow(2, -206, 200), PreviewRow(4, -6, 0), PreviewRow(5, 6, 900)))
        assertEquals(LinePlace.End, place())
    }

    @Test fun aPlaceComesBackFromThePreviewAsItWent() {
        for (percent in 1..99) {
            val gone = sharedPlace(LinePlace(10, 40, percent / 100f), blocks)!!
            assertEquals(SharedPlace(2, percent / 100f).share, gone.share, 1e-5f)
            val back = placeOf(listOf(PreviewRow(5, -(gone.share * 1000).toInt(), 1000)), blocks)
            assertEquals(percent / 100f, back.share, 2e-3f)
            assertEquals(10 to 40, back.from to back.to)
        }
    }
}
