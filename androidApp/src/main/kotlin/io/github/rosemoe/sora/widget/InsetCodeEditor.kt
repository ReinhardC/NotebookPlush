package io.github.rosemoe.sora.widget

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.InputDevice
import android.view.MotionEvent
import android.view.PointerIcon
import com.notebookplush.model.DocumentEnd
import com.notebookplush.model.SourcePane
import com.notebookplush.model.scrollbarMarks
import io.github.rosemoe.sora.graphics.TextRowParams
import io.github.rosemoe.sora.lang.styling.Spans
import io.github.rosemoe.sora.util.IntPair
import io.github.rosemoe.sora.widget.component.Magnifier
import io.github.rosemoe.sora.widget.layout.Layout
import io.github.rosemoe.sora.widget.component.EditorTextActionWindow
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Scrollable document margins for Sora 0.24.6, whose renderer ignores View padding.
 * This package grants access to its layout field; document text and row indexes stay unchanged.
 */
internal class InsetCodeEditor(context: Context) : CodeEditor(context) {
    val documentInset: Int get() = (88f * dpUnit).roundToInt()
    internal var drawingNativeRows = false
    /** Heights of the translucent bars drawn over the editor; positions under them count as hidden. */
    var obscuredTop = 0
    var obscuredBottom = 0

    override fun getNonPrintablePaintingFlags(): Int = super.getNonPrintablePaintingFlags().let {
        if (drawingNativeRows) it and WhitespaceMarkers.inv() else it
    }

    /** Asked first on every paste: takes the clipboard when it holds a picture for this document, and says so. */
    var pastePicture: (() -> Boolean)? = null

    override fun pasteText() {
        if (pastePicture?.invoke() != true) super.pasteText()
    }

    /**
     * The mouse pointer over the editor: Sora's, a text caret over text, except in the strips
     * the bars cover. There the editor has no say, and whatever lies over it decides: the plain
     * arrow over a tab or a tool, the caret again over a search field.
     */
    override fun onResolvePointerIcon(event: MotionEvent, pointerIndex: Int): PointerIcon? {
        val y = event.getY(pointerIndex)
        return if (y < obscuredTop || y >= height - obscuredBottom) null else super.onResolvePointerIcon(event, pointerIndex)
    }

    private val glass = EdgeMagnifier(this)

    /** Whether the magnifier marks the spot the caret is taken from; it takes Android 10. */
    var aimPoint: Boolean by glass::aimPoint

    init {
        // Equal explicit margins replace Sora's default extra half-screen below the last line.
        setVerticalExtraSpaceFactor(0f)
        replaceComponent(Magnifier::class.java, glass)
        // The box with a line number beside a held scrollbar. The numbers are at the left already, and
        // Sora 0.24.6 draws the scrollbar's handle where it has put the box, instead of on the scrollbar.
        setDisplayLnPanel(false)
    }

    // Relay: the finger driving a selection drag, and the offset from it to the single-pointer
    // drag Sora sees (zero until a handoff). relayX/Y track that drag's position throughout.
    private var relayDriver = MotionEvent.INVALID_POINTER_ID
    private var relayDx = 0f
    private var relayDy = 0f
    private var relayX = 0f
    private var relayY = 0f

    // The finger that landed on the magnifier glass and drags it, and where it last was.
    private var glassFinger = MotionEvent.INVALID_POINTER_ID
    private var glassX = 0f
    private var glassY = 0f
    /** The driving finger lifted with only the glass finger left: the rest of the gesture is dropped. */
    private var dragEnded = false

    /** Whether a mouse button is down on the editor: a selection may still be growing. */
    var mouseDown = false
        private set

