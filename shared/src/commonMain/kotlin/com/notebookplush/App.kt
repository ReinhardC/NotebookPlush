package com.notebookplush

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.*
import androidx.compose.runtime.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.notebookplush.model.BaseColor
import com.notebookplush.model.Document
import com.notebookplush.model.EditorFont
import com.notebookplush.model.EvenSplit
import com.notebookplush.model.LocalImages
import com.notebookplush.model.Palette
import com.notebookplush.model.DocumentEnd
import com.notebookplush.model.SourcePane
import com.notebookplush.model.SourceWord
import com.notebookplush.model.NewFile
import com.notebookplush.model.PreviewMode
import com.notebookplush.model.RecentFile
import com.notebookplush.model.SettingDefaults
import com.notebookplush.model.SettingReset
import com.notebookplush.model.TextEncoding
import com.notebookplush.model.ToolbarButton
import com.notebookplush.model.SelectionPopupButton
import com.notebookplush.model.MarkdownFormat
import com.notebookplush.model.Workspace
import com.notebookplush.model.baseColorLabel
import com.notebookplush.model.draggedPast
import com.notebookplush.model.isJsonFile
import com.notebookplush.model.isMarkdownFile
import com.notebookplush.model.isTableFile
import com.notebookplush.model.draggedShare
import com.notebookplush.model.fittingButtons
import com.notebookplush.model.lineNumber
import com.notebookplush.model.opacityLabel
import com.notebookplush.model.paneShare
import com.notebookplush.model.resetAll
import com.notebookplush.model.resetTo
import com.notebookplush.model.tabSizeLabel
import com.notebookplush.resources.Res
import com.notebookplush.resources.plush_notebook
import com.notebookplush.ui.AccentOnDark
import com.notebookplush.ui.AccentOnLight
import com.notebookplush.ui.BaseColorPicker
import com.notebookplush.ui.EditorIcons
import com.notebookplush.ui.CloseAllTabsIcon
import com.notebookplush.ui.CloseDisc
import com.notebookplush.ui.CloseDiscRoom
import com.notebookplush.ui.CloseOtherTabsIcon
import com.notebookplush.ui.EraserButton
import com.notebookplush.ui.LocalCodeFont
import com.notebookplush.ui.LocalPalette
import com.notebookplush.ui.MarkdownPreview
import com.notebookplush.ui.PreviewLink
import com.notebookplush.ui.TabDrag
import com.notebookplush.ui.TablePreview
import com.notebookplush.ui.ResetButton
import com.notebookplush.ui.IconHint
import com.notebookplush.ui.ScrollTogether
import com.notebookplush.ui.TouchedPane
import com.notebookplush.ui.icon
import com.notebookplush.ui.popupIcon
import com.notebookplush.ui.scrollsTogether
import com.notebookplush.ui.tabDrag
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import org.jetbrains.compose.resources.painterResource
import kotlin.math.roundToInt

/** The divider between editor and preview, and the handle that comes out of it into the preview's margin. */
private val DividerWidth = 4.dp
private val HandleDepth = 7.dp
private val HandleLength = 48.dp
/** The place around the handle that takes hold of it, from the divider on: the editor's edge is its scrollbar's. */
private val GripDepth = 32.dp
private val GripLength = 72.dp
/** Space between the tabs of the file bar. */
private val TabGap = 4.dp
/** Space inside the find tab either side of its buttons and field. */
private val TabInset = 6.dp
/** Width of the concave curves that join the find tab's sides to the toolbar. */
private val TabFlare = 8.dp
/** Heights of the file bar and of each row of the bottom toolbar, which overlay the page. */
private val FileBarHeight = 52.dp
private val ToolbarHeight = 46.dp
/** Width of one toolbar button, and the bar's padding at either end. */
private val ToolWidth = 44.dp
private val ToolbarPadding = 12.dp
/** Height of one item of the overflow menu. */
private val ToolMenuRowHeight = 40.dp
/** What the search field's two arrows take, with the gap before them, and the space to its left. */
private val SearchArrowsWidth = ToolWidth * 2 + 4.dp
private val SearchGap = 16.dp
/** Buttons right of the search field make way for it below this width. */
private val SearchFieldRoom = 140.dp
/** A narrower search field has no room for the switch for regular expressions, and only shows it while it is on. */
private val RegexToggleRoom = 180.dp
/** The search status while there is no result yet. */
const val StillSearching = "\u2026"
/** The bar's texts show only where they have this much: the save status, and with it the caret's position. */
private val StatusRoom = 72.dp
private val PositionRoom = 196.dp
/** Scrolling margin above and below a page, so its ends clear the bars and the logo. */
private val PageInset = 88.dp
/** Text in dark mode: a plain white, whatever color the app is tinted with. */
private val WhiteText = Color(0xFFEDEDED)
/** The names of the tabs behind the active one, in light and in dark mode: darker shades of the app's color, to be toned like it. */
private val TabBehindOnLight = Color(0xFF35598A)
private val TabBehindOnDark = Color(0xFF7F9FD6)
/** The mark on a tab whose file another app has changed, an orange that stands out from the blue of the app. */
private val ChangedOutside = Color(0xFFC25700)
private val ChangedOutsideDark = Color(0xFFFFB066)
/** A narrower window stacks the Markdown preview under the source instead of beside it. */
private val SideBySideMinWidth = 600.dp

/**
 * A tab header standing on the bar below: rounded top corners, and sides that flare out
 * into the bar with concave curves, so the two read as one continuous surface.
 */
private fun tabHeaderPath(size: androidx.compose.ui.geometry.Size, flare: Float, corner: Float) =
    androidx.compose.ui.graphics.Path().apply {
        val w = size.width
        val h = size.height
        moveTo(0f, h)
        quadraticTo(flare, h, flare, h - flare)
        lineTo(flare, corner)
        quadraticTo(flare, 0f, flare + corner, 0f)
        lineTo(w - flare - corner, 0f)
        quadraticTo(w - flare, 0f, w - flare, corner)
        lineTo(w - flare, h - flare)
        quadraticTo(w - flare, h, w, h)
        close()
    }

