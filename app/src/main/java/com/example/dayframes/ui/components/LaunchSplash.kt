package com.example.dayframes.ui.components

import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.dayframes.R
import com.example.dayframes.ui.theme.DayFramesTheme
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val SplashDurationMillis = 2820
private const val TileExitStartMillis = 2280f

private class SplashPhoto(@DrawableRes val resource: Int, val sampleSize: Int = 1)

private val splashPhotos = listOf(
    SplashPhoto(R.drawable.onboarding_fan_left, sampleSize = 4),
    SplashPhoto(R.drawable.prompt_chai),
    SplashPhoto(R.drawable.park_walk),
    SplashPhoto(R.drawable.sunday_gig),
    SplashPhoto(R.drawable.onboarding_fan_right, sampleSize = 4),
    SplashPhoto(R.drawable.prompt_flowers),
)

private val momentsCollage = SplashPhoto(R.drawable.onboarding_memory_moments, sampleSize = 4)

private class BackgroundPhoto(
    val position: Offset,
    val sizeDp: Int,
    val rotation: Float,
    val photo: SplashPhoto = momentsCollage,
    val crop: Rect? = null,
)

private val backgroundPhotos = listOf(
    BackgroundPhoto(Offset(-101f, -184f), 49, -12f, crop = Rect(0.025f, 0.02f, 0.425f, 0.315f)),
    BackgroundPhoto(Offset(39f, -205f), 46, 9f, crop = Rect(0.46f, 0.02f, 0.975f, 0.315f)),
    BackgroundPhoto(Offset(123f, -120f), 58, 13f, SplashPhoto(R.drawable.onboarding_welcome_hero, 4)),
    BackgroundPhoto(Offset(-132f, -66f), 43, -9f, crop = Rect(0.025f, 0.35f, 0.485f, 0.575f)),
    BackgroundPhoto(Offset(137f, 34f), 44, -10f, crop = Rect(0.52f, 0.35f, 0.975f, 0.575f)),
    BackgroundPhoto(Offset(-126f, 102f), 51, 11f, crop = Rect(0.025f, 0.605f, 0.525f, 0.985f)),
    BackgroundPhoto(Offset(101f, 143f), 53, -12f, crop = Rect(0.58f, 0.605f, 0.965f, 0.955f)),
    BackgroundPhoto(Offset(-27f, 191f), 45, 7f, SplashPhoto(R.drawable.onboarding_fan_center, 4)),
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
            SplashBackdrop(
                elapsed = elapsed.asState(),
                artworkScale = artworkScale,
                verticalScale = minOf(artworkScale, maxHeight / 500.dp),
            )
            val resources = LocalContext.current.resources
            val tileShape = RoundedCornerShape(19.dp * artworkScale)
            splashPhotos.forEachIndexed { index, photo ->
                val bitmap = remember(resources, photo) {
                    val options = BitmapFactory.Options().apply { inSampleSize = photo.sampleSize }
                    BitmapFactory.decodeResource(resources, photo.resource, options).asImageBitmap()
                }
                Image(
                    bitmap = bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(53.dp * artworkScale)
                        .graphicsLayer {
                            val time = elapsed.value
                            val start = 65f + index * 90f
                            val arrival = easedProgress(time, start, start + 860f)
                            val orbit = easedProgress(time, 340f, 1590f)
                            val exitStart = TileExitStartMillis + index * 22f
                            val exit = FastOutLinearInEasing.transform(
                                ((time - exitStart) / 380f).coerceIn(0f, 1f),
                            )
                            val angle = (30 + index * 60 - 72 * (1f - orbit) + 25 * exit) * Math.PI / 180
                            val ringRadius = (84.dp * artworkScale).toPx()
                            val edgeRadius = maxOf(maxWidth, maxHeight).toPx() * 0.63f
                            val exitTravel = (155.dp * artworkScale).toPx()
                            val distance = ringRadius + (edgeRadius - ringRadius) * (1f - arrival) + exitTravel * exit
                            translationX = cos(angle).toFloat() * distance
                            translationY = sin(angle).toFloat() * distance
                            scaleX = 1f + 0.9f * (1f - arrival) - 0.28f * exit
                            scaleY = scaleX
                            alpha = easedProgress(time, start, start + 240f) * (1f - exit)
                            shape = tileShape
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
private fun SplashBackdrop(elapsed: State<Float>, artworkScale: Float, verticalScale: Float) {
    val resources = LocalContext.current.resources
    val bitmaps = remember(resources) {
        backgroundPhotos.map { it.photo }.distinct().associateWith { photo ->
            val options = BitmapFactory.Options().apply { inSampleSize = photo.sampleSize }
            BitmapFactory.decodeResource(resources, photo.resource, options).asImageBitmap()
        }
    }
    val tileShape = RoundedCornerShape(14.dp * artworkScale)
    backgroundPhotos.forEachIndexed { index, tile ->
        val bitmap = bitmaps.getValue(tile.photo)
        val painter = remember(bitmap, tile) {
            val crop = tile.crop
            if (crop == null) {
                BitmapPainter(bitmap)
            } else {
                BitmapPainter(
                    image = bitmap,
                    srcOffset = IntOffset(
                        (crop.left * bitmap.width).roundToInt(),
                        (crop.top * bitmap.height).roundToInt(),
                    ),
                    srcSize = IntSize(
                        (crop.width * bitmap.width).roundToInt(),
                        (crop.height * bitmap.height).roundToInt(),
                    ),
                )
            }
        }
        Image(
            painter = painter,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(tile.sizeDp.dp * artworkScale)
                .graphicsLayer {
                    val time = elapsed.value
                    val appearStart = 1400f + index * 44f
                    val reveal = easedProgress(time, appearStart, appearStart + 410f)
                    val exitStart = TileExitStartMillis - 55f + index * 20f
                    val exit = easedProgress(time, exitStart, exitStart + 390f)
                    val spread = 0.8f + 0.2f * reveal + 0.36f * exit
                    translationX = (tile.position.x.dp * artworkScale).toPx() * spread
                    translationY = (tile.position.y.dp * verticalScale).toPx() * spread
                    rotationZ = tile.rotation * (0.55f + 0.45f * reveal + 0.5f * exit)
                    scaleX = 0.72f + 0.28f * reveal - 0.2f * exit
                    scaleY = scaleX
                    alpha = 0.64f * reveal * (1f - exit)
                    shape = tileShape
                    clip = true
                },
        )
    }
}

private fun easedProgress(time: Float, start: Float, end: Float): Float =
    FastOutSlowInEasing.transform(((time - start) / (end - start)).coerceIn(0f, 1f))
