package com.example.dayframes.ui.home

import android.text.format.DateFormat
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import com.example.dayframes.ui.components.DaylineGlassCard
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.components.resolveMoodDisplay
import com.example.dayframes.ui.theme.DayFramesTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

internal data class MemoryGroup(
    val title: String,
    val photos: List<JournalPhoto>,
)

internal fun filterMemories(
    photos: List<JournalPhoto>,
    query: String,
    moodFilter: String?,
    placeFilter: String?,
): List<JournalPhoto> {
    val needle = query.trim().lowercase(Locale.getDefault())
    return photos.filter { photo ->
        val matchesMood = moodFilter == null || photo.mood.equals(moodFilter, ignoreCase = true)
        val matchesPlace = placeFilter == null || photo.location.equals(placeFilter, ignoreCase = true)
        val matchesQuery = needle.isEmpty() ||
            photo.title.orEmpty().lowercase(Locale.getDefault()).contains(needle) ||
            photo.location.orEmpty().lowercase(Locale.getDefault()).contains(needle)
        matchesMood && matchesPlace && matchesQuery
    }
}

internal fun availableMemoryYears(photos: List<JournalPhoto>, today: LocalDate): List<Int> {
    val years = photos.map { it.date.year }.toMutableSet()
    years.add(today.year)
    return years.sortedDescending()
}

internal fun selectFlashbackPhoto(
    photos: List<JournalPhoto>,
    today: LocalDate,
    targetYear: Int,
): JournalPhoto? {
    val inYear = photos.filter { it.date.year == targetYear }
    val pool = if (inYear.isNotEmpty()) inYear else photos
    if (pool.isEmpty()) return null
    val exactDay = pool.firstOrNull {
        it.date.month == today.month && it.date.dayOfMonth == today.dayOfMonth
    }
    if (exactDay != null) return exactDay
    val targetAnchor = today.withYear(targetYear.coerceIn(1900, 9999))
    return pool.minByOrNull { kotlin.math.abs(ChronoUnit.DAYS.between(it.date, targetAnchor)) }
}

internal fun groupFilteredMemories(
    photos: List<JournalPhoto>,
    today: LocalDate,
    thisWeekLabel: String,
    locale: Locale,
): List<MemoryGroup> {
    val weekStart = today.minusDays(6)
    val thisWeek = mutableListOf<JournalPhoto>()
    val byMonth = linkedMapOf<String, MutableList<JournalPhoto>>()
    val monthFormatter = DateTimeFormatter.ofPattern("MMMM", locale)
    val monthYearFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", locale)

    for (photo in photos.sortedWith(compareByDescending<JournalPhoto> { it.date }.thenByDescending { it.revision })) {
        if (!photo.date.isBefore(weekStart)) {
            thisWeek += photo
        } else {
            val label = if (photo.date.year == today.year) {
                photo.date.format(monthFormatter).uppercase(locale)
            } else {
                photo.date.format(monthYearFormatter).uppercase(locale)
            }
            byMonth.getOrPut(label) { mutableListOf() }.add(photo)
        }
    }

    val result = mutableListOf<MemoryGroup>()
    if (thisWeek.isNotEmpty()) result += MemoryGroup(thisWeekLabel, thisWeek)
    byMonth.forEach { (label, items) -> result += MemoryGroup(label, items) }
    return result
}

