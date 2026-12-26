package com.notebookplush.ui

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.requireLayoutCoordinates
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.mikepenz.markdown.compose.LocalMarkdownColors
import com.mikepenz.markdown.compose.LocalMarkdownDimens
import com.mikepenz.markdown.compose.LocalMarkdownPadding
import com.mikepenz.markdown.compose.elements.MarkdownCodeBackground
import com.mikepenz.markdown.compose.elements.material.MarkdownBasicText
import com.mikepenz.markdown.compose.extendedspans.ExtendedSpanPainter
import com.mikepenz.markdown.compose.extendedspans.ExtendedSpans
import com.mikepenz.markdown.compose.extendedspans.SpanDrawInstructions
import com.mikepenz.markdown.model.DefaultMarkdownExtendedSpans
import com.mikepenz.markdown.model.MarkdownExtendedSpans
import com.notebookplush.model.SourceMark
import com.notebookplush.model.SourceWord
import com.notebookplush.model.codeMarks
import com.notebookplush.model.sourceWord
import com.notebookplush.model.symbolsAt
import org.intellij.markdown.MarkdownElementTypes
import org.intellij.markdown.ast.ASTNode

/** How far beside a word a finger may be and still hold it. */
internal val WordReach = 12.dp

/** The tag of the notes in a text that say where in the source the next piece of it is. */
private const val SourceTag = "source"

/** Notes that what is appended next is [node] of the source. */
internal fun AnnotatedString.Builder.noteSource(node: ASTNode) {
    // The brackets around an address are not shown.
    val start = if (node.type == MarkdownElementTypes.AUTOLINK) node.startOffset + 1 else node.startOffset
    addStringAnnotation(SourceTag, start.toString(), length, length)
}

/**
 * The texts of the preview as they are laid out, by which the word under a finger is found in the
 * [source]. The renderer tells how it laid out a text through [spans], and [Modifier.findsWords],
 * which goes on the text itself, tells which text that was.
 */
@Stable
internal class PreviewWords {
    /** The text the preview was drawn from. */
    var source = ""

    /** The preview pane, whose coordinates places are given in. */
    var pane: LayoutCoordinates? = null

    private val texts = mutableSetOf<WordsNode>()
    private var measured: WordsNode? = null

    /** For every text of the preview. They change and draw nothing. */
    val spans: MarkdownExtendedSpans = DefaultMarkdownExtendedSpans { remember { ExtendedSpans(LayoutTaker(this)) } }

    fun add(text: WordsNode) { texts += text }
    fun remove(text: WordsNode) { texts -= text }

    /** Has [text] take the layouts that [measure] makes. */
    fun <T> measuring(text: WordsNode, measure: () -> T): T {
        val outer = measured
        measured = text
        try { return measure() } finally { measured = outer }
    }

    fun laidOut(layout: TextLayoutResult) { measured?.layout = layout }

    /** The word at [point] of the pane, or no more than [reach] beside it; null where there is none. */
    fun at(point: Offset, reach: Float): SourceWord? {
        val pane = pane?.takeIf { it.isAttached } ?: return null
        // What is scrolled out of sight has no bounds here.
        return at(point, pane, reach, clipped = true)
    }

    /** The word held in what [zoom] shows larger, at [point] of the pane. */
    fun at(point: Offset, zoom: ImageZoom, reach: Float): SourceWord? {
        val under = zoom.inText(point) ?: return null
        // All of it can be moved into view there, whatever the text around it is scrolled to.
        return at(under.point, under.place, reach / under.enlarged, clipped = false)
    }

    private fun at(point: Offset, area: LayoutCoordinates, reach: Float, clipped: Boolean): SourceWord? {
        val text = texts.filter { it.isAttached && it.layout != null }
            .map { it to area.localBoundingBoxOf(it.requireLayoutCoordinates(), clipped) }
            .filter { (_, bounds) -> point.y >= bounds.top && point.y < bounds.bottom && bounds.beside(point.x) <= reach }
            .minByOrNull { (_, bounds) -> bounds.beside(point.x) }?.first ?: return null
        val layout = text.layout ?: return null
        val place = text.requireLayoutCoordinates().localPositionOf(area, point)
        // A table can be drawn smaller than its texts were laid out.
        val besides = text.requireLayoutCoordinates().localPositionOf(area, point + Offset(reach, 0f)).x - place.x
        val word = layout.wordAt(place, besides) ?: return null
        val shown = layout.layoutInput.text
        val marks = text.code?.let { codeMarks(source, it.start, it.end, shown.text) }
            ?: shown.getStringAnnotations(SourceTag, 0, shown.length).map { SourceMark(it.start, it.item.toInt()) }
        return sourceWord(source, shown.text, marks, word.start, word.end)
    }
}

