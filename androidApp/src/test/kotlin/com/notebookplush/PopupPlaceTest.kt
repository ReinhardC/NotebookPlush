package com.notebookplush

import com.notebookplush.model.popupTop
import org.junit.Assert.assertEquals
import org.junit.Test

class PopupPlaceTest {
    /** In a view from 50 to 500, a popup 100 high that keeps 10 above the rows and 30 below them. */
    private fun top(rows: IntRange, height: Int = 100) = popupTop(rows.first, rows.last, height, 50, 500, 10, 30)

    @Test fun itGoesAboveTheRowsIfThereIsRoom() {
        assertEquals(190, top(300..320))
        assertEquals(190, top(300..490))
        assertEquals(50, top(160..180))
    }

    @Test fun elseItGoesBelowTheLastOfThem() {
        assertEquals(209, top(159..179))
        assertEquals(330, top(60..300))
        assertEquals(400, top(60..370))
    }

    @Test fun withRoomForNeitherItGoesWhereItCoversLess() {
        assertEquals("80 above, 30 below", 50, top(130..470))
        assertEquals("20 above, 70 below", 400, top(70..430))
        assertEquals("All of the view", 400, top(50..500))
        assertEquals("Far more than the view", 400, top(-2000..3000))
        assertEquals("The end in view", 400, top(-2000..440))
        assertEquals("The start in view", 50, top(120..3000))
    }

    @Test fun byRowsOutOfViewItStaysAtTheEdgeWhereTheyAre() {
        assertEquals(400, top(700..720))
        assertEquals(400, top(550..570))
        assertEquals(50, top(-300..-280))
        assertEquals("Higher than the view", 50, top(100..120, height = 600))
    }
}
