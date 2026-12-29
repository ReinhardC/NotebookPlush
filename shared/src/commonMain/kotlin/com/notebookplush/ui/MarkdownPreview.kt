package com.notebookplush.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.Checkbox
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.material.lightColors
import androidx.compose.material.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mikepenz.markdown.compose.MarkdownElement
import org.intellij.markdown.ast.getTextInNode
import org.intellij.markdown.MarkdownTokenTypes
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.compose.elements.MarkdownParagraph
import com.notebookplush.model.NoLigatures
import com.notebookplush.model.isTicked
import com.notebookplush.model.taskMark
import com.mikepenz.markdown.m2.Markdown
import com.mikepenz.markdown.m2.markdownColor
import com.mikepenz.markdown.m2.markdownTypography
import com.mikepenz.markdown.model.markdownAnimations
import com.mikepenz.markdown.model.markdownAnnotator
import com.mikepenz.markdown.model.markdownPadding
import com.mikepenz.markdown.model.ReferenceLinkHandler
import com.mikepenz.markdown.model.ReferenceLinkHandlerImpl
import com.mikepenz.markdown.model.rememberMarkdownState
import com.mikepenz.markdown.utils.MARKDOWN_TAG_IMAGE_URL
import com.mikepenz.markdown.utils.resolveImageAlt
import com.mikepenz.markdown.utils.resolveImageLink
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Constraints
import com.mikepenz.markdown.compose.elements.MarkdownBulletList
import com.mikepenz.markdown.compose.elements.MarkdownCodeBlock
import com.mikepenz.markdown.compose.elements.MarkdownCodeFence
import com.mikepenz.markdown.compose.elements.MarkdownOrderedList
import com.mikepenz.markdown.compose.elements.listDepth
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.flavours.gfm.GFMTokenTypes
import com.notebookplush.model.DevicePictures
import com.notebookplush.model.ImageAccess
import com.notebookplush.model.LocalImages
import com.notebookplush.model.SourceWord
import com.notebookplush.model.blockAt
import com.notebookplush.model.editedAt
import com.notebookplush.model.definitionKey
import com.notebookplush.model.devicePictures
import com.notebookplush.model.liftLongDefinitions
import com.notebookplush.model.partOfBlock
import com.notebookplush.model.scrollToShow
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.intellij.markdown.ast.ASTNode

/** Widest the rendered text runs, unless it is to fit the pane; a wider pane centers it. */
private val ReadingWidth = 720.dp
private val SideMargin = 20.dp
/** Space between the paragraphs of one list item. */
private val ListParagraphGap = 8.dp
/** Space above every list item, the first of a nested list too, so that all of them are equally far apart. */
private val ListItemGap = 12.dp
/** How much of a zoomed picture or table always stays in sight, enough to take hold of. */
private val ZoomKeptInView = 48.dp
/** How much of the text above and below an edit the preview brings into view with it. */
private val EditMargin = 40.dp
/** The font chosen for the source, which code in the preview is shown in too. */
internal val LocalCodeFont = staticCompositionLocalOf<FontFamily> { FontFamily.Monospace }
/** Black text on a white page, for a preview that looks like print whatever the theme. */
private val BlackOnWhite = lightColors(primary = Color(0xFF2B5AA3), background = Color.White, surface = Color.White,
    onPrimary = Color.White, onBackground = Color.Black, onSurface = Color.Black)

/**
 * The rendered form of a Markdown file, redrawn as [text] changes. [topInset] and [bottomInset]
 * are scrolling margins: the pane itself reaches under the translucent bars drawn over it.
 * With [fitWidth] the text runs the width of the pane; without, it keeps to a readable column.
 * [blackOnWhite] draws it as black text on a white page instead of in the app's colors. As the
 * text is edited the preview scrolls to keep the edited place in view.
 * It is GitHub-flavored Markdown, with pictures from the web, from the document itself, and
 * through [images] from the device. When the document shows pictures from the device that
 * cannot be read, a notice above the text says why and offers [onAllowImages]. Tables show all
 * their columns, drawn smaller where they must be. A picture or a table can be pinched out of
 * the text to zoom it, until another [document] takes the pane. While the panes are scrolled
 * [together] it shows what the source shows. A tap on a task's box calls [onTask] with where the
 * box starts in the text, and holding a word calls [onWord], if there is one, with where the text
 * has it.
 */