/** How far [x] is to the left or right of it. */
private fun Rect.beside(x: Float): Float = maxOf(left - x, x - right, 0f)

private fun TextLayoutResult.wordAt(place: Offset, reach: Float): TextRange? {
    val text = layoutInput.text
    // The nearest gap between two characters is on either side of the one under the finger. Blanks are
    // passed over: the text of a table's cell ends with one.
    val gap = getOffsetForPosition(place)
    val held = listOfNotNull((gap - 1 downTo 0).firstOrNull { !text[it].isWhitespace() }, (gap until text.length).firstOrNull { !text[it].isWhitespace() })
        .map { it to getBoundingBox(it) }
        .filter { (_, box) -> place.y >= box.top && place.y < box.bottom && box.beside(place.x) <= reach }
        .minByOrNull { (_, box) -> box.beside(place.x) }?.first ?: return null
    // Android takes only letters and digits for words, and a symbol such as ● for none.
    return getWordBoundary(held).takeIf { held in it.start until it.end }
        ?: symbolsAt(text.text, held)?.let { TextRange(it.first, it.last + 1) }
}

private class LayoutTaker(private val words: PreviewWords) : ExtendedSpanPainter() {
    override fun decorate(span: SpanStyle, start: Int, end: Int, text: AnnotatedString, builder: AnnotatedString.Builder) = span
    override fun decorate(linkAnnotation: LinkAnnotation, start: Int, end: Int, text: AnnotatedString, builder: AnnotatedString.Builder) =
        linkAnnotation
    override fun drawInstructionsFor(layoutResult: TextLayoutResult, color: Color?): SpanDrawInstructions {
        words.laidOut(layoutResult)
        return NoDrawing
    }
}

private val NoDrawing = SpanDrawInstructions { }

/** Goes on a text of the preview, so that [words] finds the words in it. For a block of [code], that is where the source has it. */
internal fun Modifier.findsWords(words: PreviewWords, code: TextRange? = null): Modifier = this then WordsElement(words, code)

private data class WordsElement(val words: PreviewWords, val code: TextRange?) : ModifierNodeElement<WordsNode>() {
    override fun create() = WordsNode(words, code)
    override fun update(node: WordsNode) {
        node.words.remove(node)
        node.words = words
        node.code = code
        words.add(node)
    }
}

internal class WordsNode(var words: PreviewWords, var code: TextRange?) : Modifier.Node(), LayoutModifierNode {
    var layout: TextLayoutResult? = null

    override fun onAttach() = words.add(this)
    override fun onDetach() = words.remove(this)

    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val text = words.measuring(this@WordsNode) { measurable.measure(constraints) }
        return layout(text.width, text.height) { text.place(0, 0) }
    }
}

/**
 * Calls [onWord] with the word of the source that is held in the preview, by a finger or the mouse.
 * It sees every touch before the text does, and takes none until then: whatever a touch does within
 * the time of a long press it goes on doing, and so does one that holds no word. The rest of a touch
 * that did is kept from the text, so that lifting the finger off a link does not open it. While the
 * preview is [busy], as with scrolling, a touch is not there to hold a word. Without [onWord] none is.
 */
@Composable
internal fun Modifier.holdsWords(words: PreviewWords, busy: () -> Boolean, onWord: ((SourceWord) -> Unit)?): Modifier {
    if (onWord == null) return this
    val haptics = LocalHapticFeedback.current
    val isBusy by rememberUpdatedState(busy)
    val select by rememberUpdatedState(onWord)
    return pointerInput(words) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (isBusy() || down.type == PointerType.Mouse && !currentEvent.buttons.isPrimaryPressed) return@awaitEachGesture
            val other = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val rests = event.changes.all { it.id == down.id && it.pressed && !it.isConsumed &&
                        (it.position - down.position).getDistance() <= viewConfiguration.touchSlop }
                } while (rests)
            }
            if (other != null || isBusy()) return@awaitEachGesture
            val word = words.at(down.position, WordReach.toPx()) ?: return@awaitEachGesture
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            select(word)
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }
}

/** A block of [code], drawn as the renderer does it, that the source has at [place]. */
@Composable
internal fun PreviewCode(code: String, place: TextRange, language: String?, style: TextStyle, words: PreviewWords) {
    MarkdownCodeBackground(LocalMarkdownColors.current.codeBackground, Modifier.fillMaxWidth().padding(vertical = 8.dp),
        RoundedCornerShape(LocalMarkdownDimens.current.codeBackgroundCornerSize), language = language, code = code) {
        MarkdownBasicText(AnnotatedString(code), style, Modifier.horizontalScroll(rememberScrollState())
            .padding(LocalMarkdownPadding.current.codeBlock).findsWords(words, place), onTextLayout = words::laidOut)
    }
}
