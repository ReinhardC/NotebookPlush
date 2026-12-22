package com.notebookplush.model

/**
 * Where the mark of the task box at [offset] is, `x` or a space between its brackets; null when no
 * box is there, as when [text] was edited since the offset was taken.
 */
fun taskMark(text: String, offset: Int): Int? {
    val mark = offset + 1
    return mark.takeIf { offset >= 0 && mark + 1 < text.length && text[offset] == '[' && text[mark] in " xX" && text[mark + 1] == ']' }
}

fun isTicked(mark: Char): Boolean = mark == 'x' || mark == 'X'

/** What is written in a box in place of [mark] to turn it over. */
fun turnedMark(mark: Char): String = if (isTicked(mark)) " " else "x"
