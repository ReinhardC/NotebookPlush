package com.notebookplush.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.graphics.vector.group
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/*
 * The eraser from the Easynews app: a block seen from above and to the left, two solid faces
 * with an open seam between them. Paths and group transform are copied from its eraser-icon.svg,
 * so a redraw there round-trips by copying them across.
 */

private const val EraserFrontPath =
    "m 17.617854,11.773681 0.139905,6.854372 -3.145615,4.029966 L 0.79731015,22.69661 " +
        "2.2416539,14.949156 " +
        "C 3.8495717,13.448012 3.706194,13.423639 5.7262326,11.791287 Z"

private const val EraserTopPath =
    "m 24.927119,3.475027 -0.02021,6.1308475 C 22.650051,12.903406 21.278691,14.190974 " +
        "19.534592,16.490633 L 19.499892,9.7709783 7.3710672,9.8683626 14.083501,3.5237627 " +
        "c 3.566266,0.017963 6.200473,-0.052289 10.84362,-0.048735 z"

/** Each face is stroked in its own fill, so round joins soften the corners without an outline. */
private const val EraserCornerSoftening = 1.2f

internal val EraserIcon: ImageVector by lazy {
    val ink = SolidColor(Color.Black)
    ImageVector.Builder("Eraser", 24.dp, 24.dp, 24f, 24f).apply {
        group(scaleX = 0.93435914f, scaleY = 0.94754253f, translationX = 0.01689355f, translationY = 0.14684092f) {
            listOf(EraserFrontPath, EraserTopPath).forEach { face ->
                addPath(pathData = addPathNodes(face), fill = ink, stroke = ink,
                    strokeLineWidth = EraserCornerSoftening,
                    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            }
        }
    }.build()
}

/** Held back from full ink: plainly a control, plainly not the point of the field. */
@Composable
internal fun eraserTint(): Color = MaterialTheme.colors.onSurface.copy(alpha = .6f * .75f)

/**
 * The borderless eraser, drawn small beside a value that matters more, in a tap target
 * wider than the glyph and as tall as its row.
 */
@Composable
internal fun EraserButton(contentDescription: String, onClick: () -> Unit, height: Dp, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .86f else 1f, label = "eraserPress")
    Box(modifier.height(height).width(22.dp)
        .clickable(interaction, indication = null, role = Role.Button, onClickLabel = contentDescription, onClick = onClick),
        contentAlignment = Alignment.Center) {
        Icon(EraserIcon, contentDescription, tint = eraserTint(),
            modifier = Modifier.size(13.5.dp).offset(x = 1.5.dp).graphicsLayer { scaleX = scale; scaleY = scale })
    }
}