    /**
     * Sora's mouse path asks its touch path whether a press landed on a scrollbar, and the touch
     * path also takes hold of a selection handle under the press. The mouse path never lets it go
     * again, and a held handle shows the grabbing hand and keeps the selection popup away, so it
     * is let go here. Handles are not drawn for the mouse; the press hits where one was last.
     *
     * The popup waits for the button to come up, then shows beside the selection.
     */
    private fun onMouse(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> mouseDown = true
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> mouseDown = false
        }
        val handled = super.onTouchEvent(event)
        eventHandler.selHandleType = -1
        if (event.actionMasked == MotionEvent.ACTION_UP) postInLifecycle {
            val popup = getComponent(EditorTextActionWindow::class.java)
            if (cursor.isSelected && popup.isEnabled) popup.displayWindow()
        }
        return handled
    }

    /**
     * Lets a selection drag pass from finger to finger: a held selection or cursor handle, or the
     * drag-select that follows a long press. A second finger landing mid-drag changes nothing;
     * when the driving finger lifts, the drag carries on from the second at the same distance,
     * so the caret stays put and then follows that finger's moves. It reaches column 0 without
     * a finger at the screen edge, and gets fingers off the text.
     *
     * A second finger that lands on the magnifier glass drags the glass instead, and is never
     * handed the selection: a finger moving the glass must not move the caret as well. If the
     * driving finger lifts while it is the only other finger down, the drag ends there, as it
     * does for one finger.
     *
     * Sora reads only the first pointer and ignores pointer up/down, so on its own a handle
     * jumped to the other finger, and a long-press drag turned into pinch zoom and then a
     * scroll. Here Sora is fed one continuous single-pointer drag instead, so its zoom and
     * scroll detectors never see the second finger. Everything else passes through as is.
     */
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.isFromSource(InputDevice.SOURCE_MOUSE)) return onMouse(event)
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            relayDriver = event.getPointerId(0)
            relayDx = 0f
            relayDy = 0f
            glassFinger = MotionEvent.INVALID_POINTER_ID
            dragEnded = false
            glass.resetGlass()
        }
        if (dragEnded) return true
        val index = event.findPointerIndex(relayDriver)
        if (index >= 0) {
            relayX = event.getX(index) + relayDx
            relayY = event.getY(index) + relayDy
        }
        // Drag-select starts mid-gesture, at the long press, so the position is tracked above regardless.
        if (!pane.selecting || event.actionMasked == MotionEvent.ACTION_DOWN) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_POINTER_DOWN -> {
                val landed = event.actionIndex
                if (glassFinger == MotionEvent.INVALID_POINTER_ID &&
                    glass.glassBounds()?.contains(event.getX(landed), event.getY(landed)) == true) {
                    glassFinger = event.getPointerId(landed)
                    glassX = event.getX(landed)
                    glassY = event.getY(landed)
                }
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                val lifted = event.getPointerId(event.actionIndex)
                if (lifted == glassFinger) {
                    glassFinger = MotionEvent.INVALID_POINTER_ID
                } else if (lifted == relayDriver) {
                    val next = (0 until event.pointerCount).firstOrNull {
                        it != event.actionIndex && event.getPointerId(it) != glassFinger
                    }
                    if (next == null) {
                        dragEnded = true
                        return relay(event, MotionEvent.ACTION_UP)
                    }
                    relayDriver = event.getPointerId(next)
                    relayDx = relayX - event.getX(next)
                    relayDy = relayY - event.getY(next)
                }
                return true
            }
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                // One finger that never handed off: Sora's own event, untouched.
                if (event.pointerCount == 1 && index == 0 && relayDx == 0f && relayDy == 0f) return super.onTouchEvent(event)
                val onGlass = event.findPointerIndex(glassFinger)
                if (onGlass >= 0 && event.actionMasked == MotionEvent.ACTION_MOVE) {
                    glass.moveGlass(event.getX(onGlass) - glassX, event.getY(onGlass) - glassY)
                    glassX = event.getX(onGlass)
                    glassY = event.getY(onGlass)
                }
                if (index < 0 && event.actionMasked == MotionEvent.ACTION_MOVE) return true
                return relay(event, event.actionMasked)
            }
        }
        return super.onTouchEvent(event)
    }

    /** Gives Sora the drag as the single-pointer event it understands, at the relayed position. */
    private fun relay(event: MotionEvent, action: Int): Boolean {
        val single = MotionEvent.obtain(event.downTime, event.eventTime, action, relayX, relayY, event.metaState)
        single.source = event.source
        try { return super.onTouchEvent(single) } finally { single.recycle() }
    }

    /** Set while the view takes a new size, which with word wrap on makes Sora wrap the text again. */
    private var resizing = false

    override fun onSizeChanged(w: Int, h: Int, oldWidth: Int, oldHeight: Int) {
        resizing = true
        try { super.onSizeChanged(w, h, oldWidth, oldHeight) } finally { resizing = false }
    }

    /**
     * Sora wraps in the background and, for a new width, drops the old rows first: until the new
     * ones arrive every line is drawn unwrapped, which flickered at each step of a drag on the
     * preview divider. For a resize the old rows stay until the new ones replace them.
     */
    override fun createLayout(clearWordwrapCache: Boolean) {
        (layout as? InsetLayout)?.let { layout = it.content }
        super.createLayout(clearWordwrapCache && !resizing)
        layout = InsetLayout(layout, documentInset)
    }

    override fun setTabWidth(width: Int) {
        if (width == tabWidth) return
        super.setTabWidth(width)
        // Sora 0.24.6 invalidates painting but leaves measured widths and wrap rows cached.
        if (layout != null) createLayout(true)
    }

    override fun setLayoutBusy(busy: Boolean) {
        val insetLayout = layout as? InsetLayout
        if (!busy && isWordwrap && insetLayout != null && eventHandler.positionNotApplied) {
            // Sora casts to WordwrapLayout when restoring the pinch-zoom focal point.
            val focus = eventHandler.focusY
            layout = insetLayout.content
            eventHandler.focusY = focus - documentInset
            try {
                super.setLayoutBusy(false)
            } finally {
                eventHandler.focusY = focus
                if (layout === insetLayout.content) layout = insetLayout
            }
        } else {
            super.setLayoutBusy(busy)
        }
    }

    override fun getRowTop(row: Int) = super.getRowTop(row) + documentInset
    override fun getRowBottom(row: Int) = super.getRowBottom(row) + documentInset
    override fun getFirstVisibleRow() = ((offsetY - documentInset) / rowHeight).coerceAtLeast(0)
    override fun getLastVisibleRow() = ((offsetY + height - documentInset) / rowHeight)
        .coerceIn(0, layout.rowCount - 1)

    override fun onCreateRenderer(): EditorRenderer = InsetRenderer(this)

    /** This editor beside a preview that scrolls with it. */
    val pane = object : SourcePane {
        override val selecting get() = eventHandler.touchedHandleType != -1 || eventHandler.isDragSelecting
        override val coasting get() = !scroller.isFinished
        override val scroll get() = offsetY
        override val scrollMax get() = scrollMaxY
        override val clearTop get() = obscuredTop
        override val clearBottom get() = (height - obscuredBottom).coerceAtLeast(obscuredTop)

        override fun lineAt(place: Float): Int {
            val row = ((place - documentInset) / rowHeight).toInt()
            return layout.getRowAt(row.coerceIn(0, (layout.rowCount - 1).coerceAtLeast(0))).lineIndex
        }

        override fun lineTop(line: Int): Float =
            if (line >= text.lineCount) (layout.layoutHeight - documentInset).toFloat()
            else layout.getCharLayoutOffset(line, 0)[0] - rowHeight

        override fun scrollBy(distance: Int) = eventHandler.scrollBy(0f, distance.toFloat())

        override fun fling(velocity: Float) {
            // As Sora flings, but only up or down, and to rest at the ends without overshooting.
            val motion = scroller
            motion.forceFinished(true)
            motion.fling(offsetX, offsetY, 0, velocity.roundToInt(), offsetX, offsetX, 0, scrollMaxY, 0, 0)
            postInvalidateOnAnimation()
        }

        override fun goTo(end: DocumentEnd) {
            val target = if (end == DocumentEnd.Top) 0 else scrollMaxY.coerceAtLeast(0)
            val motion = scroller
            motion.forceFinished(true)
            motion.startScroll(offsetX, offsetY, 0, target - offsetY)
            postInvalidateOnAnimation()
        }
    }

    /**
     * Sora scrolls a position into the full view height, but the file bar and toolbar cover
     * its edges. Nudge the scroll so the row (plus one row of breathing room) clears them.
     */
    override fun ensurePositionVisible(line: Int, column: Int, noAnimation: Boolean) {
        super.ensurePositionVisible(line, column, noAnimation)
        if (layout == null || (obscuredTop == 0 && obscuredBottom == 0)) return
        val motion = scroller
        val currentX = if (motion.isFinished) offsetX else motion.finalX
        val currentY = if (motion.isFinished) offsetY else motion.finalY
        val rowBottom = layout.getCharLayoutOffset(line, column)[0].toInt()
        val rowTop = rowBottom - rowHeight
        var targetY = currentY
        if (rowBottom + rowHeight > currentY + height - obscuredBottom) {
            targetY = rowBottom + rowHeight - height + obscuredBottom
        } else if (rowTop - rowHeight < currentY + obscuredTop) {
            targetY = rowTop - rowHeight - obscuredTop
        }
        targetY = targetY.coerceIn(0, scrollMaxY.coerceAtLeast(0))
        if (targetY == currentY) return
        motion.forceFinished(true)
        if (noAnimation) {
            motion.startScroll(offsetX, offsetY, currentX - offsetX, targetY - offsetY, 0)
            motion.abortAnimation()
        } else {
            motion.startScroll(offsetX, offsetY, currentX - offsetX, targetY - offsetY)
        }
        invalidate()
    }
}

