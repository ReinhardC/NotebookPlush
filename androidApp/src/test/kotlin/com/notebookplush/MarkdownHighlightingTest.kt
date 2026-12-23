package com.notebookplush

import com.notebookplush.model.BaseColorPresets
import com.notebookplush.model.Palette
import io.github.rosemoe.sora.langs.textmate.registry.FileProviderRegistry
import io.github.rosemoe.sora.langs.textmate.registry.GrammarRegistry
import io.github.rosemoe.sora.langs.textmate.registry.model.ThemeModel
import java.io.File
import java.time.Duration
import org.eclipse.tm4e.core.grammar.IGrammar
import org.eclipse.tm4e.core.grammar.IStateStack
import org.eclipse.tm4e.core.internal.grammar.tokenattrs.EncodedTokenAttributes
import org.eclipse.tm4e.core.registry.IGrammarSource
import org.eclipse.tm4e.core.registry.IThemeSource
import org.eclipse.tm4e.core.registry.Registry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The Markdown grammar, run by the engine that runs it in the editor. */
class MarkdownHighlightingTest {
    private val grammar: IGrammar = Registry().addGrammar(IGrammarSource.fromFile(File("src/main/assets/textmate/markdown.tmLanguage.json")))

    /** The parts of [text] that are colored, each with the end of its scope: `bold:**`. */
    private fun colored(text: String): List<String> {
        var state: IStateStack? = null
        return text.lines().flatMap { line ->
            val result = grammar.tokenizeLine("$line\n", state, null)
            state = result.ruleStack
            result.tokens.mapNotNull { token ->
                val part = line.substring(token.startIndex.coerceAtMost(line.length), token.endIndex.coerceAtMost(line.length))
                val scope = token.scopes.last().removeSuffix(".markdown").substringAfterLast('.')
                if (token.scopes.size == 1 || part.isEmpty()) null else "$scope:$part"
            }
        }
    }

    private fun assertColored(text: String, vararg parts: String) = assertEquals(text, parts.toList(), colored(text))

    @Test fun headings() {
        assertColored("# One *two*", "heading:# One *two*")
        assertColored("###### Six", "heading:###### Six")
        assertColored("Title\n===", "heading:===")
        assertColored("#tag and ####### seven")
    }

    @Test fun emphasis() {
        assertColored("a **b** c", "bold:**", "bold:b", "bold:**")
        assertColored("a __b__ c", "bold:__", "bold:b", "bold:__")
        assertColored("*a* b", "italic:*", "italic:a", "italic:*")
        assertColored("_a_ b", "italic:_", "italic:a", "italic:_")
        assertColored("***a***", "bold:***a***")
        assertColored("**a *b* c**", "bold:**", "bold:a ", "italic:*", "italic:b", "italic:*", "bold: c", "bold:**")
        assertColored("~~a~~", "strikethrough:~~a~~")
        for (plain in listOf("2 * 3 * 4", "snake_case_name", "\\*a\\*", "a ** b ** c", "**open", "*open", "a_b_ c", "5 < 6 > 4"))
            assertColored(plain)
    }

    @Test fun codeIsLeftAlone() {
        assertColored("`a *b* c`", "definition:`", "raw:a *b* c", "definition:`")
        assertColored("``a ` b``", "definition:``", "raw:a ` b", "definition:``")
        assertColored("```json\n# a **b**\n```\n# c", "definition:```", "definition:json", "raw:# a **b**", "definition:```", "heading:# c")
        assertColored("~~~~\n~~~\n~~~~\n*a*", "definition:~~~~", "raw:~~~", "definition:~~~~", "italic:*", "italic:a", "italic:*")
        assertColored("- ```\n  a\n  ```\nb", "list:- ", "definition:```", "raw:  a", "definition:```")
        assertColored("```a``` b", "definition:```", "raw:a", "definition:```")
    }

    @Test fun links() {
        assertColored("[a](http://b/c_(d) \"e\") f", "definition:[", "link:a", "definition:](", "link:http://b/c_(d)", "link: \"e\"", "definition:)")
        assertColored("![a][b]", "definition:![", "link:a", "definition:][", "link:b", "definition:]")
        assertColored("[![a](b)](c)", "definition:[", "definition:![", "link:a", "definition:](", "link:b", "definition:)",
            "definition:](", "link:c", "definition:)")
        assertColored("[a]: data:b", "definition:[", "link:a", "definition:]:", "link:data:b")
        assertColored("<https://a.b> <c@d.e>", "link:<https://a.b>", "link:<c@d.e>")
        assertColored("see https://a.b/c_d_e now", "link:https://a.b/c_d_e")
        assertColored("[a] (b) [c")
    }

