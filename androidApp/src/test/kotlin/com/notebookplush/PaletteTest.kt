package com.notebookplush

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.notebookplush.model.BaseColor
import com.notebookplush.model.BaseColorPresets
import com.notebookplush.model.Palette
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class PaletteTest {
    private val themes = listOf("light", "dark").map { File("src/main/assets/textmate/plush-$it.json").readText() }

    @Test fun theDefaultChangesNothing() {
        val palette = Palette(BaseColor.Default)
        for (theme in themes) assertEquals(theme.lines(), palette.editorTheme(theme).lines())
        assertEquals(null, palette.pictureMatrix)
    }

    @Test fun everyColorKeepsItsLuminance() {
        val picked = listOf(0xFF416DA7, 0xFFA8C8FF, 0xFF161D29, 0xFF202B3A, 0xFFEAF0F8, 0xFF293B52).map { Color(it) }
        for ((name, base) in BaseColorPresets) for (color in picked)
            assertEquals(name, color.luminance(), Palette(base).tone(color).luminance(), .012f)
    }

    @Test fun thePageStaysCream() {
        val cream = Color(0xFFFFFDF8)
        for ((_, base) in BaseColorPresets) assertEquals(cream, Palette(base).tone(cream))
    }

    @Test fun jsonKeysNeverLookLikeTheirValues() {
        for ((name, base) in BaseColorPresets) for (theme in themes) {
            val lines = Palette(base).editorTheme(theme).lines()
            fun color(scope: String) = lines.first { "\"$scope" in it }.substringAfterLast('#').take(6)
            for (value in listOf("string", "constant.numeric", "constant.language"))
                assertNotEquals("$name $value", color("support"), color(value))
        }
        assertEquals("38764A", Palette(BaseColor(328, 50)).editorTheme(themes[0]).lines()
            .first { "\"string" in it }.substringAfterLast('#').take(6))
    }
}
