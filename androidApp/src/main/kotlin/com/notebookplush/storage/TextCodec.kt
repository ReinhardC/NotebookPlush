package com.notebookplush.storage

import com.notebookplush.model.TextEncoding
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction

/**
 * Files' bytes to text and back. Nothing is ever replaced by a question mark on the way: bytes
 * that are not text in an encoding are refused in it, and so are characters it has no bytes for.
 */
internal object TextCodec {
    class Decoded(val text: String, val encoding: TextEncoding)

    /**
     * Reads [bytes] in the encoding they show: by their opening mark, else UTF-8 if they are valid
     * UTF-8, else [known], the encoding the file had before, else Western. The last of these takes
     * any bytes at all, so every file opens, and saving it unchanged writes the same bytes.
     */
    fun detect(bytes: ByteArray, known: TextEncoding = TextEncoding.Utf8): Decoded {
        val marked = TextEncoding.entries.filter { it.mark.isNotEmpty() && bytes.startsWith(it.mark) }
        // Plain ASCII is UTF-8 too, and so is most UTF-16 as bytes go, only full of zeros; a file
        // known to be in another encoding stays in it.
        val stays = when (known) {
            TextEncoding.Utf8, TextEncoding.Utf8Bom -> false
            TextEncoding.Utf16Le, TextEncoding.Utf16Be -> bytes.any { it == 0.toByte() }
            else -> true
        }
        val likely = if (stays) listOf(known, TextEncoding.Utf8) else listOf(TextEncoding.Utf8, known)
        (marked + likely + TextEncoding.Windows1252).forEach { encoding ->
            try { return Decoded(decode(bytes, encoding), encoding) } catch (_: CharacterCodingException) {}
        }
        return Decoded(decode(bytes, TextEncoding.Iso8859x1), TextEncoding.Iso8859x1)
    }

    /** Throws [CharacterCodingException] when [bytes] are not text in [encoding]. */
    fun decode(bytes: ByteArray, encoding: TextEncoding): String {
        val skipped = if (encoding.mark.isNotEmpty() && bytes.startsWith(encoding.mark)) encoding.mark.size else 0
        return Charset.forName(encoding.charset).newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT).onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes, skipped, bytes.size - skipped)).toString()
    }

    /** Throws [CharacterCodingException] when [encoding] lacks a character of [text]; see [missing]. */
    fun encode(text: String, encoding: TextEncoding): ByteArray {
        val encoded = Charset.forName(encoding.charset).newEncoder()
            // Half of a surrogate pair is not a character in any encoding, and must not stop a save.
            .onMalformedInput(CodingErrorAction.REPLACE).onUnmappableCharacter(CodingErrorAction.REPORT)
            .encode(CharBuffer.wrap(text))
        val mark = encoding.mark
        return ByteArray(mark.size + encoded.remaining()).also { bytes ->
            mark.forEachIndexed { index, value -> bytes[index] = value.toByte() }
            encoded.get(bytes, mark.size, bytes.size - mark.size)
        }
    }

    /** The first character of [text] that [encoding] cannot write, or null when it can write them all. */
    fun missing(text: String, encoding: TextEncoding): String? {
        if (encoding.unicode) return null
        val encoder = Charset.forName(encoding.charset).newEncoder()
        if (encoder.canEncode(text)) return null
        var index = 0
        while (index < text.length) {
            val size = Character.charCount(text.codePointAt(index))
            val character = text.substring(index, index + size)
            if (!(size == 1 && character[0].isSurrogate()) && !encoder.canEncode(character)) return character
            index += size
        }
        return null
    }

    private fun ByteArray.startsWith(mark: List<Int>): Boolean =
        size >= mark.size && mark.indices.all { this[it].toInt() and 0xFF == mark[it] }
}
