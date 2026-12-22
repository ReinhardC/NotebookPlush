package com.notebookplush.update

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChangesTest {
    private val installed = "2026-01-02\n- Second\n- Third\n\n2026-01-01\n- First\n"
    private val manifest = """{"schema": 1, "versionCode": 2, "versionName": "2", "applicationId": "a", "size": 1,
        "sha256": "${"a".repeat(64)}", "commit": "${"b".repeat(40)}""""

    @Test fun anUpdateShowsOnlyWhatTheInstalledBuildLacks() {
        assertEquals(listOf("Fifth", "Fourth"), newChanges(listOf("Fifth", "Fourth", "Second", "Third", "First"), installed))
        assertEquals(emptyList<String>(), newChanges(changeLines(installed), installed))
    }

    @Test fun theLatestChangesAreThoseOfTheNewestDate() {
        assertEquals(listOf("Second", "Third"), latestChanges(installed))
        assertEquals(emptyList<String>(), latestChanges(""))
    }

    @Test fun aManifestWithoutChangesIsStillAnUpdate() {
        assertEquals(emptyList<String>(), UpdateManifest.parse("$manifest}").changes)
        assertEquals(listOf("One", "Two"), UpdateManifest.parse("""$manifest, "changes": ["One", " ", "Two"]}""").changes)
    }

    @Test fun theListIsWrittenAsTheAppReadsIt() {
        val text = File("src/main/assets/$ChangesAsset").readText()
        val date = Regex("""\d{4}-\d{2}-\d{2}""")
        for (line in text.lines().filter { it.isNotBlank() })
            assertTrue(line, line.matches(date) || (line.startsWith("- ") && line.length in 4..102))
        val dates = text.lines().filter { it.matches(date) }
        assertEquals(dates.sortedDescending().distinct(), dates)
        assertEquals(changeLines(text).distinct(), changeLines(text))
        assertTrue(latestChanges(text).isNotEmpty())
    }
}
