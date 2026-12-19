package com.notebookplush

import com.notebookplush.model.ImageLink
import com.notebookplush.model.hasLocalImages
import com.notebookplush.model.parseImageLink
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        for (link in listOf("", "   ", "ftp://example.org/a.png", "content://media/1", "mailto:a@example.org", "C:\\pictures\\a.png", "#anchor", "?query")) {
            assertEquals(link, ImageLink.Unsupported, parseImageLink(link))
        }
    }

    @Test fun documentsWithPicturesFromTheDeviceAreNoticed() {
        for (text in listOf(
            "![a](a.png)", "Text ![alt text](images/a%20b.png \"title\") more", "![](<my image.png>)",
            "![a](https://example.org/a.png) and ![b](../b.svg)", "![a]( /storage/emulated/0/a.png )",
            "![a](file:///sdcard/a.png)", "![logo][pic]\n\n[pic]: images/logo.png", "![Logo]\n\n[logo]: <a b.png>",
            "![pic][]\n\n   [PIC]: ./a.png 'title'", "```\ncode\n```\n![a](a.png)", "~~~~\n```\n~~~~\n![a](a.png)",
        )) assertTrue(text, hasLocalImages(text))
    }

    @Test fun documentsWithoutThemAreNot() {
        for (text in listOf(
            "", "No images here, only [a link](a.png).", "![a](https://example.org/a.png)", "![a](//example.org/a.png)",
            "![a](data:image/png;base64,AQID)", "![logo][pic]\n\n[pic]: https://example.org/logo.png",
            "![missing][nowhere]\n\n[other]: a.png", "```\n![a](a.png)\n```", "~~~md\n![a](a.png)\n~~~\n",
            "````\n```\n![a](a.png)\n```\n````", "[pic]: a.png",
        )) assertFalse(text, hasLocalImages(text))
    }
}