private val WhitespaceMarkers = CodeEditor.FLAG_DRAW_WHITESPACE_LEADING or CodeEditor.FLAG_DRAW_WHITESPACE_INNER or
    CodeEditor.FLAG_DRAW_WHITESPACE_TRAILING or CodeEditor.FLAG_DRAW_WHITESPACE_FOR_EMPTY_LINE

private class InsetLayout(val content: Layout, private val inset: Int) : Layout by content {
    override fun getLayoutHeight() = content.layoutHeight + inset * 2
    override fun getVisualPositionForLayoutOffset(x: Float, y: Float) =
        content.getVisualPositionForLayoutOffset(x, y - inset)
    override fun getCharPositionForLayoutOffset(x: Float, y: Float) =
        content.getCharPositionForLayoutOffset(x, y - inset)
    // Sora's character offsets already use the editor's inset-aware getRowBottom().
}

private class InsetRenderer(private val insetEditor: InsetCodeEditor) : EditorRenderer(insetEditor) {
    private val whitespacePaint = Paint(Paint.ANTI_ALIAS_FLAG)

    override fun drawView(canvas: Canvas) {
        val whitespace = insetEditor.nonPrintablePaintingFlags and WhitespaceMarkers != 0
        // Sora's private whitespace painter adds row-zero's top twice with document margins.
        // Keep its text/line-ending rendering, then paint visible spaces and tabs in row coordinates.
        insetEditor.drawingNativeRows = whitespace
        try { super.drawView(canvas) } finally { insetEditor.drawingNativeRows = false }
        if (whitespace && insetEditor.isEditable()) drawWhitespace(canvas)
    }

