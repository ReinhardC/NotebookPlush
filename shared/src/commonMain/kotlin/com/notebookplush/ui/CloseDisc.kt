package com.notebookplush.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.dp

/** What [CloseDisc] takes of the width of the pane it stands in, its gap to the edge included. */
internal val CloseDiscRoom = 52.dp

/**
 * The × for the top right corner of a pane, over a zoomed picture or the settings: a 48 dp target
 * around a 36 dp disc, which is level with what starts [top] below the pane's edge. [alpha] is
 * read as it is drawn, so that it can fade.
 */
@Composable
internal fun CloseDisc(description: String, top: Dp, onClick: () -> Unit, modifier: Modifier = Modifier, alpha: () -> Float = { 1f }) {
    val colors = MaterialTheme.colors
    Canvas(modifier.padding(top = (top - 6.dp).coerceAtLeast(0.dp), end = 4.dp).size(48.dp)
        .graphicsLayer { this.alpha = alpha() }.clip(CircleShape)
        .clickable(onClickLabel = "Close", role = Role.Button, onClick = onClick)
        .semantics { contentDescription = description }) {
        drawCircle(lerp(colors.surface, colors.onSurface, .14f), 18.dp.toPx(), alpha = .94f)
        val arm = 6.dp.toPx()
        val ink = colors.onSurface.copy(alpha = .8f)
        drawLine(ink, center - Offset(arm, arm), center + Offset(arm, arm), 2.dp.toPx(), StrokeCap.Round)
        drawLine(ink, center + Offset(-arm, arm), center + Offset(arm, -arm), 2.dp.toPx(), StrokeCap.Round)
    }
}
