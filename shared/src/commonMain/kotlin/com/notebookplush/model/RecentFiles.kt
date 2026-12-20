package com.notebookplush.model

/** A file that was opened or saved, by the address it was reached at and the name it had then. */
data class RecentFile(val uri: String, val name: String)

/** How many the Open button's list keeps. */
const val RecentFilesLimit = 10

/** [file] at the front of [recent], and no longer further down. */
fun recordRecent(recent: List<RecentFile>, file: RecentFile): List<RecentFile> =
    (listOf(file) + recent.filterNot { it.uri == file.uri }).take(RecentFilesLimit)

fun forgetRecent(recent: List<RecentFile>, uri: String): List<RecentFile> = recent.filterNot { it.uri == uri }
