package com.notebookplush

import com.notebookplush.model.DevicePictures
import com.notebookplush.model.ImageAccess
import com.notebookplush.model.ImageLink
import com.notebookplush.model.LocalImages
import com.notebookplush.model.devicePictures
import com.notebookplush.model.definitionKey
import com.notebookplush.model.hasLocalImages
import com.notebookplush.model.liftLongDefinitions
import com.notebookplush.model.parseImageLink
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class MarkdownImagesTest {
    private fun local(link: String) = (parseImageLink(link) as ImageLink.Local).path
    private fun embedded(link: String) = (parseImageLink(link) as ImageLink.Embedded).bytes

    @Test fun webLinksKeepTheirAddress() {
        assertEquals(ImageLink.Web("https://example.org/a.png?x=1#top"), parseImageLink("https://example.org/a.png?x=1#top"))
        assertEquals(ImageLink.Web("HTTP://example.org/a.png"), parseImageLink(" HTTP://example.org/a.png "))
        assertEquals(ImageLink.Web("https://example.org/a.png"), parseImageLink("//example.org/a.png"))
    }

    @Test fun pathsAreReadAsTheDocumentWritesThem() {
        assertEquals("images/photo.png", local("images/photo.png"))
        assertEquals("./a.png", local("./a.png"))
        assertEquals("../up/a.png", local("../up/a.png"))
        assertEquals("/storage/emulated/0/Pictures/a.png", local("/storage/emulated/0/Pictures/a.png"))
        assertEquals("my image.png", local("my%20image.png"))
        assertEquals("my image.png", local("<my image.png>"))
        assertEquals("Grüße.png", local("Gr%C3%BC%C3%9Fe.png"))
        assertEquals("100%.png", local("100%.png"))
        assertEquals("a.png", local("a.png?raw=true#fragment"))
        assertEquals("a#b.png", local("a%23b.png"))
    }

    @Test fun fileLinksBecomePaths() {
        assertEquals("/storage/emulated/0/a b.png", local("file:///storage/emulated/0/a%20b.png"))
        assertEquals("/sdcard/a.png", local("file:/sdcard/a.png"))
        assertEquals("/sdcard/a.png", local("FILE://localhost/sdcard/a.png"))
    }

    @Test fun embeddedImagesDecode() {
        assertArrayEquals(byteArrayOf(1, 2, 3, -1), embedded("data:image/png;base64,AQID/w=="))
        assertArrayEquals(byteArrayOf(1, 2, 3, -1), embedded("data:image/png;BASE64,AQID/w"))
        assertArrayEquals(byteArrayOf(1, 2, 3, -1), embedded("data:image/png;base64,AQ%0AID%2Fw%3D%3D"))
        assertEquals("<svg width=\"1\"/>", embedded("data:image/svg+xml,%3Csvg%20width=%221%22/%3E").decodeToString())
        assertEquals("<svg/>", embedded("data:image/svg+xml;utf8,<svg/>").decodeToString())
        assertEquals(ImageLink.Unsupported, parseImageLink("data:image/png;base64,"))
        assertEquals(ImageLink.Unsupported, parseImageLink("data:nothing"))
    }

    @Test fun otherLinksAreNotLoaded() {
        for (link in listOf("", "   ", "ftp://example.org/a.png", "mailto:a@example.org", "C:\\pictures\\a.png", "#anchor", "?query")) {
            assertEquals(link, ImageLink.Unsupported, parseImageLink(link))
        }
    }

    @Test fun documentsWithPicturesFromTheDeviceAreNoticed() {
        for (text in listOf(
            "![a](a.png)", "Text ![alt text](images/a%20b.png \"title\") more", "![](<my image.png>)",
            "![a](https://example.org/a.png) and ![b](../b.svg)", "![a]( /storage/emulated/0/a.png )",
            "![a](file:///sdcard/a.png)", "![logo][pic]\n\n[pic]: images/logo.png", "![Logo]\n\n[logo]: <a b.png>",
            "![pic][]\n\n   [PIC]: ./a.png 'title'", "```\ncode\n```\n![a](a.png)", "~~~~\n```\n~~~~\n![a](a.png)",
            "`code` and then ![a](a.png)", "![a](a.png) is written `![a](a.png)`", "An unclosed ` and ![a](a.png)",
        )) assertTrue(text, hasLocalImages(text))
    }

    @Test fun documentsWithoutThemAreNot() {
        for (text in listOf(
            "", "No images here, only [a link](a.png).", "![a](https://example.org/a.png)", "![a](//example.org/a.png)",
            "![a](data:image/png;base64,AQID)", "![logo][pic]\n\n[pic]: https://example.org/logo.png",
            "![missing][nowhere]\n\n[other]: a.png", "```\n![a](a.png)\n```", "~~~md\n![a](a.png)\n~~~\n",
            "````\n```\n![a](a.png)\n```\n````", "[pic]: a.png",
            "Write `![a](a.png)` for a picture.", "``![a](a.png) with a ` in it``", "| A file | `![Chart](images/chart.png)` |",
            "`![logo][pic]`\n\n[pic]: images/logo.png",
        )) assertFalse(text, hasLocalImages(text))
    }

    private val long = "data:image/png;base64," + "QUJD".repeat(40_000)

    @Test fun aDocumentTheParserCanReadIsLeftAsItIs() {
        for (text in listOf("", "# Title\n\n![a][b]\n\n[b]: a.png\n", "[b]: data:image/png;base64,${"A".repeat(800)}", "x".repeat(5000), "A paragraph. ".repeat(500))) {
            val parsable = liftLongDefinitions(text)
            assertSame(text, parsable.text)
            assertTrue(parsable.definitions.isEmpty())
        }
    }

    @Test fun aPictureTooLongForTheParserIsKeptAsideAndItsLineBlanked() {
        val text = "# Title\n\n![Hills][picture]\n\nMore text.\n\n[picture]: $long\n[spec]: https://example.org\n"
        val parsable = liftLongDefinitions(text)
        assertEquals(mapOf("picture" to long), parsable.definitions)
        // Every character keeps its place, so the preview still finds an edit where it was made.
        assertEquals(text.length, parsable.text.length)
        assertEquals("# Title\n\n![Hills][picture]\n\nMore text.\n\n", parsable.text.substringBefore(' '.toString().repeat(20)))
        assertTrue(parsable.text.endsWith(" \n[spec]: https://example.org\n"))
        assertTrue(parsable.text.lines()[6].isBlank())
    }

    @Test fun longDefinitionsAreReadAsMarkdownWritesThem() {
        for ((line, key) in listOf(
            "[picture]: $long" to "picture", "   [picture]:   $long   " to "picture", "[My  Pic]: <$long>" to "my pic",
            "[a]: $long \"A title\"" to "a", "[a]: $long 'A title'" to "a", "[a]: $long (A title)" to "a", "[a]: $long\r" to "a",
        )) {
            val parsable = liftLongDefinitions("Text\n\n$line\nMore")
            assertEquals(line.take(20), mapOf(key to long), parsable.definitions)
            assertEquals("Text\n\n${" ".repeat(line.length)}\nMore", parsable.text)
        }
        assertEquals("my pic", definitionKey("[MY\tPic]"))
        assertEquals("my pic", definitionKey(" my pic "))
    }

    @Test fun otherLongLinesStayInTheText() {
        for (text in listOf(
            "    [picture]: $long", "```\n[picture]: $long\n```", "~~~md\n[picture]: $long\n~~~\n", "[picture] $long", "[]: $long",
            "[picture]: $long and more words", "[picture]:", "![a]($long)", "[a [b]]: $long", "[picture]: <$long",
        )) {
            val parsable = liftLongDefinitions(text)
            assertSame(text.take(30), text, parsable.text)
            assertTrue(parsable.definitions.isEmpty())
        }
    }

    @Test fun theFirstDefinitionOfALabelCounts() {
        val parsable = liftLongDefinitions("[Pic]: ${long}1\n[pic]: ${long}2\n\n```\ncode\n```\n[other]: ${long}3")
        assertEquals(mapOf("pic" to "${long}1", "other" to "${long}3"), parsable.definitions)
        assertEquals(listOf(true, true, true, false, false, false, true), parsable.text.lines().map { it.isBlank() })
    }

    @Test fun picturesHeldByOtherAppsAreReadThroughThem() {
        assertEquals(ImageLink.Content("content://media/external/file/1000016296"), parseImageLink(" content://media/external/file/1000016296 "))
        assertEquals(ImageLink.Content("content://media/1"), parseImageLink("<content://media/1>"))
    }

    @Test fun whatDevicePicturesNeedIsToldByHowTheyAreAddressed() {
        for ((text, needs) in listOf(
            "![a](https://example.org/a.png) ![b](data:image/png;base64,AQID)" to DevicePictures.None,
            "![statue](content://media/external/file/1000016296)" to DevicePictures.Elsewhere,
            "![a](/storage/emulated/0/a.png) and ![b](file:///sdcard/b.png)" to DevicePictures.Elsewhere,
            "![a][pic]\n\n[pic]: content://media/1" to DevicePictures.Elsewhere,
            "![a](a.png)" to DevicePictures.Beside,
            "![statue](content://media/1) and ![a](images/a.png)" to DevicePictures.Beside,
            "![a](images/a.png) and ![statue](content://media/1)" to DevicePictures.Beside,
            "![statue](content://media/1)\n\n![a][pic]\n\n[pic]: a.png" to DevicePictures.Beside,
            "`![statue](content://media/1)`" to DevicePictures.None,
        )) assertEquals(text, needs, devicePictures(text))
    }

    @Test fun thePreviewAsksOnlyForWhatThePicturesNeed() {
        val untitled = LocalImages(ImageAccess.FolderUnknown, ImageAccess.Granted) { null }
        assertEquals(null, untitled.missing(DevicePictures.None))
        assertEquals(null, untitled.missing(DevicePictures.Elsewhere))
        assertEquals(ImageAccess.FolderUnknown, untitled.missing(DevicePictures.Beside))
        val unasked = LocalImages(ImageAccess.Ask, ImageAccess.Ask) { null }
        assertEquals(ImageAccess.Ask, unasked.missing(DevicePictures.Elsewhere))
        assertEquals(ImageAccess.Ask, unasked.missing(DevicePictures.Beside))
        assertEquals(null, LocalImages.None.missing(DevicePictures.Beside))
    }
}
