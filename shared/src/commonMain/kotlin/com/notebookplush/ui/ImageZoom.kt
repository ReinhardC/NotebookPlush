package com.notebookplush.ui

import androidx.compose.animation.core.AnimationState
import androidx.compose.animation.core.DecayAnimationSpec
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateDecay
import androidx.compose.animation.core.tween
import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState
import com.notebookplush.model.ZoomRange
import com.notebookplush.model.keptInView
import com.notebookplush.model.movedInView
import com.notebookplush.model.zoomRange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Something in the text that can be lifted out of it, a picture or a table: how to draw it at
 * a size, and where it is laid out. [detail] is the scale, counted from its size in the text,
 * at which all its detail shows, unless it is [sharp] at any size and that is only the size
 * it was made for. One that is [tied] draws what the text itself drew, and cannot stay up
 * once that is gone.
 */
internal class ZoomSource(val tied: Boolean, val sharp: Boolean, val detail: (shown: Size) -> Float,
    val draw: DrawScope.(Size) -> Unit) {
    var place: LayoutCoordinates? = null
}

@Composable
internal fun rememberImageZoom(): ImageZoom {
    val scope = rememberCoroutineScope()
    val decay = rememberSplineBasedDecay<Offset>()
    val flick = with(LocalDensity.current) { Flick.toPx() }
    return remember(scope, decay, flick) { ImageZoom(scope, decay, flick) }
}

/**
 * Pinch-zoom for the preview's pictures and tables. A pinch that begins on one lifts it out of
 * the text: it grows under the fingers, and let go larger than it was it stays up, over a veil
 * that covers the pane, to be pinched and dragged about. It stays wherever it is let go, and
 * can be moved anywhere short of out of sight. Pinching it smaller again, the close button, a
 * tap, or Back returns it to its place.
 *
 * All positions are in the pane's coordinates, in pixels.
 */
