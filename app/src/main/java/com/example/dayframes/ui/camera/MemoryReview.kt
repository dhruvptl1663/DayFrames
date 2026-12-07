package com.example.dayframes.ui.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.text.format.DateFormat
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.dayframes.R
import com.example.dayframes.ui.components.DaylineGlassStyle
import com.example.dayframes.ui.components.DaylineIconCircleButton
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.components.daylineGlass
import com.example.dayframes.ui.components.daylineHazeSource
import com.example.dayframes.ui.components.dropShadow
import com.example.dayframes.ui.components.rememberDaylineHazeState
import com.example.dayframes.ui.components.topInnerHighlight
import com.example.dayframes.ui.home.JournalImage
import com.example.dayframes.ui.home.JournalPhoto
import com.example.dayframes.ui.home.formatVideoDuration
import com.example.dayframes.ui.home.isVideo
import com.example.dayframes.ui.home.motionEnabled
import com.example.dayframes.ui.home.pressScale
import com.example.dayframes.ui.home.withImageDimensions
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.ambientScreenBackground
import com.example.dayframes.ui.theme.topAmbientGlow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.util.Locale

internal enum class MemoryMood(val emoji: String, val label: Int, val tint: Color) {
    Calm("😌", R.string.mood_calm, Color(0xFFB4DEC9)),
    Happy("😊", R.string.mood_happy, Color(0xFFF4D58F)),
    Loved("🥰", R.string.mood_loved, Color(0xFFF5B7C5)),
    FiredUp("🔥", R.string.mood_fired_up, Color(0xFFF4B699)),
    Low("😢", R.string.mood_low, Color(0xFFB8CFF4)),
    Tired("😴", R.string.mood_tired, Color(0xFFC5BFE8)),
    Amazed("🤩", R.string.mood_amazed, Color(0xFFF5C16C)),
    Flat("😐", R.string.mood_flat, Color(0xFFA1A1A6)),
}

private enum class PlaceActionMode {
    UseCurrent,
    PickOnMap,
    Hide,
}

/** Figma "Review Controls" / "Edit Top" bar height under the status bar. */
private val ReviewControlsHeight = 56.dp
private val EditTopHeight = 60.dp
private val ReviewActionHeight = 52.dp
private val ReviewActionGap = 8.dp

