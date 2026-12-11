package com.example.dayframes.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.example.dayframes.R
import com.example.dayframes.ui.theme.DayFramesTheme
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val SplashDurationMillis = 3860
private const val WallEnterMillis = 1250f
private const val RingUnrollMillis = 1950f
private const val TileExitStartMillis = 3250f

private const val RingTileSize = 53f
private const val RowCardSize = 122f
private const val RowPitch = 134f
private const val RowTilt = -6f
private const val UnrolledRowOffset = 100f

private class SplashPhoto(
    @DrawableRes val resource: Int,
    val sampleSize: Int = 1,
    val keepTop: Float = 1f,
)

// keepTop trims photos that have a caption baked into their lower edge.
private val splashPhotos = listOf(
    SplashPhoto(R.drawable.onboarding_fan_left, sampleSize = 2),
    SplashPhoto(R.drawable.prompt_chai),
    SplashPhoto(R.drawable.park_walk, keepTop = 0.7f),
    SplashPhoto(R.drawable.sunday_gig, keepTop = 0.7f),
    SplashPhoto(R.drawable.onboarding_fan_right, sampleSize = 2),
    SplashPhoto(R.drawable.prompt_flowers),
)

/** Where a ring tile lands: the row above (-1) or below (1) the wordmark, and its column in it. */
private class UnrolledSlot(val side: Float, val column: Int) {
    val direction get() = -side
}

// Ring tiles start at 30 degrees and run clockwise, so each half unrolls without crossing.
private val unrolledSlots = listOf(
    UnrolledSlot(side = 1f, column = 1),
    UnrolledSlot(side = 1f, column = 0),
    UnrolledSlot(side = 1f, column = -1),
    UnrolledSlot(side = -1f, column = -1),
    UnrolledSlot(side = -1f, column = 0),
    UnrolledSlot(side = -1f, column = 1),
)

private val momentsCollage = SplashPhoto(R.drawable.onboarding_memory_moments)
private val memoryCollage = SplashPhoto(R.drawable.onboarding_memory_collage)

private class WallPhoto(
    val photo: SplashPhoto,
    val crop: Rect = Rect(0f, 0f, 1f, 1f),
)

/** [level] places the row: -1 and 1 sit next to the ring, -2 and 2 beyond them. */
private class WallRow(val level: Int, val direction: Float, val photos: List<WallPhoto>)

private val wallRows = listOf(
    WallRow(
        level = -2,
        direction = 1f,
        photos = listOf(
            WallPhoto(memoryCollage, Rect(0.78f, 0.03f, 0.983f, 0.43f)),
            WallPhoto(momentsCollage, Rect(0.52f, 0.35f, 0.975f, 0.575f)),
            WallPhoto(memoryCollage, Rect(0.015f, 0.49f, 0.262f, 0.975f)),
            WallPhoto(memoryCollage, Rect(0.6f, 0.14f, 0.755f, 0.45f)),
        ),
    ),
    WallRow(
        level = -1,
        direction = -1f,
        photos = listOf(
            WallPhoto(momentsCollage, Rect(0.46f, 0.02f, 0.975f, 0.315f)),
            WallPhoto(SplashPhoto(R.drawable.onboarding_welcome_hero, sampleSize = 2)),
            WallPhoto(memoryCollage, Rect(0.015f, 0.02f, 0.262f, 0.455f)),
            WallPhoto(memoryCollage, Rect(0.46f, 0.69f, 0.755f, 0.975f)),
        ),
    ),
    WallRow(
        level = 1,
        direction = 1f,
        photos = listOf(
            WallPhoto(memoryCollage, Rect(0.78f, 0.465f, 0.983f, 0.975f)),
            WallPhoto(momentsCollage, Rect(0.025f, 0.35f, 0.44f, 0.575f)),
            WallPhoto(memoryCollage, Rect(0.42f, 0.12f, 0.6f, 0.6f)),
            WallPhoto(momentsCollage, Rect(0.025f, 0.7f, 0.46f, 0.92f)),
        ),
    ),
    WallRow(
        level = 2,
        direction = -1f,
        photos = listOf(
            WallPhoto(momentsCollage, Rect(0.66f, 0.64f, 0.985f, 0.86f)),
            WallPhoto(momentsCollage, Rect(0.025f, 0.02f, 0.35f, 0.335f)),
            WallPhoto(SplashPhoto(R.drawable.onboarding_fan_center, sampleSize = 2)),
            WallPhoto(memoryCollage, Rect(0.285f, 0.1f, 0.45f, 0.5f)),
        ),
    ),
)

