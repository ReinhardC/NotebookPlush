package com.notebookplush.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import com.mikepenz.markdown.m2.Markdown
import com.mikepenz.markdown.m2.markdownColor
import com.mikepenz.markdown.m2.markdownTypography
import com.mikepenz.markdown.model.markdownAnimations
import com.mikepenz.markdown.model.markdownPadding
import com.mikepenz.markdown.model.rememberMarkdownState

/** Widest the rendered text runs; a wider pane centers it. */
private val ReadingWidth = 720.dp
private val SideMargin = 20.dp

/**
 * The rendered form of a Markdown file, redrawn as [text] changes. [topInset] and [bottomInset]
 * are scrolling margins: the pane itself reaches under the translucent bars drawn over it.
 * Images are not loaded; everything else is GitHub-flavored Markdown.
 */
@Composable
internal fun MarkdownPreview(text: String, topInset: Dp, bottomInset: Dp, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colors
    // Parsing runs off the main thread; the last rendering stays up until the next is ready.
    val state = rememberMarkdownState(text, retainState = true)
    val body = TextStyle(color = colors.onSurface, fontSize = 15.sp, lineHeight = 22.sp)
    fun heading(size: Int) = body.copy(fontSize = size.sp, lineHeight = (size * 1.3f).sp, fontWeight = FontWeight.SemiBold)
    BoxWithConstraints(modifier.background(colors.surface).semantics { contentDescription = "Markdown preview" }) {
        val side = maxOf(SideMargin, (maxWidth - ReadingWidth) / 2)
        // Task-list checkboxes take Material's secondary color, which this app leaves at its default.
        MaterialTheme(colors = colors.copy(secondary = colors.primary)) {
            Markdown(
                markdownState = state,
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
                ),
                modifier = Modifier.fillMaxSize(),
                padding = markdownPadding(block = 6.dp),
                // The default size animation is for images arriving; here it would clip text
                // to its old bounds whenever the pane is resized or a paragraph is retyped.
                animations = markdownAnimations(animateTextSize = { this }),
                success = { parsed, components, fill ->
                    LazyMarkdownSuccess(parsed, components, fill,
                        PaddingValues(start = side, end = side, top = topInset, bottom = bottomInset))
                },
                loading = { Box(it) },
                error = { Box(it) },
            )
        }
    }
}
