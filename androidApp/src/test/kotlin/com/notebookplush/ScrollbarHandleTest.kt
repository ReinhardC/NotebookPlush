package com.notebookplush

import com.notebookplush.model.ScrollbarHandle
import org.junit.Assert.assertEquals
import org.junit.Test

class ScrollbarHandleTest {
    @Test fun theHandleGoesFromBarToBar() {
        // A view 1000 high with 100 covered at either end, on a text four times as high.
        val handle = ScrollbarHandle(100f, 800f, 1000, 3000, 60f)
        assertEquals(200f, handle.length, 0f)
        assertEquals(100f, handle.start(0), 0f)
        assertEquals(400f, handle.start(1500), 0f)
        assertEquals(700f, handle.start(3000), 0f)
        // Scrolled past an end, it stays in the bar.
        assertEquals(100f, handle.start(-50), 0f)
        assertEquals(700f, handle.start(3050), 0f)
    }

    @Test fun inALongTextTheHandleCanStillBeTakenHoldOf() {
        assertEquals(60f, ScrollbarHandle(100f, 800f, 1000, 1_000_000, 60f).length, 0f)
        // In a pane with next to no room it leaves half for moving.
        assertEquals(40f, ScrollbarHandle(0f, 80f, 100, 1_000_000, 60f).length, 0f)
    }

    @Test fun theTextFollowsTheFinger() {
        val handle = ScrollbarHandle(100f, 800f, 1000, 3000, 60f)
        // Sora scrolls by the finger's way over what the handle leaves free of the whole view.
        val scrolled = 300f / (1000 - handle.lengthInFullBar) * 3000
        assertEquals(1500f, scrolled, .01f)
        assertEquals(300f, handle.start(scrolled.toInt()) - handle.start(0), .5f)
        assertEquals(scrolled, 300f * handle.pace, .01f)
    }
}
