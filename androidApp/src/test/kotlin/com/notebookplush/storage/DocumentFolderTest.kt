package com.notebookplush.storage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DocumentFolderTest {
    private val primary = "/storage/emulated/0"
    private val files = "com.android.externalstorage.documents"
    private val downloads = "com.android.providers.downloads.documents"

    @Test fun storageDocumentIdsNameTheirPath() {
        assertEquals("/storage/emulated/0/Notes/project/readme.md", documentPath(files, "primary:Notes/project/readme.md", primary))
        assertEquals("/storage/emulated/0/a:b.md", documentPath(files, "PRIMARY:a:b.md", primary))
        assertEquals("/storage/1A2B-3C4D/Notes/a.md", documentPath(files, "1A2B-3C4D:Notes/a.md", primary))
        assertEquals("/storage/emulated/0/Documents/a.md", documentPath(files, "home:a.md", primary))
        assertEquals("/storage/emulated/0/Download/a.md", documentPath(downloads, "raw:/storage/emulated/0/Download/a.md", primary))
    }

    @Test fun otherIdsDoNot() {
        assertNull(documentPath(files, "no-volume", primary))
        assertNull(documentPath(files, ":a.md", primary))
        assertNull(documentPath(downloads, "msf:1234", primary))
        assertNull(documentPath(downloads, "1234", primary))
        assertNull(documentPath("com.example.cloud", "primary:a.md", primary))
        assertNull(documentPath(null, "primary:a.md", primary))
    }

    @Test fun mediaIdsNameTheirRow() {
        assertEquals(1234L, mediaRow(downloads, "msf:1234"))
        assertEquals(77L, mediaRow("com.android.providers.media.documents", "document:77"))
        assertNull(mediaRow(downloads, "raw:/storage/emulated/0/Download/a.md"))
        assertNull(mediaRow(downloads, "1234"))
        assertNull(mediaRow(files, "primary:1234"))
    }

    @Test fun fileManagerLinksOftenCarryThePath() {
        assertEquals("/storage/emulated/0/Notes/a.md", pathInLink("/root/storage/emulated/0/Notes/a.md", primary))
        assertEquals("/storage/1A2B-3C4D/a.md", pathInLink("/storage/1A2B-3C4D/a.md", primary))
        assertEquals("/sdcard/Notes/a.md", pathInLink("/file/sdcard/Notes/a.md", primary))
        assertEquals("/storage/emulated/0/Notes/a.md", pathInLink("/external_files/Notes/a.md", primary))
        assertEquals("/storage/emulated/0/a.md", pathInLink("external/a.md", primary))
        assertNull(pathInLink("/file/123", primary))
        assertNull(pathInLink("/external_files", primary))
        assertNull(pathInLink("", primary))
    }
}
