package io.github.rosemoe.sora.widget

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.Build
import androidx.annotation.RequiresApi
import io.github.rosemoe.sora.widget.component.Magnifier
import io.github.rosemoe.sora.widget.style.SelectionHandleStyle
import io.github.rosemoe.sora.widget.style.SelectionHandleStyle.HandleDescriptor
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The editor's magnifier, with five changes to Sora's.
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
 *
 * Aim point: on Android 10+ and only when asked for, a yellow dot marks the spot the caret is taken
 * from. For a handle drag that is not quite what Sora magnifies, so the glass is centred on it then,
 * see [handleAim], and the dot is in its middle.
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

    /** Whether the glass shows the aim point. */
    var aimPoint = false
    private val overlay = GlassOverlay(editor.dpUnit)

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
        val focus = (if (aimPoint) handleAim(x, y) else null) ?: PointF(x.toFloat(), focusY.toFloat())
        // Placed as Sora places its own: centred on x, its bottom one row above y.
        magnifier.show(focus.x, focus.y, x + shiftX, restY(magnifier) + shiftY)
        platformShowing = true
        overlay.aim = if (aimPoint) inGlass(magnifier, focus) else null
    }

    /**
     * The spot a held handle takes the caret from, given Sora's placement for it; null in a
     * drag-select, which takes it from under the finger. Sora magnifies half a handle and a row
     * above the finger. The caret comes from a whole handle above it and, for a handle that hangs
     * to one side of its caret, from its width towards the caret.
     */
    private fun handleAim(x: Int, y: Int): PointF? {
        val handle = heldHandle() ?: return null
        val aside = when (handle.alignment) {
            SelectionHandleStyle.ALIGN_CENTER -> 0f
            SelectionHandleStyle.ALIGN_LEFT -> handle.position.width()
            else -> -handle.position.width()
        }
        return PointF(x + aside, y + editor.rowHeight - handle.position.height() / 2)
    }

    /**
     * Where the glass shows [focus], from its own top left corner. That is its middle, except near
     * the edges of the window: the platform magnifies nothing beyond them, so there the text stands
     * still in the glass and the focus moves over it.
     */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun inGlass(magnifier: android.widget.Magnifier, focus: PointF): PointF {
        val corner = magnifier.sourcePosition ?: return PointF(magnifier.width / 2f, magnifier.height / 2f)
        editor.getLocationInWindow(location)
        return PointF((focus.x + location[0] - corner.x) * magnifier.zoom, (focus.y + location[1] - corner.y) * magnifier.zoom)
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
     * about where a handle drag shows them. Rows of tiny text have their middle in the glass's, so
     * that it is never the row above that stands there. It changes only when the finger changes row.
     */
    private fun dragSelectFocusY(): Int? {
        val handler = editor.eventHandler
        if (handler.touchedHandleType != -1 || !handler.isDragSelecting) return null
        val layout = editor.layout ?: return null
        // The row the drag selects to, as Sora finds it: beyond the text, the first or last row.
        val row = ((handler.motionY + editor.offsetY - editor.getRowTop(0)) / editor.rowHeight).toInt()
            .coerceIn(0, (layout.rowCount - 1).coerceAtLeast(0))
        val magnifiedHeight = GlassHeightDp * editor.dpUnit / Zoom
        return (editor.getRowBottom(row) - editor.offsetY - minOf(magnifiedHeight / 6, editor.rowHeight / 2f)).roundToInt()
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
            .setOverlay(overlay.apply { cornerRadius = radius; setColor(0x1AFFFFFF) })
            .build()
            .also { platform = it }
    }

    /** The handle under the finger, or null when it holds none, as in a drag-select. */
    private fun heldHandle(): HandleDescriptor? = when (editor.eventHandler.touchedHandleType) {
        -1 -> null
        HeldHandle.LEFT -> editor.leftHandleDescriptor
        HeldHandle.RIGHT -> editor.rightHandleDescriptor
        else -> editor.insertHandleDescriptor
    }

    private fun keepAtLeftEdge(): Boolean {
        val handler = editor.eventHandler
        val held = heldHandle()
        if (!isEnabled || (held == null && !handler.isDragSelecting)) return false
        val edge = 18 * editor.dpUnit
        val x = handler.motionX
        val y = handler.motionY
        if (editor.offsetX > 0 || x >= edge || y < edge || y > editor.height - edge) return false
        // Placed as Sora places it: a handle drag lifts it by half the handle, drag-select does not.
        val lift = if (held == null) 0f else held.position.height() / 2
        keeping = true
        try { show(x.toInt(), (y - lift - editor.rowHeight).toInt()) } finally { keeping = false }
        return isShowing
    }
}

/** What lies over the magnified text: a 10% white wash and, when there is one, the aim point. */
private class GlassOverlay(private val dp: Float) : GradientDrawable() {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    /** The middle of the aim point, from the glass's top left corner. The glass redraws itself when it moves. */
    var aim: PointF? = null
        set(value) {
            if (value == field) return
            field = value
            invalidateSelf()
        }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        val at = aim ?: return
        // The dark rim sets the yellow off from a light page.
        paint.color = 0xB3202020.toInt()
        canvas.drawCircle(at.x, at.y, 3.25f * dp, paint)
        paint.color = 0xFFFFD600.toInt()
        canvas.drawCircle(at.x, at.y, 2.5f * dp, paint)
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