    private val markPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private var marks = emptyList<Float>()
    /** What [marks] were worked out from. There can be thousands of matches, too many to place in every frame. */
    private var marksOf = emptyList<Any>()

    override fun drawScrollBarVertical(canvas: Canvas) {
        super.drawScrollBarVertical(canvas)
        if (insetEditor.eventHandler.holdVerticalScrollBar()) drawSearchMarks(canvas, getVerticalScrollBarRect())
    }

    /** Marks where the search has found something, from the scrollbar's [handle] far enough to the left to show beside the finger on it. */
    private fun drawSearchMarks(canvas: Canvas, handle: RectF) {
        val editor = insetEditor
        val thickness = editor.dpUnit * 2
        val right = handle.left - thickness
        val left = editor.width - min(editor.dpUnit * 140, editor.width * .45f)
        markPaint.color = editor.colorScheme.getColor(EditorColorScheme.SCROLL_BAR_THUMB_PRESSED)
        markPaint.alpha = 0xC0
        markPaint.strokeWidth = thickness
        for (y in searchMarks(handle.height(), thickness)) canvas.drawLine(left, y, right, y, markPaint)
    }

    private fun searchMarks(handle: Float, thickness: Float): List<Float> {
        val editor = insetEditor
        val searcher = editor.searcher
        val found = (if (searcher.hasQuery() && searcher.isResultValid()) searcher.lastResults else null) ?: return emptyList()
        val layout = editor.layout ?: return emptyList()
        val of = listOf<Any>(found, layout.layoutHeight, editor.rowHeight, editor.width, editor.height,
            editor.obscuredTop, editor.obscuredBottom)
        if (of != marksOf) {
            val length = editor.text.length
            val places = (0 until found.size()).asSequence().map { IntPair.getFirst(found.get(it)) }.filter { it <= length }
                .map { editor.getRowTop(layout.getRowIndexForPosition(it)) + editor.rowHeight / 2f }
            marks = scrollbarMarks(places, editor.height, editor.scrollMaxY, handle, editor.obscuredTop + thickness * 2,
                editor.height - editor.obscuredBottom - thickness * 2, gap = thickness * 1.5f)
            marksOf = of
        }
        return marks
    }

