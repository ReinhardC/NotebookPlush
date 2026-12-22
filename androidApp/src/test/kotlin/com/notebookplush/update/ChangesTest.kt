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
        val fifth = ReleaseChanges("0.2.9", "2026-01-03", listOf("Fifth"))
        val mixed = ReleaseChanges("0.2.8", "2026-01-02", listOf("Fourth", "Third"))
        val old = ReleaseChanges("0.2.7", "2026-01-02", listOf("Second", "First"))
        assertEquals(listOf(fifth, mixed.copy(changes = listOf("Fourth"))), newReleases(listOf(fifth, mixed, old), installed))
        assertEquals(emptyList<ReleaseChanges>(), newReleases(listOf(old), installed))
    }

    @Test fun theLatestChangesAreThoseOfTheNewestDate() {
        assertEquals(listOf(ReleaseChanges("", "2026-01-02", listOf("Third", "Second"))), latestChanges(installed))
        assertEquals(emptyList<ReleaseChanges>(), latestChanges(""))
        val releases = listOf("2026-01-02", "2026-01-02", "2026-01-01").map { ReleaseChanges("0.2.9", it, listOf("One")) }
        assertEquals(releases.take(2), latestReleases(releases))
        assertEquals(emptyList<ReleaseChanges>(), latestReleases(emptyList()))
    }

    @Test fun aManifestWithoutChangesIsStillAnUpdate() {
        assertEquals(emptyList<ReleaseChanges>(), UpdateManifest.parse("$manifest}").releases)
        assertEquals(listOf(ReleaseChanges("0.2.9", "2026-01-02", listOf("One", "Two"))), UpdateManifest.parse(
            """$manifest, "releases": [{"version": "0.2.9", "date": "2026-01-02", "changes": ["One", " ", "Two"]}, {}]}""").releases)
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