@Composable
fun App(
    workspace: Workspace,
    saveStatus: String,
    position: String,
    canUndo: Boolean,
    canRedo: Boolean,
    wordWrap: Boolean,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onWrapChanged: (Boolean) -> Unit,
    /** The buttons chosen for the bottom toolbar; the others are in its overflow menu. */
    toolbarButtons: Set<ToolbarButton>,
    onToolbarButtonsChanged: (Set<ToolbarButton>) -> Unit,
    selectionPopupButtons: Set<SelectionPopupButton>,
    onSelectionPopupButtonsChanged: (Set<SelectionPopupButton>) -> Unit,
    markdownPopupButtons: Set<MarkdownFormat>,
    onMarkdownPopupButtonsChanged: (Set<MarkdownFormat>) -> Unit,
    /** Lines in the active file, for the Go to line dialog. */
    lineCount: Int,
    /** Puts the caret at the start of a line, counted from 1. */
    onGoToLine: (Int) -> Unit,
    /** Sets out the active file's JSON, one item to a line. */
    onFormatJson: () -> Unit,
    /** Where the caret is in the active file's JSON, or null where there is no path to tell. */
    jsonPath: () -> String?,
    onCopyJsonPath: () -> Unit,
    /** Bumped by Ctrl+G: leave Settings and ask for the line. */
    goToLineRequest: Int,
    /** Changes what a tab is saved in from now on, its text staying as it is. */
    onEncodingChanged: (Long, TextEncoding) -> Unit,
    /** Re-reads a tab from its source file in another encoding, discarding unsaved changes. */
    onReloadAs: (Long, TextEncoding) -> Unit,
    onOpen: () -> Unit,
    /** Files opened or saved before, newest first, for a long press on Open. */
    recentFiles: List<RecentFile>,
    onOpenRecent: (RecentFile) -> Unit,
    onForgetRecent: (RecentFile) -> Unit,
    onSave: () -> Unit,
    onSaveAs: () -> Unit,
    /** Hands the active file to another app. */
    onShare: () -> Unit,
    /** The + tab: plain text on a tap, the kind chosen from its long-press menu otherwise. */
    onNew: (NewFile) -> Unit,
    onSelect: (Long) -> Unit,
    /** Puts a tab at a place among the others, counted from 0, as it is dragged there. */
    onMove: (Long, Int) -> Unit,
    /** Tabs to mark: another app changed their file while they have text of their own. */
    changedFiles: Set<Long>,
    /** Tabs whose file cannot be read, which count as unsaved. */
    unreachableFiles: Set<Long>,
    onCloseTabs: (Set<Long>, Long?, (Long) -> Unit) -> Unit,
    onRename: (Long, String) -> Unit,
    /** Re-reads a tab from its source file, discarding unsaved changes. */
    onReload: (Long) -> Unit,
    searchQuery: String?,
    searchStatus: String,
    onSearchChanged: (String?) -> Unit,
    /** Bumped by Ctrl+F: leave Settings, focus the search field, and select its text. */
    searchFocusRequest: Int,
    /** The flag is true when the editor should take focus (toolbar buttons), false from the search field. */
    onSearchNext: (Boolean) -> Unit,
    onSearchPrevious: (Boolean) -> Unit,
    /** Null while the replace row is closed. */
    replaceText: String?,
    onReplaceChanged: (String?) -> Unit,
    /** Opens search with the replace row, seeding the query from a selection when search was closed. */
    onOpenReplace: () -> Unit,
    /** Bumped by Ctrl+H: leave Settings and focus the replace field (or find, while it is empty). */
    replaceFocusRequest: Int,
    /** Replace the selected match, then step; the flag works as for [onSearchNext]. */
    onReplaceNext: (Boolean) -> Unit,
    onReplacePrevious: (Boolean) -> Unit,
    /** Matches of the current query in the active file, for the Replace all confirmation. */
    matchCount: Int,
    onReplaceAll: () -> Unit,
    matchCase: Boolean,
    onMatchCaseChanged: (Boolean) -> Unit,
    wholeWord: Boolean,
    onWholeWordChanged: (Boolean) -> Unit,
    /** Whether the query is a regular expression. */
    byRegex: Boolean,
    onByRegexChanged: (Boolean) -> Unit,
    /** Newest first; each field's popup lists the entries containing what is typed. */
    findHistory: List<String>,
    replaceHistory: List<String>,
    onDeleteFindHistory: (String) -> Unit,
    onDeleteReplaceHistory: (String) -> Unit,
    showIndentGuides: Boolean,
    showWhitespace: Boolean,
    onIndentGuidesChanged: (Boolean) -> Unit,
    onWhitespaceChanged: (Boolean) -> Unit,
    fullScreen: Boolean,
    onFullScreenChanged: (Boolean) -> Unit,
    tabSize: Int,
    onTabSizeChanged: (Int) -> Unit,
    /** Whether the magnifier marks the spot the caret is taken from; null where it cannot, which hides the setting. */
    aimPoint: Boolean?,
    onAimPointChanged: (Boolean) -> Unit,
    automaticUpdates: Boolean,
    onAutomaticUpdatesChanged: (Boolean) -> Unit,
    updateCheckReady: Boolean,
    onCheckUpdates: () -> Unit,
    /** The plush notebook at the top-left corner; hidden, its width goes to the tabs. */
    showLogo: Boolean,
    onShowLogoChanged: (Boolean) -> Unit,
    /** Whether the Markdown preview fills a wide pane instead of keeping to a column in its middle. */
    previewFitWidth: Boolean,
    onPreviewFitWidthChanged: (Boolean) -> Unit,
    /** Whether the Markdown preview is black text on a white page instead of the app's own colors. */
    previewBlackOnWhite: Boolean,
    onPreviewBlackOnWhiteChanged: (Boolean) -> Unit,
    /** Whether a new Markdown file starts with the page of examples instead of empty. */
    markdownReference: Boolean,
    onMarkdownReferenceChanged: (Boolean) -> Unit,
    /** What the source, and code in the Markdown preview, are shown in; [fontFamily] has each font to draw with. */
    editorFont: EditorFont,
    onEditorFontChanged: (EditorFont) -> Unit,
    fontFamily: (EditorFont) -> FontFamily,
    /** The color the whole interface is derived from. */
    baseColor: BaseColor,
    onBaseColorChanged: (BaseColor) -> Unit,
    /** How solid the file bar and the toolbar are over the text beneath them, 0 to 1. */
    barOpacity: Float,
    onBarOpacityChanged: (Float) -> Unit,
    /** The editor's share of the window beside or above the preview, told when the divider is let go. */
    previewSplit: Float,
    onPreviewSplitChanged: (Float) -> Unit,
    /** Shared by every Markdown tab; other tabs show only the editor. */
    previewMode: PreviewMode,
    onPreviewModeChanged: (PreviewMode) -> Unit,
    /** Pictures stored beside the active Markdown file, and the answers to the preview's request to read them. */
    localImages: LocalImages = LocalImages.None,
    onAllowLocalImages: () -> Unit = {},
    onDeclineLocalImages: () -> Unit = {},
    onTask: (Int) -> Unit = {},
    /** A word held in the Markdown preview, to be selected in the source beside it. */
    onWord: (SourceWord) -> Unit = {},
    closing: List<Document>? = null,
    onCancelClose: () -> Unit = {},
    onConfirmClose: () -> Unit = {},
    /** [underToolbar] is false while a stacked preview sits between the editor and the bottom toolbar. */
    editor: @Composable (modifier: Modifier, dark: Boolean, underToolbar: Boolean) -> Unit,
    /** The editor of a tab, if it has been opened, for the preview to scroll with and to open at the same place. */
    sourcePane: (Long) -> SourcePane? = { null },
    /** By which the source is brought to what a full preview shows. */
    previewLink: PreviewLink = remember { PreviewLink() },
    overlays: @Composable () -> Unit = {},
) {
    val dark = isSystemInDarkTheme()
    val palette = remember(baseColor) { Palette(baseColor) }
    val colors = remember(palette, dark) {
        fun tone(picked: Long) = palette.tone(Color(picked))
        if (dark) darkColors(primary = palette.tone(AccentOnDark), background = tone(0xFF161D29),
            surface = tone(0xFF202B3A), onSurface = WhiteText,
            onBackground = WhiteText, onPrimary = tone(0xFF182C4B))
        else lightColors(primary = palette.tone(AccentOnLight), background = tone(0xFFEAF0F8),
            surface = Color(0xFFFFFDF8), onSurface = tone(0xFF293B52),
            onBackground = tone(0xFF293B52), onPrimary = Color.White)
    }
    CompositionLocalProvider(LocalPalette provides palette, LocalCodeFont provides fontFamily(editorFont)) { MaterialTheme(colors = colors) {
        var settingsOpen by rememberSaveable { mutableStateOf(false) }
        var showingSettings by rememberSaveable { mutableStateOf(false) }
        var lastDocumentId by rememberSaveable { mutableStateOf(workspace.activeId) }
        var renamingId by rememberSaveable { mutableStateOf<Long?>(null) }
        var reloadingId by rememberSaveable { mutableStateOf<Long?>(null) }
        var confirmReplaceAll by rememberSaveable { mutableStateOf(false) }
        var goingToLine by rememberSaveable { mutableStateOf(false) }
        var encodingId by rememberSaveable { mutableStateOf<Long?>(null) }
        LaunchedEffect(workspace.activeId) {
            if (lastDocumentId != workspace.activeId) showingSettings = false
            lastDocumentId = workspace.activeId
        }
        val previewAvailable = workspace.active.hasPreview && !showingSettings
        val preview = if (previewAvailable) previewMode else PreviewMode.Off
        // A full preview hides the editor, so the tools that act on it rest as they do behind Settings.
        val editorHidden = showingSettings || preview == PreviewMode.Full
        val searching = searchQuery != null && !editorHidden
        val replacing = searching && replaceText != null
        // The field that should take focus once it is composed; the find field moves between rows.
        var pendingFocus by remember { mutableStateOf<SearchFocus?>(null) }
        LaunchedEffect(searching) { if (searching) pendingFocus = SearchFocus.Find }
        LaunchedEffect(replacing) { if (!replacing && searching) pendingFocus = SearchFocus.Find }
        LaunchedEffect(searchFocusRequest) {
            if (searchFocusRequest > 0) { showingSettings = false; pendingFocus = SearchFocus.Find }
        }
        LaunchedEffect(replaceFocusRequest) {
            if (replaceFocusRequest > 0) {
                showingSettings = false
                pendingFocus = if (searchQuery.isNullOrEmpty()) SearchFocus.Find else SearchFocus.Replace
            }
        }
        LaunchedEffect(goToLineRequest) {
            if (goToLineRequest > 0) { showingSettings = false; goingToLine = true }
        }
        val currentSource by rememberUpdatedState(sourcePane)
        val currentDocument by rememberUpdatedState(workspace.activeId)
        val together = remember { ScrollTogether({ currentDocument }) { currentSource(it) } }
        val openDocuments = workspace.documents.mapTo(HashSet()) { it.id }
        SideEffect { previewLink.bring = together::bringSource; together.documents = openDocuments }
        // A tap on the empty part of a bar: the panes that show go to that end. Settings stay where they are.
        val goTo = { end: DocumentEnd -> together.goTo(end, sourceShows = !editorHidden) }
        val muted = colors.onSurface.copy(alpha = .6f)
        // Immersive chrome draws through the cutout area.
        val chromeInsets = if (fullScreen) WindowInsets.statusBars.union(WindowInsets.navigationBars)
            else WindowInsets.systemBars.union(WindowInsets.displayCutout).union(WindowInsets.waterfall)
        val density = LocalDensity.current
        // Docked-keyboard test: DeX's floating keyboard can report a small
        // IME inset even though it occupies no space along the bottom of the window.
        val dockedKeyboard = WindowInsets.ime.getBottom(density) - WindowInsets.navigationBars.getBottom(density) >
            with(density) { 48.dp.roundToPx() }
        val keyboardInsets = if (dockedKeyboard) WindowInsets.ime else WindowInsets(0)
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(colors.background, colors.surface)))) {
            // Samsung's docked DeX keyboard leaves its bottom navigation area transparent
            // even when navigation is hidden. Give the whole IME area a neutral backdrop
            // so that strip does not expose the editor's blue page background.
            Spacer(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .windowInsetsBottomHeight(keyboardInsets).background(Color.Black))
            Box(Modifier.fillMaxSize().windowInsetsPadding(chromeInsets).windowInsetsPadding(keyboardInsets)) {
                // Draw chrome over the full editor viewport so text scrolls beneath both bars.
                if (showingSettings) EditorSettings(editorFont, onEditorFontChanged, fontFamily, wordWrap, onWrapChanged, toolbarButtons, onToolbarButtonsChanged,
                    selectionPopupButtons, onSelectionPopupButtonsChanged, markdownPopupButtons, onMarkdownPopupButtonsChanged,
                    showIndentGuides, showWhitespace,
                    onIndentGuidesChanged, onWhitespaceChanged, fullScreen, onFullScreenChanged,
                    tabSize, onTabSizeChanged, aimPoint, onAimPointChanged, automaticUpdates, onAutomaticUpdatesChanged,
                    updateCheckReady, onCheckUpdates, previewFitWidth, onPreviewFitWidthChanged,
                    previewBlackOnWhite, onPreviewBlackOnWhiteChanged,
                    markdownReference, onMarkdownReferenceChanged,
                    baseColor, onBaseColorChanged, barOpacity, onBarOpacityChanged, showLogo, onShowLogoChanged,
                    onClose = { settingsOpen = false; showingSettings = false })
                else EditorWithPreview(preview, workspace.active.id, workspace.active.name, workspace.active.text,
                    if (replacing) ToolbarHeight * 2 else ToolbarHeight, dark, previewFitWidth, previewBlackOnWhite,
                    previewSplit, onPreviewSplitChanged, onPreviewModeChanged,
                    localImages, onAllowLocalImages, onDeclineLocalImages, onTask, onWord, together, editor)
                FileBar(workspace, changedFiles, unreachableFiles, onEmptyTap = { goTo(DocumentEnd.Top) },
                    onNew = { showingSettings = false; onNew(it) },
                    onSelect = { showingSettings = false; onSelect(it) }, onMove = onMove,
                    onClose = { id -> onCloseTabs(setOf(id), null) { lastDocumentId = it } },
                    onCloseAll = {
                        onCloseTabs(workspace.documents.map { it.id }.toSet(), null) {
                            lastDocumentId = it; settingsOpen = false; showingSettings = false
                        }
                    },
                    onCloseOthers = { keepId ->
                        onCloseTabs(workspace.documents.filterNot { it.id == keepId }.map { it.id }.toSet(), keepId) {
                            lastDocumentId = it; settingsOpen = false; showingSettings = false
                        }
                    },
                    onRename = { renamingId = it },
                    onReload = { id ->
                        // Ask first only when there are unsaved changes to lose.
                        if (workspace.documents.firstOrNull { it.id == id }?.modified == true) reloadingId = id
                        else onReload(id)
                    },
                    showLogo = showLogo, barOpacity = barOpacity, settingsOpen = settingsOpen, showingSettings = showingSettings,
                    onSettings = { showingSettings = true },
                    onCloseSettings = { settingsOpen = false; showingSettings = false },
                    onCloseOtherForSettings = {
                        onCloseTabs(workspace.documents.map { it.id }.toSet(), null) {
                            lastDocumentId = it; showingSettings = true
                        }
                    })
                BoxWithConstraints(Modifier.align(Alignment.BottomStart).fillMaxWidth()) {
                    val barWidth = maxWidth - ToolbarPadding * 2
                    // The view button is for Markdown and table tabs only. Settings has it too, whatever the
                    // tab behind it, so that the bar shows every choice made there.
                    val available = if (workspace.active.hasPreview || showingSettings) ToolbarButton.entries
                        else ToolbarButton.entries - ToolbarButton.MarkdownView
                    // The chosen buttons, as far as they fit beside the overflow button.
                    val resting = fittingButtons(toolbarButtons.intersect(available.toSet()), (barWidth / ToolWidth).toInt() - 1)
                    val (leading, following) = available.filter { it in resting }.partition { it.beforeSearch }
                    // Open search keeps its button, which also closes it, and leaves its field room to type in.
                    val trailing = if (!searching) following.toSet() else fittingButtons(following.toSet() + ToolbarButton.Search,
                        (((barWidth - SearchArrowsWidth - SearchGap - SearchFieldRoom) / ToolWidth).toInt() - 1).coerceAtLeast(1))
                    val fileToolsWidth = ToolWidth * leading.size
                    val textRoom = barWidth - fileToolsWidth - ToolWidth * (following.size + 1)
                    val showStatus = textRoom >= StatusRoom
                    val showPosition = textRoom >= PositionRoom && !editorHidden && !searching
                    // Field + prev + next; the field fills what is left beside the buttons after it.
                    val afterField = ToolWidth * (trailing.size + 1)
                    val searchFieldWidth = (barWidth - SearchArrowsWidth - SearchGap - afterField).coerceIn(96.dp, 264.dp)
                    val searchGroupWidth = searchFieldWidth + SearchArrowsWidth
                    // Open search may cover buttons to its left, the leftmost first; the menu has those as well.
                    val uncovered = if (!searching) leading.size
                        else ((barWidth - searchGroupWidth - afterField) / ToolWidth).toInt().coerceAtLeast(0)
                    val inMenu = available - trailing - leading.takeLast(uncovered).toSet()
                    val trailingWidth = ToolWidth * (trailing.size + 1)
                    val searchReveal by animateDpAsState(if (searching) searchGroupWidth else 0.dp,
                        tween(250, easing = FastOutSlowInEasing), label = "searchReveal")
                    val replaceReveal by animateDpAsState(if (replacing) 46.dp else 0.dp,
                        tween(250, easing = FastOutSlowInEasing), label = "replaceReveal")
                    val focusManager = LocalFocusManager.current
                    val closeSearch = { focusManager.clearFocus(); onSearchChanged(null) }
                    val closeReplace = { onReplaceChanged(null) }
                    val stacked = maxWidth < SideBySideMinWidth
                    val findGroup = @Composable { takesFocus: Boolean ->
                        SearchField("Search", "Search text", searching, takesFocus && pendingFocus == SearchFocus.Find,
                            { pendingFocus = null }, searchQuery.orEmpty(), searchStatus, { onSearchChanged(it) },
                            { onSearchNext(false) }, { onSearchPrevious(false) }, onClose = closeSearch,
                            ImeAction.Search, findHistory, onDeleteFindHistory, Modifier.width(searchFieldWidth),
                            // A status means a query is set; a zero count with one means nothing matched, once there is a result.
                            noMatches = searchStatus.isNotEmpty() && searchStatus != StillSearching && matchCount == 0) {
                            SearchToggle("Aa", "Match case", matchCase, onMatchCaseChanged)
                            SearchToggle("ab", "Whole word", wholeWord, onWholeWordChanged, bracketed = true)
                            if (byRegex || searchFieldWidth >= RegexToggleRoom) SearchToggle(".*", "Regular expression", byRegex, onByRegexChanged)
                        }
                        // The stepping buttons follow the field, on the side of the hand that holds the tools.
                        Spacer(Modifier.width(4.dp))
                        Tool(EditorIcons.Previous, "Previous match", { onSearchPrevious(true) }, !searchQuery.isNullOrEmpty())
                        Tool(EditorIcons.Next, "Next match", { onSearchNext(true) }, !searchQuery.isNullOrEmpty())
                    }
                    val redoHidden = ToolbarButton.Redo !in leading
                    var recentOpen by remember { mutableStateOf(false) }
                    // Over the Open button, or over the overflow button while Open is in its menu.
                    val recentMenu = @Composable {
                        RecentFilesMenu(recentOpen, recentFiles, onDismiss = { recentOpen = false },
                            onOpen = { recentOpen = false; showingSettings = false; onOpenRecent(it) }, onForget = onForgetRecent)
                    }
                    // Each button once, for the bar and the menu alike.
                    val tool = { button: ToolbarButton ->
                        when (button) {
                            // Long press, or a right click, lists the files opened before.
                            ToolbarButton.Open -> ToolAction(button.icon, "Open file", { showingSettings = false; onOpen() },
                                onLongClick = { recentOpen = true }, onLongClickLabel = "Recent files")
                            // Tap saves over the original file; long press picks a new name or location.
                            ToolbarButton.Save -> ToolAction(button.icon, "Save", onSave, !showingSettings,
                                onLongClick = onSaveAs, onLongClickLabel = "Save as")
                            // With Redo not in the bar, long press Undo redoes.
                            // Greyed out when there is nothing to undo, yet still pressable for that long press.
                            ToolbarButton.Undo -> ToolAction(button.icon, "Undo", onUndo,
                                (canUndo || (redoHidden && canRedo)) && !editorHidden, dimmed = !canUndo,
                                onLongClick = if (redoHidden) ({ if (canRedo) onRedo() }) else null,
                                onLongClickLabel = if (redoHidden) "Redo" else null)
                            ToolbarButton.Redo -> ToolAction(button.icon, "Redo", onRedo, canRedo && !editorHidden)
                            // Tap opens or closes search; long press opens or closes the replace row.
                            ToolbarButton.Search -> ToolAction(button.icon, if (searching) "Close search" else "Search",
                                { if (searchQuery == null) onSearchChanged("") else closeSearch() }, !editorHidden,
                                active = searching, onLongClick = { if (replacing) closeReplace() else onOpenReplace() },
                                onLongClickLabel = if (replacing) "Close replace" else "Replace")
                            // Each tap moves on: source only, split, preview only.
                            // The icon itself shows which, so it keeps the colour of the tools beside it.
                            ToolbarButton.MarkdownView -> ToolAction(when (previewMode) {
                                PreviewMode.Off -> EditorIcons.PreviewOff
                                PreviewMode.Split -> if (stacked) EditorIcons.PreviewBelow else EditorIcons.PreviewBeside
                                PreviewMode.Full -> EditorIcons.PreviewFull
                            }, button.label, {
                                // The keyboard has nothing to type into once only the preview shows.
                                if (previewMode.next == PreviewMode.Full) focusManager.clearFocus()
                                onPreviewModeChanged(previewMode.next)
                            }, previewAvailable, note = previewMode.name, description = "${button.label}: ${previewMode.name.lowercase()}")
                            ToolbarButton.WordWrap -> switchTool(button, wordWrap, onWrapChanged)
                            ToolbarButton.IndentGuides -> switchTool(button, showIndentGuides, onIndentGuidesChanged)
                            ToolbarButton.Whitespace -> switchTool(button, showWhitespace, onWhitespaceChanged)
                            ToolbarButton.GoToLine -> ToolAction(button.icon, button.label, { goingToLine = true }, !editorHidden)
                            ToolbarButton.Encoding -> ToolAction(button.icon, button.label,
                                { encodingId = workspace.active.id }, !showingSettings, note = workspace.active.encoding.label)
                            ToolbarButton.Settings -> ToolAction(button.icon, button.label, {
                                settingsOpen = true
                                showingSettings = true
                            }, active = showingSettings)
                        }
                    }
                    // What is only ever in the menu. Share comes last, so that it keeps its place when those for JSON come and go.
                    val menuOnly = listOfNotNull(
                        if (workspace.active.isJson) ToolAction(EditorIcons.FormatJson, "Format JSON", onFormatJson, !editorHidden) else null,
                        if (workspace.active.isJson) ToolAction(EditorIcons.CopyPath, "Copy path", onCopyJsonPath, !editorHidden, noteInMenu = jsonPath) else null,
                        ToolAction(EditorIcons.Share, "Share", onShare, !showingSettings))
                    Column(Modifier.fillMaxWidth()) {
                        // Replace lifts find into a tab that rises out of the toolbar over the replace group,
                        // and the replace field takes the find field's place below.
                        // Its end clears the bar's padding and the buttons after the field, less the tab's
                        // inset and flare, so the two fields line up.
                        if (replaceReveal > 0.dp) Box(Modifier.align(Alignment.End).padding(end = ToolbarPadding + trailingWidth - TabInset - TabFlare)
                            .height(replaceReveal).clipToBounds()) {
                            val barColor = toolbarColor(barOpacity)
                            Row(Modifier.wrapContentHeight(Alignment.Top, unbounded = true).height(46.dp)
                                .drawBehind { drawPath(tabHeaderPath(size, TabFlare.toPx(), 12.dp.toPx()), barColor) }
                                .padding(horizontal = TabFlare + TabInset), verticalAlignment = Alignment.CenterVertically) {
                                // Only the live copy takes focus, not one still sliding shut.
                                findGroup(replacing)
                            }
                        }
                        // Tools sit at the right edge so line starts stay readable through the translucent bar.
                        Row(Modifier.fillMaxWidth().height(46.dp).background(toolbarColor(barOpacity)).padding(horizontal = ToolbarPadding),
                            verticalAlignment = Alignment.CenterVertically) {
                            // As search opens, these slide left, and off the left edge when space runs out.
                            RightAnchored(fileToolsWidth, Modifier.weight(1f).fillMaxHeight()) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                    // Whatever the buttons leave, with the texts in it.
                                    Row(Modifier.weight(1f).fillMaxHeight().onEmptyTap { goTo(DocumentEnd.Bottom) },
                                        verticalAlignment = Alignment.CenterVertically) {
                                        if (showStatus) {
                                            Text(saveStatus, color = muted, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.End,
                                                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        if (showPosition) {
                                            Text(position, color = muted, fontSize = 11.sp)
                                            Spacer(Modifier.width(8.dp))
                                        }
                                    }
                                    leading.forEach { button ->
                                        key(button) {
                                            if (button == ToolbarButton.Open) Box {
                                                Tool(tool(button))
                                                if (button !in inMenu) recentMenu()
                                            } else Tool(tool(button))
                                        }
                                    }
                                }
                            }
                            // Kept composed while it slides shut, so closing animates too.
                            if (searchReveal > 0.dp) RightAnchored(searchGroupWidth, Modifier.width(searchReveal).fillMaxHeight()) {
                                Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                                    if (replacing) {
                                        SearchField("Replace", "Replace text", true, pendingFocus == SearchFocus.Replace,
                                            { pendingFocus = null }, replaceText.orEmpty(), "", { onReplaceChanged(it) },
                                            { onReplaceNext(false) }, { onReplacePrevious(false) }, onClose = closeReplace,
                                            ImeAction.Done, replaceHistory, onDeleteReplaceHistory, Modifier.width(searchFieldWidth),
                                            // Over the find tab, rather than covering it.
                                            historyGap = FieldToBarTop + 46.dp)
                                        Spacer(Modifier.width(4.dp))
                                        Tool(EditorIcons.ReplacePrevious, "Replace, then previous match", { onReplacePrevious(true) },
                                            !searchQuery.isNullOrEmpty())
                                        // Long press replaces every match, after a confirmation.
                                        Tool(EditorIcons.ReplaceNext, "Replace, then next match", { onReplaceNext(true) },
                                            !searchQuery.isNullOrEmpty(),
                                            onLongClick = { if (matchCount > 0) confirmReplaceAll = true },
                                            onLongClickLabel = "Replace all")
                                    } else findGroup(true)
                                }
                            }
                            ToolbarButton.entries.filterNot { it.beforeSearch }.forEach { button ->
                                key(button) { ToolSlot(button in trailing) { Tool(tool(button)) } }
                            }
                            OverflowTool(menuOnly, inMenu.map(tool), if (showStatus) null else saveStatus) {
                                if (ToolbarButton.Open in inMenu) recentMenu()
                            }
                        }
                    }
                }
            }
        }
        if (closing != null) AlertDialog(
            onDismissRequest = onCancelClose,
            title = { Text(if (closing.size == 1) "Close ${closing.single().name.ifBlank { "untitled.json" }}?" else "Close ${closing.size} tabs?") },
            text = { Text(if (closing.size == 1 && !closing.single().modified)
                "The file itself no longer has this text. Closing the tab discards it. Use Save as to keep it."
                else if (closing.size == 1) "This file has unsaved changes. Closing it discards them. Use Save to keep them."
                else "${closing.count { it.modified || it.id in unreachableFiles || it.id in changedFiles }} of these files have unsaved changes. Closing the tabs discards them. Use Save to keep them.") },
            confirmButton = { TextButton(onClick = onConfirmClose) { Text(if (closing.size == 1) "Close file" else "Close tabs") } },
            dismissButton = { TextButton(onClick = onCancelClose) { Text("Keep open") } },
        )
        if (confirmReplaceAll) {
            val query = searchQuery
            val replacement = replaceText
            if (query.isNullOrEmpty() || replacement == null || matchCount == 0) confirmReplaceAll = false
            else AlertDialog(
                onDismissRequest = { confirmReplaceAll = false },
                title = { Text("Replace all?") },
                text = {
                    val matches = if (matchCount == 1) "the 1 match" else "all $matchCount matches"
                    val how = listOfNotNull(if (matchCase) null else "any case", if (wholeWord) "whole words" else null,
                        if (byRegex) "regular expression" else null)
                        .joinToString(", ").let { if (it.isEmpty()) "" else " ($it)" }
                    Text(if (replacement.isEmpty()) "Delete $matches of \u201c$query\u201d$how? Undo restores them in one step."
                        else "Replace $matches of \u201c$query\u201d$how with \u201c$replacement\u201d? Undo restores them in one step.")
                },
                confirmButton = { TextButton(onClick = { confirmReplaceAll = false; onReplaceAll() }) {
                    Text(if (replacement.isEmpty()) "Delete all" else "Replace all")
                } },
                dismissButton = { TextButton(onClick = { confirmReplaceAll = false }) { Text("Cancel") } },
            )
        }
        workspace.documents.firstOrNull { it.id == reloadingId }?.let { document ->
            AlertDialog(
                onDismissRequest = { reloadingId = null },
                title = { Text("Reload ${document.name.ifBlank { "untitled.json" }}?") },
                text = { Text("This file has unsaved changes. Reloading replaces them with the saved file.") },
                confirmButton = { TextButton(onClick = { reloadingId = null; onReload(document.id) }) { Text("Reload") } },
                dismissButton = { TextButton(onClick = { reloadingId = null }) { Text("Cancel") } },
            )
        }
        if (goingToLine) GoToLineDialog(lineCount, onDismiss = { goingToLine = false },
            onGo = { goingToLine = false; onGoToLine(it) })
        workspace.documents.firstOrNull { it.id == encodingId }?.let { document ->
            EncodingDialog(document, onDismiss = { encodingId = null },
                onUseToSave = { encodingId = null; onEncodingChanged(document.id, it) },
                onReloadAs = { encodingId = null; onReloadAs(document.id, it) })
        }
        workspace.documents.firstOrNull { it.id == renamingId }?.let { document ->
            RenameDialog(document, onDismiss = { renamingId = null }, onRename = {
                onRename(document.id, it); renamingId = null
            })
        }
        overlays()
    } }
}