    private fun drawWhitespace(canvas: Canvas) {
        val editor = insetEditor
        whitespacePaint.color = editor.colorScheme.getColor(EditorColorScheme.NON_PRINTABLE_CHAR)
        whitespacePaint.strokeWidth = editor.dpUnit * .7f
        val saved = canvas.save()
        try {
            canvas.clipRect(editor.measureTextRegionOffset(), 0f, editor.width.toFloat(), editor.height.toFloat())
            for (rowIndex in editor.firstVisibleRow..editor.lastVisibleRow) {
                val row = editor.layout.getRowAt(rowIndex)
                val textRow = createTextRow(rowIndex)
                val origin = editor.measureTextRegionOffset() - editor.offsetX + row.renderTranslateX
                val centerY = editor.getRowTopOfText(rowIndex) - editor.offsetY + editor.rowHeightOfText / 2f
                textRow.iterateDrawTextRegions(row.startColumn, row.endColumn, canvas,
                    max(0f, -origin), editor.width - origin, false) {
                    _, chars, index, count, contextIndex, contextCount, rtl, horizontalOffset, width, _, _ ->
                    for (column in index until index + count) {
                        val character = chars[column]
                        if (character == ' ' || character == '\t') {
                            val advance = textRow.measureAdvanceInRun(column, index, column,
                                contextIndex, contextIndex + contextCount, rtl)
                            val start = origin + horizontalOffset + if (rtl) width - advance else advance
                            val size = paintGeneral.spaceWidth * if (character == '\t') editor.tabWidth else 1
                            val end = start + if (rtl) -size else size
                            if (character == ' ') canvas.drawCircle((start + end) / 2, centerY, editor.dpUnit * .7f, whitespacePaint)
                            else {
                                val left = min(start, end) + editor.dpUnit
                                val right = max(start, end) - editor.dpUnit
                                canvas.drawLine(left, centerY, right, centerY, whitespacePaint)
                                val tip = if (rtl) left else right
                                val tail = tip + if (rtl) editor.dpUnit * 2 else -editor.dpUnit * 2
                                canvas.drawLine(tail, centerY - editor.dpUnit * 1.5f, tip, centerY, whitespacePaint)
                                canvas.drawLine(tail, centerY + editor.dpUnit * 1.5f, tip, centerY, whitespacePaint)
                            }
                        }
                    }
                }
            }
        } finally { canvas.restoreToCount(saved) }
    }

    override fun drawMiniGraph(canvas: Canvas, offset: Float, row: Int, graph: Drawable?) {
        if (row != -1) { super.drawMiniGraph(canvas, offset, row, graph); return }
        // Wrapped line-end markers are drawn inside a canvas already translated to the row.
        val saved = canvas.save()
        try {
            canvas.translate(0f, -insetEditor.documentInset.toFloat())
            super.drawMiniGraph(canvas, offset, row, graph)
        } finally { canvas.restoreToCount(saved) }
    }

    override fun createTextRowParams(): TextRowParams {
        val local = super.createTextRowParams()
        val inset = insetEditor.documentInset
        // Glyph/cache geometry is relative to its row, rather than to the document origin.
        return local.copy(textTop = local.textTop - inset, textBottom = local.textBottom - inset,
            rowTop = local.rowTop - inset, rowBottom = local.rowBottom - inset)
    }

    override fun drawSingleTextLine(canvas: Canvas?, line: Int, offsetX: Float, offsetY: Float,
        spans: Spans.Reader?, visibleOnly: Boolean): Float {
        if (canvas == null) return super.drawSingleTextLine(null, line, offsetX, offsetY, spans, visibleOnly)
        val saved = canvas.save()
        try {
            canvas.translate(0f, -insetEditor.documentInset.toFloat())
            return super.drawSingleTextLine(canvas, line, offsetX, offsetY, spans, visibleOnly)
        } finally { canvas.restoreToCount(saved) }
    }
}
