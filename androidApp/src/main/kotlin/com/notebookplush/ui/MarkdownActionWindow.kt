package com.notebookplush.ui

import android.graphics.Point
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Typeface
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StrikethroughSpan
import android.text.style.UnderlineSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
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
import io.github.rosemoe.sora.event.SelectionChangeEvent
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.InsetCodeEditor
import io.github.rosemoe.sora.widget.component.EditorTextActionWindow
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme

/**
 * Sora's selection popup with two rows of Markdown formatting above its own buttons, shown
 * while [markdown] is set: the inline formats over the block ones, all of them in view at once.
 * The rows are declared empty in the app's override of Sora's text_compose_panel layout.
 *
 * A formatting button leaves the popup up and the words selected, so one format can follow
 * another; Sora's own buttons close it as they always did.
 *
 * To the right of Sora's buttons are two for whole lines. They are for fingers: whoever selects with
 * a mouse has the keyboard for them.
 *
 * The popup keeps clear of the selection where there is room, and can be dragged where there is not.
 */
internal class MarkdownActionWindow(private val codeEditor: CodeEditor) : EditorTextActionWindow(codeEditor) {
    private val formats: View = view.findViewById(R.id.markdown_formats)
    private val divider: View = view.findViewById(R.id.markdown_formats_divider)
    private val buttons = mutableListOf<View>()
    private val lineButtons = mapOf(LineCommand.Duplicate to R.id.panel_btn_duplicate_line, LineCommand.Delete to R.id.panel_btn_delete_line)
        .map { (command, id) -> view.findViewById<View>(id).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) tooltipText = contentDescription
            setOnClickListener { codeEditor.applyLineCommand(command) }
        } }
    /** False while Sora's constructor runs, which calls [applyColorScheme] before the fields above are set. */
    private var built = false

    /** Whether the tab is a Markdown file, which is what the formatting rows are for. */
    var markdown: Boolean = false
        set(value) {
            field = value
            formats.visibility = if (value) View.VISIBLE else View.GONE
            // Sora keeps whatever height it was last given, and takes the width from the layout.
            setSize(width, dp(if (value) StandardHeight + FormatsHeight else StandardHeight))
        }

    init {
        fill(view.findViewById(R.id.markdown_inline_formats), MarkdownFormat.entries.filter { it.inline })
        fill(view.findViewById(R.id.markdown_block_formats), MarkdownFormat.entries.filterNot { it.inline })
        buttons += lineButtons
        followFinger()
        built = true
        tint()
    }

    private fun dp(value: Int) = (value * codeEditor.dpUnit).toInt()

    private fun fill(row: LinearLayout, formats: List<MarkdownFormat>) {
        val ripple = TypedValue().also { codeEditor.context.theme.resolveAttribute(android.R.attr.selectableItemBackground, it, true) }
        for (format in formats) {
            val button = format.icon?.let { icon ->
                ImageView(codeEditor.context).apply { setImageResource(icon); scaleType = ImageView.ScaleType.CENTER }
            } ?: TextView(codeEditor.context).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
                format.write(this)
            }
            button.contentDescription = format.label
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) button.tooltipText = format.label
            button.setBackgroundResource(ripple.resourceId)
            button.isClickable = true
            button.setOnClickListener { codeEditor.applyMarkdownFormat(format) }
            row.addView(button, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
            buttons += button
        }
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
        val forLines = codeEditor.isEditable && inset?.usedByMouse != true
        lineButtons.forEach { it.visibility = if (forLines) View.VISIBLE else View.GONE }
        super.displayWindow()
    }

    /**
     * Sora has placed the popup by the selection handles, which are not drawn for a mouse, nor out of
     * view. And with no room above the first row it went right below that row, over the rest of the
     * selection. So here it is placed again, by the rows and clear of the bars over the editor's edges.
     */
    override fun show() {
        val place = putAt?.let { inWindow(it.x, it.y) } ?: besideSelection()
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
        super.applyColorScheme()
        if (built) tint()
    }

    private fun tint() {
        val color = codeEditor.colorScheme.getColor(EditorColorScheme.TEXT_ACTION_WINDOW_ICON_COLOR)
        for (button in buttons) when (button) {
            is TextView -> button.setTextColor(color)
            is ImageView -> button.colorFilter = PorterDuffColorFilter(color, PorterDuff.Mode.SRC_ATOP)
        }
        divider.setBackgroundColor(color and 0x00FFFFFF or 0x33000000)
    }

    private companion object {
        /** Sora's own row, and the two rows of formats with their divider, in dp. */
        const val StandardHeight = 48
        const val FormatsHeight = 34 + 34 + 1

        /** How far Sora's handles hang below their row, in dp. */
        const val SelectionHandle = 22
        const val CaretHandle = 30
    }
}

