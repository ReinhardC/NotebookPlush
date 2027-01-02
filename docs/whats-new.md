# What's new in NotebookPlush

The details of each feature, newest first. The [README](../README.md) has the short version.

## January 2027

### Zoom the whole Markdown page

- **Pinch the Markdown view** to magnify the whole page around your fingers, up to 16 times: text, tables, code, and pictures together. Drag it in any direction with one finger; a flick carries it on. This replaces lifting one picture or table out of the page.
- **A single tap** returns the page to its size, with what you tapped at the same height. So do Back and pinching it small again. Switching tabs does as well. The **×** is gone, as a tap anywhere does the same.
- What works in the page works in a magnified one: a tap on a link opens it, a tap on a task's box ticks it, and in split view **holding a word**, in a table's cell too, selects it in the source while the page stays as it is.
- In split view one finger on each pane still scrolls both, and the page still goes to the place you are editing.
- A wide code block scrolls sideways once the page is at its edge.
- Text, tables, and SVG images stay sharp at any size; photos soften beyond their own pixels. Two fingers moving together still scroll.

## December 2026

### Choose the font

- **Font** in the Editor settings chooses what the text is shown in: **JetBrains Mono**, **Cascadia Code**, **DejaVu Sans Mono**, **Fira Code**, **Hack**, **IBM Plex Mono**, **Inconsolata**, **Source Code Pro**, or the **device font** that the app used before. The list shows each name in its own letters.
- The text is in JetBrains Mono until you choose another. Code in the Markdown view takes the same font.
- **Lines and corners line up.** Characters such as ─, │, and ┌ are missing from the font of many devices, which take them from another font where they are wider. All eight fonts have them, as wide as a letter. Characters that a font lacks, such as Chinese ones and emoji, still differ in width.
- The fonts come with the app and work offline. Signs that some of them would join, such as `!=` and `->`, are shown as typed.

### Choose the selection popup's buttons

- **Selection popup buttons** in Settings, directly below **Toolbar buttons**, chooses the lower text actions. By default only Select all, Cut, Copy, and Paste are selected.
- Enable **duplicate/delete lines**, **indent/outdent**, **move lines up/down**, **find selection**, **change case**, **select whole lines**, **copy JSON path**, or **start selection**. Indentation uses the configured tab size. Case offers lowercase, UPPERCASE, and Title Case. JSON paths are offered only in JSON tabs.
- **Markdown popup toolbar buttons** in the Markdown settings chooses the upper formatting actions, including a new **eraser**. It clears formatting while preserving text, code contents, and images. A bullet, number, task box, heading, or quote mark goes only where the whole line is selected, so clearing one bold word in a list leaves the list as it is. Underline, strikethrough, and H3 start hidden; the other Markdown actions start enabled.
- **Indent** leaves blank lines between others blank. **Find selection** keeps your search options; if only part of a word is selected, whole word is off until you close that search.
- Both pickers use the same icons as the popup, remember choices, and have the usual reset arrows. All buttons can be turned off. Chosen buttons wrap into rows of up to six, with the same choices for touch and mouse.
- **A new look:** the popup is a rounded card in the toolbar's color and as see-through as **Bar opacity** in Settings makes the bars, with the formatting on a lighter part above the text actions. It is about as large as it was before. Opening another tab no longer takes the chosen color from the selection handles and the pressed scrollbar of the tabs already open.

### Holding symbols, and words in a zoomed table

- **Holding a word in the Markdown view** to select it in the source works for symbols as well, such as ● and ○ in a table. Symbols without a gap between them, such as ●●○, are selected together.
- It also works in a **table that you pinched larger**: it stays as it is while the word is selected in the source beside it.
- In a table that is drawn small to fit, a finger may now be as far beside a word as elsewhere.

### The same place in the source and the view

- **Switching between the source and the view keeps your place**, for Markdown and for tables. The view opens at the part the source is showing; it used to open at the top. Going back, the source starts with the paragraph or the row that the view started with.
- If you did not scroll the view, the source is exactly where it was, so switching back and forth never moves it. The end of one is the end of the other.
- Each tab opens at its own place in view only, and Settings no longer sends the view back to the top.
- Searching or going to a line from view only opens split view, with the source at the place you were reading.
- The cursor stays where it was. In split view each pane still scrolls on its own.
- With word wrap on, the source also keeps its top line when its width changes, such as when the divider moves.

### A long tap menu that gets out of the way

