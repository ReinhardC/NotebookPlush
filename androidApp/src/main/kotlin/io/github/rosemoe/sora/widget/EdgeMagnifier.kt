package io.github.rosemoe.sora.widget

import io.github.rosemoe.sora.widget.component.Magnifier

/**
 * Sora treats a touch within 18 dp of a view edge as a request to edge-scroll, and hides the
 * magnifier while it does. Selecting to column 0 puts the finger (or a handed-off drag) in the
 * left strip, where nothing scrolls once the view is already at its left end, so the magnifier
 * vanished exactly where it is most needed. There it is kept up and moved with the drag instead;
 * real edge scrolling (left with room to scroll, top, bottom) still hides it as before.
 */
internal class EdgeMagnifier(private val editor: CodeEditor) : Magnifier(editor) {
    /** show() can call dismiss() itself (text too large, empty capture); those pass straight through. */
    private var keeping = false

    override fun dismiss() {
        if (!keeping && keepAtLeftEdge()) return
        super.dismiss()
    }

    private fun keepAtLeftEdge(): Boolean {
        val handler = editor.eventHandler
        val held = handler.touchedHandleType
        if (!isEnabled || (held == -1 && !handler.isDragSelecting)) return false
        val edge = 18 * editor.dpUnit
        val x = handler.motionX
        val y = handler.motionY
        if (editor.offsetX > 0 || x >= edge || y < edge || y > editor.height - edge) return false
        // Placed as Sora places it: a handle drag lifts it by half the handle, drag-select does not.
        val lift = when (held) {
            -1 -> 0f
            SelectionHandleStyleTypes.LEFT -> editor.leftHandleDescriptor.position.height() / 2
            SelectionHandleStyleTypes.RIGHT -> editor.rightHandleDescriptor.position.height() / 2
            else -> editor.insertHandleDescriptor.position.height() / 2
        }
        keeping = true
        try { show(x.toInt(), (y - lift - editor.rowHeight).toInt()) } finally { keeping = false }
        return isShowing
    }
}

/** Held-handle types as EditorTouchEventHandler reports them. */
private object SelectionHandleStyleTypes {
    const val LEFT = 1
    const val RIGHT = 2
}
