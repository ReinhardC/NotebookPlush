package com.notebookplush

import com.notebookplush.model.Document
import com.notebookplush.model.NewFile
import com.notebookplush.model.SettingDefaults
import com.notebookplush.model.Workspace
import com.notebookplush.model.opacityLabel
import com.notebookplush.model.resetAll
import com.notebookplush.model.resetTo
import com.notebookplush.model.tabSizeLabel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingResetTest {
    @Test fun aSwitchResetSaysItsDefaultAsTheSwitchDoesAndPutsItBack() {
        var set: Boolean? = null
        val reset = resetTo(value = false, default = true) { set = it }
        assertEquals("On", reset.defaultLabel)
        assertFalse(reset.atDefault)
        reset.onReset()
        assertEquals(true, set)
        assertTrue(resetTo(value = false, default = false) {}.atDefault)
        assertEquals("Off", resetTo(value = true, default = false) {}.defaultLabel)
    }

    @Test fun aValueResetIsNamedInTheRowsOwnWords() {
        var size = 4
        val tabs = resetTo(size, SettingDefaults.TabSize, tabSizeLabel(SettingDefaults.TabSize)) { size = it }
        assertEquals("2 spaces", tabs.defaultLabel)
        assertEquals("1 space", tabSizeLabel(1))
        tabs.onReset()
        assertEquals(2, size)
        assertEquals("70%", opacityLabel(SettingDefaults.BarOpacity))
        assertTrue(resetTo(SettingDefaults.BarOpacity, SettingDefaults.BarOpacity, "70%") {}.atDefault)
        assertFalse(resetTo(.71f, SettingDefaults.BarOpacity, "70%") {}.atDefault)
    }

    @Test fun aGroupResetPutsBackOnlyWhatWasChangedAndRestsOnceNothingIs() {
        val put = mutableListOf<String>()
        val changed = resetTo(value = true, default = false) { put += "wrap" }
        val untouched = resetTo(value = true, default = true) { put += "guides" }
        val size = resetTo(8, 2, "2 spaces") { put += "tabs" }
        val group = resetAll(listOf(changed, untouched, size))
        assertFalse(group.atDefault)
        group.onReset()
        assertEquals(listOf("wrap", "tabs"), put)
        assertTrue(resetAll(listOf(untouched, resetTo(2, 2, "2 spaces") {})).atDefault)
        assertTrue(resetAll(emptyList()).atDefault)
    }

    @Test fun aNewTabIsPlainTextUnlessAnotherKindIsChosen() {
        assertEquals("untitled.txt", Document(1).name)
        assertEquals("untitled.txt", NewFile.Text.fileName)
        assertTrue(Document(2, NewFile.Markdown.fileName).isMarkdown)
        assertTrue(NewFile.Json.fileName.endsWith(".json"))
        // The long-press menu lists them as asked for: JSON, Markdown, text.
        assertEquals(listOf(NewFile.Json, NewFile.Markdown, NewFile.Text), NewFile.entries.toList())
        // Closing the last tab leaves a fresh one of the same kind a tap on + makes.
        assertEquals("untitled.txt", Workspace(listOf(Document(4, "a.json"))).close(4).active.name)
    }
}
