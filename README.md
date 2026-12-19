# NotebookPlush

<img src="ChatGPT%20Image%20Sep%2030,%202026,%2012_17_43%20AM.png" alt="drawing" width="300"/>

A cozy Android text editor for JSON and Markdown, built with Kotlin and Compose Multiplatform.

[GitHub repository](https://github.com/ReinhardC/NotebookPlush) · [Download releases](https://github.com/ReinhardC/NotebookPlush/releases) · [Build and release runs](https://github.com/ReinhardC/NotebookPlush/actions)

## Editing JSON

- JSON syntax highlighting gives keys, strings, numbers, and booleans/null distinct colors.
- Edit plain text with a monospace font, line numbers, undo/redo, and optional word wrapping.
- **Two-finger handoff for selections.** While dragging a selection handle, the cursor handle, or the selection that follows a long press, put a second finger down anywhere beside the magnifier: nothing changes yet. Lift the first finger and the drag carries on from the second at the same distance, so the caret stays put and then follows the new finger. Use it to reach the start of a line without a finger at the screen edge, or to get your finger off the text you are selecting. It can be passed on again to a third finger, and the magnifier stays over the caret. Pinch zoom works as usual when no selection is being dragged.
- **Movable magnifier.** During the same drags, put a second finger on the magnifier itself and drag it wherever it is easier to read: off the lines it covers, or out from under your hand. It still shows the text at the caret and follows the drag from its new place, and goes back to its usual spot at the next touch. A finger on the magnifier never takes over the selection, so lifting the selecting finger ends the drag as usual. Needs Android 10 or later.
- Open a file with the Android document picker and use Save as to export UTF-8 text. Editing never reformats or validates the JSON automatically.
- In a file manager, use **Open with → NotebookPlush** for JSON, TXT, and Markdown (`.md`) files; choose **Always** if you want it as the default. Incoming files open in a new tab in the existing workspace. Reopening the same file selects its tab and preserves unsaved edits. JSON uses syntax highlighting; TXT and Markdown sources stay plain text, and Save as exports the appropriate MIME type.
- The tab is the file's only title; Save as updates it to the chosen filename. Open, Save as, undo/redo, and word wrap live in the translucent bottom status bar alongside local-save status and cursor position.
- Keep multiple files open in compact scrolling tabs with JSON/Markdown/file icons and a dot for unexported changes. A short `+` tab creates a new file. Each file tab keeps its own text, cursor, and undo/redo history while open. Hold a tab to see its full title and **Close tab**, **Close all tabs**, **Close other tabs**, and **Rename**, with stacked closing icons. The menu acts on the held tab; Close other tabs keeps it selected and is disabled when there are no others. Settings has the same closing menu without Rename. Closing every file leaves a fresh empty draft.
- All tabs autosave locally after 500 ms of inactivity and when the app leaves the foreground. Names, exact text, cursors, and the selected tab are restored on the next launch. Local autosave does not overwrite an opened file; use Save as to export your edits. Closing files with unexported changes asks once before removing any of the selected drafts; cancelling keeps the whole group open. Rename changes the draft filename, preserves its text/cursor/undo and original file association, and switches JSON highlighting according to the extension. It supplies the default name for Save as; it does not rename the original file on disk.
- Light and dark themes follow the device setting.
- The bottom toolbar's gear opens a closable **Settings** tab: **Indent guides** for nested JSON blocks, **Show whitespace** for spaces/tabs/line endings, **Tab size** from 1 to 8 spaces (default 2), and **Full screen** (default off). Editor preferences apply to every file and survive restarts; changing tab size adjusts display and future indentation without replacing existing tabs or spaces. Full screen hides system bars throughout the app and makes the DeX caption transparent; an edge swipe shows them briefly. Turning it off restores them. Indent guides start enabled and whitespace marks start hidden. **Fit preview to width** and **Black on white preview** are described under Markdown preview. **Bar opacity** is a slider for how solid the tab bar and the bottom toolbar are over the text scrolling behind them, from clear at 0% to solid at 100%; it starts at 70% and takes effect as you drag. **Show app icon**, last in the list and on by default, hides the plush notebook at the top-left corner when turned off; the tabs then use its width, and the page margins stay as they are.

The editor uses [Sora Editor](https://github.com/Rosemoe/sora-editor/tree/0.24.6) 0.24.6 (LGPL 2.1 or later; upstream marks this release as prerelease), hosted in Compose with `AndroidView`. JSON highlighting uses Sora's TextMate engine and the [VS Code JSON grammar](https://github.com/microsoft/vscode/blob/main/extensions/json/syntaxes/JSON.tmLanguage.json), with custom light/dark themes. Grammar and themes are bundled for offline use. The Markdown preview uses [Multiplatform Markdown Renderer](https://github.com/mikepenz/multiplatform-markdown-renderer) 0.46.0 with the [JetBrains Markdown](https://github.com/JetBrains/markdown) parser (both Apache 2.0), drawn in Compose in the shared module. Its images load through [Coil](https://github.com/coil-kt/coil) 3.6.3, with [OkHttp](https://github.com/square/okhttp) for the web and [AndroidSVG](https://github.com/BigBadaboom/androidsvg) for SVG (all Apache 2.0). Third-party license copies are in `third-party/` and bundled in the APK's assets.

Sora is Android-specific; additional platforms will need their own editor adapter, while the Compose app shell and workspace model can stay shared. Existing single-file drafts are migrated automatically. Undo history lasts for the current Activity; text and cursors also survive rotation and relaunch.

The supplied blue plush notebook artwork sits at the upper-left corner at 80 dp, overlapping the page beneath the slim 52 dp tab strip, unless **Show app icon** is turned off in Settings. Tabs align to the right and scroll horizontally when needed. Equal 88 dp scrolling margins let the first line start just below the logo and leave breathing room after the last line. These margins are visual spacing, not blank lines added to your file. Text still scrolls behind the top and bottom bars, which use 70% opacity (adjustable with **Bar opacity** in Settings) and their own shade, a blue tint of the page in light mode and a darker surface in dark mode, to distinguish the raised tab faces and accent line. The artwork is also used for the Android launcher icon, with adaptive icons on Android 8+ and density-specific icons for Android 7. The original PNG stays in the project root.

In full screen, the toolbars reach the window's top and bottom edges, drawing through the display cutout area. A docked keyboard lifts the bottom bar above it; a floating DeX keyboard does not reserve an empty strip below the editor. The docked keyboard area has a black backdrop, so Samsung's transparent strip below its keys does not show the blue editor background. Samsung still controls the keyboard's size and reserved space.

## Markdown preview

- A tab whose name ends in `.md` or `.markdown` gets a preview button in the bottom bar, beside Undo. Other tabs do not show it. To start a Markdown file, rename a new tab to `something.md`.
- Each tap moves to the next view: **source only**, **split**, then **preview only**, and back. The button's icon shades the part of the window the preview takes, in the same color as the tools beside it. The choice applies to every Markdown tab and survives restarts; it starts at split.
- **Split** puts the source on the left and the preview on the right. In a window narrower than 600 dp, such as a phone in portrait, the preview sits under the source instead, and the two share the space between the bars. Drag the divider between them, marked by a small pill at its middle, to give either pane more room, down to 15% for the other; double-tap it to make them equal again. The position is remembered across restarts and is the same for every Markdown tab. With **Fit preview to width** on, the preview's text and images follow the pane as it is resized.
- The preview follows the text as you type, and scrolls to the place you are editing when that is out of view: to the block that changed, and within a long list, table, or code block to about the line. An edit already in view moves nothing. With **Black on white preview** on in Settings (off by default), it is drawn as black text on a white page instead of in the app's colors, in dark mode too. It renders GitHub-flavored Markdown: headings, emphasis, lists, task lists, tables, quotes, code blocks, images, and links, which open in the browser. On a wide window the text keeps a readable width and is centered; **Fit preview to width** in Settings (off by default) lets text, tables, and images use the whole pane instead. Images still grow no larger than their own size.
- **Images** load from the web (`https`), from the document itself (`data:` links), and from files on the device, as PNG, JPEG, GIF (first frame), WebP, or SVG. They are sized as a web page sizes them, one image pixel to one dp, and never wider than the text. An image that cannot be shown leaves a small struck-through frame. Web images are fetched from their servers when the preview shows them, which tells those servers the file was opened.
- **Tables** always show all their columns, without sideways scrolling. Columns are as wide as their contents; in a narrow pane the cells wrap, and a table that is still too wide is drawn smaller as a whole. Column alignment (`:--`, `:-:`, `--:`) is followed.
- **Zooming an image or a table:** pinch it in the preview to lift it out of the text and zoom it. Once it is larger it stays up, over the preview pane only: pinch to zoom further, drag to move it, and double-tap to jump between all of it and its full detail. It stays exactly where and as large as you leave it, partly off the edge too, and never moves by itself; it only cannot be pushed out of sight altogether, a finger's width of it always stays in the pane. A flick carries it on a little; set down, it stays put. The **×** in the corner, pinching it smaller again, a tap beside it, or Back returns it to the text. Two fingers moving together still scroll, and switching tabs puts it back. Tables and SVG images stay sharp at any size, since they are drawn from their text and shapes; photos soften beyond their own pixels.
- **Images beside the file**, such as `![chart](images/chart.png)`, need the app to read files other than the one that was opened. The first time a Markdown file refers to one, the preview asks for access to the files on the device; **Allow access** opens Android's page for it (a permission dialog on Android 10 and earlier), and **Not now** leaves a one-line reminder with the same button. The access is used only to show these images. Paths are read relative to the file's folder; `../`, absolute paths, and `file:` links work too.
- The app has to know which folder a file is in, and only some ways of opening a file say so: the **Open** button browsing internal storage or a memory card does, as do most file managers' "Open with". Files from Recent, cloud storage, or another app's share usually do not, and neither does a tab that was never saved; the preview then says that images beside the file cannot be shown.
- **Preview only** hides the editor and its keyboard. Undo, Redo, and Search rest until the source is back; Save still works. **Ctrl+F**, **Ctrl+H**, and **F3** return to split so the search has a source to act on.
- Each pane scrolls on its own.

## Search and replace

- **Search:** tap the magnifier in the bottom bar (or press **Ctrl+F**; a single-line selection becomes the query). Matches are found as you type, and the nearest one at or after the cursor is selected; the field shows its position and the total, such as `3/12`. Step with the arrow buttons, **Enter** / **Shift+Enter**, or **F3** / **Shift+F3**. **Escape** or the magnifier closes search.
- **Options:** **Aa** in the search field matches case, and **ab** matches whole words only. Both apply to replacing too and are remembered across launches.
- **Replace:** hold the magnifier (or press **Ctrl+H**), whether search is open or not. The search field and its arrows rise into a tab above the toolbar, and the replace field takes their place with its own arrows: replace the selected match, then step to the next or previous one. When the selection is not a match, the first press only finds one. An empty replacement deletes the match. Hold the magnifier again to close just the replace row.
- **Replace all:** hold the replace-next arrow. After a confirmation that names the count and options, every match is replaced in a single edit, so one Undo restores them all.
- **History:** each field has its own history popup, newest first and filtered by what is typed. It opens when the field is focused empty, while typing, or when the field is tapped; pick an entry to use it, or press its eraser to forget it. A value is remembered once used: stepping through matches, replacing, or leaving it in the field when closing. The eraser inside a field clears it.
- Closing search or the replace row keeps both fields' text, and reopening brings it back, including after the app restarts.

## Hosted updates

Signed release builds check the NotebookPlush feed at `https://clausbilder.de/notebookplush/` once at startup, show a prompt only for newer builds, and support a seven-day Later reminder. **Settings → Auto check for updates** enables or disables startup checks and is saved across restarts (default on). **Check now**, inside the same settings card, opens the update dialog and checks immediately, even with automatic checks disabled or reminders postponed; the button is disabled during updater initialization or an existing operation. Downloads are verified against their size, SHA-256, package, version, and the installed app's signing certificate before Android asks for installation confirmation.

The app and publisher share `tools/update-host.json`. GitHub CI builds, signs, and publishes releases after checks pass on pushes to `main`, using signing and hosting secrets stored in the repository. Local polish commits use `[skip ci]` to save CI minutes; those builds are tested and deployed with the local release scripts instead. Uploads use Telekom's SFTP server `hosting.telekom.de`; downloads use the separate NotebookPlush directory on `clausbilder.de`. Verified releases are also downloadable from GitHub Releases. See [CI release and hosting setup](docs/updates.md). Debug/QA builds do not check automatically, and a release APK cannot update an installation signed with a different key.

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

Device tests install a separate `com.notebookplush.testing` app, preserving the normal app and its drafts.

## Build a signed release locally

The PowerShell helpers use the same release signing key as GitHub CI. Run the setup command once on each Windows account, with GitHub CLI installed and repository write access:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\setup-release-key.ps1
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\build-release.ps1
```

The signed APK is `androidApp/build/outputs/apk/release/androidApp-release.apk`. The build helper selects JDK 17/21, builds the release, and verifies that its signing certificate matches the published CI APK. It does not install or publish anything. Signing material stays outside the checkout in a Windows-account-encrypted store; temporary keystores are removed after each build.

The device helper can target a specific device model:

```powershell
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\deploy-release.ps1 -ListModels
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\deploy-release.ps1 -Model SM-X906B -SkipBuild -DryRun
# Build and install on the selected device:
powershell.exe -NoProfile -ExecutionPolicy Bypass -File .\deploy-release.ps1 -Model SM-X906B
```

`-SkipBuild` uses the existing verified APK; `-DryRun` checks it and the selected devices without building or installing. Deployment only updates compatible installations and never uninstalls an app. An installation signed with a debug key is refused, preserving its drafts. See [local signing details](docs/updates.md#local-signed-builds).

## Code

- `shared/src/commonMain/kotlin/com/notebookplush/App.kt`: shared Compose UI. Start editing here.
- `androidApp/src/main/kotlin/com/notebookplush/MainActivity.kt`: Sora editor adapter, document picker, and local autosave.
- `androidApp/src/main/kotlin/com/notebookplush/JsonHighlighting.kt`: offline TextMate grammar/theme setup.
- `shared/src/commonMain/kotlin/com/notebookplush/model/Workspace.kt`: document tabs and selection.
- `androidApp/src/main/kotlin/com/notebookplush/storage/`: atomic workspace persistence and state retained across rotation.
- `androidApp/src/main/kotlin/com/notebookplush/update/`: hosted checks, download verification, reminders, and installer handoff.
- `tools/`: shared hosting configuration and publication scripts.
- `.github/workflows/build.yml`: build checks and configured main-release publication.
- `androidApp/src/main/assets/textmate/`: JSON grammar, language configuration, and custom themes.
- `shared/src/commonMain/composeResources/drawable/plush_notebook.png`: shared app artwork.
- `androidApp/src/main/res/mipmap-*`: launcher icon resources.
- `gradle/libs.versions.toml`: dependency and plugin versions.

Only Android is enabled for now. The UI lives in a Kotlin Multiplatform module so additional targets can be added later.

Uses the separate Android application and shared library structure described in the [Android KMP guide](https://developer.android.com/kotlin/multiplatform/plugin).

<img src="Plush.png" alt="screenshot"/>
