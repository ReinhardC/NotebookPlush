package com.notebookplush

import com.notebookplush.model.DefaultBarOpacity
import com.notebookplush.model.EvenSplit
import com.notebookplush.model.usableOpacity
import com.notebookplush.model.draggedShare
import com.notebookplush.model.paneShare
import org.junit.Assert.assertEquals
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
}
