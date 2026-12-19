package com.notebookplush.model

import kotlin.io.encoding.Base64

/** Where a Markdown image comes from, read off its link. */
sealed interface ImageLink {
    /** Fetched over the network. */
    data class Web(val url: String) : ImageLink
    /** Carried in the document itself, as a `data:` link. */
    class Embedded(val bytes: ByteArray) : ImageLink
    /** A file on the device: [path] is absolute, or relative to the document's folder. */
    data class Local(val path: String) : ImageLink
    /** Nothing the preview can load. */
    data object Unsupported : ImageLink
}

fun parseImageLink(link: String): ImageLink {
    // Markdown allows a destination in angle brackets, for paths with spaces.
    val trimmed = link.trim().removeSurrounding("<", ">").trim()
    return when (schemeOf(trimmed)) {
        "http", "https" -> ImageLink.Web(trimmed)
        "data" -> decodeDataLink(trimmed)?.let(ImageLink::Embedded) ?: ImageLink.Unsupported
        "file" -> {
            val rest = trimmed.substring(5)
            // file:///path and file://host/path both drop the host; file:/path has none.
            val path = if (rest.startsWith("//")) rest.drop(2).let { it.drop(it.indexOf('/').coerceAtLeast(0)) } else rest
            localLink(path)
        }
        // Protocol-relative, as web pages write it.
        null -> if (trimmed.startsWith("//")) ImageLink.Web("https:$trimmed") else localLink(trimmed)
        // Anything else, a Windows drive letter included, is nothing to load here.
        else -> ImageLink.Unsupported
    }
}

private fun localLink(written: String): ImageLink {
    val path = percentDecode(written.substringBefore('#').substringBefore('?')).decodeToString()
    return if (path.isBlank()) ImageLink.Unsupported else ImageLink.Local(path)
}

/** Lower-cased scheme of a link, or null for a plain path. */
private fun schemeOf(link: String): String? {
    val colon = link.indexOf(':')
    if (colon <= 0 || !link[0].isLetter()) return null
    for (i in 1 until colon) if (!(link[i].isLetterOrDigit() || link[i] in "+.-")) return null
    return link.substring(0, colon).lowercase()
}

private fun isLocalLink(link: String): Boolean = when (schemeOf(link.trim())) {
    null -> !link.trim().startsWith("//") && link.isNotBlank()
    "file" -> true
    else -> false
}

/** The bytes of a `data:[type][;base64],content` link, or null when it does not decode. */
private fun decodeDataLink(link: String): ByteArray? {
    val comma = link.indexOf(',')
    if (comma < 0) return null
    val content = link.substring(comma + 1)
    val bytes = if (link.substring(0, comma).endsWith(";base64", ignoreCase = true)) runCatching {
        // Mime decoding skips the line breaks and spaces long links are sometimes wrapped with.
        LenientBase64.decode(if ('%' in content) percentDecode(content).decodeToString() else content)
    }.getOrNull() else percentDecode(content)
    return bytes?.takeIf { it.isNotEmpty() }
}

private val LenientBase64 = Base64.Mime.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL)

/** Resolves %XX escapes; anything that is not one stays as written. */
private fun percentDecode(text: String): ByteArray {
    if ('%' !in text) return text.encodeToByteArray()
    val out = ArrayList<Byte>(text.length)
    var i = 0
    while (i < text.length) {
        val high = text.getOrNull(i + 1)?.digitToIntOrNull(16)
        val low = text.getOrNull(i + 2)?.digitToIntOrNull(16)
        if (text[i] == '%' && high != null && low != null) {
            out += (high * 16 + low).toByte()
            i += 3
        } else {
            val end = text.indexOf('%', i + 1).let { if (it < 0) text.length else it }
            text.substring(i, end).encodeToByteArray().forEach { out += it }
            i = end
        }
    }
    return out.toByteArray()
}

/**
 * Whether a Markdown document shows pictures from files on the device, which the preview can
 * only load with access to them. Reads the image syntax line by line and skips fenced code, so
 * it can run on every edit; an image written across several lines is not noticed.
 */
fun hasLocalImages(markdown: String): Boolean {
    if ("![" !in markdown) return false
    val definitions = HashMap<String, String>()
    val references = ArrayList<String>()
    var fence: String? = null
    for (line in markdown.lineSequence()) {
        val start = line.trimStart()
        val marker = start.takeWhile { it == '`' }.ifEmpty { start.takeWhile { it == '~' } }
        if (fence != null) {
            if (marker.length >= fence.length && marker[0] == fence[0] && start.drop(marker.length).isBlank()) fence = null
            continue
        }
        if (marker.length >= 3) { fence = marker; continue }
        Definition.find(line)?.let { definitions[it.groupValues[1].trim().lowercase()] = it.groupValues[2] }
        if ("![" !in line) continue
        for (image in InlineImage.findAll(line)) if (isLocalLink(image.groupValues[1].removeSurrounding("<", ">"))) return true
        for (image in ReferenceImage.findAll(line)) references += image.groupValues[2].ifBlank { image.groupValues[1] }
    }
    return references.any { label -> definitions[label.trim().lowercase()]?.let { isLocalLink(it.removeSurrounding("<", ">")) } == true }
}

private val InlineImage = Regex("""!\[[^\]]*]\(\s*(<[^>]*>|[^)\s]+)""")
private val ReferenceImage = Regex("""!\[([^\]]*)](?:\[([^\]]*)])?(?!\()""")
private val Definition = Regex("""^ {0,3}\[([^\]]+)]:\s*(<[^>]*>|\S+)""")

/** Whether the preview may read the pictures stored beside the open document. */
enum class ImageAccess {
    /** The app can read them. */
    Granted,
    /** It cannot yet, and the user has not been asked about this. */
    Ask,
    /** The user chose not to allow it; a short reminder stays in the preview. */
    Declined,
    /** Access would not help: where the document is stored is not known. */
    FolderUnknown,
}

/**
 * The preview's way to pictures on the device. [file] turns a path as the document writes it
 * into something the image loader reads, or null when there is no such readable file. A new
 * instance means the answers may have changed, and the preview loads its pictures again.
 */
class LocalImages(val access: ImageAccess, val file: (path: String) -> Any?) {
    companion object {
        /** No pictures from the device, and nothing to ask. */
        val None = LocalImages(ImageAccess.Granted) { null }
    }
}
