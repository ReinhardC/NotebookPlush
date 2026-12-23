package com.notebookplush

import com.notebookplush.model.Document
import java.io.File
import java.time.Duration
import org.eclipse.tm4e.core.grammar.IGrammar
import org.eclipse.tm4e.core.grammar.IStateStack
import org.eclipse.tm4e.core.internal.grammar.tokenattrs.EncodedTokenAttributes
import org.eclipse.tm4e.core.registry.IGrammarSource
import org.eclipse.tm4e.core.registry.IThemeSource
import org.eclipse.tm4e.core.registry.Registry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The YAML, XML, and HTML grammars, run by the engine that runs them in the editor and in the colors of the light theme. */
class DataHighlightingTest {
    private val registry = Registry().apply { setTheme(IThemeSource.fromFile(File("src/main/assets/textmate/plush-light.json"))) }
    private fun load(name: String): IGrammar = registry.addGrammar(IGrammarSource.fromFile(File("src/main/assets/textmate/$name.tmLanguage.json")))
    private val yaml = load("yaml")
    private val xml = load("xml")
    private val html = load("html")
    private val kinds = mapOf("#416DA7" to "key", "#38764A" to "text", "#A35728" to "number", "#8357A6" to "word", "#61738A" to "gray")

    /** The parts of [text] that have a color, each after what the color stands for: `key:name`. */
    private fun colored(grammar: IGrammar, text: String): List<String> {
        var state: IStateStack? = null
        return text.lines().flatMap { line ->
            val result = grammar.tokenizeLine2("$line\n", state, null)
            state = result.ruleStack
            val tokens = result.tokens.toList().chunked(2)
            val parts = mutableListOf<Pair<String?, String>>()
            tokens.forEachIndexed { index, (start, attributes) ->
                val end = tokens.getOrNull(index + 1)?.first() ?: line.length
                val part = line.substring(start.coerceAtMost(line.length), end.coerceAtMost(line.length))
                val kind = kinds[registry.colorMap[EncodedTokenAttributes.getForeground(attributes)].uppercase()]
                // Neighbors in one color look like one part.
                if (parts.lastOrNull()?.first == kind && parts.isNotEmpty()) parts += kind to parts.removeAt(parts.lastIndex).second + part
                else parts += kind to part
            }
            parts.filter { it.first != null && it.second.isNotBlank() }.map { "${it.first}:${it.second.trim()}" }
        }
    }

    private fun assertYaml(text: String, vararg parts: String) = assertEquals(text, parts.toList(), colored(yaml, text))
    private fun assertHtml(text: String, vararg parts: String) = assertEquals(text, parts.toList(), colored(html, text))
    private fun assertXml(text: String, vararg parts: String) = assertEquals(text, parts.toList(), colored(xml, text))

    @Test fun yamlKeysAndValues() {
        assertYaml("a: b c", "key:a", "gray::", "text:b c")
        assertYaml("first name: Tom # who", "key:first name", "gray::", "text:Tom", "gray:# who")
        assertYaml("- a: 1\n  b: true", "gray:-", "key:a", "gray::", "number:1", "key:b", "gray::", "word:true")
        assertYaml("- - x\n-\n- 2.5e3", "gray:- -", "text:x", "gray:-", "gray:-", "number:2.5e3")
        assertYaml("\"a: b\": 'it''s'", "key:\"a: b\"", "gray::", "gray:'", "text:it''s", "gray:'")
        assertYaml("a: \"b \\\" c\" # d", "key:a", "gray::", "gray:\"", "text:b \\\" c", "gray:\"", "gray:# d")
        assertYaml("url: http://a.b/c#d", "key:url", "gray::", "text:http://a.b/c#d")
        assertYaml("a: 12 apples\nb: 1.2.3\nc: ~", "key:a", "gray::", "text:12 apples", "key:b", "gray::", "text:1.2.3", "key:c", "gray::", "word:~")
        assertYaml("date: 2026-12-23\nnone:", "key:date", "gray::", "text:2026-12-23", "key:none", "gray::")
        assertYaml("%YAML 1.2\n---\n# a: b\n...", "gray:%YAML 1.2", "gray:---", "gray:# a: b", "gray:...")
        assertYaml("a: &x b\n<<: *x", "key:a", "gray::", "word:&x", "text:b", "key:<<", "gray::", "word:*x")
    }

