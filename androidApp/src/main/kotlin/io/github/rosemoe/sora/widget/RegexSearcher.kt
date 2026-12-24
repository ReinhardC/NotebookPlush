package io.github.rosemoe.sora.widget

import com.notebookplush.RegexSearch
import com.notebookplush.model.textChange
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.event.PublishSearchResultEvent

/**
 * Searches the [editor] by regular expression and gives Sora's searcher the results, which marks them and steps
 * through them as if they were its own. Sora 0.24.6 could search by itself, but an expression that is too
 * much for the text would end the app, one that matches nothing at all would do so at every letter, and
 * a match that depends on what is around it would not be replaced.
 */
internal class RegexSearcher(private val editor: CodeEditor) {
    private var search: RegexSearch? = null

    /** Whether the text is still being searched. An expression can take very long, and cannot be stopped in the middle of a match. */
    var running = false
        private set

    /** Whether the text was too much for the expression. */
    var failed = false
        private set

    init {
        // Sora asked for these events first, so its own search for the new text has begun, and run() ends it.
        editor.subscribeAlways(ContentChangeEvent::class.java) { if (search != null) run() }
    }

    /** Searches for [search] from now on, after every edit too, until [leave]. */
    fun start(search: RegexSearch) {
        this.search = search
        editor.searcher.currentPattern = search.pattern
        // What Sora begins after an edit is a search for these very letters: short, and safe with any expression.
        editor.searcher.searchOptions = EditorSearcher.SearchOptions(EditorSearcher.SearchOptions.TYPE_NORMAL, false)
        run()
        editor.postInvalidate()
    }

    /** Leaves the searcher to Sora, which is to search for something else or to stop. */
    fun leave() {
        search = null
        running = false
        failed = false
    }

    private fun run() {
        val search = search ?: return
        val searcher = editor.searcher
        searcher.currentThread?.interrupt()
        searcher.lastResults = null
        running = true
        failed = false
        val text = editor.text.toString()
        val thread = Thread({
            val current = Thread.currentThread()
            val found = search.findIn(text) { !current.isInterrupted }
            editor.postInLifecycle {
                // Another search may have taken its place since.
                if (searcher.currentThread === current) {
                    searcher.currentThread = null
                    searcher.lastResults = found
                    running = false
                    failed = found == null
                    editor.invalidate()
                    editor.dispatchEvent(PublishSearchResultEvent(editor))
                }
            }
        }, "Regex search")
        thread.priority = Thread.NORM_PRIORITY - 2
        searcher.currentThread = thread
        thread.start()
    }

    /** Replaces the selected match, or says that it could not. */
    fun replaceSelected(replacement: String): Boolean {
        val search = search ?: return false
        if (!editor.isEditable) return false
        val cursor = editor.cursor
        val result = search.replacementAt(editor.text.toString(), cursor.left, cursor.right, replacement) ?: return false
        if (result.isEmpty()) editor.deleteText() else editor.commitText(result, false, false)
        return true
    }

    /** Replaces every match as one step for Undo, and tells [onDone] whether it did. An edit made meanwhile goes first. */
    fun replaceAll(replacement: String, onDone: (Boolean) -> Unit) {
        val search = search ?: return
        if (running || !editor.isEditable) return
        val content = editor.text
        val version = content.documentVersion
        val text = content.toString()
        Thread({
            val result = search.replaceAllIn(text, replacement)
            editor.postInLifecycle {
                val current = editor.text === content && content.documentVersion == version
                if (current && result != null) textChange(text, result)?.let { edit ->
                    val caret = editor.cursor.left()
                    content.replace(edit.start, edit.end, edit.replacement)
                    editor.setSelectionAround(caret.line, caret.column)
                }
                onDone(current && result != null)
            }
        }, "Regex replace").start()
    }
}
