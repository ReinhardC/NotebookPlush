package com.notebookplush

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.KeyEvent
import android.provider.OpenableColumns
import android.provider.Settings
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material.AlertDialog
import androidx.compose.material.Text
import androidx.compose.material.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.IntentCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import com.notebookplush.model.taskMark
import com.notebookplush.model.turnedMark
import com.notebookplush.model.BaseColor
import com.notebookplush.model.DefaultBarOpacity
import com.notebookplush.model.usableBaseColor
import com.notebookplush.model.Document
import com.notebookplush.model.EditorFont
import com.notebookplush.model.EvenSplit
import com.notebookplush.model.ImageAccess
import com.notebookplush.model.JsonFormat
import com.notebookplush.model.LineCommand
import com.notebookplush.model.LocalImages
import com.notebookplush.model.NewFile
import com.notebookplush.model.PreviewMode
import com.notebookplush.model.RecentFile
import com.notebookplush.model.SettingDefaults
import com.notebookplush.model.SourceWord
import com.notebookplush.model.TextEncoding
import com.notebookplush.model.ToolbarButton
import com.notebookplush.model.SelectionPopupButton
import com.notebookplush.model.MarkdownFormat
import com.notebookplush.model.decodePopupButtons
import com.notebookplush.model.encodePopupButtons
import com.notebookplush.model.Workspace
import com.notebookplush.model.decodeToolbarButtons
import com.notebookplush.model.forgetRecent
import com.notebookplush.model.formatJson
import com.notebookplush.model.jsonPath
import com.notebookplush.model.recordRecent
import com.notebookplush.model.encodeToolbarButtons
import com.notebookplush.model.usableEditorFont
import com.notebookplush.model.usableOpacity
import com.notebookplush.model.usableTextScale
import com.notebookplush.model.paneShare
import com.notebookplush.model.textChange
import com.notebookplush.storage.DocumentFolder
import com.notebookplush.storage.FileNow
import com.notebookplush.storage.OutsideChange
import com.notebookplush.storage.RecentFilesCodec
import com.notebookplush.storage.TextCodec
import com.notebookplush.storage.WorkspaceSession
import com.notebookplush.storage.checkFile
import com.notebookplush.storage.fileNow
import com.notebookplush.storage.TextTypes
import com.notebookplush.storage.fileEnding
import com.notebookplush.storage.mimeType
import com.notebookplush.storage.saveType
import com.notebookplush.storage.outsideChange
import com.notebookplush.storage.shareCopy
import com.notebookplush.storage.sharedText
import com.notebookplush.ui.PreviewLink
import com.notebookplush.update.UpdatesDialog
import com.notebookplush.update.UpdatesViewModel
import com.notebookplush.ui.EditorTypefaces
import com.notebookplush.ui.ImmersiveSystemBars
import com.notebookplush.ui.MarkdownActionWindow
import com.notebookplush.ui.applyLineCommand
import com.notebookplush.ui.clipboardPicture
import com.notebookplush.ui.insertPicture
import com.notebookplush.ui.readPastedPicture
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.event.PublishSearchResultEvent
import io.github.rosemoe.sora.event.SelectionChangeEvent
import io.github.rosemoe.sora.event.TextSizeChangeEvent
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.EditorSearcher
import io.github.rosemoe.sora.widget.InsetCodeEditor
import io.github.rosemoe.sora.widget.component.EditorTextActionWindow
import io.github.rosemoe.sora.widget.subscribeAlways
import kotlin.math.roundToInt
import java.io.File
import java.nio.charset.CharacterCodingException
import java.util.regex.PatternSyntaxException

