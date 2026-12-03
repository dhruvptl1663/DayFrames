package com.example.dayframes.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.example.dayframes.R
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.text.NumberFormat
import kotlin.math.roundToInt

internal class BoardView(scale: Float = 1f, focus: Offset = Offset.Unspecified) {
    var zoom by mutableFloatStateOf(scale)
        private set
    private var center by mutableStateOf(focus)

    fun reset() {
        zoom = 1f
        center = Offset.Unspecified
    }
    fun center(board: BoardGeometry, size: Size) =
        board.clampCenter(if (center == Offset.Unspecified) board.start else center, size, zoom)

    fun move(board: BoardGeometry, size: Size, focal: Offset, pan: Offset, factor: Float) {
        val scale = (zoom * factor).coerceIn(0.4f, 3f)
        center = board.clampCenter(zoomCenter(center(board, size), focal, pan, zoom, scale), size, scale)
        zoom = scale
    }

    fun zoomTo(board: BoardGeometry, size: Size, targetZoom: Float) {
        val scale = targetZoom.coerceIn(0.4f, 3f)
        center = board.clampCenter(zoomCenter(center(board, size), Offset.Zero, Offset.Zero, zoom, scale), size, scale)
        zoom = scale
    }

    companion object {
        val Saver = listSaver<BoardView, Float>(save = {
            if (it.center == Offset.Unspecified) listOf(it.zoom) else listOf(it.zoom, it.center.x, it.center.y)
        }, restore = { BoardView(it[0], if (it.size == 3) Offset(it[1], it[2]) else Offset.Unspecified) })
    }
}

@Composable
internal fun MemoryBoard(
    photos: List<JournalPhoto>, view: BoardView, modifier: Modifier, motion: PhotoTransition,
    restoreFocus: String?, onFocusRestored: () -> Unit, onOpen: (JournalPhoto, Float) -> Unit,
) {
    val board = remember(photos) { BoardGeometry(photos) }
    val locale = LocalConfiguration.current.locales[0]
    val percent = remember(locale) { NumberFormat.getPercentInstance(locale) }
    val scope = rememberCoroutineScope()
    var zoomJob by remember { mutableStateOf<Job?>(null) }
    BoxWithConstraints(modifier.fillMaxWidth().clipToBounds()) {
        val size = Size(maxWidth.value, maxHeight.value)
        val density = LocalDensity.current.density
        val inertia = motionEnabled()
        fun stepZoom(factor: Float) {
            zoomJob?.cancel()
            val target = (view.zoom * factor).coerceIn(0.4f, 3f)
            if (!inertia) {
                view.zoomTo(board, size, target)
            } else {
                zoomJob = scope.launch {
                    Animatable(view.zoom).animateTo(
                        targetValue = target,
                        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                    ) {
                        view.zoomTo(board, size, value)
                    }
                }
            }
        }
        val tiles = remember(board, size, view) {
            derivedStateOf {
                val half = Offset(size.width, size.height) / (2f * view.zoom)
                val center = view.center(board, size)
                board.visible(Rect(center - half, center + half).inflate(16f / view.zoom))
            }
        }.value
        Layout(modifier = Modifier.fillMaxSize().boardGestures(board, view, size, inertia, onGestureStart = { zoomJob?.cancel() })
            .semantics {
                scrollBy { x, y ->
                    view.move(board, size, Offset.Zero, -Offset(x, y) / density, 1f)
                    true
                }
            }, content = {
                for (tile in tiles) key(tile.photo.id) {
                    val photo = tile.photo
                    val focus = remember { FocusRequester() }
                    val tileInteraction = remember { MutableInteractionSource() }
                    Box(
                        Modifier
                            .rotate(tile.tilt)
                            .pressScale(tileInteraction, pressedScale = 0.95f)
                            .then(motion.bounds(photo))
                            .clip(RoundedCornerShape(12.dp))
                            .focusRequester(focus)
                            .clickable(
                                interactionSource = tileInteraction,
                                indication = ripple(color = Color.White),
                                role = Role.Button,
                            ) { onOpen(photo, 0f) }
                            .semantics { contentDescription = listOfNotNull(photo.title, photo.date.toString()).joinToString(", ") },
                    ) {
                        JournalImage(photo, FeedImageSize, Modifier.fillMaxSize().clearAndSetSemantics {},
                            scale = ContentScale.Fit)
                    }
                    LaunchedEffect(restoreFocus, photo.id) {
                        if (restoreFocus == photo.id) {
                            withFrameNanos { }
                            focus.requestFocus()
                            onFocusRestored()
                        }
                    }
                }
            }) { measurables, constraints ->
            val scale = density * view.zoom
            val places = measurables.mapIndexed { index, measurable ->
                val rect = tiles[index].bounds
                measurable.measure(Constraints.fixed((rect.width * scale).roundToInt().coerceAtLeast(1),
                    (rect.height * scale).roundToInt().coerceAtLeast(1)))
            }
            layout(constraints.maxWidth, constraints.maxHeight) {
                val center = view.center(board, size)
                places.forEachIndexed { index, child ->
                    val rect = tiles[index].bounds
                    child.place(((rect.left - center.x) * scale + constraints.maxWidth / 2f).roundToInt(),
                        ((rect.top - center.y) * scale + constraints.maxHeight / 2f).roundToInt())
                }
            }
        }
        val zoomOutInteraction = remember { MutableInteractionSource() }
        val zoomInInteraction = remember { MutableInteractionSource() }
        Row(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 10.dp)
                .enterSoftly(index = 0, offsetDp = 12.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surface.copy(alpha = .95f)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val canZoomOut = view.zoom > .4f
            val canZoomIn = view.zoom < 3f
            IconButton(
                onClick = { stepZoom(1f / 1.25f) },
                enabled = canZoomOut,
                interactionSource = zoomOutInteraction,
            ) {
                val label = stringResource(R.string.zoom_out)
                Text(
                    "−",
                    Modifier
                        .pressScale(zoomOutInteraction, pressedScale = 0.84f, enabled = canZoomOut)
                        .clearAndSetSemantics { contentDescription = label },
                )
            }
            Text(percent.format(view.zoom.toDouble()), style = MaterialTheme.typography.labelMedium)
            IconButton(
                onClick = { stepZoom(1.25f) },
                enabled = canZoomIn,
                interactionSource = zoomInInteraction,
            ) {
                val label = stringResource(R.string.zoom_in)
                Text(
                    "+",
                    Modifier
                        .pressScale(zoomInInteraction, pressedScale = 0.84f, enabled = canZoomIn)
                        .clearAndSetSemantics { contentDescription = label },
                )
            }
        }
    }
}

