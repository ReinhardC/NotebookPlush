package com.notebookplush

import com.notebookplush.model.Document
import com.notebookplush.model.PreviewMode
import com.notebookplush.model.isMarkdownFile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownPreviewModelTest {
    @Test fun markdownIsRecognizedByExtensionInAnyCase() {
        for (name in listOf("notes.md", "README.MD", "a.b.Md", "long.markdown")) {
            assertTrue(name, Document(1, name).isMarkdown)
        }
        for (name in listOf("untitled.json", "notes.txt", "md", "notes.md.txt", "notesmd", "")) {
            assertFalse(name, Document(1, name).isMarkdown)
        }
        assertTrue(isMarkdownFile("Save as name.md"))
        assertFalse(isMarkdownFile("Save as name.json"))
    }

    @Test fun previewButtonCyclesOffSplitFullAndBackToOff() {
        assertEquals(PreviewMode.Split, PreviewMode.Off.next)
        assertEquals(PreviewMode.Full, PreviewMode.Split.next)
        assertEquals(PreviewMode.Off, PreviewMode.Full.next)
    }
}
