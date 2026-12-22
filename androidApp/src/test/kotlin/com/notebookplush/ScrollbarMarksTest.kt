package com.notebookplush

import com.notebookplush.model.scrollbarMarks
import org.junit.Assert.assertEquals
import org.junit.Test

class ScrollbarMarksTest {
    // A view 100 high.
    private fun marks(vararg places: Float, scrollMax: Int = 300, handle: Float = 25f, top: Float = 0f, bottom: Float = 100f,
        gap: Float = 3f) = scrollbarMarks(places.asSequence(), 100, scrollMax, handle, top, bottom, gap)

    @Test fun marksStandAsFarDownTheViewAsTheirPlacesDownTheText() {
        assertEquals(listOf(0f, 10f, 50f, 100f), marks(0f, 40f, 200f, 400f))
    }

    @Test fun theHandleIsAtAMarkWhenItsPlaceIsInTheMiddleOfTheView() {
        // A text so long that the handle is larger than its share of the view.
        val scroll = 450f
        val handle = 20f
        val handleTop = scroll / 900 * (100 - handle)
        assertEquals(listOf(handleTop + handle / 2), marks(scroll + 50, scrollMax = 900, handle = handle))
    }

    @Test fun marksStayClearOfTheBars() {
        assertEquals(listOf(12f, 50f, 90f), marks(0f, 200f, 400f, top = 12f, bottom = 90f))
    }

    @Test fun marksThatWouldTouchAreOne() {
        assertEquals(listOf(10f, 13f), marks(40f, 40f, 44f, 48f, 52f))
    }

    @Test fun aTextThatDoesNotScrollHasNone() {
        assertEquals(emptyList<Float>(), marks(10f, scrollMax = 0))
        assertEquals(emptyList<Float>(), marks(10f, top = 60f, bottom = 40f))
    }
}