@Composable
internal fun MarkdownPreview(document: Long, text: String, topInset: Dp, bottomInset: Dp, fitWidth: Boolean, blackOnWhite: Boolean,
    images: LocalImages, onAllowImages: () -> Unit, onDeclineImages: () -> Unit, together: ScrollTogether, onTask: (Int) -> Unit,
    onWord: ((SourceWord) -> Unit)?, modifier: Modifier = Modifier) {
    val palette = LocalPalette.current
    val codeFont = LocalCodeFont.current
    val colors = if (blackOnWhite) BlackOnWhite.copy(primary = palette.tone(BlackOnWhite.primary)) else MaterialTheme.colors
    // Task-list checkboxes take Material's secondary color, which this app leaves at its default.
    MaterialTheme(colors = colors.copy(secondary = colors.primary)) {
        // Each document has a view of its own, which opens at that document's place.
        key(document) {
            PreviewPane(document, text, topInset, bottomInset, fitWidth, images, onAllowImages, onDeclineImages, together, onTask, onWord, modifier)
        }
    }
}

@Composable
private fun PreviewPane(document: Long, text: String, topInset: Dp, bottomInset: Dp, fitWidth: Boolean, images: LocalImages,
    onAllowImages: () -> Unit, onDeclineImages: () -> Unit, together: ScrollTogether, onTask: (Int) -> Unit,
    onWord: ((SourceWord) -> Unit)?, modifier: Modifier) {
    val colors = MaterialTheme.colors
    val list = rememberLazyListState()
    val zoom = rememberImageZoom()
    val words = remember { PreviewWords() }
    SideEffect { together.previewBusy = { zoom.lifted != null } }
    GoToEnds(together, list)
    val pictures = rememberPreviewImages(images, zoom)
    val wanted by produceState(DevicePictures.None, text) { value = withContext(Dispatchers.Default) { devicePictures(text) } }
    val notice = images.missing(wanted)
    // Parsing runs off the main thread; the last rendering stays up until the next is ready.
    // Pictures kept in the document are in definitions longer than the parser reads; see [PreviewLinks].
    val parsable = remember(text) { liftLongDefinitions(text) }
    val links = remember(parsable) { PreviewLinks(parsable.definitions) }
    val state = rememberMarkdownState(parsable.text, retainState = true, referenceLinkHandler = links)
    val turnTask by rememberUpdatedState(onTask)
    val components = remember(zoom, words) {
        markdownComponents(
            paragraph = {
                val gap = if (followsParagraphInListItem(it.node)) ListParagraphGap else 0.dp
                MarkdownParagraph(it.content, it.node, Modifier.padding(top = gap), it.typography.paragraph)
            },
            orderedList = {
                Box(Modifier.padding(bottom = if (it.listDepth == 0) ListItemGap / 2 else 0.dp)) {
                    MarkdownOrderedList(it.content, it.node, it.typography.ordered, it.listDepth)
                }
            },
            unorderedList = {
                Box(Modifier.padding(bottom = if (it.listDepth == 0) ListItemGap / 2 else 0.dp)) {
                    MarkdownBulletList(it.content, it.node, it.typography.bullet, it.listDepth)
                }
            },
            checkbox = {
                TaskBox(it.content, it.node.startOffset, it.typography.text) { offset -> turnTask(offset) }
            },
            table = { PreviewTable(it.content, it.node, it.typography.table, zoom) },
            codeFence = { block ->
                MarkdownCodeFence(block.content, block.node, block.typography.code) { code, language, style ->
                    // The code starts on the line after the fence.
                    val start = block.content.indexOf('\n', block.node.startOffset) + 1
                    PreviewCode(code, TextRange(start, block.node.endOffset), language, style, words)
                }
            },
            codeBlock = { block ->
                MarkdownCodeBlock(block.content, block.node, block.typography.code) { code, language, style ->
                    PreviewCode(code, TextRange(block.node.startOffset, block.node.endOffset), language, style, words)
                }
            },
        )
    }
    val described = SpanStyle(color = colors.onSurface.copy(alpha = .65f), fontStyle = FontStyle.Italic)
    val annotator = remember(links, pictures, described) { previewAnnotator(links, pictures, described) }
    val body = TextStyle(color = colors.onSurface, fontSize = 15.sp, lineHeight = 22.sp)
    fun heading(size: Int) = body.copy(fontSize = size.sp, lineHeight = (size * 1.3f).sp, fontWeight = FontWeight.SemiBold)
    BoxWithConstraints(modifier.background(colors.surface).semantics { contentDescription = "Markdown view" }
        .onGloballyPositioned { zoom.pane = it; words.pane = it }.liftsPictures(zoom)
        .holdsWords(words, busy = { zoom.lifted != null || together.moving || list.isScrollInProgress }, onWord)) {
        val side = if (fitWidth) SideMargin else maxOf(SideMargin, (maxWidth - ReadingWidth) / 2)
        // A zoomed picture rests where the text does: between the bars.
        val clear = with(LocalDensity.current) {
            Rect(0f, topInset.toPx(), constraints.maxWidth.toFloat(), constraints.maxHeight - bottomInset.toPx())
        }
        val keep = with(LocalDensity.current) { ZoomKeptInView.toPx() }
        SideEffect { zoom.resized(clear, keep) }
        Column(Modifier.fillMaxSize()) {
            if (notice != null) {
                Spacer(Modifier.height(topInset))
                ImageNotice(notice, wanted == DevicePictures.Beside, onAllowImages, onDeclineImages, Modifier.padding(horizontal = side))
            }
            Markdown(
                markdownState = state,
                imageTransformer = pictures,
                components = components,
                colors = markdownColor(
                    text = colors.onSurface,
                    codeBackground = colors.onSurface.copy(alpha = .07f),
                    dividerColor = colors.onSurface.copy(alpha = .16f),
                    tableBackground = colors.onSurface.copy(alpha = .03f),
                    highlightText = colors.onSurface,
                    highlightBackground = colors.primary.copy(alpha = .28f),
                ),
                typography = markdownTypography(
                    h1 = heading(26), h2 = heading(22), h3 = heading(19), h4 = heading(17), h5 = heading(15),
                    h6 = heading(14).copy(color = colors.onSurface.copy(alpha = .7f)),
                    text = body, paragraph = body, ordered = body, bullet = body, list = body,
                    code = body.copy(fontFamily = codeFont, fontFeatureSettings = NoLigatures, fontSize = 13.sp, lineHeight = 19.sp),
                    inlineCode = body.copy(fontFamily = codeFont, fontFeatureSettings = NoLigatures, fontSize = TextUnit.Unspecified),
                    quote = body.copy(fontStyle = FontStyle.Italic, color = colors.onSurface.copy(alpha = .75f)),
                    textLink = TextLinkStyles(SpanStyle(color = colors.primary, textDecoration = TextDecoration.Underline)),
                    alertTitle = body.copy(fontWeight = FontWeight.Bold),
                    table = body.copy(fontSize = 14.sp, lineHeight = 20.sp),
                ),
                annotator = annotator,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                padding = markdownPadding(block = 6.dp, list = 0.dp, listItemTop = ListItemGap, listItemBottom = 0.dp),
                extendedSpans = words.spans,
                // The default size animation would clip text to its old bounds whenever the
                // pane is resized or a paragraph is retyped.
                animations = markdownAnimations(animateTextSize = { findsWords(words) }),
                success = { parsed, components, fill ->
                    SideEffect { words.source = parsed.content }
                    // The document's blocks, each a row, so only those in view are laid out.
                    val blocks = remember(parsed.node) { parsed.node.children }
                    val starts = remember(blocks) { blocks.map { it.startOffset } }
                    FollowEdits(document, parsed.content, starts, { blocks[it].endOffset }, list)
                    val shown = remember(blocks) { sourceBlocks(parsed.content, blocks) }
                    FollowSource(together, shown, list)
                    LazyColumn(fill.opensAtSource(document, together, shown, list), list,
                        PaddingValues(start = side, end = side, top = if (notice != null) 12.dp else topInset, bottom = bottomInset)) {
                        items(blocks, key = { it.startOffset }, contentType = { it.type }) { MarkdownElement(it, components, parsed.content) }
                    }
                },
                loading = { Box(it) },
                error = { Box(it) },
            )
        }
        val haptics = LocalHapticFeedback.current
        val reach = with(LocalDensity.current) { WordReach.toPx() }
        ZoomedImage(zoom, topInset, onHold = { point ->
            if (onWord != null) words.at(point, zoom, reach)?.let { word ->
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onWord(word)
            }
        })
    }
}

