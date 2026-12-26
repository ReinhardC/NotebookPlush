package com.notebookplush

import com.notebookplush.model.*
import org.junit.Assert.*
import org.junit.Test

class SelectionPopupTest {
    @Test fun defaultsAndExplicitEmptyChoicesSurviveStorage() {
        val entries = SelectionPopupButton.entries
        val defaults = SettingDefaults.SelectionPopupButtons
        assertEquals(setOf(SelectionPopupButton.SelectAll, SelectionPopupButton.Cut, SelectionPopupButton.Copy, SelectionPopupButton.Paste), defaults)
        assertEquals(defaults, decodePopupButtons(null, entries, defaults))
        for (chosen in listOf(emptySet(), defaults, entries.toSet(), setOf(SelectionPopupButton.MoveUp))) {
            assertEquals(chosen, decodePopupButtons(encodePopupButtons(chosen, entries, defaults), entries, defaults))
        }
        assertEquals(defaults + SelectionPopupButton.CopyJsonPath,
            decodePopupButtons("+FutureButton,+CopyJsonPath", entries, defaults))
        val markdown = MarkdownFormat.entries
        for (chosen in listOf(emptySet(), SettingDefaults.MarkdownPopupButtons, markdown.toSet())) {
            assertEquals(chosen, decodePopupButtons(encodePopupButtons(chosen, markdown, SettingDefaults.MarkdownPopupButtons),
                markdown, SettingDefaults.MarkdownPopupButtons))
        }
    }

    @Test fun wholeLinesHandlesReversedSelectionsAndFinalNewlines() {
        assertEquals(0 to 4, selectWholeLines("one\ntwo", 1, 2))
        assertEquals(0 to 4, selectWholeLines("one\ntwo", 4, 1))
        assertEquals(0 to 5, selectWholeLines("one\r\ntwo", 1, 5))
        assertEquals(4 to 7, selectWholeLines("one\ntwo", 5, 6))
        assertEquals(4 to 4, selectWholeLines("one\n", 4, 4))
        assertEquals(0 to 0, selectWholeLines("", 0, 0))
    }

    @Test fun caseConversionKeepsUnicodeAndSelectsTheReplacement() {
        val upper = changeTextCase("a straße z", 2, 8, TextCase.Upper)!!
        assertEquals("a STRASSE z", "a straße z".replaceRange(upper.start, upper.end, upper.replacement))
        assertEquals(2, upper.selectionStart)
        assertEquals(9, upper.selectionEnd)
        assertEquals("Don't Stop\nÉlan", changeTextCase("DON'T STOP\nÉLAN", 0, 15, TextCase.Title)!!.replacement)
        assertEquals("äbc", changeTextCase("ÄBC", 3, 0, TextCase.Lower)!!.replacement)
        assertNull(changeTextCase("abc", 1, 1, TextCase.Upper))
    }
}
