package com.notebookplush.ui

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mikepenz.markdown.compose.LazyMarkdownSuccess
import com.mikepenz.markdown.compose.components.markdownComponents
import com.mikepenz.markdown.m2.elements.MarkdownCheckBox
import com.mikepenz.markdown.m2.Markdown
import com.mikepenz.markdown.m2.markdownColor
import com.mikepenz.markdown.m2.markdownTypography
import com.mikepenz.markdown.model.markdownAnimations
import com.mikepenz.markdown.model.markdownPadding
import com.mikepenz.markdown.model.rememberMarkdownState
import com.notebookplush.model.ImageAccess
import com.notebookplush.model.LocalImages
import com.notebookplush.model.hasLocalImages
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Widest the rendered text runs, unless it is to fit the pane; a wider pane centers it. */
private val ReadingWidth = 720.dp
private val SideMargin = 20.dp
/** How much of a zoomed picture or table always stays in sight, enough to take hold of. */
private val ZoomKeptInView = 48.dp

/**
 * The rendered form of a Markdown file, redrawn as [text] changes. [topInset] and [bottomInset]
 * are scrolling margins: the pane itself reaches under the translucent bars drawn over it.
 * With [fitWidth] the text runs the width of the pane; without, it keeps to a readable column.
 * It is GitHub-flavored Markdown, with pictures from the web, from the document itself, and
 * through [images] from the device. When the document shows pictures from the device that
 * cannot be read, a notice above the text says why and offers [onAllowImages]. Tables show all
 * their columns, drawn smaller where they must be. A picture or a table can be pinched out of
 * the text to zoom it, until another [document] takes the pane.
 */
@Composable
internal fun MarkdownPreview(document: Long, text: String, topInset: Dp, bottomInset: Dp, fitWidth: Boolean, images: LocalImages,
    onAllowImages: () -> Unit, onDeclineImages: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colors
    val zoom = rememberImageZoom()
    LaunchedEffect(document) { zoom.dismiss() }
    val pictures = rememberPreviewImages(images, zoom)
    val wantsLocalImages by produceState(false, text) { value = withContext(Dispatchers.Default) { hasLocalImages(text) } }
    val notice = images.access.takeIf { wantsLocalImages && it != ImageAccess.Granted }
    // Parsing runs off the main thread; the last rendering stays up until the next is ready.
    val state = rememberMarkdownState(text, retainState = true)
    val components = remember(zoom) {
        markdownComponents(
            checkbox = { MarkdownCheckBox(it.content, it.node, it.typography.text) },
            table = { PreviewTable(it.content, it.node, it.typography.table, zoom) },
        )
    }
    val body = TextStyle(color = colors.onSurface, fontSize = 15.sp, lineHeight = 22.sp)
    fun heading(size: Int) = body.copy(fontSize = size.sp, lineHeight = (size * 1.3f).sp, fontWeight = FontWeight.SemiBold)
    BoxWithConstraints(modifier.background(colors.surface).semantics { contentDescription = "Markdown preview" }
        .onGloballyPositioned { zoom.pane = it }.liftsPictures(zoom)) {
        val side = if (fitWidth) SideMargin else maxOf(SideMargin, (maxWidth - ReadingWidth) / 2)
        // A zoomed picture rests where the text does: between the bars.
        val clear = with(LocalDensity.current) {
            Rect(0f, topInset.toPx(), constraints.maxWidth.toFloat(), constraints.maxHeight - bottomInset.toPx())
        }
        val keep = with(LocalDensity.current) { ZoomKeptInView.toPx() }
        SideEffect { zoom.resized(clear, keep) }
        // Task-list checkboxes take Material's secondary color, which this app leaves at its default.
        MaterialTheme(colors = colors.copy(secondary = colors.primary)) { Column(Modifier.fillMaxSize()) {
            if (notice != null) {
                Spacer(Modifier.height(topInset))
                ImageNotice(notice, onAllowImages, onDeclineImages, Modifier.padding(horizontal = side))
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
                    code = body.copy(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 19.sp),
                    quote = body.copy(fontStyle = FontStyle.Italic, color = colors.onSurface.copy(alpha = .75f)),
                    textLink = TextLinkStyles(SpanStyle(color = colors.primary, textDecoration = TextDecoration.Underline)),
                    alertTitle = body.copy(fontWeight = FontWeight.Bold),
                    table = body.copy(fontSize = 14.sp, lineHeight = 20.sp),
                ),
                modifier = Modifier.weight(1f).fillMaxWidth(),
                padding = markdownPadding(block = 6.dp),
                // The default size animation would clip text to its old bounds whenever the
                // pane is resized or a paragraph is retyped.
                animations = markdownAnimations(animateTextSize = { this }),
                success = { parsed, components, fill ->
                    LazyMarkdownSuccess(parsed, components, fill,
                        PaddingValues(start = side, end = side, top = if (notice != null) 12.dp else topInset, bottom = bottomInset))
                },
                loading = { Box(it) },
                error = { Box(it) },
            )
        } }
        ZoomedImage(zoom, topInset)
    }
}

/** Why the pictures beside the document are missing, and for [ImageAccess.Ask] and [ImageAccess.Declined] the way to get them. */
@Composable
private fun ImageNotice(state: ImageAccess, onAllow: () -> Unit, onDecline: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colors
    val words = TextStyle(color = colors.onSurface.copy(alpha = .8f), fontSize = 13.sp, lineHeight = 18.sp)
    Column(modifier.fillMaxWidth().background(colors.onSurface.copy(alpha = .06f), RoundedCornerShape(10.dp))
        .padding(start = 14.dp, end = 6.dp, top = if (state == ImageAccess.Ask) 12.dp else 2.dp, bottom = 2.dp)) {
        when (state) {
            ImageAccess.Ask -> {
                Text("This file shows images stored beside it. To display them, NotebookPlush needs access to the files on this device.",
                    Modifier.padding(end = 8.dp), style = words)
                Row(Modifier.align(Alignment.End)) {
                    TextButton(onClick = onDecline) { Text("Not now", color = colors.onSurface.copy(alpha = .7f)) }
                    TextButton(onClick = onAllow) { Text("Allow access") }
                }
            }
            ImageAccess.Declined -> Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Images beside this file are hidden.", Modifier.weight(1f), style = words)
                TextButton(onClick = onAllow) { Text("Allow access") }
            }
            else -> Text("Images beside this file can't be shown, because its folder isn't known. " +
                "Open it from device storage to see them.", Modifier.padding(top = 8.dp, end = 8.dp, bottom = 8.dp), style = words)
        }
    }
}