/**
 * Scrolls [list] to the place an edit changed, each time the rendered [content] changes: the
 * block the edit is in, of those that begin at [starts] and end at [endOf], and within a tall block about as far down as the edit is through its
 * text. An edit already in view moves nothing. Switching to another [document] is not an edit.
 */
@Composable
internal fun FollowEdits(document: Long, content: String, starts: List<Int>, endOf: (Int) -> Int, list: LazyListState) {
    val margin = with(LocalDensity.current) { EditMargin.toPx() }
    // The text last rendered, to compare the next with.
    val rendered = remember(document) { arrayOfNulls<String>(1) }
    LaunchedEffect(content, starts) {
        val before = rendered[0]
        rendered[0] = content
        val edit = before?.let { editedAt(it, content) } ?: return@LaunchedEffect
        val index = blockAt(starts, edit)
        if (index < 0) return@LaunchedEffect
        val part = partOfBlock(edit, starts[index], endOf(index))
        // How far the edit is out of view, if its block is laid out. Rows count from the top inset.
        fun away(): Float? {
            val layout = list.layoutInfo
            val row = layout.visibleItemsInfo.firstOrNull { it.index == index } ?: return null
            val place = row.offset + row.size * part
            return scrollToShow(place - margin, place + margin, 0f, (layout.viewportEndOffset - layout.afterContentPadding).toFloat())
        }
        val near = away()
        if (near == null) {
            list.animateScrollToItem(index)
            away()?.takeIf { it != 0f }?.let { list.animateScrollBy(it) }
        } else if (near != 0f) list.animateScrollBy(near)
    }
}

