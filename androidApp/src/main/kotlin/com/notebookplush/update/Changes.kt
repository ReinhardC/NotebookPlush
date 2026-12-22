package com.notebookplush.update

/** The list of changes this build was made with: dates, each followed by its changes, newest first. */
internal const val ChangesAsset = "changes.txt"

private const val Mark = "- "

internal fun changeLines(text: String): List<String> =
    text.lines().map { it.trim() }.filter { it.startsWith(Mark) }.map { it.removePrefix(Mark).trim() }

/** The changes under the newest date. */
internal fun latestChanges(text: String): List<String> =
    text.lines().map { it.trim() }.dropWhile { !it.startsWith(Mark) }.takeWhile { it.startsWith(Mark) }
        .map { it.removePrefix(Mark).trim() }

/** What an update brings: the changes it lists that the [installed] build does not, however many versions were skipped. */
internal fun newChanges(offered: List<String>, installed: String): List<String> = offered - changeLines(installed).toSet()
