package com.notebookplush

import kotlin.math.roundToInt
import com.notebookplush.model.EditorFont
import com.notebookplush.model.LinePlace
import com.notebookplush.model.SelectionPopupButton
import com.notebookplush.model.MarkdownFormat
import com.notebookplush.model.SettingDefaults
import android.content.pm.ActivityInfo
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.RectF
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsetsController
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModelProvider
import com.notebookplush.model.Workspace
import com.notebookplush.model.Document
import com.notebookplush.model.PreviewMode
import com.notebookplush.storage.WorkspaceStore
import com.notebookplush.storage.WorkspaceSession
import com.notebookplush.storage.WorkspaceCodec
import java.io.File
import io.github.rosemoe.sora.event.SelectionChangeEvent
import io.github.rosemoe.sora.lang.styling.TextStyle
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.InsetCodeEditor
import io.github.rosemoe.sora.widget.component.EditorTextActionWindow
import io.github.rosemoe.sora.lang.EmptyLanguage
import io.github.rosemoe.sora.langs.textmate.TextMateLanguage
import io.github.rosemoe.sora.util.IntPair
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

@RunWith(AndroidJUnit4::class)
class JsonEditorTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val preferences = context.getSharedPreferences("notebook", Context.MODE_PRIVATE)
    private var scenario: ActivityScenario<MainActivity>? = null
    private val associationFixtures = mutableListOf<File>()
    private val sample = """{"name": "Plush 🧸", "count": 7, "enabled": true, "empty": null}"""

    @Before
    fun prepareDraft() {
        assertTrue("Device tests must use the isolated QA package", context.packageName.endsWith(".testing"))
        clearWorkspace()
        assertTrue(preferences.edit().clear().putString("name", "test.json").putString("text", sample).commit())
    }

    @After
    fun restoreDraft() {
        scenario?.close()
        if (scenario == null) {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                listOf(Stage.RESUMED, Stage.STARTED, Stage.PAUSED, Stage.STOPPED, Stage.CREATED)
                    .flatMap { ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(it) }
                    .filterIsInstance<MainActivity>().forEach { it.finish() }
            }
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        }
        associationFixtures.forEach { it.delete() }
    }

    @Test
    fun jsonColorsPlainTextUndoRedoAndDraftRestoration() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        val colors = mutableListOf<Int>()
        val deadline = System.currentTimeMillis() + 8000
        while (System.currentTimeMillis() < deadline) {
            colors.clear()
            scenario!!.onActivity { activity ->
                val editor = findEditor(activity.window.decorView)!!
                val spans = editor.styles?.spans?.read()?.getSpansOnLine(0).orEmpty()
                for (token in listOf("name", "Plush", "7", "true")) {
                    val column = sample.indexOf(token)
                    val span = spans.lastOrNull { it.column <= column }
                    if (span != null) colors += editor.colorScheme.getColor(TextStyle.getForegroundColorId(span.style))
                }
            }
            if (colors.distinct().size == 4) break
            Thread.sleep(100)
        }
        assertEquals("Keys, strings, numbers and booleans should have distinct colors", 4, colors.distinct().size)
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            assertEquals(sample, editor.text.toString())
            assertTrue(editor.isLineNumberEnabled)
            editor.setSelection(0, sample.length)
            editor.insertText("\n", 1)
            assertTrue(editor.canUndo())
            assertEquals(sample + "\n", editor.text.toString())
            editor.undo()
            assertEquals(sample, editor.text.toString())
            assertTrue(editor.canRedo())
            editor.redo()
            assertEquals(sample + "\n", editor.text.toString())
        }
        scenario!!.recreate()
        scenario!!.onActivity { activity ->
            assertEquals(sample + "\n", findEditor(activity.window.decorView)!!.text.toString())
        }
        scenario!!.close()
        awaitWorkspace { it.active.text == sample + "\n" }
        scenario = ActivityScenario.launch(MainActivity::class.java)
        scenario!!.onActivity { activity ->
            assertEquals(sample + "\n", findEditor(activity.window.decorView)!!.text.toString())
        }
    }

    @Test
    fun tabsKeepIndependentTextUndoCursorAndSurviveImmediateRecreation() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            editor.setSelection(0, sample.length)
            editor.insertText(" ", 1)
            activity.newDocument()
        }
        awaitEditor("")
        val second = """{"second": 2}"""
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            editor.insertText(second, second.length)
            editor.setSelection(0, 3)
            activity.selectDocument(1)
        }
        awaitEditor(sample + " ")
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            assertEquals(sample.length + 1, editor.cursor.leftColumn)
            assertTrue(editor.canUndo())
            editor.undo()
            assertEquals(sample, editor.text.toString())
            editor.redo()
            activity.selectDocument(2)
        }
        awaitEditor(second)
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            assertEquals(3, editor.cursor.leftColumn)
            editor.undo()
            assertEquals("", editor.text.toString())
            editor.redo()
            editor.setSelection(0, 3)
        }
        // Recreate before the debounce can save: the retained workspace must win over disk.
        scenario!!.recreate()
        awaitEditor(second)
        scenario!!.onActivity { activity ->
            assertEquals(3, findEditor(activity.window.decorView)!!.cursor.leftColumn)
        }
        awaitWorkspace { it.documents.size == 2 && it.activeId == 2L &&
            it.documents[0].text == sample + " " && it.documents[1].text == second }
        scenario!!.close()
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(second)
        scenario!!.onActivity { it.selectDocument(1) }
        awaitEditor(sample + " ")
        scenario!!.onActivity { it.closeDocument(1) }
        awaitEditor(second)
        scenario!!.onActivity { it.closeDocument(2) }
        awaitEditor("")
        awaitWorkspace { it.documents.size == 1 && it.active.text.isEmpty() }
    }

    @Test
    fun renamingUpdatesLanguageWithoutLosingTextUndoCursorOrSourceFile() {
        val source = "content://example/original.json"
        WorkspaceStore(context).save(Workspace(listOf(Document(1, "original.json", sample, source, sample))))
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            editor.setSelection(0, sample.length)
            editor.insertText(" ", 1)
            activity.renameDocument(1, "  notes.txt  ")
            assertSame(editor, findEditor(activity.window.decorView))
            assertTrue(editor.editorLanguage is EmptyLanguage)
            assertEquals(sample + " ", editor.text.toString())
            assertEquals(sample.length + 1, editor.cursor.leftColumn)
            editor.undo()
            assertEquals(sample, editor.text.toString())
            editor.redo()
            activity.renameDocument(1, "renamed.settings.json")
            assertTrue(editor.editorLanguage is TextMateLanguage)
            for (invalid in listOf(" ", "path/file.json", "path\\file.json", "name\n.json")) activity.renameDocument(1, invalid)
            val document = ViewModelProvider(activity)[WorkspaceSession::class.java].workspace.active
            assertEquals("renamed.settings.json", document.name)
            assertEquals(source, document.sourceUri)
            assertEquals(sample, document.savedText)
            assertEquals(sample + " ", document.text)
        }
        scenario!!.recreate()
        awaitEditor(sample + " ")
        awaitWorkspace { it.active.name == "renamed.settings.json" && it.active.sourceUri == source }
    }

    @Test
    fun bulkClosingConfirmsBeforeRemovingAnyDraftAndKeepsTheHeldTab() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        scenario!!.onActivity { it.newDocument() }
        awaitEditor("")
        scenario!!.onActivity {
            val editor = findEditor(it.window.decorView)!!
            editor.insertText("second", 6)
            editor.setSelection(0, 3)
            it.newDocument()
        }
        awaitEditor("")
        var closedActiveId: Long? = null
        scenario!!.onActivity { activity ->
            val session = ViewModelProvider(activity)[WorkspaceSession::class.java]
            activity.requestCloseTabs(setOf(1, 3), keepId = 2) { closedActiveId = it }
            assertEquals(listOf(1L, 2L, 3L), session.workspace.documents.map { it.id })
            assertNull(closedActiveId)
            activity.cancelCloseTabs()
            assertEquals(listOf(1L, 2L, 3L), session.workspace.documents.map { it.id })
            activity.requestCloseTabs(setOf(1, 3), keepId = 2) { closedActiveId = it }
            activity.confirmCloseTabs()
            assertEquals(listOf(2L), session.workspace.documents.map { it.id })
            assertEquals(2L, closedActiveId)
        }
        awaitEditor("second")
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            assertEquals(3, editor.cursor.leftColumn)
            assertTrue(editor.canUndo())
            editor.undo()
            assertEquals("", editor.text.toString())
            editor.redo()
            activity.requestCloseTabs(setOf(2))
            assertEquals("second", ViewModelProvider(activity)[WorkspaceSession::class.java].workspace.active.text)
            activity.confirmCloseTabs()
        }
        awaitEditor("")
        scenario!!.recreate()
        awaitEditor("")
        awaitWorkspace { it.documents.size == 1 && it.activeId == 3L && it.active.text.isEmpty() }
    }

    @Test
    fun aHeldTabMovedSidewaysClosesItsMenuAndTakesAnotherPlace() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        scenario!!.onActivity { it.newDocument() }
        awaitEditor("")
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.serviceInfo = automation.serviceInfo.apply { flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS }
        val held = awaitOnScreen("File tab: test.json")
        val other = awaitOnScreen("File tab: untitled.txt")
        assertTrue("A new file is right of the others", held.left < other.left)
        val started = SystemClock.uptimeMillis()
        fun touch(action: Int, x: Int) {
            val event = MotionEvent.obtain(started, SystemClock.uptimeMillis(), action, x.toFloat(), held.centerY().toFloat(), 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            assertTrue(automation.injectInputEvent(event, true))
            event.recycle()
        }
        // Held only, the tab opens its menu, and stays where it is.
        touch(MotionEvent.ACTION_DOWN, held.centerX())
        awaitOnScreen("Close all tabs")
        // The same finger moves on: the menu makes way, and the tab comes along.
        for (step in 1..20) {
            touch(MotionEvent.ACTION_MOVE, held.centerX() + (other.right - held.centerX()) * step / 20)
            Thread.sleep(16)
        }
        awaitOffScreen("Close all tabs")
        touch(MotionEvent.ACTION_UP, other.right)
        awaitWorkspace { workspace -> workspace.documents.map { it.id } == listOf(2L, 1L) && workspace.activeId == 2L }
        awaitEditor("")
        // The order is there again at the next start, and the menu is not.
        scenario!!.recreate()
        assertTrue(awaitOnScreen("File tab: untitled.txt").left < awaitOnScreen("File tab: test.json").left)
        awaitOffScreen("Close all tabs")
    }

    @Test
    fun aWordHeldInThePreviewIsSelectedInTheSourceBesideIt() {
        val text = "tea and tea, un**likely** or [alink](https://example.org)\n\n" +
            "![shown](data:image/png;base64,AAAA) after\n\n| a | b |\n|---|---|\n| c | inside |\n| ● | ○○ |\n" + "\nmore".repeat(120)
        assertTrue(preferences.edit().putString("name", "words.md").putString("text", text).commit())
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(text)
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.serviceInfo = automation.serviceInfo.apply { flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS }
        fun touch(started: Long, action: Int, place: Rect) {
            val event = MotionEvent.obtain(started, SystemClock.uptimeMillis(), action, place.exactCenterX(), place.exactCenterY(), 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            assertTrue(automation.injectInputEvent(event, true))
            event.recycle()
        }
        // Holds the word in the preview until the source has it selected.
        fun hold(word: String, inSource: String, nth: Int = 1) {
            var start = -1
            repeat(nth) { start = text.indexOf(inSource, start + 1) }
            val place = awaitInPreview(word, nth)
            val started = SystemClock.uptimeMillis()
            touch(started, MotionEvent.ACTION_DOWN, place)
            var selected = ""
            val deadline = System.currentTimeMillis() + 8000
            while (System.currentTimeMillis() < deadline && selected != "$start-${start + inSource.length} in view, popup, no keyboard") {
                Thread.sleep(100)
                scenario!!.onActivity { activity ->
                    val editor = findEditor(activity.window.decorView) as InsetCodeEditor
                    val row = editor.layout.getCharLayoutOffset(editor.cursor.rightLine, editor.cursor.rightColumn)[0] - editor.offsetY
                    val keyboard = ViewCompat.getRootWindowInsets(editor)?.isVisible(WindowInsetsCompat.Type.ime()) == true
                    selected = "${editor.cursor.left}-${editor.cursor.right}" +
                        (if (row - editor.rowHeight >= editor.obscuredTop && row <= editor.height - editor.obscuredBottom) " in view" else " out of view") +
                        (if (editor.getComponent(EditorTextActionWindow::class.java).isShowing) ", popup" else ", no popup") +
                        if (keyboard) ", keyboard" else ", no keyboard"
                }
            }
            touch(started, MotionEvent.ACTION_UP, place)
            assertEquals(word, "$start-${start + inSource.length} in view, popup, no keyboard", selected)
            val popup = awaitPopup()
            val rows = selectedRows()
            assertTrue("$word: $popup is off $rows", popup.bottom <= rows.first || popup.top >= rows.last)
            // In a small window it reaches over the preview, where the next word may be.
            inEditor { it.popup().dismiss() }
        }
        // The preview opens where the source is. Then the source goes to its end, and has to scroll to what the preview shows.
        awaitInPreview("tea", 1)
        scenario!!.onActivity { findEditor(it.window.decorView)!!.run { setSelection(this.text.lineCount - 1, 0) } }
        hold("tea", "tea", nth = 2)
        hold("unlikely", "un**likely")
        hold("after", "after")
        hold("inside", "inside")
        // Symbols are no words to Android.
        hold("●", "●")
        hold("○", "○○")
        hold("alink", "alink")
        // Letting go of the link did not open it.
        Thread.sleep(500)
        assertEquals(Lifecycle.State.RESUMED, scenario!!.state)

        // View only has no source to select in, and stays as it is.
        scenario!!.onActivity { it.setPreviewMode(PreviewMode.Full) }
        val place = awaitInPreview("tea", 1)
        val started = SystemClock.uptimeMillis()
        touch(started, MotionEvent.ACTION_DOWN, place)
        Thread.sleep(1500)
        touch(started, MotionEvent.ACTION_UP, place)
        scenario!!.onActivity { assertNull(findEditor(it.window.decorView)) }
        assertTrue(preferences.getString("previewMode", null) == PreviewMode.Full.name)
    }

    @Test
    fun popupChoicesPersistApplyToExistingEditorsAndFollowTheFileType() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        fun labels(editor: InsetCodeEditor): List<String> {
            fun collect(view: View): List<String> = if (view is ViewGroup)
                (0 until view.childCount).flatMap { collect(view.getChildAt(it)) }
            else listOfNotNull(view.contentDescription?.toString())
            editor.requestFocus()
            editor.setSelectionRegion(0, 0, 0, 4)
            editor.popup().displayWindow()
            return collect(editor.popup().view)
        }
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView) as InsetCodeEditor
            assertEquals(4, labels(editor).size)
            activity.changeSelectionPopupButtons(SelectionPopupButton.entries.toSet())
            assertTrue("JSON action is offered in JSON", "Copy JSON path" in labels(editor))
            activity.renameDocument(ViewModelProvider(activity)[WorkspaceSession::class.java].workspace.activeId, "popup.md")
            val markdown = labels(editor)
            assertFalse("Copy JSON path" in markdown)
            assertTrue("Clear formatting" in markdown)
            assertFalse("Underline starts hidden", "Underline" in markdown)
            activity.changeMarkdownPopupButtons(MarkdownFormat.entries.toSet())
            assertTrue("Underline" in labels(editor))
            activity.changeSelectionPopupButtons(emptySet())
            activity.changeMarkdownPopupButtons(emptySet())
            assertTrue(labels(editor).isEmpty())
            assertFalse("An empty popup stays closed", editor.popup().isShowing)
            activity.changeSelectionPopupButtons(setOf(SelectionPopupButton.Indent, SelectionPopupButton.SelectLines))
            activity.changeMarkdownPopupButtons(setOf(MarkdownFormat.Clear))
        }
        scenario!!.recreate()
        awaitEditor(sample)
        assertEquals(setOf("Indent", "Select whole lines", "Clear formatting"), inEditor { labels(it).toSet() })
        scenario!!.onActivity { activity ->
            activity.changeSelectionPopupButtons(SettingDefaults.SelectionPopupButtons)
            activity.changeMarkdownPopupButtons(SettingDefaults.MarkdownPopupButtons)
            activity.renameDocument(ViewModelProvider(activity)[WorkspaceSession::class.java].workspace.activeId, "popup.txt")
            assertEquals(4, labels(findEditor(activity.window.decorView) as InsetCodeEditor).size)
        }
    }

    @Test
    fun anotherTabLeavesTheAppsColorsInThisOne() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        inEditor { editor ->
            fun colors() = listOf(EditorColorScheme.SELECTION_HANDLE, EditorColorScheme.BLOCK_LINE,
                EditorColorScheme.TEXT_ACTION_WINDOW_ICON_COLOR).map(editor.colorScheme::getColor)
            val before = colors()
            Highlighting.applyTheme(InsetCodeEditor(editor.context), editor.colorScheme.isDark, SettingDefaults.UiColor)
            assertEquals(before, colors())
        }
    }

    @Test
    fun newPopupActionsKeepTheirSelectionAndEachHaveOneUndo() {
        val text = "one\ntwo words\nthree"
        assertTrue(preferences.edit().putString("name", "actions.txt").putString("text", text).commit())
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(text)
        scenario!!.onActivity { activity ->
            activity.changeSelectionPopupButtons(SelectionPopupButton.entries.toSet())
            val editor = findEditor(activity.window.decorView) as InsetCodeEditor
            fun tap(label: String) {
                editor.requestFocus()
                editor.popup().displayWindow()
                val found = arrayListOf<View>()
                editor.popup().view.findViewsWithText(found, label, View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION)
                assertEquals(label, 1, found.size)
                assertTrue(found.single().performClick())
            }
            fun selected() = editor.text.subSequence(editor.cursor.left, editor.cursor.right).toString()
            editor.setSelectionRegion(1, 4, 1, 9)
            tap("Indent")
            assertEquals("one\n  two words\nthree", editor.text.toString())
            assertEquals("words", selected())
            tap("Outdent")
            assertEquals(text, editor.text.toString())
            editor.undo()
            assertEquals("one\n  two words\nthree", editor.text.toString())
            editor.undo()
            assertEquals(text, editor.text.toString())
            editor.setSelectionRegion(1, 4, 1, 9)
            tap("Move lines down")
            assertEquals("one\nthree\ntwo words", editor.text.toString())
            assertEquals("words", selected())
            tap("Move lines up")
            assertEquals(text, editor.text.toString())
            tap("Select whole lines")
            assertEquals("two words\n", selected())
            activity.setSearchOptions(false, true, true)
            tap("Find selection")
            assertTrue(editor.searcher.hasQuery())
            assertTrue("The search options stay", preferences.getBoolean("searchRegex", false))
            assertTrue("The search options stay", preferences.getBoolean("wholeWord", false))
        }
    }

    @Test
    fun popupCaseDialogJsonPathAndEraserWorkThroughTheirButtons() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.serviceInfo = automation.serviceInfo.apply { flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS }
        fun tap(editor: InsetCodeEditor, label: String) {
            editor.requestFocus()
            editor.popup().displayWindow()
            val found = arrayListOf<View>()
            editor.popup().view.findViewsWithText(found, label, View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION)
            assertTrue(found.single().performClick())
        }
        scenario!!.onActivity { activity ->
            activity.changeSelectionPopupButtons(SelectionPopupButton.entries.toSet())
            val editor = findEditor(activity.window.decorView) as InsetCodeEditor
            editor.setSelection(0, sample.indexOf("Plush"))
            tap(editor, "Copy JSON path")
            assertEquals("name", context.getSystemService(ClipboardManager::class.java).primaryClip!!.getItemAt(0).text.toString())
            activity.renameDocument(ViewModelProvider(activity)[WorkspaceSession::class.java].workspace.activeId, "actions.md")
            editor.setText("**mixed Case**")
        }
        awaitEditor("**mixed Case**")
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView) as InsetCodeEditor
            editor.setSelectionRegion(0, 2, 0, 12)
            tap(editor, "Clear formatting")
            assertEquals("mixed Case", editor.text.toString())
            editor.undo()
            assertEquals("**mixed Case**", editor.text.toString())
            editor.setSelectionRegion(0, 2, 0, 12)
            tap(editor, "Change case")
        }
        val choice = awaitOnScreen("UPPERCASE")
        val started = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(started, SystemClock.uptimeMillis(), action, choice.exactCenterX(), choice.exactCenterY(), 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            assertTrue(automation.injectInputEvent(event, true))
            event.recycle()
        }
        awaitEditor("**MIXED CASE**")
        inEditor { editor ->
            assertEquals("MIXED CASE", editor.text.subSequence(editor.cursor.left, editor.cursor.right).toString())
            editor.undo()
            assertEquals("**mixed Case**", editor.text.toString())
        }
    }

    @Test
    fun popupButtonSettingsCanBeToggledAndResetInBothGroups() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.serviceInfo = automation.serviceInfo.apply { flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS }
        fun node(label: String) = automation.windows.firstNotNullOfOrNull { window ->
            window.root?.takeIf { it.packageName?.toString() == context.packageName }?.let {
                all(it).firstOrNull { child -> child.text?.toString() == label || child.contentDescription?.toString() == label }
            }
        }
        fun click(label: String) {
            val found = node(label) ?: throw AssertionError("Missing $label")
            val control = generateSequence(found) { it.parent }.first { it.isClickable }
            assertTrue("Click $label", control.performAction(AccessibilityNodeInfo.ACTION_CLICK))
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        }
        fun reveal(label: String) {
            repeat(12) {
                val found = node(label)
                if (found != null && found.isVisibleToUser) return
                val scroll = automation.windows.firstNotNullOfOrNull { window -> window.root?.takeIf { it.packageName?.toString() == context.packageName }?.let { all(it).firstOrNull { n -> n.isScrollable } } }
                    ?: throw AssertionError("No Settings scroll container")
                // A page-sized accessibility scroll can skip a heading hidden by the overlay bars.
                val bounds = Rect().also(scroll::getBoundsInScreen)
                val started = SystemClock.uptimeMillis()
                val from = bounds.bottom - bounds.height() * .2f
                val to = bounds.top + bounds.height() * .45f
                for (step in 0..15) {
                    val event = MotionEvent.obtain(started, SystemClock.uptimeMillis(),
                        if (step == 0) MotionEvent.ACTION_DOWN else MotionEvent.ACTION_MOVE,
                        bounds.exactCenterX(), from + (to - from) * step / 15f, 0)
                    event.source = InputDevice.SOURCE_TOUCHSCREEN
                    assertTrue(automation.injectInputEvent(event, true))
                    event.recycle()
                    Thread.sleep(20)
                }
                Thread.sleep(80)
                val up = MotionEvent.obtain(started, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, bounds.exactCenterX(), to, 0)
                up.source = InputDevice.SOURCE_TOUCHSCREEN
                assertTrue(automation.injectInputEvent(up, true))
                up.recycle()
                Thread.sleep(200)
            }
            val visible = automation.windows.mapNotNull { it.root?.takeIf { root -> root.packageName?.toString() == context.packageName } }
                .flatMap(::all).filter { it.isVisibleToUser }.mapNotNull { it.text?.toString() }
            throw AssertionError("Cannot reveal $label; visible: $visible")
        }
        awaitOnScreen("More tools")
        click("More tools")
        awaitOnScreen("Settings")
        click("Settings")
        awaitOnScreen("Close settings")
        reveal("Selection popup buttons")
        reveal("Indent")
        assertFalse(generateSequence(node("Indent")) { it.parent }.first { it.isCheckable }.isChecked)
        click("Indent")
        assertTrue(preferences.getString("selectionPopupButtons", "")!!.contains("+Indent"))
        // A row's reset and the group reset both use the same stored defaults.
        val reset = automation.windows.firstNotNullOfOrNull { window -> window.root?.takeIf { it.packageName?.toString() == context.packageName }?.let {
            all(it).firstOrNull { n -> n.contentDescription?.toString()?.startsWith("Reset Selection popup buttons to default") == true }
        } }!!
        assertTrue(generateSequence(reset) { it.parent }.first { it.isClickable }.performAction(AccessibilityNodeInfo.ACTION_CLICK))
        InstrumentationRegistry.getInstrumentation().waitForIdleSync()
        assertEquals("", preferences.getString("selectionPopupButtons", null))
        reveal("Markdown popup toolbar buttons")
        reveal("Underline")
        assertFalse(generateSequence(node("Underline")) { it.parent }.first { it.isCheckable }.isChecked)
        click("Underline")
        assertTrue(preferences.getString("markdownPopupButtons", "")!!.contains("+Underline"))
        click("Reset all Markdown settings to their defaults")
        assertEquals("", preferences.getString("markdownPopupButtons", null))
    }

    @Test
    fun linesAreDuplicatedAndDeletedByKeysAndFromTheSelectionPopupEachAsOneUndo() {
        val text = "one\ntwo words\nthree"
        assertTrue(preferences.edit().putString("name", "lines.txt").putString("text", text)
            .putString("selectionPopupButtons", "+DuplicateLine,+DeleteLine").commit())
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(text)
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.serviceInfo = automation.serviceInfo.apply { flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS }
        fun press(activity: MainActivity, key: Int, shift: Boolean = false) {
            val meta = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON or
                if (shift) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0
            for (action in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) {
                val now = SystemClock.uptimeMillis()
                activity.dispatchKeyEvent(KeyEvent(now, now, action, key, 0, meta))
            }
        }
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            fun check(expected: String, line: Int, column: Int) {
                assertEquals(expected, editor.text.toString())
                assertEquals("$line:$column", "${editor.cursor.leftLine}:${editor.cursor.leftColumn}")
            }
            editor.requestFocus()
            editor.setSelection(1, 9)
            press(activity, KeyEvent.KEYCODE_D)
            check("one\ntwo words\ntwo words\nthree", 2, 9)
            press(activity, KeyEvent.KEYCODE_D)
            check("one\ntwo words\ntwo words\ntwo words\nthree", 3, 9)
            // What is typed right behind a duplicate is an undo of its own, and so is each duplicate.
            editor.commitText("!")
            editor.undo()
            assertEquals("one\ntwo words\ntwo words\ntwo words\nthree", editor.text.toString())
            editor.undo()
            assertEquals("one\ntwo words\ntwo words\nthree", editor.text.toString())
            editor.undo()
            assertEquals(text, editor.text.toString())
            editor.setSelection(2, 4)
            press(activity, KeyEvent.KEYCODE_K, shift = true)
            check("one\ntwo words", 1, 4)
            press(activity, KeyEvent.KEYCODE_K, shift = true)
            check("one", 0, 3)
            editor.undo()
            assertEquals("one\ntwo words", editor.text.toString())
            editor.undo()
            assertEquals(text, editor.text.toString())
            activity.openSearch()
        }
        // In the search field the keys leave the text alone.
        val deadline = System.currentTimeMillis() + 8000
        var searching = false
        while (System.currentTimeMillis() < deadline && !searching) {
            Thread.sleep(50)
            scenario!!.onActivity { searching = !findEditor(it.window.decorView)!!.hasFocus() }
        }
        assertTrue("The search field has the focus", searching)
        scenario!!.onActivity { activity ->
            press(activity, KeyEvent.KEYCODE_D)
            press(activity, KeyEvent.KEYCODE_K, shift = true)
            val editor = findEditor(activity.window.decorView)!!
            assertEquals(text, editor.text.toString())
            // A word held in the text, which is where the popup comes from.
            editor.requestFocus()
            editor.setSelectionRegion(1, 4, 1, 9, SelectionChangeEvent.CAUSE_LONG_PRESS)
        }

        fun tap(label: String) {
            val place = popupButton(label)
            val started = SystemClock.uptimeMillis()
            for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                val event = MotionEvent.obtain(started, SystemClock.uptimeMillis(), action, place.exactCenterX(), place.exactCenterY(), 0)
                event.source = InputDevice.SOURCE_TOUCHSCREEN
                assertTrue(automation.injectInputEvent(event, true))
                event.recycle()
            }
        }
        // All the buttons show, side by side.
        val buttons = listOf(android.R.string.selectAll, android.R.string.cut, android.R.string.copy, android.R.string.paste)
            .map(context::getString) + listOf("Duplicate line", "Delete line")
        val places = buttons.map(::popupButton)
        assertEquals("Buttons of one width: $places", 1, places.map { it.width() }.distinct().size)
        places.zipWithNext { left, right -> assertEquals("$places", left.right, right.left) }
        tap("Duplicate line")
        awaitEditor("one\ntwo words\ntwo words\nthree")
        scenario!!.onActivity { activity ->
            val cursor = findEditor(activity.window.decorView)!!.cursor
            assertEquals("The word is selected in the duplicate", "2:4-2:9",
                "${cursor.leftLine}:${cursor.leftColumn}-${cursor.rightLine}:${cursor.rightColumn}")
        }
        // The popup has moved along, and leaves the duplicate in sight.
        val popup = awaitPopup()
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            val bottom = IntArray(2).also(editor::getLocationOnScreen)[1] + editor.layout.getCharLayoutOffset(2, 0)[0] - editor.offsetY
            assertTrue("$popup is over the row that ends at $bottom", popup.top >= bottom || popup.bottom <= bottom - editor.rowHeight)
        }
        tap("Delete line")
        awaitEditor(text)
        awaitOffScreen("Delete line")

        // Chosen buttons are also available when selecting with the mouse.
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            val y = editor.layout.getCharLayoutOffset(1, 0)[0] - editor.rowHeight / 2f - editor.offsetY
            val started = SystemClock.uptimeMillis()
            for ((step, action) in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP).withIndex()) {
                val x = editor.getOffset(1, 0) + editor.dpUnit * 25 * step
                val mouse = MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_MOUSE }
                val place = MotionEvent.PointerCoords().apply { this.x = x; this.y = y; pressure = 1f; size = 1f }
                val event = MotionEvent.obtain(started, started + step * 20, action, 1, arrayOf(mouse), arrayOf(place), 0,
                    if (action == MotionEvent.ACTION_UP) 0 else MotionEvent.BUTTON_PRIMARY, 1f, 1f, 0, 0, InputDevice.SOURCE_MOUSE, 0)
                editor.dispatchTouchEvent(event)
                event.recycle()
            }
            assertTrue("The mouse has selected something", editor.cursor.isSelected)
        }
        awaitOnScreen(context.getString(android.R.string.copy))
        awaitOnScreen("Duplicate line")
        awaitOnScreen("Delete line")
    }

    @Test
    fun theSelectionPopupLeavesTheSelectionInSightAndIsDraggedByItsButtons() {
        val text = (1..60).joinToString("\n") { "line $it" }
        assertTrue(preferences.edit().putString("name", "popup.md").putString("text", text)
            .putString("selectionPopupButtons", "+DeleteLine").commit())
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(text)
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.serviceInfo = automation.serviceInfo.apply { flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS }
        scenario!!.onActivity { it.setPreviewMode(PreviewMode.Off) }

        fun rows() = selectedRows()
        fun select(first: Int, last: Int) = inEditor { editor ->
            editor.requestFocus()
            editor.setSelectionRegion(first, 0, last, 4, SelectionChangeEvent.CAUSE_LONG_PRESS)
        }

        // Several lines from the first one on: there is no room above them.
        select(0, 4)
        var popup = awaitPopup()
        assertTrue("$popup is below ${rows()}", popup.top >= rows().last)
        // Further down there is.
        select(10, 12)
        popup = awaitPopup()
        assertTrue("$popup is above ${rows()}", popup.bottom <= rows().first)

        // A finger that comes down on a button and moves on takes the popup along, and presses nothing.
        fun drag(from: Rect, dx: Int, dy: Int) {
            val started = SystemClock.uptimeMillis()
            fun touch(action: Int, part: Float) {
                val event = MotionEvent.obtain(started, SystemClock.uptimeMillis(), action,
                    from.exactCenterX() + dx * part, from.exactCenterY() + dy * part, 0)
                event.source = InputDevice.SOURCE_TOUCHSCREEN
                assertTrue(automation.injectInputEvent(event, true))
                event.recycle()
            }
            touch(MotionEvent.ACTION_DOWN, 0f)
            for (step in 1..20) touch(MotionEvent.ACTION_MOVE, step / 20f)
            touch(MotionEvent.ACTION_UP, 1f)
        }
        drag(popupButton("Delete line"), -60, 250)
        val moved = awaitPopup()
        assertEquals("The text is as it was", text, inEditor { it.text.toString() })
        assertTrue("$popup went down to $moved", moved.top - popup.top in 215..250)
        // It stays there while the lines stay selected: when a format follows, and after scrolling.
        val bold = popupButton("Bold")
        val pressed = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val event = MotionEvent.obtain(pressed, SystemClock.uptimeMillis(), action, bold.exactCenterX(), bold.exactCenterY(), 0)
            event.source = InputDevice.SOURCE_TOUCHSCREEN
            assertTrue(automation.injectInputEvent(event, true))
            event.recycle()
        }
        val deadline = System.currentTimeMillis() + 8000
        while (System.currentTimeMillis() < deadline && inEditor { "**" !in it.text.toString() }) Thread.sleep(100)
        inEditor { editor ->
            assertTrue("Bold at $bold, the popup at $moved: ${editor.popup().isShowing}, ${editor.cursor.left}-${editor.cursor.right}, ${editor.text.lines().subList(9, 13)}",
                "**line 11" in editor.text.toString())
        }
        assertEquals(moved, awaitPopup())
        inEditor { it.popup().dismiss(); it.popup().displayWindow() }
        assertEquals(moved, awaitPopup())
        // Dragged too far, all of it stays in the window.
        drag(popupButton("Bold"), 0, 5000)
        val window = inEditor { editor -> IntArray(2).also(editor.rootView::getLocationOnScreen)[1].let { it..it + editor.rootView.height } }
        assertTrue("${awaitPopup()} is in $window", awaitPopup().bottom <= window.last && awaitPopup().top > moved.top)
        // Something else selected, and it is by the selection again.
        select(20, 20)
        popup = awaitPopup()
        assertTrue("$popup is by ${rows()}", popup.bottom <= rows().first && popup.bottom > rows().first - popup.height())
    }

    @Test
    fun theSelectionPopupIsBesideWordsTheSourceHasToScrollTo() {
        val text = (1..300).joinToString("\n") { "line $it " + "goes on ".repeat(60) + "end" }
        assertTrue(preferences.edit().putString("name", "far.md").putString("text", text).putBoolean("wrap", false).commit())
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(text)

        /** Selects from the column [from] to [to], and returns the popup with where the words are. */
        fun select(line: Int, from: Int, to: Int): Triple<Rect, IntRange, Int> {
            val before = inEditor { editor ->
                val before = editor.offsetX to editor.offsetY
                editor.requestFocus()
                editor.setSelectionRegion(line, from, line, to, SelectionChangeEvent.CAUSE_LONG_PRESS)
                before
            }
            val popup = awaitPopup()
            val middle = inEditor { editor ->
                assertTrue("The source scrolled to line $line", editor.offsetX to editor.offsetY != before)
                assertTrue(editor.scroller.isFinished)
                IntArray(2).also(editor::getLocationOnScreen)[0] + ((editor.getOffset(line, from) + editor.getOffset(line, to)) / 2).toInt()
            }
            return Triple(popup, selectedRows(), middle)
        }

        // Further down, the words come to rest at the lower edge, and further up at the upper one.
        select(250, 0, 4).let { (popup, rows) -> assertTrue("$popup is above $rows", popup.bottom <= rows.first) }
        select(20, 0, 4).let { (popup, rows) -> assertTrue("$popup is below $rows", popup.top >= rows.last) }
        // At the far end of a line as well.
        val end = text.lines()[200].length
        select(200, end - 3, end).let { (popup, rows, middle) ->
            assertTrue("$popup is above $rows", popup.bottom <= rows.first)
            assertTrue("$popup is over $middle", middle in popup.left..popup.right)
        }
    }

    @Test
    fun goingBetweenSourceAndPreviewKeepsThePlaceWithThePanesStacked() = goingBetweenSourceAndPreviewKeepsThePlace(sideBySide = false)

    @Test
    fun goingBetweenSourceAndPreviewKeepsThePlaceWithThePanesSideBySide() = goingBetweenSourceAndPreviewKeepsThePlace(sideBySide = true)

    private fun goingBetweenSourceAndPreviewKeepsThePlace(sideBySide: Boolean) {
        // Each is one line that takes several rows, more of them the narrower the pane, with an empty line after it.
        val text = (1..150).joinToString("\n\n") { "Paragraph $it " + "goes on for a while ".repeat(8 + it % 5) }
        assertTrue(preferences.edit().putString("name", "places.md").putString("text", text).putBoolean("wrap", true)
            .putString("previewMode", PreviewMode.Off.name).commit())
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(text)
        val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
        automation.serviceInfo = automation.serviceInfo.apply { flags = flags or AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS }
        if (sideBySide) {
            scenario!!.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
            await("landscape") { findEditor(it.window.decorView)?.let { editor -> editor.width > editor.height } == true }
        }
        await("rows") { activity -> findEditor(activity.window.decorView)!!.let { it.layout.rowCount > 450 } }

        fun mode(mode: PreviewMode) {
            scenario!!.onActivity { it.setPreviewMode(mode) }
            await("$mode") { (findEditor(it.window.decorView) == null) == (mode == PreviewMode.Full) }
        }
        // The empty line before a paragraph counts as its own.
        fun paragraphAt(place: LinePlace) = (place.from + 1) / 2 + 1
        fun source() = inEditor { it.pane.place }
        fun preview() = automation.windows.firstNotNullOfOrNull { window -> window.root?.let { find(it) { node -> node.contentDescription?.toString() == "Markdown view" } } }
        /** The first paragraph that is not all above the place from which the preview shows, and by how much it is above it. */
        fun awaitPreview(what: String, wanted: (Int, Int) -> Boolean): Int {
            val density = context.resources.displayMetrics.density
            val deadline = System.currentTimeMillis() + 30000
            var seen = "nothing"
            var last: Int? = null
            while (System.currentTimeMillis() < deadline) {
                val preview = preview()
                val top = preview?.let { Rect().also(it::getBoundsInScreen) }?.let { it.top + ((if (it.top > 0) 16 else 88) * density) }
                val first = preview?.let { all(it) }.orEmpty().filter { it.text?.startsWith("Paragraph ") == true }
                    .map { it.text.toString().split(' ')[1].toInt() to Rect().also(it::getBoundsInScreen) }
                    .filter { (_, at) -> at.bottom > top!! + 2 }.minByOrNull { it.first }
                if (first != null) {
                    val above = (top!! - first.second.top).roundToInt()
                    seen = "paragraph ${first.first}, $above above"
                    if (wanted(first.first, above) && last == above) return first.first
                    last = above
                }
                Thread.sleep(200)
            }
            throw AssertionError("$what: the preview shows $seen, the source ${source()}")
        }
        fun scrollPreview(times: Int, action: Int = AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) = repeat(times) {
            val list = all(preview()!!).first { it.isScrollable }
            assertTrue(list.performAction(action))
            Thread.sleep(1500)
        }

        // The caret stays at the start, with the focus, and the text is scrolled away from it.
        inEditor { it.requestFocus(); it.pane.scrollBy(it.pane.scrollMax / 2 + it.rowHeight * 2 / 3) }
        val scroll = inEditor { it.pane.scroll }
        val start = source()
        val paragraph = paragraphAt(start)
        assertTrue("$start", paragraph in 60..90)

        mode(PreviewMode.Split)
        awaitPreview("Split opened") { shown, _ -> shown == paragraph }
        assertEquals("The source is where it was, beside the preview", start, source())
        mode(PreviewMode.Full)
        awaitPreview("Preview alone") { shown, _ -> shown == paragraph }
        mode(PreviewMode.Off)
        await("the same scroll: $scroll") { activity -> (findEditor(activity.window.decorView) as InsetCodeEditor).let { it.width == it.rootView.width && it.pane.scroll == scroll } }

        // Scrolled in the preview, and back to the source.
        mode(PreviewMode.Full)
        awaitPreview("Preview opened alone") { shown, _ -> shown == paragraph }
        scrollPreview(2)
        val further = awaitPreview("Scrolled") { shown, _ -> shown > paragraph }
        mode(PreviewMode.Off)
        await("paragraph $further at the top") { activity ->
            (findEditor(activity.window.decorView) as InsetCodeEditor).let { it.width == it.rootView.width && paragraphAt(it.pane.place) == further }
        }
        // The caret has not moved.
        assertEquals(0, inEditor { it.cursor.left })

        // To find something from there on, the source comes back beside the preview, and is there already.
        inEditor { it.pane.scrollBy(-it.pane.scrollMax) }
        mode(PreviewMode.Split)
        awaitPreview("At the start") { shown, above -> shown == 1 && above <= 0 }
        mode(PreviewMode.Full)
        scrollPreview(3)
        val sought = awaitPreview("Scrolled again") { shown, _ -> shown > 3 }
        scenario!!.onActivity { it.openSearch() }
        await("paragraph $sought beside the preview") { activity ->
            (findEditor(activity.window.decorView) as? InsetCodeEditor)?.let { paragraphAt(it.pane.place) == sought } == true
        }

        // The end is the end of both.
        mode(PreviewMode.Off)
        inEditor { it.pane.scrollBy(it.pane.scrollMax) }
        mode(PreviewMode.Full)
        val last = awaitPreview("At the end") { shown, _ -> shown > 130 }
        scrollPreview(1, AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
        awaitPreview("Before the end") { shown, _ -> shown < last }
        scrollPreview(1)
        mode(PreviewMode.Off)
        await("the end") { activity -> (findEditor(activity.window.decorView) as InsetCodeEditor).pane.let { it.scrollMax > 0 && it.scroll == it.scrollMax } }

        // The preview stays in its place in a window made anew, and the source, which is new, comes to it.
        mode(PreviewMode.Full)
        awaitPreview("At the end again") { shown, _ -> shown >= last - 1 }
        scrollPreview(3, AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
        val kept = awaitPreview("Before the window goes") { shown, _ -> shown < last - 3 }
        scenario!!.recreate()
        awaitPreview("In the new window") { shown, _ -> shown == kept }
        mode(PreviewMode.Off)
        await("paragraph $kept in the new window") { activity -> paragraphAt((findEditor(activity.window.decorView) as InsetCodeEditor).pane.place) == kept }
    }

    private fun await(what: String, check: (MainActivity) -> Boolean) {
        val deadline = System.currentTimeMillis() + 20000
        var met = false
        while (System.currentTimeMillis() < deadline && !met) {
            scenario!!.onActivity { met = check(it) }
            if (!met) Thread.sleep(100)
        }
        if (!met) scenario!!.onActivity { activity ->
            throw AssertionError("Not come to $what: " + (findEditor(activity.window.decorView) as? InsetCodeEditor)?.let { "${it.pane.place}, ${it.pane.scroll} of ${it.pane.scrollMax}, ${it.width} x ${it.height}" })
        }
    }

    /** The [node] and what is in it, as it is now: a node can be a copy from before. */
    private fun all(node: AccessibilityNodeInfo): List<AccessibilityNodeInfo> =
        if (!node.refresh()) emptyList() else listOf(node) + (0 until node.childCount).mapNotNull(node::getChild).flatMap(::all)

    private fun find(node: AccessibilityNodeInfo, wanted: (AccessibilityNodeInfo) -> Boolean): AccessibilityNodeInfo? =
        if (wanted(node)) node else (0 until node.childCount).firstNotNullOfOrNull { at -> node.getChild(at)?.let { find(it, wanted) } }

    @Test
    fun fileAssociationsMatchJsonTxtAndMarkdownWithoutClaimingOtherFilesOrWebLinks() {
        fun matches(uri: String, mime: String?): Boolean {
            val request = Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse(uri), mime)
                .setPackage(context.packageName)
            return context.packageManager.queryIntentActivities(request, PackageManager.MATCH_DEFAULT_ONLY)
                .any { it.activityInfo.name == MainActivity::class.java.name }
        }
        for (mime in listOf("application/json", "application/x-json", "text/json", "text/plain", "text/markdown", "text/x-markdown",
            "text/csv", "text/xml", "application/yaml", "application/toml")) {
            assertTrue("Registered type $mime with an opaque provider URI", matches("content://example.documents/42", mime))
        }
        for (extension in listOf("json", "txt", "md", "markdown", "yaml", "xml", "log", "properties")) {
            for (mime in listOf(null, "application/octet-stream")) {
                assertTrue("Filename fallback for $extension / $mime",
                    matches("file:///storage/emulated/0/Download/my.settings.$extension", mime))
                assertTrue(matches("content://example.documents/files/notes.$extension", mime))
                if (Build.VERSION.SDK_INT >= 31) {
                    assertTrue(matches("content://example.documents/files/a.b.c.d.${extension.uppercase()}", mime))
                }
            }
        }
        assertFalse(matches("content://example.documents/photo.jpg", "image/jpeg"))
        assertFalse(matches("content://example.documents/archive.zip", "application/octet-stream"))
        assertFalse(matches("https://example.com/notes.json", "application/json"))
    }

    @Test
    fun sharedTextAndFilesOpenInTabsOfTheirOwn() {
        fun send(mime: String) = Intent(Intent.ACTION_SEND).setType(mime).setPackage(context.packageName)
        fun matches(mime: String) = context.packageManager.queryIntentActivities(send(mime), PackageManager.MATCH_DEFAULT_ONLY).isNotEmpty()
        for (mime in listOf("text/plain", "text/markdown", "application/json", "text/csv", "application/yaml")) assertTrue(mime, matches(mime))
        for (mime in listOf("image/png", "application/pdf", "application/octet-stream")) assertFalse(mime, matches(mime))

        launchExternal(send("text/plain").putExtra(Intent.EXTRA_TEXT, "https://example.com").putExtra(Intent.EXTRA_SUBJECT, "Example"))
        val shared = "Example\nhttps://example.com"
        awaitEditor(shared)
        awaitWorkspace { it.documents.size == 2 && it.active.text == shared && it.active.sourceUri == null && it.active.modified }
        recreateExternalActivity()
        awaitEditor(shared)
        onExternalActivity { assertEquals(2, ViewModelProvider(it)[WorkspaceSession::class.java].workspace.documents.size) }

        val file = associationIntent("shared.md", "# Shared\n", "text/markdown").data
        onExternalActivity {
            it.startActivity(send("text/markdown").putExtra(Intent.EXTRA_STREAM, file).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
        }
        awaitEditor("# Shared\n")
        awaitWorkspace { it.documents.size == 3 && it.active.name == "shared.md" && !it.active.modified }
        onExternalActivity { assertTrue(findEditor(it.window.decorView)!!.editorLanguage is TextMateLanguage) }
    }

    @Test
    fun formattingJsonIsOneUndoStepAndGoesToAnError() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            activity.formatActiveJson()
            assertEquals(6, editor.text.lineCount)
            assertEquals("  \"count\": 7,", editor.text.getLineString(2))
            editor.undo()
            assertEquals(sample, editor.text.toString())
            editor.text.insert(0, 1, ",")
            editor.setSelection(0, sample.length)
            activity.formatActiveJson()
            assertEquals(sample.replaceFirst("{", "{,"), editor.text.toString())
            assertEquals(1, editor.cursor.leftColumn)
        }
    }

    @Test
    fun aTextSizeIsForEveryTabAndIsKept() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        var size = 0f
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            size = editor.textSizePx * 1.25f
            // A pinch ends up here too.
            editor.setTextSizePx(size)
            activity.newDocument()
        }
        awaitEditor("")
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            assertEquals(size, editor.textSizePx, .1f)
            size *= .7f
            editor.setTextSizePx(size)
            activity.selectDocument(1)
        }
        awaitEditor(sample)
        scenario!!.onActivity { assertEquals(size, findEditor(it.window.decorView)!!.textSizePx, .1f) }
        scenario!!.recreate()
        awaitEditor(sample)
        scenario!!.onActivity { assertEquals(size, findEditor(it.window.decorView)!!.textSizePx, .1f) }
    }

    @Test
    fun regularExpressionsFindAndReplaceAsOneUndoStep() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        fun awaitMatches(count: Int) {
            val deadline = System.currentTimeMillis() + 8000
            var found = -2
            while (found != count && System.currentTimeMillis() < deadline) {
                Thread.sleep(50)
                scenario!!.onActivity { activity ->
                    findEditor(activity.window.decorView)!!.searcher.let { found = if (it.hasQuery()) it.matchedPositionCount else -1 }
                }
            }
            assertEquals(count, found)
        }
        scenario!!.onActivity { activity ->
            activity.setSearchOptions(caseSensitive = false, wholeWords = false, regularExpression = true)
            activity.openReplace()
            activity.setSearchQuery("\"(\\w+)\": ")
        }
        awaitMatches(4)
        // An expression that is not finished finds nothing, and does no harm.
        scenario!!.onActivity { it.setSearchQuery("(") }
        awaitMatches(-1)
        // Nor does one that matches nothing, at every letter.
        scenario!!.onActivity { it.setSearchQuery("z*") }
        awaitMatches(0)
        scenario!!.onActivity { it.setSearchQuery("\"(\\w+)\": ") }
        awaitMatches(4)
        scenario!!.onActivity { activity ->
            activity.changeReplaceText("$1=")
            activity.replaceAll()
        }
        awaitEditor(sample.replace(Regex("\"(\\w+)\": "), "$1="))
        awaitMatches(0)
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            editor.undo()
            assertEquals(sample, editor.text.toString())
        }
        awaitMatches(4)
    }

    @Test
    fun theShortcutCopiesTheCaretsPathInJson() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        scenario!!.onActivity { activity ->
            val editor = findEditor(activity.window.decorView)!!
            editor.setSelection(0, sample.indexOf("7"))
            assertTrue(activity.dispatchKeyEvent(KeyEvent(0, 0, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_C, 0,
                KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON)))
            val clipboard = activity.getSystemService(ClipboardManager::class.java)
            assertEquals("count", clipboard.primaryClip!!.getItemAt(0).text.toString())
        }
    }

    @Test
    fun externalJsonOpensAtLaunchAndPreservesDraftOnReopenAndRotation() {
        val original = """{"opened": "from a file manager", "unicode": "\u2603"}"""
        val request = associationIntent("external.settings.json", original, "application/json")
        launchExternal(request)
        awaitEditor(original)
        awaitWorkspace { it.documents.size == 2 && it.active.name == "external.settings.json" &&
            it.documents[0].text == sample && it.active.savedText == original }
        onExternalActivity {
            val editor = findEditor(it.window.decorView)!!
            assertTrue(editor.editorLanguage is TextMateLanguage)
            editor.setSelection(0, original.length)
            editor.insertText("\n", 1)
            it.startActivity(request)
        }
        awaitEditor(original + "\n")
        awaitWorkspace { it.documents.size == 2 && it.active.text == original + "\n" }
        assertEquals("Opening and editing must not overwrite the original file", original, associationFixtures.single().readText())
        onExternalActivity { it.selectDocument(1) }
        awaitEditor(sample)
        recreateExternalActivity()
        awaitEditor(sample)
        awaitWorkspace { it.documents.size == 2 && it.activeId == 1L }
    }

    @Test
    fun externalTxtReusesActivityAndRetriesAReadInterruptedByRotation() {
        val original = "Plain text\nSecond line, with a tab:\there\n"
        val request = associationIntent("external.notes.txt", original, "text/plain")
        launchExternal(Intent(context, MainActivity::class.java))
        awaitEditor(sample)
        lateinit var current: MainActivity
        onExternalActivity { current = it; it.startActivity(request) }
        awaitEditor(original)
        onExternalActivity {
            assertSame("Open with must reuse the existing workspace Activity", current, it)
            assertTrue(findEditor(it.window.decorView)!!.editorLanguage is EmptyLanguage)
        }
        awaitWorkspace { it.documents.size == 2 && it.active.name == "external.notes.txt" && it.documents[0].text == sample }

        val waiting = CountDownLatch(1)
        val release = CountDownLatch(1)
        val second = associationIntent("rotation.txt", "Survived rotation", "text/plain")
        try {
            onExternalActivity {
                ViewModelProvider(it)[WorkspaceSession::class.java].fileWorker.execute {
                    waiting.countDown()
                    release.await(8, TimeUnit.SECONDS)
                }
            }
            assertTrue(waiting.await(8, TimeUnit.SECONDS))
            onExternalActivity { it.startActivity(second) }
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            recreateExternalActivity()
        } finally { release.countDown() }
        awaitEditor("Survived rotation")
        awaitWorkspace { it.documents.size == 3 && it.active.name == "rotation.txt" }
        recreateExternalActivity()
        awaitEditor("Survived rotation")
        awaitWorkspace { it.documents.size == 3 }
    }

    private fun associationIntent(name: String, text: String, mime: String): Intent {
        val directory = File(context.filesDir, "association-fixtures").apply { mkdirs() }
        val file = File(directory, name).apply { writeText(text, Charsets.UTF_8) }
        associationFixtures += file
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
        return Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime).setPackage(context.packageName)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    // ActivityScenario tracks the original launch intent and loses lifecycle updates when
    // onNewIntent calls setIntent. Use the lifecycle monitor for external-file launches.
    private fun externalActivity(): MainActivity? = listOf(Stage.RESUMED, Stage.STARTED, Stage.PAUSED)
        .flatMap { ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(it) }
        .filterIsInstance<MainActivity>().firstOrNull()

    private fun onExternalActivity(action: (MainActivity) -> Unit) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            action(requireNotNull(externalActivity()) { "Editor Activity is not running" })
        }
    }

    private fun launchExternal(request: Intent) {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            context.startActivity(Intent(request).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
        }
    }

    private fun recreateExternalActivity() {
        lateinit var previous: MainActivity
        onExternalActivity { previous = it; it.recreate() }
        val deadline = System.currentTimeMillis() + 8000
        while (System.currentTimeMillis() < deadline) {
            var recreated = false
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                recreated = externalActivity()?.let { it !== previous } == true
            }
            if (recreated) return
            Thread.sleep(50)
        }
        fail("Editor Activity was not recreated")
    }

    @Test
    fun displaySettingsPersistAcrossTabsAndRotationWithoutChangingText() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        val document = "    A\n\tB\n     \n"
        scenario!!.onActivity {
            val editor = findEditor(it.window.decorView)!!
            editor.setText(document)
            editor.setSelection(0, 2)
            it.setDisplaySettings(false, true)
            assertFalse(editor.isBlockLineEnabled)
            assertTrue(editor.nonPrintablePaintingFlags and CodeEditor.FLAG_DRAW_LINE_SEPARATOR != 0)
            assertEquals(document, editor.text.toString())
            assertEquals(2, editor.cursor.leftColumn)
            it.newDocument()
        }
        awaitEditor("")
        scenario!!.onActivity {
            val editor = findEditor(it.window.decorView)!!
            assertFalse(editor.isBlockLineEnabled)
            assertTrue(editor.nonPrintablePaintingFlags and CodeEditor.FLAG_DRAW_WHITESPACE_LEADING != 0)
            it.selectDocument(1)
        }
        awaitEditor(document)
        scenario!!.recreate()
        awaitEditor(document)
        for (wrap in listOf(false, true)) {
            scenario!!.onActivity { it.setWordWrap(wrap) }
            val deadline = System.currentTimeMillis() + 8000
            var ready = false
            while (System.currentTimeMillis() < deadline && !ready) {
                scenario!!.onActivity { ready = findEditor(it.window.decorView)!!.isEditable() }
                if (!ready) Thread.sleep(50)
            }
            assertTrue(ready)
            scenario!!.onActivity {
                val editor = findEditor(it.window.decorView)!!
                assertFalse(editor.isBlockLineEnabled)
                // Use an opaque test color so alpha blending/antialiasing cannot mask placement.
                val markerColor = 0xFFFF00FF.toInt()
                editor.colorScheme.setColor(EditorColorScheme.NON_PRINTABLE_CHAR, markerColor)
                val bitmap = Bitmap.createBitmap(editor.width, editor.height, Bitmap.Config.ARGB_8888)
                try {
                    editor.draw(Canvas(bitmap))
                    val from = editor.layout.getCharLayoutOffset(0, 0)[1]
                    val to = editor.layout.getCharLayoutOffset(0, 1)[1]
                    val x = (editor.measureTextRegionOffset() + (from + to) / 2 - editor.offsetX).toInt()
                    val y = (editor.getRowTopOfText(0) + editor.rowHeightOfText / 2f - editor.offsetY).toInt()
                    assertEquals("Whitespace dots align with the first row (wrap=$wrap)",
                        markerColor, bitmap.getPixel(x, y))
                } finally { bitmap.recycle() }
                assertEquals(document, editor.text.toString())
            }
        }
        scenario!!.onActivity { it.setDisplaySettings(true, false) }
        scenario!!.recreate()
        awaitEditor(document)
        scenario!!.onActivity {
            val editor = findEditor(it.window.decorView)!!
            assertTrue(editor.isBlockLineEnabled)
            assertEquals(0, editor.nonPrintablePaintingFlags)
            assertEquals(document, editor.text.toString())
        }
    }

    @Test
    fun everyFontOfTheAppDrawsLinesAsWideAsLetters() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        var before: Typeface? = null
        for (font in EditorFont.entries - EditorFont.Device) {
            scenario!!.onActivity { it.setEditorFont(font) }
            await("the font ${font.label}") { findEditor(it.window.decorView)!!.typefaceText != before }
            scenario!!.onActivity {
                val editor = findEditor(it.window.decorView)!!
                before = editor.typefaceText
                assertEquals(font.label, editor.textPaint.measureText("a"), editor.textPaint.measureText("─"), .01f)
                assertEquals(sample, editor.text.toString())
            }
        }
        val chosen = before
        scenario!!.recreate()
        awaitEditor(sample)
        scenario!!.onActivity { assertEquals(chosen, findEditor(it.window.decorView)!!.typefaceText) }
    }

    @Test
    fun tabSizeUpdatesMeasuredWidthsAndWrappedRowsWithoutChangingDrafts() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        val original = "\tA\n${"\t".repeat(100)}B\n"
        val edited = original.replace("A", "AX")
        scenario!!.onActivity {
            val editor = findEditor(it.window.decorView)!!
            assertEquals(2, editor.tabWidth)
            editor.setText(original)
            editor.setSelection(0, 2)
            editor.insertText("X", 1)
            editor.setSelection(0, 1)
        }
        for (wrap in listOf(false, true)) {
            scenario!!.onActivity { it.setWordWrap(wrap) }
            var narrowRows = 0
            for (size in listOf(1, 4, 8)) {
                scenario!!.onActivity { it.setTabSize(size) }
                awaitEditor(edited)
                scenario!!.onActivity {
                    val editor = findEditor(it.window.decorView)!!
                    assertEquals(size, editor.tabWidth)
                    val begin = editor.layout.getCharLayoutOffset(0, 0)[1]
                    val end = editor.layout.getCharLayoutOffset(0, 1)[1]
                    assertEquals("Tab geometry updates (wrap=$wrap, size=$size)",
                        editor.textPaint.spaceWidth * size, end - begin, .5f)
                    assertEquals(1, editor.cursor.leftColumn)
                    assertTrue(editor.canUndo())
                    if (size == 1) narrowRows = editor.layout.rowCount
                    if (wrap && size == 8) assertTrue("Wider tabs must recompute wrapped rows", editor.layout.rowCount > narrowRows)
                }
            }
        }
        scenario!!.onActivity { it.newDocument() }
        awaitEditor("")
        scenario!!.onActivity {
            assertEquals(8, findEditor(it.window.decorView)!!.tabWidth)
            it.selectDocument(1)
        }
        awaitEditor(edited)
        scenario!!.onActivity {
            val editor = findEditor(it.window.decorView)!!
            editor.undo()
            assertEquals(original, editor.text.toString())
            editor.redo()
            editor.setSelection(0, 1)
        }
        scenario!!.recreate()
        awaitEditor(edited)
        scenario!!.onActivity {
            val editor = findEditor(it.window.decorView)!!
            assertEquals(8, editor.tabWidth)
            assertEquals(1, editor.cursor.leftColumn)
        }
    }

    /** The editor measures a new text in the background, and an edit by the app does not wait for that. */
    @Test
    fun editsRightAfterATextIsSetAreMeasuredToo() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        val line = "some words to wrap ".repeat(20)
        for (lines in listOf(1, 40, 3500)) for (wrap in listOf(false, true)) {
            val text = List(lines) { line }.joinToString("\n")
            scenario!!.onActivity { it.setWordWrap(wrap) }
            repeat(if (lines == 3500) 1 else 5) {
                var expected = ""
                scenario!!.onActivity { activity ->
                    val editor = findEditor(activity.window.decorView)!!
                    editor.setText(text)
                    editor.insertText("X", 1)
                    editor.text.insert(0, 0, "a\nb\n")
                    // As many parts as undoing a big Replace all has.
                    editor.text.beginBatchEdit()
                    repeat(if (lines == 1) 300 else 3) { editor.text.insert(0, 0, "y") }
                    editor.text.endBatchEdit()
                    editor.undo()
                    editor.redo()
                    editor.text.delete(0, editor.text.length / 2)
                    editor.setSelection(editor.text.lineCount - 1, 0)
                    expected = editor.text.toString()
                }
                awaitEditor(expected)
                scenario!!.onActivity { activity ->
                    val editor = findEditor(activity.window.decorView)!!
                    if (!wrap) assertEquals(editor.text.lineCount, editor.layout.rowCount)
                    else assertTrue(editor.layout.rowCount > editor.text.lineCount)
                    val last = editor.layout.getRowAt(editor.layout.rowCount - 1)
                    assertEquals(editor.text.lineCount - 1, last.lineIndex)
                    assertEquals(editor.text.getColumnCount(last.lineIndex), last.endColumn)
                    // Measured, edits are followed line by line again.
                    editor.insertText("\nZ", 2)
                    assertEquals(editor.text.lineCount - 1, editor.layout.getRowAt(editor.layout.rowCount - 1).lineIndex)
                }
            }
        }
    }

    @Test
    fun fullScreenSurvivesRecreationAndRestoresSystemBarBehaviorWhenDisabled() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        var previousBehavior = 0
        var previousCaption = 0
        var sameEditor: CodeEditor? = null
        val edited = sample + " "
        scenario!!.onActivity {
            assertFalse(preferences.getBoolean("fullScreen", false))
            val view = it.window.decorView
            previousBehavior = WindowInsetsControllerCompat(it.window, view).systemBarsBehavior
            if (Build.VERSION.SDK_INT >= 35) previousCaption =
                (it.window.insetsController?.systemBarsAppearance ?: 0) and
                    WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND
            val editor = findEditor(view)!!
            sameEditor = editor
            editor.setSelection(0, sample.length)
            editor.insertText(" ", 1)
            it.setFullScreen(true)
        }
        fun awaitBars(enabled: Boolean) {
            val deadline = System.currentTimeMillis() + 8000
            var observed = ""
            while (System.currentTimeMillis() < deadline) {
                var ready = false
                scenario!!.onActivity {
                    val behavior = WindowInsetsControllerCompat(it.window, it.window.decorView).systemBarsBehavior
                    val expected = if (enabled) WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE else previousBehavior
                    val caption = if (Build.VERSION.SDK_INT >= 35)
                        (it.window.insetsController?.systemBarsAppearance ?: 0) and
                            WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND else 0
                    val expectedCaption = if (enabled && Build.VERSION.SDK_INT >= 35)
                        WindowInsetsController.APPEARANCE_TRANSPARENT_CAPTION_BAR_BACKGROUND else previousCaption
                    val editor = findEditor(it.window.decorView)!!
                    val location = IntArray(2).also(editor::getLocationInWindow)
                    val content = it.findViewById<View>(android.R.id.content)
                    val contentLocation = IntArray(2).also(content::getLocationInWindow)
                    // Immersive content fills the activity's content area. A freeform DeX
                    // window still owns its caption above that area; a maximized one does not.
                    val fillsWindow = !enabled || (location[1] == contentLocation[1] && editor.height == content.height)
                    observed = "behavior=$behavior/$expected caption=$caption/$expectedCaption editorY=${location[1]} " +
                        "editorHeight=${editor.height} contentY=${contentLocation[1]} contentHeight=${content.height}"
                    ready = (Build.VERSION.SDK_INT < 30 || behavior == expected) && caption == expectedCaption && fillsWindow
                }
                if (ready) return
                Thread.sleep(50)
            }
            fail("Full screen did not settle (enabled=$enabled): $observed")
        }
        awaitBars(true)
        scenario!!.onActivity {
            assertTrue(preferences.getBoolean("fullScreen", false))
            val editor = findEditor(it.window.decorView)!!
            assertSame(sameEditor, editor)
            assertEquals(edited, editor.text.toString())
            assertTrue(editor.canUndo())
        }
        scenario!!.recreate()
        awaitEditor(edited)
        awaitBars(true)
        scenario!!.onActivity { it.setFullScreen(false) }
        awaitBars(false)
        scenario!!.onActivity {
            assertFalse(preferences.getBoolean("fullScreen", true))
            assertEquals(edited, findEditor(it.window.decorView)!!.text.toString())
        }
    }

    @Test
    fun scrollingMarginsPreserveTextAndTouchCoordinatesWithAndWithoutWrapping() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
        awaitEditor(sample)
        val document = (0 until 100).joinToString("\n") { "{\"row\":$it,\"text\":\"${"x".repeat(160)}\"}" }
        scenario!!.onActivity { findEditor(it.window.decorView)!!.setText(document) }
        for (wrap in listOf(false, true)) {
            scenario!!.onActivity { findEditor(it.window.decorView)!!.setWordwrap(wrap) }
            val deadline = System.currentTimeMillis() + 8000
            var ready = false
            while (System.currentTimeMillis() < deadline && !ready) {
                scenario!!.onActivity {
                    val editor = findEditor(it.window.decorView)!!
                    ready = editor.height > 0 && editor.isEditable()
                }
                if (!ready) Thread.sleep(50)
            }
            assertTrue("Wrapped layout must finish", ready)
            scenario!!.onActivity {
                val editor = findEditor(it.window.decorView)!!
                val inset = editor.getRowTop(0)
                assertEquals(document, editor.text.toString())
                assertEquals(100, editor.text.lineCount)
                assertTrue("First line clears the 80 dp logo", inset > 80 * editor.dpUnit)
                assertEquals(inset.toFloat(), editor.layout.getCharLayoutOffset(0, 0)[0] - editor.rowHeight, .1f)
                assertEquals(editor.layout.rowCount * editor.rowHeight + inset * 2, editor.layout.layoutHeight)

                fun checkTouch(line: Int) {
                    val offset = editor.layout.getCharLayoutOffset(line, 5)
                    val point = editor.getPointPositionOnScreen(
                        editor.measureTextRegionOffset() + offset[1] - editor.offsetX,
                        offset[0] - editor.rowHeight / 2f - editor.offsetY)
                    assertEquals("Inset-aware touched line", line, IntPair.getFirst(point))
                    assertEquals("Inset-aware touched column", 5, IntPair.getSecond(point))
                }
                val max = editor.scrollMaxY
                editor.scroller.startScroll(0, 0, 0, 0, 0)
                editor.scroller.abortAnimation()
                checkTouch(0)
                editor.scroller.startScroll(0, 0, 0, max, 0)
                editor.scroller.abortAnimation()
                assertEquals("Equal trailing margin at the scroll limit", (editor.height - inset).toFloat(),
                    editor.layout.getCharLayoutOffset(99, document.substringAfterLast('\n').length)[0] - editor.offsetY, .1f)
                checkTouch(99)
            }
        }
    }

    /** Where something with this text or description is, in any window of the app, menus included. */
    private fun InsetCodeEditor.popup() = getComponent(EditorTextActionWindow::class.java)

    private fun <T : Any> inEditor(look: (InsetCodeEditor) -> T): T {
        lateinit var seen: T
        scenario!!.onActivity { seen = look(findEditor(it.window.decorView) as InsetCodeEditor) }
        return seen
    }

    private fun View.onScreen() = IntArray(2).also(::getLocationOnScreen).let { Rect(it[0], it[1], it[0] + width, it[1] + height) }

    /** The rows of the selection on the screen. */
    private fun selectedRows(): IntRange = inEditor { editor ->
        val top = IntArray(2).also(editor::getLocationOnScreen)[1] - editor.offsetY
        val cursor = editor.cursor
        top + editor.layout.getCharLayoutOffset(cursor.leftLine, cursor.leftColumn)[0].toInt() - editor.rowHeight..
            top + editor.layout.getCharLayoutOffset(cursor.rightLine, cursor.rightColumn)[0].toInt()
    }

    /** Where the selection popup is on the screen, once it is at rest. */
    private fun awaitPopup(): Rect {
        val deadline = System.currentTimeMillis() + 15000
        var last: Rect? = null
        while (System.currentTimeMillis() < deadline) {
            val now = inEditor { if (it.popup().isShowing) it.popup().view.onScreen() else Rect() }
            if (!now.isEmpty && now == last) return now
            last = now
            Thread.sleep(300)
        }
        throw AssertionError("The popup is not at rest: $last")
    }

    /** Where a button of the popup is. The accessibility tree still has it where it was before the popup moved. */
    private fun popupButton(label: String): Rect {
        awaitPopup()
        return inEditor { editor ->
            val found = arrayListOf<View>()
            editor.popup().view.findViewsWithText(found, label, View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION)
            found.single { it.contentDescription == label }.onScreen()
        }
    }

    private fun onScreen(label: String): Rect? {
        fun find(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
            if (node == null || node.text?.toString() == label || node.contentDescription?.toString() == label) return node
            for (index in 0 until node.childCount) find(node.getChild(index))?.let { return it }
            return null
        }
        return InstrumentationRegistry.getInstrumentation().uiAutomation.windows
            .firstNotNullOfOrNull { window -> find(window.root?.takeIf { it.packageName?.toString() == context.packageName }) }
            ?.let { node -> Rect().also(node::getBoundsInScreen) }
    }

    private fun awaitOnScreen(label: String): Rect {
        val deadline = System.currentTimeMillis() + 8000
        while (System.currentTimeMillis() < deadline) {
            onScreen(label)?.let { return it }
            Thread.sleep(50)
        }
        throw AssertionError("Not on the screen: $label")
    }

    /** Where the preview draws the [nth] such [word] of one of its texts, once it is at rest there. */
    private fun awaitInPreview(word: String, nth: Int): Rect {
        fun find(): Rect? {
            val windows = InstrumentationRegistry.getInstrumentation().uiAutomation.windows
            val preview = windows.firstNotNullOfOrNull { window -> window.root?.let { find(it) { node -> node.contentDescription?.toString() == "Markdown view" } } }
            for (node in preview?.let(::all).orEmpty()) {
                val text = node.text?.toString() ?: continue
                var start = -1
                repeat(nth) { start = if (it > 0 && start < 0) -1 else text.indexOf(word, start + 1) }
                if (start < 0) continue
                val key = AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_KEY
                node.refreshWithExtraData(key, Bundle().apply {
                    putInt(AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_START_INDEX, start)
                    putInt(AccessibilityNodeInfo.EXTRA_DATA_TEXT_CHARACTER_LOCATION_ARG_LENGTH, word.length)
                })
                @Suppress("DEPRECATION")
                val places = node.extras.getParcelableArray(key)?.filterIsInstance<RectF>()?.takeIf { it.size == word.length } ?: continue
                return Rect().also { places.reduce { whole, next -> RectF(whole).apply { union(next) } }.round(it) }
            }
            return null
        }
        // On a slow emulator the preview can take 10 s to be there.
        val deadline = System.currentTimeMillis() + 30000
        var last: Rect? = null
        while (System.currentTimeMillis() < deadline) {
            val now = find()
            if (now != null && now == last) return now
            last = now
            Thread.sleep(300)
        }
        throw AssertionError("Not in the preview: $word")
    }

    private fun awaitOffScreen(label: String) {
        val deadline = System.currentTimeMillis() + 8000
        while (System.currentTimeMillis() < deadline) {
            if (onScreen(label) == null) return
            Thread.sleep(50)
        }
        fail("Still on the screen: $label")
    }

    private fun clearWorkspace() {
        for (name in listOf("workspace.json", "workspace.json.bak", "workspace.json.new")) {
            File(context.filesDir, name).delete()
        }
    }

    private fun awaitWorkspace(predicate: (Workspace) -> Boolean) {
        // AtomicFile.openRead() deletes .new; polling it during an autosave can discard that write.
        // Observe the atomically published base file without invoking recovery or mutating storage.
        val file = File(context.filesDir, "workspace.json")
        val deadline = System.currentTimeMillis() + 8000
        while (System.currentTimeMillis() < deadline) {
            if (runCatching { predicate(WorkspaceCodec.decode(file.readText(Charsets.UTF_8))) }.getOrDefault(false)) return
            Thread.sleep(50)
        }
        fail("Workspace was not saved: ${runCatching { file.readText(Charsets.UTF_8) }.getOrNull()}")
    }

    private fun awaitEditor(text: String) {
        val deadline = System.currentTimeMillis() + 8000
        while (System.currentTimeMillis() < deadline) {
            var found = false
            val activityScenario = scenario
            if (activityScenario != null) activityScenario.onActivity { activity ->
                found = findEditor(activity.window.decorView)?.let {
                    it.text.toString() == text && it.isEditable() && it.width > 0 && it.height > 0
                } == true
            } else InstrumentationRegistry.getInstrumentation().runOnMainSync {
                found = externalActivity()?.let { findEditor(it.window.decorView) }?.let {
                    it.text.toString() == text && it.isEditable() && it.width > 0 && it.height > 0
                } == true
            }
            if (found) return
            Thread.sleep(50)
        }
        fail("Active editor did not contain the expected text")
    }

    private fun findEditor(view: View): CodeEditor? {
        if (view is CodeEditor) return view
        if (view is ViewGroup) for (index in 0 until view.childCount) {
            findEditor(view.getChildAt(index))?.let { return it }
        }
        return null
    }
}
