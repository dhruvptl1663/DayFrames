package com.example.dayframes.ui.home

import android.text.format.DateFormat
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.ripple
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dayframes.R
import com.example.dayframes.ui.camera.MemoryMood
import com.example.dayframes.ui.components.DaylineGlassStyle
import com.example.dayframes.ui.components.DaylineIconCircleButton
import com.example.dayframes.ui.components.DaylinePillButton
import com.example.dayframes.ui.components.DaylinePillStyle
import com.example.dayframes.ui.components.daylineGlass
import com.example.dayframes.ui.components.daylineHazeSource
import com.example.dayframes.ui.components.rememberDaylineHazeState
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

/**
 * Bottom space so the last item scrolls clear of the floating tab bar
 * (68 pt bar + 12 pt margin + system navigation inset) with a little breathing room.
 */
@Composable
internal fun profileTabBarClearance(): Dp =
    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 68.dp + 12.dp + 16.dp

/**
 * Figma 10 · Memories.
 *  10A — "On this day": header + year pill, search field, flashback Moment Card, Favorites strip.
 *  10B — filtered results: active filter chips + "Clear all", count line, grouped results card.
 * The header and the search field stay pinned; everything below scrolls ("Search field sticks under the header").
 */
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
    val clearAllFilters = {
        searchQuery = ""
        selectedMood = null
        selectedPlace = null
        onConsumeInitialFilter()
    }

    Column(
        modifier = modifier
            .fillMaxSize(),
    ) {
        // Body pad top 4 / h 20, gap 16 — "Memories Header" (36 pt).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 4.dp)
                .height(36.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(R.string.dayline_on_this_day),
                style = typography.displayTitle1,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box {
                YearPill(
                    year = selectedYear,
                    onClick = { yearMenuExpanded = true },
                )
                DropdownMenu(
                    expanded = yearMenuExpanded,
                    onDismissRequest = { yearMenuExpanded = false },
                    containerColor = colors.bgRaised,
                    shape = RoundedCornerShape(20.dp),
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

        Spacer(Modifier.height(16.dp))

        MemoriesSearchField(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            highlighted = searchFocused || hasActiveFilter,
            filterActive = selectedMood != null || selectedPlace != null,
            onFocusChange = { searchFocused = it },
            onOpenFilters = { filterSheetOpen = true },
            modifier = Modifier.padding(horizontal = 20.dp),
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(top = 16.dp, bottom = profileTabBarClearance()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (photos.isEmpty()) {
                item(key = "memories-empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 32.dp, vertical = 48.dp),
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
                // 10B — "Active filters" row (40 pt, gap 8).
                item(key = "memories-active-chips") {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val activeMoodDisplay = resolveMoodDisplay(selectedMood)
                        if (activeMoodDisplay != null) {
                            MemoriesFilterChip(
                                label = "${activeMoodDisplay.emoji} ${activeMoodDisplay.label}",
                                onRemove = {
                                    selectedMood = null
                                    onConsumeInitialFilter()
                                },
                                modifier = Modifier.align(Alignment.CenterVertically),
                            )
                        }
                        selectedPlace?.let { place ->
                            MemoriesFilterChip(
                                label = place,
                                onRemove = { selectedPlace = null },
                                modifier = Modifier.align(Alignment.CenterVertically),
                            )
                        }
                        DaylinePillButton(
                            label = stringResource(R.string.dayline_clear_all),
                            onClick = clearAllFilters,
                            style = DaylinePillStyle.Text,
                        )
                    }
                }

                item(key = "memories-results-summary") {
                    val countLabel = pluralStringResource(
                        R.plurals.dayline_moments_count,
                        filteredPhotos.size,
                        filteredPhotos.size,
                    )
                    val summary = buildList {
                        add(countLabel)
                        resolveMoodDisplay(selectedMood)?.let { add(it.label) }
                        selectedPlace?.let { add(it) }
                    }.joinToString(" · ")
                    Text(
                        text = summary,
                        style = typography.sectionLabel,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                }

                item(key = "memories-results-card") {
                    // "Results": #141416, hairline, r 28, pad 16, gap 8.
                    val cardShape = RoundedCornerShape(28.dp)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .clip(cardShape)
                            .background(colors.bgRaised)
                            .border(1.dp, colors.strokeHairline, cardShape)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (filteredPhotos.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_dl_search),
                                    contentDescription = null,
                                    tint = colors.textIdle,
                                    modifier = Modifier.size(24.dp),
                                )
                                Text(
                                    text = stringResource(R.string.memories_no_results),
                                    style = typography.footnote,
                                    color = colors.textTertiary,
                                )
                            }
                        } else {
                            groupedResults.forEachIndexed { groupIdx, group ->
                                if (groupIdx > 0) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(1.dp)
                                            .background(colors.strokeHairline),
                                    )
                                }
                                Text(
                                    text = group.title,
                                    style = typography.caps,
                                    color = colors.textTertiary,
                                )
                                group.photos.forEach { photo ->
                                    val datePart = if (photo.date == today) {
                                        stringResource(R.string.today)
                                    } else {
                                        photo.date.format(rowDateFormat)
                                    }
                                    val timePart = photo.capturedAt?.format(timeFormat)
                                    val placePart = photo.location?.trim()?.takeIf { it.isNotEmpty() }
                                    DaylineMomentRow(
                                        photo = photo,
                                        timeFormat = timeFormat,
                                        metaOverride = listOfNotNull(datePart, timePart, placePart).joinToString(" · "),
                                        onClick = { onOpen(photo, 0.5f) },
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // 10A — On this day.
                if (flashbackPhoto != null) {
                    item(key = "memories-flashback-label") {
                        val yearsDiff = today.year - flashbackPhoto.date.year
                        val subLabel = when {
                            yearsDiff == 1 -> stringResource(R.string.memories_one_year_ago)
                            yearsDiff == 2 -> stringResource(R.string.memories_two_years_ago)
                            yearsDiff > 2 -> stringResource(R.string.memories_years_ago, yearsDiff)
                            else -> stringResource(R.string.dayline_recent_highlight)
                        }
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                                .height(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_dl_memories),
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = subLabel,
                                style = typography.sectionLabel,
                                color = colors.textSecondary,
                            )
                        }
                    }

                    item(key = "memories-flashback-card") {
                        FlashbackMomentCard(
                            photo = flashbackPhoto,
                            dateText = listOfNotNull(
                                flashbackPhoto.date.format(cardDateFormat),
                                flashbackPhoto.capturedAt?.format(timeFormat),
                            ).joinToString(" · "),
                            onClick = { onOpen(flashbackPhoto, 0.4f) },
                            modifier = Modifier.padding(horizontal = 20.dp),
                        )
                    }
                }

                item(key = "memories-favorites-header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.dayline_favorites),
                            style = typography.sectionLabel,
                            color = colors.textSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(R.string.dayline_pinned_count, pinnedPhotos.size),
                            style = typography.timestamp,
                            color = colors.textTertiary,
                        )
                    }
                }

                item(key = "memories-favorites-strip") {
                    if (pinnedPhotos.isEmpty()) {
                        val hintShape = RoundedCornerShape(20.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .daylineGlass(hintShape, DaylineGlassStyle.Card)
                                .padding(16.dp),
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
                    } else {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 20.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(pinnedPhotos, key = { "fav-${it.id}" }) { fav ->
                                FavoriteTile(photo = fav, onClick = { onOpen(fav, 0.7f) })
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
                if (selectedMood == null) onConsumeInitialFilter()
            },
            onSelectPlace = {
                selectedPlace = if (selectedPlace == it) null else it
            },
            onDismiss = { filterSheetOpen = false },
        )
    }
}

/** Year pill: amber 20% fill, 1 px amber stroke, glass blur + highlight, 36 high, pad 14, gap 6. */
@Composable
private fun YearPill(
    year: Int,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .height(36.dp)
            .pressScale(interaction, pressedScale = 0.96f)
            .daylineGlass(
                shape = CircleShape,
                style = DaylineGlassStyle.Card,
                fill = colors.accentAmberSoft,
                borderColor = colors.accentAmber,
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.accentAmber),
                role = Role.Button,
                onClickLabel = stringResource(R.string.memories_choose_year, year),
                onClick = onClick,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = year.toString(),
            style = DayFramesTheme.typography.calloutMedium,
            color = colors.accentAmber,
        )
        Icon(
            painter = painterResource(R.drawable.ic_dl_chevron_down),
            contentDescription = null,
            tint = colors.accentAmber,
            modifier = Modifier.size(14.dp),
        )
    }
}

/** Figma "Search Field": glass pill 44 high, pad 14, gap 8, 18 pt icons; amber stroke when focused/filtered. */
@Composable
private fun MemoriesSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    highlighted: Boolean,
    filterActive: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onOpenFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp)
            .daylineGlass(
                shape = CircleShape,
                style = DaylineGlassStyle.Card,
                borderColor = if (highlighted) colors.accentAmber else colors.strokeHairline,
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_dl_search),
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(18.dp),
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) {
                Text(
                    text = stringResource(R.string.dayline_search_memories),
                    style = typography.callout,
                    color = colors.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = typography.callout.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accentAmber),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { onFocusChange(it.isFocused) },
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                painter = painterResource(R.drawable.ic_dl_close),
                contentDescription = stringResource(R.string.memories_clear_search),
                tint = colors.textSecondary,
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .clickable { onQueryChange("") },
            )
        }
        Icon(
            painter = painterResource(R.drawable.ic_dl_filter),
            contentDescription = stringResource(R.string.memories_filters),
            tint = if (filterActive) colors.accentAmber else colors.textSecondary,
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .clickable(role = Role.Button, onClick = onOpenFilters),
        )
    }
}

