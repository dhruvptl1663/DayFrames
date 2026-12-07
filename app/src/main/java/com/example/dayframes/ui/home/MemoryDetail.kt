package com.example.dayframes.ui.home

import android.Manifest
import android.app.Activity
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.dayframes.R
import com.example.dayframes.ui.camera.MemoryReview
import com.example.dayframes.ui.components.DaylineGlassCard
import com.example.dayframes.ui.components.DaylineGlassStyle
import com.example.dayframes.ui.components.DaylineIconCircleButton
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.components.resolveMoodDisplay
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.ambientScreenBackground
import com.example.dayframes.ui.theme.topAmbientGlow
import com.example.dayframes.ui.theme.InterFont
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

@Stable
internal class MemoryActionState(
    private val context: android.content.Context,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val journal: JournalPhotos,
    private val requestWritePermission: (JournalPhoto) -> Unit,
) {
    var optionsId by mutableStateOf<String?>(null)
    var editingId by mutableStateOf<String?>(null)
    var confirmDeleteId by mutableStateOf<String?>(null)
    var busy by mutableStateOf(false)
        private set

    private fun message(label: Int) = Toast.makeText(context, label, Toast.LENGTH_SHORT).show()

    private fun perform(action: suspend () -> Unit) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                message(R.string.memory_action_failed)
            } finally {
                busy = false
            }
        }
    }

    fun export(photo: JournalPhoto) = perform {
        saveMemoryToGallery(context, photo)
        message(R.string.saved_to_gallery)
    }

    fun openOptions(photo: JournalPhoto) {
        if (!busy) optionsId = photo.id
    }

    fun dismissOptions() {
        optionsId = null
    }

    fun dismissEdit() {
        editingId = null
    }

    fun dismissDelete() {
        confirmDeleteId = null
    }

    fun selectOption(photo: JournalPhoto, action: MemoryOption) {
        optionsId = null
        when (action) {
            MemoryOption.Edit -> editingId = photo.id
            MemoryOption.Share -> perform { shareMemory(context, photo) }
            MemoryOption.Save -> {
                if (Build.VERSION.SDK_INT < 29 && ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    requestWritePermission(photo)
                } else {
                    export(photo)
                }
            }
            MemoryOption.Delete -> confirmDeleteId = photo.id
        }
    }

    fun togglePin(photo: JournalPhoto) = perform {
        journal.togglePin(photo)
    }

    fun saveEdit(photo: JournalPhoto, caption: String, place: String, mood: String?) = perform {
        journal.edit(photo, caption, place, mood)
        editingId = null
    }

    fun confirmDelete(photo: JournalPhoto) {
        confirmDeleteId = null
        perform { journal.delete(photo) }
    }
}

@Composable
internal fun rememberMemoryActions(journal: JournalPhotos): MemoryActionState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingSave by remember { mutableStateOf<JournalPhoto?>(null) }
    lateinit var state: MemoryActionState
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val photo = pendingSave
        pendingSave = null
        if (granted && photo != null) state.export(photo)
        else Toast.makeText(context, R.string.gallery_permission_needed, Toast.LENGTH_SHORT).show()
    }
    state = remember(context, scope, journal) {
        MemoryActionState(context, scope, journal) { photo ->
            pendingSave = photo
            permission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
        }
    }
    return state
}

