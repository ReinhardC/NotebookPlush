package com.notebookplush

import com.notebookplush.model.JsonFormat
import com.notebookplush.model.formatJson
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonFormatTest {
    private fun formatted(text: String, indent: Int = 2): String = when (val result = formatJson(text, indent)) {
        is JsonFormat.Formatted -> result.text
        is JsonFormat.Broken -> throw AssertionError("${result.offset}: ${result.problem} in $text")
    }

    private fun broken(text: String): JsonFormat.Broken = formatJson(text, 2) as? JsonFormat.Broken
        ?: throw AssertionError("taken for JSON: $text")

    @Test fun everyItemGetsALineOfItsOwn() {
        assertEquals("""
            {
              "name": "Plush",
              "list": [
                1,
                [
                  true
                ],
                {
                  "a": null
                }
              ],
              "none": {},
              "empty": []
            }
        """.trimIndent(), formatted("""{"name":"Plush","list":[1,[true],{"a" : null}], "none":{ },"empty":[
        ]}"""))
    }

    @Test fun theIndentIsTheTabSize() {
        assertEquals("[\n    [\n        1\n    ]\n]", formatted("[[1]]", 4))
    }

    @Test fun onlyTheSpacingChanges() {
        val text = """ {"b":1.0,"a":-1e5,"a":12345678901234567890,"s":"two  spaces, {\"x\": [1]} \u00e9 \/ 🧸","t":[1E+2,0.10]} """
        val withoutSpacing = { json: String -> Regex(""""(?:[^"\\]|\\.)*"|\S""").findAll(json).joinToString("") { it.value } }
        assertEquals(withoutSpacing(text), withoutSpacing(formatted(text)))
    }

    @Test fun formattingTwiceIsFormattingOnce() {
        val once = formatted("""{"a":[1,2,{"b":[]}],"c":"d"}""")
        assertEquals(once, formatted(once))
    }

    @Test fun aSingleValueIsJsonToo() {
        for (value in listOf("7", "-0.5e-3", "true", "null", "\"text\"")) assertEquals(value, formatted("  $value "))
    }

    @Test fun lineBreaksStayOfTheirKind() {
        assertEquals("[\r\n  1\r\n]\r\n", formatted("[1\r\n]\r\n"))
        assertEquals("[\n  1\n]\n", formatted("[1]\n\n  \n"))
        assertEquals("[\n  1\n]", formatted("[1]  "))
    }

    @Test fun theCaretStaysAtItsCharacter() {
        val text = """{"key":   "some value","list":[10,20]}"""
        for (marked in listOf("key", "some", " value", "10", "20")) {
            val caret = text.indexOf(marked)
            val result = formatJson(text, 2, caret) as JsonFormat.Formatted
            assertTrue(marked, result.text.startsWith(marked, result.caret))
        }
        // Between two items it stays with the one it is behind.
        val behind = formatJson(text, 2, text.indexOf(']')) as JsonFormat.Formatted
        assertTrue(behind.text.substring(0, behind.caret).endsWith("20"))
        // In the spacing before a value, it goes to the value.
        val spaced = formatJson(text, 2, text.indexOf("  \"some")) as JsonFormat.Formatted
        assertTrue(spaced.text.startsWith("\"some", spaced.caret))
        val end = formatJson("[1]  ", 2, 5) as JsonFormat.Formatted
        assertEquals(end.text.length, end.caret)
        assertEquals(0, (formatJson("[1]", 2, 0) as JsonFormat.Formatted).caret)
    }

    @Test fun whatIsWrongIsSaidWhereItIs() {
        fun check(text: String, at: Int, problem: String) {
            val found = broken(text)
            assertEquals("${found.problem} in $text", at, found.offset)
            assertTrue("${found.problem} in $text", problem in found.problem)
        }
        check("""{"a":1 "b":2}""", 7, "comma is missing")
        check("[1 2]", 3, "comma is missing")
        check("[1,]", 2, "nothing after it")
        check("""{"a":1,}""", 6, "nothing after it")
        check("[1,,2]", 3, "value is missing")
        check("""{"a":}""", 5, "value is missing")
        check("""{"a" 1}""", 5, "colon is missing")
        check("""{"a"}""", 4, "colon is missing")
        check("""["a":1]""", 4, "colon does not belong")
        check("{a:1}", 1, "double quotes")
        check("{'a':1}", 1, "double quotes")
        check("['a']", 1, "double quotes")
        check("{,}", 1, "key is missing")
        check("[1}", 2, "should be a ]")
        check("""{"a":1]""", 6, "should be a }")
        check("""{"a":[1,2}""", 9, "should be a ]")
        check("""{"a":[1,2]""", 0, "{ is never closed")
        check("[[1]", 0, "[ is never closed")
        check("""["a, 1]""", 1, "closing quote")
        check("[\"a\n\"]", 1, "closing quote")
        check("[\"a\tb\"]", 3, "written \\t")
        check("""["\x"]""", 2, "no \\x")
        check("""["\u12g4"]""", 2, "four hex")
        check("[01]", 1, "\u201c01\u201d is not")
        check("[1.]", 1, "is not a JSON value")
        check("[True]", 1, "is not a JSON value")
        check("[NaN]", 1, "is not a JSON value")
        check("{} {}", 3, "already ended")
        check("[1] // one", 4, "no comments")
        check("[1, /* two */ 2]", 4, "no comments")
        check(" ", 0, "no JSON")
        check("", 0, "no JSON")
        check("\"abc\\", 0, "closing quote")
    }

    @Test fun nestingWithoutEndIsRefusedInsteadOfFillingTheMemory() {
        val deep = "[".repeat(100_000) + "]".repeat(100_000)
        assertTrue("too deep" in broken(deep).problem)
        assertTrue("too deep" !in (formatJson("[".repeat(400) + "]".repeat(400), 2) as? JsonFormat.Broken)?.problem.orEmpty())
    }

    @Test fun aLargeFileIsQuick() {
        val large = "[" + (1..50_000).joinToString(",") { """{"id":$it,"name":"Item $it","tags":["a","b"]}""" } + "]"
        val start = System.nanoTime()
        val result = formatted(large)
        assertTrue("took ${(System.nanoTime() - start) / 1_000_000} ms", System.nanoTime() - start < 5_000_000_000)
        assertEquals(50_000, JSONArray(result).length())
        assertEquals("Item 7", (JSONArray(result).get(6) as JSONObject).getString("name"))
    }
}
