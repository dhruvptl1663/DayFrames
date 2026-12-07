package com.example.dayframes.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.dayframes.R
import com.example.dayframes.ui.theme.DayFramesTheme
import com.example.dayframes.ui.components.DaylineIconCircleButton
import java.time.Month
import java.time.YearMonth
import java.time.format.TextStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CalendarMonthPicker(selected: YearMonth, onDismiss: () -> Unit, onPick: (YearMonth) -> Unit) {
    var input by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(selected.year.toString()))
    }
    val year = input.text.toIntOrNull()?.takeIf { it in 1..9999 }
    val colors = DayFramesTheme.colors
    val typography = DayFramesTheme.typography
    val locale = LocalConfiguration.current.locales[0]
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = RoundedCornerShape(
            topStart = DayFramesTheme.radii.lg,
            topEnd = DayFramesTheme.radii.lg,
        ),
        containerColor = colors.bgRaised,
        contentColor = colors.textPrimary,
        scrimColor = colors.bgScrim,
        tonalElevation = 0.dp,
        dragHandle = { HomeSheetHandle() },
    ) {
        val focus = LocalFocusManager.current
        Column(
            Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.calendar_jump),
                style = typography.displayTitle2,
                color = colors.textPrimary,
            )
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DaylineIconCircleButton(
                    icon = R.drawable.ic_dl_chevron_left,
                    contentDescription = stringResource(R.string.previous_year),
                    onClick = { year?.let { input = TextFieldValue((it - 1).toString()) } },
                    enabled = year != null && year > 1,
                    size = 36.dp,
                    iconSize = 18.dp,
                    hazeState = null,
                )
                OutlinedTextField(
                    value = input,
                    onValueChange = { next ->
                        if (next.text.length <= 4 && next.text.all { it.isDigit() }) input = next
                    },
                    singleLine = true,
                    label = {
                        Text(
                            stringResource(R.string.calendar_year),
                            style = typography.timestamp,
                            color = colors.textSecondary,
                        )
                    },
                    modifier = Modifier.weight(1f).onFocusChanged {
                        if (it.isFocused) input = input.copy(selection = TextRange(0, input.text.length))
                    },
                    textStyle = typography.headline.copy(
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    ),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.strokeStrong,
                        unfocusedBorderColor = colors.strokeHairline,
                        focusedContainerColor = colors.bgCard,
                        unfocusedContainerColor = colors.bgCard,
                        focusedLabelColor = colors.textSecondary,
                        unfocusedLabelColor = colors.textSecondary,
                        cursorColor = colors.accentAmber,
                    ),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { focus.clearFocus() }),
                )
                DaylineIconCircleButton(
                    icon = R.drawable.ic_dl_chevron_right,
                    contentDescription = stringResource(R.string.next_year),
                    onClick = { year?.let { input = TextFieldValue((it + 1).toString()) } },
                    enabled = year != null && year < 9999,
                    size = 36.dp,
                    iconSize = 18.dp,
                    hazeState = null,
                )
            }
            Month.values().asList().chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { month ->
                        val active = year == selected.year && month == selected.month
                        val shape = RoundedCornerShape(DayFramesTheme.radii.sm)
                        val chipInteraction = remember { MutableInteractionSource() }
                        val chipBg by animateMotionColor(
                            if (active) colors.bgInverse else colors.bgCard,
                            label = "MonthChipBg",
                        )
                        val chipBorder by animateMotionColor(
                            if (active) colors.bgInverse else colors.strokeHairline,
                            label = "MonthChipBorder",
                        )
                        val chipText by animateMotionColor(
                            when {
                                year == null -> colors.textIdle
                                active -> colors.textOnLight
                                else -> colors.textPrimary
                            },
                            label = "MonthChipText",
                        )
                        Box(
                            Modifier
                                .weight(1f)
                                .pressScale(chipInteraction, pressedScale = 0.93f, enabled = year != null)
                                .clip(shape)
                                .background(chipBg)
                                .border(BorderStroke(1.dp, chipBorder), shape)
                                .selectable(
                                    selected = active,
                                    interactionSource = chipInteraction,
                                    indication = ripple(color = if (active) colors.textOnLight else colors.textPrimary),
                                    enabled = year != null,
                                    role = Role.Button,
                                ) {
                                    year?.let { onPick(YearMonth.of(it, month)) }
                                }
                                .heightIn(min = 48.dp)
                                .padding(4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = month.getDisplayName(TextStyle.SHORT_STANDALONE, locale),
                                style = typography.calloutMedium,
                                color = chipText,
                            )
                        }
                    }
                }
            }
        }
    }
}
