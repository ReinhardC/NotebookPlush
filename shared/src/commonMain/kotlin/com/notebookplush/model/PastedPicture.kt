package com.notebookplush.model

import kotlin.io.encoding.Base64

/** The most a pasted picture may weigh in the document; a larger one is made smaller first. */
const val MaxPastedPictureBytes = 100 * 1024

/**
 * How a pasted picture is written into a Markdown document: [reference] goes where the
 * selection was, and [definition], the picture itself, at the very end of the text, where its
 * long line is out of the way.
 */
data class PictureEdit(val reference: String, val definition: String)

/**
 * Writes the picture in [dataLink] into [text] at the selection. A few selected words become
 * what the picture is said to show; the picture is named `picture-1`, `picture-2` and so on,
 * past the highest the document has.
 */
fun pastePicture(text: String, selectionStart: Int, selectionEnd: Int, dataLink: String): PictureEdit {
    val selected = text.substring(selectionStart, selectionEnd).trim()
    val shows = selected.takeIf { it.isNotEmpty() && it.length <= 80 && it.none { c -> c == '\n' || c == '[' || c == ']' } } ?: "picture"
    val number = (PictureName.findAll(text).mapNotNull { it.groupValues[1].toIntOrNull() }.maxOrNull() ?: 0) + 1
    val reference = "![$shows][picture-$number]"
    val before = text.substring(0, selectionStart) + reference + text.substring(selectionEnd)
    val lastLine = before.trimEnd().substringAfterLast('\n')
    val gap = when {
        // Definitions follow one another line by line; after anything else comes an empty line.
        AnyDefinition.containsMatchIn(lastLine.take(1200)) -> if (before.endsWith("\n")) "" else "\n"
        before.endsWith("\n\n") -> ""
        before.endsWith("\n") -> "\n"
        else -> "\n\n"
    }
    return PictureEdit(reference, "$gap[picture-$number]: $dataLink\n")
}

private val PictureName = Regex("""(?im)^ {0,3}\[picture-(\d+)]:""")
private val AnyDefinition = Regex("""^ {0,3}\[[^\]]+]:\s*\S""")

/** The `data:` link that carries [bytes] of the picture kind [type], such as `image/png`. */
fun pictureDataLink(type: String, bytes: ByteArray): String = "data:$type;base64,${Base64.encode(bytes)}"

/**
 * The kind of picture in [bytes], told by how the file begins: one of the kinds the preview
 * draws, or null for anything else.
 */
fun pictureType(bytes: ByteArray): String? {
    fun starts(vararg values: Int, at: Int = 0) =
        bytes.size >= at + values.size && values.indices.all { bytes[at + it].toInt() and 0xFF == values[it] }
    return when {
        starts(0x89, 'P'.code, 'N'.code, 'G'.code) -> "image/png"
        starts(0xFF, 0xD8, 0xFF) -> "image/jpeg"
        starts('G'.code, 'I'.code, 'F'.code, '8'.code) -> "image/gif"
        starts('R'.code, 'I'.code, 'F'.code, 'F'.code) && starts('W'.code, 'E'.code, 'B'.code, 'P'.code, at = 8) -> "image/webp"
        // A drawing is text, and says what it is within its first lines.
        bytes.decodeToString(0, minOf(bytes.size, 1024)).let { it.trimStart().startsWith("<") && "<svg" in it } -> "image/svg+xml"
        else -> null
    }
}

/**
 * The sizes to try, as the length of the longer side, when a picture [longest] on that side
 * has to be made lighter: its own size first, if that is moderate, then smaller ones.
 */
fun shrinkSides(longest: Int): List<Int> =
    (listOf(longest.coerceAtMost(1600)) + listOf(1280, 1024, 800, 640, 512, 400, 320, 256, 192, 128).filter { it < longest })
        .filter { it >= 1 }.distinct()
