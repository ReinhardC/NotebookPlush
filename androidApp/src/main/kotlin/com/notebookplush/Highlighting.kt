package com.notebookplush

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import com.notebookplush.model.BaseColor
import com.notebookplush.model.Document
import com.notebookplush.model.Palette
import io.github.rosemoe.sora.langs.textmate.TextMateColorScheme
import io.github.rosemoe.sora.langs.textmate.registry.FileProviderRegistry
import io.github.rosemoe.sora.langs.textmate.registry.GrammarRegistry
import io.github.rosemoe.sora.langs.textmate.registry.ThemeRegistry
import io.github.rosemoe.sora.langs.textmate.registry.model.ThemeModel
import io.github.rosemoe.sora.langs.textmate.registry.provider.AssetsFileResolver
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme
import org.eclipse.tm4e.core.registry.IThemeSource

/** The colors of JSON, Markdown, YAML, XML, and HTML. The grammars and themes live in assets and work entirely offline. */
internal object Highlighting {
    private var initialized = false
    private val files = mutableMapOf<Boolean, String>()
    private val themes = mutableMapOf<Pair<Boolean, BaseColor>, ThemeModel>()

    @Synchronized
    fun initialize(context: Context) {
        if (initialized) return
        FileProviderRegistry.getInstance().addFileProvider(AssetsFileResolver(context.assets))
        for (dark in listOf(false, true)) {
            // One of the two files starts with a byte order mark.
            files[dark] = context.assets.open(path(dark)).bufferedReader().use { it.readText() }.removePrefix("\uFEFF")
        }
        ThemeRegistry.getInstance().setTheme(theme(false, BaseColor.Default))
        GrammarRegistry.getInstance().loadGrammars("textmate/languages.json")
        initialized = true
    }

    /** The scope of the grammar that colors [document], by the ending of its name; null for plain text. */
    fun grammar(document: Document): String? = when {
        document.isJson -> "source.json"
        document.isMarkdown -> "text.html.markdown"
        document.isYaml -> "source.yaml"
        document.isXml -> "text.xml"
        document.isHtml -> "text.html.basic"
        else -> null
    }

    /** Gives [editor] the light or the dark theme in [base]'s colors, unless it has it. */
    fun applyTheme(editor: CodeEditor, dark: Boolean, base: BaseColor) {
        if (editor.tag == dark to base) return
        val registry = ThemeRegistry.getInstance()
        val model = theme(dark, base)
        registry.setTheme(model)
        editor.colorScheme = PlushColors(registry, model, dark, base)
        editor.tag = dark to base
    }

    /**
     * The theme file's colors, with those over them that it does not set. The library makes every editor's
     * colors start over when one of them is given a theme, as each new tab is, so they are put in every time.
     */
    private class PlushColors(registry: ThemeRegistry, model: ThemeModel, private val dark: Boolean, base: BaseColor) :
        TextMateColorScheme(registry, model) {
        /** Null while the library's constructor runs, which already asks for the colors. */
        private val palette: Palette? = Palette(base)

        init {
            applyDefault()
        }

        override fun applyDefault() {
            super.applyDefault()
            val palette = palette ?: return
            val handle = palette.tone(Color(0xFF3D7FE0)).toArgb()
            setColor(EditorColorScheme.SELECTION_HANDLE, handle)
            // The library's is nearly black, which is lost on the dark page.
            setColor(EditorColorScheme.SCROLL_BAR_THUMB_PRESSED, handle)
            // The library averages two colors as whole numbers, which gives the guides a hue of their own.
            val guide = lerp(Color(getColor(EditorColorScheme.WHOLE_BACKGROUND)), Color(getColor(EditorColorScheme.TEXT_NORMAL)), .5f)
            setColor(EditorColorScheme.BLOCK_LINE, guide.copy(alpha = .53f).toArgb())
            setColor(EditorColorScheme.BLOCK_LINE_CURRENT, guide.toArgb())
            // The selection popup is in the app's colors, on dark a little lighter than the page it is over.
            setColor(EditorColorScheme.TEXT_ACTION_WINDOW_BACKGROUND, (if (dark) palette.tone(Color(0xFF2A384B)) else Color(0xFFFFFDF8)).toArgb())
            setColor(EditorColorScheme.TEXT_ACTION_WINDOW_ICON_COLOR, (if (dark) Color(0xFFEDEDED) else palette.tone(Color(0xFF293B52))).toArgb())
        }
    }

    private fun path(dark: Boolean) = if (dark) "textmate/plush-dark.json" else "textmate/plush-light.json"

    private fun theme(dark: Boolean, base: BaseColor): ThemeModel = themes.getOrPut(dark to base) {
        val json = Palette(base).editorTheme(files.getValue(dark))
        val name = "${if (dark) "plush-dark" else "plush-light"}-${base.hue}-${base.saturation}"
        ThemeModel(IThemeSource.fromInputStream(json.byteInputStream(), path(dark), null), name).apply { isDark = dark }
    }
}
