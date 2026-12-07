package com.example.dayframes.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.example.dayframes.R
import com.example.dayframes.ui.theme.DayFramesTheme
import java.time.format.DateTimeFormatter

@Composable
internal fun JournalTimeline(
    state: JournalState,
    list: LazyListState,
    modifier: Modifier,
    motion: PhotoTransition,
    originId: String?,
    progress: State<Float>,
    restoreFocus: String?,
    onFocusRestored: () -> Unit,
    onOpen: (JournalPhoto, Float) -> Unit,
) {
    val locale = LocalConfiguration.current.locales[0]
    val weekday = remember(locale) { DateTimeFormatter.ofPattern("EEE", locale) }
    val monthYear = remember(locale) { DateTimeFormatter.ofPattern("MMM yy", locale) }
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    LazyColumn(
        modifier = modifier.fillMaxSize(), state = list,
        contentPadding = PaddingValues(horizontal = DayFramesTheme.spacing.screenPadding, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Text(
                stringResource(R.string.nav_timeline),
                style = typography.displayLargeTitle,
                color = colors.textPrimary,
            )
        }
        if (state.photos.isEmpty()) item {
            if (state.loading) CircularProgressIndicator(color = colors.accentAmber)
            else Text(stringResource(R.string.timeline_empty), style = typography.callout, color = colors.textSecondary)
        }
        items(state.photos, key = { it.id }) { photo ->
            val focus = remember { FocusRequester() }
            LaunchedEffect(restoreFocus == photo.id) {
                if (restoreFocus == photo.id) {
                    withFrameNanos { }
                    focus.requestFocus()
                    onFocusRestored()
                }
            }
            val row = Modifier.fillMaxWidth().focusRequester(focus)
                .clickable(role = Role.Button) { onOpen(photo, list.photoPosition(photo.id)) }
            Row(row.clip(RoundedCornerShape(DayFramesTheme.radii.sm)).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.width(68.dp)) {
                    Text(photo.date.format(weekday), style = typography.caps, color = colors.textTertiary)
                    Text(photo.date.dayOfMonth.toString(), style = typography.displayTitle1, color = colors.textPrimary)
                    Text(photo.date.format(monthYear), style = typography.timestamp, color = colors.textTertiary)
                }
                Box(Modifier.fillMaxWidth().height(132.dp).then(motion.bounds(photo)).clip(RoundedCornerShape(DayFramesTheme.radii.md))) {
                    JournalImage(photo, FeedImageSize, Modifier.fillMaxSize().photoLayer({ list.photoPosition(photo.id) }) {
                        when {
                            !motion.enabled -> 0f
                            originId == photo.id -> 1f - progress.value
                            else -> 1f
                        }
                    })
                }
            }
        }
    }
}
