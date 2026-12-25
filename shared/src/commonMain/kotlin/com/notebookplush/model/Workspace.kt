package com.notebookplush.model

/**
 * The kinds of file the + tab makes: plain text on a tap, any of them from its long-press menu,
 * listed in this order. The name's ending is what decides how a tab is edited and shown.
 */
enum class NewFile(val menuLabel: String, val fileName: String) {
    Json("New JSON file", "untitled.json"),
    Markdown("New Markdown file", "untitled.md"),
    Text("New text file", "untitled.txt"),
}

data class Document(
    val id: Long,
    val name: String = NewFile.Text.fileName,
    val text: String = "",
    val sourceUri: String? = null,
    val savedText: String = "",
    val cursorLine: Int = 0,
    val cursorColumn: Int = 0,
    /** What the next save writes the file in, and what it is in now. */
    val encoding: TextEncoding = TextEncoding.Utf8,
    val savedEncoding: TextEncoding = encoding,
) {
    val modified: Boolean get() = text != savedText || encoding != savedEncoding
    /** Markdown tabs offer the rendered preview beside their source. */
    val isMarkdown: Boolean get() = isMarkdownFile(name)
    /** CSV and TSV tabs offer theirs as a table. */
    val isTable: Boolean get() = isTableFile(name)
    val hasPreview: Boolean get() = isMarkdown || isTable
    val isJson: Boolean get() = isJsonFile(name)
    val isYaml: Boolean get() = isYamlFile(name)
    val isXml: Boolean get() = isXmlFile(name)
    val isHtml: Boolean get() = isHtmlFile(name)
}

fun isJsonFile(name: String): Boolean = name.endsWith(".json", true)

fun isMarkdownFile(name: String): Boolean = name.endsWith(".md", true) || name.endsWith(".markdown", true)

fun isYamlFile(name: String): Boolean = name.endsWith(".yaml", true) || name.endsWith(".yml", true)

fun isHtmlFile(name: String): Boolean = name.endsWith(".html", true) || name.endsWith(".htm", true)

/** XML by its own ending or that of a common kind of file written in it. */
fun isXmlFile(name: String): Boolean = XmlEndings.any { name.endsWith(it, true) }

private val XmlEndings = listOf(".xml", ".svg", ".xsd", ".xsl", ".xslt", ".xhtml", ".plist", ".gpx", ".kml", ".rss")

/** How a tab with a preview divides the window between its source and the preview: rendered Markdown, or a table. */
enum class PreviewMode {
    Off, Split, Full;

    /** The toolbar button's cycle: off, split, full, and back to off. */
    val next: PreviewMode get() = entries[(ordinal + 1) % entries.size]
}

data class Workspace(
    val documents: List<Document> = listOf(Document(1)),
    val activeId: Long = documents.first().id,
) {
    init {
        require(documents.isNotEmpty())
        require(documents.map { it.id }.distinct().size == documents.size)
        require(documents.any { it.id == activeId })
    }
    val active: Document get() = documents.first { it.id == activeId }
    fun update(id: Long, change: (Document) -> Document): Workspace =
        copy(documents = documents.map { if (it.id == id) change(it) else it })
    fun select(id: Long): Workspace = if (documents.any { it.id == id }) copy(activeId = id) else this
    fun add(document: Document): Workspace = copy(documents = documents + document, activeId = document.id)
    /** Puts [id] at [place] in the order of the tabs, counted from 0. */
    fun move(id: Long, place: Int): Workspace {
        val moved = documents.firstOrNull { it.id == id } ?: return this
        val others = documents.filterNot { it.id == id }
        return copy(documents = others.toMutableList().apply { add(place.coerceIn(0, others.size), moved) })
    }
    fun close(id: Long): Workspace = close(setOf(id))
    fun close(ids: Set<Long>, keepId: Long? = null): Workspace {
        val remaining = documents.filterNot { it.id in ids }
        if (remaining.isEmpty()) return Workspace(listOf(Document(nextId())))
        val next = when {
            remaining.any { it.id == keepId } -> requireNotNull(keepId)
            remaining.any { it.id == activeId } -> activeId
            else -> documents.drop(documents.indexOfFirst { it.id == activeId } + 1)
                .firstOrNull { it.id !in ids }?.id ?: remaining.last().id
        }
        return Workspace(remaining, next)
    }
    fun nextId(): Long = (documents.maxOfOrNull { it.id } ?: 0) + 1
}