private enum class Pane { Editor, Preview, Divider, Handle, Grip }

/**
 * The editor, the preview of Markdown or of a table, or both: side by side, or stacked in a narrow window with
 * the space between the bars shared equally. Both panes reach under the bars, as the editor
 * does alone. The editor keeps its place in the composition through every arrangement, so its
 * view is not rebuilt as the preview comes and goes.
 */
@Composable
private fun EditorWithPreview(mode: PreviewMode, document: Long, name: String, text: String, bottomBars: Dp, dark: Boolean, fitWidth: Boolean,
    blackOnWhite: Boolean,
    split: Float, onSplitChanged: (Float) -> Unit, onModeChanged: (PreviewMode) -> Unit,
    images: LocalImages, onAllowImages: () -> Unit, onDeclineImages: () -> Unit, onTask: (Int) -> Unit, onWord: (SourceWord) -> Unit,
    together: ScrollTogether,
    editor: @Composable (Modifier, Boolean, Boolean) -> Unit) {
    val focus = LocalFocusManager.current
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val stacked = mode == PreviewMode.Split && maxWidth < SideBySideMinWidth
        // The editor's share of the room. It follows the finger, and is kept once the finger is off.
        var share by remember { mutableFloatStateOf(paneShare(split)) }
        LaunchedEffect(split) { share = paneShare(split) }
        val laidOut = remember { SplitLayout() }
        SideEffect { together.sourceHidden = mode == PreviewMode.Full }
        // The editor is there by now, and is laid out next.
        DisposableEffect(document, mode) {
            if (mode != PreviewMode.Full) together.showSource(document)
            onDispose {}
        }
        // Where the grip stays while it is held. A grip that moved along under the finger would
        // see the finger as standing still, and every other move would be dropped as a repeat.
        var held by remember(mode, stacked) { mutableStateOf<Int?>(null) }
        // The view the divider is being dragged into, while it is held past where a pane may
        // shrink to: the pane that would go is already out of sight, and letting go settles it.
        var leaving by remember(mode, stacked) { mutableStateOf<PreviewMode?>(null) }
        // The share to come back to after such a drag, when split view is next chosen.
        val before = remember { floatArrayOf(EvenSplit) }
        Layout({
            if (mode != PreviewMode.Full) editor(Modifier.layoutId(Pane.Editor), dark, !stacked || leaving == PreviewMode.Off)
            // Stacked, the editor above already clears the file bar and the logo.
            val topInset = if (stacked && leaving != PreviewMode.Full) 16.dp else PageInset
            val bottomInset = PageInset - ToolbarHeight + bottomBars
            if (mode != PreviewMode.Off && isTableFile(name)) TablePreview(document, name, text, topInset, bottomInset, together, Modifier.layoutId(Pane.Preview))
            else if (mode != PreviewMode.Off) MarkdownPreview(document, text, topInset, bottomInset,
                fitWidth, blackOnWhite, images, onAllowImages, onDeclineImages, together, onTask,
                onWord.takeIf { mode == PreviewMode.Split }, Modifier.layoutId(Pane.Preview))
            if (mode == PreviewMode.Split) {
                val colors = MaterialTheme.colors
                val dividerColor = lerp(colors.surface, colors.onSurface, .18f)
                Box(Modifier.layoutId(Pane.Divider).background(dividerColor))
                // In one piece with the divider, with a line along it to mark it as movable.
                Box(Modifier.layoutId(Pane.Handle).drawBehind {
                    // Rounded away from the divider only: the corners on its side are cut off.
                    val round = HandleDepth.toPx()
                    clipRect {
                        drawRoundRect(dividerColor, if (stacked) Offset(0f, -round) else Offset(-round, 0f),
                            if (stacked) Size(size.width, size.height + round) else Size(size.width + round, size.height),
                            CornerRadius(round))
                    }
                    val mark = if (stacked) Size(24.dp.toPx(), 2.dp.toPx()) else Size(2.dp.toPx(), 24.dp.toPx())
                    drawRoundRect(lerp(colors.surface, colors.onSurface, .55f), center - Offset(mark.width / 2, mark.height / 2),
                        mark, CornerRadius(mark.minDimension / 2))
                })
                SplitGrip(stacked, laidOut, share = { share }, onDragged = { to, past -> share = to; leaving = past },
                    onHeld = { holding ->
                        val past = leaving
                        held = if (holding) laidOut.gripStart else null
                        leaving = null
                        when {
                            holding -> before[0] = share
                            past == null -> onSplitChanged(share)
                            else -> {
                                share = before[0]
                                // The keyboard has nothing to type into once only the preview shows.
                                if (past == PreviewMode.Full) focus.clearFocus()
                                onModeChanged(past)
                            }
                        }
                    }, Modifier.layoutId(Pane.Grip))
            }
        }, Modifier.fillMaxSize().then(if (mode != PreviewMode.Split) Modifier else Modifier.scrollsTogether(together, laidOut::paneAt))) { measurables, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val editorPane = measurables.firstOrNull { it.layoutId == Pane.Editor }
            val previewPane = measurables.firstOrNull { it.layoutId == Pane.Preview }
            val divider = measurables.firstOrNull { it.layoutId == Pane.Divider }
            val handle = measurables.firstOrNull { it.layoutId == Pane.Handle }
            val grip = measurables.firstOrNull { it.layoutId == Pane.Grip }
            val line = if (divider == null) 0 else DividerWidth.roundToPx()
            // Stacked, the panes share what the bars leave clear, so neither can end up all behind one.
            val top = if (stacked) FileBarHeight.roundToPx() else 0
            val shared = (if (stacked) height - top - bottomBars.roundToPx() - line else width - line).coerceAtLeast(0)
            laidOut.room = shared
            laidOut.stacked = stacked
            // Where the editor ends: the window's edge, or the divider when both panes show.
            val cut = when {
                editorPane == null -> 0
                previewPane == null -> if (stacked) height else width
                else -> (top + (shared * share).roundToInt()).coerceIn(0, (if (stacked) height else width) - line)
            }
            val rest = cut + line
            // A pane the divider is dragged into takes the whole window, over the other.
            val whole = Constraints.fixed(width, height)
            val editorPlaceable = editorPane?.measure(when {
                leaving == PreviewMode.Off -> whole
                stacked -> Constraints.fixed(width, cut)
                else -> Constraints.fixed(cut, height)
            })
            val dividerPlaceable = divider?.measure(
                if (stacked) Constraints.fixed(width, line) else Constraints.fixed(line, height))
            val previewPlaceable = previewPane?.measure(when {
                leaving == PreviewMode.Full -> whole
                stacked -> Constraints.fixed(width, height - rest)
                else -> Constraints.fixed(width - rest, height)
            })
            // Something [depth] deep and [length] long in the middle of the divider, coming out of it from [start] on.
            fun onDivider(start: Int, depth: Int, length: Int): IntRect {
                val aside = ((if (stacked) width else height) - length) / 2
                return if (stacked) IntRect(aside, start, aside + length, start + depth)
                else IntRect(start, aside, start + depth, aside + length)
            }
            val handlePlace = onDivider(rest, HandleDepth.roundToPx(), HandleLength.roundToPx())
            val handlePlaceable = handle?.measure(Constraints.fixed(handlePlace.width, handlePlace.height))
            val gripStart = held ?: cut
            val gripPlace = onDivider(gripStart, GripDepth.roundToPx(), GripLength.roundToPx())
            val gripPlaceable = grip?.measure(Constraints.fixed(gripPlace.width, gripPlace.height))
            laidOut.sourceEnd = cut
            laidOut.previewStart = rest
            laidOut.gripStart = gripStart
            laidOut.grip = gripPlace
            layout(width, height) {
                // The editor stays placed under a preview that covers it: it is a view of its own, and keeps its size.
                editorPlaceable?.place(0, 0)
                if (leaving == PreviewMode.Full) previewPlaceable?.place(0, 0)
                else if (leaving == null) {
                    if (stacked) { dividerPlaceable?.place(0, cut); previewPlaceable?.place(0, rest) }
                    else { dividerPlaceable?.place(cut, 0); previewPlaceable?.place(rest, 0) }
                    handlePlaceable?.place(handlePlace.left, handlePlace.top)
                }
                gripPlaceable?.place(gripPlace.left, gripPlace.top)
            }
        }
    }
}

