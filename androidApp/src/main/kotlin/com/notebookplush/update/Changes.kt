package com.notebookplush.update

/** The list of changes this build was made with: dates, each followed by its changes, newest first. */
internal const val ChangesAsset = "changes.txt"

private const val Mark = "- "

internal fun changeLines(text: String): List<String> =
    text.lines().map { it.trim() }.filter { it.startsWith(Mark) }.map { it.removePrefix(Mark).trim() }

/** The changes that came with a release, newest first. Those from before there was a list have a [date] but no [version]. */
internal data class ReleaseChanges(val version: String, val date: String, val changes: List<String>)

/** What an update brings: the changes it lists that the [installed] build does not, however many versions were skipped. */
internal fun newReleases(offered: List<ReleaseChanges>, installed: String): List<ReleaseChanges> {
    val known = changeLines(installed).toSet()
    return offered.map { it.copy(changes = it.changes - known) }.filter { it.changes.isNotEmpty() }
}

/** The releases of the newest day. */
internal fun latestReleases(releases: List<ReleaseChanges>): List<ReleaseChanges> =
    releases.takeWhile { it.date == releases.first().date }

/** The changes of the newest day in the app's own list, which does not know the releases: for when the feed cannot be reached. */
internal fun latestChanges(text: String): List<ReleaseChanges> {
    val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
    val changes = lines.drop(1).takeWhile { it.startsWith(Mark) }.map { it.removePrefix(Mark).trim() }
    return if (changes.isEmpty()) emptyList() else listOf(ReleaseChanges("", lines.first(), changes.reversed()))
}
