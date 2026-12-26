package com.notebookplush.ui

import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Point
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import androidx.core.graphics.PathParser
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.notebookplush.R
import com.notebookplush.model.FormatEdit
import com.notebookplush.model.LineCommand
import com.notebookplush.model.MarkdownFormat
import com.notebookplush.model.editLines
import com.notebookplush.model.formatMarkdown
import com.notebookplush.model.popupTop
import com.notebookplush.model.SelectionPopupButton
import com.notebookplush.model.SettingDefaults
import com.notebookplush.model.TextCase
import com.notebookplush.model.changeTextCase
import com.notebookplush.model.selectWholeLines
import io.github.rosemoe.sora.event.SelectionChangeEvent
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.InsetCodeEditor
import io.github.rosemoe.sora.widget.component.EditorTextActionWindow
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme

/** Configurable formatting and text actions, with Sora's selection events and clipboard actions. */
internal class MarkdownActionWindow(private val codeEditor: CodeEditor) : EditorTextActionWindow(codeEditor) {
    private val formats: LinearLayout = view.findViewById(R.id.markdown_formats)
    private val textActions: LinearLayout = view.findViewById(R.id.text_actions)
    /** False while Sora's constructor runs, which already asks for the colors. */
    private var built = false
    /** The bars' color it was last drawn in; null when it is to be drawn anew. */
    private var tintedLike: Int? = null
    var markdown = false
    var json = false
    var selectionButtons: Set<SelectionPopupButton> = SettingDefaults.SelectionPopupButtons
    var markdownButtons: Set<MarkdownFormat> = SettingDefaults.MarkdownPopupButtons
    var onFindSelection: (String) -> Unit = {}
    var onCopyJsonPath: () -> Unit = {}

