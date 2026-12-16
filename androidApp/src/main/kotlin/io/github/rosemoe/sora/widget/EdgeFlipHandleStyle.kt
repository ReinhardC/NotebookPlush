package io.github.rosemoe.sora.widget

import android.graphics.Canvas
import io.github.rosemoe.sora.widget.style.SelectionHandleStyle
import io.github.rosemoe.sora.widget.style.builtin.HandleStyleSideDrop

/**
 * Sora's side drop hangs the left selection handle 22dp left of the caret, and a drag places
 * the caret a full handle width right of the finger. Reaching column 0 then means touching
 * inside the line-number gutter, on Sora's 18dp edge-scroll strip and the system back-gesture
 * edge. So a left handle left within [FlipColumns] characters of the text's left edge mirrors
 * to hang right, the way the right handle does, and the next drag reaches the edge.
 *
 * Two steps, never mid-drag: flipping changes which side of the finger the caret follows, so
 * doing it under the finger jumped the selection. The handle keeps its side while held, and
 * settles on release.
 */
internal class EdgeFlipHandleStyle(private val editor: CodeEditor) : HandleStyleSideDrop(editor.context) {
    private var leftFlipped = false

    override fun draw(canvas: Canvas, handleType: Int, x: Float, y: Float, rowHeight: Int, color: Int,
        descriptor: SelectionHandleStyle.HandleDescriptor) {
        if (handleType != SelectionHandleStyle.HANDLE_TYPE_LEFT) {
            super.draw(canvas, handleType, x, y, rowHeight, color, descriptor)
            return
        }
        val handler = editor.eventHandler
        val held = handler.touchedHandleType == SelectionHandleStyle.HANDLE_TYPE_LEFT
        if (!held) {
            // Measured in the current font size, so it holds after pinch zoom.
            val nearEdge = editor.measureTextRegionOffset() + FlipColumns * editor.textPaint.measureText("0")
            leftFlipped = x < nearEdge
        }
        val drawnType = if (leftFlipped) SelectionHandleStyle.HANDLE_TYPE_RIGHT else handleType
        super.draw(canvas, drawnType, x, y, rowHeight, color, descriptor)
    }

    private companion object {
        const val FlipColumns = 12
    }
}
