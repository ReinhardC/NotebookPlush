package com.notebookplush.storage

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import java.io.File

/**
 * Finds the file behind a document's link, for the Markdown preview to load the pictures stored
 * beside it. Documents arrive as content links, which name no folder; the common providers'
 * links can be read back into a path, others cannot. A path is only a candidate until the app
 * has access to shared storage and finds a file there.
 */
internal object DocumentFolder {
    /** Whether the app may read any file in shared storage. */
    fun hasAccess(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) Environment.isExternalStorageManager()
        else context.checkSelfPermission(Manifest.permission.READ_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
    }.getOrDefault(false) // The lookup throws where there is no shared storage at all.

    /** Where the document at [uri] is probably stored, or null when its link does not say. */
    fun candidate(context: Context, uri: Uri): File? = runCatching {
        val primary = Environment.getExternalStorageDirectory().path
        when (uri.scheme) {
            "file" -> uri.path
            "content" -> {
                // Read off the link itself: asking the system whether its provider is a documents
                // provider depends on which other packages this app is allowed to see.
                val id = runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
                id?.let { documentPath(uri.authority, it, primary) }
                    ?: id?.let { mediaRow(uri.authority, it) }
                        ?.let { dataColumn(context, ContentUris.withAppendedId(MediaStore.Files.getContentUri("external"), it)) }
                    ?: dataColumn(context, uri)
                    ?: pathInLink(uri.path.orEmpty(), primary)
            }
            else -> null
        }?.takeIf { it.startsWith("/") }?.let(::File)
    }.getOrNull()

    /** The path a provider reports for one of its rows; most no longer do. */
    private fun dataColumn(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(MediaStore.MediaColumns.DATA), null, null, null)?.use {
            if (it.moveToFirst()) it.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() }
}

/**
 * The path a system file provider's document id stands for: `primary:Notes/a.md` on internal
 * storage, `1A2B-3C4D:Notes/a.md` on a card, `raw:/storage/...` in Downloads.
 */
internal fun documentPath(authority: String?, documentId: String, primaryRoot: String): String? = when (authority) {
    "com.android.externalstorage.documents" -> {
        val volume = documentId.substringBefore(':')
        val path = documentId.substringAfter(':', "")
        when {
            ':' !in documentId || volume.isBlank() -> null
            volume.equals("primary", ignoreCase = true) -> "$primaryRoot/$path"
            volume.equals("home", ignoreCase = true) -> "$primaryRoot/Documents/$path"
            else -> "/storage/$volume/$path"
        }
    }
    "com.android.providers.downloads.documents" -> documentId.takeIf { it.startsWith("raw:/") }?.removePrefix("raw:")
    else -> null
}

/** The media library row behind ids such as `msf:1234` (Downloads) and `document:1234` (Media). */
internal fun mediaRow(authority: String?, documentId: String): Long? =
    if (authority != "com.android.providers.downloads.documents" && authority != "com.android.providers.media.documents") null
    else documentId.substringAfter(':', "").toLongOrNull()

/**
 * File managers that open a file with another app often keep its place in the link:
 * `/external_files/Notes/a.md`, or the whole `/storage/emulated/0/Notes/a.md` after a prefix.
 */
@Suppress("SdCardPath") // Matched in another app's link, not used to reach storage.
internal fun pathInLink(path: String, primaryRoot: String): String? {
    for (root in listOf("/storage/", "/sdcard/", "/mnt/")) {
        val at = path.indexOf(root)
        if (at >= 0) return path.substring(at)
    }
    val first = path.trimStart('/').substringBefore('/')
    val rest = path.trimStart('/').substringAfter('/', "")
    return if (first in SharedStorageNames && rest.isNotEmpty()) "$primaryRoot/$rest" else null
}

private val SharedStorageNames = setOf("external_files", "external", "external_storage", "external-files", "sdcard")