private fun Modifier.boardGestures(
    board: BoardGeometry,
    view: BoardView,
    viewport: Size,
    inertia: Boolean,
    onGestureStart: () -> Unit,
) =
    pointerInput(board, view, viewport, inertia) {
        coroutineScope {
            var fling: Job? = null
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                fling?.cancel()
                onGestureStart()
                val velocity = VelocityTracker()
                velocity.addPosition(down.uptimeMillis, down.position)
                var dragging = false
                var multiTouch = false
                var travel = Offset.Zero
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val pressed = event.changes.filter { it.pressed }
                    if (pressed.size > 1) multiTouch = true
                    if (pressed.isEmpty()) {
                        val up = event.changes.first()
                        velocity.addPosition(up.uptimeMillis, up.position)
                        if (dragging) event.changes.forEach { it.consume() }
                        break
                    }
                    val pan = event.calculatePan()
                    travel += pan
                    dragging = dragging || multiTouch || travel.getDistance() > viewConfiguration.touchSlop
                    if (dragging) {
                        val focal = event.calculateCentroid(useCurrent = false)
                        if (focal != Offset.Unspecified) {
                            view.move(board, viewport, focal / density - Offset(viewport.width, viewport.height) / 2f,
                                pan / density, event.calculateZoom())
                        }
                        event.changes.forEach { it.consume() }
                    }
                    velocity.addPosition(pressed.first().uptimeMillis, pressed.first().position)
                } while (true)
                if (inertia && dragging && !multiTouch) {
                    val speed = velocity.calculateVelocity()
                    val v = Offset(speed.x, speed.y) / density
                    if (v.getDistance() > 80f) fling = launch {
                        var prior = Offset.Zero
                        Animatable(Offset.Zero, Offset.VectorConverter).animateDecay(v, exponentialDecay(frictionMultiplier = 1.8f)) {
                            view.move(board, viewport, Offset.Zero, value - prior, 1f)
                            prior = value
                        }
                    }
                }
            }
        }
    }.pointerInput(board, view, viewport) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent()
                if (event.type == PointerEventType.Scroll) {
                    val change = event.changes.first()
                    view.move(board, viewport, Offset.Zero, -change.scrollDelta * 48f, 1f)
                    change.consume()
                }
            }
        }
    }
