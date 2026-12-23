package com.notebookplush.model

/**
 * The buttons the bottom toolbar can hold, in the order it shows them. Settings chooses which are
 * in the bar; the others are items of its overflow menu, so every one of them is always at hand.
 * [MarkdownView] is in either place for tabs with a preview only, Markdown and tables. Its name is a stored one.
 */
enum class ToolbarButton(val label: String, val shownByDefault: Boolean) {
    Open("Open", true),
    Save("Save", true),
    Undo("Undo", true),
    Redo("Redo", false),
    Search("Search", true),
    MarkdownView("View", true),
    WordWrap("Word wrap", false),
    IndentGuides("Indent guides", false),
    Whitespace("Show whitespace", false),
    GoToLine("Go to line", false),
    Encoding("Text encoding", false),
    Settings("Settings", false);

    /** Left of the search field, and the first to slide away when it needs the room. */
    val beforeSearch: Boolean get() = this < Search
}

/** Which buttons leave a bar too narrow for all that were chosen, first to last. */
private val GiveWay = listOf(ToolbarButton.Encoding, ToolbarButton.GoToLine, ToolbarButton.Whitespace,
    ToolbarButton.IndentGuides, ToolbarButton.WordWrap, ToolbarButton.Redo, ToolbarButton.Settings,
    ToolbarButton.Open, ToolbarButton.Save, ToolbarButton.Undo, ToolbarButton.MarkdownView, ToolbarButton.Search)

/** Those of the [chosen] buttons that a bar with [room] for so many shows; the rest go to its menu. */
fun fittingButtons(chosen: Set<ToolbarButton>, room: Int): Set<ToolbarButton> =
    chosen - GiveWay.filter { it in chosen }.take((chosen.size - room).coerceAtLeast(0)).toSet()

/** Shown by default in the first version with a choice, which stored names without their signs. */
private val FirstDefaults = setOf(ToolbarButton.Open, ToolbarButton.Save, ToolbarButton.Undo, ToolbarButton.Search,
    ToolbarButton.Encoding, ToolbarButton.Settings)

/**
 * The choice as it is stored: the buttons that differ from their default, `+` in the bar and `-`
 * in the menu. The others follow the defaults, also when a later version changes those.
 */
fun encodeToolbarButtons(shown: Set<ToolbarButton>): String =
    ToolbarButton.entries.filter { (it in shown) != it.shownByDefault }.joinToString(",") { (if (it in shown) "+" else "-") + it.name }

/** [stored] is null before the first choice, when only the earlier Show redo button setting, [showRedo], counts. */
fun decodeToolbarButtons(stored: String?, showRedo: Boolean = false): Set<ToolbarButton> {
    if (stored == null) return SettingDefaults.ToolbarButtons + if (showRedo) setOf(ToolbarButton.Redo) else emptySet()
    val chosen = stored.split(',').toSet()
    return ToolbarButton.entries.filter { button ->
        when {
            "+${button.name}" in chosen -> true
            "-${button.name}" in chosen -> false
            button.name in chosen -> button !in FirstDefaults
            else -> button.shownByDefault
        }
    }.toSet()
}

/** The line that [typed] asks for, the last one when it is past the end; null when it names none. */
fun lineNumber(typed: String, lineCount: Int): Int? {
    val digits = typed.trim()
    if (digits.isEmpty() || digits.any { it !in '0'..'9' }) return null
    // Too long for a number is past the end of any file.
    return (digits.toIntOrNull() ?: Int.MAX_VALUE).coerceIn(1, lineCount.coerceAtLeast(1))
}
