package io.github.rosemoe.sora.widget

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.SystemClock
import android.view.MotionEvent
import android.view.VelocityTracker
import com.notebookplush.model.Coasting
import com.notebookplush.model.ScrollbarHandle
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme
import kotlin.math.roundToInt

/** The scrollbar's width in dp. */
internal const val ScrollbarWidth = 14f

/**
 * The editor's vertical scrollbar, in place of Sora's, which has a fixed width, comes back only for a fast
 * fling, and has its handle go under the bars, out of reach. This one comes back however the text is
 * scrolled, stays for a while after that, and keeps its handle between the bars. Let go in motion, the
 * handle runs on a little. While it is held or runs on, a [TextMap] shows beside it.
 *
 * Holding it is still up to Sora, which asks for a [reach] at each press and each move.
 */
internal class Scrollbar(private val editor: InsetCodeEditor) {
    private val map = TextMap(editor)
    private val paint = Paint()
    private val handle = RectF()
    private val asked = RectF()

    /** Where the text was, and whether the handle was held, when last drawn. */
    private var scroll = 0
    private var held = false
    private var usedAt = -StaysFor - FadesFor
    private val redraw = Runnable { editor.invalidate() }

    /** The handle running on, since when, from where in the text, and where the text was last put for it. */
    private var coasting: Coasting? = null
    private var letGoAt = 0L
    private var letGoFrom = 0
    private var coastedTo = 0
    private var speed: VelocityTracker? = null

    private val coast: Runnable = object : Runnable {
        override fun run() {
            val run = coasting ?: return
            // Whatever else scrolls the text meanwhile has the say.
            val most = editor.scrollMaxY
            if (room <= 0 || most <= 0 || editor.offsetY != coastedTo || !editor.scroller.isFinished) return stop()
            val pace = place().pace
            fun after(way: Float) = (letGoFrom + way * pace).roundToInt().coerceIn(0, most)
            val to = after(run.gone((SystemClock.uptimeMillis() - letGoAt) / 1000f))
            editor.eventHandler.scrollBy(0f, (to - coastedTo).toFloat())
            coastedTo = editor.offsetY
            if (to == after(run.way)) stop() else editor.postOnAnimation(this)
        }
    }

    private fun stop() {
        if (coasting == null) return
        coasting = null
        editor.removeCallbacks(coast)
        editor.invalidate()
    }

    /** Sees each touch, and each move with a mouse button down, before Sora does. */
    fun onTouch(event: MotionEvent) {
        val action = event.actionMasked
        if (action == MotionEvent.ACTION_DOWN) {
            stop()
            speed?.clear()
        }
        val tracker = speed ?: VelocityTracker.obtain().also { speed = it }
        tracker.addMovement(event)
        if (action == MotionEvent.ACTION_UP && editor.eventHandler.holdVerticalScrollBar()) {
            tracker.computeCurrentVelocity(1000)
            val run = Coasting(tracker.yVelocity, editor.dpUnit * StillBelow)
            if (run.way != 0f) {
                coasting = run
                letGoAt = SystemClock.uptimeMillis()
                letGoFrom = editor.offsetY
                coastedTo = letGoFrom
                editor.postOnAnimation(coast)
            }
        }
        if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            tracker.recycle()
            speed = null
        }
    }

    fun draw(canvas: Canvas) {
        handle.setEmpty()
        val now = SystemClock.uptimeMillis()
        val holding = editor.eventHandler.holdVerticalScrollBar()
        // With a mouse over the text it is always there.
        if (holding || held || editor.offsetY != scroll || editor.isInMouseMode) usedAt = now
        held = holding
        scroll = editor.offsetY
        val moving = holding || coasting != null
        if (!moving) map.drop()

        val dp = editor.dpUnit
        val most = editor.scrollMaxY
        val unused = now - usedAt
        if (most <= editor.height / 2 || room <= 0 || unused >= StaysFor + FadesFor) return
        if (unused < StaysFor) {
            editor.removeCallbacks(redraw)
            editor.postDelayed(redraw, StaysFor - unused)
        } else editor.postInvalidateOnAnimation()

        if (moving) map.draw(canvas)
        val place = place()
        val start = place.start(scroll)
        handle.set(editor.width - dp * ScrollbarWidth, start, editor.width.toFloat(), start + place.length)
        paint.color = editor.colorScheme.getColor(
            if (moving) EditorColorScheme.SCROLL_BAR_THUMB_PRESSED else EditorColorScheme.SCROLL_BAR_THUMB)
        // It leaves over the edge, as Sora's does.
        val saved = canvas.save()
        canvas.translate(handle.width() * ((unused - StaysFor).toFloat() / FadesFor).coerceIn(0f, 1f), 0f)
        canvas.drawRect(handle, paint)
        canvas.restoreToCount(saved)
    }

    /** The height the bars leave clear. */
    private val room get() = editor.height - editor.obscuredBottom - editor.obscuredTop

    private fun place() = ScrollbarHandle(editor.obscuredTop.toFloat(), room.toFloat(), editor.height, editor.scrollMaxY,
        editor.dpUnit * 60)

    /**
     * What Sora takes for the scrollbar. At a press, that is where the handle can be taken hold of, to which
     * Sora adds 10 dp at the sides: a finger gets more than the handle itself, a mouse does not need it.
     * While the handle is held, only the height counts, for how far a move scrolls.
     */
    fun reach(): RectF {
        val dp = editor.dpUnit
        asked.set(handle)
        if (handle.isEmpty) return asked
        if (editor.eventHandler.holdVerticalScrollBar()) asked.bottom = asked.top + place().lengthInFullBar
        else if (!editor.isInMouseMode) {
            asked.left -= dp * 8
            asked.top -= dp * 8
            asked.bottom += dp * 8
        }
        return asked
    }

    private companion object {
        /** How long the scrollbar stays after it was last used, and then takes to leave, in milliseconds. */
        const val StaysFor = 6000L
        const val FadesFor = 200L
        /** The speed, in dp a second, that a finger can still have when it lifts from a handle it means to leave there. */
        const val StillBelow = 150f
    }
}