/**
 * Figma 6 · Review + Details (6A photo, 6B place picker, 6C video + location error),
 * 8 · Edit Moment (8A prefilled sheet) and 13C/13D (saving spinner, save failed toast).
 *
 * The preview is the Haze source for the glass controls drawn over it.
 * The "Add to today" / "Edit moment" sheet is the Figma Bottom Sheet: #141416, top radius 32,
 * hairline, 1 px inner highlight and a y12 / r32 black 45% drop shadow.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun MemoryReview(
    photo: JournalPhoto,
    saving: Boolean,
    failed: Boolean,
    editing: Boolean = false,
    recentPlaces: List<String> = emptyList(),
    onBack: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (String, String, String?) -> Unit,
) {
    val context = LocalContext.current
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val animated = motionEnabled()
    val locale = LocalConfiguration.current.locales[0]
    val clockPattern = if (DateFormat.is24HourFormat(context)) "Hm" else "hm"
    val timeText = photo.capturedAt?.format(
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, clockPattern), locale),
    )
    val dateText = photo.date.format(DateTimeFormatter.ofPattern("EEE, d MMM", locale))
    val subtitleMeta = buildString {
        append(dateText)
        if (timeText != null) append(" · $timeText")
        if (photo.isVideo) append(" · Video ${formatVideoDuration(photo.durationMs)}")
    }

    var caption by rememberSaveable(photo.id) { mutableStateOf(photo.title.orEmpty().take(80)) }
    var place by rememberSaveable(photo.id) { mutableStateOf(photo.location.orEmpty()) }
    var mood by rememberSaveable(photo.id) { mutableStateOf(photo.mood) }
    var detectedPlace by rememberSaveable(photo.id) { mutableStateOf<String?>(null) }
    var locationFailed by rememberSaveable(photo.id) { mutableStateOf(false) }
    var detailsOpen by rememberSaveable(photo.id) { mutableStateOf(false) }
    var pickingPlace by rememberSaveable(photo.id) { mutableStateOf(false) }
    var placeMode by rememberSaveable(photo.id) {
        mutableStateOf(
            when {
                !photo.location.isNullOrBlank() -> PlaceActionMode.UseCurrent
                editing -> PlaceActionMode.Hide
                else -> PlaceActionMode.UseCurrent
            },
        )
    }
    var videoStarted by remember(photo.id) { mutableStateOf(false) }
    var playingVideo by remember(photo.id) { mutableStateOf(false) }
    val showingDetails = editing || detailsOpen

    LaunchedEffect(photo.id, showingDetails) {
        if (!editing && showingDetails && place.isBlank() && placeMode == PlaceActionMode.UseCurrent) {
            val resolved = withContext(Dispatchers.IO) { readDevicePlace(context) }
            if (resolved != null && place.isBlank() && placeMode == PlaceActionMode.UseCurrent) {
                detectedPlace = resolved
                place = resolved
                locationFailed = false
            }
        }
    }

    fun save() {
        if (saving) return
        if (showingDetails) {
            onSave(caption.trim(), place.trim(), mood)
        } else {
            onSave("", "", null)
        }
    }

    BackHandler {
        when {
            saving -> Unit
            pickingPlace -> pickingPlace = false
            detailsOpen -> detailsOpen = false
            else -> onBack()
        }
    }

    val haze = rememberDaylineHazeState()
    val topBarHeight = if (editing) EditTopHeight else ReviewControlsHeight
    val fitPhoto = !editing && !photo.isVideo
    var aspectRatio by remember(photo.file, photo.revision, photo.aspectRatio) { mutableStateOf(photo.aspectRatio) }
    LaunchedEffect(photo, fitPhoto) {
        if (fitPhoto && aspectRatio == null) {
            aspectRatio = withContext(Dispatchers.IO) { photo.withImageDimensions().aspectRatio }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .ambientScreenBackground(),
    ) {
        val actionsSideBySide = maxWidth >= 360.dp && LocalDensity.current.fontScale <= 1.15f
        val actionsHeight = if (actionsSideBySide) ReviewActionHeight else ReviewActionHeight * 2 + ReviewActionGap
        val previewInsets = if (fitPhoto) {
            Modifier
                .statusBarsPadding()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 16.dp, end = 16.dp, top = topBarHeight + 8.dp, bottom = actionsHeight + 24.dp)
        } else {
            Modifier
        }
        val previewFrame = if (fitPhoto) {
            val ratio = aspectRatio?.takeIf { it > 0f && it.isFinite() }
            val frameSize = if (ratio != null) Modifier.aspectRatio(ratio) else Modifier.fillMaxSize()
            frameSize.clip(RoundedCornerShape(DayFramesTheme.radii.xl))
        } else {
            Modifier.fillMaxSize()
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .daylineHazeSource(haze)
                .then(previewInsets),
            contentAlignment = Alignment.Center,
        ) {
            JournalImage(
                photo = photo,
                size = 1600,
                modifier = previewFrame,
                scale = if (fitPhoto) ContentScale.Fit else ContentScale.Crop,
                showVideoBadge = false,
            )
            if (photo.isVideo && videoStarted) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(Uri.fromFile(photo.file))
                            setOnPreparedListener { mp -> mp.isLooping = true }
                            start()
                        }
                    },
                    update = { view ->
                        if (playingVideo && !view.isPlaying) {
                            view.start()
                        } else if (!playingVideo && view.isPlaying) {
                            view.pause()
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            if (!fitPhoto) {
                Box(
                    Modifier
                        .matchParentSize()
                        .topAmbientGlow(strength = 0.12f),
                )
            }
        }

        // Top controls: Retake (review) or back + "Edit moment" (edit).
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(topBarHeight)
                .padding(horizontal = DayFramesTheme.spacing.space20),
        ) {
            if (editing) {
                DaylineIconCircleButton(
                    icon = R.drawable.ic_dl_chevron_left,
                    contentDescription = stringResource(R.string.review_back),
                    onClick = { if (!saving) onBack() },
                    size = 44.dp,
                    iconSize = 22.dp,
                    enabled = !saving,
                    hazeState = haze,
                    modifier = Modifier.align(Alignment.CenterStart),
                )
                Text(
                    text = stringResource(R.string.dayline_edit_moment),
                    style = typography.headline,
                    color = colors.textPrimary,
                    modifier = Modifier.align(Alignment.Center),
                )
            } else {
                Row(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .height(40.dp)
                        .daylineGlass(CircleShape, DaylineGlassStyle.OverMedia, haze)
                        .clickable(enabled = !saving, role = Role.Button, onClick = onBack)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dl_retake),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = colors.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.dayline_retake),
                        style = typography.calloutMedium,
                        color = colors.textPrimary,
                    )
                }
            }
        }

        if (photo.isVideo) {
            // "▶ 0:08" duration badge (Figma Video badge 72x32, 8 pt from the right edge).
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = topBarHeight, end = 8.dp)
                    .height(32.dp)
                    .daylineGlass(CircleShape, DaylineGlassStyle.OverMedia, haze)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_dl_video),
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = colors.textPrimary,
                )
                Text(
                    text = formatVideoDuration(photo.durationMs),
                    style = typography.badge,
                    color = colors.textPrimary,
                )
            }

            // 72 pt play / pause glass button (Figma Play at y = 220).
            val playInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 166.dp)
                    .size(72.dp)
                    .pressScale(playInteraction, pressedScale = 0.92f)
                    .daylineGlass(CircleShape, DaylineGlassStyle.OverMedia, haze)
                    .clickable(
                        interactionSource = playInteraction,
                        indication = ripple(color = colors.textPrimary),
                        role = Role.Button,
                        onClickLabel = stringResource(
                            if (playingVideo) R.string.review_pause_video else R.string.review_play_video,
                        ),
                    ) {
                        videoStarted = true
                        playingVideo = !playingVideo
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(if (playingVideo) R.drawable.ic_dl_pause else R.drawable.ic_dl_play),
                    contentDescription = stringResource(
                        if (playingVideo) R.string.review_pause_video else R.string.review_play_video,
                    ),
                    modifier = Modifier.size(28.dp),
                    tint = colors.textPrimary,
                )
            }
        }

        if (!showingDetails) FlowRow(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.55f to Color.Black.copy(alpha = 0.60f),
                        1f to Color.Black.copy(alpha = 0.90f),
                    ),
                )
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 20.dp, end = 20.dp, top = 36.dp, bottom = 16.dp),
            maxItemsInEachRow = if (actionsSideBySide) 2 else 1,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(ReviewActionGap),
        ) {
            DaylinePillButton(
                label = stringResource(if (failed) R.string.dayline_try_again else R.string.dayline_save_now),
                onClick = ::save,
                style = DaylinePillStyle.Amber,
                loading = saving,
                loadingLabel = stringResource(R.string.dayline_saving_dots),
                modifier = Modifier.weight(1f).height(ReviewActionHeight),
            )
            DaylinePillButton(
                label = stringResource(R.string.dayline_add_caption),
                onClick = { detailsOpen = true },
                style = DaylinePillStyle.Glass,
                enabled = !saving,
                leadingIcon = R.drawable.ic_dl_pencil,
                modifier = Modifier.weight(1f).height(ReviewActionHeight),
            )
        }

        // Bottom sheet (Figma Sheet / Add to today, Sheet / Place picker, Sheet / Edit moment).
        val sheetShape = RoundedCornerShape(topStart = DayFramesTheme.radii.xl, topEnd = DayFramesTheme.radii.xl)
        if (showingDetails) Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .heightIn(max = (maxHeight - 110.dp).coerceAtLeast(320.dp))
                .dropShadow(sheetShape, Color.Black.copy(alpha = 0.45f), offsetY = 12.dp, blur = 32.dp)
                .clip(sheetShape)
                .background(colors.bgRaised)
                .border(1.dp, colors.strokeHairline, sheetShape)
                .topInnerHighlight(colors.glassInnerHighlight, sheetShape)
                // Swallow taps so they never reach the media underneath.
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                )
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime))
                .padding(start = 20.dp, end = 20.dp, top = 9.dp, bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Grabber 36 x 5, white
            Spacer(
                modifier = Modifier
                    .size(width = 36.dp, height = 5.dp)
                    .clip(CircleShape)
                    .background(colors.textPrimary),
            )

            AnimatedContent(
                targetState = pickingPlace,
                transitionSpec = {
                    if (animated) {
                        fadeIn() togetherWith fadeOut()
                    } else {
                        EnterTransition.None togetherWith ExitTransition.None
                    }
                },
                label = "ReviewSheetMode",
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
            ) { showPlacePicker ->
                if (showPlacePicker) {
                    PlacePickerSheetContent(
                        currentPlace = place,
                        detectedPlace = detectedPlace,
                        recentPlaces = recentPlaces,
                        onSelectPlace = { chosen ->
                            place = chosen
                            placeMode = if (chosen.isBlank()) PlaceActionMode.Hide else PlaceActionMode.UseCurrent
                            locationFailed = false
                            pickingPlace = false
                        },
                        onDone = { pickingPlace = false },
                    )
                } else {
                    ReviewDetailsSheetContent(
                        editing = editing,
                        subtitleMeta = subtitleMeta,
                        caption = caption,
                        onCaptionChange = { caption = it.take(80) },
                        place = place,
                        placeMode = placeMode,
                        locationFailed = locationFailed,
                        onPlaceChange = { place = it },
                        onOpenPlacePicker = { pickingPlace = true },
                        onSelectPlaceAction = { action ->
                            placeMode = action
                            when (action) {
                                PlaceActionMode.UseCurrent -> {
                                    val candidate = detectedPlace ?: photo.location
                                    if (!candidate.isNullOrBlank()) {
                                        place = candidate
                                        locationFailed = false
                                    } else {
                                        locationFailed = true
                                    }
                                }
                                PlaceActionMode.PickOnMap -> {
                                    locationFailed = false
                                    pickingPlace = true
                                }
                                PlaceActionMode.Hide -> {
                                    place = ""
                                    locationFailed = false
                                }
                            }
                        },
                        mood = mood,
                        onMoodChange = { chosen -> mood = if (mood == chosen.name) null else chosen.name },
                        saving = saving,
                        failed = failed,
                        onClose = { if (editing) onBack() else detailsOpen = false },
                        onPrimarySave = ::save,
                        onDelete = onDelete,
                    )
                }
            }
        }

        // 13D · "Couldn't save. Try again." toast with Retry, under the top controls.
        AnimatedVisibility(
            visible = failed,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = ReviewControlsHeight, start = 20.dp, end = 20.dp),
            enter = if (animated) fadeIn() + slideInVertically { -it / 3 } else EnterTransition.None,
            exit = if (animated) fadeOut() else ExitTransition.None,
        ) {
            SaveFailedToast(
                enabled = !saving,
                onRetry = ::save,
            )
        }
    }
}

@Composable
private fun SaveFailedToast(
    enabled: Boolean,
    onRetry: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    Row(
        modifier = Modifier
            .height(52.dp)
            .dropShadow(CircleShape, Color.Black.copy(alpha = 0.45f), offsetY = 12.dp, blur = 32.dp)
            .clip(CircleShape)
            .background(colors.bgCard)
            .border(1.dp, colors.statusDanger, CircleShape)
            .topInnerHighlight(colors.glassInnerHighlight, CircleShape)
            .padding(start = 14.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_dl_alert),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = colors.statusDanger,
        )
        Text(
            text = stringResource(R.string.dayline_save_error_banner),
            style = DayFramesTheme.typography.calloutMedium,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        DaylinePillButton(
            label = stringResource(R.string.dayline_retry),
            onClick = onRetry,
            style = DaylinePillStyle.Amber,
            enabled = enabled,
        )
    }
}

@Composable
private fun ReviewDetailsSheetContent(
    editing: Boolean,
    subtitleMeta: String,
    caption: String,
    onCaptionChange: (String) -> Unit,
    place: String,
    placeMode: PlaceActionMode,
    locationFailed: Boolean,
    onPlaceChange: (String) -> Unit,
    onOpenPlacePicker: () -> Unit,
    onSelectPlaceAction: (PlaceActionMode) -> Unit,
    mood: String?,
    onMoodChange: (MemoryMood) -> Unit,
    saving: Boolean,
    failed: Boolean,
    onClose: () -> Unit,
    onPrimarySave: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Header: title + date meta, 32 pt close
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(if (editing) R.string.dayline_edit_moment else R.string.dayline_add_to_today),
                    style = typography.displayTitle2,
                    color = colors.textPrimary,
                )
                Text(
                    text = subtitleMeta,
                    style = typography.timestamp,
                    color = colors.textTertiary,
                )
            }
            SheetCloseButton(enabled = !saving, onClick = onClose)
        }

        // Caption text field with x/80 counter
        SheetTextField(
            value = caption,
            onValueChange = onCaptionChange,
            placeholder = stringResource(R.string.dayline_caption_placeholder),
            enabled = !saving,
            capitalization = KeyboardCapitalization.Sentences,
            onDone = { focusManager.clearFocus() },
            counter = "${caption.length}/80",
        )

        if (locationFailed) {
            // 6C · Location error card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.statusDanger)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dl_alert),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = colors.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.dayline_location_error_title),
                        style = typography.headline,
                        color = colors.textPrimary,
                    )
                }
                Text(
                    text = stringResource(R.string.dayline_location_error_body),
                    style = typography.footnote,
                    color = colors.textSecondary,
                )
                SheetTextField(
                    value = place,
                    onValueChange = onPlaceChange,
                    placeholder = stringResource(R.string.dayline_type_a_place),
                    enabled = !saving,
                    capitalization = KeyboardCapitalization.Words,
                    onDone = { focusManager.clearFocus() },
                    counter = null,
                    alwaysHighlighted = true,
                )
            }
        } else {
            // Location row
            LocationRow(
                place = place,
                subtitle = when {
                    placeMode == PlaceActionMode.Hide || place.isBlank() ->
                        stringResource(R.string.dayline_hide_place_sub)
                    editing -> stringResource(R.string.dayline_place_saved)
                    else -> stringResource(R.string.dayline_place_from_phone)
                },
                enabled = !saving,
                onClick = onOpenPlacePicker,
            )

            // Place actions (6A)
            if (!editing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val useSelected = placeMode == PlaceActionMode.UseCurrent && place.isNotBlank()
                    PlaceQuickChip(
                        label = stringResource(R.string.dayline_use_this_place),
                        selected = useSelected,
                        showCheck = useSelected,
                        enabled = !saving,
                        onClick = { onSelectPlaceAction(PlaceActionMode.UseCurrent) },
                    )
                    PlaceQuickChip(
                        label = stringResource(R.string.dayline_pick_on_map),
                        selected = placeMode == PlaceActionMode.PickOnMap,
                        showCheck = false,
                        enabled = !saving,
                        onClick = { onSelectPlaceAction(PlaceActionMode.PickOnMap) },
                    )
                    PlaceQuickChip(
                        label = stringResource(R.string.dayline_hide_place),
                        selected = placeMode == PlaceActionMode.Hide,
                        showCheck = false,
                        enabled = !saving,
                        onClick = { onSelectPlaceAction(PlaceActionMode.Hide) },
                    )
                }
            }
        }

        // Mood
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.mood_heading),
                    style = typography.sectionLabel,
                    color = colors.textSecondary,
                )
                Text(
                    text = stringResource(R.string.dayline_mood_subtitle),
                    style = typography.timestamp,
                    color = colors.textTertiary,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                MemoryMood.entries.forEach { item ->
                    MoodChoiceChip(
                        mood = item,
                        selected = mood.equals(item.name, ignoreCase = true),
                        enabled = !saving,
                        onClick = { onMoodChange(item) },
                    )
                }
            }

            val selectedMood = MemoryMood.entries.find { it.name.equals(mood, ignoreCase = true) }
            if (selectedMood != null) {
                Text(
                    text = stringResource(selectedMood.label),
                    style = typography.calloutMedium,
                    color = colors.accentAmber,
                )
            }
        }

        // Primary CTA: Save to today (amber) / Save changes (white) / Try again; spinner while saving (13C)
        DaylinePillButton(
            label = when {
                failed -> stringResource(R.string.dayline_try_again)
                editing -> stringResource(R.string.dayline_save_changes)
                else -> stringResource(R.string.dayline_save_to_today)
            },
            onClick = onPrimarySave,
            style = if (editing && !failed) DaylinePillStyle.Primary else DaylinePillStyle.Amber,
            loading = saving,
            loadingLabel = stringResource(R.string.dayline_saving_dots),
            modifier = Modifier.fillMaxWidth(),
        )

        if (editing && onDelete != null) {
            SheetTextButton(
                label = stringResource(R.string.dayline_delete_moment),
                color = colors.statusDanger,
                enabled = !saving,
                onClick = onDelete,
            )
        }
    }
}

@Composable
private fun SheetCloseButton(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(colors.bgGlassStrong)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_dl_close),
            contentDescription = stringResource(R.string.close),
            modifier = Modifier.size(16.dp),
            tint = colors.textSecondary,
        )
    }
}

/** Figma Text Field: 52 pt, #1C1C1F, radius 16, hairline; focused = amber stroke + amber caret. */
@Composable
private fun SheetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    enabled: Boolean,
    capitalization: KeyboardCapitalization,
    onDone: () -> Unit,
    counter: String?,
    alwaysHighlighted: Boolean = false,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(shape)
            .background(colors.bgCard)
            .border(
                1.dp,
                if (focused || alwaysHighlighted) colors.accentAmber else colors.strokeHairline,
                shape,
            )
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) {
                Text(
                    text = placeholder,
                    style = typography.body,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                enabled = enabled,
                singleLine = true,
                interactionSource = interaction,
                textStyle = typography.body.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accentAmber),
                keyboardOptions = KeyboardOptions(
                    capitalization = capitalization,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(onDone = { onDone() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (counter != null) {
            Text(
                text = counter,
                style = typography.timestamp,
                color = colors.textTertiary,
            )
        }
    }
}

/** Figma Location Row: 56 pt, #1C1C1F, radius 16, amber pin, title + source, chevron. */
@Composable
private fun LocationRow(
    place: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(shape)
            .background(colors.bgCard)
            .border(1.dp, colors.strokeHairline, shape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_dl_pin),
            contentDescription = null,
            modifier = Modifier.size(20.dp),
            tint = if (place.isNotBlank()) colors.accentAmber else colors.textTertiary,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = place.ifBlank { stringResource(R.string.add_location) },
                style = typography.calloutMedium,
                color = if (place.isNotBlank()) colors.textPrimary else colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = typography.timestamp,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_dl_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = colors.textSecondary,
        )
    }
}