/**
 * Figma "Moment Card" (362 x 360, r 32, pad 20/20/24/20): photo + bottom scrim, caption, date · time,
 * place, and a 40 pt glass mood bubble. The bubble blurs the photo for real (photo + scrim = Haze source,
 * bubble is a sibling layer).
 */
@Composable
private fun FlashbackMomentCard(
    photo: JournalPhoto,
    dateText: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val caption = photo.title?.trim()?.takeIf { it.isNotEmpty() }
    val shape = RoundedCornerShape(32.dp)
    val haze = rememberDaylineHazeState()
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(360.dp)
            .pressScale(interaction, pressedScale = 0.98f)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .daylineHazeSource(haze),
        ) {
            JournalImage(
                photo = photo,
                size = 1600,
                modifier = Modifier.fillMaxSize(),
                scale = ContentScale.Crop,
                showVideoBadge = false,
            )
            // Scrim: 452 pt gradient (clear → clear @45% → black) clipped to the 360 pt card.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            0.56f to Color.Transparent,
                            1f to Color.Black.copy(alpha = 0.72f),
                        ),
                    ),
            )
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (caption != null) {
                    Text(
                        text = caption,
                        style = typography.headline,
                        color = colors.textPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = dateText,
                        style = typography.calloutMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                    val place = photo.location?.trim()?.takeIf { it.isNotEmpty() }
                    if (place != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_dl_pin),
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = place,
                                style = typography.footnote,
                                color = colors.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
            val mood = resolveMoodDisplay(photo.mood)
            if (mood != null) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .daylineGlass(CircleShape, DaylineGlassStyle.Card, haze),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = mood.emoji, fontSize = 20.sp)
                }
            }
        }
    }
}

