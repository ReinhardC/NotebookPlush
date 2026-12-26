package com.notebookplush.model

import org.intellij.markdown.parser.CancellationToken
import org.intellij.markdown.MarkdownElementTypes as Element
import org.intellij.markdown.MarkdownTokenTypes as Token
import org.intellij.markdown.ast.ASTNode
import org.intellij.markdown.flavours.gfm.GFMElementTypes
import org.intellij.markdown.flavours.gfm.GFMFlavourDescriptor
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import org.intellij.markdown.parser.LinkMap
import org.intellij.markdown.parser.MarkdownParser

/**
 * Remove parsed formatting, keeping the words, literal punctuation, image addresses and code content.
 *
 * Bullets, numbers, task boxes, quote marks and headings belong to a line, not to a word in it: they come
 * off only the lines that are selected as a whole.
 */
internal fun clearMarkdown(text: String, start: Int, end: Int): FormatEdit {
    val removals = mutableListOf<IntRange>()
    // Where removals start and end, to look up those that meet a place without going through all of them.
    val removedFrom = HashMap<Int, Int>()
    val removedTo = HashMap<Int, Int>()
    val blockMarkers = mutableListOf<ASTNode>()
    val underlinedHeadings = mutableListOf<ASTNode>()
    val (lineStart, lineEnd) = selectWholeLines(text, start, end)
    // The parser only knows \n. Every character keeps its place.
    val plain = text.replace("\r\n", " \n").replace('\r', '\n')
    val tree = MarkdownParser(GFMFlavourDescriptor(), cancellationToken = CancellationToken.NonCancellable)
        .buildMarkdownTreeFromString(plain as CharSequence)
    val definitions by lazy { linkDefinitions(tree, text) }
    fun remove(from: Int, to: Int) {
        if (to <= from) return
        removals += from until to
        removedFrom[from] = maxOf(removedFrom[from] ?: to, to)
        removedTo[to] = minOf(removedTo[to] ?: from, from)
    }
    fun covered(from: Int, to: Int): Boolean {
        // Inner formats already removed do not keep an outer one from covering the same words.
        var first = from
        while (true) first = removedFrom[first] ?: break
        var last = to
        while (true) last = removedTo[last] ?: break
        return if (start == end) start in first..last else start <= first && end >= last
    }
    fun unwrap(node: ASTNode, from: Int, to: Int) {
        if (from <= to && covered(from, to)) { remove(node.startOffset, from); remove(to, node.endOffset) }
    }
    fun afterSpace(offset: Int): Int {
        var at = offset
        while (at < text.length && (text[at] == ' ' || text[at] == '\t')) at++
        return at
    }
    fun visit(node: ASTNode) {
        if (node.endOffset < lineStart || node.startOffset > lineEnd) return
        when (node.type) {
            // A picture is content, not formatting; keep its destination and alt text intact.
            Element.IMAGE, Element.CODE_BLOCK, Element.LINK_DEFINITION -> return
            Element.CODE_FENCE -> {
                // In a quote, every line of the code has its own mark.
                node.children.forEach { if (it.type == Token.BLOCK_QUOTE) visit(it) }
                val first = node.children.firstOrNull { it.type == Token.CODE_FENCE_CONTENT }
                val last = node.children.lastOrNull { it.type == Token.CODE_FENCE_CONTENT }
                val closing = node.children.lastOrNull { it.type == Token.CODE_FENCE_END }
                if (first != null && last != null && closing != null && covered(first.startOffset, last.endOffset)) {
                    remove(node.startOffset, first.startOffset)
                    // Keep the content's last line break, but not the closing fence's extra line.
                    var after = closing.endOffset
                    if (text.getOrNull(after) == '\r') after++
                    if (text.getOrNull(after) == '\n') after++
                    remove(closing.startOffset, after)
                }
                return
            }
            Element.CODE_SPAN -> {
                val ticks = text.substring(node.startOffset, node.endOffset).takeWhile { it == '`' }.length
                unwrap(node, node.startOffset + ticks, node.endOffset - ticks)
                return
            }
        }
        // Underline is the paired HTML tag used by the popup and recognized by the preview.
        val underlines = ArrayDeque<ASTNode>()
        for (child in node.children) {
            if (child.type == Token.HTML_TAG) when (text.substring(child.startOffset, child.endOffset).lowercase()) {
                "<u>" -> underlines.addLast(child)
                "</u>" -> underlines.removeLastOrNull()?.let { opening ->
                    if (covered(opening.endOffset, child.startOffset)) {
                        remove(opening.startOffset, opening.endOffset)
                        remove(child.startOffset, child.endOffset)
                    }
                }
            }
            visit(child)
        }
        when (node.type) {
            Element.EMPH -> unwrap(node, node.startOffset + 1, node.endOffset - 1)
            Element.STRONG -> unwrap(node, node.startOffset + 2, node.endOffset - 2)
            GFMElementTypes.STRIKETHROUGH -> {
                // One tilde on each side strikes through as well as two.
                val whole = text.substring(node.startOffset, node.endOffset)
                val tildes = minOf(2, whole.takeWhile { it == '~' }.length, whole.takeLastWhile { it == '~' }.length)
                unwrap(node, node.startOffset + tildes, node.endOffset - tildes)
            }
            Element.INLINE_LINK, Element.FULL_REFERENCE_LINK, Element.SHORT_REFERENCE_LINK -> {
                // To the parser any [text] is a link. Without a definition for it the brackets are the text's own, as in list[0].
                val label = node.children.firstOrNull { it.type == Element.LINK_LABEL }
                if (label == null || text.labelOf(label) in definitions) {
                    node.children.firstOrNull { it.type == Element.LINK_TEXT || it.type == Element.LINK_LABEL }?.let {
                        unwrap(node, it.startOffset + 1, it.endOffset - 1)
                    }
                }
            }
            Token.LIST_BULLET, Token.LIST_NUMBER, Token.BLOCK_QUOTE, Token.ATX_HEADER, GFMTokenTypes.CHECK_BOX ->
                if (node.startOffset in lineStart until lineEnd) blockMarkers += node
            Element.SETEXT_1, Element.SETEXT_2 -> underlinedHeadings += node
        }
    }
    visit(tree)

    /** The end of the line's text, from a place in the line. Spaces behind it need not be selected. */
    fun textEnd(offset: Int): Int {
        var at = plain.indexOf('\n', offset).let { if (it < 0) text.length else it }
        while (at > offset && text[at - 1].isWhitespace()) at--
        return at
    }
    /** The # behind a heading goes with the one in front of it. */
    fun opening(marker: ASTNode) = afterSpace((if (marker.type == Token.ATX_HEADER) marker.parent else null)?.startOffset ?: marker.startOffset)
    // A selection of several lines is as likely to begin at the first word as in front of that line's marker.
    val firstEnd = textEnd(lineStart)
    val firstWord = blockMarkers.filter { it.startOffset < firstEnd && opening(it) == afterSpace(it.startOffset) }
        .maxOfOrNull { afterSpace(it.endOffset) } ?: lineStart
    val from = if (end > firstEnd && text.substring(firstEnd, end).isNotBlank() && start <= firstWord) lineStart else start
    for (marker in blockMarkers) {
        if (from <= opening(marker) && end >= textEnd(marker.startOffset)) remove(marker.startOffset, afterSpace(marker.endOffset))
    }
    for (heading in underlinedHeadings) {
        val words = heading.children.firstOrNull { it.type == Token.SETEXT_CONTENT } ?: continue
        val line = heading.children.lastOrNull { it.type == Token.SETEXT_1 || it.type == Token.SETEXT_2 } ?: continue
        val lineBreak = plain.lastIndexOf('\n', line.startOffset - 1)
        if (lineBreak < words.startOffset || start == end) continue
        // The line under the words goes, and the break in front of it.
        val wordsEnd = if (text.startsWith("\r\n", lineBreak - 1)) lineBreak - 1 else lineBreak
        val lastLine = plain.lastIndexOf('\n', lineBreak - 1) + 1
        if (from <= afterSpace(words.startOffset) && end >= textEnd(maxOf(lastLine, words.startOffset))) remove(wordsEnd, textEnd(line.startOffset))
    }

    if (removals.isEmpty()) return FormatEdit(start, start, "", start, end)
    // Nested formats can share delimiters. Merge their removals before moving the selection.
    val merged = mutableListOf<IntRange>()
    for (range in removals.sortedBy { it.first }) {
        val last = merged.lastOrNull()
        if (last != null && range.first <= last.last + 1) merged[merged.lastIndex] = last.first..maxOf(last.last, range.last)
        else merged += range
    }
    val editStart = merged.first().first
    val editEnd = merged.last().last + 1
    val replacement = buildString {
        var at = editStart
        for (range in merged) { append(text, at, range.first); at = range.last + 1 }
    }
    fun moved(offset: Int) = offset - merged.sumOf { (offset - it.first).coerceIn(0, it.last - it.first + 1) }
    return FormatEdit(editStart, editEnd, replacement, moved(start), moved(end))
}

private fun String.labelOf(node: ASTNode): String =
    LinkMap.normalizeLabel(subSequence(node.startOffset, node.endOffset)).toString()

/** The labels that the document gives an address for, as `[label]: address` on a line of its own. */
private fun linkDefinitions(tree: ASTNode, text: String): Set<String> = buildSet {
    fun collect(node: ASTNode) {
        if (node.type == Element.LINK_DEFINITION) node.children.firstOrNull { it.type == Element.LINK_LABEL }?.let { add(text.labelOf(it)) }
        else node.children.forEach(::collect)
    }
    collect(tree)
}
