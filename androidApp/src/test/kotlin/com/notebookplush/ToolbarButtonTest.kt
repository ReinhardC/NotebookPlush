package com.notebookplush

import com.notebookplush.model.SettingDefaults
import com.notebookplush.model.ToolbarButton
import com.notebookplush.model.ToolbarButton.*
import com.notebookplush.model.decodeToolbarButtons
import com.notebookplush.model.encodeToolbarButtons
import com.notebookplush.model.fittingButtons
import com.notebookplush.model.lineNumber
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ToolbarButtonTest {
    @Test fun theButtonsStandInTheOrderAskedForWithTheRareOnesGreyed() {
        assertEquals(listOf(Open, Save, Undo, Redo, Search, MarkdownView, WordWrap, IndentGuides, Whitespace, GoToLine, Encoding, Settings),
            ToolbarButton.entries.toList())
        assertEquals(setOf(Open, Save, Undo, Search, MarkdownView), SettingDefaults.ToolbarButtons)
    }

    @Test fun anyChoiceIsStoredAndReadBack() {
        listOf(SettingDefaults.ToolbarButtons, emptySet(), ToolbarButton.entries.toSet(), setOf(Redo, GoToLine)).forEach {
            assertEquals(it, decodeToolbarButtons(encodeToolbarButtons(it)))
        }
        // Only what differs from the defaults is kept, and a name this version does not know is passed over.
        assertEquals("", encodeToolbarButtons(SettingDefaults.ToolbarButtons))
        assertEquals("-Open,+Redo", encodeToolbarButtons(SettingDefaults.ToolbarButtons - Open + Redo))
        assertEquals(SettingDefaults.ToolbarButtons - Open, decodeToolbarButtons("-Open,+Teleport"))
    }

    @Test fun aChoiceFromTheFirstVersionKeepsItsMeaning() {
        // There, text encoding and settings were in the bar by default, and a name meant the other way round.
        assertEquals(setOf(Open, Save, Undo, Search, MarkdownView), decodeToolbarButtons("Encoding,Settings"))
        assertEquals(setOf(Save, Undo, Redo, Search, MarkdownView, GoToLine), decodeToolbarButtons("Open,Redo,GoToLine"))
    }

    @Test fun theMarkdownViewStaysInTheBarUntilItIsGreyed() {
        // A choice stored before it could be chosen does not name it.
        assertEquals(setOf(Save, Undo, Redo, Search, MarkdownView), decodeToolbarButtons("-Open,+Redo"))
        assertEquals("-MarkdownView", encodeToolbarButtons(SettingDefaults.ToolbarButtons - MarkdownView))
        assertEquals(SettingDefaults.ToolbarButtons - MarkdownView, decodeToolbarButtons("-MarkdownView"))
    }

    @Test fun theEarlierRedoSettingCountsUntilAChoiceIsMade() {
        assertEquals(SettingDefaults.ToolbarButtons, decodeToolbarButtons(null))
        assertEquals(SettingDefaults.ToolbarButtons + Redo, decodeToolbarButtons(null, showRedo = true))
        assertEquals(SettingDefaults.ToolbarButtons, decodeToolbarButtons("", showRedo = true))
    }

    @Test fun aNarrowBarKeepsTheButtonsThatAreNeededMost() {
        val chosen = setOf(Open, Save, Undo, Search, Encoding, Settings)
        assertEquals(chosen, fittingButtons(chosen, 6))
        assertEquals(chosen, fittingButtons(chosen, 20))
        assertEquals(chosen - Encoding, fittingButtons(chosen, 5))
        assertEquals(setOf(Undo, Search, MarkdownView), fittingButtons(ToolbarButton.entries.toSet(), 3))
        assertEquals(emptySet<ToolbarButton>(), fittingButtons(chosen, -1))
        // Open search always keeps the button that closes it.
        assertEquals(setOf(Search), fittingButtons(setOf(Search, GoToLine, Encoding, Settings), 1))
    }

    @Test fun aLineIsFoundByItsNumberAndOnePastTheEndIsTheLast() {
        assertEquals(12, lineNumber(" 12 ", 40))
        assertEquals(40, lineNumber("41", 40))
        assertEquals(40, lineNumber("99999999999999", 40))
        assertEquals(1, lineNumber("0", 40))
        listOf("", "  ", "-3", "1.5", "two").forEach { assertNull(it, lineNumber(it, 40)) }
    }
}