/** Favorites strip tile: 112 x 150, r 20, light bottom gradient, 26 pt black-60% star badge at top-right (8 pt inset). */
@Composable
private fun FavoriteTile(
    photo: JournalPhoto,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .width(112.dp)
            .height(150.dp)
            .pressScale(interaction, pressedScale = 0.96f)
            .clip(shape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.textPrimary),
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        JournalImage(
            photo = photo,
            size = 420,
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
                        0.45f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.3f),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 8.dp, end = 8.dp)
                .size(26.dp)
                .clip(CircleShape)
                .background(colors.bgScrim),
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

/** Figma "Filter Chip": 32 high, amber 20% fill, 1 px amber stroke, pad 12/8, gap 6, Medium 13 label, 14 pt close. */
@Composable
private fun MemoriesFilterChip(
    label: String,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val removeLabel = stringResource(R.string.memories_remove_filter, label)
    Row(
        modifier = modifier
            .height(32.dp)
            .pressScale(interaction, pressedScale = 0.96f)
            .clip(CircleShape)
            .background(colors.accentAmberSoft)
            .border(1.dp, colors.accentAmber, CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = colors.accentAmber),
                role = Role.Button,
                onClickLabel = removeLabel,
                onClick = onRemove,
            )
            .padding(start = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = DayFramesTheme.typography.sectionLabel,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Icon(
            painter = painterResource(R.drawable.ic_dl_close),
            contentDescription = null,
            tint = colors.textSecondary,
            modifier = Modifier.size(14.dp),
        )
    }
}

/** Selectable chip used inside the filter sheet (same Filter Chip geometry, glass when idle). */
@Composable
private fun MemoriesSheetChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    Box(
        modifier = Modifier
            .height(32.dp)
            .then(
                if (selected) {
                    Modifier
                        .clip(CircleShape)
                        .background(colors.accentAmberSoft)
                        .border(1.dp, colors.accentAmber, CircleShape)
                } else {
                    Modifier.daylineGlass(CircleShape, DaylineGlassStyle.Card)
                },
            )
            .clickable(role = Role.Checkbox, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = DayFramesTheme.typography.sectionLabel,
            color = colors.textPrimary,
            maxLines = 1,
        )
    }
}

/** Filter sheet — Figma Bottom Sheet: #141416, top radius 32, grabber, title + 32 pt close. */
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
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        containerColor = colors.bgRaised,
        contentColor = colors.textPrimary,
        scrimColor = colors.bgScrim,
        tonalElevation = 0.dp,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 9.dp, bottom = 16.dp)
                    .size(36.dp, 5.dp)
                    .clip(CircleShape)
                    .background(colors.textPrimary.copy(alpha = 0.3f)),
            )
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.memories_filters),
                    style = typography.displayTitle2,
                    color = colors.textPrimary,
                    modifier = Modifier.weight(1f),
                )
                DaylineIconCircleButton(
                    icon = R.drawable.ic_dl_close,
                    contentDescription = stringResource(R.string.close),
                    onClick = onDismiss,
                    size = 32.dp,
                    iconSize = 16.dp,
                    tint = colors.textSecondary,
                    hazeState = null,
                )
            }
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
                    MemoriesSheetChip(
                        label = "${mood.emoji} ${stringResource(mood.label)}",
                        selected = selectedMood.equals(mood.name, ignoreCase = true),
                        onClick = { onSelectMood(mood.name) },
                    )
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
                        MemoriesSheetChip(
                            label = place,
                            selected = selectedPlace.equals(place, ignoreCase = true),
                            onClick = { onSelectPlace(place) },
                        )
                    }
                }
            }
        }
    }
}
