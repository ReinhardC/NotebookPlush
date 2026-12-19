package com.notebookplush.ui

import android.graphics.Picture
import coil3.Canvas
import coil3.Image
import coil3.svg.SvgImage

/**
 * As Coil decodes it, an SVG draws itself to fill whatever canvas it is handed, and on screen
 * that is the window, not the picture. Recorded once at its own size it can be replayed at any
 * size, still as the shapes and text it was drawn from.
 */
internal actual fun Image.recorded(): Image =
    if (this is SvgImage) RecordedImage(svg.renderToPicture(width, height, renderOptions), width, height) else this

private class RecordedImage(private val picture: Picture, override val width: Int, override val height: Int) : Image {
    /** What the image cache counts for it: a recording is small, whatever size it is drawn at. */
    override val size: Long get() = 4096
    override val shareable: Boolean get() = true
    override fun draw(canvas: Canvas) = canvas.drawPicture(picture)
}
