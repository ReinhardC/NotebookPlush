package com.notebookplush

import com.notebookplush.model.restingEdge
import com.notebookplush.model.zoomRange
import org.junit.Assert.assertEquals
import org.junit.Test

class ImageZoomTest {
    @Test fun aDiagramNarrowedToThePhoneZoomsToItsDrawnSize() {
        // 960 units wide, shown 360 dp wide in a pane it fits with room to spare.
        val range = zoomRange(fit = 1.11f, detail = 960f / 360f)
        assertEquals(1f, range.rest, 0f)
        assertEquals(960f / 360f, range.near, 0f)
        assertEquals(2 * 960f / 360f, range.most, 0f)
    }

    @Test fun aSharpPictureZoomsWellPastTheSizeItWasMadeFor() {
        // The same diagram as vectors, and a table drawn at half its size.
        assertEquals(4 * 960f / 360f, zoomRange(fit = 1.11f, detail = 960f / 360f, sharp = true).most, 0f)
        val table = zoomRange(fit = 1.5f, detail = 2f, sharp = true)
        assertEquals(2f, table.near, 0f)
        assertEquals(8f, table.most, 0f)
    }

    @Test fun aPictureTallerThanThePaneRestsWhereAllOfItShows() {
        val range = zoomRange(fit = .5f, detail = 1f)
        assertEquals(.5f, range.rest, 0f)
        assertEquals(1.25f, range.near, 0f)
        assertEquals(4f, range.most, 0f)
    }

    @Test fun aSmallPictureCanFillThePaneButNotWithoutEnd() {
        val icon = zoomRange(fit = 5f, detail = 1f / 3)
        assertEquals(1f, icon.rest, 0f)
        assertEquals(2.5f, icon.near, 0f)
        assertEquals(10f, icon.most, 0f)
        assertEquals(16f, zoomRange(fit = 40f, detail = 1f / 3).most, 0f)
    }

    @Test fun aPaneWithNoRoomStillGivesAUsableRange() {
        val range = zoomRange(fit = 0f, detail = 1f)
        assertEquals(.05f, range.rest, 0f)
        assertEquals(4f, range.most, 0f)
    }

    @Test fun aPhotoZoomsToItsOwnPixelsOnADoubleTap() {
        // 2400 pixels shown across 1080: its pixels are a clear step up from its size in the text.
        assertEquals(2400f / 1080f, zoomRange(fit = 1.1f, detail = 2400f / 1080f).near, 0f)
    }

    @Test fun theLiftingPinchMustGrowThePictureAndALaterOneSmallerThanItRestsPutsItBack() {
        val range = zoomRange(fit = .5f, detail = 1f)
        assertEquals(1.1f, range.closesBelow(opened = false), 0f)
        assertEquals(.485f, range.closesBelow(opened = true), 1e-6f)
    }

    @Test fun aPictureThatFitsStaysWhereItIsPutAndALargerOneCoversThePane() {
        // The pane runs from 100 to 500. A picture 200 long may lie anywhere from 100 to 300.
        assertEquals(180f, restingEdge(edge = 180f, length = 200f, paneStart = 100f, paneLength = 400f), 0f)
        assertEquals(100f, restingEdge(edge = -40f, length = 200f, paneStart = 100f, paneLength = 400f), 0f)
        assertEquals(300f, restingEdge(edge = 350f, length = 200f, paneStart = 100f, paneLength = 400f), 0f)
        assertEquals(100f, restingEdge(edge = 130f, length = 400f, paneStart = 100f, paneLength = 400f), 0f)
        // 1000 long: its edge may lie anywhere from -500 to 100.
        assertEquals(-200f, restingEdge(edge = -200f, length = 1000f, paneStart = 100f, paneLength = 400f), 0f)
        assertEquals(100f, restingEdge(edge = 180f, length = 1000f, paneStart = 100f, paneLength = 400f), 0f)
        assertEquals(-500f, restingEdge(edge = -900f, length = 1000f, paneStart = 100f, paneLength = 400f), 0f)
    }
}