/** Where the split last put things, in pixels: the [room] the two panes have between them, the divider's edges, and the grip. */
private class SplitLayout {
    var room = 0
    var stacked = false
    var sourceEnd = 0
    var previewStart = 0
    var gripStart = 0
    var grip = IntRect.Zero

    /** The pane at [point]; none on the divider and the grip. */
    fun paneAt(point: Offset): TouchedPane? {
        val place = if (stacked) point.y else point.x
        return when {
            grip.contains(IntOffset(point.x.toInt(), point.y.toInt())) -> null
            place < sourceEnd -> TouchedPane.Source
            place >= previewStart -> TouchedPane.Preview
            else -> null
        }
    }
}

/**
 * Takes hold of the divider between editor and preview, unseen over its handle and a little
 * around that. Dragging it moves the divider, and a double tap puts the divider back in the middle.
 * [share] is the editor's share of the room the panes have. [onDragged] tells the share the
 * drag has reached, and the view it asks for once it is past where a pane may shrink to;
 * [onHeld] tells when a drag begins and when the choice is made.
 */
@Composable
private fun SplitGrip(stacked: Boolean, laidOut: SplitLayout, share: () -> Float, onDragged: (Float, PreviewMode?) -> Unit,
    onHeld: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val held by rememberUpdatedState(onHeld)
    Box(modifier.semantics { contentDescription = "Divider between editor and view" }
        .pointerInput(Unit) { detectTapGestures(onDoubleTap = { onDragged(EvenSplit, null); held(false) }) }
        .pointerInput(stacked, laidOut) {
            var from = EvenSplit
            var dragged = 0f
            detectDragGestures(onDragStart = { from = share(); dragged = 0f; held(true) }, onDragEnd = { held(false) },
                onDragCancel = { held(false) }) { change, by ->
                change.consume()
                dragged += if (stacked) by.y else by.x
                val room = laidOut.room.toFloat()
                onDragged(draggedShare(from, dragged, room), draggedPast(from, dragged, room))
            }
        })
}

