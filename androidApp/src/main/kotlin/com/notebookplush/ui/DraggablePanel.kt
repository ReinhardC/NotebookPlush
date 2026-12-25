package com.notebookplush.ui

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.widget.LinearLayout
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * The root of a popup that can be dragged by any part of it. A press that moves on, on a button too,
 * drags the popup and presses nothing; one that stays where it is belongs to the button.
 */
internal class DraggablePanel(context: Context, attributes: AttributeSet?) : LinearLayout(context, attributes) {
    /** The finger has begun to move. */
    var onGrab: () -> Unit = {}
    /** How far to the right and down the finger has moved since then, on the screen: the panel itself moves under it. */
    var onDrag: (Int, Int) -> Unit = { _, _ -> }

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var finger = MotionEvent.INVALID_POINTER_ID
    private var fromX = 0f
    private var fromY = 0f
    private var dragging = false

    override fun onInterceptTouchEvent(event: MotionEvent): Boolean = follow(event)

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        follow(event)
        return true
    }

    private fun follow(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            finger = event.getPointerId(0)
            dragging = false
        }
        val index = event.findPointerIndex(finger)
        if (index < 0) return dragging
        val x = event.getX(index) + event.rawX - event.x
        val y = event.getY(index) + event.rawY - event.y
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { fromX = x; fromY = y }
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && hypot(x - fromX, y - fromY) > slop) {
                    dragging = true
                    // From here on, so that the panel does not jump to catch up.
                    fromX = x
                    fromY = y
                    onGrab()
                }
                if (dragging) onDrag((x - fromX).roundToInt(), (y - fromY).roundToInt())
            }
        }
        return dragging
    }
}