@Composable
internal fun MemoryDetail(
    photo: JournalPhoto,
    journal: JournalPhotos,
    motion: PhotoTransition,
    progress: State<Float>,
    origin: Float,
    preview: Bitmap?,
    close: () -> Unit,
    recentPlaces: List<String> = emptyList(),
) {
    val actions = rememberMemoryActions(journal)
    val animated = motionEnabled()
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val isEditing = actions.editingId == photo.id

    ImmersivePreview()
    val locale = LocalConfiguration.current.locales[0]
    val shortDate = photo.date.format(remember(locale) { DateTimeFormatter.ofPattern("EEEE, d MMM", locale) })
    val fullDate = photo.date.format(remember(locale) { DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", locale) })
    val weekday = photo.date.format(remember(locale) { DateTimeFormatter.ofPattern("EEEE", locale) })
    val timeText = photo.capturedAt?.format(remember(locale) {
        DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)
    })

    val initialPreview = preview ?: thumbnail(photo)
    val aspectRatio = photo.aspectRatio?.takeIf { it > 0f }
        ?: initialPreview?.let { it.width.toFloat() / it.height.coerceAtLeast(1) }
    val imageBounds = if (aspectRatio != null) Modifier.aspectRatio(aspectRatio) else Modifier.fillMaxSize()

    var chromeVisible by remember { mutableStateOf(true) }
    var menuOpen by remember(photo.id) { mutableStateOf(false) }
    val chromeAlpha by animateFloatAsState(
        targetValue = if (chromeVisible) 1f else 0f,
        animationSpec = if (animated) tween(200, easing = FastOutSlowInEasing) else snap(),
        label = "DetailChromeAlpha",
    )

    var videoPlaying by remember(photo.id) { mutableStateOf(true) }
    var videoMuted by remember(photo.id) { mutableStateOf(false) }
    var videoPositionMs by remember(photo.id) { mutableIntStateOf(0) }
    var videoDurationMs by remember(photo.id) {
        mutableIntStateOf((photo.durationMs ?: 0L).toInt().coerceAtLeast(0))
    }
    var mediaPlayerRef by remember(photo.id) { mutableStateOf<MediaPlayer?>(null) }
    var videoViewRef by remember(photo.id) { mutableStateOf<VideoView?>(null) }

    LaunchedEffect(photo.id, photo.isVideo, videoPlaying) {
        if (!photo.isVideo) return@LaunchedEffect
        while (true) {
            val view = videoViewRef
            if (view != null) {
                val dur = view.duration
                if (dur > 0) videoDurationMs = dur
                videoPositionMs = view.currentPosition.coerceAtLeast(0)
            }
            delay(180)
        }
    }

    LaunchedEffect(videoMuted, mediaPlayerRef) {
        val player = mediaPlayerRef ?: return@LaunchedEffect
        val vol = if (videoMuted) 0f else 1f
        runCatching { player.setVolume(vol, vol) }
    }

    fun toggleVideoPlayback() {
        val view = videoViewRef ?: return
        if (videoPlaying) {
            runCatching { view.pause() }
            videoPlaying = false
        } else {
            runCatching { view.start() }
            videoPlaying = true
        }
    }

    fun seekVideoTo(fraction: Float) {
        val view = videoViewRef ?: return
        val total = videoDurationMs.coerceAtLeast(1)
        val target = (fraction.coerceIn(0f, 1f) * total).toInt()
        runCatching { view.seekTo(target) }
        videoPositionMs = target
    }

    val tapInteraction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .fillMaxSize()
            .ambientScreenBackground(baseColor = Color.Black)
            .clickable(
                interactionSource = tapInteraction,
                indication = null,
                onClick = {
                    if (menuOpen) menuOpen = false
                    else chromeVisible = !chromeVisible
                },
            )
            .semantics { paneTitle = photo.title ?: shortDate },
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxSize()
                .then(motion.bounds(photo))
                .photoLayer({ origin }) {
                    if (motion.enabled) 1f - progress.value else 0f
                },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = if (aspectRatio != null && aspectRatio > 0.72f) {
                    Modifier.fillMaxSize()
                } else {
                    imageBounds.fillMaxSize()
                },
            ) {
                JournalImage(
                    photo,
                    2400,
                    Modifier.fillMaxSize(),
                    scale = ContentScale.Crop,
                    preview = initialPreview,
                    showVideoBadge = false,
                )
                if (photo.isVideo && progress.value >= 0.95f) {
                    AndroidView(
                        factory = { ctx ->
                            VideoView(ctx).apply {
                                videoViewRef = this
                                setVideoURI(Uri.fromFile(photo.file))
                                setOnPreparedListener { player ->
                                    mediaPlayerRef = player
                                    player.isLooping = true
                                    val vol = if (videoMuted) 0f else 1f
                                    runCatching { player.setVolume(vol, vol) }
                                    if (player.duration > 0) videoDurationMs = player.duration
                                    if (videoPlaying) start()
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(140.dp)
                .graphicsLayer { alpha = progress.value * chromeAlpha }
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.48f), Color.Transparent),
                    ),
                )
                .topAmbientGlow(strength = 0.16f),
        )

        val overlayAlpha = progress.value * chromeAlpha
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = overlayAlpha },
        ) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                DaylineIconCircleButton(
                    icon = R.drawable.ic_dl_chevron_left,
                    contentDescription = stringResource(R.string.close),
                    onClick = { if (chromeVisible) close() },
                    size = 40.dp,
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (timeText != null) {
                        Text(
                            text = timeText,
                            style = typography.headline,
                            color = colors.textPrimary,
                        )
                    }
                    Text(
                        text = shortDate,
                        style = typography.timestamp,
                        color = colors.textPrimary.copy(alpha = 0.78f),
                    )
                }

                DaylineIconCircleButton(
                    icon = R.drawable.ic_dl_ellipsis,
                    contentDescription = stringResource(R.string.memory_options),
                    onClick = {
                        if (chromeVisible && !actions.busy) {
                            menuOpen = !menuOpen
                        }
                    },
                    enabled = chromeVisible && !actions.busy,
                    size = 40.dp,
                )
            }

            if (photo.isVideo) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(bottom = 80.dp)
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                        .clickable(enabled = chromeVisible) { toggleVideoPlayback() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(if (videoPlaying) R.drawable.ic_dl_pause else R.drawable.ic_dl_play),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            AnimatedVisibility(
                visible = menuOpen && chromeVisible,
                enter = fadeIn(tween(150)) + slideInVertically(tween(150)) { -it / 6 },
                exit = fadeOut(tween(120)) + slideOutVertically(tween(120)) { -it / 6 },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(top = 58.dp, end = 16.dp),
            ) {
                MemoryOverflowMenu(
                    pinned = photo.pinned,
                    onEdit = {
                        menuOpen = false
                        actions.selectOption(photo, MemoryOption.Edit)
                    },
                    onTogglePin = {
                        menuOpen = false
                        actions.togglePin(photo)
                    },
                    onDelete = {
                        menuOpen = false
                        actions.selectOption(photo, MemoryOption.Delete)
                    },
                )
            }

            val moodDisplay = resolveMoodDisplay(photo.mood)
            val caption = photo.title?.trim()?.takeIf { it.isNotEmpty() }
            val place = photo.location?.trim()?.takeIf { it.isNotEmpty() }
            val footer = listOfNotNull(fullDate, timeText).joinToString(" · ")

            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 14.dp, vertical = 12.dp)
                    .graphicsLayer {
                        translationY = (1f - progress.value) * 18.dp.toPx() + (1f - chromeAlpha) * 10.dp.toPx()
                    },
            ) {
                DaylineGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    style = DaylineGlassStyle.Bar,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (moodDisplay != null || photo.pinned) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (moodDisplay != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(colors.bgGlass)
                                            .border(1.dp, colors.strokeHairline, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = moodDisplay.emoji,
                                            fontSize = 18.sp,
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = moodDisplay.label,
                                        style = typography.headline,
                                        color = colors.textPrimary,
                                    )
                                }
                                Spacer(Modifier.weight(1f))
                                if (photo.pinned) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_dl_star_fill),
                                        contentDescription = stringResource(R.string.dayline_favorites),
                                        tint = colors.accentAmber,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable { actions.togglePin(photo) },
                                    )
                                }
                            }
                        }

                        if (caption != null) {
                            Text(
                                text = caption,
                                style = typography.displayTitle2.copy(fontSize = 19.sp, fontWeight = FontWeight.Medium),
                                color = colors.textPrimary,
                            )
                        }

                        if (photo.isVideo) {
                            VideoScrubberBar(
                                playing = videoPlaying,
                                muted = videoMuted,
                                positionMs = videoPositionMs,
                                durationMs = videoDurationMs,
                                onTogglePlay = ::toggleVideoPlayback,
                                onToggleMute = { videoMuted = !videoMuted },
                                onSeek = ::seekVideoTo,
                            )
                        }

                        if (place != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_dl_pin),
                                    contentDescription = null,
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = place,
                                    style = typography.footnote,
                                    color = colors.textSecondary,
                                )
                            }

                            ViewerPlaceMapStrip(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(64.dp),
                            )
                        }

                        Text(
                            text = footer,
                            style = typography.timestamp,
                            color = colors.textTertiary,
                        )
                    }
                }
            }
        }
    }

    if (actions.optionsId == photo.id) {
        MemoryOptionsSheet(
            onDismiss = { actions.dismissOptions() },
            onSelect = { actions.selectOption(photo, it) },
        )
    }
    if (actions.confirmDeleteId == photo.id) {
        DeleteMemoryDialog(
            dayLabel = weekday,
            onDismiss = { actions.dismissDelete() },
            onConfirm = { actions.confirmDelete(photo) },
        )
    }
    AnimatedVisibility(
        visible = isEditing,
        enter = if (animated) {
            slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 8 } + fadeIn(tween(220))
        } else {
            EnterTransition.None
        },
        exit = if (animated) {
            slideOutVertically(tween(220, easing = FastOutSlowInEasing)) { it / 8 } + fadeOut(tween(180))
        } else {
            ExitTransition.None
        },
    ) {
        MemoryReview(
            photo,
            saving = actions.busy,
            failed = false,
            editing = true,
            recentPlaces = recentPlaces,
            onBack = { actions.dismissEdit() },
            onDelete = {
                actions.dismissEdit()
                actions.selectOption(photo, MemoryOption.Delete)
            },
            onSave = { caption, place, mood ->
                actions.saveEdit(photo, caption, place, mood)
            },
        )
    }
}