@Composable
private fun FileBar(
    workspace: Workspace,
    changedFiles: Set<Long>,
    unreachableFiles: Set<Long>,
    onEmptyTap: () -> Unit,
    onNew: (NewFile) -> Unit,
    onSelect: (Long) -> Unit,
    onMove: (Long, Int) -> Unit,
    onClose: (Long) -> Unit,
    onCloseAll: () -> Unit,
    onCloseOthers: (Long) -> Unit,
    onRename: (Long) -> Unit,
    onReload: (Long) -> Unit,
    showLogo: Boolean,
    barOpacity: Float,
    settingsOpen: Boolean,
    showingSettings: Boolean,
    onSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onCloseOtherForSettings: () -> Unit,
) {
    val colors = MaterialTheme.colors
    val newTabReveal = remember { BringIntoViewRequester() }
    val density = LocalDensity.current
    val scroll = rememberScrollState()
    val order by rememberUpdatedState(workspace.documents.map { it.id })
    val moved by rememberUpdatedState(onMove)
    val drag = remember(density) { TabDrag(scroll, density, TabGap, { order }, { id, place -> moved(id, place) }) }
    LaunchedEffect(drag, drag.taken) { drag.run() }
    val starts = if (drag.lifted != null) drag.starts() else null
    // The mark deliberately overflows this slim strip onto the text below it.
    Box(Modifier.fillMaxWidth().height(FileBarHeight).background(toolbarColor(barOpacity)).onEmptyTap(onEmptyTap)) {
        BoxWithConstraints(Modifier.fillMaxSize().padding(start = if (showLogo) 90.dp else 4.dp, end = 4.dp)) {
            // The row takes the taps that just miss a tab, between two or above one, so that they do not
            // count as on the empty bar.
            Row(Modifier.fillMaxSize().horizontalScroll(scroll).widthIn(min = maxWidth)
                .wrapContentWidth(Alignment.End).onEmptyTap {},
                verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(TabGap)) {
                workspace.documents.forEachIndexed { index, document ->
                    key(document.id) {
                        val active = !showingSettings && document.id == workspace.activeId
                        val start = starts?.get(index)
                        val reveal = remember { BringIntoViewRequester() }
                        LaunchedEffect(workspace.activeId, workspace.documents.size, showingSettings) {
                            if (active) {
                                if (document.id == workspace.documents.last().id) newTabReveal.bringIntoView()
                                reveal.bringIntoView()
                            }
                        }
                        FileTab(document.name, document.modified || document.id in unreachableFiles, document.id in changedFiles,
                            fileIcon(document.name),
                            active, { onSelect(document.id) }, { onClose(document.id) }, onCloseAll,
                            { onCloseOthers(document.id) }, workspace.documents.size > 1 || settingsOpen,
                            { onRename(document.id) },
                            document.sourceUri?.let { { onReload(document.id) } },
                            Modifier.zIndex(if (drag.lifted == document.id) 1f else 0f)
                                .offset { IntOffset(if (start == null) 0 else drag.offset(document.id, start), 0) }
                                .onSizeChanged { drag.measured(document.id, it.width) }
                                .bringIntoViewRequester(reveal), drag, document.id)
                    }
                }
                if (settingsOpen) {
                    val reveal = remember { BringIntoViewRequester() }
                    LaunchedEffect(showingSettings) {
                        if (showingSettings) { newTabReveal.bringIntoView(); reveal.bringIntoView() }
                    }
                    FileTab("Settings", false, false, EditorIcons.Settings, showingSettings, onSettings,
                        onCloseSettings, onCloseAll, onCloseOtherForSettings, workspace.documents.isNotEmpty(),
                        null, null, Modifier.bringIntoViewRequester(reveal))
                }
                NewFileTab(onNew, Modifier.bringIntoViewRequester(newTabReveal))
            }
        }
        Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(1.dp).background(
            Brush.horizontalGradient(listOf(Color.Transparent, colors.primary, colors.primary.copy(alpha = .15f), Color.Transparent))))
        if (showLogo) Image(
            painterResource(Res.drawable.plush_notebook), "NotebookPlush logo",
            Modifier.align(Alignment.TopStart).offset(x = 2.dp, y = 2.dp)
                .wrapContentSize(Alignment.TopStart, unbounded = true).requiredSize(80.dp)
                .drawBehind {
                    val radius = size.minDimension * .48f
                    drawCircle(Brush.radialGradient(listOf(Color.Black.copy(alpha = .22f), Color.Transparent),
                        Offset(center.x, center.y + 8.dp.toPx()), radius), radius, Offset(center.x, center.y + 8.dp.toPx()))
                },            colorFilter = LocalPalette.current.pictureMatrix?.let { ColorFilter.colorMatrix(it) },
        )
    }
}

/** A tap that nothing in here takes for itself, as a tab or a button would. */
@Composable
private fun Modifier.onEmptyTap(onTap: () -> Unit): Modifier {
    val tapped by rememberUpdatedState(onTap)
    return pointerInput(Unit) { detectTapGestures { tapped() } }
}

/**
 * A mouse's right button for what touch does with a long press: opening a menu. It has to come
 * before the clickable it goes with, and takes the whole click from it, so that asking for a
 * tab's menu does not also select the tab. A long press with the mouse still works as well.
 */
@Composable
private fun Modifier.onRightClick(onRightClick: () -> Unit): Modifier {
    val clicked by rememberUpdatedState(onRightClick)
    return pointerInput(Unit) {
        awaitEachGesture {
            val press = awaitPointerEvent(PointerEventPass.Initial)
            if (press.type == PointerEventType.Press && press.buttons.isSecondaryPressed) {
                press.changes.forEach { it.consume() }
                clicked()
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    event.changes.forEach { it.consume() }
                } while (event.changes.any { it.pressed })
            }
        }
    }
}

/** A tap starts a plain text file; a long press, or a right click, offers the kinds there are. */
@Composable
private fun NewFileTab(onNew: (NewFile) -> Unit, modifier: Modifier) {
    var menu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(topStart = 11.dp, topEnd = 11.dp)
    Box(modifier) {
        Box(Modifier.width(40.dp).height(46.dp).shadow(2.dp, shape)
            .background(tabFace(active = false), shape).clip(shape)
            .onRightClick { menu = true }
            .combinedClickable(role = Role.Button, onClick = { onNew(NewFile.Text) },
                onLongClick = { menu = true }, onLongClickLabel = "Choose the kind of file")
            .semantics { contentDescription = "New file" }, contentAlignment = Alignment.Center) {
            Text("+", color = tabBehindInk(), fontSize = 20.sp)
        }
        MaterialTheme(shapes = MaterialTheme.shapes.copy(small = RoundedCornerShape(12.dp))) {
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                NewFile.entries.forEach { kind ->
                    TabMenuItem(kind.menuLabel, when (kind) {
                        NewFile.Json -> EditorIcons.Json
                        NewFile.Markdown -> EditorIcons.Markdown
                        NewFile.Text -> EditorIcons.File
                    }) { menu = false; onNew(kind) }
                }
            }
        }
    }
}

@Composable
private fun FileTab(name: String, modified: Boolean, changedOutside: Boolean, icon: ImageVector, active: Boolean,
    onClick: () -> Unit, onClose: () -> Unit, onCloseAll: () -> Unit,
    onCloseOthers: () -> Unit, hasOtherTabs: Boolean, onRename: (() -> Unit)?, onReload: (() -> Unit)?,
    modifier: Modifier, drag: TabDrag? = null, id: Long? = null) {
    val colors = MaterialTheme.colors
    var menu by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(topStart = 11.dp, topEnd = 11.dp)
    val lifted = id != null && drag?.lifted == id
    // Over the other tabs a lifted one has to hide them, as thin as the tabs behind the active one are.
    val face = if (lifted) tabFace(active).compositeOver(toolbarColor(1f)) else tabFace(active)
    val ink = if (active) colors.primary else tabBehindInk()
    Box(modifier) {
        Row(Modifier.height(46.dp).widthIn(min = 88.dp, max = 168.dp).shadow(if (lifted) 10.dp else if (active) 6.dp else 2.dp, shape)
            .background(face, shape).clip(shape).onRightClick { menu = true }
            .then(if (drag == null || id == null) Modifier else Modifier.tabDrag(drag, id, { menu }, { menu = false }))
            .combinedClickable(role = Role.Tab, onClick = onClick,
                onLongClick = { menu = true }, onLongClickLabel = "Tab options")
            .semantics { selected = active; contentDescription = when {
                icon == EditorIcons.Settings -> "Settings tab"
                changedOutside -> "File tab: $name, changed outside"
                else -> "File tab: $name"
            } }
            .drawBehind {
                if (active) drawRect(colors.primary, Offset(0f, size.height - 3.dp.toPx()),
                    androidx.compose.ui.geometry.Size(size.width, 3.dp.toPx()))
            }.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon,
                null, tint = ink, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(name.ifBlank { "untitled.json" }, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = ink, fontSize = 13.sp,
                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                modifier = Modifier.weight(1f, fill = false))
            if (changedOutside) {
                Spacer(Modifier.width(5.dp))
                Icon(EditorIcons.Reload, null, Modifier.size(15.dp), tint = if (colors.isLight) ChangedOutside else ChangedOutsideDark)
            } else if (modified) Text(" •", color = colors.primary, fontSize = 16.sp)
        }
        MaterialTheme(shapes = MaterialTheme.shapes.copy(small = RoundedCornerShape(12.dp))) {
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false },
                modifier = Modifier.widthIn(min = 220.dp, max = 360.dp)) {
                // Full-title band, including its bleed into the menu's 8 dp padding.
                Row(Modifier.layout { measurable, constraints ->
                    val bleed = 8.dp.roundToPx()
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height - bleed) { placeable.place(0, -bleed) }
                }.fillMaxWidth().background(lerp(colors.surface, Color.Black, .08f))
                    .padding(start = 14.dp, end = 16.dp, top = 15.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(3.dp).height(17.dp).background(colors.primary, RoundedCornerShape(2.dp)))
                    Text(name, color = colors.onSurface, fontFamily = FontFamily.Serif, fontSize = 17.sp)
                }
                Divider(color = colors.onSurface.copy(alpha = .12f))
                TabMenuItem("Close tab", EditorIcons.Close) { menu = false; onClose() }
                TabMenuItem("Close all tabs", CloseAllTabsIcon) { menu = false; onCloseAll() }
                TabMenuItem("Close other tabs", CloseOtherTabsIcon, enabled = hasOtherTabs) { menu = false; onCloseOthers() }
                if (onRename != null) TabMenuItem("Rename", EditorIcons.Rename) { menu = false; onRename() }
                if (onReload != null) TabMenuItem("Reload from file", EditorIcons.Reload) { menu = false; onReload() }
            }
        }
    }
}