/** Place action chip: 32 pt glass pill; selected = amber 20% fill + amber stroke + check. */
@Composable
private fun PlaceQuickChip(
    label: String,
    selected: Boolean,
    showCheck: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .height(32.dp)
            .pressScale(interaction, pressedScale = 0.96f, enabled = enabled)
            .daylineGlass(
                shape = CircleShape,
                style = DaylineGlassStyle.Card,
                fill = if (selected) colors.accentAmberSoft else DaylineGlassStyle.Card.fill,
                borderColor = if (selected) colors.accentAmber else colors.strokeHairline,
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.textPrimary),
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (showCheck) {
            Icon(
                painter = painterResource(R.drawable.ic_dl_check),
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = colors.accentAmber,
            )
        }
        Text(
            text = label,
            style = DayFramesTheme.typography.sectionLabel,
            color = colors.textPrimary,
            maxLines = 1,
        )
    }
}

/** Mood Chip (Choice, 40 pt in the sheet): glass circle; selected = amber 20% + amber ring. */
@Composable
private fun MoodChoiceChip(
    mood: MemoryMood,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(40.dp)
            .pressScale(interaction, pressedScale = 0.90f, enabled = enabled)
            .daylineGlass(
                shape = CircleShape,
                style = DaylineGlassStyle.Card,
                fill = if (selected) colors.accentAmberSoft else DaylineGlassStyle.Card.fill,
                borderColor = if (selected) Color.Transparent else colors.strokeHairline,
            )
            .then(if (selected) Modifier.border(1.5.dp, colors.accentAmber, CircleShape) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.textPrimary),
                enabled = enabled,
                role = Role.Button,
                onClickLabel = stringResource(mood.label),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = mood.emoji, fontSize = 18.5.sp)
    }
}

