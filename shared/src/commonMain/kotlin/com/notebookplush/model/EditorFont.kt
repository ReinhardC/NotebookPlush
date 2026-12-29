package com.notebookplush.model

/**
 * The fonts the text can be shown in, as Settings lists them. Each but [Device] comes with the app and
 * has every box-drawing character, such as ─ and │, as wide as a letter, so drawings made of them line up.
 */
enum class EditorFont(val label: String) {
    JetBrainsMono("JetBrains Mono"),
    CascadiaCode("Cascadia Code"),
    DejaVuSansMono("DejaVu Sans Mono"),
    FiraCode("Fira Code"),
    Hack("Hack"),
    IbmPlexMono("IBM Plex Mono"),
    Inconsolata("Inconsolata"),
    SourceCodePro("Source Code Pro"),
    /** The device's own. It may lack characters, and another font's are not as wide. */
    Device("Device font"),
}

/** The font stored as [name], or the default where there is none, or one that this version does not have. */
fun usableEditorFont(name: String?): EditorFont =
    EditorFont.entries.firstOrNull { it.name == name } ?: SettingDefaults.Font

/** Keeps the letters as typed: several of the fonts would draw `!=` or `->` as one sign. */
const val NoLigatures = "'liga' 0, 'calt' 0"