@Composable
private fun TabMenuItem(label: String, icon: ImageVector, enabled: Boolean = true, onClick: () -> Unit) {
    DropdownMenuItem(onClick = onClick, enabled = enabled) {
        Icon(icon, null, Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Text(label, fontSize = 14.sp)
    }
}

@Composable
private fun RenameDialog(document: Document, onDismiss: () -> Unit, onRename: (String) -> Unit) {
    var name by rememberSaveable(document.id, stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(document.name, TextRange(0, document.name.length)))
    }
    val focus = remember { FocusRequester() }
    val filename = name.text.trim()
    val valid = filename.isNotEmpty() && filename.none { it == '/' || it == '\\' || it.isISOControl() }
    LaunchedEffect(document.id) { focus.requestFocus() }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("Rename tab") },
        text = { OutlinedTextField(name, onValueChange = { name = it }, singleLine = true,
            label = { Text("Filename") }, isError = !valid, modifier = Modifier.fillMaxWidth().focusRequester(focus)) },
        confirmButton = { TextButton(onClick = { onRename(filename) }, enabled = valid) { Text("Rename") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

/** Asks for a line by its number; one past the end goes to the last line. */
@Composable
private fun GoToLineDialog(lineCount: Int, onDismiss: () -> Unit, onGo: (Int) -> Unit) {
    var typed by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val line = lineNumber(typed, lineCount)
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("Go to line") },
        text = { OutlinedTextField(typed, onValueChange = { typed = it }, singleLine = true,
            label = { Text("Line, 1 to $lineCount") }, isError = typed.isNotBlank() && line == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Go),
            keyboardActions = KeyboardActions(onGo = { if (line != null) onGo(line) }),
            modifier = Modifier.fillMaxWidth().focusRequester(focus)) },
        confirmButton = { TextButton(onClick = { if (line != null) onGo(line) }, enabled = line != null) { Text("Go") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

/**
 * A tab's encoding, and the two things another one can be wanted for: to save the text in it from
 * now on, or, when the file was read in the wrong one and its letters look wrong, to read it again.
 */
@Composable
private fun EncodingDialog(document: Document, onDismiss: () -> Unit, onUseToSave: (TextEncoding) -> Unit,
    onReloadAs: (TextEncoding) -> Unit) {
    val colors = MaterialTheme.colors
    var chosen by rememberSaveable(document.id) { mutableStateOf(document.encoding) }
    val hasFile = document.sourceUri != null
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text("Text encoding") },
        text = {
            Column {
                Text(if (hasFile) "Reload the file if its letters look wrong, or save it in another encoding from now on."
                    else "What this file will be saved in.", fontSize = 13.sp)
                Spacer(Modifier.height(8.dp))
                Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).selectableGroup()) {
                    TextEncoding.entries.forEach { encoding ->
                        Row(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(8.dp))
                            .selectable(encoding == chosen, role = Role.RadioButton, onClick = { chosen = encoding }),
                            verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(encoding == chosen, onClick = null, modifier = Modifier.padding(horizontal = 8.dp),
                                colors = RadioButtonDefaults.colors(selectedColor = colors.primary))
                            Text(encoding.label, color = colors.onSurface, fontSize = 14.sp)
                        }
                    }
                }
                if (hasFile && document.modified) {
                    Spacer(Modifier.height(8.dp))
                    Text("This file has unsaved changes. Reloading discards them.", color = colors.error, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            if (hasFile) TextButton(onClick = { onReloadAs(chosen) }) { Text("Reload") }
            TextButton(onClick = { onUseToSave(chosen) }, enabled = chosen != document.encoding) { Text("Use to save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

/** What a toolbar button does and how it stands, for the bar and the overflow menu to show in their own ways. */
private class ToolAction(val icon: ImageVector, val label: String, val onClick: () -> Unit, val enabled: Boolean = true,
    val active: Boolean = false, val dimmed: Boolean = false,
    val onLongClick: (() -> Unit)? = null, val onLongClickLabel: String? = null,
    /** What it is set to, which the menu has room to say. */
    val note: String? = null,
    /** Works out the [note] when the menu opens, for one that takes a while. Without one there is nothing to do. */
    val noteInMenu: (() -> String?)? = null,
    /** What a screen reader says for it in the bar, when its icon shows more than [label] tells. */
    val description: String = label)

/** A setting as a button that turns it on and off, in the accent color while it is on. */
private fun switchTool(button: ToolbarButton, on: Boolean, onChanged: (Boolean) -> Unit) =
    ToolAction(button.icon, button.label, { onChanged(!on) }, active = on, note = if (on) "On" else "Off")

@Composable
private fun Tool(action: ToolAction) = Tool(action.icon, action.description, action.onClick, action.enabled, action.active,
    action.dimmed, action.onLongClick, action.onLongClickLabel)

/** Room for one toolbar button that opens and closes with the search field's slide instead of jumping. */
@Composable
private fun ToolSlot(shown: Boolean, content: @Composable () -> Unit) {
    val width by animateDpAsState(if (shown) ToolWidth else 0.dp, tween(250, easing = FastOutSlowInEasing), label = "toolSlot")
    if (width > 0.dp) Box(Modifier.width(width).clipToBounds()) {
        Box(Modifier.wrapContentWidth(Alignment.End, unbounded = true)) { content() }
    }
}

/**
 * The three dots at the toolbar's right end, and their menu: first what is only ever there, [menuOnly],
 * then, below a line, the [buttons] that are not in the bar, and the save [status] when the bar has no
 * room for it. A plain popup, for the reason [HistoryMenu] has.
 */
@Composable
private fun OverflowTool(menuOnly: List<ToolAction>, buttons: List<ToolAction>, status: String?, anchored: @Composable () -> Unit) {
    var open by remember { mutableStateOf(false) }
    // Room above the button, so that in a short window the menu scrolls rather than covering the toolbar.
    var anchorTop by remember { mutableStateOf(Float.MAX_VALUE) }
    Box(Modifier.onGloballyPositioned { anchorTop = it.positionInWindow().y }) {
        Tool(EditorIcons.More, "More tools", { open = true }, active = open)
        anchored()
        if (!open) return@Box
        val density = LocalDensity.current
        val gap = toolbarMenuGap()
        val above = WindowInsets.systemBars.union(WindowInsets.displayCutout).getTop(density)
        val room = with(density) { (anchorTop - gap - above).toDp() } - 8.dp
        Popup(remember(gap) { StandOnEdgeAbove(gap) }, onDismissRequest = { open = false }, properties = PopupProperties(focusable = true)) {
            Card(shape = RoundedCornerShape(12.dp), elevation = 8.dp) { Column(Modifier.widthIn(min = 220.dp).width(IntrinsicSize.Max)
                .heightIn(max = room.coerceAtLeast(ToolMenuRowHeight)).verticalScroll(rememberScrollState()).padding(vertical = 4.dp)) {
                menuOnly.forEach { action -> ToolMenuItem(action) { open = false } }
                if (buttons.isNotEmpty()) Divider(color = MaterialTheme.colors.onSurface.copy(alpha = .12f))
                buttons.forEach { action -> ToolMenuItem(action) { open = false } }
                if (status != null) Text(status, Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    color = MaterialTheme.colors.onSurface.copy(alpha = .6f), fontSize = 11.sp)
            } }
        }
    }
}

/** From the top of a toolbar button to the bottom of its menu, which stands just clear of the toolbar. */
@Composable
private fun toolbarMenuGap(): Int =
    with(LocalDensity.current) { (ToolbarHeight - ToolWidth).roundToPx() / 2 + 4.dp.roundToPx() }

/** A toolbar button as a menu item. It takes the button's long press too, which a stock menu item would not. */
@Composable
private fun ToolMenuItem(action: ToolAction, onDone: () -> Unit) {
    val colors = MaterialTheme.colors
    val note = action.note ?: if (action.enabled) remember { action.noteInMenu?.invoke() } else null
    val enabled = action.enabled && (action.noteInMenu == null || note != null)
    val tint = when {
        !enabled || action.dimmed -> colors.onSurface.copy(alpha = .38f)
        action.active -> colors.primary
        else -> colors.onSurface
    }
    Row(Modifier.fillMaxWidth().height(ToolMenuRowHeight).semantics { selected = action.active }
        .then(action.onLongClick?.let { held -> Modifier.onRightClick { onDone(); held() } } ?: Modifier)
        .combinedClickable(enabled = enabled, role = Role.Button, onClick = { onDone(); action.onClick() },
            onLongClick = action.onLongClick?.let { held -> { onDone(); held() } }, onLongClickLabel = action.onLongClickLabel)
        .padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(action.icon, null, Modifier.size(18.dp), tint = tint)
        Spacer(Modifier.width(12.dp))
        Text(action.label, color = tint, fontSize = 14.sp)
        if (note != null) {
            Spacer(Modifier.widthIn(min = 24.dp).weight(1f))
            // Of a long path the end tells the most.
            Text(note, Modifier.widthIn(max = 200.dp), color = colors.onSurface.copy(alpha = .6f), fontSize = 12.sp,
                maxLines = 1, overflow = TextOverflow.StartEllipsis)
        }
    }
}

@Composable
private fun Tool(icon: ImageVector, label: String, onClick: () -> Unit, enabled: Boolean = true, active: Boolean = false,
    dimmed: Boolean = false, onLongClick: (() -> Unit)? = null, onLongClickLabel: String? = null) {
    Box(Modifier.size(ToolWidth).semantics { selected = active }
        // A mouse's right click does what a long press does.
        .then(if (onLongClick != null && enabled) Modifier.onRightClick(onLongClick) else Modifier)
        .combinedClickable(enabled = enabled, role = Role.Button,
            interactionSource = null, indication = ripple(bounded = false, radius = 22.dp),
            onClick = onClick, onLongClick = onLongClick, onLongClickLabel = onLongClickLabel),
        contentAlignment = Alignment.Center) {
        Icon(icon, label, Modifier.size(18.dp), tint = when {
            !enabled || dimmed -> MaterialTheme.colors.onSurface.copy(alpha = .25f)
            active -> MaterialTheme.colors.primary
            else -> MaterialTheme.colors.onSurface.copy(alpha = .7f)
        })
    }
}

private enum class SearchFocus { Find, Replace }

/** Rows the history popup is tall before it scrolls, and the height of each. */
private const val HistoryMenuRows = 6
private val HistoryMenuRowHeight = 42.dp
/** The most matches the popup lists; typing narrows them. */
private const val HistoryMenuLimit = 50

@Composable
private fun SearchField(placeholder: String, description: String, open: Boolean, wantFocus: Boolean, onFocused: () -> Unit,
    query: String, status: String, onQueryChanged: (String) -> Unit,
    onNext: () -> Unit, onPrevious: () -> Unit, onClose: () -> Unit, imeAction: ImeAction,
    history: List<String>, onDeleteHistory: (String) -> Unit, modifier: Modifier,
    /** From the field's top to the edge its history popup stands on: the bar's, or the find tab's. */
    historyGap: Dp = FieldToBarTop,
    /** Shows the query in the error colour, in place of spelling out "No matches" in the field. */
    noMatches: Boolean = false,
    toggles: @Composable () -> Unit = {}) {
    val colors = MaterialTheme.colors
    val focus = remember { FocusRequester() }
    var field by remember { mutableStateOf(TextFieldValue(query, TextRange(query.length))) }
    var focused by remember { mutableStateOf(false) }
    var historyOpen by remember { mutableStateOf(false) }
    // A query set from outside (Ctrl+F with a selection) arrives fully selected, ready to retype.
    if (field.text != query) field = TextFieldValue(query, TextRange(0, query.length))
    LaunchedEffect(wantFocus) {
        if (wantFocus) {
            field = field.copy(selection = TextRange(0, field.text.length))
            focus.requestFocus()
            onFocused()
        }
    }
    val matches = remember(history, query) {
        val needle = query.trim()
        history.asSequence().filter { needle.isEmpty() || it.contains(needle, ignoreCase = true) }
            .take(HistoryMenuLimit).toList()
    }
    Box(modifier) {
        BasicTextField(field, {
            val edited = it.text != field.text
            field = it
            if (open && edited) { historyOpen = true; onQueryChanged(it.text) }
        },
            Modifier.fillMaxWidth().height(32.dp).focusRequester(focus).semantics { contentDescription = description }
                // The popup does not take focus, so tapping the field can count as an outside dismissal
                // without another focus change. Watch the first touch, unconsumed, and reopen it.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        historyOpen = true
                    }
                }
                .onFocusChanged { state ->
                    focused = state.isFocused
                    historyOpen = when {
                        !state.isFocused -> false
                        field.text.isEmpty() -> true
                        else -> historyOpen
                    }
                }
                .onPreviewKeyEvent { event ->
                    // Hardware keyboards: Enter / Shift+Enter step (find) or replace and step, Escape closes.
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (event.key) {
                        Key.Enter, Key.NumPadEnter -> { historyOpen = false; if (event.isShiftPressed) onPrevious() else onNext(); true }
                        Key.Escape -> { if (historyOpen && matches.isNotEmpty()) historyOpen = false else onClose(); true }
                        else -> false
                    }
                },
            singleLine = true,
            textStyle = TextStyle(color = if (noMatches) colors.error else colors.onSurface, fontSize = 14.sp),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(imeAction = imeAction),
            keyboardActions = KeyboardActions(onSearch = { historyOpen = false; onNext() }, onDone = { historyOpen = false; onNext() }),
            decorationBox = { inner ->
                Row(Modifier.fillMaxSize().background(colors.surface.copy(alpha = .55f), RoundedCornerShape(8.dp))
                    .padding(start = 10.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) Text(placeholder, color = colors.onSurface.copy(alpha = .45f), fontSize = 14.sp, maxLines = 1)
                        inner()
                    }
                    if (status.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Text(status, color = colors.onSurface.copy(alpha = .6f), fontSize = 11.sp, maxLines = 1)
                    }
                    // Runs after the field's watcher above, so a toggle tap leaves the history shut.
                    Row(Modifier.pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                            historyOpen = false
                        }
                    }, verticalAlignment = Alignment.CenterVertically) { toggles() }
                    if (query.isNotEmpty()) EraserButton("Clear ${placeholder.lowercase()} text", {
                        field = TextFieldValue("")
                        historyOpen = true
                        onQueryChanged("")
                    }, height = 32.dp)
                    else Spacer(Modifier.width(8.dp))
                }
            })
        HistoryMenu(focused && historyOpen && matches.isNotEmpty(), matches, placeholder, historyGap,
            onDismiss = { historyOpen = false },
            onSelect = { value ->
                historyOpen = false
                field = TextFieldValue(value, TextRange(value.length))
                onQueryChanged(value)
            },
            onDelete = onDeleteHistory)
    }
}

/** The 32 dp fields sit centred in 46 dp rows, this far below the row's top edge. */
private val FieldToBarTop = 7.dp

/**
 * A field's earlier values, newest first, as in Easynews: six rows tall and scrolling past that,
 * each with an eraser that forgets it. It never takes focus, so typing carries on in the field.
 * A plain popup rather than a DropdownMenu: that keeps 48 dp clear of the window's bottom edge,
 * which left a sliver of editor between it and the bar.
 */
@Composable
private fun BoxScope.HistoryMenu(expanded: Boolean, matches: List<String>, label: String, gap: Dp, onDismiss: () -> Unit,
    onSelect: (String) -> Unit, onDelete: (String) -> Unit) {
    val colors = MaterialTheme.colors
    val density = LocalDensity.current
    // Room above the field, so a short window (landscape, keyboard up) scrolls the list rather than covering it.
    var anchorTop by remember { mutableStateOf(Float.MAX_VALUE) }
    Box(Modifier.matchParentSize().onGloballyPositioned { anchorTop = it.positionInWindow().y })
    if (!expanded) return
    val gapPx = with(density) { gap.roundToPx() }
    val room = with(density) { (anchorTop - gapPx).toDp() } - 8.dp
    Popup(remember(gapPx) { StandOnEdgeAbove(gapPx) }, onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = false)) {
        Surface(shape = RoundedCornerShape(12.dp), elevation = 8.dp,
            color = lerp(colors.surface, Color.White, if (colors.isLight) 0f else .04f).copy(alpha = .9f)) {
            Column(Modifier.widthIn(min = 220.dp, max = 420.dp).width(IntrinsicSize.Max)
                .heightIn(max = minOf(HistoryMenuRowHeight * HistoryMenuRows + 16.dp, room.coerceAtLeast(HistoryMenuRowHeight)))
                .verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                matches.forEach { value ->
                    key(value) {
                        Row(Modifier.fillMaxWidth().height(HistoryMenuRowHeight).clickable { onSelect(value) }
                            .padding(start = 16.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(value, Modifier.weight(1f), color = colors.onSurface, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                            Spacer(Modifier.width(8.dp))
                            EraserButton("Remove $value from ${label.lowercase()} history", { onDelete(value) },
                                height = HistoryMenuRowHeight)
                        }
                    }
                }
            }
        }
    }
}

/**
 * The files opened or saved before, newest first, standing on the toolbar over the button that
 * asked for them. A tap opens one again, or selects its tab if it is open; the eraser forgets it.
 */
@Composable
private fun RecentFilesMenu(expanded: Boolean, recent: List<RecentFile>, onDismiss: () -> Unit,
    onOpen: (RecentFile) -> Unit, onForget: (RecentFile) -> Unit) {
    if (!expanded) return
    val colors = MaterialTheme.colors
    val gap = toolbarMenuGap()
    Popup(remember(gap) { StandOnEdgeAbove(gap) }, onDismissRequest = onDismiss, properties = PopupProperties(focusable = true)) {
        Surface(shape = RoundedCornerShape(12.dp), elevation = 8.dp,
            color = lerp(colors.surface, Color.White, if (colors.isLight) 0f else .04f).copy(alpha = .94f)) {
            Column(Modifier.widthIn(min = 220.dp, max = 420.dp).width(IntrinsicSize.Max)
                .verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                if (recent.isEmpty()) Text("No recent files yet", Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    color = colors.onSurface.copy(alpha = .6f), fontSize = 14.sp)
                recent.forEach { file ->
                    key(file.uri) {
                        Row(Modifier.fillMaxWidth().height(HistoryMenuRowHeight).clickable { onOpen(file) }
                            .padding(start = 16.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(fileIcon(file.name), null, Modifier.size(16.dp), tint = colors.onSurface.copy(alpha = .6f))
                            Spacer(Modifier.width(10.dp))
                            Text(file.name, Modifier.weight(1f), color = colors.onSurface, maxLines = 1,
                                overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
                            Spacer(Modifier.width(8.dp))
                            EraserButton("Remove ${file.name} from recent files", { onForget(file) }, height = HistoryMenuRowHeight)
                        }
                    }
                }
            }
        }
    }
}

/** A file's icon by the ending of its name, as on its tab. */
private fun fileIcon(name: String): ImageVector = when {
    isJsonFile(name) -> EditorIcons.Json
    isMarkdownFile(name) -> EditorIcons.Markdown
    else -> EditorIcons.File
}

/** Bottom edge [gap] above the anchor's top; left-aligned with it, or right-aligned when that runs off screen. */
private class StandOnEdgeAbove(private val gap: Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection,
        popupContentSize: IntSize): IntOffset {
        val x = if (anchorBounds.left + popupContentSize.width <= windowSize.width) anchorBounds.left
            else (anchorBounds.right - popupContentSize.width).coerceAtLeast(0)
        return IntOffset(x, (anchorBounds.top - gap - popupContentSize.height).coerceAtLeast(0))
    }
}

/** A compact on/off option inside the find field, tinted and backed when on. */
@Composable
private fun SearchToggle(text: String, label: String, checked: Boolean, onChanged: (Boolean) -> Unit, bracketed: Boolean = false) {
    val colors = MaterialTheme.colors
    val tint = if (checked) colors.primary else colors.onSurface.copy(alpha = .45f)
    Box(Modifier.width(24.dp).height(32.dp)
        .toggleable(checked, role = Role.Checkbox, onValueChange = onChanged)
        .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Box(Modifier.size(22.dp).background(if (checked) colors.primary.copy(alpha = .16f) else Color.Transparent,
            RoundedCornerShape(5.dp))
            .drawBehind {
                // Whole word: a bracket under the letters, the word's edges.
                if (bracketed) {
                    val y = size.height - 4.dp.toPx()
                    val left = 4.dp.toPx()
                    val right = size.width - 4.dp.toPx()
                    val rise = 2.5.dp.toPx()
                    val stroke = 1.2.dp.toPx()
                    drawLine(tint, Offset(left, y), Offset(right, y), stroke)
                    drawLine(tint, Offset(left, y - rise), Offset(left, y), stroke)
                    drawLine(tint, Offset(right, y - rise), Offset(right, y), stroke)
                }
            }, contentAlignment = Alignment.Center) {
            Text(text, color = tint, fontSize = 11.sp, fontWeight = if (checked) FontWeight.Bold else FontWeight.Medium,
                modifier = if (bracketed) Modifier.offset(y = (-2).dp) else Modifier)
        }
    }
}

/**
 * Pins [content] to the right edge at no less than [minWidth]. When the slot is narrower,
 * the content overflows on the left and is clipped, so it appears to slide out of view.
 */
@Composable
private fun RightAnchored(minWidth: Dp, modifier: Modifier, content: @Composable () -> Unit) {
    Layout(content, modifier.clipToBounds()) { measurables, constraints ->
        val width = maxOf(constraints.maxWidth, minWidth.roundToPx())
        val placeables = measurables.map { it.measure(Constraints.fixed(width, constraints.maxHeight)) }
        layout(constraints.maxWidth, constraints.maxHeight) {
            placeables.forEach { it.place(constraints.maxWidth - width, 0) }
        }
    }
}

/** A tab's face: the page's paper for the tab in front, and for the others a lighter shade of the bar they stand on. */
@Composable
private fun tabFace(active: Boolean): Color {
    val colors = MaterialTheme.colors
    return when {
        active -> colors.surface
        // The paper is warm, and thinned over the blue bar it turns grey, so light mode takes the page's blue.
        colors.isLight -> colors.background.copy(alpha = .8f)
        else -> colors.surface.copy(alpha = .65f)
    }
}

/** The name and icon on a tab behind the active one, and the + beside the tabs. */
@Composable
private fun tabBehindInk(): Color {
    val palette = LocalPalette.current
    return if (MaterialTheme.colors.isLight) palette.tone(TabBehindOnLight).copy(alpha = .5f)
        else palette.tone(TabBehindOnDark).copy(alpha = .75f)
}

/** The bars' chrome, with the scrolling text showing through as far as [opacity] leaves it. */
@Composable
fun toolbarColor(opacity: Float): Color {
    val colors = MaterialTheme.colors
    // In light mode a shade of the page's blue; in dark mode the surface, darkened.
    val chrome = if (colors.isLight) lerp(colors.background, colors.primary, .16f) else lerp(colors.surface, Color.Black, .22f)
    return chrome.copy(alpha = opacity)
}

@Composable
private fun EditorSettings(editorFont: EditorFont, onEditorFontChanged: (EditorFont) -> Unit, fontFamily: (EditorFont) -> FontFamily,
    wordWrap: Boolean, onWordWrapChanged: (Boolean) -> Unit,
    toolbarButtons: Set<ToolbarButton>, onToolbarButtonsChanged: (Set<ToolbarButton>) -> Unit,
    selectionPopupButtons: Set<SelectionPopupButton>, onSelectionPopupButtonsChanged: (Set<SelectionPopupButton>) -> Unit,
    markdownPopupButtons: Set<MarkdownFormat>, onMarkdownPopupButtonsChanged: (Set<MarkdownFormat>) -> Unit,
    indentGuides: Boolean, whitespace: Boolean,
    onIndentGuidesChanged: (Boolean) -> Unit, onWhitespaceChanged: (Boolean) -> Unit,
    fullScreen: Boolean, onFullScreenChanged: (Boolean) -> Unit,
    tabSize: Int, onTabSizeChanged: (Int) -> Unit,
    aimPoint: Boolean?, onAimPointChanged: (Boolean) -> Unit,
    automaticUpdates: Boolean, onAutomaticUpdatesChanged: (Boolean) -> Unit,
    updateCheckReady: Boolean, onCheckUpdates: () -> Unit,
    previewFitWidth: Boolean, onPreviewFitWidthChanged: (Boolean) -> Unit,
    previewBlackOnWhite: Boolean, onPreviewBlackOnWhiteChanged: (Boolean) -> Unit,
    markdownReference: Boolean, onMarkdownReferenceChanged: (Boolean) -> Unit,
    baseColor: BaseColor, onBaseColorChanged: (BaseColor) -> Unit,
    barOpacity: Float, onBarOpacityChanged: (Float) -> Unit,
    showLogo: Boolean, onShowLogoChanged: (Boolean) -> Unit, onClose: () -> Unit) {
    val font = resetTo(editorFont, SettingDefaults.Font, SettingDefaults.Font.label, onEditorFontChanged)
    val wrap = resetTo(wordWrap, SettingDefaults.WordWrap, onWordWrapChanged)
    val guides = resetTo(indentGuides, SettingDefaults.IndentGuides, onIndentGuidesChanged)
    val spaces = resetTo(whitespace, SettingDefaults.Whitespace, onWhitespaceChanged)
    val tabs = resetTo(tabSize, SettingDefaults.TabSize, tabSizeLabel(SettingDefaults.TabSize), onTabSizeChanged)
    val aim = aimPoint?.let { resetTo(it, SettingDefaults.AimPoint, onAimPointChanged) }
    val tools = resetTo(toolbarButtons, SettingDefaults.ToolbarButtons,
        ToolbarButton.entries.filter { it in SettingDefaults.ToolbarButtons }.joinToString { it.label }, onToolbarButtonsChanged)
    val selectionTools = resetTo(selectionPopupButtons, SettingDefaults.SelectionPopupButtons,
        SettingDefaults.SelectionPopupButtons.joinToString { it.label }, onSelectionPopupButtonsChanged)
    val markdownTools = resetTo(markdownPopupButtons, SettingDefaults.MarkdownPopupButtons,
        SettingDefaults.MarkdownPopupButtons.joinToString { it.label }, onMarkdownPopupButtonsChanged)
    val full = resetTo(fullScreen, SettingDefaults.FullScreen, onFullScreenChanged)
    val color = resetTo(baseColor, SettingDefaults.UiColor, baseColorLabel(SettingDefaults.UiColor), onBaseColorChanged)
    val bars = resetTo(barOpacity, SettingDefaults.BarOpacity, opacityLabel(SettingDefaults.BarOpacity), onBarOpacityChanged)
    val logo = resetTo(showLogo, SettingDefaults.ShowLogo, onShowLogoChanged)
    val fit = resetTo(previewFitWidth, SettingDefaults.PreviewFitWidth, onPreviewFitWidthChanged)
    val paper = resetTo(previewBlackOnWhite, SettingDefaults.PreviewBlackOnWhite, onPreviewBlackOnWhiteChanged)
    val reference = resetTo(markdownReference, SettingDefaults.MarkdownReference, onMarkdownReferenceChanged)
    val checks = resetTo(automaticUpdates, SettingDefaults.AutomaticUpdates, onAutomaticUpdatesChanged)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // The rows scroll past the close button, never under it: in a wide window it is clear of
        // the column in the middle, and in a narrow one the column leaves it a strip at the right.
        val start = if (maxWidth >= SettingsWidth + CloseDiscRoom * 2) CloseDiscRoom else 24.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(start = start, end = CloseDiscRoom, top = PageInset, bottom = PageInset),
            verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            SettingsGroup("Editor", listOfNotNull(font, wrap, guides, spaces, tabs, aim), first = true)
            FontSetting(editorFont, onEditorFontChanged, fontFamily, font)
            SettingToggle("Word wrap", "Wrap long lines to the window width", wordWrap, onWordWrapChanged, wrap,
                icon = ToolbarButton.WordWrap.icon)
            SettingToggle("Indent guides", "Show guides along nested JSON blocks", indentGuides, onIndentGuidesChanged, guides,
                icon = ToolbarButton.IndentGuides.icon)
            SettingToggle("Show whitespace", "Mark spaces, tabs, and line endings", whitespace, onWhitespaceChanged, spaces,
                icon = ToolbarButton.Whitespace.icon)
            TabSizeSetting(tabSize, onTabSizeChanged, tabs)
            if (aimPoint != null && aim != null) SettingToggle("Aim point in the magnifier",
                "A yellow dot where the cursor lands as you drag", aimPoint, onAimPointChanged, aim)
            SettingsGroup("Interface", listOf(color, tools, selectionTools, full, bars, logo))
            SettingRow("Color", "What the bars, buttons, and pages are tinted with", color, footer = {
                BaseColorPicker(baseColor, onBaseColorChanged)
            }) { Text(baseColorLabel(baseColor), color = MaterialTheme.colors.onSurface, fontSize = 15.sp) }
            ToolbarButtonsSetting(toolbarButtons, onToolbarButtonsChanged, tools)
            ButtonsSetting("Selection popup buttons", "Tap to show or hide buttons in the lower part of the selection popup",
                selectionPopupButtons, onSelectionPopupButtonsChanged, selectionTools, SelectionPopupButton.entries,
                { it.label }, { it.popupIcon.vector })
            SettingToggle("Full screen", "Hide system bars; swipe from an edge to show them briefly", fullScreen, onFullScreenChanged, full)
            BarOpacitySetting(barOpacity, onBarOpacityChanged, bars)
            SettingToggle("Show app icon", "The plush notebook beside the tabs", showLogo, onShowLogoChanged, logo)
            SettingsGroup("Markdown", listOf(markdownTools, reference, fit, paper))
            ButtonsSetting("Markdown popup toolbar buttons", "Tap to show or hide formatting buttons above the text actions in Markdown tabs",
                markdownPopupButtons, onMarkdownPopupButtonsChanged, markdownTools, MarkdownFormat.entries,
                { it.label }, { it.popupIcon.vector })
            SettingToggle("Markdown reference in new files", "A new Markdown file starts with examples of what Markdown can do",
                markdownReference, onMarkdownReferenceChanged, reference)
            SettingToggle("Fit Markdown view to width", "It fills a wide window instead of a centered column",
                previewFitWidth, onPreviewFitWidthChanged, fit)
            SettingToggle("Black on white Markdown view", "Black text on a white page, in dark mode too",
                previewBlackOnWhite, onPreviewBlackOnWhiteChanged, paper)
            SettingsGroup("Updates", listOf(checks))
            SettingToggle("Auto check for updates", "Check once at startup; Later pauses reminders for a week",
                automaticUpdates, onAutomaticUpdatesChanged, checks, footer = {
                    OutlinedButton(onClick = onCheckUpdates, enabled = updateCheckReady) { Text("Check now") }
                })
        }
        CloseDisc("Close settings", PageInset, onClose, Modifier.align(Alignment.TopEnd))
    }
}

/**
 * The heading over the settings of one subject, and at its right end, over the rows' own resets,
 * the reset of all of them.
 */
@Composable
private fun SettingsGroup(title: String, settings: List<SettingReset>, first: Boolean = false) {
    val all = resetAll(settings)
    Row(Modifier.widthIn(max = SettingsWidth).fillMaxWidth().padding(top = if (first) 0.dp else 6.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f).padding(start = 16.dp).semantics { heading() },
            color = MaterialTheme.colors.primary, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
        ResetButton("Reset all $title settings to their defaults", "Reset all $title settings", !all.atDefault,
            all.onReset, height = 32.dp)
    }
}

/** The settings keep to a column this wide in a wide window. */
private val SettingsWidth = 560.dp

@Composable
private fun SettingToggle(title: String, description: String, checked: Boolean, onChanged: (Boolean) -> Unit,
    reset: SettingReset, icon: ImageVector? = null, footer: (@Composable () -> Unit)? = null) {
    SettingRow(title, description, reset, Modifier.toggleable(value = checked, role = Role.Switch, onValueChange = onChanged),
        icon, footer) {
        Switch(checked, onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedThumbColor = MaterialTheme.colors.primary))
    }
}

