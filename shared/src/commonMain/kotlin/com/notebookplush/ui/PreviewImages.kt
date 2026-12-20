package com.notebookplush.ui

import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.width
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil3.Image
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.annotation.ExperimentalCoilApi
import coil3.compose.AsyncImagePainter
import coil3.compose.AsyncImagePainter.State
import coil3.compose.LocalPlatformContext
import coil3.compose.asPainter
import coil3.compose.rememberAsyncImagePainter
import coil3.decode.DecodeResult
import coil3.decode.Decoder
import coil3.fetch.SourceFetchResult
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.ImageRequest
import coil3.request.Options
import coil3.serviceLoaderEnabled
import coil3.svg.SvgDecoder
import com.mikepenz.markdown.model.ImageData
import com.mikepenz.markdown.model.ImageTransformer
import com.notebookplush.model.ImageLink
import com.notebookplush.model.LocalImages
import com.notebookplush.model.parseImageLink

/**
 * Loads the preview's pictures: over https, out of `data:` links, through [local] from the
 * device's files, and from the apps that hold them under `content:` addresses; bitmaps and SVG
 * alike. The same instance comes back until [local] changes, so pictures load once and not
 * again on every edit. A loaded picture can be lifted out of the text by [zoom].
 */
@Composable
internal fun rememberPreviewImages(local: LocalImages, zoom: ImageZoom): PreviewImages {
    val context = LocalPlatformContext.current
    val density = LocalDensity.current.density
    val mark = MaterialTheme.colors.onSurface.copy(alpha = .45f)
    return remember(local, context, density, mark, zoom) { PreviewImages(local, imageLoader(context, density), density, mark, zoom) }
}

/**
 * Pictures are laid out as a web page lays them out: one image pixel to one dp, so a diagram
 * drawn 400 pixels wide is 400 dp wide on any screen, and no wider than the text column. The
 * renderer would otherwise give one image pixel one screen pixel, a third of that on a phone.
 */
internal class PreviewImages(
    private val local: LocalImages,
    private val loader: ImageLoader,
    private val density: Float,
    mark: Color,
    private val zoom: ImageZoom,
) : ImageTransformer {
    private val pending = Mark(mark, missing = false)
    private val missing = Mark(mark, missing = true)
    private val failed = mutableStateMapOf<String, Boolean>()

    /** Whether the picture at [link] could not be loaded. Compose state: a reader is told when it changes. */
    fun failed(link: String): Boolean = failed[link] == true

    @Composable
    override fun transform(link: String): ImageData {
        val context = LocalPlatformContext.current
        val request = remember(link, context, local) {
            val builder = ImageRequest.Builder(context).size(coil3.size.Size.ORIGINAL)
            when (val source = parseImageLink(link)) {
                is ImageLink.Web -> builder.data(source.url)
                // Bytes have no identity of their own for the memory cache to go by.
                is ImageLink.Embedded -> builder.data(source.bytes).memoryCacheKey("embedded:${link.length}:${link.hashCode()}")
                is ImageLink.Local -> builder.data(local.file(source.path))
                // Read through the app that holds it, which lets us or does not.
                is ImageLink.Content -> builder.data(source.uri)
                ImageLink.Unsupported -> builder.data(null)
            }
            builder.build()
        }
        // The picture's size in dp, kept as Compose state: the renderer lays the text out again
        // when it changes.
        val shown = remember(request) { mutableStateOf(Size.Unspecified) }
        val loaded = remember(request) { mutableStateOf(false) }
        val sharp = remember(request) { mutableStateOf(false) }
        val painter = rememberAsyncImagePainter(request, loader, transform = { state ->
            val next = when (state) {
                is State.Success -> (state.result.image as? DrawnAtDensity)
                    ?.let { state.copy(painter = it.drawn.asPainter(context)) } ?: state
                is State.Error -> state.copy(painter = missing)
                is State.Loading -> state.copy(painter = pending)
                State.Empty -> state
            }
            val drawn = next.painter?.intrinsicSize?.takeIf { it.isSpecified && it.width > 0f && it.height > 0f }
            val vector = (state as? State.Success)?.result?.image is DrawnAtDensity
            loaded.value = state is State.Success
            if (state is State.Error) failed[link] = true else if (state is State.Success) failed.remove(link)
            sharp.value = vector
            shown.value = when {
                drawn == null -> Size.Unspecified
                vector -> drawn / density
                else -> drawn
            }
            next
        })
        val size = shown.value
        // A wider parent narrows the width, and the height follows it.
        val fitted = if (size.isSpecified) Modifier.width(size.width.dp).aspectRatio(size.width / size.height) else Modifier
        val picture = remember(painter, shown) { Sized(painter, shown) }
        return ImageData(picture, if (loaded.value) fitted.then(zoom.picture(picture, sharp.value)) else fitted)
    }

    /** For the renderer, which thinks in screen pixels: the size that lays out as the picture's size in dp. */
    @Composable
    override fun intrinsicSize(painter: Painter): Size {
        val size = (painter as? Sized)?.natural?.value ?: painter.intrinsicSize
        return if (size.isSpecified) size * density else size
    }
}

