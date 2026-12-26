package com.notebookplush.model

/** The lower part of the selection popup, in display order. */
enum class SelectionPopupButton(val label: String, val shownByDefault: Boolean = false, val command: LineCommand? = null) {
    SelectAll("Select all", true), Cut("Cut", true), Copy("Copy", true), Paste("Paste", true),
    DuplicateLine("Duplicate line", command = LineCommand.Duplicate),
    DeleteLine("Delete line", command = LineCommand.Delete),
    Indent("Indent", command = LineCommand.Indent), Outdent("Outdent", command = LineCommand.Outdent),
    MoveUp("Move lines up", command = LineCommand.MoveUp), MoveDown("Move lines down", command = LineCommand.MoveDown),
    FindSelection("Find selection"), ChangeCase("Change case"), SelectLines("Select whole lines"),
    CopyJsonPath("Copy JSON path"), StartSelection("Start selection");
}

/** Store only departures from defaults, so later defaults can add buttons without losing choices. */
fun <T : Enum<T>> encodePopupButtons(shown: Set<T>, entries: List<T>, defaults: Set<T>): String =
    entries.filter { (it in shown) != (it in defaults) }.joinToString(",") { (if (it in shown) "+" else "-") + it.name }

fun <T : Enum<T>> decodePopupButtons(stored: String?, entries: List<T>, defaults: Set<T>): Set<T> {
    val choices = stored.orEmpty().split(',').toSet()
    return entries.filter { when {
        "+${it.name}" in choices -> true
        "-${it.name}" in choices -> false
        else -> it in defaults
    } }.toSet()
}

enum class TextCase(val label: String) { Lower("lowercase"), Upper("UPPERCASE"), Title("Title Case") }

/** Changes only selected characters; offsets account for letters whose case changes their length. */
fun changeTextCase(text: String, selectionStart: Int, selectionEnd: Int, case: TextCase): FormatEdit? {
    val from = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
    val to = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
    if (from == to) return null
    val selected = text.substring(from, to)
    val replacement = when (case) {
        TextCase.Lower -> selected.lowercase()
        TextCase.Upper -> selected.uppercase()
        TextCase.Title -> buildString {
            var beginning = true
            for (letter in selected) {
                append(if (beginning && letter.isLetter()) letter.titlecase() else letter.lowercase())
                if (letter.isLetterOrDigit()) beginning = false
                else if (letter != '\'' && letter != '\u2019') beginning = true
            }
        }
    }
    return if (replacement == selected) null else FormatEdit(from, to, replacement, from, from + replacement.length)
}