@Composable
internal fun LaunchSplash(playAnimation: Boolean, onAnimationFinished: () -> Unit) {
    val showPhotos = remember { playAnimation }
    val elapsed = remember { Animatable(if (showPhotos) 0f else SplashDurationMillis.toFloat()) }
    val onFinished = rememberUpdatedState(onAnimationFinished)

    LaunchedEffect(playAnimation) {
        if (playAnimation) {
            elapsed.animateTo(
                SplashDurationMillis.toFloat(),
                tween(durationMillis = SplashDurationMillis, easing = LinearEasing),
            )
            onFinished.value()
        } else {
            elapsed.snapTo(SplashDurationMillis.toFloat())
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().background(DayFramesTheme.colors.bgBase),
        contentAlignment = Alignment.Center,
    ) {
        val artworkScale = minOf(maxWidth, maxHeight, 360.dp) / 360.dp
        if (showPhotos) {
            val resources = LocalContext.current.resources
            val ringBitmaps = remember(resources) {
                splashPhotos.map { photo ->
                    val options = BitmapFactory.Options().apply { inSampleSize = photo.sampleSize }
                    val bitmap = BitmapFactory.decodeResource(resources, photo.resource, options)
                    Bitmap.createBitmap(
                        bitmap, 0, 0, bitmap.width, (bitmap.height * photo.keepTop).roundToInt(),
                    ).asImageBitmap()
                }
            }
            SplashPhotoWall(elapsed.asState(), artworkScale, ringBitmaps)
            ringBitmaps.forEachIndexed { index, bitmap ->
                val slot = unrolledSlots[index]
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(RingTileSize.dp * artworkScale)
                        .graphicsLayer {
                            val time = elapsed.value
                            val start = 65f + index * 90f
                            val arrival = easedProgress(time, start, start + 860f)
                            val orbit = easedProgress(time, 340f, 1590f)
                            val unrollStart = RingUnrollMillis + abs(slot.column) * 90f
                            val unroll = easedProgress(time, unrollStart, unrollStart + 660f)
                            val count = rowCardCount(maxWidth.toPx(), (RowPitch.dp * artworkScale).toPx())
                            val exit = rowExit(time, slot.direction, 0.5f + slot.column / (count - 1f), depth = -1)
                            val angle = (30 + index * 60 - 72 * (1f - orbit)) * Math.PI / 180
                            val ringRadius = (84.dp * artworkScale).toPx()
                            val edgeRadius = maxOf(maxWidth, maxHeight).toPx() * 0.63f
                            val distance = ringRadius + (edgeRadius - ringRadius) * (1f - arrival)
                            val ringX = cos(angle).toFloat() * distance
                            val ringY = sin(angle).toFloat() * distance

                            val pitch = (RowPitch.dp * artworkScale).toPx()
                            val drift = (time - 2900f) * (0.022.dp * artworkScale).toPx()
                            val along = slot.column * pitch +
                                slot.direction * (drift + exit * maxWidth.toPx() * 0.85f)
                            val across = slot.side * ((UnrolledRowOffset.dp * artworkScale).toPx() + exit * pitch * 0.45f)
                            val tilt = RowTilt * Math.PI.toFloat() / 180f
                            translationX = lerp(ringX, along * cos(tilt) - across * sin(tilt), unroll)
                            translationY = lerp(ringY, along * sin(tilt) + across * cos(tilt), unroll)
                            rotationZ = RowTilt * unroll + slot.direction * 16f * exit
                            val ringScale = 1f + 0.9f * (1f - arrival)
                            scaleX = lerp(ringScale, RowCardSize / RingTileSize, unroll) * (1f - 0.18f * exit)
                            scaleY = scaleX
                            alpha = easedProgress(time, start, start + 240f) * rowExitAlpha(exit)
                            shape = RoundedCornerShape(lerp(19f, 24f * RingTileSize / RowCardSize, unroll).dp * artworkScale)
                            clip = true
                        },
                )
            }
        }
        Text(
            text = stringResource(R.string.dayline_wordmark),
            style = DayFramesTheme.typography.brandWordmark,
            color = DayFramesTheme.colors.textPrimary,
            maxLines = 1,
            modifier = Modifier.graphicsLayer {
                val reveal = easedProgress(elapsed.value, 430f, 860f)
                alpha = reveal
                scaleX = artworkScale * (0.88f + 0.12f * reveal)
                scaleY = scaleX
            },
        )
    }
}