    private val nativeIds = mapOf(
        SelectionPopupButton.SelectAll to R.id.panel_btn_select_all,
        SelectionPopupButton.Cut to R.id.panel_btn_cut,
        SelectionPopupButton.Copy to R.id.panel_btn_copy,
        SelectionPopupButton.Paste to R.id.panel_btn_paste,
        SelectionPopupButton.StartSelection to R.id.panel_btn_long_select,
    )
    private val textButtons = SelectionPopupButton.entries.associateWith { action ->
        val button = nativeIds[action]?.let { view.findViewById<ImageButton>(it) }
            ?: newButton(action.label, action.popupIcon).apply { setOnClickListener { perform(action) } }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) button.tooltipText = button.contentDescription
        // The settings and popup use the same drawing, including the native clipboard actions.
        button.setImageDrawable(PopupDrawable(action.popupIcon, codeEditor.dpUnit))
        button
    }
    private val formatButtons = MarkdownFormat.entries.associateWith { format ->
        newButton(format.label, format.popupIcon).apply { setOnClickListener { codeEditor.applyMarkdownFormat(format) } }
    }

    init {
        followFinger()
        popup.animationStyle = R.style.SelectionPopupAnimation
        // It would show through the popup.
        popup.elevation = 0f
        dp(Edge).let { view.setPadding(it, it, it, it) }
        built = true
    }

    private fun dp(value: Int) = (value * codeEditor.dpUnit).toInt()

    private fun newButton(label: String, icon: PopupIcon) = ImageButton(codeEditor.context).apply {
        setImageDrawable(PopupDrawable(icon, codeEditor.dpUnit))
        contentDescription = label
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) tooltipText = label
    }

    private fun perform(action: SelectionPopupButton) {
        action.command?.let { codeEditor.applyLineCommand(it); return }
        val cursor = codeEditor.cursor
        when (action) {
            SelectionPopupButton.FindSelection -> if (cursor.isSelected) {
                val selected = codeEditor.text.subSequence(cursor.left, cursor.right).toString()
                dismiss()
                onFindSelection(selected)
            }
            SelectionPopupButton.SelectLines -> {
                val (start, end) = selectWholeLines(codeEditor.text.toString(), cursor.left, cursor.right)
                codeEditor.selectOffsets(start, end)
            }
            SelectionPopupButton.CopyJsonPath -> { onCopyJsonPath(); dismiss() }
            SelectionPopupButton.ChangeCase -> {
                val original = codeEditor.text.toString()
                val start = cursor.left
                val end = cursor.right
                dismiss()
                AlertDialog.Builder(codeEditor.context).setTitle(action.label)
                    .setItems(TextCase.entries.map { it.label }.toTypedArray()) { _, which ->
                        if (codeEditor.isEditable && codeEditor.text.toString() == original) {
                            changeTextCase(original, start, end, TextCase.entries[which])?.let { codeEditor.applyEdit(it) }
                        }
                    }.show()
            }
            else -> Unit // Clipboard actions keep Sora's listeners.
        }
    }

    /** Every chosen action in view, in rows of up to six: a panel that is dragged cannot be scrolled too. */
    private fun arrange(): Boolean {
        val cursor = codeEditor.cursor
        val editable = codeEditor.isEditable
        val selected = cursor.isSelected
        val shownText = textButtons.filter { (action, _) -> action in selectionButtons && when (action) {
            SelectionPopupButton.Copy -> selected
            SelectionPopupButton.Cut, SelectionPopupButton.ChangeCase -> selected && editable
            SelectionPopupButton.FindSelection -> selected
            SelectionPopupButton.Paste -> editable
            SelectionPopupButton.StartSelection -> !selected && editable
            SelectionPopupButton.CopyJsonPath -> json
            else -> action.command == null || editable
        } }.values.toList()
        val shownFormats = if (markdown && editable) formatButtons.filterKeys { it in markdownButtons }.values.toList() else emptyList()
        textButtons.getValue(SelectionPopupButton.Paste).isEnabled = codeEditor.hasClip()
        textButtons.getValue(SelectionPopupButton.MoveUp).isEnabled = cursor.leftLine > 0
        val lastLine = if (selected && cursor.rightColumn == 0) cursor.rightLine - 1 else cursor.rightLine
        textButtons.getValue(SelectionPopupButton.MoveDown).isEnabled = lastLine < codeEditor.text.lineCount - 1
        (textButtons.values + formatButtons.values).forEach { it.alpha = if (it.isEnabled) 1f else .35f }
        val covered = ViewCompat.getRootWindowInsets(codeEditor)?.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()) ?: Insets.NONE
        val cell = dp(ButtonWidth)
        val room = codeEditor.rootView.width - covered.left - covered.right - dp(8) - 2 * dp(Edge)
        val columns = minOf(6, room / cell, maxOf(shownText.size, shownFormats.size)).coerceAtLeast(1)
        val rowWidth = columns * cell
        // Returns how high the rows of the buttons are together.
        fun fill(group: LinearLayout, buttons: List<ImageButton>, rowHeight: Int): Int {
            group.removeAllViews()
            // Some native buttons start in the XML row; all later rows are built here.
            buttons.forEach { (it.parent as? ViewGroup)?.removeView(it) }
            buttons.chunked(columns).forEach { chunk ->
                val row = LinearLayout(codeEditor.context).apply { gravity = Gravity.CENTER_HORIZONTAL }
                chunk.forEach { button ->
                    button.visibility = View.VISIBLE
                    row.addView(button, LinearLayout.LayoutParams(cell, rowHeight))
                }
                group.addView(row, LinearLayout.LayoutParams(rowWidth, rowHeight))
            }
            group.visibility = if (buttons.isEmpty()) View.GONE else View.VISIBLE
            return group.childCount * rowHeight
        }
        // Detach hidden buttons too: Sora keeps references to them for its color updates.
        (textButtons.values + formatButtons.values).forEach { (it.parent as? ViewGroup)?.removeView(it) }
        val rows = fill(formats, shownFormats, dp(FormatHeight)) + fill(textActions, shownText, dp(ActionHeight))
        val gap = if (shownFormats.isNotEmpty() && shownText.isNotEmpty()) dp(Edge) else 0
        textActions.layoutParams = (textActions.layoutParams as LinearLayout.LayoutParams).apply { topMargin = gap }
        setSize(rowWidth + 2 * dp(Edge), rows + gap + 2 * dp(Edge))
        return rows > 0
    }

    /** Where the user has put the popup, in the editor's view. It stays there until something else is selected. */
    private var putAt: Point? = null

    private fun followFinger() {
        val panel = view as DraggablePanel
        val from = Point()
        val popup = IntArray(2)
        val editor = IntArray(2)
        panel.onGrab = {
            panel.getLocationOnScreen(popup)
            codeEditor.getLocationOnScreen(editor)
            from.set(popup[0] - editor[0], popup[1] - editor[1])
        }
        panel.onDrag = { dx, dy ->
            putAt = inWindow(from.x + dx, from.y + dy).also { setLocationAbsolutely(it.x, it.y) }
        }
    }

    /** The place nearest to [x] and [y] in the editor's view at which all of the popup can be seen in the app's window. */
    private fun inWindow(x: Int, y: Int): Point {
        val covered = ViewCompat.getRootWindowInsets(codeEditor)
            ?.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime())
            ?: Insets.NONE
        val editor = IntArray(2).also(codeEditor::getLocationInWindow)
        val window = codeEditor.rootView
        val left = covered.left - editor[0]
        val top = covered.top - editor[1]
        val right = window.width - covered.right - editor[0] - width
        val bottom = window.height - covered.bottom - editor[1] - height
        return Point(x.coerceIn(left, right.coerceAtLeast(left)), y.coerceIn(top, bottom.coerceAtLeast(top)))
    }

    override fun onSelectionChange(event: SelectionChangeEvent) {
        super.onSelectionChange(event)
        if (event.cause == SelectionChangeEvent.CAUSE_LONG_PRESS || event.cause == SelectionChangeEvent.CAUSE_MOUSE_INPUT) putAt = null
        // A format may take the selection away for a moment, while it replaces the text.
        else codeEditor.postInLifecycle { if (!codeEditor.cursor.isSelected) putAt = null }
    }

    override fun displayWindow() {
        val inset = codeEditor as? InsetCodeEditor
        // With a mouse it waits for the button to come up, instead of showing at every step of the drag.
        if (inset?.mouseDown == true) return
        if (tintedLike != barColor) tint()
        if (arrange()) show() else dismiss()
    }

    /**
     * Place the popup by the selected rows, including with a mouse or while the handles are out of
     * view. Prefer room beyond the whole selection, clear of the bars over the editor's edges.
     */
    override fun show() {
        val wanted = putAt ?: besideSelection()
        val place = inWindow(wanted.x, wanted.y)
        setLocationAbsolutely(place.x, place.y)
        super.show()
    }

    private fun besideSelection(): Point {
        val inset = codeEditor as? InsetCodeEditor
        val cursor = codeEditor.cursor
        val row = codeEditor.rowHeight
        // Words out of view, such as one held in the preview, are still being scrolled to. It goes beside the place where they come to rest.
        val scroller = codeEditor.scroller
        val scrollX = if (scroller.isFinished) codeEditor.offsetX else scroller.finalX
        val scrollY = if (scroller.isFinished) codeEditor.offsetY else scroller.finalY
        fun rowBottom(line: Int, column: Int) = codeEditor.layout.getCharLayoutOffset(line, column)[0].toInt() - scrollY
        val handle = if (inset?.usedByMouse == true) 0 else dp(if (cursor.isSelected) SelectionHandle else CaretHandle)
        val top = popupTop(
            rowsTop = rowBottom(cursor.leftLine, cursor.leftColumn) - row, rowsBottom = rowBottom(cursor.rightLine, cursor.rightColumn),
            height = height, viewTop = inset?.obscuredTop ?: 0, viewBottom = codeEditor.height - (inset?.obscuredBottom ?: 0),
            gapAbove = row / 2, gapBelow = row / 2 + handle,
        )
        val middle = (codeEditor.getOffset(cursor.leftLine, cursor.leftColumn) + codeEditor.getOffset(cursor.rightLine, cursor.rightColumn)) / 2f +
            codeEditor.offsetX - scrollX
        return Point((middle - width / 2f).toInt(), top)
    }

    override fun applyColorScheme() {
        if (!built) return super.applyColorScheme()
        // A new theme comes here once for each of its colors. The popup takes them all together, when it shows.
        tintedLike = null
        if (isShowing) codeEditor.postInLifecycle { if (tintedLike != barColor) tint() }
    }

    /** The toolbar's color, as translucent as the bars are set to be. */
    private val barColor: Int
        get() = (codeEditor as? InsetCodeEditor)?.barColor ?: codeEditor.colorScheme.getColor(EditorColorScheme.TEXT_ACTION_WINDOW_BACKGROUND)

    /**
     * A rounded card that looks like the toolbar, the text showing through as it does there. The formats are on
     * a lighter part of it, in the selection handles' color, which follows the color chosen in Settings.
     */
    private fun tint() {
        val scheme = codeEditor.colorScheme
        val accent = scheme.getColor(EditorColorScheme.SELECTION_HANDLE).let {
            if (scheme.isDark) ColorUtils.blendARGB(it, Color.WHITE, .5f) else ColorUtils.blendARGB(it, Color.BLACK, .15f)
        }
        view.background = rounded(CardCorner, barColor).apply {
            setStroke(dp(1).coerceAtLeast(1), ColorUtils.setAlphaComponent(accent, 0x50))
        }
        formats.background = rounded(CardCorner - Edge, if (scheme.isDark) ColorUtils.setAlphaComponent(accent, 0x3A) else 0x8CFFFDF8.toInt())
        val plain = scheme.getColor(EditorColorScheme.TEXT_ACTION_WINDOW_ICON_COLOR)
        textButtons.values.forEach { dress(it, plain, accent) }
        formatButtons.values.forEach { dress(it, accent, accent) }
        tintedLike = barColor
    }

    private fun rounded(corner: Int, color: Int) = GradientDrawable().apply {
        cornerRadius = corner * codeEditor.dpUnit
        setColor(color)
    }

    /** The [button]'s icon in [color], and a rounded patch of the [accent] where it is pressed. */
    private fun dress(button: ImageButton, color: Int, accent: Int) {
        button.colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_ATOP)
        button.background = RippleDrawable(ColorStateList.valueOf(ColorUtils.setAlphaComponent(accent, 0x48)), null, rounded(8, Color.WHITE)).apply {
            dp(2).let { setLayerInset(0, it, it, it, it) }
        }
        button.setPadding(0, 0, 0, 0)
    }

    private companion object {
        /** The measures of the popup, in dp. Six buttons in a row make it 224 wide. */
        const val ButtonWidth = 36
        const val FormatHeight = 34
        const val ActionHeight = 38
        /** Around the buttons, and between the formats and the text actions. */
        const val Edge = 4
        const val CardCorner = 14

        /** How far Sora's handles hang below their row, in dp. */
        const val SelectionHandle = 22
        const val CaretHandle = 30
    }
}

