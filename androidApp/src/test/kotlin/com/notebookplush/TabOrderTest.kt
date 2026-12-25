package com.notebookplush

import com.notebookplush.model.Document
import com.notebookplush.model.Workspace
import com.notebookplush.model.draggedPlace
import com.notebookplush.model.edgeScroll
import com.notebookplush.model.tabStarts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class TabOrderTest {
    private val files = (1L..4L).map { Document(it, text = "draft $it") }
    private val workspace = Workspace(files, 2)

    private fun Workspace.order() = documents.map { it.id }

    @Test fun aMovedTabTakesItsPlaceAndTheOthersKeepTheirOrder() {
        assertEquals(listOf(2L, 3L, 1L, 4L), workspace.move(1, 2).order())
        assertEquals(listOf(4L, 1L, 2L, 3L), workspace.move(4, 0).order())
        assertEquals(files.toSet(), workspace.move(4, 0).documents.toSet())
    }

    @Test fun movingLeavesTheSelectedTabSelected() {
        assertEquals(2L, workspace.move(2, 3).activeId)
        assertEquals(2L, workspace.move(3, 0).activeId)
    }

    @Test fun movingToTheSamePlacePastTheEndsOrAClosedTabIsHarmless() {
        assertEquals(workspace, workspace.move(3, 2))
        assertEquals(listOf(2L, 3L, 4L, 1L), workspace.move(1, 9).order())
        assertEquals(listOf(4L, 1L, 2L, 3L), workspace.move(4, -1).order())
        assertSame(workspace, workspace.move(7, 0))
    }

    @Test fun placesStartAfterTheTabsBeforeThem() {
        assertEquals(listOf(0, 104, 158), tabStarts(listOf(100, 50, 80), gap = 4))
        assertEquals(emptyList<Int>(), tabStarts(emptyList(), gap = 4))
    }

    @Test fun aDraggedTabTakesTheNearestPlace() {
        // Beside tabs of 100 and 50, it can start at 0, 104, and 158.
        val others = listOf(100, 50)
        assertEquals(0, draggedPlace(-20f, others, gap = 4))
        assertEquals(0, draggedPlace(51f, others, gap = 4))
        assertEquals(1, draggedPlace(53f, others, gap = 4))
        assertEquals(1, draggedPlace(130f, others, gap = 4))
        assertEquals(2, draggedPlace(132f, others, gap = 4))
        assertEquals(2, draggedPlace(900f, others, gap = 4))
        assertEquals(0, draggedPlace(30f, emptyList(), gap = 4))
    }

    @Test fun everyPlaceIsWithinReachOfATabThatStaysInTheRow() {
        // The widest tab beside narrow ones, and the other way round: its place is where it starts.
        for (others in listOf(listOf(88, 88, 88), listOf(168, 88, 168))) {
            (tabStarts(others, gap = 4) + (others.sum() + 4 * others.size)).forEachIndexed { place, start ->
                assertEquals(place, draggedPlace(start.toFloat(), others, gap = 4))
            }
        }
    }

    @Test fun theRowScrollsOnlyWhileATabIsHeldNearAnEnd() {
        assertEquals(0f, edgeScroll(150f, room = 300f, margin = 40f), 0f)
        assertEquals(0f, edgeScroll(40f, room = 300f, margin = 40f), 0f)
        assertEquals(-.5f, edgeScroll(20f, room = 300f, margin = 40f), 1e-6f)
        assertEquals(.5f, edgeScroll(280f, room = 300f, margin = 40f), 1e-6f)
        assertEquals(-1f, edgeScroll(-90f, room = 300f, margin = 40f), 0f)
        assertEquals(1f, edgeScroll(500f, room = 300f, margin = 40f), 0f)
    }
}
