package com.notebookplush.storage

import com.notebookplush.model.Document
import java.nio.charset.CharacterCodingException

/** A tab's file, compared with what the tab last read from it or wrote to it. */
internal sealed interface FileNow {
    data object AsSaved : FileNow
    data object Unreachable : FileNow
    class Changed(val read: TextCodec.Decoded) : FileNow
}

/**
 * What [bytes], the file's contents now, mean for this tab. Contents are compared rather than
 * dates, which cloud storage and some file managers do not keep.
 */
internal fun Document.fileNow(bytes: ByteArray): FileNow {
    val same = try { TextCodec.decode(bytes, savedEncoding) == savedText } catch (_: CharacterCodingException) { false }
    return if (same) FileNow.AsSaved else FileNow.Changed(TextCodec.detect(bytes, savedEncoding))
}

/** What to do about a file that another app has changed. */
internal enum class OutsideChange {
    /** The tab has nothing of its own, so it takes the file's text. */
    Reload,
    /** The file has come to hold just what the tab does. */
    Settled,
    /** Both have changed, and only the user can say which is to stay. */
    Ask,
}

internal fun Document.outsideChange(read: TextCodec.Decoded): OutsideChange = when {
    text == read.text && encoding == read.encoding -> OutsideChange.Settled
    modified -> OutsideChange.Ask
    // A file that is suddenly empty is more often a failed copy than someone's wish.
    read.text.isEmpty() -> OutsideChange.Ask
    else -> OutsideChange.Reload
}

/**
 * Reads a file through [read] for a comparison with [document], or returns null when it is being
 * written just now. A file that looks changed is read until it holds still, so that another app's
 * half-written one is not taken for its new contents; [writes] counts this app's own writes to
 * it, odd while one is under way, so that those are not either.
 */
internal fun checkFile(document: Document, writes: () -> Int, read: () -> ByteArray,
    pause: () -> Unit = { Thread.sleep(300) }): FileNow? {
    val counted = writes()
    if (counted % 2 != 0) return null
    val now = try { settledContents(document, read, pause) } catch (_: Exception) { FileNow.Unreachable }
    return if (writes() == counted) now else null
}

private fun settledContents(document: Document, read: () -> ByteArray, pause: () -> Unit): FileNow? {
    var bytes = read()
    repeat(10) {
        val now = document.fileNow(bytes)
        if (now == FileNow.AsSaved) return now
        pause()
        val again = read()
        if (again.contentEquals(bytes)) return now
        bytes = again
    }
    return null
}
