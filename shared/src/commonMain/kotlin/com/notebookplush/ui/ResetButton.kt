package com.notebookplush.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BasicTooltipBox
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberBasicTooltipState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupPositionProvider

/** How wide the reset arrows' tap target is; rows and group headings keep it in one column. */
internal val ResetButtonWidth = 44.dp

/** A reset with nothing to put back: still there, so the rows keep their shape, but faint. */
private const val ResetAtDefaultAlpha = .22f

/**
 * The reset arrow at the end of a Settings row or of a group's heading, after Easynews's. It is
 * always drawn, and greyed and untappable while [enabled] is false, which is while there is
 * nothing to reset. [tooltip] says what the reset would put back before it is tapped: on a long
 * press by touch and on a mouse's hover, on a greyed arrow too.
 */
@Composable
internal fun ResetButton(contentDescription: String, tooltip: String, enabled: Boolean, onClick: () -> Unit,
    height: Dp, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .86f else 1f, label = "resetPress")
    IconHint(tooltip, modifier) {
        Box(Modifier.width(ResetButtonWidth).height(height)
            .clickable(interaction, indication = null, enabled = enabled, role = Role.Button,
                onClickLabel = contentDescription, onClick = onClick),
            contentAlignment = Alignment.Center) {
            Icon(EditorIcons.Reset, contentDescription, Modifier.size(16.dp).graphicsLayer { scaleX = scale; scaleY = scale },
                tint = eraserTint().let { if (enabled) it else it.copy(alpha = it.alpha * ResetAtDefaultAlpha) })
        }
    }
}

/** Identify an icon on a long press or mouse hover without changing its setting. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun IconHint(label: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colors
    val gap = with(LocalDensity.current) { 4.dp.roundToPx() }
    BasicTooltipBox(remember(gap) { CentredAbove(gap) }, tooltip = {
        Surface(shape = RoundedCornerShape(6.dp), color = colors.onSurface, elevation = 4.dp) {
            Text(label, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = colors.surface, fontSize = 12.sp)
        }
    }, state = rememberBasicTooltipState(isPersistent = false), modifier = modifier, content = content)
}

/** Centred over the anchor and [gap] above it, kept inside the window; below it when there is no room above. */
private class CentredAbove(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection,
        popupContentSize: IntSize): IntOffset {
        val x = (anchorBounds.left + (anchorBounds.width - popupContentSize.width) / 2)
            .coerceIn(0, (windowSize.width - popupContentSize.width).coerceAtLeast(0))
        val above = anchorBounds.top - gap - popupContentSize.height
        return IntOffset(x, if (above >= 0) above else anchorBounds.bottom + gap)
    }
}
