package com.notebookplush.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp
import com.notebookplush.model.MarkdownFormat
import com.notebookplush.model.SelectionPopupButton

/** One drawing for the native popup and its Compose settings picker. */
class PopupIcon(val pathData: String) {
    val vector: ImageVector by lazy {
        ImageVector.Builder("Popup button", 24.dp, 24.dp, 24f, 24f).addPath(
            PathParser().parsePathString(pathData).toNodes(), fill = null,
            stroke = SolidColor(Color.White), strokeLineWidth = 1.8f,
        ).build()
    }
}

private val selectionIcons = mapOf(
    SelectionPopupButton.SelectAll to "M3,8 V3 H8 M16,3 H21 V8 M21,16 V21 H16 M8,21 H3 V16 M7,7 H17 V17 H7 Z",
    SelectionPopupButton.Cut to "M9,8 A3,3 0 1,1 3,8 A3,3 0 1,1 9,8 M9,18 A3,3 0 1,1 3,18 A3,3 0 1,1 9,18 M8,10 L20,21 M8,16 L20,3",
    SelectionPopupButton.Copy to "M9,8 H20 V21 H9 Z M5,16 H3 V3 H15 V5",
    SelectionPopupButton.Paste to "M8,5 H4 V22 H20 V5 H16 M9,3 H15 V7 H9 Z M8,12 H16 M8,16 H16",
    SelectionPopupButton.DuplicateLine to "M3,5 H18 M3,10 H13 M3,15 H10 M16,12 V22 M11,17 H21",
    SelectionPopupButton.DeleteLine to "M3,5 H18 M3,10 H13 M3,15 H10 M13,13 L21,21 M21,13 L13,21",
    SelectionPopupButton.Indent to "M3,4 H21 M3,20 H21 M12,9 H21 M12,15 H21 M3,8 L7,12 L3,16",
    SelectionPopupButton.Outdent to "M3,4 H21 M3,20 H21 M12,9 H21 M12,15 H21 M7,8 L3,12 L7,16",
    SelectionPopupButton.MoveUp to "M12,15 V3 M7,8 L12,3 L17,8 M3,18 H21 M3,22 H21",
    SelectionPopupButton.MoveDown to "M12,9 V21 M7,16 L12,21 L17,16 M3,2 H21 M3,6 H21",
    SelectionPopupButton.FindSelection to "M17,10 A7,7 0 1,1 3,10 A7,7 0 1,1 17,10 M15,15 L21,21",
    SelectionPopupButton.ChangeCase to "M2,20 L7,4 L12,20 M4,14 H10 M15,12 Q21,8 21,14 V20 M21,15 Q14,13 15,18 Q16,22 21,18",
    SelectionPopupButton.SelectLines to "M3,8 V4 H7 M17,4 H21 V8 M21,16 V20 H17 M7,20 H3 V16 M6,9 H18 M6,15 H18",
    SelectionPopupButton.CopyJsonPath to "M3,4 H9 V9 H3 Z M6,9 V17 H15 M15,14 H21 V20 H15 Z M12,6 H19 M16,3 L19,6 L16,9",
    SelectionPopupButton.StartSelection to "M7,3 H17 M12,3 V17 M7,17 H17 M3,12 V21 H8 M16,21 H21 V12",
).mapValues { PopupIcon(it.value) }

private val heading = "M2,5 V19 M10,5 V19 M2,12 H10 "
private val markdownIcons = mapOf(
    MarkdownFormat.Bold to "M6,3 V21 H13 Q20,21 19,16 Q19,12 13,12 H6 M6,3 H12 Q18,3 18,7 Q18,12 12,12",
    MarkdownFormat.Italic to "M9,4 H19 M5,20 H15 M15,4 L9,20",
    MarkdownFormat.Underline to "M5,3 V12 Q5,19 12,19 Q19,19 19,12 V3 M4,23 H20",
    MarkdownFormat.Strikethrough to "M18,5 Q15,1 9,3 Q3,5 7,9 L17,15 Q22,20 15,22 Q9,24 5,19 M2,12 H22",
    MarkdownFormat.Code to "M8,5 L2,12 L8,19 M16,5 L22,12 L16,19",
    MarkdownFormat.Link to "M10,7 L13,4 Q18,0 22,5 Q24,9 20,12 L17,15 M14,17 L11,20 Q6,24 2,19 Q0,15 4,12 L7,9 M8,16 L16,8",
    MarkdownFormat.Heading1 to heading + "M15,9 L18,6 V19 M14,19 H22",
    MarkdownFormat.Heading2 to heading + "M14,9 Q14,5 18,5 Q24,5 21,10 L14,19 H22",
    MarkdownFormat.Heading3 to heading + "M14,6 Q22,3 22,9 Q22,12 17,12 Q22,12 22,16 Q22,22 14,19",
    MarkdownFormat.BulletList to "M3,5 H5 M3,12 H5 M3,19 H5 M9,5 H22 M9,12 H22 M9,19 H22",
    MarkdownFormat.NumberedList to "M2,3 H4 V9 M2,9 H6 M2,15 Q6,12 6,16 L2,21 H6 M10,6 H22 M10,18 H22",
    MarkdownFormat.TaskList to "M10,3 H3 V21 H21 V14 M7,11 L12,16 L22,4",
    MarkdownFormat.Quote to "M4,3 V21 M9,6 H21 M9,12 H21 M9,18 H17",
    MarkdownFormat.Clear to "M3,14 L14,3 Q15,2 16,3 L22,9 Q23,10 22,11 L12,21 H9 Z M8,9 L17,18 M12,21 H22",
).mapValues { PopupIcon(it.value) }

val SelectionPopupButton.popupIcon: PopupIcon get() = selectionIcons.getValue(this)
val MarkdownFormat.popupIcon: PopupIcon get() = markdownIcons.getValue(this)