    @Test fun yamlInBrackets() {
        assertYaml("a: [b c, 2, no]", "key:a", "gray::", "gray:[", "text:b c", "gray:,", "number:2", "gray:,", "word:no", "gray:]")
        assertYaml("{a: 1, \"b\":[c]}", "gray:{", "key:a", "gray::", "number:1", "gray:,", "key:\"b\"", "gray::[", "text:c", "gray:]}")
        assertYaml("a: [\n  b, # c\n  d]\ne: f", "key:a", "gray::", "gray:[", "text:b", "gray:,", "gray:# c", "text:d", "gray:]",
            "key:e", "gray::", "text:f")
    }

    @Test fun yamlTextOverSeveralLines() {
        assertYaml("a: |\n  b: c\n\n  # d\ne: f", "key:a", "gray::", "gray:|", "text:b: c", "text:# d", "key:e", "gray::", "text:f")
        assertYaml("- a: >-\n    b: c\n  d: e", "gray:-", "key:a", "gray::", "gray:>-", "text:b: c", "key:d", "gray::", "text:e")
        assertYaml("- |\n  a: b\n- c", "gray:-", "gray:|", "text:a: b", "gray:-", "text:c")
        assertYaml("  a: | # b\n    c\n  d: 1", "key:a", "gray::", "gray:|", "gray:# b", "text:c", "key:d", "gray::", "number:1")
    }

    @Test fun xmlTags() {
        assertXml("<a>b</a>", "gray:<", "key:a", "gray:>", "gray:</", "key:a", "gray:>")
        assertXml("<n:a b=\"c &lt; d\" e='f'/>", "gray:<", "key:n:a", "word:b", "gray:=\"", "text:c", "number:&lt;", "text:d", "gray:\"",
            "word:e", "gray:='", "text:f", "gray:'/>")
        assertXml("<a\n  b=\"c\nd\">", "gray:<", "key:a", "word:b", "gray:=\"", "text:c", "text:d", "gray:\">")
        assertXml("a &amp; b & c 1 < 2 &#38;", "number:&amp;", "number:&#38;")
    }

    @Test fun whatIsNotClosedEndsAtTheNextTag() {
        assertXml("<a b=\"c\n<d>", "gray:<", "key:a", "word:b", "gray:=\"", "text:c", "gray:<", "key:d", "gray:>")
        assertXml("<a <b>", "gray:<", "key:a", "gray:<", "key:b", "gray:>")
    }

    @Test fun xmlCommentsAndDeclarations() {
        assertXml("<?xml version=\"1.0\"?>", "gray:<?", "key:xml", "word:version", "gray:=\"", "text:1.0", "gray:\"?>")
        assertXml("<!-- <a>\nb -->c", "gray:<!-- <a>", "gray:b -->")
        assertXml("<![CDATA[<a>\nb]]>c", "gray:<![CDATA[", "text:<a>", "text:b", "gray:]]>")
        assertXml("<!DOCTYPE a [\n<!ENTITY b \"c>\">\n]>\n<d/>", "gray:<!DOCTYPE", "gray:<!ENTITY", "gray:\"", "text:c>", "gray:\">", "gray:>",
            "gray:<", "key:d", "gray:/>")
    }

    @Test fun htmlTags() {
        assertHtml("<!DOCTYPE html>\n<p class=\"a\">b&nbsp;c<br></p>", "gray:<!DOCTYPE html>", "gray:<", "key:p", "word:class", "gray:=\"", "text:a",
            "gray:\">", "number:&nbsp;", "gray:<", "key:br", "gray:></", "key:p", "gray:>")
        assertHtml("<td width=50 nowrap>1 < 2", "gray:<", "key:td", "word:width", "gray:=", "text:50", "word:nowrap", "gray:>")
        assertHtml("<a b=\"c<d\">", "gray:<", "key:a", "word:b", "gray:=\"", "text:c<d", "gray:\">")
        assertHtml("<a b=\"c\n<d>", "gray:<", "key:a", "word:b", "gray:=\"", "text:c", "gray:<", "key:d", "gray:>")
        assertHtml("<!-- <a>\n-->b", "gray:<!-- <a>", "gray:-->")
    }

