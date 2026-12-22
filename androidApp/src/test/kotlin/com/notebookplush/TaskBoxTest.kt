package com.notebookplush

import com.notebookplush.model.taskMark
import com.notebookplush.model.turnedMark
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TaskBoxTest {
    private fun turn(text: String, offset: Int): String? =
        taskMark(text, offset)?.let { text.replaceRange(it, it + 1, turnedMark(text[it])) }

    @Test fun aBoxIsTurnedOver() {
        assertEquals("- [x] Milk", turn("- [ ] Milk", 2))
        assertEquals("- [ ] Milk", turn("- [x] Milk", 2))
        assertEquals("- [ ] Milk", turn("- [X] Milk", 2))
        assertEquals("[x]", turn("[ ]", 0))
    }

    @Test fun textThatIsNoBoxIsLeftAlone() {
        for (offset in listOf(-1, 0, 1, 3, 8, 9, 10, 50)) assertNull("$offset", turn("- [ ] Milk", offset))
        assertNull(turn("- [a](b)", 2))
        assertNull(turn("- [ ", 2))
    }
}
