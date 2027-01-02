package com.notebookplush

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.util.VelocityTracker
import com.notebookplush.model.ListScroll
import com.notebookplush.model.pageEdge
import com.notebookplush.model.pinchedEdge
import com.notebookplush.model.pinchedScroll
import com.notebookplush.model.throwsPage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageZoomTest {
    @Test fun aMagnifiedPageAlwaysFillsThePane() {
        assertEquals(0f, pageEdge(50f, scale = 2f, width = 400f), 0f)
        assertEquals(-150f, pageEdge(-150f, scale = 2f, width = 400f), 0f)
        assertEquals(-400f, pageEdge(-900f, scale = 2f, width = 400f), 0f)
        assertEquals(0f, pageEdge(-30f, scale = 1f, width = 400f), 0f)
    }

    @Test fun whatIsUnderTheFingersStaysThereSideways() {
        // 300 of a 400 wide pane, magnified around it: 300 of the page is at -300 + 2 * 300.
        assertEquals(-300f, pinchedEdge(0f, scale = 1f, next = 2f, from = 300f, to = 300f, width = 400f), 0f)
        // The fingers carry the page along as well.
        assertEquals(-320f, pinchedEdge(0f, scale = 1f, next = 2f, from = 300f, to = 280f, width = 400f), 0f)
        // And back to where it began.
        assertEquals(0f, pinchedEdge(-300f, scale = 2f, next = 1f, from = 300f, to = 300f, width = 400f), 0f)
    }

    @Test fun whatIsUnderTheFingersStaysThereUpAndDown() {
        // Scrolled by 100, what is 200 down the pane is 300 down the list. At twice the size it is 200 down with 200 scrolled.
        assertEquals(200f, pinchedScroll(100f, scale = 1f, next = 2f, from = 200f, to = 200f), 0f)
        assertEquals(100f, pinchedScroll(200f, scale = 2f, next = 1f, from = 200f, to = 200f), 0f)
        // Without a change in size it is a scroll, as far as the fingers went on the screen.
        assertEquals(110f, pinchedScroll(100f, scale = 4f, next = 4f, from = 200f, to = 160f), 0f)
    }

    @Test fun whatTheListCannotScrollIsLeftToDraw() {
        ListScroll(12.25f).let { assertEquals(12, it.whole); assertEquals(.25f, it.rest, 0f) }
        // Before the row it counts from, too, the rest is further on.
        ListScroll(-3.75f).let { assertEquals(-4, it.whole); assertEquals(.25f, it.rest, 0f) }
    }

    @Test fun theFingerThatLiftsLastFromAPinchDoesNotThrowThePage() {
        // The second finger of a fast pinch, down for two frames more than the first, moving right and down.
        val speed = VelocityTracker()
        listOf(1000L to 0f, 1008L to 30f, 1016L to 60f).forEach { (time, way) -> speed.addPosition(time, Offset(way, way)) }
        val left = speed.calculateVelocity()
        assertTrue("$left", left.x > 2000 && left.y > 2000)
        assertFalse(throwsPage(pinched = 1000, letGo = 1016))
        // One that goes on dragging by itself may, as may one that never pinched.
        assertTrue(throwsPage(pinched = 1000, letGo = 1300))
        assertTrue(throwsPage(pinched = null, letGo = 1016))
    }
}