- **Drag the menu** to put it somewhere else, by any part of it: a button that you move away from is not pressed. It can go anywhere in the window, over the Markdown view and the bars as well.
- It stays where you put it while the same text is selected, also when you format it, move the selection's handles, or scroll. Select something else, and it is by the selection again.
- **By itself it covers less.** With no room above a selection of several lines, it used to go below the first of them, over the rest. Now it goes below the last. If the selection leaves no room there either, it goes to the edge where it covers the least.

### Duplicate and delete lines

- **Ctrl+D** duplicates the line the cursor is in, and **Ctrl+Shift+K** deletes it. With a selection, both take every line it touches. Ctrl+D used to repeat only the selected text.
- **In the long tap menu** the two are to the right of Paste, for the whole line even when only a word is selected. With a mouse they are left out, as the keyboard is at hand.
- A duplicate goes below, and the cursor or selection moves along to the same place in it, so doing it again adds another. After deleting, the cursor stays in its column in the line that moves up.
- Each is one step for Undo. Deleting leaves the clipboard alone, which **Cut** does not.
- The buttons of the menu are a little narrower, so that all of them show without scrolling.

### From a word in the view to its source

- **Hold a word in the Markdown view**, and it is selected in the source beside it, with the usual popup to copy or format it. The source scrolls there if it has to, and the popup goes beside the word where it comes to rest; the view stays where it is, and the keyboard stays closed.
- It is that very word, however often the text has it. It works in headings, lists, quotes, tables, and code as well, and on links: holding one selects its word, tapping it still opens it.
- Of a word that is only partly bold or italic, the marks in its middle are selected too, as in `un**likely`.
- It takes **split view**. In view only, and on pictures, holding does nothing.

### Tabs in your own order

- **Hold a tab, then move it sideways** to put it in another place. Holding it opens its menu, as before; the menu closes as soon as the tab moves along. Lift the finger without moving, and the menu stays. A swipe that does not hold first still scrolls the tabs.
- **With a mouse**, drag the tab right away. A click still selects it, and a right click opens its menu.
- The other tabs make room as you go. Near an end of the tab bar the tabs scroll, faster the closer you get, so a tab can go to a place that is not in view.
- Dragging a tab does not select it. The order is kept when the app closes. **Settings** and **+** stay at the end.

### Copy path for JSON

- **Copy path** in the **⋮** menu of a `.json` tab tells where the cursor is, as a path such as `users[3].address.city`, and copies it. The path stands at the right of the item, in gray. A long one is shortened there at its front; the copy is always the whole path.
- **Ctrl+Shift+C** copies it without the menu. Ctrl+C copies text, as ever.
- Places in a list count from 0. A name that cannot follow a dot, such as one with a space or a dot in it, is written as `["first name"]`.
- Anywhere on an item's line will do, in the indent or behind the comma too. On a line with only a closing bracket, it is the path of what the bracket closes. At the outermost brackets there is no path, and the item is grey.
- The JSON need not be right: a mistake after the cursor does not matter, and one before it, or a comment, is passed over as well as can be.

### A text size that stays

- **Pinch the text** to make it larger or smaller, as before. The size is now one for all tabs, and it is kept when the app closes. A tab that takes it over stays at its place in the text.

### Search by regular expression

- **.\*** in the search field, beside **Aa** and **ab**, takes the query for a regular expression: `\d+` finds numbers, `^\s+` indents, `colou?r` both spellings. Case and whole words still apply, and the choice is remembered. A narrow window has no room for the switch and shows it only while it is on; turn the device to landscape, or widen the window, to switch it on.
- **In the replacement**, `$1` to `$9` stand for what the brackets of the pattern found, `$0` for the whole match, `\n` for a line break, and `\t` for a tab. `$$` is a dollar sign, `\\` a backslash.
- A match stays within its line, so `[^,]*` does not run on through the file. A pattern with `\n` or `[\s\S]` in it goes across lines. Every kind of line break is a `\n`, and new ones are of the kind the file has.
- While a pattern is not an expression, or not yet, the field shows a red **?**. **Enter** or an arrow says what is wrong with it. **…** means that it is still searching, which some patterns can make very long.
- **Ctrl+F** with a selection finds just that text, whatever signs are in it.

### Tables for CSV and TSV

