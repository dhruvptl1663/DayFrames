package com.example.dayframes.ui.home

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dayframes.R
import com.example.dayframes.ui.camera.MemoryMood
import com.example.dayframes.ui.components.DaylineIconCircleButton
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.InterFont
import java.time.Duration
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.format.DateTimeFormatter

internal enum class YouProfileTab {
    Recent,
    Moods,
}

internal data class MoodCountSummary(
    val mood: MemoryMood,
    val count: Int,
)

internal fun computeMoodCounts(photos: List<JournalPhoto>): List<MoodCountSummary> {
    val counts = MemoryMood.entries.associateWith { 0 }.toMutableMap()
    photos.forEach { photo ->
        val raw = photo.mood ?: return@forEach
        val mapped = when {
            raw.equals("Excited", ignoreCase = true) -> MemoryMood.FiredUp
            else -> MemoryMood.entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
        }
        if (mapped != null) {
            counts[mapped] = (counts[mapped] ?: 0) + 1
        }
    }
    return MemoryMood.entries.map { mood -> MoodCountSummary(mood, counts[mood] ?: 0) }
}

@Composable
internal fun YouProfileScreen(
    today: LocalDate,
    photos: List<JournalPhoto>,
    profileName: String,
    canAdd: Boolean,
    modifier: Modifier = Modifier,
    onCamera: () -> Unit,
    onOpenSettings: () -> Unit,
    onRenameProfile: (String) -> Unit,
    onOpenPhoto: (JournalPhoto, Float) -> Unit,
    onSelectMoodFilter: (String) -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val is24Hour = DateFormat.is24HourFormat(context)
    val timeFormat = remember(locale, is24Hour) {
        DateTimeFormatter.ofPattern(if (is24Hour) "H:mm" else "h:mm a", locale)
    }
    val sinceDateFormat = remember(locale) { DateTimeFormatter.ofPattern("d MMM yyyy", locale) }
    val rowDateFormat = remember(locale) { DateTimeFormatter.ofPattern("d MMM", locale) }

    var activeTab by rememberSaveable { mutableStateOf(YouProfileTab.Recent) }
    var editingName by remember { mutableStateOf(false) }

    val sortedPhotos = remember(photos) {
        photos.sortedWith(compareByDescending<JournalPhoto> { it.date }.thenByDescending { it.revision })
    }
    val avatarPhoto = sortedPhotos.firstOrNull()
    val distinctDays = remember(photos) { photos.map { it.date }.distinct().size }
    val distinctPlaces = remember(photos) {
        photos.mapNotNull { it.location?.trim()?.takeIf { loc -> loc.isNotEmpty() } }.distinct().size
    }
    val firstDate = remember(photos, today) { photos.minOfOrNull { it.date } ?: today }
    val moodSummaries = remember(photos) { computeMoodCounts(photos) }
    val topMoodCount = remember(moodSummaries) { moodSummaries.maxOfOrNull { it.count } ?: 0 }
    val topTwoMoods = remember(moodSummaries) {
        val ranked = moodSummaries.filter { it.count > 0 }.sortedByDescending { it.count }.map { it.mood }
        when {
            ranked.size >= 2 -> listOf(ranked[0], ranked[1])
            ranked.size == 1 -> listOf(ranked[0], if (ranked[0] == MemoryMood.Calm) MemoryMood.Loved else MemoryMood.Calm)
            else -> listOf(MemoryMood.Calm, MemoryMood.Loved)
        }
    }

    val momentsText = pluralStringResource(R.plurals.dayline_moments_count, photos.size, photos.size)
    val daysText = pluralStringResource(R.plurals.dayline_streak_days, distinctDays, distinctDays)
    val placesText = if (distinctPlaces == 1) "1 place" else "$distinctPlaces places"
    val statsLine = "$momentsText · $daysText · $placesText"

    LazyColumn(
        modifier = modifier
            .fillMaxSize(),
        contentPadding = PaddingValues(bottom = 110.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "you-top-bar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DaylineIconCircleButton(
                    icon = R.drawable.ic_dl_camera,
                    contentDescription = stringResource(R.string.camera),
                    onClick = onCamera,
                    enabled = canAdd,
                    size = 40.dp,
                )
                DaylineIconCircleButton(
                    icon = R.drawable.ic_dl_gear,
                    contentDescription = stringResource(R.string.dayline_settings),
                    onClick = onOpenSettings,
                    size = 40.dp,
                )
            }
        }

        item(key = "you-identity") {
            Spacer(Modifier.height(6.dp))
            Box(
                modifier = Modifier.size(112.dp),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(colors.bgCard)
                        .border(1.dp, colors.strokeStrong, RoundedCornerShape(28.dp))
                        .clickable { avatarPhoto?.let { onOpenPhoto(it, 0.25f) } },
                ) {
                    if (avatarPhoto != null) {
                        JournalImage(
                            photo = avatarPhoto,
                            size = 480,
                            modifier = Modifier.fillMaxSize(),
                            scale = ContentScale.Crop,
                            showVideoBadge = false,
                        )
                    } else {
                        Image(
                            painter = painterResource(R.drawable.onboarding_welcome_hero),
                            contentDescription = null,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                        )
                    }
                }

                FloatingMoodBadge(
                    emoji = topTwoMoods[0].emoji,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 6.dp, y = 2.dp),
                )
                FloatingMoodBadge(
                    emoji = topTwoMoods[1].emoji,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .offset(x = (-6).dp, y = (-4).dp),
                )
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = profileName,
                style = typography.displayTitle1,
                color = colors.textPrimary,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { editingName = true }
                    .padding(horizontal = 12.dp, vertical = 2.dp),
            )
            Spacer(Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_dl_lock),
                    contentDescription = null,
                    tint = colors.textTertiary,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = stringResource(R.string.dayline_only_on_phone),
                    style = typography.timestamp,
                    color = colors.textTertiary,
                )
            }
        }

        item(key = "you-stats-card") {
            Spacer(Modifier.height(18.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = colors.bgCard,
                border = BorderStroke(1.dp, colors.strokeHairline),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = statsLine,
                        style = typography.headline,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.dayline_kept_privately_since, firstDate.format(sinceDateFormat)),
                        style = typography.timestamp,
                        color = colors.textTertiary,
                    )
                }
            }
        }

        item(key = "you-segmented-control") {
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.bgRaised,
                    border = BorderStroke(1.dp, colors.strokeHairline),
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        YouSegmentButton(
                            label = stringResource(R.string.dayline_tab_recent),
                            selected = activeTab == YouProfileTab.Recent,
                            onClick = { activeTab = YouProfileTab.Recent },
                        )
                        YouSegmentButton(
                            label = stringResource(R.string.dayline_tab_moods),
                            selected = activeTab == YouProfileTab.Moods,
                            onClick = { activeTab = YouProfileTab.Moods },
                        )
                    }
                }
            }
        }

        if (activeTab == YouProfileTab.Recent) {
            item(key = "you-recent-rows") {
                Spacer(Modifier.height(14.dp))
                val recent = sortedPhotos.take(3)
                if (recent.isEmpty()) {
                    Text(
                        text = stringResource(R.string.dayline_first_day_body),
                        style = typography.footnote,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        val now = OffsetDateTime.now()
                        recent.forEach { photo ->
                            val timePart = formatRelativeMomentTime(photo, today, now, timeFormat, rowDateFormat)
                            val placePart = photo.location?.trim()?.takeIf { it.isNotEmpty() }
                            val meta = listOfNotNull(timePart, placePart).joinToString(" · ")
                            DaylineMomentRow(
                                photo = photo,
                                timeFormat = timeFormat,
                                metaOverride = meta,
                                onClick = { onOpenPhoto(photo, 0.5f) },
                            )
                        }
                    }
                }
            }

            item(key = "you-favorites-mosaic") {
                val mosaic = remember(sortedPhotos) {
                    val pinned = sortedPhotos.filter { it.pinned }
                    (if (pinned.isNotEmpty()) pinned else sortedPhotos).take(8)
                }
                if (mosaic.isNotEmpty()) {
                    Spacer(Modifier.height(18.dp))
                    val rows = mosaic.chunked(4)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        rows.forEach { rowPhotos ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                rowPhotos.forEach { itemPhoto ->
                                    JournalImage(
                                        photo = itemPhoto,
                                        size = 320,
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.9f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onOpenPhoto(itemPhoto, 0.7f) },
                                        scale = ContentScale.Crop,
                                        showVideoBadge = false,
                                    )
                                }
                                repeat((4 - rowPhotos.size).coerceAtLeast(0)) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        } else {
            item(key = "you-moods-grid") {
                Spacer(Modifier.height(14.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    moodSummaries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            pair.forEach { summary ->
                                val isTop = summary.count > 0 && summary.count == topMoodCount
                                MoodCountPillCard(
                                    summary = summary,
                                    highlightCount = isTop,
                                    modifier = Modifier.weight(1f),
                                    onClick = { onSelectMoodFilter(summary.mood.name) },
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    if (editingName) {
        var draftName by remember(profileName) { mutableStateOf(profileName) }
        AlertDialog(
            onDismissRequest = { editingName = false },
            containerColor = colors.bgCard,
            titleContentColor = colors.textPrimary,
            textContentColor = colors.textSecondary,
            title = {
                Text(
                    text = stringResource(R.string.profile),
                    style = typography.headline,
                )
            },
            text = {
                OutlinedTextField(
                    value = draftName,
                    onValueChange = { if (it.length <= 28) draftName = it },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accentAmber,
                        unfocusedBorderColor = colors.strokeStrong,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.accentAmber,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val trimmed = draftName.trim()
                        if (trimmed.isNotEmpty()) onRenameProfile(trimmed)
                        editingName = false
                    },
                ) {
                    Text(
                        text = stringResource(R.string.done),
                        color = colors.accentAmber,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { editingName = false }) {
                    Text(
                        text = stringResource(R.string.cancel),
                        color = colors.textSecondary,
                    )
                }
            },
        )
    }
}

@Composable
private fun FloatingMoodBadge(
    emoji: String,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    Box(
        modifier = modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(colors.bgCard)
            .border(1.dp, colors.strokeStrong, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = emoji, fontSize = 17.sp)
    }
}

@Composable
private fun YouSegmentButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) colors.bgInverse else Color.Transparent,
        modifier = Modifier.height(34.dp),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                fontFamily = InterFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                letterSpacing = 0.6.sp,
                color = if (selected) colors.textOnLight else colors.textTertiary,
            )
        }
    }
}

@Composable
private fun MoodCountPillCard(
    summary: MoodCountSummary,
    highlightCount: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.bgRaised,
        border = BorderStroke(1.dp, colors.strokeHairline),
        modifier = modifier.height(48.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = summary.mood.emoji, fontSize = 18.sp)
            Spacer(Modifier.width(10.dp))
            Text(
                text = stringResource(summary.mood.label),
                style = typography.calloutMedium,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = summary.count.toString(),
                style = typography.calloutMedium,
                color = if (highlightCount) colors.accentAmber else colors.textTertiary,
            )
        }
    }
}

private fun formatRelativeMomentTime(
    photo: JournalPhoto,
    today: LocalDate,
    now: OffsetDateTime,
    timeFormat: DateTimeFormatter,
    dateFormat: DateTimeFormatter,
): String {
    val captured = photo.capturedAt
    if (photo.date == today && captured != null) {
        val mins = Duration.between(captured, now).toMinutes()
        return when {
            mins in 0..1 -> "Just now"
            mins in 2..59 -> "$mins min ago"
            mins in 60..719 -> {
                val hrs = mins / 60
                if (hrs == 1L) "1 hour ago" else "$hrs hours ago"
            }
            else -> captured.format(timeFormat)
        }
    }
    return listOfNotNull(photo.date.format(dateFormat), captured?.format(timeFormat)).joinToString(" · ")
}
