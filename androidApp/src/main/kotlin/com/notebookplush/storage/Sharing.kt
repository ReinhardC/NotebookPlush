package com.notebookplush.storage

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import com.notebookplush.model.Document
import com.notebookplush.model.isJsonFile
import com.notebookplush.model.isMarkdownFile
import java.io.File
import java.io.IOException

/** The type of a file by its name. */
internal fun mimeType(name: String): String = when {
    isJsonFile(name) -> "application/json"
    // As plain text a Markdown name would get .txt appended by the picker of Save as.
    isMarkdownFile(name) -> "text/markdown"
    else -> "text/plain"
}

/** The types the Open picker offers: those of text files, and the one for files of no known type. */
internal val TextTypes = arrayOf(
    "text/*", "application/json", "application/x-json", "application/yaml", "application/x-yaml", "application/toml",
    "application/xml", "application/javascript", "application/x-javascript", "application/x-sh", "application/sql",
    "application/octet-stream",
)

/**
 * The type to give the picker of Save as, which adds an ending of its own to a name whose ending does
 * not go with the type. [known] is the device's type for an ending; no ending is added to the general type.
 */
internal fun saveType(name: String, known: (String) -> String?): String {
    val type = mimeType(name)
    val ending = fileEnding(name)
    return if (type != "text/plain" || ending == null) type else known(ending) ?: "application/octet-stream"
}

/** The ending of [name] in lower case, such as `yaml`; null when what follows the last dot is no ending, as in `Notes 24.12`. */
internal fun fileEnding(name: String): String? = name.substringAfterLast('.', "").lowercase()
    .takeIf { it.length in 1..10 && it.all { c -> c in 'a'..'z' || c in '0'..'9' } && it.any { c -> c in 'a'..'z' } }

/**
 * What another app shared as a [text], with its [subject] on a line above, such as the title of the
 * page a link is to, unless the text says it already. Null when there is nothing in it.
 */
internal fun sharedText(text: CharSequence?, subject: CharSequence?): String? {
    val body = text?.toString().orEmpty()
    val title = subject?.toString()?.trim().orEmpty()
    return when {
        body.isBlank() -> title.ifEmpty { null }
        title in body -> body
        else -> "$title\n$body"
    }
}

/** Writes a copy of [document], as Save would write it, for other apps to read, and returns its address. */
internal fun shareCopy(context: Context, document: Document): Uri {
    val copies = File(context.cacheDir, "shared")
    val now = System.currentTimeMillis()
    // An app may read its copy long after the list of apps has closed, so each stays for a day.
    copies.listFiles()?.filter { now - it.lastModified() > CopyLife }?.forEach { it.deleteRecursively() }
    // A folder each, so that a copy keeps the file's name and never replaces one that is being read.
    val folder = File(copies, now.toString())
    if (!folder.isDirectory && !folder.mkdirs()) throw IOException("no room for a copy")
    val copy = File(folder, shareName(document.name))
    copy.writeBytes(TextCodec.encode(document.text, document.encoding))
    return FileProvider.getUriForFile(context, "${context.packageName}.files", copy)
}

/** [name] as the name of a file in a folder of this app, which other apps' names may not be fit for. */
internal fun shareName(name: String): String {
    val safe = name.map { if (it == '/' || it == '\\' || it.isISOControl()) '_' else it }.joinToString("").trim()
    if (safe.isEmpty() || safe == "." || safe == "..") return "untitled.txt"
    // A name can have 255 bytes, and a character takes up to three. The ending says what the file is.
    val ending = safe.substringAfterLast('.', "").let { if (it.isEmpty() || it.length > 10) "" else ".$it" }
    return if (safe.length <= LongestName) safe else safe.take(LongestName - ending.length).trimEnd { it.isHighSurrogate() } + ending
}

private const val CopyLife = 24 * 60 * 60 * 1000L
private const val LongestName = 80
