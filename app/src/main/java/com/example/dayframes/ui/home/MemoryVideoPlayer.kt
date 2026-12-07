package com.example.dayframes.ui.home

import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

/**
 * Playback state for the 7B video viewer. One [MediaPlayer] per opened video moment, rendered into a
 * [TextureView] (not a SurfaceView) so it composites inside Compose: it follows the shared-element /
 * photoLayer transforms and can act as the Haze backdrop for the glass controls drawn over it.
 */
@Stable
internal class ViewerVideoState(initialDurationMs: Int) {
    /** What the user wants: playing or paused. */
    var playing by mutableStateOf(true)
    var muted by mutableStateOf(false)
    var positionMs by mutableIntStateOf(0)
    var durationMs by mutableIntStateOf(initialDurationMs)
    var prepared by mutableStateOf(false)
        internal set
    var firstFrameRendered by mutableStateOf(false)
        internal set
    var failed by mutableStateOf(false)
        internal set
    var videoAspect by mutableFloatStateOf(0f)
        internal set

    internal var player: MediaPlayer? = null
    internal var surface: Surface? = null

    fun togglePlayback() {
        playing = !playing
    }

    fun toggleMute() {
        muted = !muted
        val volume = if (muted) 0f else 1f
        player?.let { runCatching { it.setVolume(volume, volume) } }
    }

    /** Seeks to [fraction] of the clip; [precise] = final position (end of a drag or a tap). */
    fun seekTo(fraction: Float, precise: Boolean) {
        val total = durationMs.coerceAtLeast(1)
        val target = (fraction.coerceIn(0f, 1f) * total).toInt()
        positionMs = target
        val p = player ?: return
        if (!prepared) return
        runCatching {
            p.seekTo(
                target.toLong(),
                if (precise) MediaPlayer.SEEK_CLOSEST else MediaPlayer.SEEK_PREVIOUS_SYNC,
            )
        }
    }
}

/**
 * Creates and owns the [MediaPlayer] for [photo]. Playback only runs while [active] (open transition
 * finished, no edit sheet / delete dialog on top) and the screen is resumed. Released on dispose.
 */
@Composable
internal fun rememberViewerVideoState(photo: JournalPhoto, active: Boolean): ViewerVideoState {
    val state = remember(photo.id, photo.revision) {
        ViewerVideoState((photo.durationMs ?: 0L).toInt().coerceAtLeast(0))
    }

    DisposableEffect(state, photo.file) {
        val player = MediaPlayer()
        state.player = player
        runCatching {
            player.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                    .build(),
            )
            player.isLooping = true
            player.setOnPreparedListener { mp ->
                if (mp.duration > 0) state.durationMs = mp.duration
                val volume = if (state.muted) 0f else 1f
                runCatching { mp.setVolume(volume, volume) }
                state.prepared = true
            }
            player.setOnVideoSizeChangedListener { _, width, height ->
                if (width > 0 && height > 0) state.videoAspect = width.toFloat() / height
            }
            player.setOnInfoListener { _, what, _ ->
                if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) state.firstFrameRendered = true
                false
            }
            player.setOnErrorListener { _, _, _ ->
                state.failed = true
                state.prepared = false
                true
            }
            state.surface?.let { player.setSurface(it) }
            player.setDataSource(photo.file.path)
            player.prepareAsync()
        }.onFailure { state.failed = true }

        onDispose {
            state.player = null
            state.prepared = false
            runCatching { player.setSurface(null) }
            runCatching { player.release() }
        }
    }

    // Start / pause to follow the requested state.
    LaunchedEffect(state, state.prepared, state.playing, active) {
        val player = state.player ?: return@LaunchedEffect
        if (!state.prepared) return@LaunchedEffect
        runCatching {
            if (state.playing && active) {
                if (!player.isPlaying) player.start()
            } else if (player.isPlaying) {
                player.pause()
            }
        }
    }

    // Elapsed time for the scrubber.
    LaunchedEffect(state, state.prepared, state.playing, active) {
        if (!state.prepared) return@LaunchedEffect
        while (true) {
            val player = state.player ?: break
            runCatching { state.positionMs = player.currentPosition.coerceAtLeast(0) }
            if (!(state.playing && active)) break
            delay(100)
        }
    }

    // Pause when the app goes to the background.
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle, state) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE) state.playing = false
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    return state
}

/**
 * The video frames, centre-cropped to fill the box like the photo (ContentScale.Crop). Stays fully
 * transparent until the first frame is rendered, so the still thumbnail underneath never flashes.
 */
@Composable
internal fun ViewerVideoSurface(
    state: ViewerVideoState,
    aspectRatio: Float?,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier.clipToBounds(), contentAlignment = Alignment.Center) {
        val ratio = aspectRatio?.takeIf { it > 0f } ?: state.videoAspect.takeIf { it > 0f }
        val boxW = maxWidth
        val boxH = maxHeight
        val (w, h) = if (ratio == null || boxH.value <= 0f) {
            boxW to boxH
        } else if (boxW.value / boxH.value > ratio) {
            boxW to (boxW.value / ratio).dp
        } else {
            (boxH.value * ratio).dp to boxH
        }
        Box(
            Modifier
                .requiredSize(w, h)
                .graphicsLayer { alpha = if (state.firstFrameRendered) 1f else 0f },
        ) {
            AndroidView(
                factory = { context ->
                    TextureView(context).apply {
                        isOpaque = false
                        surfaceTextureListener = ViewerSurfaceListener(state)
                    }
                },
                modifier = Modifier.requiredSize(w, h),
            )
        }
    }
}

private class ViewerSurfaceListener(private val state: ViewerVideoState) : TextureView.SurfaceTextureListener {
    override fun onSurfaceTextureAvailable(texture: SurfaceTexture, width: Int, height: Int) {
        val created = Surface(texture)
        state.surface = created
        state.player?.let { runCatching { it.setSurface(created) } }
    }

    override fun onSurfaceTextureSizeChanged(texture: SurfaceTexture, width: Int, height: Int) = Unit

    override fun onSurfaceTextureDestroyed(texture: SurfaceTexture): Boolean {
        state.player?.let { runCatching { it.setSurface(null) } }
        state.surface?.release()
        state.surface = null
        return true
    }

    override fun onSurfaceTextureUpdated(texture: SurfaceTexture) {
        if (!state.firstFrameRendered) state.firstFrameRendered = true
    }
}