/** Native version of the shared vector used in Settings. */
private class PopupDrawable(icon: PopupIcon, density: Float) : Drawable() {
    private val path = PathParser.createPathFromPathData(icon.pathData)
    private val size = (20 * density).toInt()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 1.8f
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    override fun draw(canvas: Canvas) {
        val saved = canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        canvas.scale(bounds.width() / 24f, bounds.height() / 24f)
        canvas.drawPath(path, paint)
        canvas.restoreToCount(saved)
    }
    override fun setAlpha(alpha: Int) { paint.alpha = alpha; invalidateSelf() }
    override fun setColorFilter(filter: ColorFilter?) { paint.colorFilter = filter; invalidateSelf() }
    @Suppress("OVERRIDE_DEPRECATION")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
    override fun getIntrinsicWidth() = size
    override fun getIntrinsicHeight() = size
}

/**
 * [format] on the editor's selection as one replacement, so one undo takes it back, with the
 * selection put where the format leaves it.
 */
internal fun CodeEditor.applyMarkdownFormat(format: MarkdownFormat) {
    if (isEditable) applyEdit(formatMarkdown(text.toString(), cursor.left, cursor.right, format))
}

/** [command] on the lines of the editor's caret or selection. */
internal fun CodeEditor.applyLineCommand(command: LineCommand) {
    if (!isEditable) return
    val edit = editLines(text.toString(), cursor.left, cursor.right, command, tabWidth) ?: return
    applyEdit(edit)
}

/** Each popup edit is a separate undo step, including repeated formatting and case changes. */
internal fun CodeEditor.applyEdit(edit: FormatEdit) {
    val content = text
    content.beginBatchEdit()
    try {
        if (edit.replacement.isNotEmpty()) content.replace(edit.start, edit.end, edit.replacement)
        else if (edit.start != edit.end) content.delete(edit.start, edit.end)
        selectOffsets(edit.selectionStart, edit.selectionEnd)
    } finally { content.endBatchEdit() }
}

private fun CodeEditor.selectOffsets(start: Int, end: Int) {
    val from = text.indexer.getCharPosition(start)
    if (start == end) setSelection(from.line, from.column)
    else text.indexer.getCharPosition(end).let { setSelectionRegion(from.line, from.column, it.line, it.column) }
}
