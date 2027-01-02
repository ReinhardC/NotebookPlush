# NotebookPlush

A cozy vibecoded text editor for Android, at home with JSON and Markdown.

<img src="docs/screenshots/markdown-split.png" alt="NotebookPlush in a window: Markdown source in color on the left, the finished page with a table and a picture on the right, and the menu of tools open" width="900"/>

**[Download the APK](https://github.com/ReinhardC/NotebookPlush/releases/latest/download/androidApp-release.apk)** (under 3 MB, Android 7 or newer) · [All releases](https://github.com/ReinhardC/NotebookPlush/releases) · [What's new](docs/whats-new.md) · [Backlog](docs/backlog.md)

- **Tabs that remember.** Several files open at once, each with its own cursor and undo history. Unsaved text is kept when the app closes, and comes back with it.
- **Markdown beside its source.** Split view with tables, pictures, and task boxes you can tick, and formatting buttons on the selection popup. Pinch the page to zoom in on any of it.
- **JSON in color.** Syntax highlighting, indent guides, **Format JSON**, which sets a file out or takes you to the error in it, and **Copy path**, for where you are in it.
- **Made for fingers, a mouse, and a keyboard.** A magnifier for exact selecting, right click on tabs and buttons for what holding them does, and Ctrl+F, Ctrl+H, and Ctrl+G.
- **Search and replace** as you type, with a small map of the whole file along the scrollbar.
- **No ads, no account, no tracking.** It goes online to look for updates, which you can turn off, and to load web pictures in the Markdown view.

## Install

1. Download the APK on your device and open it.
2. Android asks once whether your browser or file manager may install apps. Allow it, and confirm.

From then on the app tells you when there is a new version, and what is new in it. **Settings → Updates** turns that off.

If something does not work, or you miss something, [open an issue](https://github.com/ReinhardC/NotebookPlush/issues).

## Features

All of it in short; [What's new](docs/whats-new.md) has the details.

### Editing

<img src="docs/screenshots/part-magnifier.png" alt="The magnifier over the end of a selection, with a yellow dot where the cursor lands" width="410"/>

- A monospace editor in a choice of fonts, with line numbers, undo/redo, optional word wrap, and syntax highlighting for JSON, Markdown, YAML, XML, and HTML. Editing never reformats or validates your text; **Format JSON** in the ⋮ menu does when you ask for it, one item to a line, or goes to the error. **Copy path** below it, or **Ctrl+Shift+C**, copies where the cursor is in a JSON file, such as `users[3].address.city`.
- Pinch the text to make it larger or smaller. All tabs take that size, and it is remembered.
- Light and dark themes follow the device setting.
- Selecting is made for fingers. A magnifier shows the caret while you drag a handle. Put a second finger down and lift the first, and the drag carries on from the second, so you can reach a line's start or get your hand off the text. A second finger on the magnifier itself drags it out of the way, and **Aim point in the magnifier** in Settings marks the spot where the cursor lands with a yellow dot.

### Files and tabs

<img src="docs/screenshots/part-tabs.png" alt="Four file tabs and the + for a new one; a dot marks the tab with unsaved changes" width="620"/>

- Open files with the Android document picker, or with **Open with → NotebookPlush** from a file manager, for JSON, Markdown, and any other text file, such as TXT, YAML, XML, CSV, INI, or a log. Reopening a file selects its tab and keeps unsaved edits. Hold Open, or right-click it, for the last 10 files opened or saved, each with an eraser to forget it. Save writes back to the file; hold Save for Save as.
- **Share** in the ⋮ menu hands a copy of the tab to another app as a file. The other way round, a text, link, or file shared to NotebookPlush opens in a new tab.
- Files are read as UTF-8, UTF-16, or an older Western encoding, whichever they are in, and saved in the same one. **Text encoding** in the ⋮ menu reads a file in another encoding or converts it.
- Keep several files open in compact scrolling tabs, each with its own text, cursor, and undo history. A dot marks unsaved changes, and an orange ↻ a file that another app has changed as well. `+` starts a new text file; hold it to choose JSON, Markdown, or text. Hold a tab to close it, close the others, rename it, or reload it from its file; hold it and move sideways to put it in another place. With a mouse, drag a tab right away, and a right click opens both menus too.
- Every tab autosaves locally after 500 ms of inactivity and when the app leaves the foreground. Names, text, cursors, and the selected tab come back at the next launch. A file that another app changes is reloaded if its tab has no unsaved changes; otherwise the tab is marked, and Save asks which text to keep. Autosave never overwrites the opened file, and closing a tab with unsaved changes asks first.

### Markdown view

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/part-zoom-before.png" alt="An SVG drawing of a circle, a square, and a triangle in the Markdown view" width="400"/><br/>An SVG drawing in the page&hellip;</td>
    <td align="center"><img src="docs/screenshots/part-zoom-after.png" alt="The same page zoomed until the square and the triangle fill the page, their edges still sharp" width="400"/><br/>&hellip;and pinched large, still sharp</td>
  </tr>
</table>

- CSV and TSV files have a view too: see [Tables](#tables).
- Tabs named `.md` or `.markdown` get a view button in the bottom bar that cycles **source only**, **split**, and **view only**. Split is side by side, or stacked in a window narrower than 600 dp. Drag the handle on the divider to resize the panes, or past its limit to show only the source or only the view; double-tap it to even the panes out.
- Renders GitHub-flavored Markdown: headings, emphasis, lists, task lists, tables, quotes, code blocks, links, and images. A new Markdown file starts with a reference page showing each of them, which a setting turns off.
- Images load from the web, from the document itself (`data:` links, of any length), from files beside it, and from `content:` addresses, as PNG, JPEG, GIF, WebP, or SVG. For pictures on the device the Markdown view asks once for access to its files. A picture that cannot be loaded shows the text in its brackets.
- Paste a picture from the clipboard into a Markdown tab and it is kept in the document itself, made smaller first if it is over 100 KB. Web images are fetched from their servers, which tells those servers the file was opened.
- **Pinch to zoom:** pinch the Markdown view to magnify the whole page, up to 16 times, and drag it in any direction. Text, tables, and SVG drawings stay sharp however far you go. Links, task boxes, and holding a word work as before. A tap anywhere else, or Back, returns the page to its size.
- Tables always show all their columns, wrapped or drawn smaller to fit.
- Switching between the source and the view keeps your place, in tables too. The Markdown view scrolls to the place you are editing when that is out of view. In split view, one finger on each pane scrolls both together.
- Tap the box of a task in the Markdown view to tick or clear it; the file's text changes with it.
- In split view, hold a word in the Markdown view to select it in the source.
- In a Markdown tab the selection popup adds formatting above cut, copy, and paste: bold, italic, underline, strikethrough, code, link, headings, lists, tasks, and quote. Each format is a toggle; the eraser clears formatting while keeping the words, and takes a bullet, heading, or quote mark off only where the whole line is selected. Each edit is one undo step. **Markdown popup toolbar buttons** in Settings chooses which icons appear.<br/>
  <img src="docs/screenshots/part-selection.png" alt="The popup over selected words, the text showing through it: bold, italic, code, link, and two headings, then lists, task, quote, and the eraser, then select all, cut, copy, paste, duplicate line, and delete line" width="520"/>
- In Settings, **Markdown reference in new files** fills a new Markdown file with the reference page, **Fit Markdown view to width** lets it use a wide pane instead of a centered column, and **Black on white Markdown view** draws it as black text on a white page, in dark mode too.

### Tables

- Tabs named `.csv` or `.tsv` get the same view button, for a table beside the text or on its own. The first row is its header and stays in place, columns of numbers are set right, and a table too wide for the pane scrolls sideways.
- Commas, semicolons, and tabs are told apart by themselves, and quoted cells may have commas and line breaks in them. The table is for reading: editing is done in the text, and the table follows it.

### Search and replace

<img src="docs/screenshots/part-search.png" alt="The search field above the replace field, each with its arrows" width="540"/>

- Tap the magnifier or press **Ctrl+F** to search as you type. The field shows the match's position and the total, such as `3/12`; step with the arrows to its right, **Enter**, or **F3**. **Aa** matches case, **ab** whole words, and **.\*** takes the query for a regular expression, with `$1` and `\n` in the replacement.
- Drag the scrollbar for a small map of the whole text beside it: a box marks the part in view, and the search's matches are lit up.<br/>
  <img src="docs/screenshots/part-map.png" alt="The map beside the text while the scrollbar is dragged: a box around the part in view, and the matches in yellow" width="620"/>
- Hold the magnifier or press **Ctrl+H** to replace: the replace field appears with arrows that replace the selected match and step on. Hold the replace-next arrow to replace all, after a confirmation, as one undoable edit.
- Both fields keep a history of what was used, and their text survives closing search and restarting the app.

### Toolbar

<img src="docs/screenshots/part-menu.png" alt="The overflow menu: Format JSON and Share, then the tools that are not in the toolbar" width="220"/>

- **⋮** at the right end of the bottom toolbar lists every button that is not in the bar, below Share, Format JSON, and Copy path, which are only there. **Toolbar buttons** in Settings chooses which are: open, save, undo, redo, search, view (for Markdown and table tabs), word wrap, indent guides, show whitespace, go to line, text encoding, and settings. In a narrow window, those that do not fit move to the menu as well.
- **Go to line**, or **Ctrl+G**, jumps to a line by its number.
- **Ctrl+D** duplicates the line, or all selected lines, and **Ctrl+Shift+K** deletes them. Both can also be enabled in the selection popup.
- **Selection popup buttons**, directly below **Toolbar buttons** in Settings, chooses the lower part of the popup. It starts with Select all, Cut, Copy, and Paste. Optional buttons duplicate or delete lines, indent or outdent by the tab size, move lines up or down, find the selection, change case, select whole lines, copy a JSON path, or start a selection at the caret. Copy JSON path appears only in JSON tabs. Chosen buttons wrap into rows and work with touch and mouse alike.
- **The long tap menu** keeps clear of the selection where there is room. Drag it, by any part of it, to put it elsewhere.
- While Redo is not in the bar, holding Undo redoes too.
- A tap on an empty part of the tab bar goes to the top of the document, one on an empty part of the bottom toolbar to its end, in the text and the Markdown view alike.

### Settings

**Settings** in the ⋮ menu opens a Settings tab. Its settings apply to every file and survive restarts, and are grouped by subject. Every setting has a reset arrow at the end of its row, greyed while the setting is at its default, and every group has one for all of its settings.

- **Editor:** font, for the text and for code in the Markdown view, from eight that come with the app or the device's own; word wrap, indent guides for nested JSON, show whitespace, tab size from 1 to 8 spaces, and aim point in the magnifier (Android 10 or later).
- **Interface:** toolbar buttons, selection popup buttons, full screen, bar opacity for how solid the tab bar, toolbar, and selection popup are over the text behind them, and show app icon.
- **Markdown:** Markdown popup toolbar buttons, Markdown reference in new files, fit Markdown view to width, and black on white Markdown view. The popup starts with bold, italic, code, link, H1/H2, bullets, numbered lists, tasks, quote, and clear formatting; underline, strikethrough, and H3 can be enabled too.
- **Updates:** auto check for updates, with **Check now**.

### Updates

Signed release builds check the NotebookPlush feed at `https://clausbilder.de/notebookplush/` once at startup and offer newer builds with a list of what is new in them, with a Later that waits a week; **Check now** in Settings checks at once and ends that wait. Downloads are verified against their size, SHA-256, package, version, and the installed app's signing certificate before Android asks to install. Debug and QA builds do not check, and a release APK cannot update an installation signed with a different key.

GitHub CI builds, signs, and publishes a release after checks pass on each push to `main`; releases are also on GitHub Releases. See [CI release and hosting setup](docs/updates.md).

## Built with

Kotlin and Compose Multiplatform, and these libraries:

- [Sora Editor](https://github.com/Rosemoe/sora-editor/tree/0.24.6) 0.24.6 (LGPL 2.1 or later; upstream marks this release as prerelease), hosted in Compose with `AndroidView`.
- Highlighting by Sora's TextMate engine, with the [VS Code JSON grammar](https://github.com/microsoft/vscode/blob/main/extensions/json/syntaxes/JSON.tmLanguage.json) and small Markdown, YAML, XML, and HTML grammars of the app's own, bundled with custom light and dark themes for offline use.
- [Multiplatform Markdown Renderer](https://github.com/mikepenz/multiplatform-markdown-renderer) 0.46.0 with the [JetBrains Markdown](https://github.com/JetBrains/markdown) parser (both Apache 2.0).
- [Coil](https://github.com/coil-kt/coil) 3.6.3 for images, with [OkHttp](https://github.com/square/okhttp) for the web and [AndroidSVG](https://github.com/BigBadaboom/androidsvg) for SVG (all Apache 2.0).
- The fonts [JetBrains Mono](https://github.com/JetBrains/JetBrainsMono), [Cascadia Code](https://github.com/microsoft/cascadia-code), [Fira Code](https://github.com/tonsky/FiraCode), [IBM Plex Mono](https://github.com/IBM/plex), [Inconsolata](https://github.com/cyrealtype/Inconsolata), and [Source Code Pro](https://github.com/adobe-fonts/source-code-pro) (all SIL Open Font License 1.1), [Hack](https://github.com/source-foundry/Hack) (MIT and Bitstream Vera), and [DejaVu Sans Mono](https://dejavu-fonts.github.io) (Bitstream Vera).

Sora is Android-specific; other platforms will need their own editor adapter, while the Compose app shell and workspace model can stay shared.

## Open and run

1. Open this folder as a project in IntelliJ IDEA (with Android and Kotlin Multiplatform support) or Android Studio.
2. Let Gradle sync. Use JDK 17 or newer for Gradle.
3. Select the `androidApp` module and an Android emulator or connected device, then Run.

The app supports Android 7.0 (API 24) and newer, and compiles and targets API 37. Install Android SDK platform 37 (`platforms;android-37.0`) and build tools 36.0.0 if needed. `local.properties` points to your local SDK and is ignored by Git.

From PowerShell in this folder:

```powershell
.\gradlew.bat :androidApp:assembleDebug
.\gradlew.bat :androidApp:lintDebug
.\gradlew.bat :androidApp:testQaUnitTest
# Editor integration tests (requires a device or emulator):
.\gradlew.bat :androidApp:connectedQaAndroidTest
# Publisher tests use fake network/SFTP; Python 3.11+:
uv run --python 3.13 python tools/test-publish-update.py
# With a device or emulator connected:
.\gradlew.bat :androidApp:installDebug
```

The APK is generated at `androidApp/build/outputs/apk/debug/androidApp-debug.apk`.

Release builds are shrunk, which makes the download about a third of what it would otherwise be. Rules for the shrinker go in `androidApp/proguard-rules.pro`.

Device tests install a separate `com.notebookplush.testing` app, preserving the normal app and its drafts.

## Build a signed release locally

The PowerShell helpers use the same release signing key as GitHub CI. Run the setup command once on each Windows account, with GitHub CLI installed and repository write access:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\setup-release-key.ps1
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\build-release.ps1
```

The signed APK is `androidApp/build/outputs/apk/release/androidApp-release.apk`. The build helper verifies that its signing certificate matches the published CI APK, and does not install or publish anything.

The device helper can target a specific device model:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\deploy-release.ps1 -ListModels
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\deploy-release.ps1 -Model SM-X906B -SkipBuild -DryRun
# Build and install on the selected device:
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\deploy-release.ps1 -Model SM-X906B
```

Deployment only updates compatible installations and never uninstalls an app. See [local signing details](docs/updates.md#local-signed-builds).

## Code

- `shared/src/commonMain/kotlin/com/notebookplush/App.kt`: shared Compose UI. Start editing here.
- `androidApp/src/main/kotlin/com/notebookplush/MainActivity.kt`: Sora editor adapter, document picker, and local autosave.
- `androidApp/src/main/kotlin/com/notebookplush/Highlighting.kt`: offline TextMate grammar/theme setup.
- `shared/src/commonMain/kotlin/com/notebookplush/model/Workspace.kt`: document tabs and selection.
- `shared/src/commonMain/kotlin/com/notebookplush/ui/`: the Markdown view, its images, tables, and zoom.
- `androidApp/src/main/kotlin/com/notebookplush/storage/`: atomic workspace persistence and state retained across rotation.
- `androidApp/src/main/kotlin/com/notebookplush/update/`: hosted checks, download verification, reminders, and installer handoff.
- `tools/`: shared hosting configuration and publication scripts.
- `.github/workflows/build.yml`: build checks and configured main-release publication.
- `androidApp/src/main/assets/textmate/`: JSON, Markdown, YAML, XML, and HTML grammars, JSON language configuration, and custom themes.
- `shared/src/commonMain/composeResources/drawable/plush_notebook.png`: shared app artwork.
- `androidApp/src/main/res/mipmap-*`: launcher icon resources.
- `gradle/libs.versions.toml`: dependency and plugin versions.

Only Android is enabled for now. The UI lives in a Kotlin Multiplatform module, in the separate application and shared library structure of the [Android KMP guide](https://developer.android.com/kotlin/multiplatform/plugin), so more targets can be added later.

## License

[MIT](LICENSE), for everything that is the app's own. Not covered by it:

- Three small resource files adapted from Sora Editor stay under its license, LGPL 2.1 or later: `text_compose_panel.xml`, `magnifier_popup.xml`, and `magnifier_background.xml` in `androidApp/src/main/res/`.
- The JSON grammar and language configuration from VS Code are Microsoft's, also under MIT.
- The libraries and fonts named above keep their own licenses.

Copies of those licenses are in `third-party/` and in the APK's assets.

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/json-magnifier.png" alt="A JSON file in color, with indent guides and whitespace shown. The magnifier stands over the end of a selection being dragged, a yellow dot marking where the cursor lands" width="400"/><br/>JSON, with the magnifier on a selection</td>
    <td align="center"><img src="docs/screenshots/search-light.png" alt="Light mode: a JSON file with the search and replace fields open above each other, and the matches highlighted in the text" width="400"/><br/>Search and replace, in light mode</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/settings.png" alt="The Settings tab: the color of the interface, which buttons the toolbar and the selection popup show, and full screen" width="400"/><br/>Settings</td>
    <td align="center"><img src="docs/screenshots/markdown-light.png" alt="Light mode: the Markdown view on its own, with a picture, a drawing, and tables" width="400"/><br/>The Markdown view on its own</td>
  </tr>
</table>

<p align="center"><img src="docs/plush-notebook-original.png" alt="The blue plush notebook, NotebookPlush's icon" width="300"/></p>