@Stable
internal class ImageZoom(private val scope: CoroutineScope, private val decay: DecayAnimationSpec<Offset>,
    private val flick: Float) {
    private val sources = mutableSetOf<ZoomSource>()

    /** The preview pane, which the lifted picture is drawn over. */
    var pane: LayoutCoordinates? = null

    /** The picture out of the text, if one is. */
    var lifted by mutableStateOf<ZoomSource?>(null)
        private set

    /** The lifted picture's place in the text. Its size is what [scale] counts from. */
    var home by mutableStateOf(Rect.Zero)
        private set
    var scale by mutableFloatStateOf(1f)
        private set

    /** The lifted picture's top left corner. */
    var corner by mutableStateOf(Offset.Zero)
        private set

    /** How far the pane behind the picture is covered, 0 to 1. */
    var veil by mutableFloatStateOf(0f)
        private set

    /** The part of the pane clear of the bars, which the picture cannot be moved out of altogether. */
    private var view = Rect.Zero

    /** How much of the picture stays inside [view], in pixels along each axis. */
    private var keep = 0f
    private var range = ZoomRange(1f, 2.5f, 4f)

    /** Whether the picture has been let go and stayed up; until then a small pinch puts it back. */
    private var opened = false
    private var motion: Job? = null

    /** Whether the last touch came down while the picture was moving, and so was there to stop it. */
    private var caught = false

    /**
     * Makes a loaded picture in the text one that can be lifted, and leaves its place empty
     * while it is. A [sharp] one is drawn from shapes, not pixels.
     */
    @Composable
    fun picture(painter: Painter, sharp: Boolean): Modifier {
        val source = remember(painter, sharp) {
            ZoomSource(tied = false, sharp = sharp,
                detail = { shown -> painter.intrinsicSize.takeIf { it.isSpecified && it.width > 0f }?.let { it.width / shown.width } ?: 1f },
                draw = { size -> with(painter) { draw(size) } })
        }
        return place(source).drawWithContent { if (lifted !== source) drawContent() }
    }

    /**
     * Makes whatever the modifier is on one that can be lifted, a table for one. Its drawing is
     * kept as it is made and drawn again larger, so text in it stays sharp at any size.
     */
    @Composable
    fun drawn(detail: () -> Float): Modifier {
        val layer = rememberGraphicsLayer()
        val source = remember(layer) {
            ZoomSource(tied = true, sharp = true, detail = { detail() }, draw = { size ->
                val made = layer.size
                if (!layer.isReleased && made.width > 0 && made.height > 0) {
                    scale(size.width / made.width, size.height / made.height, Offset.Zero) { drawLayer(layer) }
                }
            })
        }
        return place(source).drawWithContent {
            layer.record { this@drawWithContent.drawContent() }
            if (lifted !== source) drawLayer(layer)
        }
    }

    @Composable
    private fun place(source: ZoomSource): Modifier {
        DisposableEffect(source) {
            sources += source
            onDispose {
                sources -= source
                if (source.tied && lifted === source) dismiss()
            }
        }
        return Modifier.onGloballyPositioned { source.place = it; if (lifted === source) rehome(source) }
    }

    fun sourceAt(point: Offset): ZoomSource? {
        val pane = pane?.takeIf { it.isAttached } ?: return null
        return sources.firstOrNull { source ->
            source.place?.takeIf { it.isAttached }?.let { pane.localBoundingBoxOf(it).contains(point) } == true
        }
    }

    private fun placeOf(source: ZoomSource): Rect? {
        val pane = pane?.takeIf { it.isAttached } ?: return null
        val place = source.place?.takeIf { it.isAttached } ?: return null
        return pane.localBoundingBoxOf(place, clipBounds = false).takeIf { it.width >= 1f && it.height >= 1f }
    }

    /** Takes [source] out of the text, at first exactly where and as large as it was. */
    fun lift(source: ZoomSource): Boolean {
        val place = placeOf(source) ?: return false
        hold()
        home = place
        scale = 1f
        corner = place.topLeft
        veil = 0f
        opened = false
        lifted = source
        measure()
        return true
    }

    private fun measure() {
        val source = lifted ?: return
        // In a pane too short to leave room between its bars, the range stays as it was.
        val room = view.takeIf { it.width >= 1f && it.height >= 1f } ?: return
        val detail = source.detail(home.size).takeIf { it.isFinite() && it > 0f } ?: 1f
        range = zoomRange(fit = minOf(room.width / home.width, room.height / home.height), detail = detail, sharp = source.sharp)
    }

    /** How far the picture gets, moved from [from] towards [to] at [scale]. */
    private fun moved(from: Offset, to: Offset, scale: Float) = Offset(
        movedInView(from.x, to.x, home.width * scale, view.left, view.width, keep),
        movedInView(from.y, to.y, home.height * scale, view.top, view.height, keep))

    private fun veilAt(scale: Float): Float {
        val gone = if (opened) range.rest * .75f else 1f
        val whole = if (opened) range.rest else range.closesBelow(false)
        return ((scale - gone) / (whole - gone)).coerceIn(0f, 1f)
    }

    /**
     * A step of a pinch: the point that was under the fingers' middle stays under it. With the
     * last finger off there is no middle, and nothing to do.
     */
    fun pinch(centroid: Offset, pan: Offset, zoom: Float) {
        if (lifted == null || !centroid.isSpecified) return
        hold()
        // One already past a limit, after the pane changed, is not brought back by a touch.
        val next = (scale * zoom).coerceIn(minOf(scale, range.rest * .5f), maxOf(scale, range.most))
        corner = moved(corner, centroid - (centroid - pan - corner) * (next / scale), next)
        scale = next
        veil = veilAt(next)
    }

    /** A step of a one-finger drag, which stops short of taking the picture out of sight. */
    fun drag(by: Offset) {
        if (lifted == null) return
        hold()
        corner = moved(corner, corner + by, scale)
    }

    /** A new touch stops the picture where it is. */
    fun touch() {
        caught = motion?.isActive == true
        hold()
    }

    /** A single tap at [point] puts the picture back, unless it was on the picture to stop it. */
    fun tap(point: Offset) {
        if (!caught || !covers(point)) close()
    }

    private fun hold() {
        motion?.cancel()
        motion = null
    }

    /**
     * The fingers are off: the picture goes back into the text if it was pinched small, and
     * otherwise stays exactly where and as large as it was let go, or coasts on at [velocity].
     */
    fun release(velocity: Offset = Offset.Zero) {
        if (lifted == null) return
        if (scale < range.closesBelow(opened)) return close()
        opened = true
        veil = veilAt(scale)
        hold()
        if (velocity.getDistance() > flick) motion = scope.launch { coast(velocity) }
    }

    /** A double tap at [point]: in to where the picture's detail shows, or back out to all of it, about that point. */
    fun toggle(point: Offset) {
        if (lifted == null) return
        val to = if (scale > range.rest * 1.05f) range.rest else range.near
        hold()
        opened = true
        motion = scope.launch { glide(to, moved(corner, point - (point - corner) * (to / scale), to), 1f) }
    }

    private fun covers(point: Offset) = Rect(corner, home.size * scale).contains(point)

    /** Returns the picture to its place in the text, or lets it fade if that place is gone. */
    fun close() {
        val source = lifted ?: return
        hold()
        motion = scope.launch {
            val back = placeOf(source)
            if (back != null) glide(back.width / home.width, back.topLeft, 0f) else glide(scale, corner, 0f)
            lifted = null
        }
    }

    /** Drops the picture at once, as when another document takes the pane. */
    fun dismiss() {
        hold()
        lifted = null
    }

    /** The pane or its bars changed size. [keep] is how much of a picture has to stay in [view]. */
    fun resized(view: Rect, keep: Float) {
        if (view == this.view && keep == this.keep) return
        this.view = view
        this.keep = keep
        measure()
        settle()
    }

    /** The text was laid out again, and the lifted picture's place in it may have another size. */
    private fun rehome(source: ZoomSource) {
        val place = placeOf(source) ?: return
        if (place.size == home.size) return
        scale *= home.width / place.width
        home = place
        measure()
        settle()
    }

    private fun settle() {
        // Only a picture the change would leave out of sight is moved.
        if (lifted == null || !opened || motion?.isActive == true) return
        corner = Offset(keptInView(corner.x, home.width * scale, view.left, view.width, keep),
            keptInView(corner.y, home.height * scale, view.top, view.height, keep))
    }

    private suspend fun glide(toScale: Float, toCorner: Offset, toVeil: Float) {
        val fromScale = scale
        val fromCorner = corner
        val fromVeil = veil
        animate(0f, 1f, animationSpec = tween(220)) { part, _ ->
            scale = lerp(fromScale, toScale, part)
            corner = lerp(fromCorner, toCorner, part)
            veil = lerp(fromVeil, toVeil, part)
        }
    }

    private suspend fun coast(velocity: Offset) {
        AnimationState(Offset.VectorConverter, corner, velocity).animateDecay(decay) {
            val inside = moved(corner, value, scale)
            corner = inside
            // Stopped on both axes.
            if (inside.x != value.x && inside.y != value.y) cancelAnimation()
        }
    }
}

