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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.dayframes.R
import com.example.dayframes.ui.components.DaylineGlassCard
import com.example.dayframes.ui.components.DaylineIconCircleButton
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.components.topInnerHighlight
import com.example.dayframes.ui.home.JournalImage
import com.example.dayframes.ui.home.JournalPhoto
import com.example.dayframes.ui.home.formatVideoDuration
import com.example.dayframes.ui.home.isVideo
import com.example.dayframes.ui.home.pressScale
import com.example.dayframes.ui.theme.DayFramesTheme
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
    var pickingPlace by rememberSaveable { mutableStateOf(false) }
    var placeMode by rememberSaveable(photo.id) {
        mutableStateOf(
            when {
                !photo.location.isNullOrBlank() -> PlaceActionMode.UseCurrent
                editing -> PlaceActionMode.Hide
                else -> PlaceActionMode.UseCurrent
            },
        )
    }
    var playingVideo by remember { mutableStateOf(false) }

    LaunchedEffect(photo.id) {
        if (!editing && place.isBlank()) {
            val resolved = withContext(Dispatchers.IO) { readDevicePlace(context) }
            if (resolved != null) {
                detectedPlace = resolved
                place = resolved
                placeMode = PlaceActionMode.UseCurrent
                locationFailed = false
            }
        }
    }

    BackHandler {
        when {
            saving -> Unit
            pickingPlace -> pickingPlace = false
            else -> onBack()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgBase),
    ) {
        val mediaHeight = maxHeight * 0.46f

        // Upper media background
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(mediaHeight + 28.dp)
                .align(Alignment.TopCenter),
        ) {
            JournalImage(
                photo = photo,
                size = 1600,
                modifier = Modifier.fillMaxSize(),
                scale = ContentScale.Crop,
                showVideoBadge = false,
            )
            if (photo.isVideo && playingVideo) {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setVideoURI(Uri.fromFile(photo.file))
                            setOnPreparedListener { mp ->
                                mp.isLooping = true
                                start()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.25f),
                            0.65f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.45f),
                        ),
                    ),
            )

            // Top overlay controls
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(horizontal = DayFramesTheme.spacing.space20, vertical = 8.dp),
            ) {
                if (editing) {
                    DaylineIconCircleButton(
                        icon = R.drawable.ic_dl_chevron_left,
                        contentDescription = stringResource(R.string.close),
                        onClick = { if (!saving) onBack() },
                        modifier = Modifier.align(Alignment.CenterStart),
                    )
                    Text(
                        text = stringResource(R.string.dayline_edit_moment),
                        style = typography.headline,
                        color = colors.textPrimary,
                        modifier = Modifier.align(Alignment.Center),
                    )
                } else {
                    DaylineGlassCard(
                        shape = CircleShape,
                        containerColor = colors.bgScrim,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .height(40.dp)
                            .clickable(enabled = !saving, role = Role.Button, onClick = onBack),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                    ) {
                        Row(
                            modifier = Modifier.height(40.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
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
                    DaylineGlassCard(
                        shape = CircleShape,
                        containerColor = colors.bgScrim,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .height(28.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                    ) {
                        Row(
                            modifier = Modifier.height(28.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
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
                    }
                }
            }

            if (photo.isVideo) {
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(colors.bgScrim)
                        .border(1.dp, colors.strokeHairline, CircleShape)
                        .clickable { playingVideo = !playingVideo },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(if (playingVideo) R.drawable.ic_dl_pause else R.drawable.ic_dl_play),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                        tint = colors.textPrimary,
                    )
                }
            }

            // Save failed floating banner (13D)
            AnimatedVisibility(
                visible = failed,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .safeDrawingPadding()
                    .padding(top = 56.dp, start = 20.dp, end = 20.dp),
                enter = fadeIn() + slideInVertically { -it / 3 },
                exit = fadeOut(),
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.bgCard,
                    border = BorderStroke(1.dp, colors.statusDanger.copy(alpha = 0.75f)),
                    shadowElevation = 10.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_dl_alert),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = colors.statusDanger,
                        )
                        Text(
                            text = stringResource(R.string.dayline_save_error_banner),
                            style = typography.footnote,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Surface(
                            onClick = { if (!saving) onSave(caption.trim(), place.trim(), mood) },
                            shape = CircleShape,
                            color = colors.accentAmber,
                            modifier = Modifier.height(30.dp),
                        ) {
                            Box(Modifier.padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    text = stringResource(R.string.dayline_retry),
                                    style = typography.sectionLabel,
                                    color = colors.textOnLight,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Lower ~58% Sheet
        Surface(
            shape = RoundedCornerShape(topStart = DayFramesTheme.radii.lg, topEnd = DayFramesTheme.radii.lg),
            color = colors.bgRaised,
            border = BorderStroke(1.dp, colors.strokeHairline),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = maxHeight * 0.56f, max = maxHeight * 0.72f)
                .align(Alignment.BottomCenter)
                .imePadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = DayFramesTheme.spacing.space20),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Spacer(
                        modifier = Modifier
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.25f)),
                    )
                }

                AnimatedContent(
                    targetState = pickingPlace,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "ReviewSheetMode",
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
                            onClose = onBack,
                            onPrimarySave = { onSave(caption.trim(), place.trim(), mood) },
                            onSkipDetails = { onSave("", "", null) },
                            onDelete = onDelete,
                        )
                    }
                }
            }
        }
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
    onSkipDetails: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = DayFramesTheme.spacing.space16),
        verticalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space16),
    ) {
        // Sheet header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = stringResource(if (editing) R.string.dayline_edit_moment else R.string.dayline_add_to_today),
                    style = typography.displayTitle2,
                    color = colors.textPrimary,
                )
                Text(
                    text = subtitleMeta,
                    style = typography.footnote,
                    color = colors.textSecondary,
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(colors.bgGlassStrong)
                    .clickable(enabled = !saving, role = Role.Button, onClick = onClose),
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

        // Caption field with 0/80 counter
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = colors.bgCard,
            border = BorderStroke(1.dp, colors.strokeHairline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (caption.isEmpty()) {
                        Text(
                            text = stringResource(R.string.dayline_caption_placeholder),
                            style = typography.body,
                            color = colors.textTertiary,
                        )
                    }
                    BasicTextField(
                        value = caption,
                        onValueChange = onCaptionChange,
                        enabled = !saving,
                        singleLine = true,
                        textStyle = typography.body.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.accentAmber),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done,
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text(
                    text = "${caption.length}/80",
                    style = typography.timestamp,
                    color = colors.textTertiary,
                )
            }
        }

        // Location section (Normal card OR Location error card 6C)
        if (locationFailed) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.statusDanger,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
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
                        color = colors.textPrimary.copy(alpha = 0.88f),
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = colors.bgCard,
                        border = BorderStroke(1.5.dp, colors.accentAmber),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            if (place.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.dayline_type_a_place),
                                    style = typography.callout,
                                    color = colors.textTertiary,
                                )
                            }
                            BasicTextField(
                                value = place,
                                onValueChange = onPlaceChange,
                                enabled = !saving,
                                singleLine = true,
                                textStyle = typography.callout.copy(color = colors.textPrimary),
                                cursorBrush = SolidColor(colors.accentAmber),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        } else {
            Surface(
                onClick = onOpenPlacePicker,
                enabled = !saving,
                shape = RoundedCornerShape(16.dp),
                color = colors.bgCard,
                border = BorderStroke(1.dp, colors.strokeHairline),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                            text = when {
                                placeMode == PlaceActionMode.Hide || place.isBlank() ->
                                    stringResource(R.string.dayline_hide_place_sub)
                                editing -> stringResource(R.string.dayline_place_saved)
                                else -> stringResource(R.string.dayline_place_from_phone)
                            },
                            style = typography.timestamp,
                            color = colors.textTertiary,
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_dl_chevron_right),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = colors.textTertiary,
                    )
                }
            }

            // Place quick-action chips (6A)
            if (!editing) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space8),
                ) {
                    PlaceQuickChip(
                        label = stringResource(R.string.dayline_use_this_place),
                        selected = placeMode == PlaceActionMode.UseCurrent && place.isNotBlank(),
                        showCheck = placeMode == PlaceActionMode.UseCurrent && place.isNotBlank(),
                        onClick = { onSelectPlaceAction(PlaceActionMode.UseCurrent) },
                    )
                    PlaceQuickChip(
                        label = stringResource(R.string.dayline_pick_on_map),
                        selected = placeMode == PlaceActionMode.PickOnMap,
                        showCheck = false,
                        onClick = { onSelectPlaceAction(PlaceActionMode.PickOnMap) },
                    )
                    PlaceQuickChip(
                        label = stringResource(R.string.dayline_hide_place),
                        selected = placeMode == PlaceActionMode.Hide,
                        showCheck = false,
                        onClick = { onSelectPlaceAction(PlaceActionMode.Hide) },
                    )
                }
            }
        }

        // Mood picker row (8 moods)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.mood_heading),
                    style = typography.calloutMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = stringResource(R.string.dayline_mood_subtitle),
                    style = typography.timestamp,
                    color = colors.textTertiary,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MemoryMood.entries.forEach { item ->
                    val selected = mood.equals(item.name, ignoreCase = true)
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .pressScale(interaction, pressedScale = 0.90f, enabled = !saving)
                            .clip(CircleShape)
                            .background(if (selected) colors.accentAmberSoft else colors.bgCard)
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) colors.accentAmber else colors.strokeHairline,
                                shape = CircleShape,
                            )
                            .clickable(
                                interactionSource = interaction,
                                indication = ripple(color = colors.textPrimary),
                                enabled = !saving,
                                role = Role.Button,
                                onClick = { onMoodChange(item) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(text = item.emoji, fontSize = 19.sp)
                    }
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

        // Primary CTA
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

        // Secondary action
        if (editing && onDelete != null) {
            DaylinePillButton(
                label = stringResource(R.string.dayline_delete_moment),
                onClick = onDelete,
                style = DaylinePillStyle.Text,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
            )
        } else if (!editing) {
            DaylinePillButton(
                label = stringResource(R.string.dayline_skip_details),
                onClick = onSkipDetails,
                style = DaylinePillStyle.Text,
                enabled = !saving,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PlaceQuickChip(
    label: String,
    selected: Boolean,
    showCheck: Boolean,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.accentAmberSoft else colors.bgCard,
        border = BorderStroke(1.dp, if (selected) colors.accentAmber else colors.strokeHairline),
        modifier = Modifier.height(34.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            if (showCheck) {
                Icon(
                    painter = painterResource(R.drawable.ic_dl_check),
                    contentDescription = null,
                    modifier = Modifier.size(13.dp),
                    tint = colors.accentAmber,
                )
            }
            Text(
                text = label,
                style = typography.footnote,
                color = if (selected) colors.accentAmber else colors.textPrimary,
            )
        }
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
            .padding(bottom = DayFramesTheme.spacing.space20),
        verticalArrangement = Arrangement.spacedBy(DayFramesTheme.spacing.space12),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.dayline_place_title),
                style = typography.displayTitle2,
                color = colors.textPrimary,
            )
            DaylinePillButton(
                label = stringResource(R.string.done),
                onClick = {
                    if (query.isNotBlank() && enteringCustom) onSelectPlace(query.trim()) else onDone()
                },
                style = DaylinePillStyle.Text,
            )
        }

        // Search input
        Surface(
            shape = CircleShape,
            color = colors.bgCard,
            border = BorderStroke(1.dp, colors.strokeHairline),
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_dl_search),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.textTertiary,
                )
                Box(modifier = Modifier.weight(1f)) {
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
                    tint = colors.textTertiary,
                )
            }
        }

        if (query.isNotBlank()) {
            PlacePickerRow(
                icon = R.drawable.ic_dl_pin,
                iconTint = colors.accentAmber,
                title = query.trim(),
                subtitle = stringResource(R.string.dayline_use_this_place),
                selected = false,
                onClick = { onSelectPlace(query.trim()) },
            )
        }

        val activePlace = currentPlace.ifBlank { detectedPlace.orEmpty() }
        if (activePlace.isNotBlank()) {
            Text(
                text = stringResource(R.string.dayline_section_current),
                style = typography.caps,
                color = colors.textTertiary,
            )
            PlacePickerRow(
                icon = R.drawable.ic_dl_location,
                iconTint = colors.accentAmber,
                title = activePlace,
                subtitle = stringResource(R.string.dayline_place_from_phone),
                selected = currentPlace == activePlace,
                onClick = { onSelectPlace(activePlace) },
            )
        }

        Text(
            text = stringResource(R.string.dayline_section_recent),
            style = typography.caps,
            color = colors.textTertiary,
        )

        filteredRecent.take(5).forEach { recent ->
            PlacePickerRow(
                icon = R.drawable.ic_dl_pin,
                iconTint = colors.textPrimary,
                title = recent,
                subtitle = stringResource(R.string.dayline_place_saved),
                selected = currentPlace == recent,
                onClick = { onSelectPlace(recent) },
            )
        }

        PlacePickerRow(
            icon = R.drawable.ic_dl_map,
            iconTint = colors.textPrimary,
            title = stringResource(R.string.dayline_pick_on_map),
            subtitle = stringResource(R.string.dayline_pick_on_map_sub),
            selected = false,
            onClick = { enteringCustom = true },
        )

        HorizontalDivider(thickness = 1.dp, color = colors.strokeHairline)

        PlacePickerRow(
            icon = R.drawable.ic_dl_eye_off,
            iconTint = colors.textSecondary,
            title = stringResource(R.string.dayline_hide_place),
            subtitle = stringResource(R.string.dayline_hide_place_sub),
            selected = currentPlace.isBlank(),
            onClick = { onSelectPlace("") },
        )
    }
}

@Composable
private fun PlacePickerRow(
    @DrawableRes icon: Int,
    iconTint: Color,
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
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(colors.bgCard),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = iconTint,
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
        Icon(
            painter = painterResource(if (selected) R.drawable.ic_dl_check else R.drawable.ic_dl_chevron_right),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = if (selected) colors.accentAmber else colors.textTertiary,
        )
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