- A tab whose name ends in `.csv` or `.tsv` has the **view** button that Markdown tabs have, with the same choices: source only, split, and view only. It shows the file as a table. The choice is one for all tabs, so a CSV file opens in split view if that is how you left Markdown.
- The first row is the **header** and stays in place while the rows scroll. Columns are as wide as what is in them, long text wraps, and columns with nothing but numbers are set right. A table wider than the pane scrolls sideways.
- **Commas, semicolons, or tabs:** the app finds out which of them separates the columns, also in German files with a comma in the numbers. A first line such as `sep=;`, as Excel knows it, settles it. Quoted cells may contain separators, line breaks, and doubled quotes.
- The table follows what you type, and one finger on each pane scrolls both together. It is for reading only and never changes the file. Only the rows in view are drawn, so long files are fine; at most 300 columns are shown.
- The button is called **View** now instead of Markdown view.

### Colors for YAML, XML, and HTML

- **YAML** (`.yaml`, `.yml`): keys take the app's color, as in JSON. Text, numbers, and words such as `true` and `null` have the colors of JSON's values; anchors and tags look like those words, and comments are gray.
- **XML** (`.xml`, and `.svg`, `.xsd`, `.xsl`, `.xslt`, `.xhtml`, `.plist`, `.gpx`, `.kml`, `.rss`): tag names take the app's color, and attributes, their values, and entities such as `&amp;` have colors of their own.
- **HTML** (`.html`, `.htm`) looks like XML. Scripts and styles inside a page stay plain.
- The colors only help to read the text: nothing is checked or changed. Files of one very long line stay quick to edit.

### Other text files

- **Open**, **Open with → NotebookPlush**, and **Share** from another app take any text file, such as YAML, XML, CSV, TOML, INI, or a log. Most are shown as plain text; JSON, Markdown, YAML, XML, and HTML have colors.
- **Save as** keeps the ending of the name, such as `.yaml`. A name without an ending is still saved as `.txt`.

### Format JSON

- **Format JSON** in the **⋮** menu of a `.json` tab puts every item on a line of its own, indented by the **tab size** of the Settings. The caret stays at its character, and one Undo takes it all back.
- Only the spacing between the items changes. Numbers such as `1.0` or `1e5`, the order of the keys, a key that occurs twice, the kind of line break, and an empty last line stay as they are.
- When the text is not JSON, it is left alone. The caret goes to what is wrong, and a message names the line and the problem, such as a missing comma, a comma too many, or a bracket that is never closed. Comments count as well: JSON has none.

### Sharing

- **Share** in the **⋮** menu hands the tab to another app as a file, with its name, in its text encoding, and with the changes that are not saved yet. It is a copy: the other app cannot change yours. Copies are cleared away after a day, the next time you share.
- **From another app**, share a text or a link and pick NotebookPlush: it opens as a new text tab, with the title that came with it, such as the page's, on the first line. It is not a file yet, so Save asks where to put it.
- A shared **text file**, JSON and Markdown included, opens like one from a file manager. Many apps lend a file only for a moment and only to read, so Save may ask for a place to put it.

### Colors in the Markdown source

- The text of a Markdown tab is colored where you edit it: headings, **bold**, *italic*, struck-out text, code, links, list marks and task boxes, quotes, tables, HTML tags, and comments. Headings, links, and list marks take the app's color; bold, italic, and code have the colors of values in JSON.
- A picture pasted into the text is one very long line. The coloring is built to get past it, and past any other long line, without holding up the editor.

### What an update brings

- When the app finds an update, the dialog lists **what's new** in it: every change since the version you have, also when you skipped some. When there is no update, **Check now** shows the latest changes in the version you have.
- The changes are **grouped by release**, the newest on top. The dialog grows with them up to three quarters of the window's height, and from there on the list scrolls, while the message above it and the buttons stay in place. In a low window, such as a phone held sideways, everything between the title and the buttons scrolls.
- **Later**, in the dialog that comes up at startup, keeps it away for a week. **Check now** ends that week, so the next start tells you about updates again. Closing the dialog that Check now opens does not start another.

### A scrollbar that is easier to grab

- The **scrollbar** of the text is wider, and a finger can take hold of it a little beside its handle as well.
- It comes back however the text is scrolled, slowly too, and stays for 6 seconds after you let go. Before, only a fast flick brought it back, for 3 seconds.
- **Let go of it in motion** and it runs on a little, slowing down until it rests; the map stays until then. The faster it was, the farther it goes. Touch the text to stop it. Let go of slowly, it stays where you put it.
- Its handle moves between the tab bar and the toolbar. It used to go under them at the ends of the text, where it could not be reached.