/**
 * The speed, a second, a finger has to leave at to throw the picture on. Anything slower leaves
 * it exactly where it was let go, so setting it down never makes it drift.
 */
private val Flick = 300.dp

/**
 * Watches the preview for a pinch on one of its pictures and lifts that picture, following the
 * fingers until they are off. It sees every touch before the text does, and takes none until
 * two fingers on a picture have clearly moved apart or together, so scrolling, links and
 * two-finger scrolling over a picture stay as they are.
 */
internal fun Modifier.liftsPictures(zoom: ImageZoom): Modifier = pointerInput(zoom) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        // A picture already up takes its own touches.
        if (zoom.lifted != null) return@awaitEachGesture
        var candidate: ZoomSource? = null
        var spread = 1f
        var lifting = false
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            val fingers = event.changes.filter { it.pressed }
            if (lifting) {
                zoom.pinch(event.calculateCentroid(), event.calculatePan(), event.calculateZoom())
            } else if (event.changes.any { it.changedToDownIgnoreConsumed() }) {
                val middle = fingers.fold(Offset.Zero) { sum, finger -> sum + finger.position } / fingers.size.toFloat()
                candidate = if (fingers.size == 2) zoom.sourceAt(middle) else null
                spread = 1f
            } else if (fingers.size < 2) {
                candidate = null
            } else if (candidate != null) {
                spread *= event.calculateZoom()
                if (abs(1f - spread) * event.calculateCentroidSize(useCurrent = false) > viewConfiguration.touchSlop) {
                    lifting = zoom.lift(candidate)
                    if (!lifting) candidate = null
                }
            }
            if (lifting) event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
        if (lifting) zoom.release()
    }
}