/**
 * Why the pictures from the device are missing, and for [ImageAccess.Ask] and [ImageAccess.Declined]
 * the way to get them. [beside] tells pictures found from the document's folder from those addressed in full.
 */
@Composable
private fun ImageNotice(state: ImageAccess, beside: Boolean, onAllow: () -> Unit, onDecline: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colors
    val words = TextStyle(color = colors.onSurface.copy(alpha = .8f), fontSize = 13.sp, lineHeight = 18.sp)
    Column(modifier.fillMaxWidth().background(colors.onSurface.copy(alpha = .06f), RoundedCornerShape(10.dp))
        .padding(start = 14.dp, end = 6.dp, top = if (state == ImageAccess.Ask) 12.dp else 2.dp, bottom = 2.dp)) {
        when (state) {
            ImageAccess.Ask -> {
                Text("This file shows images stored ${if (beside) "beside it" else "on this device"}. To display them, NotebookPlush needs access to the files on this device.",
                    Modifier.padding(end = 8.dp), style = words)
                Row(Modifier.align(Alignment.End)) {
                    TextButton(onClick = onDecline) { Text("Not now", color = colors.onSurface.copy(alpha = .7f)) }
                    TextButton(onClick = onAllow) { Text("Allow access") }
                }
            }
            ImageAccess.Declined -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (beside) "Images beside this file are hidden." else "Images from this device are hidden.", Modifier.weight(1f), style = words)
                TextButton(onClick = onAllow) { Text("Allow access") }
            }
            else -> Text("Images beside this file can't be shown, because its folder isn't known. " +
                "Open it from device storage to see them.", Modifier.padding(top = 8.dp, end = 8.dp, bottom = 8.dp), style = words)
        }
    }
}

/** The box of the task that starts at [offset] of [content]. The touches it takes reach past its small square. */
@Composable
private fun TaskBox(content: String, offset: Int, style: TextStyle, onTask: (Int) -> Unit) {
    val ticked = taskMark(content, offset)?.let { isTicked(content[it]) } == true
    Box(Modifier.toggleable(ticked, remember { MutableInteractionSource() }, ripple(bounded = false, radius = CheckboxSize),
        role = Role.Checkbox) { onTask(offset) }.asTallAsLine(style)) {
        Checkbox(ticked, onCheckedChange = null, Modifier.padding(end = 4.dp))
    }
}

/**
 * Sizes a checkbox to a line of [style] and centers it on that line. At its own size it is taller
 * than the text, which spread the items of a task list, and it hung below the words beside it.
 */
