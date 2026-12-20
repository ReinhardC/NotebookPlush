package com.notebookplush

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.util.VelocityTracker
import com.notebookplush.model.keptInView
import com.notebookplush.model.movedInView
import com.notebookplush.model.throwsPicture
import com.notebookplush.model.zoomRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageZoomTest {
    @Test fun aDiagramNarrowedToThePhoneZoomsToTwiceItsDrawnSize() {
        // 960 units wide, shown 360 dp wide in a pane it fits with room to spare.
        val range = zoomRange(fit = 1.11f, detail = 960f / 360f)
        assertEquals(1f, range.rest, 0f)
        assertEquals(2 * 960f / 360f, range.most, 0f)
    }

    @Test fun aSharpPictureZoomsWellPastTheSizeItWasMadeFor() {
        // The same diagram as vectors, and a table drawn at half its size.
        assertEquals(4 * 960f / 360f, zoomRange(fit = 1.11f, detail = 960f / 360f, sharp = true).most, 0f)
        val table = zoomRange(fit = 1.5f, detail = 2f, sharp = true)
        assertEquals(8f, table.most, 0f)
    }

    @Test fun aPictureTallerThanThePaneRestsWhereAllOfItShows() {
        val range = zoomRange(fit = .5f, detail = 1f)
        assertEquals(.5f, range.rest, 0f)
        assertEquals(4f, range.most, 0f)
    }

    @Test fun aSmallPictureCanFillThePaneButNotWithoutEnd() {
        val icon = zoomRange(fit = 5f, detail = 1f / 3)
        assertEquals(1f, icon.rest, 0f)
        assertEquals(10f, icon.most, 0f)
        assertEquals(16f, zoomRange(fit = 40f, detail = 1f / 3).most, 0f)
    }

    @Test fun aPaneWithNoRoomStillGivesAUsableRange() {
        val range = zoomRange(fit = 0f, detail = 1f)
        assertEquals(.05f, range.rest, 0f)
        assertEquals(4f, range.most, 0f)
    }

    @Test fun theLiftingPinchMustGrowThePictureAndALaterOneSmallerThanItRestsPutsItBack() {
        val range = zoomRange(fit = .5f, detail = 1f)
        assertEquals(1.1f, range.closesBelow(opened = false), 0f)
        assertEquals(.485f, range.closesBelow(opened = true), 1e-6f)
    }

    @Test fun aZoomedPictureGoesAnywhereShortOfOutOfSight() {
        // The pane runs from 100 to 500, and 48 of the picture has to stay in it.
        fun moved(from: Float, to: Float, length: Float) =
            movedInView(from, to, length, paneStart = 100f, paneLength = 400f, keep = 48f)
        // Inside, half out, and larger than the pane with a gap beside it: all left alone.
        assertEquals(180f, moved(from = 150f, to = 180f, length = 200f), 0f)
        assertEquals(0f, moved(from = 150f, to = 0f, length = 200f), 0f)
        assertEquals(400f, moved(from = 150f, to = 400f, length = 200f), 0f)
        assertEquals(180f, moved(from = 0f, to = 180f, length = 1000f), 0f)
        // It stops with 48 left showing, at either end.
        assertEquals(-52f, moved(from = 150f, to = -300f, length = 200f), 0f)
        assertEquals(452f, moved(from = 150f, to = 900f, length = 200f), 0f)
        assertEquals(-852f, moved(from = 0f, to = -2000f, length = 1000f), 0f)
    }

    @Test fun theFingerThatLiftsLastFromAPinchDoesNotThrowThePicture() {
        // The second finger of a fast pinch, down for two frames more than the first, moving right and down.
        val speed = VelocityTracker()
        listOf(1000L to 0f, 1008L to 30f, 1016L to 60f).forEach { (time, way) -> speed.addPosition(time, Offset(way, way)) }
        val left = speed.calculateVelocity()
        assertTrue("$left", left.x > 2000 && left.y > 2000)
        assertFalse(throwsPicture(pinched = 1000, letGo = 1016))
        // One that goes on dragging by itself may, as may one that never pinched.
        assertTrue(throwsPicture(pinched = 1000, letGo = 1300))
        assertTrue(throwsPicture(pinched = null, letGo = 1016))
    }

    @Test fun aPictureSmallerThanWhatMustShowStaysWhollyInside() {
        assertEquals(100f, movedInView(from = 200f, to = 0f, length = 30f, paneStart = 100f, paneLength = 400f, keep = 48f), 0f)
        assertEquals(470f, movedInView(from = 200f, to = 600f, length = 30f, paneStart = 100f, paneLength = 400f, keep = 48f), 0f)
    }

    @Test fun aPictureAlreadyFurtherOutIsNotPulledInOnlyStoppedFromGoingFurther() {
        fun moved(from: Float, to: Float) =
            movedInView(from, to, length = 200f, paneStart = 100f, paneLength = 400f, keep = 48f)
        // Only 10 of it shows at the top. Pushed further out it stays; pulled in it follows.
        assertEquals(-90f, moved(from = -90f, to = -120f), 0f)
        assertEquals(-70f, moved(from = -90f, to = -70f), 0f)
        assertEquals(490f, moved(from = 490f, to = 520f), 0f)
        assertEquals(470f, moved(from = 490f, to = 470f), 0f)
    }

    @Test fun aPaneThatChangesBringsBackOnlyAPictureItLeftOutOfSight() {
        assertEquals(0f, keptInView(edge = 0f, length = 200f, paneStart = 100f, paneLength = 400f, keep = 48f), 0f)
        // The pane shrank to end at 300: the picture at 400 is out of it.
        assertEquals(252f, keptInView(edge = 400f, length = 200f, paneStart = 100f, paneLength = 200f, keep = 48f), 0f)
        // A pane smaller than what must show keeps what it can.
        assertEquals(100f, keptInView(edge = 400f, length = 200f, paneStart = 100f, paneLength = 20f, keep = 48f), 0f)
    }
}
