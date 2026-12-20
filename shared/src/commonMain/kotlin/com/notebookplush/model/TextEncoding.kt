package com.notebookplush.model

/**
 * The encodings a file can be read and written in, listed in this order. [charset] is the name
 * the platform knows it by, and [mark] the bytes that open such a file: they are looked for when
 * a file is read, never part of its text, and written back.
 */
enum class TextEncoding(val label: String, val charset: String, val mark: List<Int> = emptyList()) {
    Utf8("UTF-8", "UTF-8"),
    Utf8Bom("UTF-8 with BOM", "UTF-8", listOf(0xEF, 0xBB, 0xBF)),
    Utf16Le("UTF-16 LE", "UTF-16LE", listOf(0xFF, 0xFE)),
    Utf16Be("UTF-16 BE", "UTF-16BE", listOf(0xFE, 0xFF)),
    Windows1252("Western (Windows-1252)", "windows-1252"),
    Iso8859x1("Western (ISO 8859-1)", "ISO-8859-1"),
    Iso8859x15("Western (ISO 8859-15)", "ISO-8859-15"),
    Windows1250("Central European (Windows-1250)", "windows-1250"),
    Windows1251("Cyrillic (Windows-1251)", "windows-1251"),
    ShiftJis("Japanese (Shift JIS)", "Shift_JIS"),
    Gb18030("Chinese (GB 18030)", "GB18030");

    /** Whether it can write every character there is. */
    val unicode: Boolean get() = charset.startsWith("UTF") || this == Gb18030

    companion object {
        /** By the [name] it was stored under; a file from before encodings were kept was UTF-8. */
        fun named(name: String?): TextEncoding = entries.firstOrNull { it.name == name } ?: Utf8
    }
}
