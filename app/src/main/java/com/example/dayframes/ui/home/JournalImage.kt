package com.example.dayframes.ui.home

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.example.dayframes.R
import com.example.dayframes.ui.theme.InterFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

internal const val FeedImageSize = 960

private data class ImageKey(val file: java.io.File, val revision: Long, val size: Int)
private val images = object : LruCache<ImageKey, Bitmap>(
    (Runtime.getRuntime().maxMemory() / 8).coerceAtMost(32L * 1024 * 1024).toInt()
) {
    override fun sizeOf(key: ImageKey, value: Bitmap) = value.allocationByteCount
}

internal fun thumbnail(photo: JournalPhoto): Bitmap? = images.get(ImageKey(photo.file, photo.revision, FeedImageSize))

@Composable
internal fun JournalImage(
    photo: JournalPhoto, size: Int, modifier: Modifier, scale: ContentScale = ContentScale.Crop,
    preview: Bitmap? = null, alignment: Alignment = Alignment.Center, showVideoBadge: Boolean = true,
    showLoadingIndicator: Boolean = true,
) {
    val key = remember(photo, size) { ImageKey(photo.file, photo.revision, size) }
    val initial = remember(key) { images.get(key) ?: preview }
    var bitmap by remember(key) { mutableStateOf(initial) }
    var failed by remember(key) { mutableStateOf(false) }
    val animated = motionEnabled()
    LaunchedEffect(key) {
        val result = images.get(key) ?: withContext(Dispatchers.IO) {
            try {
                decodeMediaThumbnail(photo, size)?.also { images.put(key, it) }
            } catch (_: IOException) { null } catch (_: RuntimeException) { null }
        }
        if (result != null) bitmap = result else failed = true
    }
    val revealAlpha by animateFloatAsState(
        targetValue = if (bitmap != null) 1f else 0f,
        animationSpec = if (!animated || initial != null) {
            snap()
        } else {
            tween(durationMillis = 220, easing = FastOutSlowInEasing)
        },
        label = "ImageReveal",
    )
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
        val image = bitmap
        if (image != null) {
            Image(
                image.asImageBitmap(),
                stringResource(R.string.memory_for_date, photo.date.toString()),
                Modifier.fillMaxSize().graphicsLayer { alpha = revealAlpha },
                contentScale = scale,
                alignment = alignment,
            )
            if (showVideoBadge && photo.isVideo) {
                VideoDurationBadge(
                    durationMs = photo.durationMs,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                )
            }
        } else if (failed) Text(stringResource(R.string.photo_unavailable))
        else if (showLoadingIndicator) {
            CircularProgressIndicator(
                Modifier.size(22.dp),
                color = Color.White.copy(alpha = 0.45f),
                strokeWidth = 2.dp,
            )
        }
    }
}

@Composable
internal fun VideoDurationBadge(
    durationMs: Long?,
    modifier: Modifier = Modifier,
) {
    val label = remember(durationMs) {
        val secs = ((durationMs ?: 0L) / 1000L).coerceAtLeast(0L)
        if (durationMs != null) "▶ ${secs / 60}:${(secs % 60).toString().padStart(2, '0')}" else "▶"
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.58f))
            .border(0.75.dp, Color.White.copy(alpha = 0.24f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            color = Color.White,
            fontFamily = InterFont,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
        )
    }
}
