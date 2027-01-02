package com.notebookplush.ui
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toAwtImage
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.unit.dp
import com.notebookplush.model.*
import org.junit.*
import org.junit.Assert.*
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.abs

@OptIn(ExperimentalTestApi::class)
class ZoomTest {
    @get:Rule val rule = createComposeRule()
    val svg = "data:image/svg+xml;base64," + java.util.Base64.getEncoder().encodeToString("<svg xmlns='http://www.w3.org/2000/svg' width='200' height='80' viewBox='0 0 200 80'><circle cx='40' cy='40' r='30' fill='red'/><rect x='100' y='10' width='60' height='60' fill='blue'/></svg>".toByteArray())
    val doc = """# Title here

Opening paragraph with a few plain words in it.

- [ ] chore

[linkword](https://example.com)

![d]($svg)

| Alpha | Beta | Gamma | Delta | Epsilon | Zeta |
|---|---|---|---|---|---|
| aaaaaaaaaaaa | bbbbbbbbbbbb | cellword | dddddddddddd | eeeeeeeeeeee | ffffffffffff |

```
codestart ${"x".repeat(150)} codeend
```

""" + (1..60).joinToString("\n\n") { "Paragraph number$it of the document." } + "\n\nVerylast"
    val words = mutableListOf<SourceWord>(); val tasks = mutableListOf<Int>(); val links = mutableListOf<String>()
    fun start(text: String = doc) {
        rule.setContent {
            CompositionLocalProvider(LocalUriHandler provides object : UriHandler { override fun openUri(uri: String) { links += uri } }) {
                MarkdownPreview(1, text, 40.dp, 30.dp, true, true, LocalImages.None, {}, {}, remember { ScrollTogether({ 1L }, { null }) },
                    { tasks += it }, { words += it }, Modifier.size(400.dp, 700.dp))
            }
        }
        rule.waitUntil(8000) { rule.onAllNodes(hasText("Title here")).fetchSemanticsNodes().isNotEmpty() }
        Thread.sleep(300); rule.waitForIdle()
    }
    val pane get() = rule.onNodeWithContentDescription("Markdown view")
    fun node(t: String) = rule.onNode(hasText(t, substring = true) and !hasAnyAncestor(hasText("nope")), useUnmergedTree = true).fetchSemanticsNode()
    /** unclipped left,top and scale */
    fun at(t: String): Triple<Float, Float, Float> { val n = node(t); val p = n.layoutInfo.coordinates.let { c -> val a = c.localToRoot(Offset.Zero); val b = c.localToRoot(Offset(100f, 0f)); Triple(a.x, a.y, (b.x - a.x) / 100) }; return p }
    fun shot(n: String) = ImageIO.write(pane.captureToImage().toAwtImage(), "png", File("/tmp/shots/$n.png"))
    fun pinch(c: Offset, k: Float, steps: Int = 12, h: Float = 40f) = pane.performTouchInput {
        down(1, c - Offset(h, 0f)); down(2, c + Offset(h, 0f))
        for (i in 1..steps) { val d = h * (1 + (k - 1) * i / steps); updatePointerTo(1, c - Offset(d, 0f)); updatePointerTo(2, c + Offset(d, 0f)); move() }
        advanceEventTime(300); up(1); up(2)
    }
    fun tap(o: Offset) { pane.performTouchInput { down(o); advanceEventTime(40); up() }; rule.waitForIdle() }
    fun drag(a: Offset, by: Offset) { pane.performTouchInput { down(a); repeat(20) { moveBy(by / 20f) }; advanceEventTime(300); move(); up() }; rule.waitForIdle() }