/** Figma Pill Button / Text: 40 pt, Medium 15, custom colour (secondary grey or danger red). */
@Composable
private fun SheetTextButton(
    label: String,
    color: Color,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = DayFramesTheme.typography.calloutMedium,
            color = if (enabled) color else color.copy(alpha = 0.5f),
            maxLines = 1,
        )
    }
}

@Composable
private fun PlacePickerSheetContent(
    currentPlace: String,
    detectedPlace: String?,
    recentPlaces: List<String>,
    onSelectPlace: (String) -> Unit,
    onDone: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    var query by rememberSaveable { mutableStateOf("") }
    var enteringCustom by rememberSaveable { mutableStateOf(false) }

    val filteredRecent = remember(recentPlaces, query, currentPlace, detectedPlace) {
        recentPlaces
            .filter { it != currentPlace && it != detectedPlace }
            .filter { query.isBlank() || it.contains(query, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.dayline_place_title),
                style = typography.displayTitle2,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f),
            )
            DaylinePillButton(
                label = stringResource(R.string.done),
                onClick = {
                    if (query.isNotBlank() && enteringCustom) onSelectPlace(query.trim()) else onDone()
                },
                style = DaylinePillStyle.Text,
            )
        }

        // Search Field: 44 pt glass pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .daylineGlass(CircleShape, DaylineGlassStyle.Card)
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_dl_search),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.textSecondary,
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.dayline_search_places),
                        style = typography.callout,
                        color = colors.textTertiary,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = {
                        query = it
                        enteringCustom = true
                    },
                    singleLine = true,
                    textStyle = typography.callout.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accentAmber),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { if (query.isNotBlank()) onSelectPlace(query.trim()) },
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            Icon(
                painter = painterResource(R.drawable.ic_dl_filter),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.textSecondary,
            )
        }

        if (query.isNotBlank()) {
            PlacePickerRow(
                icon = R.drawable.ic_dl_pin,
                title = query.trim(),
                subtitle = stringResource(R.string.dayline_use_this_place),
                selected = false,
                onClick = { onSelectPlace(query.trim()) },
            )
        }

        val activePlace = currentPlace.ifBlank { detectedPlace.orEmpty() }
        if (activePlace.isNotBlank()) {
            PickerSectionLabel(stringResource(R.string.dayline_section_current))
            PlacePickerRow(
                icon = R.drawable.ic_dl_location,
                title = activePlace,
                subtitle = stringResource(R.string.dayline_place_from_phone),
                selected = currentPlace == activePlace,
                onClick = { onSelectPlace(activePlace) },
            )
        }

        PickerSectionLabel(stringResource(R.string.dayline_section_recent))

        filteredRecent.take(5).forEach { recent ->
            PlacePickerRow(
                icon = R.drawable.ic_dl_pin,
                title = recent,
                subtitle = stringResource(R.string.review_place_recent_sub),
                selected = currentPlace == recent,
                onClick = { onSelectPlace(recent) },
            )
        }

        PlacePickerRow(
            icon = R.drawable.ic_dl_map,
            title = stringResource(R.string.dayline_pick_on_map),
            subtitle = stringResource(R.string.dayline_pick_on_map_sub),
            selected = false,
            onClick = { enteringCustom = true },
        )

        PlacePickerRow(
            icon = R.drawable.ic_dl_eye_off,
            title = stringResource(R.string.dayline_hide_place),
            subtitle = stringResource(R.string.dayline_hide_place_sub),
            selected = currentPlace.isBlank(),
            onClick = { onSelectPlace("") },
        )
    }
}

