package io.github.rosemoe.sora.widget

import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.Build
import androidx.annotation.RequiresApi
import io.github.rosemoe.sora.widget.component.Magnifier
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The editor's magnifier, with four changes to Sora's.
 *
 * Speed: on Android 10+ it is the platform magnifier, the one text fields use, which renders the
 * view straight from its display list. Sora's copies the screen back from the GPU and allocates
 * three bitmaps on every move of 2 px or more, and moves a popup window, which held drags to
 * 30-60 fps on a 120 Hz screen. Sora's calls (show, dismiss, isShowing, updateDisplay) are routed
 * to it; earlier versions keep Sora's, shaped by the magnifier_* resource overrides.
 *
 * Left edge: Sora treats a touch within 18 dp of a view edge as a request to edge-scroll, and
 * hides the magnifier while it does. Selecting to column 0 puts the finger (or a handed-off drag)
 * in the left strip, where nothing scrolls once the view is already at its left end, so the
 * magnifier vanished exactly where it is most needed. There it is kept up and moved with the drag
 * instead; real edge scrolling (left with room to scroll, top, bottom) still hides it as before.
 *
 * Drag-select: Sora magnifies the spot one row above the finger. A handle hangs below its row, so
 * for a handle drag that shows the row being changed. In the drag-select that follows a long press
 * the finger is on the row itself, which slid down the glass as the finger moved within the row
 * and out of its bottom near the row's top. There the row under the finger is held still in the
 * glass instead, see [dragSelectFocusY]; the glass itself still follows the finger.
 *
 * Movable: on Android 10+ a second finger can drag the glass off the text it covers or out from
 * under the hand, see [moveGlass]. It then follows the drag from there until the fingers lift.
 */
internal class EdgeMagnifier(private val editor: CodeEditor) : Magnifier(editor) {
    /** show() can call dismiss() itself (text too large, empty capture); those pass straight through. */
    private var keeping = false
    private var platform: android.widget.Magnifier? = null
    private var platformShowing = false

    // Sora's last placement, and how far the user has dragged the glass from it.
    private var shownX = 0
    private var shownY = 0
    private var shiftX = 0f
    private var shiftY = 0f
    private val location = IntArray(2)

    override fun show(x: Int, y: Int) {
        val focusY = dragSelectFocusY() ?: y
        // Sora's own glass sits over whatever it magnifies, so there it moves with the row too.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return super.show(x, focusY)
        if (!isEnabled) return
        // Sora's limit: past it the text is already large enough to read under the finger.
        if (editor.textSizePx > maxTextSize) { dismiss(); return }
        val magnifier = platformMagnifier()
        shownX = x
        shownY = y
        // Placed as Sora places its own: centred on x, its bottom one row above y.
        magnifier.show(x.toFloat(), focusY.toFloat(), x + shiftX, restY(magnifier) + shiftY)
        platformShowing = true
    }

    /** Where Sora would centre the glass for its last placement. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun restY(magnifier: android.widget.Magnifier) = shownY - editor.rowHeight - magnifier.height / 2f

    /**
     * Where the glass is, in editor coordinates, for telling a finger on it from one beside it.
     * Null while it is hidden, and for Sora's own popup, which cannot be moved off what it magnifies.
     */
    fun glassBounds(): RectF? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !platformShowing) return null
        val magnifier = platform ?: return null
        // Where the platform put it, which is not always where it was asked to: it keeps it on screen.
        val corner = magnifier.position ?: return null
        editor.getLocationInWindow(location)
        val left = (corner.x - location[0]).toFloat()
        val top = (corner.y - location[1]).toFloat()
        return RectF(left, top, left + magnifier.width, top + magnifier.height)
    }

    /**
     * Drags the glass by a second finger's movement. What it magnifies stays as it is, and it keeps
     * following the selection drag from its new place, until [resetGlass] at the next touch.
     */
    fun moveGlass(dx: Float, dy: Float) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || !platformShowing) return
        val magnifier = platform ?: return
        shiftX += dx
        shiftY += dy
        show(shownX, shownY)
        // The platform stops the glass at the screen edges. Forget the distance it refused, so
        // that dragging back moves the glass at once.
        val placed = glassBounds() ?: return
        if (abs(placed.centerX() - (shownX + shiftX)) > 1) shiftX = placed.centerX() - shownX
        if (abs(placed.centerY() - (restY(magnifier) + shiftY)) > 1) shiftY = placed.centerY() - restY(magnifier)
    }

    /** A new touch: the glass goes back to Sora's placement. */
    fun resetGlass() {
        shiftX = 0f
        shiftY = 0f
    }

    /**
     * The height to magnify around during a drag-select, or null for a handle drag, which keeps
     * Sora's. It puts the bottom of the row under the finger, where the selection handle starts,
     * two thirds of the way down the glass: the row above it and the top of the handle below,
     * about where a handle drag shows them. It changes only when the finger changes row.
     */
    private fun dragSelectFocusY(): Int? {
        val handler = editor.eventHandler
        if (handler.touchedHandleType != -1 || !handler.isDragSelecting) return null
        val layout = editor.layout ?: return null
        // The row the drag selects to, as Sora finds it: beyond the text, the first or last row.
        val row = ((handler.motionY + editor.offsetY - editor.getRowTop(0)) / editor.rowHeight).toInt()
            .coerceIn(0, (layout.rowCount - 1).coerceAtLeast(0))
        val magnifiedHeight = GlassHeightDp * editor.dpUnit / Zoom
        return (editor.getRowBottom(row) - editor.offsetY - magnifiedHeight / 6).roundToInt()
    }

    override fun dismiss() {
        if (!keeping && keepAtLeftEdge()) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return super.dismiss()
        platform?.dismiss()
        platformShowing = false
    }

    override fun isShowing(): Boolean =
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) super.isShowing() else platformShowing

    /** Called by the editor after it redraws (cursor blink, scrolling) so the magnified text stays current. */
    override fun updateDisplay() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return super.updateDisplay()
        if (platformShowing) platform?.update()
    }

    /**
     * Built on first use, once the editor has a size. Sora's dimensions (its 250-unit width,
     * 70 dp height, 1.25x zoom, 4 dp elevation), with the pill corners and the 10% white wash.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun platformMagnifier(): android.widget.Magnifier = platform ?: run {
        val width = minOf(editor.dpUnit.toInt() * 250, editor.width * 9 / 10).coerceAtLeast(1)
        val height = (GlassHeightDp * editor.dpUnit).toInt()
        val radius = height / 2f
        android.widget.Magnifier.Builder(editor)
            .setSize(width, height)
            .setInitialZoom(Zoom)
            .setCornerRadius(radius)
            .setElevation(4 * editor.dpUnit)
            .setOverlay(GradientDrawable().apply { cornerRadius = radius; setColor(0x1AFFFFFF) })
            .build()
            .also { platform = it }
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
            HeldHandle.LEFT -> editor.leftHandleDescriptor.position.height() / 2
            HeldHandle.RIGHT -> editor.rightHandleDescriptor.position.height() / 2
            else -> editor.insertHandleDescriptor.position.height() / 2
        }
        keeping = true
        try { show(x.toInt(), (y - lift - editor.rowHeight).toInt()) } finally { keeping = false }
        return isShowing
    }
}

/** Sora's magnifier dimensions, which its own popup uses as well. */
private const val GlassHeightDp = 70
private const val Zoom = 1.25f

/** Held-handle types as EditorTouchEventHandler reports them. */
private object HeldHandle {
    const val LEFT = 1
    const val RIGHT = 2
}