@Composable
private fun SplashPhotoWall(
    elapsed: State<Float>,
    artworkScale: Float,
    ringBitmaps: List<ImageBitmap>,
) {
    val resources = LocalContext.current.resources
    val bitmaps by produceState(emptyMap<SplashPhoto, ImageBitmap>(), resources) {
        value = withContext(Dispatchers.IO) {
            wallRows.flatMap { it.photos }.map { it.photo }.distinct().associateWith { photo ->
                val options = BitmapFactory.Options().apply { inSampleSize = photo.sampleSize }
                BitmapFactory.decodeResource(resources, photo.resource, options)
                    .also { it.prepareToDraw() }
                    .asImageBitmap()
            }
        }
    }
    val cardPath = remember { Path() }

    Canvas(Modifier.fillMaxSize()) {
        val time = elapsed.value
        if (bitmaps.isEmpty() || time < WallEnterMillis) return@Canvas
        val card = (RowCardSize.dp * artworkScale).toPx()
        val pitch = (RowPitch.dp * artworkScale).toPx()
        // The wall opens up to make room for the two rows the ring unrolls into.
        val unroll = easedProgress(time, RingUnrollMillis, RingUnrollMillis + 750f)
        val innerRow = ((206f + 28f * unroll).dp * artworkScale).toPx()
        val drift = (time - 2100f) * (0.022.dp * artworkScale).toPx()
        val count = rowCardCount(size.width, pitch)
        val cornerRadius = CornerRadius((24.dp * artworkScale).toPx())
        cardPath.rewind()
        cardPath.addRoundRect(RoundRect(Rect(-card / 2, -card / 2, card / 2, card / 2), cornerRadius))

        rotate(RowTilt) {
            // The ring only fills the middle of its rows; these cards carry them to the screen edges.
            if (unroll > 0f) {
                for (side in listOf(-1f, 1f)) {
                    val direction = -side
                    val ownHalf = unrolledSlots.withIndex().filter { it.value.side == side }
                    val otherHalf = unrolledSlots.withIndex().filter { it.value.side != side }
                    val photos = (ownHalf.sortedBy { it.value.column } + otherHalf.sortedBy { it.value.column })
                        .map { it.index }
                    val half = (count - 1) / 2
                    for (column in -half..half) {
                        if (abs(column) < 2) continue
                        val exit = rowExit(time, direction, 0.5f + column / (count - 1f), depth = -1)
                        val photo = photos[(column + 1).mod(photos.size)]
                        val x = column * pitch * (1.5f - 0.5f * unroll) +
                            direction * ((time - 2900f) * (0.022.dp * artworkScale).toPx() + exit * size.width * 0.85f)
                        val y = side * ((UnrolledRowOffset.dp * artworkScale).toPx() + exit * pitch * 0.45f)
                        drawRowCard(
                            bitmap = ringBitmaps[photo],
                            crop = Rect(0f, 0f, 1f, 1f),
                            verticalBias = 0.5f,
                            position = Offset(x, y),
                            card = card,
                            cardPath = cardPath,
                            rotation = direction * 16f * exit,
                            scale = 1f - 0.18f * exit,
                            alpha = unroll * rowExitAlpha(exit),
                        )
                    }
                }
            }
            wallRows.forEachIndexed { rowIndex, row ->
                val depth = abs(row.level) - 1
                val side = if (row.level < 0) -1f else 1f
                val enterStart = WallEnterMillis + depth * 110f
                val enter = LinearOutSlowInEasing.transform(
                    ((time - enterStart) / 780f).coerceIn(0f, 1f),
                )
                val rowAlpha = enter * if (depth == 0) 0.9f else 0.5f
                val rowY = side * (innerRow + depth * pitch)
                val slide = row.direction * (drift - (1f - enter) * size.width * 0.75f)
                val stagger = if (rowIndex % 2 == 0) 0.25f else -0.25f

                repeat(count) { column ->
                    // Cards nearest the edge their row is heading for leave first.
                    val place = column / (count - 1f)
                    val exit = rowExit(time, row.direction, place, depth)
                    val alpha = rowAlpha * rowExitAlpha(exit)
                    if (alpha <= 0f) return@repeat

                    val photo = row.photos[column % row.photos.size]
                    val x = (column - (count - 1) / 2f + stagger) * pitch + slide +
                        row.direction * exit * size.width * 0.85f
                    val y = rowY + side * exit * pitch * 0.45f

                    drawRowCard(
                        bitmap = bitmaps.getValue(photo.photo),
                        crop = photo.crop,
                        verticalBias = 0.3f,
                        position = Offset(x, y),
                        card = card,
                        cardPath = cardPath,
                        rotation = row.direction * 16f * exit,
                        scale = 1f - 0.18f * exit,
                        alpha = alpha,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawRowCard(
    bitmap: ImageBitmap,
    crop: Rect,
    verticalBias: Float,
    position: Offset,
    card: Float,
    cardPath: Path,
    rotation: Float,
    scale: Float,
    alpha: Float,
) {
    if (alpha <= 0f) return
    val cropWidth = crop.width * bitmap.width
    val cropHeight = crop.height * bitmap.height
    val cropSide = minOf(cropWidth, cropHeight)
    val edge = ceil(card / 2).toInt()
    withTransform({
        translate(center.x + position.x, center.y + position.y)
        rotate(rotation, Offset.Zero)
        scale(scale, scale, Offset.Zero)
        clipPath(cardPath)
    }) {
        drawImage(
            image = bitmap,
            srcOffset = IntOffset(
                (crop.left * bitmap.width + (cropWidth - cropSide) / 2).roundToInt(),
                (crop.top * bitmap.height + (cropHeight - cropSide) * verticalBias).roundToInt(),
            ),
            srcSize = IntSize(cropSide.toInt(), cropSide.toInt()),
            dstOffset = IntOffset(-edge, -edge),
            dstSize = IntSize(edge * 2, edge * 2),
            alpha = alpha,
        )
    }
}

private fun rowCardCount(width: Float, pitch: Float): Int = ceil(width / pitch).toInt() + 3

/** Exit progress of the card at [place] (0 left, 1 right); those nearest the edge their row heads for go first. */
private fun rowExit(time: Float, direction: Float, place: Float, depth: Int): Float {
    val order = if (direction > 0f) 1f - place else place
    val start = TileExitStartMillis - 60f + depth * 45f + order * 160f
    return FastOutLinearInEasing.transform(((time - start) / 440f).coerceIn(0f, 1f))
}

private fun rowExitAlpha(exit: Float): Float = 1f - ((exit - 0.5f) / 0.5f).coerceIn(0f, 1f)

private fun easedProgress(time: Float, start: Float, end: Float): Float =
    FastOutSlowInEasing.transform(((time - start) / (end - start)).coerceIn(0f, 1f))
