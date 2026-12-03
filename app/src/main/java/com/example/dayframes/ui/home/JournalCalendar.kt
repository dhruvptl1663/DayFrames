package com.example.dayframes.ui.home

import android.text.format.DateFormat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.dayframes.R
import com.example.dayframes.ui.components.DaylineIconCircleButton
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.theme.InterFont
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle

@Composable
internal fun JournalCalendar(
    today: LocalDate,
    selected: LocalDate,
    photos: List<JournalPhoto>,
    modifier: Modifier,
    list: LazyListState,
    loading: Boolean,
    canAdd: Boolean,
    onSelect: (LocalDate) -> Unit,
    onOpen: (JournalPhoto) -> Unit,
    onAdd: () -> Unit,
) {
    val context = LocalContext.current
    val locale = LocalConfiguration.current.locales[0]
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val month = YearMonth.from(selected)
    val firstWeekday = DayOfWeek.MONDAY
    val byDate = remember(photos) { photos.groupBy { it.date } }
    val activeMemories = byDate[selected].orEmpty()

    val fullDate = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    val monthOnlyFormat = remember(locale) { DateTimeFormatter.ofPattern("MMMM", locale) }
    val yearOnlyFormat = remember(locale) { DateTimeFormatter.ofPattern("yyyy", locale) }
    val daySheetDateFormat = remember(locale) { DateTimeFormatter.ofPattern("EEEE, d MMM", locale) }
    val is24Hour = DateFormat.is24HourFormat(context)
    val timeFormat = remember(locale, is24Hour) {
        DateTimeFormatter.ofPattern(if (is24Hour) "H:mm" else "h:mm a", locale)
    }

    var choosingMonth by rememberSaveable { mutableStateOf(false) }
    val animated = motionEnabled()
    val scope = rememberCoroutineScope()
    val navigate = { date: LocalDate ->
        onSelect(date)
        scope.launch { list.scrollToItem(0) }
        Unit
    }

    Column(
        modifier = modifier.background(colors.bgBase),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(top = 14.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(R.string.calendar_jump),
                    ) { choosingMonth = true }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = month.format(monthOnlyFormat),
                    color = colors.textPrimary,
                    fontFamily = InterFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 28.sp,
                    letterSpacing = (-0.6).sp,
                )
                Text(
                    text = month.format(yearOnlyFormat),
                    color = colors.textTertiary,
                    fontFamily = InterFont,
                    fontWeight = FontWeight.Medium,
                    fontSize = 22.sp,
                    modifier = Modifier.padding(bottom = 2.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DaylineIconCircleButton(
                    icon = R.drawable.ic_dl_chevron_left,
                    contentDescription = stringResource(R.string.previous_month),
                    onClick = { navigate(selected.minusMonths(1)) },
                    enabled = month > YearMonth.of(1, 1),
                    size = 36.dp,
                )
                DaylineIconCircleButton(
                    icon = R.drawable.ic_dl_chevron_right,
                    contentDescription = stringResource(R.string.next_month),
                    onClick = { navigate(selected.plusMonths(1)) },
                    enabled = month < YearMonth.of(9999, 12),
                    size = 36.dp,
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            state = list,
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item(key = "calendar-grid") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                    ) {
                        repeat(7) { offset ->
                            val weekday = firstWeekday.plus(offset.toLong())
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = weekday.getDisplayName(TextStyle.NARROW, locale),
                                    color = colors.textTertiary,
                                    fontFamily = InterFont,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                )
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = month,
                        transitionSpec = {
                            if (!animated) {
                                EnterTransition.None togetherWith ExitTransition.None
                            } else {
                                val forward = targetState > initialState
                                (slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) {
                                    if (forward) it / 8 else -it / 8
                                } + fadeIn(tween(200))) togetherWith
                                    (slideOutHorizontally(tween(180, easing = FastOutSlowInEasing)) {
                                        if (forward) -it / 10 else it / 10
                                    } + fadeOut(tween(150))) using SizeTransform(clip = false)
                            }
                        },
                        label = "CalendarMonthGrid",
                    ) { targetMonth ->
                        val targetStart = targetMonth.atDay(1)
                        val targetLeading = Math.floorMod(targetStart.dayOfWeek.value - firstWeekday.value, 7)
                        val targetGridStart = targetStart.minusDays(targetLeading.toLong())
                        val weeks = (targetLeading + targetMonth.lengthOfMonth() + 6) / 7

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(weeks) { week ->
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    repeat(7) { col ->
                                        val date = targetGridStart.plusDays((week * 7 + col).toLong())
                                        val inMonth = date.month == targetMonth.month
                                        val dayPhotos = byDate[date].orEmpty()
                                        val summary = pluralStringResource(
                                            R.plurals.dayline_moments_count,
                                            dayPhotos.size,
                                            dayPhotos.size,
                                        )
                                        val description = listOfNotNull(
                                            date.format(fullDate),
                                            stringResource(R.string.today).takeIf { date == today },
                                            summary,
                                        ).joinToString(", ")

                                        DaylineCalendarCell(
                                            date = date,
                                            inMonth = inMonth,
                                            isSelected = date == selected,
                                            isToday = date == today,
                                            preview = dayPhotos.firstOrNull(),
                                            description = description,
                                            modifier = Modifier.weight(1f),
                                            onSelect = { navigate(date) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "day-list-card") {
                Spacer(Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.bgRaised,
                    border = BorderStroke(1.dp, colors.strokeHairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 18.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = selected.format(daySheetDateFormat),
                                style = typography.headline,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = pluralStringResource(
                                    R.plurals.dayline_moments_count,
                                    activeMemories.size,
                                    activeMemories.size,
                                ),
                                style = typography.timestamp,
                                color = colors.textTertiary,
                            )
                        }

                        when {
                            loading -> {
                                Spacer(Modifier.height(16.dp))
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth(),
                                    color = colors.accentAmber,
                                    trackColor = colors.strokeHairline,
                                )
                            }
                            activeMemories.isEmpty() -> {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable(enabled = canAdd && selected == today) { onAdd() }
                                        .padding(vertical = 28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.ic_dl_calendar),
                                        contentDescription = null,
                                        tint = colors.textIdle,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.dayline_no_moments_day),
                                        style = typography.footnote,
                                        color = colors.textTertiary,
                                    )
                                }
                            }
                            else -> {
                                Spacer(Modifier.height(10.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    activeMemories.forEach { photo ->
                                        DaylineMomentRow(
                                            photo = photo,
                                            timeFormat = timeFormat,
                                            onClick = { onOpen(photo) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (choosingMonth) {
        CalendarMonthPicker(month, onDismiss = { choosingMonth = false }) { target ->
            choosingMonth = false
            navigate(target.atDay(minOf(selected.dayOfMonth, target.lengthOfMonth())))
        }
    }
}

@Composable
private fun DaylineCalendarCell(
    date: LocalDate,
    inMonth: Boolean,
    isSelected: Boolean,
    isToday: Boolean,
    preview: JournalPhoto?,
    description: String,
    modifier: Modifier,
    onSelect: () -> Unit,
) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val textColor = when {
        isSelected -> colors.textOnLight
        !inMonth -> colors.textIdle
        else -> colors.textPrimary
    }

    Box(
        modifier = modifier
            .height(54.dp)
            .padding(horizontal = 2.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) colors.bgInverse else Color.Transparent)
            .selectable(
                selected = isSelected,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onSelect,
            )
            .semantics { contentDescription = description },
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 6.dp, bottom = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = date.dayOfMonth.toString(),
                fontFamily = InterFont,
                fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Medium,
                fontSize = 14.sp,
                color = textColor,
            )
            when {
                preview != null -> {
                    JournalImage(
                        photo = preview,
                        size = 120,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        scale = ContentScale.Crop,
                        showVideoBadge = false,
                    )
                }
                isToday -> {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 5.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(colors.accentAmber),
                    )
                }
                else -> {
                    Spacer(Modifier.height(18.dp))
                }
            }
        }
    }
}

@Composable
internal fun MonthArrow(label: Int, forward: Boolean, enabled: Boolean = true, onClick: () -> Unit) {
    val colors = DayFramesTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val tint = if (enabled) colors.textPrimary else colors.textSecondary.copy(alpha = 0.4f)
    IconButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
    ) {
        Icon(
            painterResource(R.drawable.memory_back),
            stringResource(label),
            Modifier
                .size(16.dp)
                .pressScale(interaction, pressedScale = 0.84f, enabled = enabled)
                .rotate(if (forward) 180f else 0f),
            tint = tint,
        )
    }
}