/** The same icon picker and reset behavior for the bottom toolbar and both popup groups. */
@Composable
private fun ToolbarButtonsSetting(shown: Set<ToolbarButton>, onChanged: (Set<ToolbarButton>) -> Unit, reset: SettingReset) {
    ButtonsSetting("Toolbar buttons", "Tap to show or grey out; the greyed ones are in the toolbar's \u22ee menu",
        shown, onChanged, reset, ToolbarButton.entries, { it.label }, { it.icon })
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ButtonsSetting(title: String, description: String, shown: Set<T>, onChanged: (Set<T>) -> Unit,
    reset: SettingReset, entries: List<T>, label: (T) -> String, icon: (T) -> ImageVector) {
    val colors = MaterialTheme.colors
    SettingRow(title, description, reset, footer = {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            // All in one line, unless that would leave them too small to tap, as on a phone.
            val gap = 4.dp
            val count = entries.size
            val fitting = with(LocalDensity.current) { ((constraints.maxWidth - gap.roundToPx() * (count - 1)) / count).toDp() }
            val size = if (fitting >= 32.dp) minOf(fitting, 40.dp) else ToolWidth
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap),
                verticalArrangement = Arrangement.spacedBy(gap)) {
                entries.forEach { button ->
                    val on = button in shown
                    val tint = colors.onSurface.copy(alpha = if (on) .9f else .35f)
                    IconHint(label(button)) {
                        Box(Modifier.size(size).clip(RoundedCornerShape(10.dp))
                            .background(if (on) colors.primary.copy(alpha = .16f) else colors.onSurface.copy(alpha = .04f))
                            .toggleable(on, role = Role.Switch) { onChanged(if (on) shown - button else shown + button) },
                            contentAlignment = Alignment.Center) {
                            Icon(icon(button), label(button), Modifier.size(20.dp), tint = tint)
                        }
                    }
                }
            }
        }
    }) {}
}