/**
 * The lifted picture's own gestures: pinch, drag with a coasting release, double tap, and a tap
 * to put it back. A finger that rests on it and lifts again is not a tap.
 */
private fun Modifier.zoomGestures(zoom: ImageZoom): Modifier = pointerInput(zoom) {
    detectTapGestures(onDoubleTap = zoom::toggle, onLongPress = {}, onTap = zoom::tap)
}.pointerInput(zoom) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        zoom.touch()
        val speed = VelocityTracker()
        var finger: PointerId? = null
        var travel = Offset.Zero
        // Until a finger has clearly moved, the touch may still be a tap.
        var moving = false
        do {
            val event = awaitPointerEvent()
            val fingers = event.changes.filter { it.pressed }
            if (fingers.size == 1) {
                val only = fingers[0]
                if (only.id != finger) {
                    finger = only.id
                    speed.resetTracking()
                }
                speed.addPointerInputChange(only)
                travel += only.positionChange()
                if (!moving && travel.getDistance() > viewConfiguration.touchSlop) moving = true
                if (moving) zoom.drag(only.positionChange())
            } else if (fingers.size > 1) {
                finger = null
                moving = true
                zoom.pinch(event.calculateCentroid(), event.calculatePan(), event.calculateZoom())
            }
            // The lift itself tells a finger that had come to rest from one still moving.
            event.changes.firstOrNull { it.id == finger && it.changedToUpIgnoreConsumed() }?.let { speed.addPointerInputChange(it) }
            if (moving) event.changes.forEach { it.consume() }
        } while (event.changes.any { it.pressed })
        val velocity = if (finger != null && moving) speed.calculateVelocity() else null
        zoom.release(velocity?.let { Offset(it.x, it.y) } ?: Offset.Zero)
    }
}

/**
 * The lifted picture, drawn over the whole pane it is placed in, with a button to put it back
 * in the corner, [top] below the pane's edge to clear the bar there. Nothing while no picture is up.
 */
@Composable
internal fun ZoomedImage(zoom: ImageZoom, top: Dp, modifier: Modifier = Modifier) {
    if (zoom.lifted == null) return
    val colors = MaterialTheme.colors
    NavigationBackHandler(rememberNavigationEventState(NavigationEventInfo.None)) { zoom.close() }
    Box(modifier.fillMaxSize().clipToBounds()) {
        Canvas(Modifier.fillMaxSize().semantics { contentDescription = "Zoomed view" }.zoomGestures(zoom)) {
            val source = zoom.lifted ?: return@Canvas
            drawRect(colors.surface, alpha = zoom.veil)
            translate(zoom.corner.x, zoom.corner.y) { source.draw(this, zoom.home.size * zoom.scale) }
        }
        // A 48 dp target around a 36 dp disc, which comes and goes with the veil.
        Canvas(Modifier.align(Alignment.TopEnd).padding(top = (top - 6.dp).coerceAtLeast(0.dp), end = 4.dp).size(48.dp)
            .graphicsLayer { alpha = zoom.veil }.clip(CircleShape)
            .clickable(onClickLabel = "Close", role = Role.Button) { zoom.close() }
            .semantics { contentDescription = "Close zoomed view" }) {
            drawCircle(lerp(colors.surface, colors.onSurface, .14f), 18.dp.toPx(), alpha = .94f)
            val arm = 6.dp.toPx()
            val ink = colors.onSurface.copy(alpha = .8f)
            drawLine(ink, center - Offset(arm, arm), center + Offset(arm, arm), 2.dp.toPx(), StrokeCap.Round)
            drawLine(ink, center + Offset(-arm, arm), center + Offset(arm, -arm), 2.dp.toPx(), StrokeCap.Round)
        }
    }
}