### A map of the text beside the scrollbar

- While you drag the **scrollbar** of the text, a small map of the whole text shows to the left of it, very faint, on a strip that joins the tab bar and the toolbar. The strip has their color and opacity, and reaches the right edge behind the scrollbar. A box in it marks the part in view and moves along as you drag. It reaches far enough to the left to be seen beside your finger.
- While a search is open, the **words it has found stand out** in the map in bright yellow, with a thin dark edge around them in light mode. One too far to the right for the map shows at its right edge. Drag until the box is over one.
- The letters are drawn as long as they can be read. In a longer text every word is a small bar, as the whole text always fits. Found words have the size of the text around them, so there it is their bars that are yellow.
- The map takes the place of the box with a line number, and the scrollbar's handle stays under your finger, in the app's color.

### To the top or the bottom with a tap

- Tap the **tab bar** where it is empty, left of the tabs or on the notebook, to scroll all the way up. Tap the **bottom toolbar** where it is empty, left of its buttons or on the save status, to scroll all the way down.
- It scrolls what is in view: the text, the Markdown view, or both in split view. The cursor stays where it is.

### A color of your own

- **Settings > Interface > Color** changes the color the app is tinted with: pick one of nine, or set hue and saturation with the sliders. The app takes it on as you drag, in light and dark mode: the bars, tabs, buttons, text, selection, the notebook at the top left, and the links in the Markdown view.
- Text stays as readable in every color as it is in blue, and in dark mode it is always white. JSON values, and bold, italic, and code in Markdown, keep the colors that tell them apart; one that the keys would look like, such as the green of texts when the app is green, turns blue instead.
- The app's icon on the home screen stays blue.

### Toolbar buttons of your choice

- **⋮ menu:** the three dots at the right end of the bottom toolbar open a menu with every button that is not in the bar, and above them, over a line, **Share** and, for JSON, **Format JSON** and **Copy path**, which are only there. A button works the same in either place, held down too: hold **Save** for Save as, or **Search** to replace.
- **Toolbar buttons** (Settings, under Interface) shows the symbols of all the buttons, in one line if the window is wide enough: open, save, undo, redo, search, Markdown view, word wrap, indent guides, show whitespace, go to line, text encoding, and settings. Tap one to show it in the bar or to grey it out, which puts it in the menu. Open, save, undo, search, and Markdown view start in the bar, the others greyed.
- **Markdown view** is now right of Search in the bar. Only Markdown tabs, and now CSV and TSV tabs, have it, in the bar or in the menu; while Settings is open the bar shows it greyed for any tab, so you can see where it goes.
- This takes the place of **Show redo button**; if that was on, Redo stays in the bar. While Redo is not in the bar, holding Undo still redoes.
- **Word wrap, indent guides, and show whitespace** can be switched from the toolbar or the menu. Their buttons are in the accent color while they are on, and their rows in Settings have the same symbols.
- In a window too narrow for all the chosen buttons, some of them move to the menu until there is room again, text encoding first. Where the bar has no room for the save status, the menu shows it.

### Recent files

- **Hold Open**, or right-click it with a mouse, for the last 10 files that were opened or saved, newest first, each with the icon of its kind. Tap one to open it again; one that is already open has its tab selected. The eraser at the end of a row forgets the file, as in the search history. This works the same while Open is in the **⋮** menu.
- A file that can no longer be read, because it was moved, deleted, or its access was taken back, says so when tapped, and stays in the list until erased.
- **Right click:** on any toolbar button, and on the items of the **⋮** menu, a right click now does what holding does: Save as on Save, replace on Search, redo on Undo.

### Files changed by other apps

- The app looks for changes that other apps made to the open files when you return to it, when you turn to its window from another one beside it, when you select a tab, and before it saves. It compares the contents, so it does not depend on file dates.
- **A tab without unsaved changes** takes the file's new text by itself and says so. The cursor stays with its text, and Undo brings the old text back while the tab has been in use since the app started.
- **A tab with unsaved changes** gets an orange **↻** in place of its dot, and nothing is touched. Tap the tab, or save, to choose: **Reload** takes the file's text, **Overwrite** saves the tab's text over it, and **Save as** keeps both. Before, Save overwrote such a file without a word.
- A file that is suddenly empty is asked about too, whether or not its tab has unsaved changes.
- **A file that cannot be reached**, because it was deleted or moved or its storage is away, leaves its tab as it is. The tab counts as unsaved, so closing it asks first.
- **Reload from file** can be undone now, and keeps the steps before it.