/** A loading picture together with its size in dp, for [PreviewImages.intrinsicSize], which is handed only the painter. */
private class Sized(private val picture: Painter, val natural: androidx.compose.runtime.State<Size>) : Painter() {
    private var alpha = 1f
    private var colorFilter: ColorFilter? = null
    override val intrinsicSize: Size get() = picture.intrinsicSize
    override fun applyAlpha(alpha: Float): Boolean { this.alpha = alpha; return true }
    override fun applyColorFilter(colorFilter: ColorFilter?): Boolean { this.colorFilter = colorFilter; return true }
    override fun DrawScope.onDraw() { with(picture) { draw(size, alpha, colorFilter) } }
}

private var sharedLoader: ImageLoader? = null
private var sharedLoaderDensity = 0f

/** One loader for the app, so its memory and disk caches are shared by every preview. */
private fun imageLoader(context: PlatformContext, density: Float): ImageLoader {
    sharedLoader?.takeIf { sharedLoaderDensity == density }?.let { return it }
    return ImageLoader.Builder(context)
        // Named here instead of found on the classpath, as the SVG decoder is not Coil's plain one.
        .serviceLoaderEnabled(false)
        .components {
            add(OkHttpNetworkFetcherFactory())
            add(SvgAtDensity(density))
        }
        .build().also { sharedLoader = it; sharedLoaderDensity = density }
}

/**
 * Coil's SVG decoder, kept from turning the picture into a bitmap: it stays the shapes and
 * text it was drawn from, sharp at any size. It is measured at the screen's density, one SVG
 * unit to one dp, and wrapped to tell it from a bitmap file, which is measured by its pixels.
 */
private class SvgAtDensity(private val density: Float) : Decoder.Factory {
    @OptIn(ExperimentalCoilApi::class)
    private val svg = SvgDecoder.Factory(density = { density }, renderToBitmap = false)

    override fun create(result: SourceFetchResult, options: Options, imageLoader: ImageLoader): Decoder? {
        val decoder = svg.create(result, options, imageLoader) ?: return null
        return Decoder { decoder.decode()?.let { DecodeResult(DrawnAtDensity(it.image.recorded()), isSampled = false) } }
    }
}

private class DrawnAtDensity(val drawn: Image) : Image by drawn

/** A decoded vector picture in a form that draws at its own size, to be scaled by whoever draws it. */
internal expect fun Image.recorded(): Image

/**
 * Stands in for a picture: an empty frame while it loads, a struck-through one when it cannot
 * be shown. 20 by 20, a size that stays in the line of text.
 */
private class Mark(private val color: Color, private val missing: Boolean) : Painter() {
    override val intrinsicSize = Size(20f, 20f)

    override fun DrawScope.onDraw() {
        val line = size.minDimension / 14
        val inset = size.minDimension * .15f
        drawRoundRect(color, Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2),
            CornerRadius(line * 2), Stroke(line), alpha = if (missing) 1f else .5f)
        if (missing) drawLine(color, Offset(inset * 2, size.height - inset * 2), Offset(size.width - inset * 2, inset * 2), line)
    }
}
