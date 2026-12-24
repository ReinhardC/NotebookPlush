package com.notebookplush

import com.notebookplush.model.DefaultBarOpacity
import com.notebookplush.model.EvenSplit
import com.notebookplush.model.PreviewMode
import com.notebookplush.model.usableOpacity
import com.notebookplush.model.usableTextScale
import com.notebookplush.model.draggedPast
import com.notebookplush.model.draggedShare
import com.notebookplush.model.paneShare
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ViewSettingsTest {
    @Test fun theDividerFollowsADragByItsShareOfTheRoom() {
        assertEquals(.6f, draggedShare(from = .5f, dragged = 100f, room = 1000f), 1e-6f)
        assertEquals(.25f, draggedShare(from = .5f, dragged = -250f, room = 1000f), 1e-6f)
    }

    @Test fun neitherPaneCanBeDraggedAway() {
        assertEquals(.85f, draggedShare(from = .5f, dragged = 900f, room = 1000f), 1e-6f)
        assertEquals(.15f, draggedShare(from = .5f, dragged = -900f, room = 1000f), 1e-6f)
        // Dragged past the end and back, the divider is under the finger again.
        assertEquals(.7f, draggedShare(from = .5f, dragged = 900f - 700f, room = 1000f), 1e-6f)
    }

    @Test fun draggedPastTheLimitTheDividerAsksForTheViewOfThePaneThatIsLeft() {
        // Within the limits, and right on them, the split stays.
        assertNull(draggedPast(from = .5f, dragged = 200f, room = 1000f))
        assertNull(draggedPast(from = .5f, dragged = 350f, room = 1000f))
        assertNull(draggedPast(from = .85f, dragged = 0f, room = 1000f))
        assertNull(draggedPast(from = .15f, dragged = 0f, room = 1000f))
        // Past them, the pane that was squeezed goes: the preview, or the editor.
        assertEquals(PreviewMode.Off, draggedPast(from = .5f, dragged = 400f, room = 1000f))
        assertEquals(PreviewMode.Full, draggedPast(from = .5f, dragged = -400f, room = 1000f))
        // Coming back within keeps the split, and no room means no choice.
        assertNull(draggedPast(from = .5f, dragged = 400f - 100f, room = 1000f))
        assertNull(draggedPast(from = .5f, dragged = 400f, room = 0f))
    }

    @Test fun aWindowWithNoRoomLeavesTheDividerWhereItWas() {
        assertEquals(.4f, draggedShare(from = .4f, dragged = 30f, room = 0f), 0f)
    }

    @Test fun aStoredShareThatMakesNoSenseIsPutRight() {
        assertEquals(EvenSplit, paneShare(Float.NaN), 0f)
        assertEquals(.15f, paneShare(-3f), 0f)
        assertEquals(.85f, paneShare(1f), 0f)
        assertEquals(.3f, paneShare(.3f), 0f)
    }

    @Test fun barOpacityRunsFromClearToSolid() {
        assertEquals(.73f, usableOpacity(.73f), 0f)
        assertEquals(0f, usableOpacity(-.2f), 0f)
        assertEquals(1f, usableOpacity(1.4f), 0f)
        assertEquals(DefaultBarOpacity, usableOpacity(Float.NaN), 0f)
    }

    @Test fun aStoredTextSizeIsKeptUnlessItCannotBeRead() {
        // The smallest and the largest a pinch goes to, 8 and 26 of 16.
        for (scale in listOf(.5f, 1f, 1.3f, 1.625f)) assertEquals(scale, usableTextScale(scale), 0f)
        for (broken in listOf(0f, -1f, Float.NaN)) assertEquals(1f, usableTextScale(broken), 0f)
        assertEquals(4f, usableTextScale(Float.POSITIVE_INFINITY), 0f)
    }
}