### Go to line

- **Go to line** in the toolbar's menu, or **Ctrl+G**, asks for a line number and puts the cursor at the start of that line. A number past the end goes to the last line.

### Text encoding

- A file is opened in the encoding it is in: UTF-8 with or without a byte order mark, UTF-16 with one, or else Western (Windows-1252). Saving keeps that encoding. Before, every file was read as UTF-8, and saving an older one lost its umlauts and accents.
- **Text encoding** in the toolbar's menu shows the tab's encoding and offers others, among them ISO 8859-1 and 8859-15, Windows-1250 and 1251, Shift JIS, and GB 18030. **Reload** reads the file again in the chosen one, for when its letters look wrong; **Use to save** keeps the text and converts the file at the next save.
- Nothing is replaced by question marks: if the text has a character that the encoding lacks, the file is not saved, and a message names the character.

### Markdown view

- A tab whose name ends in `.md` or `.markdown` gets a view button in the bottom bar, right of Search, or in the **⋮** menu if it is greyed under **Toolbar buttons** in Settings. Other tabs do not show it. To start a Markdown file, hold `+` and choose **New Markdown file**, or rename a tab to `something.md`.
- Each tap moves on: **source only**, **split**, then **view only**, and back. The button's icon shades the part of the window the view takes, in the same color as the tools beside it. The choice applies to every Markdown tab and survives restarts; it starts at split.
- **Split** puts the source on the left and the Markdown view on the right. In a window narrower than 600 dp, such as a phone in portrait, the Markdown view sits under the source instead, and the two share the space between the bars. Each pane scrolls on its own.
- **Movable divider:** drag the handle at the middle of the divider between the panes to give either pane more room, down to 15% for the other; double-tap it to make them equal again. The handle comes out on the side of the Markdown view, and only it moves the divider, so that the scrollbar beside the divider can be used. The position is remembered across restarts and is the same for every Markdown tab. With word wrap on, the source no longer flickers while the divider moves.
- **Dragging the divider past its limit** switches too: past the Markdown view's 15% it goes and the source takes the window, past the editor's 15% the editor goes and only the Markdown view shows. The window shows the result while you hold, so you can come back within the limit to keep the split, and letting go settles it. Choosing split again brings the divider back to where it was before.
- **Following edits:** the Markdown view follows the text as you type, and scrolls to the place you are editing when that is out of view: to the block that changed, and within a long list, table, or code block to about the line. An edit already in view moves nothing.
- **Scrolling both panes together:** in split view, put one finger on the source and one on the Markdown view and move them up or down. The source scrolls, a flick included, and the Markdown view follows to show the same part of the document; both reach the top and the bottom together. With a finger in only one pane, that pane scrolls alone as before.
- It renders GitHub-flavored Markdown: headings, emphasis, lists, task lists, tables, quotes, code blocks, images, and links, which open in the browser.
- **Paragraphs in a list item** are set apart like those outside lists, so they no longer sit closer together than the lines of wrapped text.
- **Ticking tasks:** tap the box of a task in the Markdown view to tick it, and again to clear it. The `[ ]` in the text becomes `[x]`, and the cursor moves to that line. It works in split view, where Undo takes it back, and in view only, where another tap does.
- **List items** are all equally far apart, with a little more room than before. The first item of a nested list used to sit closer to its parent than the parents did to each other. The checkboxes of a task list are as tall as the text and level with it.
- **Fit Markdown view to width** (Settings, off by default): on a wide window the text keeps a readable width and is centered; with the setting on, text, tables, and images use the whole pane instead, and follow it as the divider is moved. Images still grow no larger than their own size.
- **Black on white Markdown view** (Settings, off by default) draws it as black text on a white page instead of in the app's colors, in dark mode too.
- **View only** hides the editor and its keyboard. Undo, Redo, and Search rest until the source is back; Save still works. **Ctrl+F**, **Ctrl+H**, and **F3** return to split so the search has a source to act on.

### Markdown reference in new files

- A new Markdown file starts with a **reference page**: every kind of Markdown the Markdown view draws, written out so that the source and the Markdown view can be read side by side. It covers text styles, headings, lists and tasks, links, quotes and notices, code, tables, pictures, an SVG drawing, and lines. Keep what is useful and delete the rest.
- The page counts as unchanged, so the tab closes without a question until something is typed into it.
- Its two pictures are kept in the page itself, at the very end of the source, so they show without a network or a saved file.
- **Markdown reference in new files** (Settings, on by default) turns it off, and a new Markdown file is empty again. Text and JSON files always start empty.