@Composable
private fun Modifier.asTallAsLine(style: TextStyle): Modifier {
    val measurer = rememberTextMeasurer()
    val line = remember(measurer, style) { measurer.measure("x", style).size.height }
    return layout { measurable, _ ->
        val box = measurable.measure(Constraints())
        val scale = line * 1.1f / CheckboxSize.toPx()
        layout((box.width * scale).roundToInt(), line) {
            box.placeWithLayer(0, ((line - box.height * scale) / 2f).roundToInt()) {
                transformOrigin = TransformOrigin(0f, 0f)
                scaleX = scale
                scaleY = scale
            }
        }
    }
}

/** The square Material draws for a checkbox. */
private val CheckboxSize = 20.dp

/**
 * Whether [node] is a further paragraph of a list item. The renderer sets blocks apart everywhere
 * but in list items, where one-line paragraphs would sit closer together than wrapped lines.
 */
private fun followsParagraphInListItem(node: ASTNode): Boolean {
    val item = node.parent?.takeIf { it.type == MarkdownElementTypes.LIST_ITEM } ?: return false
    return item.children.first { it.type == MarkdownElementTypes.PARAGRAPH } !== node
}

/** Whether [node] is the tag that starts underlining (true) or ends it (false); null for anything else. */
/**
 * The link definitions of one parse of a document: those the parser found, and the [long] ones
 * [liftLongDefinitions] kept from it. Made anew for every text, so that none outlives its line.
 */
private class PreviewLinks(private val long: Map<String, String>) : ReferenceLinkHandler {
    private val parsed = ReferenceLinkHandlerImpl()
    override fun store(label: String, destination: String?) = parsed.store(label, destination)
    override fun find(label: String): String = parsed.find(label).ifEmpty { long[definitionKey(label)].orEmpty() }
}

private fun underlineTag(content: String, node: ASTNode): Boolean? {
    if (node.type != MarkdownTokenTypes.HTML_TAG) return null
    val tag = node.getTextInNode(content)
    return when {
        tag.contentEquals("<u>", ignoreCase = true) -> true
        tag.contentEquals("</u>", ignoreCase = true) -> false
        else -> null
    }
}

/**
 * What the preview adds to the renderer's reading of a line of text.
 *
 * Notes of where the source has each piece of it, by which a word that is held is found there.
 *
 * Underlining, which Markdown has no marks for: text between `<u>` and `</u>` is underlined, as
 * the editor's underline button writes it. The tags are paired within their paragraph first, so
 * one without its partner changes nothing. The renderer drops every other tag, as it did these.
 *
 * A picture that could not be loaded is followed by what its brackets say it shows, in the style
 * [described], as a web page would show it. The renderer leaves only the mark of a missing picture.
 */
private fun previewAnnotator(links: ReferenceLinkHandler, pictures: PreviewImages, described: SpanStyle) = markdownAnnotator { content, child ->
    noteSource(child)
    // Code is shown as written: the renderer would drop a tag in it too, and make a link of an address.
    if (child.parent?.type == MarkdownElementTypes.CODE_SPAN &&
        (child.type == MarkdownTokenTypes.HTML_TAG || child.type == GFMTokenTypes.GFM_AUTOLINK)) {
        append(child.getTextInNode(content))
        return@markdownAnnotator true
    }
    if (child.type == MarkdownElementTypes.IMAGE) {
        val link = child.resolveImageLink(content, links) ?: return@markdownAnnotator false
        val shows = child.resolveImageAlt(content)?.takeIf { pictures.failed(link) } ?: return@markdownAnnotator false
        // The mark first, written as the renderer writes a picture, then the words.
        appendInlineContent("${MARKDOWN_TAG_IMAGE_URL}_$link", link)
        withStyle(described) { append(" $shows") }
        return@markdownAnnotator true
    }
    val opens = underlineTag(content, child) ?: return@markdownAnnotator false
    val open = ArrayDeque<ASTNode>()
    val paired = mutableSetOf<ASTNode>()
    for (sibling in child.parent?.children.orEmpty()) when (underlineTag(content, sibling)) {
        true -> open.addLast(sibling)
        false -> open.removeLastOrNull()?.let { paired += it; paired += sibling }
        null -> Unit
    }
    if (child in paired) { if (opens) pushStyle(SpanStyle(textDecoration = TextDecoration.Underline)) else pop() }
    true
}
