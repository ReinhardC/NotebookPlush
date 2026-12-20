package com.notebookplush.model

/** Characters [start] until [end] of a text, replaced by [replacement]. */
data class TextChange(val start: Int, val end: Int, val replacement: String) {
    /** Where a caret at [caret] belongs afterwards, or null when the text around it is replaced. */
    fun caretAfter(caret: Int): Int? = when {
        caret <= start -> caret
        caret >= end -> caret + replacement.length - (end - start)
        else -> null
    }
}

/**
 * The one stretch in which [new] differs from [old], or null when they are the same. Putting only
 * that in leaves the caret, the scrolling, and Undo as they are. A line break of two characters
 * and an emoji are never split. Neither side of the change is empty unless its whole text is,
 * since the editor only counts a replacement as one step for Undo when it takes and gives.
 */
fun textChange(old: String, new: String): TextChange? {
    if (old == new) return null
    val shorter = minOf(old.length, new.length)
    var before = 0
    while (before < shorter && old[before] == new[before]) before++
    var after = 0
    while (after < shorter - before && old[old.length - 1 - after] == new[new.length - 1 - after]) after++
    while (before > 0 && (old.splitsAt(before) || new.splitsAt(before))) before--
    while (after > 0 && (old.splitsAt(old.length - after) || new.splitsAt(new.length - after))) after--
    if (before + after == shorter) {
        if (before > 0) {
            before--
            while (before > 0 && (old.splitsAt(before) || new.splitsAt(before))) before--
        } else if (after > 0) {
            after--
            while (after > 0 && (old.splitsAt(old.length - after) || new.splitsAt(new.length - after))) after--
        }
    }
    return TextChange(before, old.length - after, new.substring(before, new.length - after))
}

private fun String.splitsAt(index: Int): Boolean = index in 1 until length &&
    ((this[index - 1] == '\r' && this[index] == '\n') || (this[index - 1].isHighSurrogate() && this[index].isLowSurrogate()))