### Formatting from the selection popup

- In a Markdown tab, the popup over a selection or at the caret has two rows of formatting above select all, cut, copy, and paste. Other tabs keep the plain popup.
- **First row:** bold, italic, underline, strikethrough, code, and link. **Second row:** heading 1 to 3, bullet list, numbered list, task list, and quote. Hold a button to see its name.
- **Every button is a toggle.** Bold on bold text takes the bold off, a heading 2 on a heading 2 makes it plain again, and a list button on a list removes its markers.
- **The words stay selected** and the popup stays up, so formats can follow one another: bold, then italic. Each press is one step for Undo.
- **Inline formats** wrap the selection and hug the words when it takes in the spaces around them. Over several lines each line gets its own pair. With only a caret, a word under it is formatted whole, and anywhere else an empty pair is put in to type into.
- **Underline** has no Markdown marks, so it is written `<u>like this</u>`, and the Markdown view draws it underlined.
- **Code** over several lines becomes a fenced block around the whole lines.
- **Link** wraps the selection as `[selection](url)` with `url` selected to type over. A selected web address becomes the link's address, with its text selected.
- **Headings and lists** act on every line the selection touches and replace one another: a bullet becomes a heading, a heading a numbered item. Numbered lists count up, and a task keeps its tick.
- **Quote** goes around whatever the lines are, the empty ones between them too.

### Images in the Markdown view

- Images load from the web (`https`), from the document itself (`data:` links), and from files on the device, as PNG, JPEG, GIF (first frame), WebP, or SVG. They are sized as a web page sizes them, one image pixel to one dp, and never wider than the text. An image that cannot be shown leaves a small struck-through frame.
- **Pasting a picture:** with a picture on the clipboard, Paste in a Markdown tab writes it into the document: `![picture][picture-1]` at the caret, and the picture itself on a line at the very end of the text, so its long line is out of the way. A few selected words become the text in the brackets. Pictures are numbered on, and one Undo takes a paste back.
- A pasted picture of up to 100 KB goes in exactly as it is. A larger one is made smaller first: redrawn at up to 1600 pixels on its longer side and packed as JPEG, or as WebP when parts of it are see-through, at the largest size that fits 100 KB. A photo is turned upright the way the camera held it. In other tabs, and with text on the clipboard, Paste does what it always did.
- **Pictures held by other apps**, written as `![statue](content://media/external/file/123)`, load when the app is allowed to read them; for the gallery's pictures that is the same access to the device's files that pictures beside the document need, and the Markdown view asks for it. Such an address only means something on the device it came from.
- **A picture that cannot be loaded** shows the small crossed frame followed by the text in its brackets, as a web page does. Without such text it shows the frame alone.
- **Pictures kept in the document** can be as large as they need to be, written out in the image's round brackets or named there and given on a line of their own, as `[name]: data:image/png;base64,...`. That second way keeps the long line out of the text, at the end of the file for instance.
- A picture written as code, such as `` `![chart](chart.png)` ``, is an example of one: it is shown as written, and no longer makes the Markdown view ask for access to files.
- Web images are fetched from their servers when the Markdown view shows them, which tells those servers the file was opened.
- **Images beside the file**, such as `![chart](images/chart.png)`, need the app to read files other than the one that was opened. The first time a Markdown file refers to one, the Markdown view asks for access to the files on the device; **Allow access** opens Android's page for it (a permission dialog on Android 10 and earlier), and **Not now** leaves a one-line reminder with the same button. The access is used only to show these images. Paths are read relative to the file's folder; `../`, absolute paths, and `file:` links work too.
- The app has to know which folder a file is in, and only some ways of opening a file say so: the **Open** button browsing internal storage or a memory card does, as do most file managers' "Open with". Files from Recent, cloud storage, or another app's share usually do not, and neither does a tab that was never saved; the Markdown view then says that images beside the file cannot be shown.

### Tables

- **Tables** always show all their columns, without sideways scrolling. Columns are as wide as their contents; in a narrow pane the cells wrap, and a table that is still too wide is drawn smaller as a whole. Column alignment (`:--`, `:-:`, `--:`) is followed.

### Settings in groups, with resets

