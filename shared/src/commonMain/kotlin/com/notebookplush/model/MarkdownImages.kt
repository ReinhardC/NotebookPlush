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
    /** Held by an app on the device, the gallery for one, under a `content:` address. */
    data class Content(val uri: String) : ImageLink
    /** Nothing the preview can load. */
    data object Unsupported : ImageLink
}

fun parseImageLink(link: String): ImageLink {
    // Markdown allows a destination in angle brackets, for paths with spaces.
    val trimmed = link.trim().removeSurrounding("<", ">").trim()
    return when (schemeOf(trimmed)) {
        "http", "https" -> ImageLink.Web(trimmed)
        "data" -> decodeDataLink(trimmed)?.let(ImageLink::Embedded) ?: ImageLink.Unsupported
        "content" -> ImageLink.Content(trimmed)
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

/** Where on the device a link as the document writes it points, if it points there at all. */
private fun devicePicture(written: String): DevicePictures {
    val link = written.trim().removeSurrounding("<", ">").trim()
    return when (schemeOf(link)) {
        null -> when {
            link.isBlank() || link.startsWith("//") -> DevicePictures.None
            link.startsWith("/") -> DevicePictures.Elsewhere
            else -> DevicePictures.Beside
        }
        "file", "content" -> DevicePictures.Elsewhere
        else -> DevicePictures.None
    }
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

/** What the pictures a document takes from the device ask of the app before the preview can show them. */
enum class DevicePictures {
    /** It takes none from the device. */
    None,
    /** Each says where it is in full, as a path from the root or a `content:` address: the app needs access to files. */
    Elsewhere,
    /** Some are found from the document's own folder, which the app has to know as well. */
    Beside,
}

/**
 * The pictures a Markdown document takes from the device, which the preview can only load with
 * access to them. Reads the image syntax line by line and skips code, fenced or within a line,
 * so it can run on every edit; an image written across several lines is not noticed.
 */
fun devicePictures(markdown: String): DevicePictures {
    if ("![" !in markdown) return DevicePictures.None
    val definitions = HashMap<String, String>()
    val references = ArrayList<String>()
    var found = DevicePictures.None
    var fence: String? = null
    for (line in markdown.lineSequence()) {
        val inCode = fence != null
        fence = fenceAfter(fence, line)
        if (inCode || fence != null) continue
        Definition.find(line)?.let { definitions[it.groupValues[1].trim().lowercase()] = it.groupValues[2] }
        if ("![" !in line) continue
        // An image written as code is an example of one, and loads nothing.
        val shown = if ('`' in line) CodeSpan.replace(line, " ") else line
        for (image in InlineImage.findAll(shown)) found = maxOf(found, devicePicture(image.groupValues[1]))
        if (found == DevicePictures.Beside) return found
        for (image in ReferenceImage.findAll(shown)) references += image.groupValues[2].ifBlank { image.groupValues[1] }
    }
    for (label in references) definitions[label.trim().lowercase()]?.let { found = maxOf(found, devicePicture(it)) }
    return found
}

/** Whether a Markdown document shows pictures from the device at all. */
fun hasLocalImages(markdown: String): Boolean = devicePictures(markdown) != DevicePictures.None

private val InlineImage = Regex("""!\[[^\]]*]\(\s*(<[^>]*>|[^)\s]+)""")
private val ReferenceImage = Regex("""!\[([^\]]*)](?:\[([^\]]*)])?(?!\()""")
private val CodeSpan = Regex("""(`+)(?!`).*?(?<!`)\1(?!`)""")
private val Definition = Regex("""^ {0,3}\[([^\]]+)]:\s*(<[^>]*>|\S+)""")

/**
 * A Markdown document as the preview's parser can read it. The parser takes a link definition,
 * `[label]: destination`, only while the destination is under a thousand characters, and shows
 * a longer one as text; a picture kept in the document as a `data:` link is far longer. Such
 * lines are blanked out in [text], a space for each character so that every position stays
 * where it was, and their destinations are kept in [definitions] under their [definitionKey].
 */
class ParsableMarkdown(val text: String, val definitions: Map<String, String>)

/** Takes the link definitions too long for the parser out of [markdown]. Fenced code is left alone. */
fun liftLongDefinitions(markdown: String): ParsableMarkdown {
    if (!hasLineLongerThan(markdown, LongestParsedDestination)) return ParsableMarkdown(markdown, emptyMap())
    val definitions = HashMap<String, String>()
    val text = StringBuilder(markdown.length)
    var fence: String? = null
    var start = 0
    while (start <= markdown.length) {
        val end = markdown.indexOf('\n', start).let { if (it < 0) markdown.length else it }
        val long = end - start > LongestParsedDestination
        // A fence marker is short, so a long line never opens or closes code.
        if (!long) fence = fenceAfter(fence, markdown.substring(start, end))
        val definition = if (long && fence == null) longDefinition(markdown, start, end) else null
        if (definition != null) {
            // The first definition of a label is the one that counts.
            if (definition.first !in definitions) definitions[definition.first] = definition.second
            repeat(end - start) { text.append(' ') }
        } else text.append(markdown, start, end)
        if (end < markdown.length) text.append('\n')
        start = end + 1
    }
    return if (definitions.isEmpty()) ParsableMarkdown(markdown, emptyMap()) else ParsableMarkdown(text.toString(), definitions)
}

/** How a link label is looked up: without its brackets, and with case and the run of its spaces ignored. */
fun definitionKey(label: String): String =
    label.trim().removeSurrounding("[", "]").trim().lowercase().replace(Spaces, " ")

/** The destinations the parser reads end here; the margin keeps clear of how it counts. */
private const val LongestParsedDestination = 900

private val Spaces = Regex("""\s+""")
private val DefinitionTitle = Regex(""""[^"]*"|'[^']*'|\([^)]*\)""")

private fun hasLineLongerThan(text: String, length: Int): Boolean {
    var start = 0
    while (text.length - start > length) {
        val end = text.indexOf('\n', start)
        if (end < 0 || end - start > length) return true
        start = end + 1
    }
    return false
}

/** The fence that code is in after [line], given the one it was in before; null outside code. */
private fun fenceAfter(fence: String?, line: String): String? {
    val start = line.trimStart()
    val marker = start.takeWhile { it == '`' }.ifEmpty { start.takeWhile { it == '~' } }
    return when {
        fence == null -> marker.takeIf { it.length >= 3 }
        marker.length >= fence.length && marker[0] == fence[0] && start.drop(marker.length).isBlank() -> null
        else -> fence
    }
}

/**
 * The key and destination of the link definition on the line from [start] to [end], when it is
 * one and its destination is too long for the parser. Read by hand: the line may be a hundred
 * thousand characters long.
 */
private fun longDefinition(text: String, start: Int, end: Int): Pair<String, String>? {
    var open = start
    while (open < end && text[open] == ' ') open++
    if (open - start > 3 || open >= end || text[open] != '[') return null
    val close = text.indexOf(']', open + 1)
    if (close < 0 || close + 1 >= end || text[close + 1] != ':') return null
    val label = text.substring(open + 1, close)
    if (label.isBlank() || '[' in label) return null
    var from = close + 2
    while (from < end && text[from].isWhitespace()) from++
    if (from >= end) return null
    val destination: String
    var after: Int
    if (text[from] == '<') {
        after = text.indexOf('>', from + 1)
        if (after < 0 || after >= end) return null
        destination = text.substring(from + 1, after++)
    } else {
        after = from
        while (after < end && !text[after].isWhitespace()) after++
        destination = text.substring(from, after)
    }
    if (destination.length <= LongestParsedDestination) return null
    val title = text.substring(after, end).trim()
    if (title.isNotEmpty() && !DefinitionTitle.matches(title)) return null
    return definitionKey(label) to destination
}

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
 * The preview's way to pictures on the device. [access] is for those beside the document and
 * [elsewhere] for those addressed in full. [file] turns a path as the document writes it into
 * something the image loader reads, or null when there is no such readable file. A new
 * instance means the answers may have changed, and the preview loads its pictures again.
 */
class LocalImages(val access: ImageAccess, val elsewhere: ImageAccess, val file: (path: String) -> Any?) {
    /** What stands between the preview and pictures of the kind [wanted], or null when nothing does. */
    fun missing(wanted: DevicePictures): ImageAccess? = when (wanted) {
        DevicePictures.None -> null
        DevicePictures.Elsewhere -> elsewhere
        DevicePictures.Beside -> access
    }.takeIf { it != ImageAccess.Granted }

    companion object {
        /** No pictures from the device, and nothing to ask. */
        val None = LocalImages(ImageAccess.Granted, ImageAccess.Granted) { null }
    }
}