    @Test fun pinchKeepsPointAndTapReturns() {
        start(); shot("a")
        val t0 = at("number3 "); val c = Offset(200f, t0.second + 5)
        pinch(c, 3f); rule.waitForIdle(); shot("b")
        val t1 = at("number3 "); println("before $t0 after $t1")
        assertTrue(t1.third > 1.8f)
        // point under fingers: local = (c - pos0)/1
        val want = c - (c - Offset(t0.first, t0.second)) * t1.third
        println("want $want")
        assertEquals(want.x, t1.first, 12f); assertEquals(want.y, t1.second, 12f)
        drag(Offset(200f, 400f), Offset(-60f, -100f)); val t2 = at("number3 "); println("drag $t2")
        assertEquals(-60f, t2.first - t1.first, 21f); assertEquals(-100f, t2.second - t1.second, 21f)
        assertEquals(t1.third, t2.third, 0f)
        tap(Offset(200f, 300f)); val t3 = at("number"  + "5 "); assertEquals(1f, t3.third, 0f); assertEquals(t0.first, t3.first, .5f)
        assertTrue(links.isEmpty() && words.isEmpty())
    }
    @Test fun wordsLinksAndBoxes() {
        start(); val c = at("cellword"); val x0 = c.first + 5
        pinch(Offset(x0, c.second + 5), 4f); rule.waitForIdle(); shot("table")
        val n = at("cellword"); println("cell $c -> $n")
        pane.performTouchInput { down(Offset(n.first + 20, n.second + 20)); advanceEventTime(900); move(); up() }; rule.waitForIdle()
        println(words); assertEquals("cellword", words.single().text); assertEquals(doc.indexOf("cellword"), words.single().start)
        assertTrue("stays zoomed", at("cellword").third > 1.5f)
        pane.performTouchInput { down(center); advanceEventTime(40); up() }; rule.waitForIdle()
        assertEquals(1f, at("Opening").third, 0f)
        val l = at("linkword"); tap(Offset(l.first + 10, l.second + 8)); println("plain link $l $links"); links.clear(); pinch(Offset(100f, l.second + 8), 2f); rule.waitForIdle()
        val l2 = at("linkword"); assertTrue(l2.third > 1.3f); tap(Offset(l2.first + 20, l2.second + 15)); println("link $l2 $links ${at("linkword")}"); assertEquals(1, links.size); assertEquals(l2.third, at("linkword").third, 0f)
        val b = rule.onNode(isToggleable()).fetchSemanticsNode().boundsInRoot; tap(b.center); assertEquals(1, tasks.size); assertEquals(l2.third, at("linkword").third, 0f)
    }
    @Test fun endsAndCode() {
        start(); val c = at("codestart"); pinch(Offset(200f, c.second + 10), 2f); rule.waitForIdle()
        // page first, then the code
        drag(Offset(300f, 300f), Offset(-280f, 0f)); drag(Offset(300f, 300f), Offset(-280f, 0f)); drag(Offset(300f, 300f), Offset(-280f, 0f)); val a = at("codestart"); val title = at("number1 ")
        println("code $a title $title"); shot("code")
        drag(Offset(300f, a.second + 15), Offset(-200f, 0f)); println("after ${at("codestart")} ${at("number1 ")}"); 
        assertEquals(title.first, at("number1 ").first, 0f); assertTrue(at("codestart").first < a.first - 80)
        repeat(60) { drag(Offset(200f, 650f), Offset(0f, -620f)) }; val v = at("Verylast"); shot("end"); println("last $v")
        val y = v.second + node("Verylast").size.height * v.third; assertTrue("$y", y in 600f..671f)
        drag(Offset(200f, 300f), Offset(0f, 40f)); assertEquals(40f, at("Verylast").second - v.second, 21f)
        repeat(60) { drag(Offset(200f, 50f), Offset(0f, 620f)) }; println("top ${at("Title here")}"); assertEquals(40f, at("Title here").second, 14f * v.third)
        // flick coasts, touch stops without closing
        pane.performTouchInput { down(Offset(200f, 600f)); repeat(8) { moveBy(Offset(0f, -50f)) }; up() }; rule.waitForIdle(); shot("flick")
        assertTrue(rule.onAllNodes(hasText("Title here")).fetchSemanticsNodes().isEmpty())
    }
    @Test fun smoothSlowDragAndPinch() {
        start(); pinch(Offset(200f, 600f), 5f, h = 30f); rule.waitForIdle()
        val s = at("number2 ").third; var y = at("number2 ").second; println("scale $s")
        pane.performTouchInput { down(Offset(200f, 400f)); moveBy(Offset(0f, -20f)) }; y = at("number2 ").second; var worst = 0f
        repeat(25) { pane.performTouchInput { moveBy(Offset(0f, -1f)) }; val n = at("number2 ").second; worst = maxOf(worst, abs(y - n - 1f)); y = n }
        println("worst step error $worst"); assertTrue(worst < .2f); pane.performTouchInput { advanceEventTime(300); up() }
    }
    @Test fun shortDocumentAndPlainScroll() {
        start("# Title here\n\nShort one.\n\nEnd"); val e = at("End"); pinch(Offset(100f, e.second + 5), 4f); rule.waitForIdle(); val n = at("End"); println("short $e $n")
        assertEquals(40f + (e.second - 40f) * n.third, n.second, 2f); tap(Offset(300f, 500f)); assertEquals(e, at("End"))
        pinch(Offset(100f, 200f), 1.15f, h = 120f); rule.waitForIdle(); assertEquals(1f, at("End").third, 0f)
    }
    @Test fun splitFollowsWhileZoomed() {
        val lines = doc.lines().size
        val src = object : SourcePane { override val selecting = false; override val coasting = false; override var scroll = 0; override val scrollMax = lines * 20 - 700; override val clearTop = 40; override val clearBottom = 670
            override fun lineAt(place: Float) = ((place) / 20).toInt().coerceIn(0, lines - 1); override fun lineTop(line: Int) = line * 20f; override fun scrollBy(distance: Int) { scroll = (scroll + distance).coerceIn(0, scrollMax) }
            override fun fling(velocity: Float) {}; override fun goTo(end: DocumentEnd) {}; override val place = LinePlace.Top; override fun show(place: LinePlace?) {} }
        val t = ScrollTogether({ 1L }, { src }); var text by mutableStateOf(doc)
        rule.setContent { MarkdownPreview(1, text, 40.dp, 30.dp, true, true, LocalImages.None, {}, {}, t, {}, {}, Modifier.size(400.dp, 700.dp)) }
        rule.waitUntil(8000) { rule.onAllNodes(hasText("Title here")).fetchSemanticsNodes().isNotEmpty() }; Thread.sleep(300)
        pinch(Offset(200f, 400f), 3f); rule.waitForIdle(); val s = at("number1 ").third
        rule.runOnIdle { assertTrue(t.join()); t.scroll(1000f); t.release(0f) }; rule.waitForIdle(); shot("split")
        println("source shows lines ${src.scroll / 20}..${(src.scroll + 700) / 20}"); val seen = (1..60).filter { rule.onAllNodes(hasText("number$it ", substring = true)).fetchSemanticsNodes().isNotEmpty() }
        println("preview shows $seen = lines ${seen.map { n -> doc.lines().indexOfFirst { "number$n " in it } }}"); assertEquals(s, at("number${seen[0]} ").third, 0f)
        text = doc.replace("number50 of", "number50 EDITED of"); rule.waitUntil(8000) { rule.onAllNodes(hasText("EDITED", substring = true)).fetchSemanticsNodes().isNotEmpty() }; rule.waitForIdle(); println("edited ${at("EDITED")}")
    }
    @Test fun twoFingerScrollDoesNotZoom() {
        start(); val b = at("number3 "); pane.performTouchInput { down(1, Offset(150f, 500f)); down(2, Offset(250f, 500f)); repeat(20) { updatePointerBy(1, Offset(0f, -10f)); updatePointerBy(2, Offset(0f, -10f)); move() }; advanceEventTime(300); up(1); up(2) }
        rule.waitForIdle(); val n = at("number3 "); assertEquals(1f, n.third, 0f); println("$b $n"); assertTrue(n.second < b.second - 100)
    }
}