- Settings are grouped by subject: **Editor**, **Interface**, **Markdown**, and **Updates**.
- The settings stand in the middle of a wide window, and an **×** in the top right corner, closes their tab.
- **Reset arrows:** every setting has a reset arrow at the end of its row. It is always there, and greyed while the setting is at its default, so a glance down the right edge shows which settings were changed. A long press, or a mouse's hover, says what the default is before you tap.
- **Group resets:** the arrow at the right end of a group's heading puts back every setting of that group that was changed, and is greyed while there is none.

### New files and the selection popup

- **`+` starts a text file.** A tap on `+` opens `untitled.txt`, as does the first launch and closing the last tab. Hold `+` to choose **New JSON file**, **New Markdown file**, or **New text file**. The name's ending decides the rest: `.json`, `.md`, `.yaml`, `.xml`, and `.html` get their colors, `.json` also indent guides, and `.md` the Markdown view.
- **Right click:** with a mouse, a right click on a tab or on `+` opens the menu that holding it does.
- **Mouse pointer:** over the tab bar and the bottom toolbar the pointer is the plain arrow; it used to stay the editor's text caret there. Over the text, and over the search and replace fields, it is the caret.
- **Selecting with the mouse:** the pointer no longer stays a grabbing hand after a selection, which also kept the selection popup away. The popup now comes up when the button is let go, over the start of the selection or under its end, instead of at the top of the editor.
- **Cut, copy, paste:** the popup over a selection lists its buttons in that order, after select all.

### Bars and app icon

- **Bar opacity** (Settings) is a slider for how solid the tab bar and the bottom toolbar are over the text scrolling behind them, from clear at 0% to solid at 100%. It starts at 70% and takes effect as you drag.
- In light mode the bars are a blue tint of the page; in dark mode they are darker surfaces. The tabs behind the active one, and the **+**, are a little lighter than the bar, with names and icons in a faint, darker shade of the app's color. They set off the active tab, which has the page's own colour, and the accent line.
- **Show app icon** (Settings, under Interface, on by default) hides the plush notebook at the top-left corner when turned off. The tabs then use its width, and the page margins stay as they are.

### Selecting with two fingers

- **Two-finger handoff.** While dragging a selection handle, the cursor handle, or the selection that follows a long press, put a second finger down anywhere beside the magnifier: nothing changes yet. Lift the first finger and the drag carries on from the second at the same distance, so the caret stays put and then follows the new finger. Use it to reach the start of a line without a finger at the screen edge, or to get your finger off the text you are selecting. It can be passed on again to a third finger, and the magnifier stays over the caret. Pinch zoom works as usual when no selection is being dragged.
- **Movable magnifier.** During the same drags, put a second finger on the magnifier itself and drag it wherever it is easier to read: off the lines it covers, or out from under your hand. It still shows the text at the caret and follows the drag from its new place, and goes back to its usual spot at the next touch. A finger on the magnifier never takes over the selection, so lifting the selecting finger ends the drag as usual. Needs Android 10 or later.
- **Aim point in the magnifier** (Settings, under Editor, off by default) puts a small yellow dot in the middle of the magnifier, on the exact spot where the cursor lands. While a handle is dragged the magnifier is centered on that spot too, a little lower than without the dot. Near the left and right edge of the window the text in the magnifier stands still, and the dot moves over it instead. Needs Android 10 or later.

### Search and replace

- **Search:** tap the magnifier in the bottom bar (or press **Ctrl+F**; a single-line selection becomes the query). Matches are found as you type, and the nearest one at or after the cursor is selected, or after the top of the part in view if you have scrolled away from the cursor. Opening search does not scroll the text: it selects a match only if one is in view, and the arrows take you to the others; the field shows its position and the total, such as `3/12`. Step with the arrow buttons to the right of the field, **Enter** / **Shift+Enter**, or **F3** / **Shift+F3**. **Escape** or the magnifier closes search.
- **Options:** **Aa** in the search field matches case, and **ab** matches whole words only. Both apply to replacing too and are remembered across launches.
- **Replace:** hold the magnifier (or press **Ctrl+H**), whether search is open or not. The search field and its arrows rise into a tab above the toolbar, and the replace field takes their place with its own arrows, to its right as well: replace the selected match, then step to the next or previous one. When the selection is not a match, the first press only finds one. An empty replacement deletes the match. Hold the magnifier again to close just the replace row.
- **Replace all:** hold the replace-next arrow. After a confirmation that names the count and options, every match is replaced in a single edit, so one Undo restores them all.
- **History:** each field has its own history popup, newest first and filtered by what is typed. It opens when the field is focused empty, while typing, or when the field is tapped; pick an entry to use it, or press its eraser to forget it. A value is remembered once used: stepping through matches, replacing, or leaving it in the field when closing. The eraser inside a field clears it.
- Closing search or the replace row keeps both fields' text, and reopening brings it back, including after the app restarts.

