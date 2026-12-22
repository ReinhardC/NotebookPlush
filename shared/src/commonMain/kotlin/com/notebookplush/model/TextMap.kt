package com.notebookplush.model

import kotlin.math.ceil

/** Shrinks a text that is [length] pixels long, from [start] in its scrolling area, to a map of it that is [height] high. */
class TextMapScale(private val start: Float, length: Float, val height: Float) {
    val scale = if (length > 0) height / length else 0f

    /** How far down the map [place] is, a height in the scrolling area; the margins around the text are at its ends. */
    fun at(place: Float): Float = ((place - start) * scale).coerceIn(0f, height)

    /** Every how manieth row to draw, for rows [rowHeight] high in the text: at most one for each pixel of the map. */
    fun step(rowHeight: Int): Int {
        val shrunk = rowHeight * scale
        return if (shrunk > 0) ceil(1 / shrunk).toInt().coerceAtLeast(1) else 1
    }
}

/** The part of [line] from column [from] up to [to] as it is spaced on the screen, tabs as spaces, and cut after [columns]. */
fun mapRow(line: CharSequence, from: Int, to: Int, tabWidth: Int, columns: Int): String {
    val row = StringBuilder()
    var at = from
    while (at < to && row.length < columns) {
        val character = line[at++]
        if (character == '\t') repeat(tabWidth) { row.append(' ') } else row.append(character)
    }
    return row.toString().take(columns)
}

/** The stretches of [row] without spaces. */
fun wordsOf(row: String): List<IntRange> {
    val words = ArrayList<IntRange>()
    var start = -1
    for (at in 0..row.length) {
        val blank = at == row.length || row[at].isWhitespace()
        if (blank && start >= 0) {
            words += start until at
            start = -1
        } else if (!blank && start < 0) start = at
    }
    return words
}
