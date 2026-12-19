package com.notebookplush

import com.notebookplush.model.blockAt
import com.notebookplush.model.editedAt
import com.notebookplush.model.partOfBlock
import com.notebookplush.model.scrollToShow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PreviewFollowTest {
    @Test fun anEditBeginsWhereTheTextFirstDiffers() {
        assertEquals(6, editedAt("# One\n\ntext", "# One\nmore\n\ntext"))
        assertEquals(4, editedAt("text", "text more"))
        assertEquals(4, editedAt("text more", "text"))
        assertEquals(0, editedAt("", "new"))
        assertNull(editedAt("same", "same"))
    }

    @Test fun anEditBelongsToTheBlockItIsInOrFollows() {
        // Blocks start at 0, 10 and 40.
        val starts = listOf(0, 10, 40)
        assertEquals(0, blockAt(starts, 0))
        assertEquals(0, blockAt(starts, 9))
        assertEquals(1, blockAt(starts, 10))
        assertEquals(1, blockAt(starts, 39))
        assertEquals(2, blockAt(starts, 40))
        assertEquals(2, blockAt(starts, 900))
    }

    @Test fun anEditAboveEveryBlockBelongsToTheFirstAndAnEmptyDocumentHasNone() {
        assertEquals(0, blockAt(listOf(5, 20), 2))
        assertEquals(0, blockAt(listOf(5), 2))
        assertEquals(-1, blockAt(emptyList(), 2))
    }

    @Test fun aPlaceInABlockIsAShareOfItsLength() {
        assertEquals(.25f, partOfBlock(offset = 20, start = 10, end = 50), 0f)
        assertEquals(0f, partOfBlock(offset = 4, start = 10, end = 50), 0f)
        assertEquals(1f, partOfBlock(offset = 70, start = 10, end = 50), 0f)
        assertEquals(0f, partOfBlock(offset = 10, start = 10, end = 10), 0f)
    }

    @Test fun thePreviewScrollsOnlyAsFarAsItMustToShowTheEdit() {
        // The view runs from 0 to 1000.
        assertEquals(0f, scrollToShow(from = 300f, to = 380f, viewStart = 0f, viewEnd = 1000f), 0f)
        assertEquals(-50f, scrollToShow(from = -50f, to = 30f, viewStart = 0f, viewEnd = 1000f), 0f)
        assertEquals(120f, scrollToShow(from = 1040f, to = 1120f, viewStart = 0f, viewEnd = 1000f), 0f)
        // Longer than the view, it shows from its start.
        assertEquals(200f, scrollToShow(from = 200f, to = 1500f, viewStart = 0f, viewEnd = 1000f), 0f)
    }
}
