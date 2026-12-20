package com.notebookplush.ui

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import androidx.core.graphics.scale
import androidx.exifinterface.media.ExifInterface
import com.notebookplush.model.MaxPastedPictureBytes
import com.notebookplush.model.pastePicture
import com.notebookplush.model.pictureDataLink
import com.notebookplush.model.pictureType
import com.notebookplush.model.shrinkSides
import io.github.rosemoe.sora.widget.CodeEditor
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/** Where the picture on the clipboard is to be read, or null when the clipboard holds something else. */
internal fun clipboardPicture(context: Context): Uri? {
    val clipboard = context.getSystemService(ClipboardManager::class.java) ?: return null
    // Reading the clipboard is refused while the app is not in front.
    val clip = runCatching { clipboard.primaryClip }.getOrNull()?.takeIf { it.itemCount > 0 } ?: return null
    val uri = clip.getItemAt(0).uri ?: return null
    val picture = clip.description.hasMimeType("image/*") ||
        runCatching { context.contentResolver.getType(uri) }.getOrNull()?.startsWith("image/") == true
    return uri.takeIf { picture }
}

/**
 * Reads the picture at [uri] into a `data:` link for a Markdown document, of no more than
 * [MaxPastedPictureBytes]. A picture within that goes in as it is; a larger one is drawn smaller
 * and packed as JPEG, or as WebP when it has see-through parts, until it fits. Run off the main
 * thread; throws when there is no picture to read or it cannot be made to fit.
 */
internal fun readPastedPicture(context: Context, uri: Uri): String {
    val bytes = requireNotNull(context.contentResolver.openInputStream(uri)) { "The picture is no longer there" }.use { it.readBytes() }
    val type = pictureType(bytes)
    if (type != null && bytes.size <= MaxPastedPictureBytes) return pictureDataLink(type, bytes)
    require(type != "image/svg+xml") { "The drawing is larger than ${MaxPastedPictureBytes / 1024} KB" }
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "The clipboard does not hold a picture this app can read" }
    // Decoded at no more than twice the largest size tried, to spare memory on a camera's photo.
    var sample = 1
    while (max(bounds.outWidth, bounds.outHeight) / (sample * 2) >= 3200) sample *= 2
    val decoded = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })) {
        "The clipboard does not hold a picture this app can read"
    }
    val upright = upright(decoded, bytes)
    val longest = max(upright.width, upright.height)
    val format = when {
        !upright.hasAlpha() -> Bitmap.CompressFormat.JPEG
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.R -> Bitmap.CompressFormat.WEBP_LOSSY
        else -> @Suppress("DEPRECATION") Bitmap.CompressFormat.WEBP
    }
    val packed = ByteArrayOutputStream()
    for (side in shrinkSides(longest)) {
        val scale = side.toFloat() / longest
        val drawn = if (side == longest) upright
            else upright.scale((upright.width * scale).roundToInt().coerceAtLeast(1), (upright.height * scale).roundToInt().coerceAtLeast(1))
        for (quality in intArrayOf(85, 70, 55)) {
            packed.reset()
            drawn.compress(format, quality, packed)
            if (packed.size() in 1..MaxPastedPictureBytes) {
                return pictureDataLink(if (format == Bitmap.CompressFormat.JPEG) "image/jpeg" else "image/webp", packed.toByteArray())
            }
        }
    }
    error("The picture cannot be made to fit ${MaxPastedPictureBytes / 1024} KB")
}

/** [bitmap] turned the way the camera says it was held, which the file's own pixels do not show. */
private fun upright(bitmap: Bitmap, file: ByteArray): Bitmap {
    val exif = runCatching { ExifInterface(ByteArrayInputStream(file)) }.getOrNull() ?: return bitmap
    val turn = exif.rotationDegrees
    if (turn == 0 && !exif.isFlipped) return bitmap
    val matrix = Matrix().apply {
        if (exif.isFlipped) postScale(-1f, 1f)
        postRotate(turn.toFloat())
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
}

/**
 * Writes the picture in [dataLink] into the editor's Markdown document: a reference at the
 * selection and the picture itself at the end of the text, as one step for undo. The caret is
 * left after the reference.
 */
internal fun CodeEditor.insertPicture(dataLink: String) {
    if (!isEditable) return
    val content = text
    val start = cursor.left
    val edit = pastePicture(content.toString(), start, cursor.right, dataLink)
    content.beginBatchEdit()
    content.replace(start, cursor.right, edit.reference)
    val last = content.lineCount - 1
    content.insert(last, content.getColumnCount(last), edit.definition)
    content.endBatchEdit()
    val caret = content.indexer.getCharPosition(start + edit.reference.length)
    setSelection(caret.line, caret.column)
}