class MainActivity : ComponentActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private val session: WorkspaceSession by viewModels()
    private val fileWorker get() = session.fileWorker
    private val store get() = session.store
    private val updates: UpdatesViewModel by viewModels()
    private var workspace: Workspace
        get() = session.workspace
        set(value) { session.workspace = value }
    private var savedWorkspace: Workspace?
        get() = session.savedWorkspace
        set(value) { session.savedWorkspace = value }
    private var saveStatus: String
        get() = session.saveStatus
        set(value) { session.saveStatus = value }
    private var position by mutableStateOf("Ln 1, Col 1")
    private var lineCount by mutableStateOf(1)
    private var goToLineRequest by mutableStateOf(0)
    private var canUndo by mutableStateOf(false)
    private var canRedo by mutableStateOf(false)
    private var editorFont by mutableStateOf(SettingDefaults.Font)
    private val typefaces by lazy { EditorTypefaces(applicationContext) }
    private val fontFamilies = mutableMapOf<EditorFont, FontFamily>()
    private var wordWrap by mutableStateOf(false)
    private var toolbarButtons by mutableStateOf(SettingDefaults.ToolbarButtons)
    private var selectionPopupButtons by mutableStateOf(SettingDefaults.SelectionPopupButtons)
    private var markdownPopupButtons by mutableStateOf(SettingDefaults.MarkdownPopupButtons)
    /** Opened or saved, newest first. */
    private var recentFiles by mutableStateOf(emptyList<RecentFile>())
    private var showLogo by mutableStateOf(true)
    private var markdownReference by mutableStateOf(SettingDefaults.MarkdownReference)
    private var previewFitWidth by mutableStateOf(false)
    private var previewBlackOnWhite by mutableStateOf(false)
    private var baseColor by mutableStateOf(SettingDefaults.UiColor)
    private var barOpacity by mutableStateOf(DefaultBarOpacity)
    private var previewSplit by mutableStateOf(EvenSplit)
    private var showIndentGuides by mutableStateOf(true)
    private var showWhitespace by mutableStateOf(false)
    private var aimPoint by mutableStateOf(SettingDefaults.AimPoint)
    private var fullScreen by mutableStateOf(false)
    private var tabSize by mutableStateOf(2)
    /** How large the last pinch left the text, in any tab, as a multiple of the size it starts with. */
    private var textScale = 1f
    /** For Markdown tabs: source only, source with the rendered preview, or the preview alone. */
    private var previewMode by mutableStateOf(PreviewMode.Split)
    /** Whether the app may read shared storage, for the preview's pictures; looked up again on every return to the app. */
    private var filesAccess by mutableStateOf(false)
    /** "Not now" to the preview's request for that access. */
    private var imagesDeclined by mutableStateOf(false)
    /** Null while the search bar is closed. */
    private var searchQuery by mutableStateOf<String?>(null)
    private var searchStatus by mutableStateOf("")
    private var matchCount by mutableStateOf(0)
    private var searchFocusRequest by mutableStateOf(0)
    /** Set when the query changes, so the next result jumps to the nearest match. */
    private var jumpToMatch = false
    /** Set along with it when search opens: the text stays in place, so only a match in view is selected. */
    private var stayInPlace = false
    /** Null while the replace row is closed. */
    private var replaceText by mutableStateOf<String?>(null)
    private var replaceFocusRequest by mutableStateOf(0)
    /**
     * After a replacement Sora re-runs the search on a background thread; the step to the
     * next (true) or previous (false) match waits here, with its editor, for those results.
     */
    private var pendingReplaceStep: Pair<CodeEditor, Boolean>? = null
    private var matchCase by mutableStateOf(false)
    private var wholeWord by mutableStateOf(false)
    /** Off only for the search that is open, for a selection that is no whole word. Closing the search turns it on again. */
    private var wholeWordPaused = false
    private var byRegex by mutableStateOf(false)
    /** The query as a regular expression, or else what is wrong with it as one. Both are null for a plain search. */
    private var regex: RegexSearch? = null
    private var regexProblem: String? = null
    /** Newest first, for each field's history popup. */
    private var findHistory by mutableStateOf(emptyList<String>())
    private var replaceHistory by mutableStateOf(emptyList<String>())
    /** What each field held when last closed, so reopening it brings the text back. */
    private var searchDraft = ""
    private var replaceDraft = ""
    private data class TabCloseRequest(val documents: List<Document>, val keepId: Long?,
        val onClosed: (Long) -> Unit = {})
    private var closing by mutableStateOf<TabCloseRequest?>(null)
    /** Tabs whose file another app changed while they have text of their own. */
    private var changedFiles by mutableStateOf(emptySet<Long>())
    /** Tabs whose file could not be read when last looked at; their text may be all there is of it. */
    private var unreachableFiles by mutableStateOf(emptySet<Long>())
    /** One of [changedFiles], while the question which text is to stay is up. */
    private var askingAbout by mutableStateOf<Long?>(null)
    /** Tabs whose file is being looked at. */
    private val checking = mutableSetOf<Long>()
    private val restoreError get() = session.restoreError
    private val editors = mutableMapOf<Long, CodeEditor>()
    private var intentHandled = false
    private var exportDocument: Document?
        get() = session.exportDocument
        set(value) { session.exportDocument = value }
    private val save = Runnable { saveWorkspace() }
    private val openFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { keepAccess(uri); readDocument(uri) }
    }
    private val saveAs = registerForActivityResult(object : ActivityResultContracts.CreateDocument("text/plain") {
        override fun createIntent(context: Context, input: String): Intent =
            super.createIntent(context, input).setType(saveType(input, MimeTypeMap.getSingleton()::getMimeTypeFromExtension))
    }) { uri ->
        val exported = exportDocument
        if (uri != null && exported != null) { keepAccess(uri); writeDocument(uri, exported, overwrite = true) }
        exportDocument = null
    }

    /** Android 10 and earlier grant storage access in a dialog; later versions on a settings page. */
    private val storagePermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) {
        filesAccess = DocumentFolder.hasAccess(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intentHandled = savedInstanceState?.getBoolean("intentHandled") ?: false
        searchQuery = savedInstanceState?.getString("searchQuery")
        replaceText = savedInstanceState?.getString("replaceText")
        enableEdgeToEdge()
        editorFont = usableEditorFont(getSharedPreferences("notebook", MODE_PRIVATE).getString("font", null))
        wordWrap = getSharedPreferences("notebook", MODE_PRIVATE).getBoolean("wrap", SettingDefaults.WordWrap)
        toolbarButtons = getSharedPreferences("notebook", MODE_PRIVATE).let { prefs ->
            decodeToolbarButtons(prefs.getString("toolbarButtons", null), prefs.getBoolean("showRedo", false))
        }
        getSharedPreferences("notebook", MODE_PRIVATE).let { prefs ->
            selectionPopupButtons = decodePopupButtons(prefs.getString("selectionPopupButtons", null),
                SelectionPopupButton.entries, SettingDefaults.SelectionPopupButtons)
            markdownPopupButtons = decodePopupButtons(prefs.getString("markdownPopupButtons", null),
                MarkdownFormat.entries, SettingDefaults.MarkdownPopupButtons)
        }
        showLogo = getSharedPreferences("notebook", MODE_PRIVATE).getBoolean("showLogo", SettingDefaults.ShowLogo)
        markdownReference = getSharedPreferences("notebook", MODE_PRIVATE).getBoolean("markdownReference", SettingDefaults.MarkdownReference)
        previewFitWidth = getSharedPreferences("notebook", MODE_PRIVATE).getBoolean("previewFitWidth", SettingDefaults.PreviewFitWidth)
        previewBlackOnWhite = getSharedPreferences("notebook", MODE_PRIVATE).getBoolean("previewBlackOnWhite", SettingDefaults.PreviewBlackOnWhite)
        baseColor = getSharedPreferences("notebook", MODE_PRIVATE).let { prefs ->
            usableBaseColor(prefs.getInt("uiHue", SettingDefaults.UiColor.hue), prefs.getInt("uiSaturation", SettingDefaults.UiColor.saturation))
        }
        barOpacity = usableOpacity(getSharedPreferences("notebook", MODE_PRIVATE).getFloat("barOpacity", SettingDefaults.BarOpacity))
        previewSplit = paneShare(getSharedPreferences("notebook", MODE_PRIVATE).getFloat("previewSplit", EvenSplit))
        showIndentGuides = getSharedPreferences("notebook", MODE_PRIVATE).getBoolean("indentGuides", SettingDefaults.IndentGuides)
        showWhitespace = getSharedPreferences("notebook", MODE_PRIVATE).getBoolean("whitespace", SettingDefaults.Whitespace)
        aimPoint = getSharedPreferences("notebook", MODE_PRIVATE).getBoolean("aimPoint", SettingDefaults.AimPoint)
        fullScreen = getSharedPreferences("notebook", MODE_PRIVATE).getBoolean("fullScreen", SettingDefaults.FullScreen)
        tabSize = getSharedPreferences("notebook", MODE_PRIVATE).getInt("tabSize", SettingDefaults.TabSize).coerceIn(1, 8)
        textScale = usableTextScale(getSharedPreferences("notebook", MODE_PRIVATE).getFloat("textScale", 1f))
        getSharedPreferences("notebook", MODE_PRIVATE).let { prefs ->
            previewMode = prefs.getString("previewMode", null)
                ?.let { saved -> PreviewMode.entries.firstOrNull { it.name == saved } } ?: PreviewMode.Split
            imagesDeclined = prefs.getBoolean("imagesDeclined", false)
            matchCase = prefs.getBoolean("matchCase", false)
            wholeWord = prefs.getBoolean("wholeWord", false)
            byRegex = prefs.getBoolean("searchRegex", false)
            readRegex()
            findHistory = SearchHistory.decode(prefs.getString("findHistory", null))
            recentFiles = RecentFilesCodec.decode(prefs.getString("recentFiles", null))
            replaceHistory = SearchHistory.decode(prefs.getString("replaceHistory", null))
            searchDraft = prefs.getString("searchDraft", "").orEmpty()
            replaceDraft = prefs.getString("replaceDraft", "").orEmpty()
        }
        Highlighting.initialize(applicationContext)
        setContent {
            // Keep full screen at the root, across file tabs, Settings, and overlays.
            if (fullScreen) ImmersiveSystemBars(window)
            val updateState by updates.state.collectAsState()
            val automaticUpdates by updates.automaticChecks.collectAsState()
            // Only a Markdown tab with its preview up has pictures to find.
            val active = workspace.active
            val previewing = active.isMarkdown && previewMode != PreviewMode.Off
            val activeFile = remember(active.sourceUri, previewing) {
                if (previewing) active.sourceUri?.let { DocumentFolder.candidate(this, Uri.parse(it)) } else null
            }
            val localImages = remember(activeFile, filesAccess, imagesDeclined) { localImages(activeFile) }
            App(
                workspace = workspace, saveStatus = saveStatus, position = position,
                canUndo = canUndo, canRedo = canRedo, wordWrap = wordWrap,
                editorFont = editorFont, onEditorFontChanged = { setEditorFont(it) },
                fontFamily = { font -> fontFamilies.getOrPut(font) { FontFamily(typefaces[font]) } },
                showIndentGuides = showIndentGuides, showWhitespace = showWhitespace,
                onIndentGuidesChanged = { setDisplaySettings(it, showWhitespace) },
                onWhitespaceChanged = { setDisplaySettings(showIndentGuides, it) },
                fullScreen = fullScreen, onFullScreenChanged = { setFullScreen(it) },
                tabSize = tabSize, onTabSizeChanged = { setTabSize(it) },
                aimPoint = aimPoint.takeIf { Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q }, onAimPointChanged = { setAimPoint(it) },
                automaticUpdates = automaticUpdates, onAutomaticUpdatesChanged = { updates.setAutomaticChecks(it) },
                updateCheckReady = updateState.initialized && !updateState.busy,
                onCheckUpdates = { updates.check() },
                previewMode = previewMode, onPreviewModeChanged = { setPreviewMode(it) },
                localImages = localImages, onAllowLocalImages = { allowLocalImages() },
                onDeclineLocalImages = { declineLocalImages() },
                onTask = { turnTask(it) },
                onWord = { selectWord(it) },
                onUndo = { activeEditor()?.undo(); refreshEditorState() },
                onRedo = { activeEditor()?.redo(); refreshEditorState() },
                onWrapChanged = { setWordWrap(it) },
                toolbarButtons = toolbarButtons, onToolbarButtonsChanged = { changeToolbarButtons(it) },
                selectionPopupButtons = selectionPopupButtons, onSelectionPopupButtonsChanged = { changeSelectionPopupButtons(it) },
                markdownPopupButtons = markdownPopupButtons, onMarkdownPopupButtonsChanged = { changeMarkdownPopupButtons(it) },
                lineCount = lineCount, onGoToLine = { goToLine(it) }, goToLineRequest = goToLineRequest,
                onFormatJson = { formatActiveJson() },
                jsonPath = { activeJsonPath() }, onCopyJsonPath = { copyJsonPath() },
                onEncodingChanged = { id, encoding -> setEncoding(id, encoding) },
                onReloadAs = { id, encoding -> reloadDocument(id, encoding) },
                showLogo = showLogo, onShowLogoChanged = { setShowLogo(it) },
                markdownReference = markdownReference, onMarkdownReferenceChanged = { setMarkdownReference(it) },
                previewFitWidth = previewFitWidth, onPreviewFitWidthChanged = { setPreviewFitWidth(it) },
                previewBlackOnWhite = previewBlackOnWhite, onPreviewBlackOnWhiteChanged = { setPreviewBlackOnWhite(it) },
                baseColor = baseColor, onBaseColorChanged = { setBaseColor(it) },
                barOpacity = barOpacity, onBarOpacityChanged = { setBarOpacity(it) },
                previewSplit = previewSplit, onPreviewSplitChanged = { setPreviewSplit(it) },
                onOpen = { openFile.launch(TextTypes) },
                recentFiles = recentFiles,
                onOpenRecent = { readDocument(Uri.parse(it.uri)) },
                onForgetRecent = { file -> changeRecentFiles(forgetRecent(recentFiles, file.uri)) },
                onSave = { saveDocument() },
                onSaveAs = { saveDocumentAs() },
                onShare = { shareDocument() },
                onNew = { newDocument(it) }, onSelect = { selectDocument(it); askAboutChange(it) },
                onMove = { id, place -> change(workspace.move(id, place)) },
                changedFiles = changedFiles, unreachableFiles = unreachableFiles,
                onCloseTabs = { ids, keepId, onClosed -> requestCloseTabs(ids, keepId, onClosed) },
                onRename = { id, name -> renameDocument(id, name) },
                onReload = { reloadDocument(it) },
                searchQuery = searchQuery, searchStatus = searchStatus,
                onSearchChanged = { setSearchQuery(it) },
                searchFocusRequest = searchFocusRequest,
                onSearchNext = { findMatch(forward = true, focusEditor = it) },
                onSearchPrevious = { findMatch(forward = false, focusEditor = it) },
                replaceText = replaceText,
                onReplaceChanged = { changeReplaceText(it) },
                onOpenReplace = { openReplace() },
                replaceFocusRequest = replaceFocusRequest,
                onReplaceNext = { replaceMatch(forward = true, focusEditor = it) },
                onReplacePrevious = { replaceMatch(forward = false, focusEditor = it) },
                matchCount = matchCount, onReplaceAll = { replaceAll() },
                matchCase = matchCase, onMatchCaseChanged = { setSearchOptions(it, wholeWord, byRegex) },
                wholeWord = wholeWord, onWholeWordChanged = { setSearchOptions(matchCase, it, byRegex) },
                byRegex = byRegex, onByRegexChanged = { setSearchOptions(matchCase, wholeWord, it) },
                findHistory = findHistory, replaceHistory = replaceHistory,
                onDeleteFindHistory = { value -> findHistory = SearchHistory.remove(findHistory, value); saveHistories() },
                onDeleteReplaceHistory = { value -> replaceHistory = SearchHistory.remove(replaceHistory, value); saveHistories() },
                closing = closing?.documents,
                onCancelClose = { cancelCloseTabs() },
                onConfirmClose = { confirmCloseTabs() },
                editor = { modifier, dark, underToolbar ->
                    val barColor = toolbarColor(barOpacity).toArgb()
                    key(workspace.activeId) {
                        AndroidView(
                            modifier = modifier,
                            factory = { context ->
                                val document = workspace.active
                                editors.getOrPut(document.id) {
                                    InsetCodeEditor(context).apply {
                                        contentDescription = "Code editor"
                                        // The file bar (52dp) and bottom toolbar (46dp) in App overlay the editor.
                                        obscuredTop = barHeight(52)
                                        obscuredBottom = if (underToolbar) bottomBarsHeight() else 0
                                        // Several of the fonts would draw != or -> as one sign, unlike what is typed.
                                        isLigatureEnabled = false
                                        typefaceText = typefaces[editorFont]
                                        typefaceLineNumber = typefaces[editorFont]
                                        setTextSizePx(startingTextSize() * textScale)
                                        isLineNumberEnabled = true
                                        applyDisplaySettings(this)
                                        setWordwrap(wordWrap)
                                        Highlighting.applyTheme(this, dark, baseColor)
                                        grammar = Highlighting.grammar(document)
                                        // The selection popup, with Markdown formatting for Markdown tabs.
                                        replaceComponent(EditorTextActionWindow::class.java,
                                            MarkdownActionWindow(this).apply {
                                                markdown = document.isMarkdown
                                                json = document.isJson
                                                selectionButtons = selectionPopupButtons
                                                markdownButtons = markdownPopupButtons
                                                onFindSelection = { findSelection(it) }
                                                onCopyJsonPath = { copyJsonPath() }
                                            })
                                        pastePicture = { pastePicture(this, document.id) }
                                        setText(document.text)
                                        val line = document.cursorLine.coerceIn(0, text.lineCount - 1)
                                        setSelection(line, document.cursorColumn.coerceIn(0, text.getColumnCount(line)))
                                        subscribeAlways<ContentChangeEvent> {
                                            change(workspace.update(document.id) { it.copy(text = text.toString()) })
                                            post { refreshEditorState() }
                                        }
                                        subscribeAlways<SelectionChangeEvent> { refreshEditorState() }
                                        subscribeAlways<PublishSearchResultEvent> { onSearchResults(this) }
                                        subscribeAlways<TextSizeChangeEvent> { textScale = it.newTextSize / startingTextSize() }
                                        applySearch(this)
                                    }
                                }.also { (it as? InsetCodeEditor)?.takeTextSize(startingTextSize() * textScale) }
                            },
                            update = { view ->
                                (view as? InsetCodeEditor)?.obscuredBottom = if (underToolbar) bottomBarsHeight() else 0
                                (view as? InsetCodeEditor)?.barColor = barColor
                                (view as? InsetCodeEditor)?.takeTypeface(typefaces[editorFont])
                                applyDisplaySettings(view)
                                view.setWordwrap(wordWrap)
                                Highlighting.applyTheme(view, dark, baseColor)
                                view.post { refreshEditorState() }
                            },
                        )
                    }
                },
                sourcePane = { (editors[it] as? InsetCodeEditor)?.pane },
                previewLink = previewLink,
                overlays = {
                    UpdatesDialog(updates)
                    workspace.documents.firstOrNull { it.id == askingAbout && it.id in changedFiles }?.let { document ->
                        AlertDialog(
                            onDismissRequest = { askingAbout = null },
                            title = { Text("${document.name.ifBlank { "untitled.json" }} was changed outside") },
                            text = { Text("Another app has changed this file since it was opened or saved here. Reload takes " +
                                "the file\u2019s text, Overwrite puts the text of this tab in the file, and Save as keeps both.") },
                            confirmButton = {
                                TextButton(onClick = { askingAbout = null; saveDocumentAs(document) }) { Text("Save as") }
                                TextButton(onClick = { askingAbout = null; overwriteDocument(document.id) }) { Text("Overwrite") }
                                TextButton(onClick = { askingAbout = null; reloadDocument(document.id) }) { Text("Reload") }
                            },
                            dismissButton = { TextButton(onClick = { askingAbout = null }) { Text("Not now") } },
                        )
                    }
                    restoreError?.let { message -> AlertDialog(
                        onDismissRequest = {}, title = { Text("Workspace recovery") }, text = { Text(message) },
                        confirmButton = { TextButton(onClick = { finish() }) { Text("Close app") } },
                    ) }
                },
            )
            LaunchedEffect(updateState.initialized, updateState.busy, automaticUpdates) { updates.checkAtStartup() }
        }
        if (!intentHandled) openIntent(intent)
    }

    /**
     * Hardware keyboard shortcuts (DeX), handled before the focused view so they work from
     * both the editor and the search field: Ctrl+S save, Ctrl+Shift+S save as, Ctrl+F search, Ctrl+H replace,
     * F3 / Shift+F3 next / previous match, Ctrl+G go to line, and in a JSON tab Ctrl+Shift+C copy path.
     * In the editor alone: Ctrl+D duplicate line, Ctrl+Shift+K delete line.
     */
    // androidx.core's ComponentActivity marks its override of the public Activity method @RestrictTo,
    // which lint reports for every subclass override; overriding it here is intended.
    @SuppressLint("RestrictedApi")
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && restoreError == null && handleShortcut(event)) return true
        return super.dispatchKeyEvent(event)
    }

    private fun handleShortcut(event: KeyEvent): Boolean {
        val ctrl = event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed
        val plain = !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed
        when {
            ctrl && event.keyCode == KeyEvent.KEYCODE_S -> {
                if (event.repeatCount == 0) { if (event.isShiftPressed) saveDocumentAs() else saveDocument() }
            }
            ctrl && !event.isShiftPressed && event.keyCode == KeyEvent.KEYCODE_F -> {
                if (event.repeatCount == 0) openSearch()
            }
            ctrl && !event.isShiftPressed && event.keyCode == KeyEvent.KEYCODE_H -> {
                if (event.repeatCount == 0) openReplace(fromKeyboard = true)
            }
            ctrl && !event.isShiftPressed && event.keyCode == KeyEvent.KEYCODE_G -> {
                if (event.repeatCount == 0) { showSource(); goToLineRequest++ }
            }
            // Elsewhere the editor takes it for Ctrl+C.
            ctrl && event.isShiftPressed && event.keyCode == KeyEvent.KEYCODE_C && workspace.active.isJson -> {
                if (event.repeatCount == 0) copyJsonPath()
            }
            // Sora's own Ctrl+D duplicates only what is selected. Held down, these go on.
            ctrl && event.keyCode == KeyEvent.KEYCODE_D && activeEditor()?.hasFocus() == true ->
                activeEditor()?.applyLineCommand(LineCommand.Duplicate)
            ctrl && event.isShiftPressed && event.keyCode == KeyEvent.KEYCODE_K && activeEditor()?.hasFocus() == true ->
                activeEditor()?.applyLineCommand(LineCommand.Delete)
            plain && event.keyCode == KeyEvent.KEYCODE_F3 -> {
                showSource()
                if (searchQuery.isNullOrEmpty()) openSearch() else findMatch(forward = !event.isShiftPressed)
            }
            else -> return false
        }
        return true
    }

    /** Opens or refocuses search, seeding it from a single-line selection in the editor. */
    internal fun openSearch() {
        showSource()
        seedSearch()
        searchFocusRequest++
    }

    /**
     * Opens or refocuses the replace row. An open search keeps its query, since the selection
     * is then usually its current match. A closed one opens as the search button opens it
     * ([fromKeyboard] false), or from Ctrl+H as Ctrl+F does.
     */
    internal fun openReplace(fromKeyboard: Boolean = false) {
        showSource()
        if (searchQuery == null) if (fromKeyboard) seedSearch() else setSearchQuery("")
        if (replaceText == null) replaceText = replaceDraft
        replaceFocusRequest++
    }

    /** Ctrl+F and Ctrl+H: a searchable selection replaces the query, as in desktop editors. */
    private fun seedSearch() {
        val selected = searchableSelection()
        if (selected != null) setSearchQuery(selected, opening = true)
        else if (searchQuery == null) setSearchQuery("")
    }

    /** The query for the active editor's selection if it is worth searching for: one line, not blank, short. */
    private fun searchableSelection(): String? {
        val editor = activeEditor() ?: return null
        val cursor = editor.cursor
        if (!cursor.isSelected || cursor.leftLine != cursor.rightLine) return null
        if (cursor.right - cursor.left > MAX_SEED_LENGTH) return null
        return editor.text.subSequence(cursor.left, cursor.right).toString().takeIf { it.isNotBlank() }
            ?.let { if (byRegex) RegexSearch.patternFor(it) else it }
    }

    /** The bottom toolbar, plus the find row above it while replacing. */
    private fun bottomBarsHeight() = barHeight(46) * if (searchQuery != null && replaceText != null) 2 else 1

    /** The size of the text in pixels until it is pinched. */
    private fun startingTextSize() = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, 16f, resources.displayMetrics)

    /** Rounded as Compose rounds the bar itself, so that what the editor draws meets it without a gap or an overlap. */
    private fun barHeight(dp: Int) = (dp * resources.displayMetrics.density).roundToInt()

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intentHandled = false
        openIntent(intent)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("intentHandled", intentHandled)
        outState.putString("searchQuery", searchQuery)
        outState.putString("replaceText", replaceText)
        super.onSaveInstanceState(outState)
    }

    /** Opens what another app asks to have opened, or has shared: a file, or a text of its own. */
    private fun openIntent(request: Intent) {
        if (restoreError != null) return
        when (request.action) {
            Intent.ACTION_VIEW -> request.data?.let { openFrom(request, it) }
            Intent.ACTION_SEND -> {
                // From the list of recent apps, a closed app starts with the intent it was first opened with,
                // which would bring in the same text once more.
                if (request.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) return
                val file = IntentCompat.getParcelableExtra(request, Intent.EXTRA_STREAM, Uri::class.java)
                if (file != null) openFrom(request, file)
                else {
                    sharedText(request.getCharSequenceExtra(Intent.EXTRA_TEXT), request.getCharSequenceExtra(Intent.EXTRA_SUBJECT))
                        ?.let { addDocument(Document(workspace.nextId(), text = it)) }
                    intentHandled = true
                }
            }
        }
    }

    private fun openFrom(request: Intent, uri: Uri) {
        if (uri.scheme != "content" && uri.scheme != "file") return
        // Some file managers grant persistable access; keep it so Save works after a restart.
        keepAccess(uri)
        // Keep the request pending until the read completes, so rotation during I/O retries it.
        readDocument(uri, request.type) { if (intent === request) intentHandled = true }
    }

    private fun activeEditor(): CodeEditor? = editors[workspace.activeId]

    internal fun setFullScreen(enabled: Boolean) {
        fullScreen = enabled
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putBoolean("fullScreen", enabled).apply()
    }

    private val previewLink = PreviewLink()

    internal fun setPreviewMode(mode: PreviewMode) {
        // At once, for what may be looked for in the source right after this.
        if (mode != PreviewMode.Full) previewLink.bringSource()
        previewMode = mode
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putString("previewMode", mode.name).apply()
        hideKeyboardBehindPreview()
    }

    /** A full preview leaves nothing to type into, so the keyboard goes when one takes over the window. */
    private fun hideKeyboardBehindPreview() {
        if (previewMode == PreviewMode.Full && workspace.active.hasPreview) {
            WindowCompat.getInsetsController(window, window.decorView).hide(WindowInsetsCompat.Type.ime())
        }
    }

    /** Search works on the source, so its shortcuts bring the editor back beside a full preview. */
    private fun showSource() {
        if (previewMode == PreviewMode.Full && workspace.active.hasPreview) setPreviewMode(PreviewMode.Split)
    }

    /**
     * What the preview can show of the pictures beside the document at [document], the place
     * its link suggests. Paths resolve against that folder once the app has access to shared
     * storage and the document is found there.
     */
    private fun localImages(document: File?): LocalImages {
        val folder = document?.takeIf { filesAccess && it.isFile }?.parentFile
        val access = when {
            folder != null -> ImageAccess.Granted
            filesAccess || document == null -> ImageAccess.FolderUnknown
            imagesDeclined -> ImageAccess.Declined
            else -> ImageAccess.Ask
        }
        val elsewhere = when {
            filesAccess -> ImageAccess.Granted
            imagesDeclined -> ImageAccess.Declined
            else -> ImageAccess.Ask
        }
        return LocalImages(access, elsewhere) { path ->
            (if (path.startsWith("/")) File(path) else folder?.let { File(it, path) })?.takeIf { it.isFile && it.canRead() }
        }
    }

    /** Opens the system's page for this app's access to all files; the answer is read in [onResume]. */
    internal fun allowLocalImages() {
        saveImagesDeclined(false)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            storagePermission.launch(Manifest.permission.READ_EXTERNAL_STORAGE)
            return
        }
        runCatching {
            startActivity(Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:$packageName")))
        }.recoverCatching {
            // Some devices only have the list of all apps.
            startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }.onFailure { Toast.makeText(this, "This device has no setting for file access", Toast.LENGTH_LONG).show() }
    }

    internal fun declineLocalImages() = saveImagesDeclined(true)

    private fun saveImagesDeclined(declined: Boolean) {
        imagesDeclined = declined
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putBoolean("imagesDeclined", declined).apply()
    }

    internal fun setTabSize(size: Int) {
        tabSize = size.coerceIn(1, 8)
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putInt("tabSize", tabSize).apply()
        editors.values.forEach { applyDisplaySettings(it) }
    }

    internal fun setMarkdownReference(enabled: Boolean) {
        markdownReference = enabled
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putBoolean("markdownReference", enabled).apply()
    }

    internal fun setShowLogo(enabled: Boolean) {
        showLogo = enabled
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putBoolean("showLogo", enabled).apply()
    }

    internal fun setPreviewFitWidth(enabled: Boolean) {
        previewFitWidth = enabled
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putBoolean("previewFitWidth", enabled).apply()
    }

    internal fun setPreviewBlackOnWhite(enabled: Boolean) {
        previewBlackOnWhite = enabled
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putBoolean("previewBlackOnWhite", enabled).apply()
    }

    internal fun setBaseColor(color: BaseColor) {
        baseColor = usableBaseColor(color.hue, color.saturation)
        getSharedPreferences("notebook", MODE_PRIVATE).edit()
            .putInt("uiHue", baseColor.hue).putInt("uiSaturation", baseColor.saturation).apply()
    }

    internal fun setBarOpacity(opacity: Float) {
        barOpacity = usableOpacity(opacity)
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putFloat("barOpacity", barOpacity).apply()
    }

    /** The editor's share of the window while a Markdown tab shows its preview beside or below it. */
    internal fun setPreviewSplit(share: Float) {
        previewSplit = paneShare(share)
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putFloat("previewSplit", previewSplit).apply()
    }

    internal fun changeToolbarButtons(shown: Set<ToolbarButton>) {
        toolbarButtons = shown
        // The choice takes the place of the earlier switch for Redo alone.
        getSharedPreferences("notebook", MODE_PRIVATE).edit()
            .putString("toolbarButtons", encodeToolbarButtons(shown)).remove("showRedo").apply()
    }

    internal fun changeSelectionPopupButtons(shown: Set<SelectionPopupButton>) {
        selectionPopupButtons = shown
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putString("selectionPopupButtons",
            encodePopupButtons(shown, SelectionPopupButton.entries, SettingDefaults.SelectionPopupButtons)).apply()
        refreshPopupButtons()
    }

    internal fun changeMarkdownPopupButtons(shown: Set<MarkdownFormat>) {
        markdownPopupButtons = shown
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putString("markdownPopupButtons",
            encodePopupButtons(shown, MarkdownFormat.entries, SettingDefaults.MarkdownPopupButtons)).apply()
        refreshPopupButtons()
    }

    private fun refreshPopupButtons() {
        editors.values.forEach { editor ->
            (editor.getComponent(EditorTextActionWindow::class.java) as? MarkdownActionWindow)?.let {
                it.selectionButtons = selectionPopupButtons
                it.markdownButtons = markdownPopupButtons
                if (it.isShowing) it.displayWindow()
            }
        }
    }

    /** Search the actual selection, including punctuation and line breaks, and leave the user's search options as they are. */
    internal fun findSelection(selected: String) {
        if (selected.isEmpty()) return
        showSource()
        val editor = activeEditor()
        if (wholeWord && editor != null && !RegexSearch.isWholeWords(editor.text, editor.cursor.left, editor.cursor.right)) {
            wholeWord = false
            wholeWordPaused = true
        }
        setSearchQuery(if (byRegex) RegexSearch.patternFor(selected) else selected, opening = true)
        searchFocusRequest++
    }

    /** Puts the caret at the start of [line], counted from 1, and in view. */
    internal fun goToLine(line: Int) {
        val editor = activeEditor() ?: return
        jumpToMatch = false
        editor.setSelection((line - 1).coerceIn(0, editor.text.lineCount - 1), 0)
        editor.requestFocus()
        refreshEditorState()
    }

    /** Sets out the active tab's JSON one item to a line, as one step for Undo, or goes to what keeps it from being JSON. */
    internal fun formatActiveJson() {
        val editor = activeEditor() ?: return
        val content = editor.text
        val text = content.toString()
        jumpToMatch = false
        when (val result = formatJson(text, tabSize, editor.cursor.left)) {
            is JsonFormat.Formatted -> {
                val edit = textChange(text, result.text)
                if (edit == null) Toast.makeText(this, "Already formatted", Toast.LENGTH_SHORT).show()
                else {
                    content.replace(edit.start, edit.end, edit.replacement)
                    content.indexer.getCharPosition(result.caret).let { editor.setSelection(it.line, it.column) }
                }
            }
            is JsonFormat.Broken -> {
                val place = content.indexer.getCharPosition(result.offset)
                editor.setSelection(place.line, place.column)
                editor.requestFocus()
                Toast.makeText(this, "Not formatted. Line ${place.line + 1}: ${result.problem}.", Toast.LENGTH_LONG).show()
            }
        }
        refreshEditorState()
    }

    /** Where the caret is in the active tab's JSON, or null where there is no path to tell. */
    private fun activeJsonPath(): String? = activeEditor()?.let { jsonPath(it.text.toString(), it.cursor.left) }

    /** Puts the caret's place in the JSON on the clipboard. */
    internal fun copyJsonPath() {
        val path = activeJsonPath()
        if (path == null) {
            Toast.makeText(this, "No path at the cursor", Toast.LENGTH_SHORT).show()
            return
        }
        getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("JSON path", path))
        // From Android 13 on, the system itself shows what was copied.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(this, "Copied $path", Toast.LENGTH_SHORT).show()
    }

    /** Each editor takes it as it is shown again, once Settings is closed or its tab selected. */
    internal fun setEditorFont(font: EditorFont) {
        editorFont = font
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putString("font", font.name).apply()
    }

    internal fun setWordWrap(enabled: Boolean) {
        wordWrap = enabled
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putBoolean("wrap", enabled).apply()
        activeEditor()?.setWordwrap(enabled)
    }

    internal fun setDisplaySettings(indentGuides: Boolean, whitespace: Boolean) {
        showIndentGuides = indentGuides
        showWhitespace = whitespace
        getSharedPreferences("notebook", MODE_PRIVATE).edit()
            .putBoolean("indentGuides", indentGuides).putBoolean("whitespace", whitespace).apply()
        editors.values.forEach { applyDisplaySettings(it) }
    }

    internal fun setAimPoint(enabled: Boolean) {
        aimPoint = enabled
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putBoolean("aimPoint", enabled).apply()
        editors.values.forEach { applyDisplaySettings(it) }
    }

    private fun applyDisplaySettings(editor: CodeEditor) {
        (editor as? InsetCodeEditor)?.aimPoint = aimPoint
        if (editor.tabWidth != tabSize) editor.tabWidth = tabSize
        if (editor.isBlockLineEnabled != showIndentGuides) editor.isBlockLineEnabled = showIndentGuides
        val flags = if (showWhitespace) {
            CodeEditor.FLAG_DRAW_WHITESPACE_LEADING or CodeEditor.FLAG_DRAW_WHITESPACE_INNER or
                CodeEditor.FLAG_DRAW_WHITESPACE_TRAILING or CodeEditor.FLAG_DRAW_WHITESPACE_FOR_EMPTY_LINE or
                CodeEditor.FLAG_DRAW_LINE_SEPARATOR
        } else 0
        if (editor.nonPrintablePaintingFlags != flags) editor.nonPrintablePaintingFlags = flags
    }

    private fun refreshEditorState() {
        val editor = activeEditor()
        canUndo = editor?.canUndo() == true
        canRedo = editor?.canRedo() == true
        position = if (editor == null) "Ln 1, Col 1" else "Ln ${editor.cursor.leftLine + 1}, Col ${editor.cursor.leftColumn + 1}"
        lineCount = editor?.text?.lineCount ?: 1
        val searcher = editor?.searcher
        matchCount = if (searcher == null || !searcher.hasQuery()) 0 else searcher.matchedPositionCount
        searchStatus = when {
            // Enter and the arrows say more.
            regexTrouble(editor) != null -> "?"
            searcher == null || !searcher.hasQuery() -> ""
            (editor as? InsetCodeEditor)?.regexSearcher?.running == true -> StillSearching
            else -> {
                val count = searcher.matchedPositionCount
                val index = searcher.currentMatchedPositionIndex
                when {
                    // The field also turns the query red, so a bare count says it in little space.
                    count == 0 -> "0"
                    index >= 0 -> "${index + 1}/$count"
                    else -> "$count"
                }
            }
        }
    }

    /**
     * Opens (empty string), updates, or closes (null) the search across all open editors.
     * [opening] it, or coming back to it with a shortcut, does not scroll the text to a match.
     */
    internal fun setSearchQuery(value: String?, opening: Boolean = searchQuery == null) {
        var query = value
        if (query == null) {
            // Closing keeps both fields' text for next time, and remembers it in their histories.
            searchQuery?.let { searchDraft = it; recordFind() }
            changeReplaceText(null)
            pendingReplaceStep = null
            if (wholeWordPaused) { wholeWord = true; wholeWordPaused = false }
        } else if (searchQuery == null && query.isEmpty()) {
            // Opening from the button: the text kept from last time, else a short selection.
            query = searchDraft.ifEmpty { searchableSelection().orEmpty() }
        }
        searchQuery = query
        readRegex()
        jumpToMatch = !query.isNullOrEmpty()
        stayInPlace = opening
        editors.values.forEach { applySearch(it) }
        refreshEditorState()
    }

    /** Closing the replace row (null) keeps its text for next time, as closing search does. */
    internal fun changeReplaceText(value: String?) {
        if (value == null) replaceText?.let { replaceDraft = it; recordReplace() }
        replaceText = value
    }

    internal fun setSearchOptions(caseSensitive: Boolean, wholeWords: Boolean, regularExpression: Boolean) {
        matchCase = caseSensitive
        if (wholeWords != wholeWord) wholeWordPaused = false
        wholeWord = wholeWords
        byRegex = regularExpression
        getSharedPreferences("notebook", MODE_PRIVATE).edit()
            .putBoolean("matchCase", caseSensitive).putBoolean("wholeWord", wholeWords || wholeWordPaused)
            .putBoolean("searchRegex", regularExpression).apply()
        readRegex()
        // The selected match may no longer be one; settle on the nearest under the new rules.
        jumpToMatch = !searchQuery.isNullOrEmpty()
        stayInPlace = false
        editors.values.forEach { applySearch(it) }
        refreshEditorState()
    }

    /** Takes the query for a regular expression, if it is to be one. */
    private fun readRegex() {
        regex = null
        regexProblem = null
        val query = searchQuery
        if (!byRegex || query.isNullOrEmpty()) return
        try {
            regex = RegexSearch(query, matchCase, wholeWord)
        } catch (e: PatternSyntaxException) {
            regexProblem = "Not a regular expression: ${e.description.orEmpty().replaceFirstChar { it.lowercase() }}"
        }
    }

    /** Why the regular expression cannot be searched for in [editor], or null when it can. */
    private fun regexTrouble(editor: CodeEditor?): String? = regexProblem
        ?: if ((editor as? InsetCodeEditor)?.regexSearcher?.failed == true) "This file is too much for the regular expression" else null

    private fun applySearch(editor: CodeEditor) {
        val query = searchQuery
        val regex = regex
        val regexSearcher = (editor as? InsetCodeEditor)?.regexSearcher
        if (regex != null) {
            regexSearcher?.start(regex)
            return
        }
        regexSearcher?.leave()
        if (query.isNullOrEmpty() || regexProblem != null) {
            if (editor.searcher.hasQuery()) editor.searcher.stopSearch()
        } else {
            val type = if (wholeWord) EditorSearcher.SearchOptions.TYPE_WHOLE_WORD else EditorSearcher.SearchOptions.TYPE_NORMAL
            editor.searcher.search(query, EditorSearcher.SearchOptions(type, !matchCase))
        }
    }

    /** Values become history once used: stepped through, replaced with, or left in a field at closing. */
    private fun recordFind() {
        val query = searchQuery
        if (query.isNullOrBlank()) return
        findHistory = SearchHistory.record(findHistory, query)
        saveHistories()
    }

    private fun recordReplace() {
        val text = replaceText
        if (text.isNullOrBlank()) return
        replaceHistory = SearchHistory.record(replaceHistory, text)
        saveHistories()
    }

    private fun changeRecentFiles(recent: List<RecentFile>) {
        recentFiles = recent
        getSharedPreferences("notebook", MODE_PRIVATE).edit().putString("recentFiles", RecentFilesCodec.encode(recent)).apply()
    }

    private fun rememberRecent(uri: Uri, name: String) = changeRecentFiles(recordRecent(recentFiles, RecentFile(uri.toString(), name)))

    private fun saveHistories() {
        getSharedPreferences("notebook", MODE_PRIVATE).edit()
            .putString("findHistory", SearchHistory.encode(findHistory))
            .putString("replaceHistory", SearchHistory.encode(replaceHistory)).apply()
    }

    private fun onSearchResults(editor: CodeEditor) {
        pendingReplaceStep?.let { (replaced, forward) ->
            if (replaced != editor) return@let
            pendingReplaceStep = null
            if (editor.searcher.hasQuery()) {
                editor.withoutTakingFocus { if (forward) editor.searcher.gotoNext() else editor.searcher.gotoPrevious() }
            }
        }
        if (editor != activeEditor()) return
        // Search as you type: select the first match from the cursor or the part in view on.
        if (jumpToMatch && editor.searcher.hasQuery()) {
            jumpToMatch = false
            editor.withoutTakingFocus { (editor as? InsetCodeEditor)?.selectNearestMatch(stayInPlace) }
        }
        refreshEditorState()
    }

    /**
     * Steps to the next or previous match. From the search field's Enter key focus stays in
     * the field; from the toolbar buttons the editor takes focus so typing can continue there.
     */
    internal fun findMatch(forward: Boolean, focusEditor: Boolean = false) {
        val editor = activeEditor() ?: return
        val searcher = editor.searcher
        regexTrouble(editor)?.let { Toast.makeText(this, it, Toast.LENGTH_LONG).show(); return }
        if (!searcher.hasQuery()) return
        jumpToMatch = false
        recordFind()
        if (focusEditor) {
            val keyboardShown = ViewCompat.getRootWindowInsets(editor)?.isVisible(WindowInsetsCompat.Type.ime()) == true
            (editor as? InsetCodeEditor)?.stepToMatch(forward)
            editor.requestFocus()
            // Hand the on-screen keyboard over from the search field instead of dropping it.
            if (keyboardShown) editor.showSoftInput()
        } else {
            editor.withoutTakingFocus { (editor as? InsetCodeEditor)?.stepToMatch(forward) }
        }
        refreshEditorState()
    }

    /**
     * Replaces the selected match and steps on to the next or previous one. When the selection
     * is not a match, it only steps, so the first press finds and the next replaces.
     */
    internal fun replaceMatch(forward: Boolean, focusEditor: Boolean = false) {
        val editor = activeEditor() ?: return
        val searcher = editor.searcher
        val replacement = replaceText ?: return
        regexTrouble(editor)?.let { Toast.makeText(this, it, Toast.LENGTH_LONG).show(); return }
        // Results are stale until the search after the last replacement finishes.
        if (!searcher.hasQuery() || pendingReplaceStep != null) return
        jumpToMatch = false
        recordFind()
        if (searcher.isMatchedPositionSelected) recordReplace()
        val step: () -> Unit = {
            if (searcher.isMatchedPositionSelected) {
                val start = editor.cursor.left()
                pendingReplaceStep = editor to forward
                if (regex == null) searcher.replaceCurrentMatch(replacement)
                // Without an edit there is no new search to wait for.
                else if ((editor as? InsetCodeEditor)?.regexSearcher?.replaceSelected(replacement) != true) pendingReplaceStep = null
                // Search back from the replacement's start, so it can't match itself.
                if (!forward) editor.setSelection(start.line, start.column)
            } else (editor as? InsetCodeEditor)?.stepToMatch(forward)
        }
        if (focusEditor) {
            val keyboardShown = ViewCompat.getRootWindowInsets(editor)?.isVisible(WindowInsetsCompat.Type.ime()) == true
            step()
            editor.requestFocus()
            if (keyboardShown) editor.showSoftInput()
        } else {
            editor.withoutTakingFocus { step() }
        }
        refreshEditorState()
    }

    /** Replaces every match in the active file as a single edit, so one Undo restores them. */
    internal fun replaceAll() {
        val editor = activeEditor() ?: return
        val replacement = replaceText ?: return
        if (!editor.searcher.hasQuery() || pendingReplaceStep != null) return
        jumpToMatch = false
        recordFind()
        recordReplace()
        if (regex == null) editor.searcher.replaceAll(replacement) { refreshEditorState() }
        else (editor as? InsetCodeEditor)?.regexSearcher?.replaceAll(replacement) { replaced ->
            if (!replaced) Toast.makeText(this, "Nothing was replaced. Try again.", Toast.LENGTH_LONG).show()
            refreshEditorState()
        }
    }

    /**
     * Sora's setSelectionRegion() calls requestFocus(), which would pull focus out of the
     * search field on every match jump. Briefly make the editor unfocusable so it can't.
     */
    private inline fun CodeEditor.withoutTakingFocus(action: () -> Unit) {
        if (hasFocus()) return action()
        val focusable = isFocusable
        val focusableInTouchMode = isFocusableInTouchMode
        isFocusable = false
        try { action() } finally {
            isFocusable = focusable
            isFocusableInTouchMode = focusableInTouchMode
        }
    }

    private fun captureEditors() {
        workspace = workspace.copy(documents = workspace.documents.map { document ->
            editors[document.id]?.let { editor -> document.copy(text = editor.text.toString(),
                cursorLine = editor.cursor.leftLine, cursorColumn = editor.cursor.leftColumn) } ?: document
        })
    }

    private fun change(updated: Workspace) {
        if (updated != workspace && restoreError == null) {
            workspace = updated
            saveStatus = "Saving files…"
            handler.removeCallbacks(save)
            handler.postDelayed(save, 500)
        }
    }

    /**
     * A new tab of [kind]: its name's ending picks the highlighting, and for Markdown the preview.
     * It is empty, except that a Markdown file starts with the page of examples while Settings
     * says so. That page counts as saved, so closing the tab unread asks nothing.
     */
    internal fun newDocument(kind: NewFile = NewFile.Text) {
        val text = if (kind == NewFile.Markdown && markdownReference) markdownReferenceText() else ""
        addDocument(Document(workspace.nextId(), kind.fileName, text, savedText = text))
    }

    private fun addDocument(document: Document) {
        captureEditors()
        change(workspace.add(document))
        refreshEditorState()
    }

    /** The page of Markdown examples shipped with the app; empty if it cannot be read, which leaves the new file empty. */
    private fun markdownReferenceText(): String =
        runCatching { assets.open("markdown/reference.md").bufferedReader(Charsets.UTF_8).use { it.readText() } }.getOrDefault("")

    internal fun selectDocument(id: Long) {
        captureEditors()
        change(workspace.select(id))
        refreshEditorState()
        hideKeyboardBehindPreview()
        checkFiles(listOf(id))
    }

    internal fun closeDocument(id: Long) {
        closeTabs(TabCloseRequest(workspace.documents.filter { it.id == id }, null))
    }

    internal fun requestCloseTabs(ids: Set<Long>, keepId: Long? = null, onClosed: (Long) -> Unit = {}) {
        captureEditors()
        val request = TabCloseRequest(workspace.documents.filter { it.id in ids }, keepId, onClosed)
        // A tab can hold the last copy of a text whose file is gone or has another one now.
        if (request.documents.any { it.modified || it.id in unreachableFiles || it.id in changedFiles }) closing = request
        else closeTabs(request)
    }

    internal fun cancelCloseTabs() { closing = null }

    internal fun confirmCloseTabs() {
        closing?.let { closeTabs(it) }
        closing = null
    }

    private fun closeTabs(request: TabCloseRequest) {
        captureEditors()
        val ids = request.documents.map { it.id }.toSet()
        ids.forEach { editors.remove(it)?.release() }
        changedFiles = changedFiles - ids
        unreachableFiles = unreachableFiles - ids
        change(workspace.close(ids, request.keepId))
        refreshEditorState()
        hideKeyboardBehindPreview()
        request.onClosed(workspace.activeId)
    }

    internal fun renameDocument(id: Long, name: String) {
        val filename = name.trim()
        if (filename.isEmpty() || filename.any { it == '/' || it == '\\' || it.isISOControl() }) return
        captureEditors()
        change(workspace.update(id) { it.copy(name = filename) })
        applyLanguage(id)
    }

    private fun applyLanguage(id: Long) {
        val document = workspace.documents.firstOrNull { it.id == id } ?: return
        val editor = editors[id] ?: return
        (editor as? InsetCodeEditor)?.grammar = Highlighting.grammar(document)
        // A rename can make a tab a Markdown file, or stop it being one.
        (editor.getComponent(EditorTextActionWindow::class.java) as? MarkdownActionWindow)?.let {
            it.markdown = document.isMarkdown
            it.json = document.isJson
            if (it.isShowing) it.displayWindow()
        }
    }

    private fun saveWorkspace() {
        if (restoreError != null) return
        captureEditors()
        val snapshot = workspace
        if (snapshot == savedWorkspace) { saveStatus = "Files saved locally"; return }
        fileWorker.execute {
            val result = runCatching { store.save(snapshot) }
            runOnUiThread {
                result.onSuccess {
                    savedWorkspace = snapshot
                    if (workspace == snapshot) saveStatus = "Files saved locally"
                }.onFailure { saveStatus = "Could not save files locally" }
            }
        }
    }

    private fun readDocument(uri: Uri, mimeType: String? = null, onComplete: () -> Unit = {}) {
        captureEditors()
        val existing = workspace.documents.firstOrNull { it.sourceUri == uri.toString() }
        if (existing != null) {
            selectDocument(existing.id)
            rememberRecent(uri, existing.name)
            onComplete()
            return
        }
        fileWorker.execute {
            val result = runCatching {
                val name = runCatching {
                    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                        if (it.moveToFirst()) it.getString(0)?.takeIf(String::isNotBlank) else null
                    }
                }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { fileEnding(it) != null }
                    ?: when (mimeType ?: runCatching { contentResolver.getType(uri) }.getOrNull()) {
                    "application/json", "application/x-json", "text/json" -> "untitled.json"
                    "text/markdown", "text/x-markdown" -> "untitled.md"
                    else -> "untitled.txt"
                }
                val read = TextCodec.detect(readBytes(uri))
                Document(0, name, read.text, uri.toString(), savedText = read.text, encoding = read.encoding)
            }
            runOnUiThread {
                if (!isDestroyed) {
                    result.fold(
                        onSuccess = { loaded ->
                            rememberRecent(uri, loaded.name)
                            captureEditors()
                            val existing = workspace.documents.firstOrNull { it.sourceUri == uri.toString() }
                            if (existing != null) selectDocument(existing.id)
                            else change(workspace.add(loaded.copy(id = workspace.nextId())))
                            refreshEditorState()
                        },
                        onFailure = { Toast.makeText(this, "Could not open file: ${it.localizedMessage}", Toast.LENGTH_LONG).show() },
                    )
                    onComplete()
                }
            }
        }
    }

    /** Saves over the file the tab came from, or asks for a location if it has none. */
    internal fun saveDocument() {
        captureEditors()
        val document = workspace.active
        val uri = document.sourceUri?.let(Uri::parse)
        if (uri != null && refusesEncoding(document)) return
        if (uri == null) saveDocumentAs(document) else writeDocument(uri, document, saveAsOnFailure = true)
    }

    internal fun saveDocumentAs(document: Document? = null) {
        captureEditors()
        val exported = document ?: workspace.active
        // Before the picker, which creates the file it is given a name for.
        if (refusesEncoding(exported)) return
        exportDocument = exported
        saveAs.launch(exported.name.ifBlank { "untitled.json" })
    }

    /** Hands a copy of the active tab, with what is not saved yet, to an app that the user picks. */
    internal fun shareDocument() {
        captureEditors()
        val document = workspace.active
        if (refusesEncoding(document, "shared")) return
        fileWorker.execute {
            val result = runCatching { shareCopy(this, document) }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result.mapCatching { copy ->
                    val name = copy.lastPathSegment.orEmpty()
                    val send = Intent(Intent.ACTION_SEND).setType(mimeType(name)).putExtra(Intent.EXTRA_STREAM, copy)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    send.clipData = ClipData.newRawUri(name, copy)
                    // This app takes shared files as well, but the tab is here already.
                    startActivity(Intent.createChooser(send, null)
                        .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(componentName)))
                }.onFailure { Toast.makeText(this, "Could not share file: ${it.localizedMessage}", Toast.LENGTH_LONG).show() }
            }
        }
    }

    /** Says so, and is true, when [document] has a character that its encoding cannot write, and so is not [done]. */
    private fun refusesEncoding(document: Document, done: String = "saved"): Boolean {
        val missing = TextCodec.missing(document.text, document.encoding) ?: return false
        Toast.makeText(this, "Not $done: ${document.encoding.label} has no \u201c$missing\u201d. Choose another text encoding.",
            Toast.LENGTH_LONG).show()
        return true
    }

    /** What [id] is saved in from now on. A tab without a file has nothing that would differ from it. */
    internal fun setEncoding(id: Long, encoding: TextEncoding) {
        captureEditors()
        change(workspace.update(id) {
            it.copy(encoding = encoding, savedEncoding = if (it.sourceUri == null) encoding else it.savedEncoding)
        })
    }

    private fun readBytes(uri: Uri): ByteArray = requireNotNull(contentResolver.openInputStream(uri)).use { it.readBytes() }

    /** Keeps read/write access to a picked or shared file across restarts, where the provider allows it. */
    private fun keepAccess(uri: Uri) {
        if (uri.scheme != "content") return
        val readWrite = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching { contentResolver.takePersistableUriPermission(uri, readWrite) }
            .recoverCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }

    /** Saves over a file that another app has changed, its text now known to be unwanted. */
    private fun overwriteDocument(id: Long) {
        captureEditors()
        val document = workspace.documents.firstOrNull { it.id == id } ?: return
        val uri = document.sourceUri?.let(Uri::parse) ?: return
        if (!refusesEncoding(document)) writeDocument(uri, document, saveAsOnFailure = true, overwrite = true)
    }

    /** Asks what to do about [id] if its file was changed outside; a tap on its marked tab leads here. */
    private fun askAboutChange(id: Long) {
        if (id in changedFiles) askingAbout = id
    }

    /** Looks for changes that other apps made to the files of the tabs [ids], the tab in front first. */
    private fun checkFiles(ids: List<Long>) {
        if (restoreError != null) return
        workspace.documents.filter { it.id in ids && it.id !in checking }.sortedByDescending { it.id == workspace.activeId }
            .forEach { document ->
                val source = document.sourceUri ?: return@forEach
                checking += document.id
                session.checkWorker.execute {
                    val now = checkFile(document, writes = { session.writesTo(source) }, read = { readBytes(Uri.parse(source)) })
                    runOnUiThread {
                        checking -= document.id
                        if (now != null && !isDestroyed) onFileChecked(document, now)
                    }
                }
            }
    }

    /** [checked] is the tab as it was when its file was read. */
    private fun onFileChecked(checked: Document, now: FileNow) {
        captureEditors()
        val id = checked.id
        val document = workspace.documents.firstOrNull { it.id == id } ?: return
        // Saved or reloaded meanwhile: the comparison was with what is no longer there.
        if (document.sourceUri != checked.sourceUri || document.savedText != checked.savedText ||
            document.savedEncoding != checked.savedEncoding) return
        when (now) {
            FileNow.Unreachable -> unreachableFiles = unreachableFiles + id
            FileNow.AsSaved -> fileSettled(id)
            is FileNow.Changed -> {
                unreachableFiles = unreachableFiles - id
                when (document.outsideChange(now.read)) {
                    OutsideChange.Ask -> changedFiles = changedFiles + id
                    OutsideChange.Settled -> takeFileText(id, now.read)
                    OutsideChange.Reload -> {
                        takeFileText(id, now.read)
                        Toast.makeText(this, "${document.name} reloaded", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    /**
     * Ticks or clears the task box at [offset] of the active tab, as one step for Undo, with the
     * caret put behind it so that the source shows the line. View only may never have had an editor.
     */
    private fun turnTask(offset: Int) {
        val editor = activeEditor()
        val text = editor?.text?.toString() ?: workspace.active.text
        val mark = taskMark(text, offset) ?: return
        val turned = turnedMark(text[mark])
        if (editor != null) {
            editor.text.replace(mark, mark + 1, turned)
            editor.text.indexer.getCharPosition(mark + 2).let { editor.setSelection(it.line, it.column) }
            refreshEditorState()
        } else change(workspace.update(workspace.activeId) { it.copy(text = text.replaceRange(mark, mark + 1, turned)) })
    }

    /** Selects the [word] held in the preview, unless the text there was edited since the preview was drawn. */
    private fun selectWord(word: SourceWord) {
        val editor = activeEditor() ?: return
        if (!word.isIn(editor.text.toString())) return
        jumpToMatch = false
        val start = editor.text.indexer.getCharPosition(word.start)
        val end = editor.text.indexer.getCharPosition(word.end)
        // As if the word had been held in the source itself, which opens the selection popup.
        editor.setSelectionRegion(start.line, start.column, end.line, end.column, SelectionChangeEvent.CAUSE_LONG_PRESS)
        refreshEditorState()
    }

    /** The tab and its file agree again, or the user has said which is to stay. */
    private fun fileSettled(id: Long) {
        changedFiles = changedFiles - id
        unreachableFiles = unreachableFiles - id
    }

    /** Puts what was [read] from its file into the tab [id], as one step for Undo, the caret staying with its text. */
    private fun takeFileText(id: Long, read: TextCodec.Decoded) {
        editors[id]?.let { editor ->
            val content = editor.text
            val edit = textChange(content.toString(), read.text) ?: return@let
            val line = editor.cursor.leftLine
            val column = editor.cursor.leftColumn
            val caret = edit.caretAfter(editor.cursor.left)
            if (edit.replacement.isEmpty()) content.delete(edit.start, edit.end)
            else content.replace(edit.start, edit.end, edit.replacement)
            if (caret != null) content.indexer.getCharPosition(caret).let { editor.setSelection(it.line, it.column) }
            else {
                val target = line.coerceIn(0, content.lineCount - 1)
                editor.setSelection(target, column.coerceIn(0, content.getColumnCount(target)))
            }
        }
        change(workspace.update(id) {
            it.copy(text = read.text, savedText = read.text, encoding = read.encoding, savedEncoding = read.encoding)
        })
        fileSettled(id)
        refreshEditorState()
    }

    /**
     * Replaces a tab's text with its source file's current contents, keeping the cursor line: read
     * in [encoding] when one was chosen, else in the one the file shows or had before.
     */
    internal fun reloadDocument(id: Long, encoding: TextEncoding? = null) {
        captureEditors()
        val document = workspace.documents.firstOrNull { it.id == id } ?: return
        val uri = document.sourceUri?.let(Uri::parse) ?: return
        fileWorker.execute {
            val result = runCatching {
                val bytes = readBytes(uri)
                if (encoding == null) TextCodec.detect(bytes, document.savedEncoding)
                else TextCodec.Decoded(TextCodec.decode(bytes, encoding), encoding)
            }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result.onSuccess { read ->
                    if (workspace.documents.none { it.id == id }) return@onSuccess
                    takeFileText(id, read)
                    Toast.makeText(this, "File reloaded", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(this, if (it is CharacterCodingException && encoding != null)
                        "The file is not ${encoding.label} text" else "Could not reload file: ${it.localizedMessage}",
                        Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    /**
     * Pastes the clipboard's picture into the Markdown document [id] shown in [editor], kept in
     * the document itself. False when the clipboard holds no picture or the document is not
     * Markdown, and the paste is the editor's to do.
     */
    private fun pastePicture(editor: CodeEditor, id: Long): Boolean {
        if (workspace.documents.firstOrNull { it.id == id }?.isMarkdown != true) return false
        val picture = clipboardPicture(this) ?: return false
        fileWorker.execute {
            val result = runCatching { readPastedPicture(this, picture) }
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                result.onSuccess { link -> if (editors[id] === editor) editor.insertPicture(link) }
                    .onFailure { Toast.makeText(this, "Could not paste the picture: ${it.localizedMessage}", Toast.LENGTH_LONG).show() }
            }
        }
        return true
    }

    /** Unless it is to [overwrite] whatever is there, a file that another app has changed is asked about first. */
    private fun writeDocument(uri: Uri, exported: Document, saveAsOnFailure: Boolean = false, overwrite: Boolean = false) {
        fileWorker.execute {
            // A file that cannot be read may still be one that can be written.
            val found = if (overwrite) null else runCatching { exported.fileNow(readBytes(uri)) }.getOrNull()
            if (found is FileNow.Changed && exported.outsideChange(found.read) != OutsideChange.Settled) {
                runOnUiThread {
                    if (!isDestroyed && workspace.documents.any { it.id == exported.id }) {
                        changedFiles = changedFiles + exported.id
                        askingAbout = exported.id
                    }
                }
                return@execute
            }
            session.countWrite(uri.toString())
            val result = runCatching {
                // All of it in hand before the file is opened, which empties it.
                val bytes = TextCodec.encode(exported.text, exported.encoding)
                requireNotNull(contentResolver.openOutputStream(uri, "wt")).use { it.write(bytes) }
                // Save as owns naming now that the duplicate filename field is gone.
                runCatching {
                    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                        if (it.moveToFirst()) it.getString(0) else null
                    }
                }.getOrNull() ?: exported.name
            }
            runOnUiThread {
                if (!isDestroyed) {
                    result.onSuccess { name ->
                        rememberRecent(uri, name)
                        change(workspace.update(exported.id) {
                            it.copy(name = name, sourceUri = uri.toString(), savedText = exported.text, savedEncoding = exported.encoding)
                        })
                        applyLanguage(exported.id)
                        fileSettled(exported.id)
                    }
                    if (result.isFailure && saveAsOnFailure && workspace.documents.any { it.id == exported.id }) {
                        // The original is read-only to us (or gone), so let the user pick a location instead.
                        Toast.makeText(this, "Can't write to the original file. Choose where to save it.", Toast.LENGTH_LONG).show()
                        saveDocumentAs(workspace.documents.first { it.id == exported.id })
                    } else {
                        Toast.makeText(this, result.fold({ "File saved" }, { "Could not save file: ${it.localizedMessage}" }),
                            if (result.isSuccess) Toast.LENGTH_SHORT else Toast.LENGTH_LONG).show()
                    }
                }
            }
            // After the result is on its way, so that a check that starts now finds the tab up to date.
            session.countWrite(uri.toString())
        }
    }

    override fun onResume() {
        super.onResume()
        filesAccess = DocumentFolder.hasAccess(this)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) checkFiles(workspace.documents.map { it.id })
    }

    /** Also comes when the user turns to this window from another one beside it, as on DeX. */
    override fun onTopResumedActivityChanged(isTopResumedActivity: Boolean) {
        super.onTopResumedActivityChanged(isTopResumedActivity)
        if (isTopResumedActivity) checkFiles(workspace.documents.map { it.id })
    }

    override fun onPause() {
        handler.removeCallbacks(save)
        saveWorkspace()
        // Open fields' text survives the app being closed, not only the bar being shut.
        getSharedPreferences("notebook", MODE_PRIVATE).edit()
            .putFloat("textScale", textScale)
            .putString("searchDraft", searchQuery ?: searchDraft)
            .putString("replaceDraft", replaceText ?: replaceDraft).apply()
        super.onPause()
    }

    override fun onDestroy() {
        handler.removeCallbacks(save)
        editors.values.forEach { it.release() }
        editors.clear()
        super.onDestroy()
    }
}

/** Longest selection that seeds the search field; longer ones are rarely what is being looked for. */
private const val MAX_SEED_LENGTH = 100