### A smaller download

- The published app is shrunk: the parts of its libraries that it never uses are left out. The download is about 3 MB, where it had grown to nearly 11 MB.

## September 2026: first release

### Files and tabs

- In a file manager, use **Open with → NotebookPlush** for JSON, Markdown, and other text files; choose **Always** if you want it as the default. Incoming files open in a new tab in the existing workspace. Reopening the same file selects its tab and preserves unsaved edits. JSON, Markdown, YAML, XML, and HTML are in color, other files stay plain text, and Save as exports the appropriate MIME type.
- The tab is the file's only title; Save as updates it to the chosen filename. File actions, undo/redo, local-save status, and cursor position live in the translucent bottom bar.
- Tabs are compact and scroll, with JSON/Markdown/file icons and a dot for unexported changes. A short `+` tab creates a new file. Each tab keeps its own text, cursor, and undo/redo history while open.
- Hold a tab to see its full title and **Close tab**, **Close all tabs**, **Close other tabs**, and **Rename**. The menu acts on the held tab; Close other tabs keeps it selected and is disabled when there are no others. Settings has the same closing menu without Rename. Closing every file leaves a fresh empty draft.
- All tabs autosave locally after 500 ms of inactivity and when the app leaves the foreground. Names, exact text, cursors, and the selected tab are restored on the next launch. Closing files with unexported changes asks once before removing any of the selected drafts; cancelling keeps the whole group open.
- **Rename** changes the draft filename, preserves its text, cursor, undo history and original file association, and switches the colors according to the extension. It supplies the default name for Save as; it does not rename the original file on disk.
- Undo history lasts for the current Activity; text and cursors also survive rotation and relaunch. Drafts from the earlier single-file version are migrated automatically.

### Settings

- The gear, in the bottom toolbar's **⋮** menu or in the bar itself, opens a closable **Settings** tab. Editor preferences apply to every file and survive restarts.
- **Indent guides** for nested JSON blocks start enabled; **Show whitespace** marks for spaces, tabs, and line endings start hidden.
- **Tab size** runs from 1 to 8 spaces (default 2). Changing it adjusts display and future indentation without replacing existing tabs or spaces.
- **Full screen** (default off) hides system bars throughout the app and makes the DeX caption transparent; an edge swipe shows them briefly. Turning it off restores them.

### Layout

- The blue plush notebook artwork sits at the upper-left corner at 80 dp, overlapping the page beneath the slim 52 dp tab strip. Tabs align to the right and scroll horizontally when needed.
- Equal 88 dp scrolling margins let the first line start just below the logo and leave breathing room after the last line. These margins are visual spacing, not blank lines added to your file. Text still scrolls behind the top and bottom bars.
- In full screen, the toolbars reach the window's top and bottom edges, drawing through the display cutout area. A docked keyboard lifts the bottom bar above it; a floating DeX keyboard does not reserve an empty strip below the editor. The docked keyboard area has a black backdrop, so Samsung's transparent strip below its keys does not show the blue editor background. Samsung still controls the keyboard's size and reserved space.
- The artwork is also used for the Android launcher icon, with adaptive icons on Android 8+ and density-specific icons for Android 7. The original PNG is `docs/plush-notebook-original.png`.

### Hosted updates

- Signed release builds check the NotebookPlush feed at `https://clausbilder.de/notebookplush/` once at startup, show a prompt only for newer builds, and support a seven-day Later reminder, which **Check now** ends early.
- **Settings → Auto check for updates** enables or disables startup checks and is saved across restarts (default on). **Check now**, inside the same settings card, opens the update dialog and checks immediately, even with automatic checks disabled or reminders postponed; the button is disabled during updater initialization or an existing operation.
- Downloads are verified against their size, SHA-256, package, version, and the installed app's signing certificate before Android asks for installation confirmation.
- The app and publisher share `tools/update-host.json`. Uploads use Telekom's SFTP server `hosting.telekom.de`; downloads use the separate NotebookPlush directory on `clausbilder.de`. Local polish commits use `[skip ci]` to save CI minutes; those builds are tested and deployed with the local release scripts instead. See [CI release and hosting setup](updates.md).
