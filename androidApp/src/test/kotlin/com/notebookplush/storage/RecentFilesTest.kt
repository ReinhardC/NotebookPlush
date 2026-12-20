package com.notebookplush.storage

import com.notebookplush.model.RecentFile
import com.notebookplush.model.forgetRecent
import com.notebookplush.model.recordRecent
import org.junit.Assert.assertEquals
import org.junit.Test

class RecentFilesTest {
    private fun file(number: Int) = RecentFile("content://files/$number", "file $number.txt")

    @Test fun theNewestComesFirstOnceAndTheTenthIsTheLast() {
        var recent = emptyList<RecentFile>()
        (1..12).forEach { recent = recordRecent(recent, file(it)) }
        assertEquals((12 downTo 3).map(::file), recent)
        // Opened again, under a new name, it moves to the front instead of standing twice.
        recent = recordRecent(recent, RecentFile(file(7).uri, "renamed.md"))
        assertEquals(listOf("renamed.md", "file 12.txt", "file 11.txt"), recent.take(3).map { it.name })
        assertEquals(10, recent.size)
        assertEquals(9, forgetRecent(recent, file(7).uri).size)
        assertEquals(recent, forgetRecent(recent, "content://elsewhere"))
    }

    @Test fun theListIsKeptAndReadBack() {
        val recent = listOf(RecentFile("content://a/1", "Grüße \"1\".md"), file(2))
        assertEquals(recent, RecentFilesCodec.decode(RecentFilesCodec.encode(recent)))
        assertEquals(emptyList<RecentFile>(), RecentFilesCodec.decode(null))
        assertEquals(emptyList<RecentFile>(), RecentFilesCodec.decode("not json"))
        // Entries without an address are passed over, and one without a name is called by its address.
        assertEquals(listOf(RecentFile("content://a/notes.txt", "notes.txt")),
            RecentFilesCodec.decode("""[{"name":"x"},{"uri":"content://a/notes.txt"},3]"""))
    }
}
