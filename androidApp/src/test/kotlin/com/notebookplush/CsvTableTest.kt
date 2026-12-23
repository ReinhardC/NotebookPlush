package com.notebookplush

import com.notebookplush.model.CsvTable
import com.notebookplush.model.Document
import com.notebookplush.model.MostColumns
import com.notebookplush.model.SourceBlock
import com.notebookplush.model.findSeparator
import com.notebookplush.model.isNumber
import com.notebookplush.model.readTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvTableTest {
    private fun table(text: String, name: String = "a.csv") = readTable(text, name)
    private fun CsvTable.all() = rows.indices.map { cells(it) }
    private fun assertRows(text: String, vararg rows: List<String>) = assertEquals(text, rows.toList(), table(text).all())

    @Test fun cellsAndRows() {
        assertRows("a,b\n1,2\n", listOf("a", "b"), listOf("1", "2"))
        assertRows("a,b\r\n1,2\r\n\r\n3,4", listOf("a", "b"), listOf("1", "2"), listOf("3", "4"))
        assertRows("a,b\r1,2", listOf("a", "b"), listOf("1", "2"))
        assertRows("a,b,\n,,x", listOf("a", "b", ""), listOf("", "", "x"))
        assertRows("one\ntwo", listOf("one"), listOf("two"))
        assertEquals(0, table("").columns)
        assertEquals(0, table("\n\r\n").columns)
    }

    @Test fun quotes() {
        assertRows("a,b\n\"x, y\",\"say \"\"hi\"\"\"", listOf("a", "b"), listOf("x, y", "say \"hi\""))
        assertRows("a,b\n\"x\ny\",2\n3,4", listOf("a", "b"), listOf("x\ny", "2"), listOf("3", "4"))
        assertRows("a,b\n\"\",\"\"\"\"", listOf("a", "b"), listOf("", "\""))
        assertRows("a,b\n5\" pipe,x \"y\" z", listOf("a", "b"), listOf("5\" pipe", "x \"y\" z"))
        assertRows("a, \"b, c\"\n1, 2", listOf("a", "b, c"), listOf("1", "2"))
        assertRows("a,b\n\"x\"y,2", listOf("a", "b"), listOf("xy", "2"))
    }

    @Test fun aQuoteThatIsNeverClosedTakesNoOtherRow() {
        assertRows("a,b\n\"x,1\ny,2", listOf("a", "b"), listOf("\"x", "1"), listOf("y", "2"))
        assertRows("a,\"", listOf("a", "\""))
    }

    @Test fun theSeparatorIsFound() {
        assertEquals(';', findSeparator("name;preis\nA;1,5\nB;2,5"))
        assertEquals(';', findSeparator("1,5;2,5\n3,5;4,5"))
        assertEquals(',', findSeparator("a,b\n\"x;y\",2"))
        assertEquals('\t', findSeparator("a\tb, c\n1\t2, 3"))
        assertEquals(',', findSeparator("a,b,c\nx;y,1,2"))
        assertEquals(',', findSeparator("word"))
        assertEquals('\t', table("a,b\tc", "A.TSV").separator)
        val named = table("sep=;\r\na,b;c\n1;2")
        assertEquals(listOf(listOf("a,b", "c"), listOf("1", "2")), named.all())
    }

    @Test fun rowsOfDifferentLengths() {
        val table = table("a,b\n1\n1,2,3")
        assertEquals(3, table.columns)
        assertEquals(listOf("1"), table.cells(1))
        assertEquals(3, table.longest.size)
        val wide = table("x,".repeat(1000) + "\n1,2")
        assertEquals(listOf(MostColumns, MostColumns, 2), listOf(wide.columns, wide.cells(0).size, wide.cells(1).size))
    }

    @Test fun numbersAreTold() {
        for (number in listOf("0", "-3", "+4", "1.5", "1,5", "1,234.50", "1.234.567,8", "1 234", "1'234.5", "12 %", "€5", "3,50 €", "2.5e-3")) assertTrue(number, isNumber(number))
        for (text in listOf("", "-", "24.12.2026", "2026-12-24", "1.2.3", "12a", "a", "10:30", "1,2,3", "+49 171 1234567")) assertFalse(text, isNumber(text))
        assertEquals(listOf(false, true, false, false), table("name;x;date;none\nA;1,5;1.2.2026;\nB;;2.2.2026;\nC;-2;3.2.2026;").numeric)
        // The header is a name, and one word is enough to make a column text.
        assertEquals(listOf(false), table("2025\n1\nx\n2").numeric)
    }

    @Test fun theLongestOfAColumnAreKept() {
        assertEquals(setOf("ffff", "ddd", "eee"), table("a\nb\nddd\neee\nffff\nc").longest[0].toSet())
    }

    @Test fun rowsKnowTheirLines() {
        assertEquals(listOf(SourceBlock(0, 1, 3), SourceBlock(1, 4, 5)), table("a,b\n\"x\ny\",1\n\nz,2\n").blocks())
    }

    @Test fun theNameDecides() {
        for (name in listOf("a.csv", "A.TSV")) assertTrue(name, Document(1, name).isTable && Document(1, name).hasPreview)
        assertTrue(Document(1, "a.md").hasPreview && !Document(1, "a.md").isTable)
        for (name in listOf("a.txt", "csv", "a.csv.txt")) assertFalse(name, Document(1, name).hasPreview)
    }

    @Test fun aLongFileIsReadQuickly() {
        val texts = mapOf("rows" to "Name;1,5;\"x \"\"y\"\" z\";2026-12-24;some words\n".repeat(100_000), "quotes" to "\"".repeat(1_000_001),
            "open quotes" to "a,\"b\n\"\"".repeat(200_000) , "separators" to ",".repeat(1_000_000), "one cell" to "x".repeat(4_000_000), "empty lines" to "\n".repeat(2_000_000),
            "spaces" to " ".repeat(2_000_000))
        for ((what, text) in texts) {
            val start = System.nanoTime()
            val table = table(text)
            table.blocks()
            val took = (System.nanoTime() - start) / 1_000_000
            println("$what: $took ms, ${table.rows.size} rows, ${table.columns} columns")
            assertTrue("$what: $took ms", took < 3000)
        }
    }
}