@Composable
internal fun MemoriesScreen(
    today: LocalDate,
    photos: List<JournalPhoto>,
    initialMoodFilter: String? = null,
    onConsumeInitialFilter: () -> Unit = {},
    modifier: Modifier = Modifier,
    onOpen: (JournalPhoto, Float) -> Unit,
    onAdd: () -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val is24Hour = DateFormat.is24HourFormat(context)
    val timeFormat = remember(locale, is24Hour) {
        DateTimeFormatter.ofPattern(if (is24Hour) "H:mm" else "h:mm a", locale)
    }
    val cardDateFormat = remember(locale) { DateTimeFormatter.ofPattern("EEE, d MMM yyyy", locale) }
    val rowDateFormat = remember(locale) { DateTimeFormatter.ofPattern("EEE, d MMM", locale) }

    val years = remember(photos, today) { availableMemoryYears(photos, today) }
    val defaultYear = remember(years, today) {
        years.firstOrNull { it < today.year } ?: years.firstOrNull() ?: today.year
    }
    var selectedYear by rememberSaveable(defaultYear) { mutableStateOf(defaultYear) }
    var yearMenuExpanded by remember { mutableStateOf(false) }

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    var selectedMood by rememberSaveable(initialMoodFilter) { mutableStateOf(initialMoodFilter) }
    var selectedPlace by rememberSaveable { mutableStateOf<String?>(null) }
    var filterSheetOpen by remember { mutableStateOf(false) }

    val hasActiveFilter = searchQuery.isNotBlank() || selectedMood != null || selectedPlace != null
    val filteredPhotos = remember(photos, searchQuery, selectedMood, selectedPlace) {
        filterMemories(photos, searchQuery, selectedMood, selectedPlace)
    }
    val flashbackPhoto = remember(photos, today, selectedYear) {
        selectFlashbackPhoto(photos, today, selectedYear)
    }
    val pinnedPhotos = remember(photos) {
        photos.filter { it.pinned }.sortedByDescending { it.date }
    }
    val availablePlaces = remember(photos) {
        photos.mapNotNull { it.location?.trim()?.takeIf { loc -> loc.isNotEmpty() } }
            .distinct()
            .sorted()
    }
    val thisWeekLabel = stringResource(R.string.dayline_this_week)
    val groupedResults = remember(filteredPhotos, today, thisWeekLabel, locale) {
        groupFilteredMemories(filteredPhotos, today, thisWeekLabel, locale)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(colors.bgBase),
        contentPadding = PaddingValues(bottom = 104.dp),
    ) {
        item(key = "memories-header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 14.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.dayline_on_this_day),
                    style = typography.displayLargeTitle,
                    color = colors.textPrimary,
                )

                Box {
                    Surface(
                        onClick = { yearMenuExpanded = true },
                        shape = CircleShape,
                        color = colors.accentAmberSoft,
                        border = BorderStroke(1.dp, colors.accentAmber.copy(alpha = 0.65f)),
                        modifier = Modifier.height(36.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = selectedYear.toString(),
                                style = typography.calloutMedium,
                                color = colors.accentAmber,
                            )
                            Icon(
                                painter = painterResource(R.drawable.ic_dl_chevron_down),
                                contentDescription = null,
                                tint = colors.accentAmber,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = yearMenuExpanded,
                        onDismissRequest = { yearMenuExpanded = false },
                        containerColor = colors.bgCard,
                    ) {
                        years.forEach { year ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = year.toString(),
                                        style = typography.calloutMedium,
                                        color = if (year == selectedYear) colors.accentAmber else colors.textPrimary,
                                    )
                                },
                                onClick = {
                                    selectedYear = year
                                    yearMenuExpanded = false
                                },
                            )
                        }
                    }
                }
            }
        }

        item(key = "memories-search-bar") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(colors.bgRaised)
                    .border(
                        1.dp,
                        if (searchFocused || hasActiveFilter) {
                            colors.accentAmber.copy(alpha = 0.65f)
                        } else {
                            colors.strokeHairline
                        },
                        CircleShape,
                    )
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dl_search),
                        contentDescription = null,
                        tint = colors.textTertiary,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(R.string.dayline_search_memories),
                                style = typography.footnote,
                                color = colors.textTertiary,
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = typography.footnote.copy(color = colors.textPrimary),
                            cursorBrush = SolidColor(colors.accentAmber),
                            modifier = Modifier
                                .fillMaxWidth()
                                .onFocusChanged { searchFocused = it.isFocused },
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            painter = painterResource(R.drawable.ic_dl_close),
                            contentDescription = stringResource(R.string.close),
                            tint = colors.textTertiary,
                            modifier = Modifier
                                .size(16.dp)
                                .clickable { searchQuery = "" },
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Icon(
                        painter = painterResource(R.drawable.ic_dl_filter),
                        contentDescription = null,
                        tint = if (selectedMood != null || selectedPlace != null) colors.accentAmber else colors.textTertiary,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { filterSheetOpen = true },
                    )
                }
            }
        }

        if (photos.isEmpty()) {
            item(key = "memories-empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_dl_memories),
                        contentDescription = null,
                        tint = colors.textIdle,
                        modifier = Modifier.size(36.dp),
                    )
                    Text(
                        text = stringResource(R.string.dayline_memories_empty),
                        style = typography.footnote,
                        color = colors.textSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    DaylinePillButton(
                        label = stringResource(R.string.dayline_take_first_moment),
                        leadingIcon = R.drawable.ic_dl_plus,
                        onClick = onAdd,
                        style = DaylinePillStyle.Primary,
                    )
                }
            }
        } else if (hasActiveFilter) {
            item(key = "memories-active-chips") {
                Spacer(Modifier.height(14.dp))
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val activeMoodDisplay = resolveMoodDisplay(selectedMood)
                    if (activeMoodDisplay != null) {
                        FilterChipPill(
                            label = "${activeMoodDisplay.emoji} ${activeMoodDisplay.label}",
                            onRemove = {
                                selectedMood = null
                                onConsumeInitialFilter()
                            },
                        )
                    }
                    if (selectedPlace != null) {
                        FilterChipPill(
                            label = selectedPlace!!,
                            onRemove = { selectedPlace = null },
                        )
                    }
                    Box(
                        modifier = Modifier
                            .height(34.dp)
                            .clip(CircleShape)
                            .clickable {
                                searchQuery = ""
                                selectedMood = null
                                selectedPlace = null
                                onConsumeInitialFilter()
                            }
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.dayline_clear_all),
                            style = typography.callout,
                            color = colors.textSecondary,
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                val countLabel = pluralStringResource(
                    R.plurals.dayline_moments_count,
                    filteredPhotos.size,
                    filteredPhotos.size,
                )
                val summaryParts = buildList {
                    add(countLabel)
                    resolveMoodDisplay(selectedMood)?.let { add(it.label) }
                    selectedPlace?.let { add(it) }
                }.joinToString(" · ")
                Text(
                    text = summaryParts,
                    style = typography.timestamp,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = 20.dp),
                )
            }

            item(key = "memories-filtered-card") {
                Spacer(Modifier.height(12.dp))
                if (filteredPhotos.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = colors.bgRaised,
                        border = BorderStroke(1.dp, colors.strokeHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_dl_search),
                                contentDescription = null,
                                tint = colors.textIdle,
                                modifier = Modifier.size(26.dp),
                            )
                            Text(
                                text = stringResource(R.string.dayline_no_moments_day),
                                style = typography.footnote,
                                color = colors.textTertiary,
                            )
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(26.dp),
                        color = colors.bgRaised,
                        border = BorderStroke(1.dp, colors.strokeHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            groupedResults.forEachIndexed { groupIdx, group ->
                                if (groupIdx > 0) {
                                    HorizontalDivider(color = colors.strokeHairline)
                                }
                                Text(
                                    text = group.title,
                                    style = typography.caps,
                                    color = colors.textTertiary,
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    group.photos.forEach { photo ->
                                        val datePart = if (photo.date == today) {
                                            stringResource(R.string.today)
                                        } else {
                                            photo.date.format(rowDateFormat)
                                        }
                                        val timePart = photo.capturedAt?.format(timeFormat)
                                        val placePart = photo.location?.trim()?.takeIf { it.isNotEmpty() }
                                        val meta = listOfNotNull(datePart, timePart, placePart).joinToString(" · ")
                                        DaylineMomentRow(
                                            photo = photo,
                                            timeFormat = timeFormat,
                                            metaOverride = meta,
                                            onClick = { onOpen(photo, 0.5f) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            if (flashbackPhoto != null) {
                item(key = "memories-flashback") {
                    Spacer(Modifier.height(16.dp))
                    val yearsDiff = today.year - flashbackPhoto.date.year
                    val subLabel = when {
                        yearsDiff == 1 -> "One year ago today"
                        yearsDiff == 2 -> "Two years ago today"
                        yearsDiff > 2 -> "$yearsDiff years ago today"
                        else -> stringResource(R.string.dayline_recent_highlight)
                    }
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_dl_memories),
                            contentDescription = null,
                            tint = colors.textTertiary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = subLabel,
                            style = typography.footnote,
                            color = colors.textTertiary,
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    val cardInteraction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(340.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .border(1.dp, colors.strokeHairline, RoundedCornerShape(28.dp))
                            .clickable(
                                interactionSource = cardInteraction,
                                indication = null,
                                onClick = { onOpen(flashbackPhoto, 0.4f) },
                            ),
                    ) {
                        JournalImage(
                            photo = flashbackPhoto,
                            size = 1600,
                            modifier = Modifier.fillMaxSize(),
                            scale = ContentScale.Crop,
                            showVideoBadge = false,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0f to Color.Transparent,
                                        0.5f to Color.Transparent,
                                        1f to Color.Black.copy(alpha = 0.78f),
                                    ),
                                ),
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = flashbackPhoto.title?.trim()?.takeIf { it.isNotEmpty() }
                                        ?: stringResource(R.string.dayline_untitled_moment),
                                    style = typography.displayTitle2.copy(fontSize = 19.sp),
                                    color = colors.textPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    val dateStr = flashbackPhoto.date.format(cardDateFormat)
                                    val timeStr = flashbackPhoto.capturedAt?.format(timeFormat)
                                    Text(
                                        text = listOfNotNull(dateStr, timeStr).joinToString(" · "),
                                        style = typography.timestamp,
                                        color = colors.textPrimary.copy(alpha = 0.84f),
                                    )
                                    val place = flashbackPhoto.location?.trim()?.takeIf { it.isNotEmpty() }
                                    if (place != null) {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_dl_pin),
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = place,
                                            style = typography.timestamp,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            val mood = resolveMoodDisplay(flashbackPhoto.mood)
                            if (mood != null) {
                                Spacer(Modifier.width(12.dp))
                                DaylineGlassCard(
                                    shape = CircleShape,
                                    modifier = Modifier.size(44.dp),
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text(text = mood.emoji, fontSize = 20.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "memories-favorites") {
                Spacer(Modifier.height(22.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.dayline_favorites),
                        style = typography.headline,
                        color = colors.textPrimary,
                    )
                    Text(
                        text = stringResource(R.string.dayline_pinned_count, pinnedPhotos.size),
                        style = typography.timestamp,
                        color = colors.textTertiary,
                    )
                }

                Spacer(Modifier.height(12.dp))

                if (pinnedPhotos.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.bgRaised,
                        border = BorderStroke(1.dp, colors.strokeHairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_dl_star),
                                contentDescription = null,
                                tint = colors.accentAmber,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.dayline_favorites_hint),
                                style = typography.footnote,
                                color = colors.textSecondary,
                            )
                        }
                    }
                } else {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(pinnedPhotos, key = { "fav-${it.id}" }) { fav ->
                            Box(
                                modifier = Modifier
                                    .width(114.dp)
                                    .height(152.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, colors.strokeHairline, RoundedCornerShape(18.dp))
                                    .clickable { onOpen(fav, 0.7f) },
                            ) {
                                JournalImage(
                                    photo = fav,
                                    size = 420,
                                    modifier = Modifier.fillMaxSize(),
                                    scale = ContentScale.Crop,
                                    showVideoBadge = false,
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(8.dp)
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.56f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_dl_star_fill),
                                        contentDescription = null,
                                        tint = colors.accentAmber,
                                        modifier = Modifier.size(13.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (filterSheetOpen) {
        MemoriesFilterSheet(
            selectedMood = selectedMood,
            selectedPlace = selectedPlace,
            places = availablePlaces,
            onSelectMood = {
                selectedMood = if (selectedMood == it) null else it
            },
            onSelectPlace = {
                selectedPlace = if (selectedPlace == it) null else it
            },
            onDismiss = { filterSheetOpen = false },
        )
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    onRemove: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    Surface(
        onClick = onRemove,
        shape = CircleShape,
        color = colors.accentAmberSoft,
        border = BorderStroke(1.dp, colors.accentAmber.copy(alpha = 0.7f)),
        modifier = Modifier.height(34.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = label,
                style = typography.timestamp.copy(fontWeight = FontWeight.Medium),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                painter = painterResource(R.drawable.ic_dl_close),
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(11.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MemoriesFilterSheet(
    selectedMood: String?,
    selectedPlace: String?,
    places: List<String>,
    onSelectMood: (String) -> Unit,
    onSelectPlace: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = colors.bgCard,
        contentColor = colors.textPrimary,
        dragHandle = { HomeSheetHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.mood_heading).uppercase(),
                style = typography.caps,
                color = colors.textTertiary,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MemoryMood.entries.forEach { mood ->
                    val active = selectedMood.equals(mood.name, ignoreCase = true)
                    Surface(
                        onClick = { onSelectMood(mood.name) },
                        shape = CircleShape,
                        color = if (active) colors.accentAmberSoft else colors.bgRaised,
                        border = BorderStroke(
                            1.dp,
                            if (active) colors.accentAmber else colors.strokeHairline,
                        ),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(text = mood.emoji, fontSize = 14.sp)
                            Text(
                                text = stringResource(mood.label),
                                style = typography.timestamp,
                                color = colors.textPrimary,
                            )
                        }
                    }
                }
            }

            if (places.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.dayline_place_title).uppercase(),
                    style = typography.caps,
                    color = colors.textTertiary,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    places.forEach { place ->
                        val active = selectedPlace.equals(place, ignoreCase = true)
                        Surface(
                            onClick = { onSelectPlace(place) },
                            shape = CircleShape,
                            color = if (active) colors.accentAmberSoft else colors.bgRaised,
                            border = BorderStroke(
                                1.dp,
                                if (active) colors.accentAmber else colors.strokeHairline,
                            ),
                        ) {
                            Text(
                                text = place,
                                style = typography.timestamp,
                                color = colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