    @Test fun listsQuotesAndTables() {
        assertColored("- a\n  * b\n12. c", "list:-", "list:*", "list:12.")
        assertColored("- [x] a", "list:-", "list:[x]")
        assertColored("> a **b**", "list:> ", "quote:a ", "bold:**", "bold:b", "bold:**")
        assertColored("> ## a", "list:> ", "heading:## a")
        assertColored("| a |\n| :-- |", "definition:|", "definition:|", "definition:| :-- |")
        assertColored("---", "definition:---")
        assertColored("-a 1.b")
    }

    @Test fun htmlAndCommentsOverMoreThanOneLine() {
        assertColored("<u>a</u>", "tag:<u>", "tag:</u>")
        assertColored("<!-- a\n*b* -->c", "block:<!--", "block: a", "block:*b* ", "block:-->")
    }

    /**
     * A pasted picture is one line, and the editor goes over a line again with every key pressed in it.
     * A rule that goes back over what it has read takes minutes for some of these. The others need well under a second; the limit leaves room for a busy machine.
     */
    @Test fun noLineTakesLong() {
        val length = 150_000
        fun of(part: String) = part.repeat(length / part.length + 1)
        val data = of("iVBORw0KGgo+/AAAx")
        val lines = listOf("![a](data:image/png;base64,$data==)", "![a](data:image/png;base64,$data", "[a]: data:image/png;base64,$data",
            "<img src=\"data:image/png;base64,$data\">", data, of("some words, *more*, `code` and [a link](b) "),
            "- - - " + of("- ") + "a", "|" + of("-|") + "a", "https://" + of("https://")) +
            listOf("*", "**", "_", "__", "`", "~", "[", "![", "](", "<", ">", "|", "#", "\\", "-", "=", " ", "\t", "<!--",
                "a_b *c [d ", "**a ", "*a **b ", "_a ", "__a _b ", "`a ``b ", "[a [b] ", "[a](b ", "[a](b \"c ", "[a]( ", "[a][b", "<a ", "<a@b ", "~~a ",
                "*a`b ", "**a\\", "(_a", "_a_b", "[^a", "1. ", "[ ] ", "https://a ",
                "![a\\](", "[\\", "][@_][\\", "*\\``1.\u00e9<", "`` ` ``` ").map(::of)
        // The first lines also pay for starting up.
        repeat(200) { grammar.tokenizeLine2("Warm **up** with `some` [link](b) and _more_ of ~~it~~ <b>\n", null, null) }
        val limit = Duration.ofSeconds(3)
        val slow = lines.mapNotNull { line ->
            val start = System.nanoTime()
            val stopped = grammar.tokenizeLine2(line + "\n", null, limit).isStoppedEarly
            val took = (System.nanoTime() - start) / 1_000_000
            if (stopped || took > limit.toMillis()) "$took ms: ${line.take(30)}" else null
        }
        assertTrue(slow.joinToString("\n"), slow.isEmpty())
    }

    /** As the app sets it up, from the list of languages on: each kind of text gets its color of the theme. */
    @Test fun theAppsLanguagesAndThemesGoTogether() {
        FileProviderRegistry.getInstance().addFileProvider { path -> File("src/main/assets/$path").takeIf { it.isFile }?.inputStream() }
        val grammars = GrammarRegistry.getInstance()
        grammars.loadGrammars("textmate/languages.json")
        val path = "textmate/plush-light.json"
        val theme = ThemeModel(IThemeSource.fromFile(File("src/main/assets/$path")), "plush-light")
        theme.load()
        grammars.setTheme(theme)
        val markdown = requireNotNull(grammars.findGrammar("text.html.markdown"))
        fun color(line: String): String {
            val last = markdown.tokenizeLine2(line, null, null).tokens.last()
            return theme.theme.getColor(EncodedTokenAttributes.getForeground(last))
        }
        // The editor shows the default in its own text color.
        assertEquals(listOf("#416DA7", "#A35728", "#8357A6", "#61738A", "@DEFAULT"),
            listOf("# a", "**a**", "*a*", "~~a~~", "a").map { color(it).uppercase() })
        assertEquals("#38764A", theme.theme.getColor(EncodedTokenAttributes.getForeground(markdown.tokenizeLine2("`a`", null, null).tokens[3])).uppercase())
        // Without a configuration the editor closes no brackets and indents no lines in Markdown, as before.
        assertEquals(null, grammars.findLanguageConfiguration("text.html.markdown"))
        assertTrue(grammars.findLanguageConfiguration("source.json") != null)
    }

    @Test fun boldItalicAndCodeNeverLookLikeHeadings() {
        for (theme in listOf("light", "dark").map { File("src/main/assets/textmate/plush-$it.json").readText() }) {
            assertFalse("markup.bold" !in theme)
            for ((name, base) in BaseColorPresets) {
                val lines = Palette(base).editorTheme(theme).lines()
                fun color(scope: String) = lines.first { "\"$scope" in it }.substringAfterLast('#').take(6)
                for (kind in listOf("bold", "italic", "raw")) assertNotEquals("$name $kind", color("markup.heading"), color("markup.$kind"))
            }
        }
    }
}