@Composable
internal fun MemoryOverflowMenu(
    pinned: Boolean,
    onEdit: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = colors.bgCard.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, colors.strokeStrong),
        modifier = Modifier.width(210.dp),
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            ViewerMenuRow(
                icon = R.drawable.ic_dl_pencil,
                label = stringResource(R.string.dayline_edit),
                tint = colors.textPrimary,
                onClick = onEdit,
            )
            ViewerMenuRow(
                icon = if (pinned) R.drawable.ic_dl_star_fill else R.drawable.ic_dl_star,
                label = stringResource(if (pinned) R.string.dayline_unpin_favorites else R.string.dayline_pin_favorites),
                tint = if (pinned) colors.accentAmber else colors.textPrimary,
                onClick = onTogglePin,
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                color = colors.strokeHairline,
            )
            ViewerMenuRow(
                icon = R.drawable.ic_dl_trash,
                label = stringResource(R.string.dayline_delete),
                tint = colors.statusDanger,
                onClick = onDelete,
            )
        }
    }
}

@Composable
private fun ViewerMenuRow(
    icon: Int,
    label: String,
    tint: Color,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = DayFramesTheme.typography.calloutMedium,
            color = tint,
        )
    }
}

@Composable
private fun VideoScrubberBar(
    playing: Boolean,
    muted: Boolean,
    positionMs: Int,
    durationMs: Int,
    onTogglePlay: () -> Unit,
    onToggleMute: () -> Unit,
    onSeek: (Float) -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val safeDuration = durationMs.coerceAtLeast(1000)
    val fraction = (positionMs.toFloat() / safeDuration).coerceIn(0f, 1f)
    var barWidthPx by remember { mutableIntStateOf(1) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            painter = painterResource(if (playing) R.drawable.ic_dl_pause else R.drawable.ic_dl_play),
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier
                .size(18.dp)
                .clickable(onClick = onTogglePlay),
        )
        Text(
            text = formatDurationMmSs(positionMs),
            style = typography.timestamp,
            color = colors.textSecondary,
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(20.dp)
                .onSizeChanged { barWidthPx = it.width.coerceAtLeast(1) }
                .pointerInput(barWidthPx) {
                    detectTapGestures { offset ->
                        onSeek((offset.x / barWidthPx.toFloat()).coerceIn(0f, 1f))
                    }
                }
                .pointerInput(barWidthPx) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onSeek((change.position.x / barWidthPx.toFloat()).coerceIn(0f, 1f))
                    }
                },
            contentAlignment = Alignment.CenterStart,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
            ) {
                drawLine(
                    color = colors.strokeStrong,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = size.height,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = Color.White,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width * fraction, size.height / 2f),
                    strokeWidth = size.height,
                    cap = StrokeCap.Round,
                )
            }
        }
        Text(
            text = formatDurationMmSs(safeDuration),
            style = typography.timestamp,
            color = colors.textSecondary,
        )
        Icon(
            painter = painterResource(if (muted) R.drawable.ic_dl_speaker_off else R.drawable.ic_dl_speaker),
            contentDescription = null,
            tint = colors.textPrimary,
            modifier = Modifier
                .size(18.dp)
                .clickable(onClick = onToggleMute),
        )
    }
}