/** The fonts, each named in its own letters. */
@Composable
private fun FontSetting(chosen: EditorFont, onChanged: (EditorFont) -> Unit, fontFamily: (EditorFont) -> FontFamily, reset: SettingReset) {
    var expanded by remember { mutableStateOf(false) }
    SettingRow("Font", "For the text, and for code in the Markdown view", reset) {
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.semantics { contentDescription = "Font" }) {
                Text(chosen.label, fontFamily = fontFamily(chosen))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                EditorFont.entries.forEach { font ->
                    DropdownMenuItem(onClick = { expanded = false; onChanged(font) }) {
                        Text(font.label, fontFamily = fontFamily(font),
                            color = if (font == chosen) MaterialTheme.colors.primary else MaterialTheme.colors.onSurface)
                    }
                }
            }
        }
    }
}

@Composable
private fun TabSizeSetting(tabSize: Int, onChanged: (Int) -> Unit, reset: SettingReset) {
    var expanded by remember { mutableStateOf(false) }
    SettingRow("Tab size", "Width of tab characters and indentation steps", reset) {
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.semantics { contentDescription = "Tab size" }) {
                Text(tabSizeLabel(tabSize))
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                (1..8).forEach { size ->
                    DropdownMenuItem(onClick = { expanded = false; onChanged(size) }) { Text(tabSizeLabel(size)) }
                }
            }
        }
    }
}

@Composable
private fun BarOpacitySetting(opacity: Float, onChanged: (Float) -> Unit, reset: SettingReset) {
    SettingRow("Bar opacity", "How solid the tab bar, the toolbar, and the selection popup are over the text", reset, footer = {
        Slider(opacity, onChanged, Modifier.fillMaxWidth().semantics { contentDescription = "Bar opacity" })
    }) {
        Text(opacityLabel(opacity), color = MaterialTheme.colors.onSurface, fontSize = 15.sp)
    }
}

/**
 * One setting's card: what it is, its control, and its reset. The reset stands outside
 * [interaction], so a tap on a greyed arrow does not flip the switch beside it.
 */
@Composable
private fun SettingRow(title: String, description: String, reset: SettingReset, interaction: Modifier = Modifier,
    /** The setting's toolbar button, for those that have one. */
    icon: ImageVector? = null, footer: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit) {
    Column(Modifier.widthIn(max = SettingsWidth).fillMaxWidth().clip(RoundedCornerShape(12.dp))
        .background(MaterialTheme.colors.surface)) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f).then(interaction).padding(start = 16.dp, top = 11.dp, bottom = 11.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(icon, null, Modifier.size(20.dp), tint = MaterialTheme.colors.onSurface.copy(alpha = .7f))
                    Spacer(Modifier.width(14.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(title, color = MaterialTheme.colors.onSurface, fontSize = 15.sp)
                    Text(description, color = MaterialTheme.colors.onSurface.copy(alpha = .6f), fontSize = 12.sp)
                }
                Spacer(Modifier.width(16.dp))
                content()
            }
            ResetButton("Reset $title to default (${reset.defaultLabel})", "Default: ${reset.defaultLabel}",
                !reset.atDefault, reset.onReset, height = 48.dp)
        }
        if (footer != null) {
            // Keep the control outside the toggle's touch target.
            Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 11.dp)) { footer() }
        }
    }
}
