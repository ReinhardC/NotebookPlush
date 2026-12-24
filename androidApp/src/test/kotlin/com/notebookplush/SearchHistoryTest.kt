package com.notebookplush

import org.junit.Assert.assertEquals
import org.junit.Test

class SearchHistoryTest {
    @Test fun recordingMovesAValueToTheFrontWithoutCaseDuplicates() {
        val history = SearchHistory.record(listOf("id", "name", "Value"), "value")
        assertEquals(listOf("value", "id", "name"), history)
    }

    @Test fun blankValuesAreNotRecordedButSurroundingSpacesAreKept() {
        assertEquals(listOf("a"), SearchHistory.record(listOf("a"), "  "))
        assertEquals(listOf(" key ", "a"), SearchHistory.record(listOf("a"), " key "))
    }

    @Test fun historyIsCappedNewestFirst() {
        val full = (1..SearchHistory.Limit).map { "v$it" }
        val history = SearchHistory.record(full, "new")
        assertEquals(SearchHistory.Limit, history.size)
        assertEquals("new", history.first())
        assertEquals("v${SearchHistory.Limit - 1}", history.last())
    }

    @Test fun regularExpressionsInAnotherCaseAreOthers() {
        val history = SearchHistory.record(listOf("\\d+", "id"), "\\D+")
        assertEquals(listOf("\\D+", "\\d+", "id"), history)
        assertEquals(listOf("\\d+", "id"), SearchHistory.remove(history, "\\D+"))
        assertEquals(history, SearchHistory.decode(SearchHistory.encode(history)))
    }

    @Test fun removalIgnoresCase() {
        assertEquals(listOf("b"), SearchHistory.remove(listOf("A", "b"), "a"))
    }

    @Test fun roundTripsAndSurvivesDamagedPreferences() {
        val history = listOf("\"quoted\"", "tab\there", "ünïcode")
        assertEquals(history, SearchHistory.decode(SearchHistory.encode(history)))
        assertEquals(emptyList<String>(), SearchHistory.decode("not json"))
        assertEquals(emptyList<String>(), SearchHistory.decode(null))
    }
}