    @Test fun scriptsAndStylesStayPlain() {
        assertHtml("<script src=\"a\">\nif (a<b && c>\"d\") e = '<p>'\n</script><b>", "gray:<", "key:script", "word:src", "gray:=\"", "text:a", "gray:\">",
            "gray:</", "key:script", "gray:><", "key:b", "gray:>")
        assertHtml("<STYLE>a > b { c: \"d\" }</STYLE><i>", "gray:<", "key:STYLE", "gray:>", "gray:</", "key:STYLE", "gray:><", "key:i", "gray:>")
        assertHtml("<script\n async>a<b</script>", "gray:<", "key:script", "word:async", "gray:>", "gray:</", "key:script", "gray:>")
        assertHtml("<scripts>&lt;", "gray:<", "key:scripts", "gray:>", "number:&lt;")
    }

    @Test fun theNameDecides() {
        for ((name, scope) in listOf("a.yaml" to "source.yaml", "A.YML" to "source.yaml", "a.xml" to "text.xml", "a.SVG" to "text.xml",
            "a.json" to "source.json", "a.md" to "text.html.markdown", "a.html" to "text.html.basic",
            "a.HTM" to "text.html.basic", "a.txt" to null, "a.csv" to null, "yaml" to null))
            assertEquals(name, scope, Highlighting.grammar(Document(1, name)))
    }

    /** A file without line breaks is one line, which the editor goes over again with every key pressed in it. */
    @Test fun noLineTakesLong() {
        val length = 150_000
        fun of(part: String) = part.repeat(length / part.length + 1)
        val limit = Duration.ofSeconds(3)
        val lines = mapOf(
            yaml to listOf("a", "1", "a ", "1 ", "- ", "-", ": ", ":", "a:", "a: ", "a: b ", "#", " #", " ", "\t", "\"", "\\\"", "\"\\", "'", "''", "' ",
                "\"a ", "&a ", "*", "! ", "| ", "a, ", "true ", "~ ", "1_", ".", "{a: 1}, ", "[a], ", "[]", "[a] ", "{", "\"a\" ", "'a' b ", "&a b ", "a # ", "\u00e9 ").flatMap { listOf(of(it), "a: " + of(it), "[" + of(it), "a: \"" + of(it)) },
            xml to listOf("a", " ", "<", ">", "</", "<a", "<a ", "<a>", "<a b=\"c\">d</a>", "<a b=\"", "\"", "'", "=", "&", "&a", "&amp;", "&#", "<!", "<!A",
                "<!A ", "<!--", "--", "<![CDATA[", "]]", "<?", "<?a ", "?", "/", "a=\"b\" ", "a ", "M1,2 ").flatMap { listOf(of(it), "<a " + of(it), "<a b=\"" + of(it), "<!A " + of(it)) },
            html to listOf("a", " ", "<", ">", "</", "<a", "<a ", "<a>", "<a b=\"c\">d</a>", "<a b=\"", "\"", "'", "=", "= ", "=a", "=a ", "&", "&a", "&amp;", "<!", "<!A",
                "<!--", "/", "a=\"b\" ", "a ", "<script", "<script ", "<script>", "</script", "<script></script>", "a<b ")
                .flatMap { listOf(of(it), "<a " + of(it), "<a b=\"" + of(it), "<script>" + of(it), "<script " + of(it)) },
        )
        for (grammar in lines.keys) repeat(200) { grammar.tokenizeLine2("- a: [b, \"c\", 1] <a b=\"c\">&amp;</a> # d\n", null, null) }
        val times = lines.flatMap { (grammar, texts) ->
            texts.map { line ->
                val start = System.nanoTime()
                val stopped = grammar.tokenizeLine2(line + "\n", null, limit).isStoppedEarly
                Triple((System.nanoTime() - start) / 1_000_000, stopped, "${grammar.scopeName}: ${line.take(30)}")
            }
        }
        println("Slowest: " + times.sortedByDescending { it.first }.take(12).joinToString("\n") { "${it.first} ms ${it.third}" })
        val slow = times.filter { it.second || it.first > limit.toMillis() }
        assertTrue(slow.joinToString("\n") { "${it.first} ms: ${it.third}" }, slow.isEmpty())
    }
}
