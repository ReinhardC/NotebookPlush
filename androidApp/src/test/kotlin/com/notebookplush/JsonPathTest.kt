package com.notebookplush

import com.notebookplush.model.JsonFormat
import com.notebookplush.model.formatJson
import com.notebookplush.model.jsonPath
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonPathTest {
    /** Checks the path at the `|` in [marked], which is not part of the JSON. */
    private fun assertPath(expected: String?, marked: String) {
        val caret = marked.indexOf('|')
        assertTrue("one caret in $marked", caret >= 0 && caret == marked.lastIndexOf('|'))
        assertEquals(marked, expected, jsonPath(marked.removeRange(caret, caret + 1), caret))
    }

    private val users = """
        {
          "count": 2,
          "users": [
            {
              "name": "Ann",
              "tags": []
            },
            {
              "name": "Bo",
              "address": {
                "city": "Berlin",
                "zip": 10115
              }
            }
          ]
        }
    """.trimIndent()

    /** The path with the caret [offset] characters into the first [place] in [users]. */
    private fun at(place: String, offset: Int = 0): String? {
        assertTrue(place, place in users)
        return jsonPath(users, users.indexOf(place) + offset)
    }

    @Test fun aValueHasThePathOfItsNamesAndPlaces() {
        assertEquals("users[1].address.city", at("Berlin", 3))
        assertEquals("users[1].address.zip", at("10115"))
        assertEquals("users[0].name", at("Ann", 3))
        assertEquals("count", at("2,"))
    }

    @Test fun theNameTheCaretIsInCounts() {
        for (offset in 0..6) assertEquals("users[1].address.city", at("\"city\"", offset))
        assertPath("a.b", """{"a": {|"b": 1}}""")
    }

    @Test fun anywhereOnALineIsAtItsItem() {
        // In the indent, as after the Home key.
        assertEquals("users[1].address.zip", at("    \"zip\""))
        assertEquals("users[1]", at("    {\n      \"name\": \"Bo\""))
        // At the end, as after a tap to the right of the text.
        assertEquals("users[1].address.city", at("\"Berlin\",", 9))
        assertEquals("users[0]", at("},", 2))
        assertEquals("users", at("[\n", 1))
        assertEquals("users[1].address", at("\"address\": {", 12))
    }

    @Test fun aClosingBracketIsAtWhatItCloses() {
        assertEquals("users[0]", at("  },"))
        assertEquals("users[0]", at("},"))
        assertEquals("users[0]", at("},", 1))
        assertEquals("users", at("  ]\n}"))
        assertEquals("users", at("]\n}", 1))
    }

    @Test fun anEmptyLineIsAtWhatItIsIn() {
        assertPath("a", "{\"a\": {\n|\n\"b\": 1}}")
        assertPath("a", "{\"a\": [1,\n|\n2]}")
        assertPath("a", """{"a": [|]}""")
        assertPath("a", """{"a": {|}}""")
    }

    @Test fun itemsOnOneLineAreToldApart() {
        assertPath("[0]", "[|1, 2, 3]")
        assertPath("[0]", "[1|, 2, 3]")
        assertPath("[1]", "[1,| 2, 3]")
        assertPath("[1]", "[1, |2, 3]")
        assertPath("[2]", "[1, 2, 3|]")
        assertPath("b", """{"a": 1,| "b": 2}""")
        assertPath("a", """{"a":| 1, "b": 2}""")
        assertPath("a", """{"a"|: 1, "b": 2}""")
        assertPath("[1][0].a", """[[], [{"a": |null}]]""")
    }

    @Test fun outsideAndAtTheOutermostBracketsIsNoPath() {
        assertPath(null, "|")
        assertPath(null, "tr|ue")
        assertPath(null, """|{"a": 1}""")
        assertPath(null, """{"a": 1}|""")
        assertPath(null, "{\n  \"a\": 1\n|}")
        assertPath(null, "[|]")
        assertEquals(null, jsonPath("[1]", 99))
    }

    @Test fun namesThatCannotFollowADotAreInBrackets() {
        assertPath("""["first name"]""", """{"first name": |1}""")
        assertPath("""a["b.c"].d""", """{"a": {"b.c": {"d": |1}}}""")
        assertPath("""["1st"]["content-type"][""]""", """{"1st": {"content-type": {"": |1}}}""")
        assertPath("""["say \"hi\""]""", """{"say \"hi\"": |1}""")
        assertPath("größe.\$id.first_name2", """{"größe": {"${'$'}id": {"first_name2": |1}}}""")
    }

    @Test fun whatIsInATextIsNotJson() {
        assertPath("b", """{"a": "}, [ \" \\", "b": |1}""")
        assertPath("a", """{"a": "x, \"b\": |1"}""")
    }

    @Test fun aMistakeFurtherDownDoesNotMatter() {
        assertPath("a.b", """{"a": {"b": |1 ] , , "c: {{{""")
        assertPath("a", """{"a": |""")
        assertPath("a", """{"|a""")
    }

    @Test fun aMistakeBeforeTheCaretIsPassedOver() {
        // No comma, a comma too many, a bracket and a quote never closed, a bracket too many.
        assertPath("b", "{\"a\": 1\n\"b\": |2}")
        assertPath("[1]", "[1,, |2]")
        assertPath("b", """{"x": {"a": [1, 2}, "b": |3}""")
        assertPath("b", "{\"a\": \"open,\n\"b\": |2}")
        assertPath("b", """{"a": 1], "b": |2}""")
        assertPath("name", "{name: |1}")
    }

    @Test fun commentsArePassedOver() {
        assertPath("b", "{ // the \"first\", {\n\"a\": 1, /* [ */ \"b\": |2}")
        assertPath("a", "{\n\"a\": 1, // a no|te\n\"b\": 2}")
        assertPath("a", "{\n\"a\": 1,| // a note\n\"b\": 2}")
        assertPath("a", """{"a": "http://x", "b": 1}""".replace("x\"", "x|\""))
    }

    @Test fun windowsLineBreaksAreLineBreaks() {
        assertPath("a", "{\r\n  \"a\": 1,|\r\n  \"b\": 2\r\n}")
        assertPath("b", "{\r\n  \"a\": 1,\r\n|  \"b\": 2\r\n}")
    }

    /** Every value of a file is found again under its path, however the file is set out. */
    @Test fun everyValueIsAtItsPath() {
        val json = """{"n0":"n0","list":["n1",["n2",{"deep er":"n3","x":{"y.z":"n4"}},"n5"],{}],"o":{"p":[[],["n6"]],"q":"n7"}}"""
        val setOut = (formatJson(json, 2) as JsonFormat.Formatted).text
        for (text in listOf(json, setOut)) repeat(8) { number ->
            val path = jsonPath(text, text.lastIndexOf("n$number") + 1)!!
            assertEquals(path, "n$number", valueAt(JSONObject(text), path))
        }
    }

    private fun valueAt(root: Any, path: String): Any =
        Regex("""\["([^"]*)"]|\[(\d+)]|([^.\[]+)""").findAll(path).fold(root) { value, step ->
            val (quoted, place, plain) = step.destructured
            if (place.isNotEmpty()) (value as JSONArray).get(place.toInt()) else (value as JSONObject).get(quoted.ifEmpty { plain })
        }

    @Test fun noCaretBreaksIt() {
        val samples = listOf(users, "{\"a\\", "\"", "{\"a\": \"\\\n", "]}],:{", "[/", "[/*", "{//", "[{[{\"", "{[1, {:,\"a\" 2")
        for (text in samples) for (caret in -1..text.length + 1) jsonPath(text, caret)
    }

    @Test fun aLongFileIsRead() {
        val text = List(200_000) { """{"id": $it, "name": "user $it"}""" }.joinToString(",\n", "[", "]")
        assertEquals("[199999].name", jsonPath(text, text.lastIndexOf("user")))
    }
}