@Composable
private fun PickerSectionLabel(text: String) {
    Text(
        text = text,
        style = DayFramesTheme.typography.caps,
        color = DayFramesTheme.colors.textTertiary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Figma "Place / …" row: 56 pt, 36 pt white-12% icon tile, title + meta, check or chevron. */
@Composable
private fun PlacePickerRow(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.bgGlassStrong),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.textPrimary,
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = title,
                style = typography.calloutMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = typography.timestamp,
                color = colors.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Icon(
                painter = painterResource(R.drawable.ic_dl_check),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.accentAmber,
            )
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_dl_chevron_right),
                contentDescription = null,
                modifier = Modifier
                    .padding(horizontal = 1.dp)
                    .size(16.dp),
                tint = colors.textTertiary,
            )
        }
    }
}

@SuppressLint("MissingPermission")
@Suppress("DEPRECATION")
private fun readDevicePlace(context: Context): String? {
    val hasCoarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    if (!hasCoarse) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val loc = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
        .firstNotNullOfOrNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
        ?: return null
    return runCatching {
        val list = Geocoder(context, Locale.getDefault()).getFromLocation(loc.latitude, loc.longitude, 1)
        val addr = list?.firstOrNull() ?: return null
        listOfNotNull(addr.subLocality ?: addr.thoroughfare, addr.locality ?: addr.subAdminArea)
            .distinct()
            .joinToString(", ")
            .ifBlank { null }
    }.getOrNull()
}
