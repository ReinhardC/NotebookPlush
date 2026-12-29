package com.notebookplush.ui

import android.content.Context
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import com.notebookplush.R
import com.notebookplush.model.EditorFont

/** The fonts of the setting, each read from the app when it is first shown. */
internal class EditorTypefaces(private val context: Context) {
    private val read = mutableMapOf<EditorFont, Typeface>()

    operator fun get(font: EditorFont): Typeface = read.getOrPut(font) {
        val file = when (font) {
            EditorFont.JetBrainsMono -> R.font.jetbrains_mono
            EditorFont.CascadiaCode -> R.font.cascadia_code
            EditorFont.DejaVuSansMono -> R.font.dejavu_sans_mono
            EditorFont.FiraCode -> R.font.fira_code
            EditorFont.Hack -> R.font.hack
            EditorFont.IbmPlexMono -> R.font.ibm_plex_mono
            EditorFont.Inconsolata -> R.font.inconsolata
            EditorFont.SourceCodePro -> R.font.source_code_pro
            EditorFont.Device -> return@getOrPut Typeface.MONOSPACE
        }
        // A device that cannot read one still shows the text.
        runCatching { ResourcesCompat.getFont(context, file) }.getOrNull() ?: Typeface.MONOSPACE
    }
}
