package com.notebookplush.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import com.notebookplush.model.ToolbarButton
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal object EditorIcons {
    private fun icon(name: String, draw: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 1.8f, pathBuilder = draw)
        }.build()
    val Close = icon("Close") { moveTo(6f, 6f); lineTo(18f, 18f); moveTo(18f, 6f); lineTo(6f, 18f) }
    val Rename = icon("Rename") {
        moveTo(4f, 16f); lineTo(4f, 20f); lineTo(8f, 20f); lineTo(21f, 7f)
        lineTo(17f, 3f); close()
        moveTo(14f, 6f); lineTo(18f, 10f)
    }
    val Settings = icon("Settings") {
        repeat(32) { step ->
            val angle = step * PI / 16
            val radius = if (step % 4 == 1 || step % 4 == 2) 10.2 else 8.0
            val x = (12 + radius * cos(angle)).toFloat()
            val y = (12 + radius * sin(angle)).toFloat()
            if (step == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
        moveTo(15f, 12f)
        arcToRelative(3f, 3f, 0f, false, true, -6f, 0f)
        arcToRelative(3f, 3f, 0f, false, true, 6f, 0f)
        close()
    }
    val Open = icon("Open file") {
        moveTo(3f, 20f); lineTo(3f, 5f); lineTo(10f, 5f); lineTo(12f, 8f); lineTo(21f, 8f)
        lineTo(21f, 11f); moveTo(3f, 20f); lineTo(7f, 11f); lineTo(23f, 11f); lineTo(19f, 20f); close()
    }
    val Save = icon("Save file") {
        moveTo(4f, 3f); lineTo(17f, 3f); lineTo(21f, 7f); lineTo(21f, 21f); lineTo(4f, 21f); close()
        moveTo(8f, 3f); lineTo(8f, 9f); lineTo(16f, 9f); lineTo(16f, 3f)
        moveTo(8f, 21f); lineTo(8f, 14f); lineTo(17f, 14f); lineTo(17f, 21f)
    }
    val Undo = icon("Undo") {
        moveTo(8f, 5f); lineTo(3f, 10f); lineTo(8f, 15f); moveTo(3f, 10f); lineTo(15f, 10f)
        curveTo(23f, 10f, 23f, 21f, 14f, 21f)
    }
    val Redo = icon("Redo") {
        moveTo(16f, 5f); lineTo(21f, 10f); lineTo(16f, 15f); moveTo(21f, 10f); lineTo(9f, 10f)
        curveTo(1f, 10f, 1f, 21f, 10f, 21f)
    }
    /** A ring open at the upper right, its arrowhead pointing on clockwise. */
    val Reload = icon("Reload") {
        moveTo(20f, 12f)
        arcToRelative(8f, 8f, 0f, true, true, -2.34f, -5.66f)
        moveTo(17.66f, 2.5f); lineTo(17.66f, 6.34f); lineTo(13.82f, 6.34f)
    }
    /** [Reload] turned back: a ring open at the upper left, its arrowhead pointing on anticlockwise. */
    val Reset = icon("Reset") {
        moveTo(4f, 12f)
        arcToRelative(8f, 8f, 0f, true, false, 2.34f, -5.66f)
        moveTo(6.34f, 2.5f); lineTo(6.34f, 6.34f); lineTo(10.18f, 6.34f)
    }
    val Search = icon("Search") {
        moveTo(17f, 10f)
        arcToRelative(7f, 7f, 0f, false, true, -14f, 0f)
        arcToRelative(7f, 7f, 0f, false, true, 14f, 0f)
        close()
        moveTo(15f, 15f); lineTo(21f, 21f)
    }
    val Previous = icon("Previous match") { moveTo(6f, 15f); lineTo(12f, 9f); lineTo(18f, 15f) }
    val Next = icon("Next match") { moveTo(6f, 9f); lineTo(12f, 15f); lineTo(18f, 9f) }
    /** The find chevrons, raised over a bar for the text that goes in. */
    val ReplacePrevious = icon("Replace, then previous match") {
        moveTo(6f, 12f); lineTo(12f, 6f); lineTo(18f, 12f)
        moveTo(5f, 18f); lineTo(19f, 18f)
    }
    val ReplaceNext = icon("Replace, then next match") {
        moveTo(6f, 6f); lineTo(12f, 12f); lineTo(18f, 6f)
        moveTo(5f, 18f); lineTo(19f, 18f)
    }
    val File = icon("Text file") {
        moveTo(5f, 2f); lineTo(14f, 2f); lineTo(20f, 8f); lineTo(20f, 22f); lineTo(5f, 22f); close()
        moveTo(14f, 2f); lineTo(14f, 8f); lineTo(20f, 8f)
        moveTo(8f, 13f); lineTo(16f, 13f); moveTo(8f, 17f); lineTo(16f, 17f)
    }
    val Json = icon("JSON file") {
        moveTo(8f, 3f); curveTo(4f, 3f, 5f, 7f, 5f, 9f); lineTo(2f, 12f); lineTo(5f, 15f)
        curveTo(5f, 17f, 4f, 21f, 8f, 21f)
        moveTo(16f, 3f); curveTo(20f, 3f, 19f, 7f, 19f, 9f); lineTo(22f, 12f); lineTo(19f, 15f)
        curveTo(19f, 17f, 20f, 21f, 16f, 21f)
    }
    /** The Markdown mark: an M beside a down arrow, in a frame. */
    val Markdown = icon("Markdown file") {
        moveTo(2f, 5f); lineTo(22f, 5f); lineTo(22f, 19f); lineTo(2f, 19f); close()
        moveTo(6f, 15f); lineTo(6f, 9f); lineTo(9f, 12f); lineTo(12f, 9f); lineTo(12f, 15f)
        moveTo(17f, 9f); lineTo(17f, 15f); moveTo(14.5f, 12.5f); lineTo(17f, 15f); lineTo(19.5f, 12.5f)
    }

    /** Three dots down the middle: what the toolbar has no room or no wish for. */
    val More = ImageVector.Builder("More tools", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.White)) {
            for (y in listOf(5f, 12f, 19f)) {
                moveTo(14f, y)
                arcToRelative(2f, 2f, 0f, false, true, -4f, 0f)
                arcToRelative(2f, 2f, 0f, false, true, 4f, 0f)
                close()
            }
        }
    }.build()
    /** A line of text that turns at the edge and comes back below. */
    val WordWrap = icon("Word wrap") {
        moveTo(3f, 5f); lineTo(21f, 5f)
        moveTo(3f, 12f); lineTo(17f, 12f); curveTo(22.5f, 12f, 22.5f, 19f, 17f, 19f); lineTo(12f, 19f)
        moveTo(15f, 16f); lineTo(12f, 19f); lineTo(15f, 22f)
        moveTo(3f, 19f); lineTo(8f, 19f)
    }
    /** Nested lines, with the guides that run down beside them. */
    val IndentGuides = icon("Indent guides") {
        moveTo(3f, 4f); lineTo(16f, 4f)
        moveTo(5f, 7.5f); lineTo(5f, 21f)
        moveTo(9f, 9f); lineTo(21f, 9f)
        moveTo(11f, 12.5f); lineTo(11f, 21f)
        moveTo(15f, 14f); lineTo(21f, 14f); moveTo(15f, 19f); lineTo(21f, 19f)
    }
    /** The paragraph mark, as text editors have it for what is usually not seen. */
    val Whitespace = icon("Show whitespace") {
        moveTo(20f, 4f); lineTo(10f, 4f)
        arcToRelative(4.5f, 4.5f, 0f, false, false, 0f, 9f)
        lineTo(12f, 13f)
        moveTo(12f, 4f); lineTo(12f, 21f); moveTo(17f, 4f); lineTo(17f, 21f)
    }
    /** An arrow to one line among others. */
    val GoToLine = icon("Go to line") {
        moveTo(3f, 4f); lineTo(21f, 4f); moveTo(3f, 20f); lineTo(21f, 20f)
        moveTo(2f, 12f); lineTo(11f, 12f); moveTo(7.5f, 8.5f); lineTo(11f, 12f); lineTo(7.5f, 15.5f)
        moveTo(14f, 12f); lineTo(21f, 12f)
    }
    /** An A with its two dots, the kind of letter that goes wrong in the wrong encoding. */
    val Encoding = icon("Text encoding") {
        moveTo(4.5f, 21f); lineTo(12f, 7f); lineTo(19.5f, 21f); moveTo(7.5f, 16f); lineTo(16.5f, 16f)
        moveTo(7f, 3.5f); lineTo(9.2f, 3.5f); moveTo(14.8f, 3.5f); lineTo(17f, 3.5f)
    }
    /** A brace of [Json], and beside it what it holds, set out line by line. */
    val FormatJson = icon("Format JSON") {
        moveTo(8f, 3f); curveTo(4f, 3f, 5f, 7f, 5f, 9f); lineTo(2f, 12f); lineTo(5f, 15f)
        curveTo(5f, 17f, 4f, 21f, 8f, 21f)
        moveTo(11f, 6f); lineTo(21f, 6f); moveTo(14f, 12f); lineTo(21f, 12f); moveTo(11f, 18f); lineTo(21f, 18f)
    }
    /** Two sheets, one over the other, the usual sign for copying. */
    val CopyPath = icon("Copy path") {
        moveTo(9f, 8f); lineTo(20f, 8f); lineTo(20f, 21f); lineTo(9f, 21f); close()
        moveTo(5.5f, 16f); lineTo(4f, 16f); lineTo(4f, 3f); lineTo(15f, 3f); lineTo(15f, 4.5f)
    }
    /** One dot joined to two others, Android's sign for sharing. */
    val Share = icon("Share") {
        for ((x, y) in listOf(18f to 5f, 6f to 12f, 18f to 19f)) {
            moveTo(x + 2.8f, y)
            arcToRelative(2.8f, 2.8f, 0f, false, true, -5.6f, 0f)
            arcToRelative(2.8f, 2.8f, 0f, false, true, 5.6f, 0f)
            close()
        }
        moveTo(8.4f, 10.6f); lineTo(15.6f, 6.4f); moveTo(8.4f, 13.4f); lineTo(15.6f, 17.6f)
    }

    /** The window's outline, shaded over the part the Markdown preview takes. */
    private fun previewIcon(name: String, shade: (PathBuilder.() -> Unit)? = null, draw: PathBuilder.() -> Unit = {}): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            if (shade != null) path(fill = SolidColor(Color.White), fillAlpha = .45f, pathBuilder = shade)
            path(fill = null, stroke = SolidColor(Color.White), strokeLineWidth = 1.8f) {
                moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 19f); lineTo(3f, 19f); close()
                draw()
            }
        }.build()
    private fun PathBuilder.block(left: Float, top: Float, right: Float, bottom: Float) {
        moveTo(left, top); lineTo(right, top); lineTo(right, bottom); lineTo(left, bottom); close()
    }
    /** Source only: lines of text across the whole window. */
    val PreviewOff = previewIcon("Preview off") {
        moveTo(7f, 10f); lineTo(17f, 10f); moveTo(7f, 14f); lineTo(14f, 14f)
    }
    val PreviewBeside = previewIcon("Preview beside the source", { block(12f, 5f, 21f, 19f) }) {
        moveTo(12f, 5f); lineTo(12f, 19f)
    }
    val PreviewBelow = previewIcon("Preview below the source", { block(3f, 12f, 21f, 19f) }) {
        moveTo(3f, 12f); lineTo(21f, 12f)
    }
    val PreviewFull = previewIcon("Preview only", { block(3f, 5f, 21f, 19f) })
}

/**
 * The button's picture, the same in the toolbar, in its menu, and beside the setting it stands for.
 * Only the Markdown view's changes in the first two, with what it is set to.
 */
internal val ToolbarButton.icon: ImageVector get() = when (this) {
    ToolbarButton.Open -> EditorIcons.Open
    ToolbarButton.Save -> EditorIcons.Save
    ToolbarButton.Undo -> EditorIcons.Undo
    ToolbarButton.Redo -> EditorIcons.Redo
    ToolbarButton.Search -> EditorIcons.Search
    ToolbarButton.MarkdownView -> EditorIcons.PreviewBeside
    ToolbarButton.WordWrap -> EditorIcons.WordWrap
    ToolbarButton.IndentGuides -> EditorIcons.IndentGuides
    ToolbarButton.Whitespace -> EditorIcons.Whitespace
    ToolbarButton.GoToLine -> EditorIcons.GoToLine
    ToolbarButton.Encoding -> EditorIcons.Encoding
    ToolbarButton.Settings -> EditorIcons.Settings
}