private val MarkdownFormat.inline: Boolean
    get() = when (this) {
        MarkdownFormat.Bold, MarkdownFormat.Italic, MarkdownFormat.Underline, MarkdownFormat.Strikethrough,
        MarkdownFormat.Code, MarkdownFormat.Link -> true
        else -> false
    }

/** The formats without a letter to stand for them. */
private val MarkdownFormat.icon: Int?
    get() = when (this) {
        MarkdownFormat.Link -> R.drawable.ic_markdown_link
        MarkdownFormat.BulletList -> R.drawable.ic_markdown_bullets
        MarkdownFormat.NumberedList -> R.drawable.ic_markdown_numbers
        MarkdownFormat.TaskList -> R.drawable.ic_markdown_task
        MarkdownFormat.Quote -> R.drawable.ic_markdown_quote
        else -> null
    }

/** A format's letter, set as the format sets text. */
private fun MarkdownFormat.write(button: TextView) {
    button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
    when (this) {
        MarkdownFormat.Bold -> { button.text = "B"; button.typeface = Typeface.DEFAULT_BOLD }
        MarkdownFormat.Italic -> { button.text = "I"; button.typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC) }
        MarkdownFormat.Underline -> button.text = SpannableString("U").apply { setSpan(UnderlineSpan(), 0, 1, Spanned.SPAN_INCLUSIVE_EXCLUSIVE) }
        MarkdownFormat.Strikethrough -> button.text = SpannableString("S").apply { setSpan(StrikethroughSpan(), 0, 1, Spanned.SPAN_INCLUSIVE_EXCLUSIVE) }
        MarkdownFormat.Code -> { button.text = "<>"; button.typeface = Typeface.MONOSPACE; button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f) }
        MarkdownFormat.Heading1 -> heading(button, "H1")
        MarkdownFormat.Heading2 -> heading(button, "H2")
        MarkdownFormat.Heading3 -> heading(button, "H3")
        else -> Unit
    }
}

private fun heading(button: TextView, text: String) {
    button.text = text
    button.typeface = Typeface.DEFAULT_BOLD
    button.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
}

/**
 * [format] on the editor's selection as one replacement, so one undo takes it back, with the
 * selection put where the format leaves it.
 */
internal fun CodeEditor.applyMarkdownFormat(format: MarkdownFormat) {
    if (isEditable) make(formatMarkdown(text.toString(), cursor.left, cursor.right, format))
}

/** [command] on the lines of the editor's caret or selection. */
internal fun CodeEditor.applyLineCommand(command: LineCommand) {
    if (!isEditable) return
    val edit = editLines(text.toString(), cursor.left, cursor.right, command) ?: return
    // Of edits that meet and soon follow each other Sora makes one undo, unless they are batches.
    text.beginBatchEdit()
    try { make(edit) } finally { text.endBatchEdit() }
}

private fun CodeEditor.make(edit: FormatEdit) {
    val content = text
    if (edit.replacement.isNotEmpty()) content.replace(edit.start, edit.end, edit.replacement)
    else if (edit.start != edit.end) content.delete(edit.start, edit.end)
    val from = content.indexer.getCharPosition(edit.selectionStart)
    if (edit.selectionStart == edit.selectionEnd) setSelection(from.line, from.column)
    else content.indexer.getCharPosition(edit.selectionEnd).let { setSelectionRegion(from.line, from.column, it.line, it.column) }
}
