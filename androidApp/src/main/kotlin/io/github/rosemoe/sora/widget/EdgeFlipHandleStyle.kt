package io.github.rosemoe.sora.widget

import android.graphics.Canvas
import io.github.rosemoe.sora.widget.style.SelectionHandleStyle
import io.github.rosemoe.sora.widget.style.builtin.HandleStyleSideDrop

/**
 * Sora's side drop hangs the left selection handle 22dp left of the caret, and a drag places
 * the caret a full handle width right of the finger. Reaching column 0 then means touching
 * inside the line-number gutter, on Sora's 18dp edge-scroll strip and the system back-gesture
 * edge. Mirror the left handle to hang right whenever it would cover the gutter, the way the
 * right handle does, so the finger stays over the text.
 */
internal class EdgeFlipHandleStyle(private val editor: CodeEditor) : HandleStyleSideDrop(editor.context) {
    private val size = 22f * editor.dpUnit
    private var leftFlipped = false

    override fun draw(canvas: Canvas, handleType: Int, x: Float, y: Float, rowHeight: Int, color: Int,
        descriptor: SelectionHandleStyle.HandleDescriptor) {
        if (handleType != SelectionHandleStyle.HANDLE_TYPE_LEFT) {
            super.draw(canvas, handleType, x, y, rowHeight, color, descriptor)
            return
        }
        // Flipping changes which side of the finger the caret follows, so once flipped mid-drag,
        // stay flipped until release rather than jumping the selection back to the right.
        val handler = editor.eventHandler
        val dragging = handler.isHandleMoving && handler.touchedHandleType == SelectionHandleStyle.HANDLE_TYPE_LEFT
        leftFlipped = (dragging && leftFlipped) || x - size < editor.measureTextRegionOffset()
        val drawnType = if (leftFlipped) SelectionHandleStyle.HANDLE_TYPE_RIGHT else handleType
        super.draw(canvas, drawnType, x, y, rowHeight, color, descriptor)
    }
}