private fun formatDurationMmSs(ms: Int): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    return String.format(Locale.US, "%d:%02d", mins, secs)
}

@Composable
private fun ViewerPlaceMapStrip(modifier: Modifier = Modifier) {
    val colors = DayFramesTheme.colors
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF15181E)),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val streetColor = Color(0xFF212630)
            drawLine(
                color = streetColor,
                start = Offset(0f, size.height * 0.28f),
                end = Offset(size.width, size.height * 0.16f),
                strokeWidth = 6.dp.toPx(),
            )
            drawLine(
                color = streetColor,
                start = Offset(size.width * 0.62f, 0f),
                end = Offset(size.width * 0.64f, size.height),
                strokeWidth = 7.dp.toPx(),
            )
            drawLine(
                color = streetColor.copy(alpha = 0.6f),
                start = Offset(0f, size.height * 0.72f),
                end = Offset(size.width * 0.5f, size.height * 0.64f),
                strokeWidth = 3.dp.toPx(),
            )
        }
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(colors.accentAmberSoft),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(colors.accentAmber),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                )
            }
        }
    }
}

@Composable
internal fun DeleteMemoryDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
    dayLabel: String? = null,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val title = if (dayLabel != null) {
        stringResource(R.string.dayline_delete_confirm_title, dayLabel)
    } else {
        stringResource(R.string.delete_memory)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.56f))
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = colors.bgCard,
                border = BorderStroke(1.dp, colors.strokeStrong),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 22.dp, vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(colors.statusDanger),
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = title,
                        style = typography.displayTitle2.copy(fontSize = 19.sp),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.dayline_delete_confirm_body),
                        style = typography.footnote,
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(22.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        DaylinePillButton(
                            label = stringResource(R.string.dayline_keep),
                            onClick = onDismiss,
                            style = DaylinePillStyle.Glass,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        )
                        DaylinePillButton(
                            label = stringResource(R.string.dayline_delete),
                            onClick = onConfirm,
                            style = DaylinePillStyle.Danger,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImmersivePreview() {
    val view = LocalView.current
    DisposableEffect(view) {
        val window = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }
            .filterIsInstance<Activity>().firstOrNull()?.window
        if (window == null) return@DisposableEffect onDispose { }
        val controller = WindowCompat.getInsetsController(window, view)
        val behavior = controller.systemBarsBehavior
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller.show(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = behavior
        }
    }
}

internal enum class MemoryOption(val label: Int, val icon: Int) {
    Edit(R.string.edit_memory, R.drawable.memory_edit),
    Share(R.string.share_memory, R.drawable.memory_share),
    Save(R.string.save_to_gallery, R.drawable.memory_download),
    Delete(R.string.delete_memory, R.drawable.memory_delete),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MemoryOptionsSheet(onDismiss: () -> Unit, onSelect: (MemoryOption) -> Unit) {
    val colors = DayFramesTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        containerColor = colors.bgCard,
        contentColor = colors.textPrimary,
        scrimColor = Color.Black.copy(alpha = 0.58f),
        dragHandle = { HomeSheetHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(R.string.memory_options),
                color = colors.textPrimary,
                fontFamily = InterFont,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
            )
            MemoryOption.entries.forEachIndexed { index, option ->
                val destructive = option == MemoryOption.Delete
                if (destructive) {
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = colors.strokeHairline,
                    )
                }
                HomeMenuRow(
                    icon = option.icon,
                    label = stringResource(option.label),
                    tint = if (destructive) colors.statusDanger else colors.textPrimary,
                    modifier = Modifier.enterSoftly(index),
                    onClick = { onSelect(option) },
                )
            }
        }
    }
}
